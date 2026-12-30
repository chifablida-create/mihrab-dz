package com.example.data

import android.content.Context
import com.example.model.AlgeriaCity
import com.example.model.AyahItem
import com.example.model.PrayerKey
import com.example.model.PrayerSchedule
import com.example.model.PrayerTimeItem
import com.example.model.SurahDetail
import com.example.model.SurahInfo
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

// --- Aladhan Prayer Times API ---
data class AladhanResponse(val data: AladhanData?)
data class AladhanData(
    val timings: AladhanTimings?,
    val date: AladhanDate?,
    val meta: AladhanMeta?,
)

data class AladhanMeta(val timezone: String?)

data class AladhanTimings(
    @Json(name = "Fajr") val fajr: String?,
    @Json(name = "Sunrise") val sunrise: String?,
    @Json(name = "Dhuhr") val dhuhr: String?,
    @Json(name = "Asr") val asr: String?,
    @Json(name = "Maghrib") val maghrib: String?,
    @Json(name = "Isha") val isha: String?,
)

data class AladhanDate(val hijri: AladhanHijri?, val readable: String?)
data class AladhanHijri(
    val day: String?,
    val year: String?,
    val month: AladhanHijriMonth?,
)

data class AladhanHijriMonth(val ar: String?)

interface AladhanApiService {
    @GET("timings/{timestamp}")
    suspend fun getTimings(
        @Path("timestamp") timestampSeconds: Long,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
    ): AladhanResponse
}

// --- Open-Meteo Global Geocoding API (free, no API key) ---
data class GeoSearchResponse(val results: List<GeoCityDto>?)
data class GeoCityDto(
    val id: Long?,
    val name: String?,
    val latitude: Double?,
    val longitude: Double?,
    @Json(name = "country_code") val countryCode: String?,
    val country: String?,
    val timezone: String?,
)

interface GlobalGeocodingApiService {
    @GET("search")
    suspend fun searchCities(
        @Query("name") query: String,
        @Query("count") count: Int = 12,
        @Query("language") language: String = "ar",
        @Query("format") format: String = "json",
    ): GeoSearchResponse
}

// --- Al-Quran Cloud API ---
data class SurahListResponse(val data: List<SurahDto>?)
data class SurahDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val numberOfAyahs: Int,
    val revelationType: String?,
)

data class SurahDetailResponse(val data: SurahDetailDto?)
data class SurahDetailDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val numberOfAyahs: Int,
    val revelationType: String?,
    val ayahs: List<AyahDto>?,
)

data class AyahDto(
    val number: Int,
    val numberInSurah: Int,
    val text: String,
    val audio: String?,
    val juz: Int?,
    val page: Int?,
)

interface AlQuranApiService {
    @GET("surah")
    suspend fun getSurahs(): SurahListResponse

    @GET("surah/{number}/{edition}")
    suspend fun getSurahWithEdition(
        @Path("number") number: Int,
        @Path("edition") edition: String,
    ): SurahDetailResponse
}

class MihrabRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val aladhanApi: AladhanApiService = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/v1/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AladhanApiService::class.java)

    private val quranApi: AlQuranApiService = Retrofit.Builder()
        .baseUrl("https://api.alquran.cloud/v1/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AlQuranApiService::class.java)

    private val geocodingApi: GlobalGeocodingApiService = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/v1/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GlobalGeocodingApiService::class.java)

    private val surahCacheDir: File by lazy {
        File(context.filesDir, "quran_cache").apply { mkdirs() }
    }

    private val detailAdapter by lazy { moshi.adapter(SurahDetailDto::class.java) }

    suspend fun searchGlobalCities(query: String): List<AlgeriaCity> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        try {
            val response = geocodingApi.searchCities(query = clean)
            response.results.orEmpty().mapNotNull { dto ->
                val name = dto.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val lat = dto.latitude ?: return@mapNotNull null
                val lng = dto.longitude ?: return@mapNotNull null
                val cc = dto.countryCode.orEmpty().uppercase()
                AlgeriaCity(
                    code = cc.ifBlank { "GL" },
                    nameAr = name,
                    latitude = lat,
                    longitude = lng,
                    countryCode = cc,
                    countryNameAr = dto.country.orEmpty(),
                    timeZoneId = dto.timezone ?: java.util.TimeZone.getDefault().id,
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun loadPrayerSchedule(
        latitude: Double,
        longitude: Double,
        countryCode: String = "",
        timeZoneId: String? = null,
        calendar: Calendar = Calendar.getInstance(),
    ): PrayerSchedule = withContext(Dispatchers.IO) {
        val method = PrayerMethodResolver.resolve(countryCode, latitude, longitude)

        try {
            val response = aladhanApi.getTimings(
                timestampSeconds = calendar.timeInMillis / 1000L,
                latitude = latitude,
                longitude = longitude,
                method = method.apiMethodId,
            )
            val timings = response.data?.timings
            if (timings != null &&
                timings.fajr != null &&
                timings.sunrise != null &&
                timings.dhuhr != null &&
                timings.asr != null &&
                timings.maghrib != null &&
                timings.isha != null
            ) {
                val resolvedTzId = response.data.meta?.timezone?.takeIf { it.isNotBlank() }
                    ?: timeZoneId?.takeIf { it.isNotBlank() }
                    ?: java.util.TimeZone.getDefault().id
                val tz = java.util.TimeZone.getTimeZone(resolvedTzId)
                val localCal = Calendar.getInstance(tz).apply {
                    timeInMillis = calendar.timeInMillis
                }
                val dateFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
                dateFormat.timeZone = tz

                val items = listOf(
                    PrayerKey.FAJR to timings.fajr,
                    PrayerKey.SUNRISE to timings.sunrise,
                    PrayerKey.DHUHR to timings.dhuhr,
                    PrayerKey.ASR to timings.asr,
                    PrayerKey.MAGHRIB to timings.maghrib,
                    PrayerKey.ISHA to timings.isha,
                ).map { (key, raw) ->
                    val mins = PrayerCalculator.parseTimeToMinutes(raw)
                    PrayerTimeItem(
                        key = key,
                        time24 = PrayerCalculator.formatMinutes(mins),
                        minutesFromMidnight = mins,
                    )
                }
                val hijri = response.data.date?.hijri
                val hijriText = if (hijri?.day != null && hijri.month?.ar != null && hijri.year != null) {
                    "${hijri.day} ${hijri.month.ar} ${hijri.year} هـ"
                } else {
                    PrayerCalculator.formatApproxHijriDate(localCal)
                }

                return@withContext PrayerSchedule(
                    dateLabel = dateFormat.format(localCal.time),
                    hijriDateLabel = hijriText,
                    methodName = method.nameAr,
                    prayers = PrayerCalculator.markNextPrayer(items, localCal),
                    fromNetwork = true,
                    timeZoneId = resolvedTzId,
                )
            }
        } catch (_: Exception) {
            // Fall through to accurate offline astronomical calculation for this country
        }

        PrayerCalculator.calculateOfflineSchedule(
            latitude = latitude,
            longitude = longitude,
            countryCode = countryCode,
            timeZoneId = timeZoneId,
            calendar = calendar,
        )
    }

    suspend fun loadSurahList(): List<SurahInfo> = withContext(Dispatchers.IO) {
        try {
            val response = quranApi.getSurahs()
            val dtos = response.data
            if (!dtos.isNullOrEmpty()) {
                return@withContext dtos.map { dto ->
                    SurahInfo(
                        number = dto.number,
                        nameAr = dto.name.removePrefix("سُورَةُ ").removePrefix("سورة ").trim(),
                        englishName = dto.englishName,
                        numberOfAyahs = dto.numberOfAyahs,
                        isMakki = dto.revelationType.equals("Meccan", ignoreCase = true),
                    )
                }
            }
        } catch (_: Exception) {
            // Use complete bundled 114-surah index
        }
        QuranFallbackData.ALL_SURAHS
    }

    suspend fun loadSurahDetail(surahNumber: Int, reciterId: String): SurahDetail =
        withContext(Dispatchers.IO) {
            val info = QuranFallbackData.ALL_SURAHS.firstOrNull { it.number == surahNumber }
                ?: QuranFallbackData.ALL_SURAHS.first()

            // Try local cache first for text + reciter
            val cacheFile = File(surahCacheDir, "surah_${surahNumber}_${reciterId}.json")
            if (cacheFile.exists()) {
                try {
                    val cached = detailAdapter.fromJson(cacheFile.readText())
                    if (cached != null && !cached.ayahs.isNullOrEmpty()) {
                        return@withContext cached.toDomain(info, reciterId, isOffline = false)
                    }
                } catch (_: Exception) {
                    // Continue to network fetch
                }
            }

            // Fetch real text + synced per-ayah audio from Al-Quran Cloud API
            try {
                val response = quranApi.getSurahWithEdition(surahNumber, reciterId)
                val dto = response.data
                if (dto != null && !dto.ayahs.isNullOrEmpty()) {
                    try {
                        cacheFile.writeText(detailAdapter.toJson(dto))
                    } catch (_: Exception) {
                    }
                    return@withContext dto.toDomain(info, reciterId, isOffline = false)
                }
            } catch (_: Exception) {
                // Fallback to cached text from another reciter with rewritten CDN audio URL
            }

            // Reuse any cached text file for this surah
            val anyCached = surahCacheDir.listFiles { _, name ->
                name.startsWith("surah_${surahNumber}_") && name.endsWith(".json")
            }?.firstOrNull()
            if (anyCached != null) {
                try {
                    val dto = detailAdapter.fromJson(anyCached.readText())
                    if (dto != null && !dto.ayahs.isNullOrEmpty()) {
                        val rewritten = dto.ayahs.map { ayah ->
                            AyahItem(
                                numberInSurah = ayah.numberInSurah,
                                globalNumber = ayah.number,
                                text = cleanAyahText(surahNumber, ayah.numberInSurah, ayah.text),
                                audioUrl = buildAudioUrl(reciterId, ayah.number),
                                juz = ayah.juz ?: 1,
                                page = ayah.page ?: 1,
                            )
                        }
                        return@withContext SurahDetail(info, reciterId, rewritten, isOfflineFallback = false)
                    }
                } catch (_: Exception) {
                }
            }

            // Final fallback: bundled offline Arabic text with valid CDN audio URLs
            QuranFallbackData.getFallbackSurah(surahNumber, reciterId)
        }

    private fun SurahDetailDto.toDomain(
        fallbackInfo: SurahInfo,
        reciterId: String,
        isOffline: Boolean,
    ): SurahDetail {
        val domainInfo = fallbackInfo.copy(
            nameAr = name.removePrefix("سُورَةُ ").removePrefix("سورة ").trim().ifBlank { fallbackInfo.nameAr },
            numberOfAyahs = numberOfAyahs,
            isMakki = revelationType?.equals("Meccan", ignoreCase = true) ?: fallbackInfo.isMakki,
        )
        val domainAyahs = ayahs.orEmpty().map { dto ->
            AyahItem(
                numberInSurah = dto.numberInSurah,
                globalNumber = dto.number,
                text = cleanAyahText(number, dto.numberInSurah, dto.text),
                audioUrl = dto.audio?.takeIf { it.startsWith("https://") }
                    ?: dto.audio?.replaceFirst("http://", "https://")
                    ?: buildAudioUrl(reciterId, dto.number),
                juz = dto.juz ?: 1,
                page = dto.page ?: 1,
            )
        }
        return SurahDetail(domainInfo, reciterId, domainAyahs, isOfflineFallback = isOffline)
    }

    private fun cleanAyahText(surahNumber: Int, ayahInSurah: Int, raw: String): String {
        val trimmed = raw.trim()
        // For surahs other than Al-Fatiha (1) and At-Tawbah (9), strip duplicated leading Bismillah since UI shows Bismillah header
        if (surahNumber != 1 && surahNumber != 9 && ayahInSurah == 1) {
            val prefixes = listOf(
                "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                "بسم الله الرحمن الرحيم",
            )
            for (prefix in prefixes) {
                if (trimmed.startsWith(prefix)) {
                    val stripped = trimmed.removePrefix(prefix).trim()
                    if (stripped.isNotEmpty()) return stripped
                }
            }
        }
        return trimmed
    }

    companion object {
        fun buildAudioUrl(reciterId: String, globalAyahNumber: Int): String =
            "https://cdn.islamic.network/quran/audio/128/$reciterId/$globalAyahNumber.mp3"
    }
}

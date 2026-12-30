package com.example.model

enum class LocationSource {
    GPS_LIVE,
    GPS_LAST_KNOWN,
    MANUAL_CITY,
}

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val regionName: String = "",
    val countryCode: String = "",
    val timeZoneId: String? = null,
    val accuracyMeters: Float? = null,
    val source: LocationSource = LocationSource.MANUAL_CITY,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class AlgeriaCity(
    val code: String,
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String = "DZ",
    val countryNameAr: String = "الجزائر",
    val timeZoneId: String = "Africa/Algiers",
)

data class PrayerCalculationMethod(
    val apiMethodId: Int,
    val nameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null,
)

enum class PrayerKey(val labelAr: String, val isObligatory: Boolean) {
    FAJR("الفجر", true),
    SUNRISE("الشروق", false),
    DHUHR("الظهر", true),
    ASR("العصر", true),
    MAGHRIB("المغرب", true),
    ISHA("العشاء", true),
}

data class PrayerTimeItem(
    val key: PrayerKey,
    val time24: String,
    val minutesFromMidnight: Int,
    val isNext: Boolean = false,
)

data class PrayerSchedule(
    val dateLabel: String,
    val hijriDateLabel: String,
    val methodName: String,
    val prayers: List<PrayerTimeItem>,
    val fromNetwork: Boolean,
    val timeZoneId: String = java.util.TimeZone.getDefault().id,
)

data class SurahInfo(
    val number: Int,
    val nameAr: String,
    val englishName: String,
    val numberOfAyahs: Int,
    val isMakki: Boolean,
)

data class AyahItem(
    val numberInSurah: Int,
    val globalNumber: Int,
    val text: String,
    val audioUrl: String? = null,
    val juz: Int = 1,
    val page: Int = 1,
)

data class SurahDetail(
    val info: SurahInfo,
    val reciterId: String,
    val ayahs: List<AyahItem>,
    val isOfflineFallback: Boolean = false,
)

data class Reciter(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val countryAr: String,
) {
    companion object {
        val ALL = listOf(
            Reciter("ar.alafasy", "مشاري راشد العفاسي", "مرتل", "الكويت"),
            Reciter("ar.husary", "محمود خليل الحصري", "مرتل", "مصر"),
            Reciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "مرتل", "مصر"),
            Reciter("ar.minshawi", "محمد صديق المنشاوي", "مرتل", "مصر"),
            Reciter("ar.mahermuaiqly", "ماهر المعيقلي", "مرتل", "السعودية"),
            Reciter("ar.sudais", "عبد الرحمن السديس", "مرتل", "السعودية"),
        )
    }
}

enum class MushafReadingTheme(val labelAr: String) {
    PARCHMENT("رقّي دافئ"),
    WHITE("أبيض ناصع"),
    NIGHT("ليلي هادئ"),
}

enum class ReaderScrollMode(val labelAr: String) {
    AUDIO_SYNC("مع القارئ"),
    AUTO_SCROLL("صعود تلقائي"),
}

enum class DhikrCategory(val labelAr: String) {
    MORNING("أذكار الصباح"),
    EVENING("أذكار المساء"),
    AFTER_PRAYER("بعد الصلاة"),
    TASBIH("تسابيح مختارة"),
}

data class DhikrItem(
    val id: String,
    val category: DhikrCategory,
    val text: String,
    val targetCount: Int,
    val benefit: String,
)

data class Muezzin(
    val id: String,
    val nameAr: String,
    val originAr: String,
    val audioUrl: String,
) {
    companion object {
        val ALL = listOf(
            Muezzin(
                id = "makkah",
                nameAr = "أذان الحرم المكي",
                originAr = "مكة المكرمة",
                audioUrl = "https://www.islamcan.com/audio/adhan/azan1.mp3",
            ),
            Muezzin(
                id = "madinah",
                nameAr = "أذان المسجد النبوي",
                originAr = "المدينة المنورة",
                audioUrl = "https://www.islamcan.com/audio/adhan/azan2.mp3",
            ),
            Muezzin(
                id = "aqsa",
                nameAr = "أذان المسجد الأقصى",
                originAr = "القدس الشريف",
                audioUrl = "https://www.islamcan.com/audio/adhan/azan3.mp3",
            ),
            Muezzin(
                id = "cairo",
                nameAr = "أذان مصري كلاسيكي",
                originAr = "القاهرة",
                audioUrl = "https://www.islamcan.com/audio/adhan/azan5.mp3",
            ),
        )

        fun byId(id: String): Muezzin = ALL.firstOrNull { it.id == id } ?: ALL.first()
    }
}

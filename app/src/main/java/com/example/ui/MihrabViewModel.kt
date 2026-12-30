package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adhan.AdhanAudioController
import com.example.adhan.AdhanPlaybackState
import com.example.adhan.AdhanScheduler
import com.example.data.AlgeriaCities
import com.example.data.LocationService
import com.example.data.MihrabRepository
import com.example.data.PrayerCalculator
import com.example.data.PreferencesRepository
import com.example.data.QuranFallbackData
import com.example.data.UserPrefs
import com.example.model.AlgeriaCity
import com.example.model.LocationSource
import com.example.model.MushafReadingTheme
import com.example.model.PrayerSchedule
import com.example.model.PrayerTimeItem
import com.example.model.ReaderScrollMode
import com.example.model.SurahDetail
import com.example.model.SurahInfo
import com.example.model.UserLocation
import com.example.player.AudioPlaybackState
import com.example.player.QuranAudioPlayer
import com.example.sensors.CompassReading
import com.example.sensors.QiblaCompassSensor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

data class HomeUiState(
    val location: UserLocation = UserLocation(
        latitude = AlgeriaCities.DEFAULT.latitude,
        longitude = AlgeriaCities.DEFAULT.longitude,
        cityName = AlgeriaCities.DEFAULT.nameAr,
        regionName = "الجزائر",
        source = LocationSource.MANUAL_CITY,
    ),
    val isLocatingGps: Boolean = false,
    val gpsStatusMessage: String? = null,
    val locationPermissionGranted: Boolean = false,
    val schedule: PrayerSchedule = PrayerCalculator.calculateOfflineSchedule(
        AlgeriaCities.DEFAULT.latitude,
        AlgeriaCities.DEFAULT.longitude,
    ),
    val isLoadingSchedule: Boolean = false,
    val nextPrayer: PrayerTimeItem? = null,
    val countdownText: String = "00:00:00",
    val currentTime24h: String = "00:00:00",
    val qiblaBearingDegrees: Double = PrayerCalculator.calculateQiblaBearing(
        AlgeriaCities.DEFAULT.latitude,
        AlgeriaCities.DEFAULT.longitude,
    ),
    val distanceToKaabaKm: Double = PrayerCalculator.distanceToKaabaKm(
        AlgeriaCities.DEFAULT.latitude,
        AlgeriaCities.DEFAULT.longitude,
    ),
    val globalSearchResults: List<AlgeriaCity> = emptyList(),
    val isSearchingCities: Boolean = false,
)

data class MushafUiState(
    val surahs: List<SurahInfo> = QuranFallbackData.ALL_SURAHS,
    val searchQuery: String = "",
    val activeSurah: SurahDetail? = null,
    val isLoadingSurah: Boolean = false,
    val surahError: String? = null,
    val scrollMode: ReaderScrollMode = ReaderScrollMode.AUDIO_SYNC,
    val isAutoScrolling: Boolean = false,
    val initialScrollAyah: Int = 1,
    val hasPendingScrollJump: Boolean = false,
)

class MihrabViewModel(application: Application) : AndroidViewModel(application) {

    private val locationService = LocationService(application)
    private val repository = MihrabRepository(application)
    private val prefsRepo = PreferencesRepository(application)
    private val compassSensor = QiblaCompassSensor(application)

    val audioPlayer = QuranAudioPlayer(
        scope = viewModelScope,
        onAyahChanged = { surahNum, surahName, ayahNum ->
            viewModelScope.launch {
                prefsRepo.saveLastRead(surahNum, surahName, ayahNum)
            }
        },
    )

    val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val adhanPlaybackState: StateFlow<AdhanPlaybackState> = AdhanAudioController.state

    val userPrefs: StateFlow<UserPrefs> = prefsRepo.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPrefs(),
    )

    private var lastTriggeredPrayerTag: String = ""

    val compassState: StateFlow<CompassReading> = compassSensor.observeAzimuth().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CompassReading(0f, hasSensor = true),
    )

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _mushafState = MutableStateFlow(MushafUiState())
    val mushafState: StateFlow<MushafUiState> = _mushafState.asStateFlow()

    init {
        val initialPerm = locationService.hasLocationPermission()
        _homeState.update { it.copy(locationPermissionGranted = initialPerm) }

        // Load initial schedule for default/saved city, then auto-try GPS if permission already granted
        viewModelScope.launch {
            val savedCode = userPrefs.value.manualCityCode
            val city = AlgeriaCities.ALL.firstOrNull { it.code == savedCode } ?: AlgeriaCities.DEFAULT
            applyLocationAndLoadSchedule(
                UserLocation(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    cityName = city.nameAr,
                    regionName = "الجزائر",
                    source = LocationSource.MANUAL_CITY,
                ),
            )
            if (initialPerm) {
                refreshGpsLocation()
            }
        }

        // Refresh full surah index from network in background
        viewModelScope.launch {
            val surahs = repository.loadSurahList()
            _mushafState.update { it.copy(surahs = surahs) }
        }

        // Live 1-second countdown ticker for next prayer + live in-app Adhan trigger
        viewModelScope.launch {
            while (isActive) {
                updateCountdownTick()
                delay(1_000L)
            }
        }

        // Keep AlarmManager Adhan alarms synced whenever user preferences change
        viewModelScope.launch {
            userPrefs.collect { prefs ->
                syncAdhanAlarms(prefsOverride = prefs)
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _homeState.update { it.copy(locationPermissionGranted = granted) }
        if (granted) {
            refreshGpsLocation()
        } else {
            _homeState.update {
                it.copy(
                    gpsStatusMessage = "تم رفض إذن الموقع — يمكنك اختيار ولايتك يدوياً أو منح الإذن لاحقاً",
                )
            }
        }
    }

    fun refreshGpsLocation() {
        if (!locationService.hasLocationPermission()) {
            _homeState.update {
                it.copy(
                    locationPermissionGranted = false,
                    gpsStatusMessage = "يرجى السماح بالوصول إلى الموقع",
                )
            }
            return
        }
        if (!locationService.isLocationEnabled()) {
            _homeState.update {
                it.copy(
                    locationPermissionGranted = true,
                    gpsStatusMessage = "خدمة الموقع متوقفة على الجهاز",
                )
            }
            return
        }

        viewModelScope.launch {
            _homeState.update {
                it.copy(
                    locationPermissionGranted = true,
                    isLocatingGps = true,
                    gpsStatusMessage = "جارٍ تحديد موقعك…",
                )
            }
            val gpsLoc = locationService.fetchCurrentGpsLocation()
            if (gpsLoc != null) {
                val label = if (gpsLoc.source == LocationSource.GPS_LIVE) {
                    "تم تحديث موقعك"
                } else {
                    "تم استخدام آخر موقع معروف"
                }
                _homeState.update { it.copy(isLocatingGps = false, gpsStatusMessage = label) }
                applyLocationAndLoadSchedule(gpsLoc)
            } else {
                _homeState.update {
                    it.copy(
                        isLocatingGps = false,
                        gpsStatusMessage = "تعذر التقاط إشارة الموقع حالياً",
                    )
                }
            }
        }
    }

    fun selectManualCity(city: AlgeriaCity) {
        viewModelScope.launch {
            prefsRepo.saveManualCityCode(city.code)
        }
        val subtitle = city.countryNameAr.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        _homeState.update {
            it.copy(
                gpsStatusMessage = "تم اختيار ${city.nameAr}$subtitle",
                globalSearchResults = emptyList(),
            )
        }
        applyLocationAndLoadSchedule(
            UserLocation(
                latitude = city.latitude,
                longitude = city.longitude,
                cityName = city.nameAr,
                regionName = city.countryNameAr,
                countryCode = city.countryCode,
                timeZoneId = city.timeZoneId,
                source = LocationSource.MANUAL_CITY,
            ),
        )
    }

    private var citySearchJob: kotlinx.coroutines.Job? = null

    fun searchGlobalCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _homeState.update { it.copy(globalSearchResults = emptyList(), isSearchingCities = false) }
            return
        }
        citySearchJob = viewModelScope.launch {
            delay(350L)
            _homeState.update { it.copy(isSearchingCities = true) }
            val results = repository.searchGlobalCities(trimmed)
            _homeState.update { it.copy(globalSearchResults = results, isSearchingCities = false) }
        }
    }

    fun clearGlobalSearch() {
        citySearchJob?.cancel()
        _homeState.update { it.copy(globalSearchResults = emptyList(), isSearchingCities = false) }
    }

    fun dismissGpsStatus() {
        _homeState.update { it.copy(gpsStatusMessage = null) }
    }

    private fun applyLocationAndLoadSchedule(location: UserLocation) {
        val bearing = PrayerCalculator.calculateQiblaBearing(location.latitude, location.longitude)
        val distKm = PrayerCalculator.distanceToKaabaKm(location.latitude, location.longitude)
        val instantSchedule = PrayerCalculator.calculateOfflineSchedule(
            latitude = location.latitude,
            longitude = location.longitude,
            countryCode = location.countryCode,
            timeZoneId = location.timeZoneId,
        )
        _homeState.update {
            it.copy(
                location = location,
                schedule = instantSchedule,
                nextPrayer = instantSchedule.prayers.firstOrNull { p -> p.isNext },
                qiblaBearingDegrees = bearing,
                distanceToKaabaKm = distKm,
                isLoadingSchedule = true,
            )
        }
        updateCountdownTick()
        syncAdhanAlarms()

        viewModelScope.launch {
            val freshSchedule = repository.loadPrayerSchedule(
                latitude = location.latitude,
                longitude = location.longitude,
                countryCode = location.countryCode,
                timeZoneId = location.timeZoneId,
            )
            _homeState.update {
                it.copy(
                    schedule = freshSchedule,
                    nextPrayer = freshSchedule.prayers.firstOrNull { p -> p.isNext },
                    isLoadingSchedule = false,
                )
            }
            updateCountdownTick()
            syncAdhanAlarms()
        }
    }

    private fun updateCountdownTick() {
        val state = _homeState.value
        val tz = java.util.TimeZone.getTimeZone(state.schedule.timeZoneId)
        val now = Calendar.getInstance(tz)
        val updatedPrayers = PrayerCalculator.markNextPrayer(state.schedule.prayers, now)
        val next = updatedPrayers.firstOrNull { it.isNext }
        val remainingSec = PrayerCalculator.remainingSecondsToPrayer(next, now)
        val clock24h = String.format(
            java.util.Locale.US,
            "%02d:%02d:%02d",
            now.get(Calendar.HOUR_OF_DAY),
            now.get(Calendar.MINUTE),
            now.get(Calendar.SECOND),
        )
        _homeState.update {
            it.copy(
                schedule = it.schedule.copy(prayers = updatedPrayers),
                nextPrayer = next,
                countdownText = PrayerCalculator.formatCountdown(remainingSec),
                currentTime24h = clock24h,
            )
        }

        // Live foreground Adhan trigger at exact second 00 of the country's local prayer time
        val prefs = userPrefs.value
        if (prefs.adhanEnabled && !state.isLoadingSchedule) {
            val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val nowSec = now.get(Calendar.SECOND)
            if (nowSec <= 2) {
                val due = state.schedule.prayers.firstOrNull {
                    it.key.isObligatory &&
                        it.key.name in prefs.enabledAdhanPrayers &&
                        it.minutesFromMidnight == nowMins
                }
                if (due != null) {
                    val tag = "${state.schedule.timeZoneId}_${now.get(Calendar.DAY_OF_YEAR)}_${due.key.name}"
                    if (tag != lastTriggeredPrayerTag) {
                        lastTriggeredPrayerTag = tag
                        AdhanAudioController.play(
                            context = getApplication(),
                            muezzinId = prefs.adhanMuezzinId,
                            label = "حان الآن وقت صلاة ${due.key.labelAr} (${state.location.cityName})",
                            isTest = false,
                        )
                    }
                }
            }
        }
    }

    private fun syncAdhanAlarms(prefsOverride: UserPrefs? = null) {
        val prefs = prefsOverride ?: userPrefs.value
        val state = _homeState.value
        AdhanScheduler.scheduleForLocation(
            context = getApplication(),
            schedule = state.schedule,
            cityName = state.location.cityName,
            adhanEnabled = prefs.adhanEnabled,
            enabledPrayers = prefs.enabledAdhanPrayers,
            muezzinId = prefs.adhanMuezzinId,
        )
    }

    fun setAdhanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.saveAdhanEnabled(enabled)
        }
        if (!enabled) {
            AdhanAudioController.stop()
        }
    }

    fun toggleAdhanForPrayer(prayerKey: com.example.model.PrayerKey) {
        viewModelScope.launch {
            prefsRepo.toggleAdhanPrayer(prayerKey)
        }
    }

    fun selectMuezzin(muezzinId: String) {
        viewModelScope.launch {
            prefsRepo.saveAdhanMuezzin(muezzinId)
        }
    }

    fun toggleTestAdhan() {
        val playback = AdhanAudioController.state.value
        if (playback.isPlaying || playback.isBuffering) {
            AdhanAudioController.stop()
        } else {
            AdhanAudioController.play(
                context = getApplication(),
                muezzinId = userPrefs.value.adhanMuezzinId,
                label = "معاينة الأذان",
                isTest = true,
            )
        }
    }

    fun stopAdhanAudio() {
        AdhanAudioController.stop()
    }

    // --- Mushaf & Reciter ---
    fun updateSearchQuery(query: String) {
        _mushafState.update { it.copy(searchQuery = query) }
    }

    fun openSurah(surahNumber: Int, targetAyah: Int = 1, reciterOverride: String? = null) {
        val reciterId = reciterOverride ?: userPrefs.value.selectedReciterId
        val fallback = QuranFallbackData.getFallbackSurah(surahNumber, reciterId)
        _mushafState.update {
            it.copy(
                activeSurah = fallback.takeIf { s -> s.ayahs.isNotEmpty() },
                isLoadingSurah = true,
                surahError = null,
                initialScrollAyah = targetAyah,
                hasPendingScrollJump = targetAyah > 1,
                isAutoScrolling = false,
            )
        }
        viewModelScope.launch {
            val loaded = repository.loadSurahDetail(surahNumber, reciterId)
            if (loaded.ayahs.isEmpty()) {
                _mushafState.update {
                    it.copy(
                        isLoadingSurah = false,
                        surahError = "تعذر تحميل نص السورة — يرجى التحقق من الاتصال بالإنترنت ثم إعادة المحاولة",
                    )
                }
            } else {
                _mushafState.update {
                    it.copy(
                        activeSurah = loaded,
                        isLoadingSurah = false,
                        surahError = null,
                    )
                }
                prefsRepo.saveLastRead(loaded.info.number, loaded.info.nameAr, targetAyah)
            }
        }
    }

    fun consumePendingScrollJump() {
        _mushafState.update { it.copy(hasPendingScrollJump = false) }
    }

    fun selectReciter(reciterId: String) {
        viewModelScope.launch {
            prefsRepo.saveReciter(reciterId)
        }
        val active = _mushafState.value.activeSurah
        if (active != null) {
            val wasPlaying = audioState.value.isPlaying && audioState.value.surahNumber == active.info.number
            val resumeAyahIndex = if (audioState.value.surahNumber == active.info.number) {
                audioState.value.currentAyahIndex.coerceAtLeast(0)
            } else {
                0
            }
            viewModelScope.launch {
                _mushafState.update { it.copy(isLoadingSurah = true) }
                val reloaded = repository.loadSurahDetail(active.info.number, reciterId)
                _mushafState.update {
                    it.copy(
                        activeSurah = if (reloaded.ayahs.isNotEmpty()) reloaded else active,
                        isLoadingSurah = false,
                    )
                }
                if (wasPlaying && reloaded.ayahs.isNotEmpty()) {
                    audioPlayer.playSurahFromAyah(
                        surahNumber = reloaded.info.number,
                        surahName = reloaded.info.nameAr,
                        reciterId = reciterId,
                        ayahs = reloaded.ayahs,
                        startIndex = resumeAyahIndex.coerceIn(0, reloaded.ayahs.lastIndex),
                    )
                }
            }
        }
    }

    fun playFromAyah(ayahIndex: Int) {
        val active = _mushafState.value.activeSurah ?: return
        if (active.ayahs.isEmpty()) return
        val reciterId = userPrefs.value.selectedReciterId
        // Switching to audio sync mode automatically scrolls each active ayah up during recitation
        _mushafState.update {
            it.copy(scrollMode = ReaderScrollMode.AUDIO_SYNC, isAutoScrolling = false)
        }
        audioPlayer.playSurahFromAyah(
            surahNumber = active.info.number,
            surahName = active.info.nameAr,
            reciterId = reciterId,
            ayahs = active.ayahs,
            startIndex = ayahIndex,
        )
    }

    fun toggleAudioOrScroll() {
        val state = _mushafState.value
        val active = state.activeSurah ?: return
        if (state.scrollMode == ReaderScrollMode.AUTO_SCROLL) {
            _mushafState.update { it.copy(isAutoScrolling = !it.isAutoScrolling) }
        } else {
            val audio = audioState.value
            if (audio.surahNumber == active.info.number && (audio.isPlaying || audio.currentAyahIndex >= 0)) {
                audioPlayer.togglePlayPause()
            } else {
                playFromAyah(0)
            }
        }
    }

    fun setScrollMode(mode: ReaderScrollMode) {
        _mushafState.update {
            it.copy(
                scrollMode = mode,
                isAutoScrolling = mode == ReaderScrollMode.AUTO_SCROLL,
            )
        }
        if (mode == ReaderScrollMode.AUTO_SCROLL) {
            audioPlayer.pause()
        }
    }

    fun stopAutoScroll() {
        _mushafState.update { it.copy(isAutoScrolling = false) }
    }

    fun setScrollSpeed(speed: Float) {
        viewModelScope.launch { prefsRepo.saveScrollSpeed(speed) }
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.saveFontSize(sizeSp) }
    }

    fun setReadingTheme(theme: MushafReadingTheme) {
        viewModelScope.launch { prefsRepo.saveReadingTheme(theme) }
    }

    fun bookmarkAyah(ayahNumber: Int) {
        val active = _mushafState.value.activeSurah ?: return
        viewModelScope.launch {
            prefsRepo.saveBookmark(active.info.number, active.info.nameAr, ayahNumber)
        }
    }

    fun incrementTasbihTotal() {
        val next = userPrefs.value.tasbihTotal + 1
        viewModelScope.launch { prefsRepo.saveTasbihTotal(next) }
    }

    fun resetTasbihTotal() {
        viewModelScope.launch { prefsRepo.saveTasbihTotal(0) }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}

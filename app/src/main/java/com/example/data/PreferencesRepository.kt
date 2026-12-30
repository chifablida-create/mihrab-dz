package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MushafReadingTheme
import com.example.model.PrayerKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mihrabDataStore: DataStore<Preferences> by preferencesDataStore(name = "mihrab_prefs")

data class UserPrefs(
    val lastSurahNumber: Int = 1,
    val lastSurahName: String = "الفاتحة",
    val lastAyahNumber: Int = 1,
    val bookmarkSurah: Int = 0,
    val bookmarkSurahName: String = "",
    val bookmarkAyah: Int = 0,
    val selectedReciterId: String = "ar.alafasy",
    val fontSizeSp: Float = 26f,
    val scrollSpeed: Float = 1.0f,
    val readingTheme: MushafReadingTheme = MushafReadingTheme.PARCHMENT,
    val manualCityCode: String = AlgeriaCities.DEFAULT.code,
    val tasbihTotal: Int = 0,
    val adhanEnabled: Boolean = true,
    val adhanMuezzinId: String = "makkah",
    val enabledAdhanPrayers: Set<String> = DEFAULT_ADHAN_PRAYERS,
) {
    companion object {
        val DEFAULT_ADHAN_PRAYERS: Set<String> =
            PrayerKey.entries.filter { it.isObligatory }.map { it.name }.toSet()
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_SURAH_NAME = stringPreferencesKey("last_surah_name")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val BOOKMARK_SURAH = intPreferencesKey("bookmark_surah")
        val BOOKMARK_SURAH_NAME = stringPreferencesKey("bookmark_surah_name")
        val BOOKMARK_AYAH = intPreferencesKey("bookmark_ayah")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val SCROLL_SPEED = floatPreferencesKey("scroll_speed")
        val READING_THEME = stringPreferencesKey("reading_theme")
        val MANUAL_CITY_CODE = stringPreferencesKey("manual_city_code")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
        val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
        val ADHAN_MUEZZIN_ID = stringPreferencesKey("adhan_muezzin_id")
        val ADHAN_PRAYERS = stringSetPreferencesKey("adhan_prayers")
    }

    val prefsFlow: Flow<UserPrefs> = context.mihrabDataStore.data.map { p ->
        val themeName = p[Keys.READING_THEME]
        val theme = MushafReadingTheme.entries.firstOrNull { it.name == themeName }
            ?: MushafReadingTheme.PARCHMENT
        UserPrefs(
            lastSurahNumber = p[Keys.LAST_SURAH] ?: 1,
            lastSurahName = p[Keys.LAST_SURAH_NAME] ?: "الفاتحة",
            lastAyahNumber = p[Keys.LAST_AYAH] ?: 1,
            bookmarkSurah = p[Keys.BOOKMARK_SURAH] ?: 0,
            bookmarkSurahName = p[Keys.BOOKMARK_SURAH_NAME].orEmpty(),
            bookmarkAyah = p[Keys.BOOKMARK_AYAH] ?: 0,
            selectedReciterId = p[Keys.RECITER_ID] ?: "ar.alafasy",
            fontSizeSp = (p[Keys.FONT_SIZE_SP] ?: 26f).coerceIn(18f, 40f),
            scrollSpeed = (p[Keys.SCROLL_SPEED] ?: 1.0f).coerceIn(0.4f, 3.0f),
            readingTheme = theme,
            manualCityCode = p[Keys.MANUAL_CITY_CODE] ?: AlgeriaCities.DEFAULT.code,
            tasbihTotal = p[Keys.TASBIH_TOTAL] ?: 0,
            adhanEnabled = p[Keys.ADHAN_ENABLED] ?: true,
            adhanMuezzinId = p[Keys.ADHAN_MUEZZIN_ID] ?: "makkah",
            enabledAdhanPrayers = p[Keys.ADHAN_PRAYERS] ?: UserPrefs.DEFAULT_ADHAN_PRAYERS,
        )
    }

    suspend fun saveLastRead(surahNumber: Int, surahName: String, ayahNumber: Int) {
        context.mihrabDataStore.edit { p ->
            p[Keys.LAST_SURAH] = surahNumber
            p[Keys.LAST_SURAH_NAME] = surahName
            p[Keys.LAST_AYAH] = ayahNumber
        }
    }

    suspend fun saveBookmark(surahNumber: Int, surahName: String, ayahNumber: Int) {
        context.mihrabDataStore.edit { p ->
            p[Keys.BOOKMARK_SURAH] = surahNumber
            p[Keys.BOOKMARK_SURAH_NAME] = surahName
            p[Keys.BOOKMARK_AYAH] = ayahNumber
        }
    }

    suspend fun saveReciter(reciterId: String) {
        context.mihrabDataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun saveFontSize(sizeSp: Float) {
        context.mihrabDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18f, 40f) }
    }

    suspend fun saveScrollSpeed(speed: Float) {
        context.mihrabDataStore.edit { it[Keys.SCROLL_SPEED] = speed.coerceIn(0.4f, 3.0f) }
    }

    suspend fun saveReadingTheme(theme: MushafReadingTheme) {
        context.mihrabDataStore.edit { it[Keys.READING_THEME] = theme.name }
    }

    suspend fun saveManualCityCode(code: String) {
        context.mihrabDataStore.edit { it[Keys.MANUAL_CITY_CODE] = code }
    }

    suspend fun saveTasbihTotal(total: Int) {
        context.mihrabDataStore.edit { it[Keys.TASBIH_TOTAL] = total.coerceAtLeast(0) }
    }

    suspend fun saveAdhanEnabled(enabled: Boolean) {
        context.mihrabDataStore.edit { it[Keys.ADHAN_ENABLED] = enabled }
    }

    suspend fun saveAdhanMuezzin(muezzinId: String) {
        context.mihrabDataStore.edit { it[Keys.ADHAN_MUEZZIN_ID] = muezzinId }
    }

    suspend fun toggleAdhanPrayer(prayerKey: PrayerKey) {
        if (!prayerKey.isObligatory) return
        context.mihrabDataStore.edit { prefs ->
            val current = prefs[Keys.ADHAN_PRAYERS] ?: UserPrefs.DEFAULT_ADHAN_PRAYERS
            val updated = if (prayerKey.name in current) {
                current - prayerKey.name
            } else {
                current + prayerKey.name
            }
            prefs[Keys.ADHAN_PRAYERS] = updated
        }
    }
}

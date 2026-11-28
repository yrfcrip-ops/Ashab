package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "noor_quran_prefs")

data class UserPreferences(
    val reciterId: String = "ar.alafasy",
    val arabicFontSizeSp: Float = 28f,
    val translationFontSizeSp: Float = 15f,
    val showHindi: Boolean = true,
    val showEnglish: Boolean = true,
    val autoPlayNextAyah: Boolean = true,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val lastReadSurahName: String = "Al-Faatiha",
    val prayerMethodId: Int = 1,
    val prayerSchoolId: Int = 0,
    val savedCity: String = "",
    val savedCountry: String = "",
    val themeMode: Int = 0 // 0 = System, 1 = Light, 2 = Dark
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val ARABIC_FONT_SIZE = floatPreferencesKey("arabic_font_size")
        val TRANSLATION_FONT_SIZE = floatPreferencesKey("translation_font_size")
        val SHOW_HINDI = booleanPreferencesKey("show_hindi")
        val SHOW_ENGLISH = booleanPreferencesKey("show_english")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val LAST_READ_SURAH_NAME = stringPreferencesKey("last_read_surah_name")
        val PRAYER_METHOD_ID = intPreferencesKey("prayer_method_id")
        val PRAYER_SCHOOL_ID = intPreferencesKey("prayer_school_id")
        val SAVED_CITY = stringPreferencesKey("saved_city")
        val SAVED_COUNTRY = stringPreferencesKey("saved_country")
        val THEME_MODE = intPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            reciterId = prefs[Keys.RECITER_ID] ?: "ar.alafasy",
            arabicFontSizeSp = prefs[Keys.ARABIC_FONT_SIZE] ?: 28f,
            translationFontSizeSp = prefs[Keys.TRANSLATION_FONT_SIZE] ?: 15f,
            showHindi = prefs[Keys.SHOW_HINDI] ?: true,
            showEnglish = prefs[Keys.SHOW_ENGLISH] ?: true,
            autoPlayNextAyah = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            lastReadSurah = prefs[Keys.LAST_READ_SURAH] ?: 1,
            lastReadAyah = prefs[Keys.LAST_READ_AYAH] ?: 1,
            lastReadSurahName = prefs[Keys.LAST_READ_SURAH_NAME] ?: "Al-Faatiha",
            prayerMethodId = prefs[Keys.PRAYER_METHOD_ID] ?: 1,
            prayerSchoolId = prefs[Keys.PRAYER_SCHOOL_ID] ?: 0,
            savedCity = prefs[Keys.SAVED_CITY] ?: "",
            savedCountry = prefs[Keys.SAVED_COUNTRY] ?: "",
            themeMode = prefs[Keys.THEME_MODE] ?: 0
        )
    }

    suspend fun setReciterId(reciterId: String) {
        context.dataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun setArabicFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.ARABIC_FONT_SIZE] = sizeSp.coerceIn(20f, 44f) }
    }

    suspend fun setTranslationFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.TRANSLATION_FONT_SIZE] = sizeSp.coerceIn(12f, 22f) }
    }

    suspend fun setShowHindi(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HINDI] = show }
    }

    suspend fun setShowEnglish(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ENGLISH] = show }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun updateLastRead(surahNumber: Int, ayahNumber: Int, surahName: String) {
        context.dataStore.edit {
            it[Keys.LAST_READ_SURAH] = surahNumber
            it[Keys.LAST_READ_AYAH] = ayahNumber
            it[Keys.LAST_READ_SURAH_NAME] = surahName
        }
    }

    suspend fun setPrayerMethod(methodId: Int) {
        context.dataStore.edit { it[Keys.PRAYER_METHOD_ID] = methodId }
    }

    suspend fun setPrayerSchool(schoolId: Int) {
        context.dataStore.edit { it[Keys.PRAYER_SCHOOL_ID] = schoolId }
    }

    suspend fun setSavedCity(city: String, country: String) {
        context.dataStore.edit {
            it[Keys.SAVED_CITY] = city
            it[Keys.SAVED_COUNTRY] = country
        }
    }

    suspend fun setThemeMode(mode: Int) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }
}

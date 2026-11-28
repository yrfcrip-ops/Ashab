package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.model.QuranReciters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val audioState: AudioPlaybackState = AudioPlaybackState()
)

class SettingsViewModel(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val audioPlayer: QuranAudioPlayer
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataStore.preferencesFlow,
        audioPlayer.state
    ) { prefs, audio ->
        SettingsUiState(prefs, audio)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setReciter(reciterId: String) {
        viewModelScope.launch { preferencesDataStore.setReciterId(reciterId) }
    }

    fun playReciterSample(reciterId: String) {
        val reciter = QuranReciters.findById(reciterId)
        audioPlayer.playSingleVerse(
            surahNumber = 1,
            surahName = "Al-Faatiha (Sample)",
            ayahInSurah = 1,
            globalAyahNumber = 1,
            audioUrl = QuranReciters.buildAudioUrl(reciterId, 1),
            reciterName = reciter.name
        )
    }

    fun setShowHindi(show: Boolean) {
        viewModelScope.launch { preferencesDataStore.setShowHindi(show) }
    }

    fun setShowEnglish(show: Boolean) {
        viewModelScope.launch { preferencesDataStore.setShowEnglish(show) }
    }

    fun setArabicFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesDataStore.setArabicFontSize(sizeSp) }
    }

    fun setTranslationFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesDataStore.setTranslationFontSize(sizeSp) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        audioPlayer.setAutoPlayNext(enabled)
        viewModelScope.launch { preferencesDataStore.setAutoPlayNext(enabled) }
    }

    fun setPrayerMethod(methodId: Int) {
        viewModelScope.launch { preferencesDataStore.setPrayerMethod(methodId) }
    }

    fun setPrayerSchool(schoolId: Int) {
        viewModelScope.launch { preferencesDataStore.setPrayerSchool(schoolId) }
    }

    fun setThemeMode(mode: Int) {
        viewModelScope.launch { preferencesDataStore.setThemeMode(mode) }
    }

    class Factory(
        private val preferencesDataStore: UserPreferencesDataStore,
        private val audioPlayer: QuranAudioPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesDataStore, audioPlayer) as T
        }
    }
}

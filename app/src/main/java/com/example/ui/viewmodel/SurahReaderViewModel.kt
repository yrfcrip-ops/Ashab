package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.QuranRepository
import com.example.model.AyahItem
import com.example.model.SurahInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SurahReaderUiState(
    val isLoading: Boolean = true,
    val surah: SurahInfo? = null,
    val ayahs: List<AyahItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val audioState: AudioPlaybackState = AudioPlaybackState(),
    val errorMessage: String? = null
)

class SurahReaderViewModel(
    private val surahNumber: Int,
    private val repository: QuranRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val audioPlayer: QuranAudioPlayer
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val surahInfo = MutableStateFlow<SurahInfo?>(null)
    private val ayahsFlow = MutableStateFlow<List<AyahItem>>(emptyList())
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SurahReaderUiState> = combine(
        isLoading,
        surahInfo,
        ayahsFlow,
        preferencesDataStore.preferencesFlow,
        audioPlayer.state,
        errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SurahReaderUiState(
            isLoading = values[0] as Boolean,
            surah = values[1] as SurahInfo?,
            ayahs = values[2] as List<AyahItem>,
            preferences = values[3] as UserPreferences,
            audioState = values[4] as AudioPlaybackState,
            errorMessage = values[5] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SurahReaderUiState()
    )

    init {
        loadSurah()
    }

    fun loadSurah() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            val prefs = preferencesDataStore.preferencesFlow.first()
            val info = repository.getSurahInfo(surahNumber)
            surahInfo.value = info

            repository.getSurahVerses(surahNumber, prefs.reciterId)
                .onSuccess { verses ->
                    ayahsFlow.value = verses
                    val name = info?.englishName ?: "Surah $surahNumber"
                    preferencesDataStore.updateLastRead(surahNumber, 1, name)
                }
                .onFailure { e ->
                    errorMessage.value = e.localizedMessage ?: "Failed to load Surah verses"
                }
            isLoading.value = false
        }
    }

    fun playVerse(ayah: AyahItem) {
        val currentState = uiState.value
        val name = currentState.surah?.englishName ?: "Surah $surahNumber"
        audioPlayer.playSurahFromVerse(
            surahName = name,
            ayahs = currentState.ayahs,
            startAyahInSurah = ayah.numberInSurah,
            reciterId = currentState.preferences.reciterId,
            autoPlayNextVerse = currentState.preferences.autoPlayNextAyah
        )
        viewModelScope.launch {
            preferencesDataStore.updateLastRead(surahNumber, ayah.numberInSurah, name)
        }
    }

    fun markLastReadAyah(ayahNumber: Int) {
        val name = surahInfo.value?.englishName ?: "Surah $surahNumber"
        viewModelScope.launch {
            preferencesDataStore.updateLastRead(surahNumber, ayahNumber, name)
        }
    }

    fun setReciter(reciterId: String) {
        viewModelScope.launch {
            preferencesDataStore.setReciterId(reciterId)
        }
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

    class Factory(
        private val surahNumber: Int,
        private val repository: QuranRepository,
        private val preferencesDataStore: UserPreferencesDataStore,
        private val audioPlayer: QuranAudioPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SurahReaderViewModel(
                surahNumber,
                repository,
                preferencesDataStore,
                audioPlayer
            ) as T
        }
    }
}

package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.QuranRepository
import com.example.model.ParaAyahItem
import com.example.model.ParaInfo
import com.example.model.QuranParas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ParaReaderUiState(
    val isLoading: Boolean = true,
    val para: ParaInfo? = null,
    val ayahs: List<ParaAyahItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val audioState: AudioPlaybackState = AudioPlaybackState(),
    val errorMessage: String? = null
)

class ParaReaderViewModel(
    private val paraNumber: Int,
    private val repository: QuranRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val audioPlayer: QuranAudioPlayer
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val ayahsFlow = MutableStateFlow<List<ParaAyahItem>>(emptyList())
    private val errorMessage = MutableStateFlow<String?>(null)
    private val paraInfo = QuranParas.findByNumber(paraNumber)

    val uiState: StateFlow<ParaReaderUiState> = combine(
        isLoading,
        ayahsFlow,
        preferencesDataStore.preferencesFlow,
        audioPlayer.state,
        errorMessage
    ) { loading, ayahs, prefs, audio, err ->
        ParaReaderUiState(
            isLoading = loading,
            para = paraInfo,
            ayahs = ayahs,
            preferences = prefs,
            audioState = audio,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ParaReaderUiState(para = paraInfo)
    )

    init {
        loadPara()
    }

    fun loadPara() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            val prefs = preferencesDataStore.preferencesFlow.first()
            repository.getParaVerses(paraNumber, prefs.reciterId)
                .onSuccess { verses ->
                    ayahsFlow.value = verses
                }
                .onFailure { e ->
                    errorMessage.value = e.localizedMessage ?: "Failed to load Para $paraNumber"
                }
            isLoading.value = false
        }
    }

    fun playVerse(item: ParaAyahItem) {
        val currentState = uiState.value
        val allAyahs = currentState.ayahs.map { it.ayah }
        val paraLabel = "Para $paraNumber (${item.surahEnglishName})"
        audioPlayer.playQueueFromGlobalNumber(
            titleLabel = paraLabel,
            ayahs = allAyahs,
            startGlobalNumber = item.ayah.globalNumber,
            reciterId = currentState.preferences.reciterId,
            autoPlayNextVerse = currentState.preferences.autoPlayNextAyah
        )
        viewModelScope.launch {
            preferencesDataStore.updateLastRead(
                item.ayah.surahNumber,
                item.ayah.numberInSurah,
                item.surahEnglishName
            )
        }
    }

    fun setReciter(reciterId: String) {
        viewModelScope.launch { preferencesDataStore.setReciterId(reciterId) }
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
        private val paraNumber: Int,
        private val repository: QuranRepository,
        private val preferencesDataStore: UserPreferencesDataStore,
        private val audioPlayer: QuranAudioPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ParaReaderViewModel(paraNumber, repository, preferencesDataStore, audioPlayer) as T
        }
    }
}

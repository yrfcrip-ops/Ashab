package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.QuranRepository
import com.example.model.ParaInfo
import com.example.model.QuranReciters
import com.example.model.SearchLanguage
import com.example.model.SearchResultItem
import com.example.model.SurahInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedLanguage: SearchLanguage = SearchLanguage.AUTO,
    val detectedLanguage: SearchLanguage = SearchLanguage.ENGLISH,
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val matchingSurahs: List<SurahInfo> = emptyList(),
    val matchingParas: List<ParaInfo> = emptyList(),
    val verseResults: List<SearchResultItem> = emptyList(),
    val audioState: AudioPlaybackState = AudioPlaybackState(),
    val errorMessage: String? = null
)

class SearchViewModel(
    private val repository: QuranRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val audioPlayer: QuranAudioPlayer
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val languageFlow = MutableStateFlow(SearchLanguage.AUTO)
    private val detectedLangFlow = MutableStateFlow(SearchLanguage.ENGLISH)
    private val searchingFlow = MutableStateFlow(false)
    private val hasSearchedFlow = MutableStateFlow(false)
    private val surahsFlow = MutableStateFlow<List<SurahInfo>>(emptyList())
    private val parasFlow = MutableStateFlow<List<ParaInfo>>(emptyList())
    private val versesFlow = MutableStateFlow<List<SearchResultItem>>(emptyList())
    private val errorFlow = MutableStateFlow<String?>(null)

    private var searchJob: Job? = null

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        languageFlow,
        detectedLangFlow,
        searchingFlow,
        hasSearchedFlow,
        surahsFlow,
        parasFlow,
        versesFlow,
        audioPlayer.state,
        errorFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SearchUiState(
            query = values[0] as String,
            selectedLanguage = values[1] as SearchLanguage,
            detectedLanguage = values[2] as SearchLanguage,
            isSearching = values[3] as Boolean,
            hasSearched = values[4] as Boolean,
            matchingSurahs = values[5] as List<SurahInfo>,
            matchingParas = values[6] as List<ParaInfo>,
            verseResults = values[7] as List<SearchResultItem>,
            audioState = values[8] as AudioPlaybackState,
            errorMessage = values[9] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SearchUiState()
    )

    fun updateQuery(newQuery: String) {
        queryFlow.value = newQuery
        if (newQuery.isBlank()) {
            searchJob?.cancel()
            searchingFlow.value = false
            hasSearchedFlow.value = false
            surahsFlow.value = emptyList()
            parasFlow.value = emptyList()
            versesFlow.value = emptyList()
            errorFlow.value = null
        }
    }

    fun selectLanguage(language: SearchLanguage) {
        languageFlow.value = language
        if (queryFlow.value.isNotBlank()) {
            executeSearch()
        }
    }

    fun searchSuggestion(keyword: String, language: SearchLanguage = SearchLanguage.AUTO) {
        queryFlow.value = keyword
        languageFlow.value = language
        executeSearch()
    }

    fun executeSearch() {
        val currentQuery = queryFlow.value.trim()
        if (currentQuery.isEmpty()) return

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchingFlow.value = true
            hasSearchedFlow.value = true
            errorFlow.value = null

            val prefs = preferencesDataStore.preferencesFlow.first()
            repository.searchQuran(
                rawQuery = currentQuery,
                requestedLanguage = languageFlow.value,
                reciterId = prefs.reciterId
            ).onSuccess { bundle ->
                surahsFlow.value = bundle.matchingSurahs
                parasFlow.value = bundle.matchingParas
                versesFlow.value = bundle.verseResults
                detectedLangFlow.value = bundle.detectedLanguage
            }.onFailure { e ->
                errorFlow.value = e.localizedMessage ?: "Search failed. Please check your connection."
            }
            searchingFlow.value = false
        }
    }

    fun playSearchResult(item: SearchResultItem) {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferencesFlow.first()
            val reciter = QuranReciters.findById(prefs.reciterId)
            audioPlayer.playSingleVerse(
                surahNumber = item.surahNumber,
                surahName = item.surahEnglishName,
                ayahInSurah = item.numberInSurah,
                globalAyahNumber = item.globalNumber,
                audioUrl = item.audioUrl,
                reciterName = reciter.name
            )
        }
    }

    class Factory(
        private val repository: QuranRepository,
        private val preferencesDataStore: UserPreferencesDataStore,
        private val audioPlayer: QuranAudioPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(repository, preferencesDataStore, audioPlayer) as T
        }
    }
}

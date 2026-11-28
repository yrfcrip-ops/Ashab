package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.QuranRepository
import com.example.model.ParaInfo
import com.example.model.QuranParas
import com.example.model.SurahInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RevelationFilter { ALL, MECCAN, MEDINAN }
enum class HomeBrowseMode { SURAHS, PARAS }

data class HomeUiState(
    val isLoading: Boolean = true,
    val browseMode: HomeBrowseMode = HomeBrowseMode.SURAHS,
    val surahs: List<SurahInfo> = emptyList(),
    val filteredSurahs: List<SurahInfo> = emptyList(),
    val filteredParas: List<ParaInfo> = QuranParas.all,
    val filterQuery: String = "",
    val revelationFilter: RevelationFilter = RevelationFilter.ALL,
    val preferences: UserPreferences = UserPreferences(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repository: QuranRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val browseMode = MutableStateFlow(HomeBrowseMode.SURAHS)
    private val filterQuery = MutableStateFlow("")
    private val revelationFilter = MutableStateFlow(RevelationFilter.ALL)
    private val loadingState = MutableStateFlow(true)
    private val errorState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeSurahs(),
        browseMode,
        filterQuery,
        revelationFilter,
        preferencesDataStore.preferencesFlow,
        loadingState,
        errorState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val surahs = values[0] as List<SurahInfo>
        val mode = values[1] as HomeBrowseMode
        val query = values[2] as String
        val revFilter = values[3] as RevelationFilter
        val prefs = values[4] as UserPreferences
        val loading = values[5] as Boolean
        val err = values[6] as String?

        val q = query.trim()
        val filteredSurahs = surahs.filter { surah ->
            val matchesRev = when (revFilter) {
                RevelationFilter.ALL -> true
                RevelationFilter.MECCAN -> surah.revelationType.equals("Meccan", ignoreCase = true)
                RevelationFilter.MEDINAN -> surah.revelationType.equals("Medinan", ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                surah.number.toString() == q ||
                surah.englishName.contains(q, ignoreCase = true) ||
                surah.englishTranslation.contains(q, ignoreCase = true) ||
                surah.arabicName.contains(q)
            matchesRev && matchesQuery
        }

        val filteredParas = QuranParas.all.filter { para ->
            q.isEmpty() ||
                para.number.toString() == q ||
                "para ${para.number}".contains(q, ignoreCase = true) ||
                "juz ${para.number}".contains(q, ignoreCase = true) ||
                para.englishName.contains(q, ignoreCase = true) ||
                para.hindiName.contains(q, ignoreCase = true) ||
                para.arabicName.contains(q) ||
                para.startRef.contains(q, ignoreCase = true) ||
                para.endRef.contains(q, ignoreCase = true)
        }

        HomeUiState(
            isLoading = loading && surahs.isEmpty() && mode == HomeBrowseMode.SURAHS,
            browseMode = mode,
            surahs = surahs,
            filteredSurahs = filteredSurahs,
            filteredParas = filteredParas,
            filterQuery = query,
            revelationFilter = revFilter,
            preferences = prefs,
            errorMessage = if (surahs.isEmpty()) err else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        refreshSurahs()
    }

    fun refreshSurahs() {
        viewModelScope.launch {
            loadingState.value = true
            errorState.value = null
            repository.ensureSurahsLoaded().onFailure { e ->
                errorState.value = e.localizedMessage ?: "Unable to fetch Surahs. Check internet connection."
            }
            loadingState.value = false
        }
    }

    fun setBrowseMode(mode: HomeBrowseMode) {
        browseMode.value = mode
    }

    fun updateFilterQuery(query: String) {
        filterQuery.value = query
    }

    fun setRevelationFilter(filter: RevelationFilter) {
        revelationFilter.value = filter
    }

    class Factory(
        private val repository: QuranRepository,
        private val preferencesDataStore: UserPreferencesDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, preferencesDataStore) as T
        }
    }
}

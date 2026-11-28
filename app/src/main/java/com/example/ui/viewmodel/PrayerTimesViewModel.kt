package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.PrayerRepository
import com.example.model.PrayerTimesData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PrayerTimesUiState(
    val isLoading: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val prayerData: PrayerTimesData? = null,
    val countdownText: String = "--:--:--",
    val preferences: UserPreferences = UserPreferences(),
    val errorMessage: String? = null
)

class PrayerTimesViewModel(
    private val repository: PrayerRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val isLoading = MutableStateFlow(false)
    private val hasPermission = MutableStateFlow(repository.hasLocationPermission())
    private val prayerData = MutableStateFlow<PrayerTimesData?>(null)
    private val countdownText = MutableStateFlow("--:--:--")
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PrayerTimesUiState> = combine(
        isLoading,
        hasPermission,
        prayerData,
        countdownText,
        preferencesDataStore.preferencesFlow,
        errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        PrayerTimesUiState(
            isLoading = values[0] as Boolean,
            hasLocationPermission = values[1] as Boolean,
            prayerData = values[2] as PrayerTimesData?,
            countdownText = values[3] as String,
            preferences = values[4] as UserPreferences,
            errorMessage = values[5] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrayerTimesUiState(hasLocationPermission = repository.hasLocationPermission())
    )

    init {
        refreshPermissionAndLoad()
        startCountdownTicker()
    }

    fun refreshPermissionAndLoad() {
        val granted = repository.hasLocationPermission()
        hasPermission.value = granted
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferencesFlow.first()
            if (granted) {
                loadByCurrentLocation(prefs.prayerMethodId, prefs.prayerSchoolId)
            } else if (prefs.savedCity.isNotBlank()) {
                loadByCity(prefs.savedCity, prefs.savedCountry, prefs.prayerMethodId, prefs.prayerSchoolId)
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        hasPermission.value = granted
        if (granted) {
            viewModelScope.launch {
                val prefs = preferencesDataStore.preferencesFlow.first()
                loadByCurrentLocation(prefs.prayerMethodId, prefs.prayerSchoolId)
            }
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferencesFlow.first()
            if (repository.hasLocationPermission()) {
                loadByCurrentLocation(prefs.prayerMethodId, prefs.prayerSchoolId)
            } else if (prefs.savedCity.isNotBlank()) {
                loadByCity(prefs.savedCity, prefs.savedCountry, prefs.prayerMethodId, prefs.prayerSchoolId)
            }
        }
    }

    fun loadCity(city: String, country: String) {
        if (city.isBlank()) return
        viewModelScope.launch {
            preferencesDataStore.setSavedCity(city.trim(), country.trim())
            val prefs = preferencesDataStore.preferencesFlow.first()
            loadByCity(city.trim(), country.trim(), prefs.prayerMethodId, prefs.prayerSchoolId)
        }
    }

    fun setCalculationMethod(methodId: Int) {
        viewModelScope.launch {
            preferencesDataStore.setPrayerMethod(methodId)
            val prefs = preferencesDataStore.preferencesFlow.first()
            if (repository.hasLocationPermission()) {
                loadByCurrentLocation(methodId, prefs.prayerSchoolId)
            } else if (prefs.savedCity.isNotBlank()) {
                loadByCity(prefs.savedCity, prefs.savedCountry, methodId, prefs.prayerSchoolId)
            }
        }
    }

    fun setJuristicSchool(schoolId: Int) {
        viewModelScope.launch {
            preferencesDataStore.setPrayerSchool(schoolId)
            val prefs = preferencesDataStore.preferencesFlow.first()
            if (repository.hasLocationPermission()) {
                loadByCurrentLocation(prefs.prayerMethodId, schoolId)
            } else if (prefs.savedCity.isNotBlank()) {
                loadByCity(prefs.savedCity, prefs.savedCountry, prefs.prayerMethodId, schoolId)
            }
        }
    }

    private suspend fun loadByCurrentLocation(methodId: Int, schoolId: Int) {
        isLoading.value = true
        errorMessage.value = null
        repository.fetchPrayerTimesForCurrentLocation(methodId, schoolId)
            .onSuccess { data ->
                prayerData.value = data
                updateCountdownOnce(data.nextPrayerTargetEpochMs)
            }
            .onFailure { e ->
                errorMessage.value = e.localizedMessage ?: "Could not load prayer times"
            }
        isLoading.value = false
    }

    private suspend fun loadByCity(city: String, country: String, methodId: Int, schoolId: Int) {
        isLoading.value = true
        errorMessage.value = null
        repository.fetchPrayerTimesByCity(city, country, methodId, schoolId)
            .onSuccess { data ->
                prayerData.value = data
                updateCountdownOnce(data.nextPrayerTargetEpochMs)
            }
            .onFailure { e ->
                errorMessage.value = e.localizedMessage ?: "Could not find prayer times for $city"
            }
        isLoading.value = false
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                val target = prayerData.value?.nextPrayerTargetEpochMs ?: 0L
                if (target > 0L) {
                    updateCountdownOnce(target)
                }
                delay(1000L)
            }
        }
    }

    private fun updateCountdownOnce(targetEpochMs: Long) {
        val diff = (targetEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val totalSeconds = diff / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        countdownText.value = String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    class Factory(
        private val repository: PrayerRepository,
        private val preferencesDataStore: UserPreferencesDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PrayerTimesViewModel(repository, preferencesDataStore) as T
        }
    }
}

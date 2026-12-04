package com.udarasa.app.ui.dashboard

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.location.LocationTracker
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.util.DAY_MILLIS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = true,
    val today: Long = 0L,
    val userName: String = "",
    val latestAssessment: RiskAssessment? = null,
    val airQuality: AirQuality? = null,
    val placeName: String? = null,
    val relieverUsesLast7Days: Int = 0,
    val isRefreshing: Boolean = false,
    @StringRes val airQualityMessage: Int? = null,
) {
    val showRelieverWarning: Boolean get() = relieverUsesLast7Days > RELIEVER_WARNING_THRESHOLD

    companion object {
        const val RELIEVER_WARNING_THRESHOLD = 2
    }
}

private data class RefreshState(
    val isRefreshing: Boolean = false,
    val placeName: String? = null,
    @StringRes val message: Int? = null,
)

/**
 * Ringkasan Beranda: risiko terakhir, udara terkini, dan pemakaian pelega 7 hari.
 * Data dibaca dari cache (Flow); [refreshAirQuality] memperbarui udara di latar.
 */
class DashboardViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    asthmaRepository: AsthmaRepository,
    private val airQualityRepository: AirQualityRepository,
    private val locationTracker: LocationTracker,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _refreshState = MutableStateFlow(RefreshState())

    val uiState: StateFlow<DashboardUiState> = combine(
        userPreferencesRepository.userPreferences,
        asthmaRepository.observeLatestAssessment(),
        airQualityRepository.observeLatest(),
        asthmaRepository.observeMedicationLogs(),
        _refreshState,
    ) { preferences, assessment, airQuality, medicationLogs, refresh ->
        val now = clock()
        val weekAgo = now - 7 * DAY_MILLIS
        DashboardUiState(
            isLoading = false,
            today = now,
            userName = preferences.userName,
            latestAssessment = assessment,
            airQuality = airQuality,
            placeName = refresh.placeName,
            relieverUsesLast7Days = medicationLogs.count { it.type == MedicationType.PELEGA && it.takenAt >= weekAgo },
            isRefreshing = refresh.isRefreshing,
            airQualityMessage = refresh.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardUiState(today = clock()),
    )

    init {
        refreshAirQuality()
    }

    fun refreshAirQuality() {
        if (_refreshState.value.isRefreshing) return
        _refreshState.update { it.copy(isRefreshing = true, message = null) }
        viewModelScope.launch {
            val location = locationTracker.getCurrentLocation()
            val coordinates = location?.let { it.latitude to it.longitude } ?: lastKnownCoordinates()
            if (coordinates == null) {
                _refreshState.update { it.copy(isRefreshing = false, message = R.string.air_quality_no_location) }
                return@launch
            }
            val (latitude, longitude) = coordinates
            val result = airQualityRepository.refresh(latitude, longitude)
            val placeName = locationTracker.getLocalityName(latitude, longitude)
            _refreshState.update {
                it.copy(
                    isRefreshing = false,
                    placeName = placeName ?: it.placeName,
                    message = if (result.isFailure) R.string.air_quality_error else null,
                )
            }
        }
    }

    private suspend fun lastKnownCoordinates(): Pair<Double, Double>? {
        val preferences = userPreferencesRepository.userPreferences.first()
        val latitude = preferences.lastLatitude ?: return null
        val longitude = preferences.lastLongitude ?: return null
        return latitude to longitude
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

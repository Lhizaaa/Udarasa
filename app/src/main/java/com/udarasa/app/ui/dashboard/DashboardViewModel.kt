package com.udarasa.app.ui.dashboard

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.location.LocationTracker
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.ui.airquality.noLocationMessage
import com.udarasa.app.util.DAY_MILLIS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val activityAdvice: ActivityAdvice? = null,
) {
    val showRelieverWarning: Boolean get() = relieverUsesLast7Days > MedicationType.RELIEVER_WEEKLY_LIMIT
}

private data class RefreshState(
    val isRefreshing: Boolean = false,
    val placeName: String? = null,
    @StringRes val message: Int? = null,
)

/**
 * Ringkasan Beranda: risiko terakhir, udara terkini, pemakaian pelega 7 hari, dan saran waktu aktivitas (jendela 2 jam).
 * Data dibaca dari cache (Flow); [refreshAirQuality] memperbarui udara di latar.
 */
class DashboardViewModel(
    userPreferencesRepository: UserPreferencesRepository,
    asthmaRepository: AsthmaRepository,
    private val airQualityRepository: AirQualityRepository,
    private val locationTracker: LocationTracker,
    getActivityAdviceUseCase: GetActivityAdviceUseCase,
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
    }.combine(getActivityAdviceUseCase()) { state, advice ->
        state.copy(activityAdvice = advice)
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
            val coordinates = locationTracker.getCoordinatesOrLastKnown()
            if (coordinates == null) {
                _refreshState.update { it.copy(isRefreshing = false, message = locationTracker.noLocationMessage()) }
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

    /** Pesan Snackbar sudah ditampilkan; hapus agar tidak muncul lagi saat rekomposisi. */
    fun onAirQualityMessageShown() {
        _refreshState.update { it.copy(message = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

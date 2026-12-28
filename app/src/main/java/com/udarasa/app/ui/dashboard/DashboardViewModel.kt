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
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.domain.pef.PefBaseline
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
import java.time.ZoneId

/** Data tampilan Beranda. */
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
    /** Angka tiupan terbaik sudah 6 bulan: kartu kecil "Saatnya cek ulang…" (ke Profil). */
    val pefRecheckDue: Boolean = false,
) {
    val showRelieverWarning: Boolean get() = relieverUsesLast7Days > MedicationType.RELIEVER_WEEKLY_LIMIT

    /** Kartu "Bagaimana napas Anda hari ini?" tampil bila belum pernah cek atau cek terakhir lebih dari 24 jam lalu. */
    val needsCheckIn: Boolean
        get() = latestAssessment?.let { today - it.assessedAt > DAY_MILLIS } ?: true

    /** Ada hasil cek, tetapi sudah lebih dari 24 jam: kartu status diberi label "Hasil cek terakhir · tanggal". */
    val isAssessmentStale: Boolean get() = latestAssessment != null && needsCheckIn

    /** Kategori polusi dari sub-indeks US AQI PM2.5; `null` bila belum ada data (cache lama tanpa `usAqiPm25`). */
    val airQualityCategory: AqiCategory? get() = airQuality?.usAqiPm25?.let(AqiCategory::fromUsAqi)
}

/**
 * Menyusun [DashboardUiState] dari data cache (tanpa status refresh). Dipisah dari [DashboardViewModel] agar dapat
 * diuji tanpa `LocationTracker` (butuh `Context`).
 */
internal fun buildDashboardUiState(
    preferences: UserPreferences,
    assessment: RiskAssessment?,
    airQuality: AirQuality?,
    medicationLogs: List<MedicationLog>,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): DashboardUiState {
    // Hitung pemakaian obat darurat 7 hari terakhir
    val weekAgo = now - 7 * DAY_MILLIS
    return DashboardUiState(
        isLoading = false,
        today = now,
        userName = preferences.userName,
        latestAssessment = assessment,
        airQuality = airQuality,
        relieverUsesLast7Days = medicationLogs.count { it.type == MedicationType.PELEGA && it.takenAt >= weekAgo },
        pefRecheckDue = preferences.personalBestPef != null && PefBaseline.recheckDue(preferences.bestPefUpdatedAt, now, zone),
    )
}

/** State internal penyegaran udara. */
private data class RefreshState(
    val isRefreshing: Boolean = false,
    val placeName: String? = null,
    @StringRes val message: Int? = null,
)

/**
 * Ringkasan Beranda: hasil cek terakhir (status sederhana), polusi terkini, pemakaian obat darurat 7 hari, dan saran
 * waktu aman keluar (jendela 2 jam).
 * Data dibaca dari cache (Flow); [refreshAirQuality] memperbarui udara di latar.
 *
 * Penyiap data Beranda.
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

    // Gabungkan semua sumber data jadi satu state layar
    val uiState: StateFlow<DashboardUiState> = combine(
        userPreferencesRepository.userPreferences,
        asthmaRepository.observeLatestAssessment(),
        airQualityRepository.observeLatest(),
        asthmaRepository.observeMedicationLogs(),
        _refreshState,
    ) { preferences, assessment, airQuality, medicationLogs, refresh ->
        buildDashboardUiState(preferences, assessment, airQuality, medicationLogs, now = clock()).copy(
            placeName = refresh.placeName,
            isRefreshing = refresh.isRefreshing,
            airQualityMessage = refresh.message,
        )
    // Tambahkan saran waktu keluar rumah
    }.combine(getActivityAdviceUseCase()) { state, advice ->
        state.copy(activityAdvice = advice)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DashboardUiState(today = clock()),
    )

    // Segarkan udara saat Beranda dibuka
    init {
        refreshAirQuality()
    }

    fun refreshAirQuality() {
        // Jangan segarkan dua kali bersamaan
        if (_refreshState.value.isRefreshing) return
        _refreshState.update { it.copy(isRefreshing = true, message = null) }
        viewModelScope.launch {
            // Butuh lokasi; tanpa lokasi tampilkan pesan
            val coordinates = locationTracker.getCoordinatesOrLastKnown()
            if (coordinates == null) {
                _refreshState.update { it.copy(isRefreshing = false, message = locationTracker.noLocationMessage()) }
                return@launch
            }
            val (latitude, longitude) = coordinates
            // Ambil data udara baru (gagal: pesan galat, data lama tetap tampil)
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

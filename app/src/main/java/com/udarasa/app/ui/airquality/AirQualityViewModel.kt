package com.udarasa.app.ui.airquality

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.location.LocationTracker
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.util.toLocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Ringkasan prakiraan satu hari lokal: rata-rata & maksimum PM2.5 serta AQI PM2.5 tertinggi.
 *
 * Ringkasan polusi satu hari.
 */
data class DailyForecast(
    val date: LocalDate,
    val averagePm25: Double?,
    val maxPm25: Double?,
    val maxUsAqiPm25: Int?,
)

/** Tampilan Polusi: memuat, berhasil, atau gagal. */
sealed interface AirQualityUiState {
    /** Sedang memuat. */
    data object Loading : AirQualityUiState

    /** Data siap. */
    data class Success(
        val current: AirQuality,
        val placeName: String?,
        val forecast: List<DailyForecast>,
        val isRefreshing: Boolean,
        @StringRes val messageRes: Int?,
        val activityAdvice: ActivityAdvice? = null,
        val activityDurationHours: Int = DEFAULT_ACTIVITY_DURATION_HOURS,
    ) : AirQualityUiState

    /** Gagal memuat. */
    data class Error(
        @StringRes val messageRes: Int,
        val isRefreshing: Boolean,
    ) : AirQualityUiState
}

/** Durasi jendela aktivitas bawaan (jam) dan pilihan yang diizinkan (FilterChip 1/2/3 jam). */
internal const val DEFAULT_ACTIVITY_DURATION_HOURS = 2
internal val ACTIVITY_DURATION_OPTIONS = 1..3

/**
 * Saran aktivitas untuk durasi terpilih: setiap durasi baru membatalkan perhitungan lama ([flatMapLatest]),
 * jadi saran langsung dihitung ulang saat FilterChip diganti.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun activityAdviceFlow(
    durations: Flow<Int>,
    getActivityAdvice: GetActivityAdviceUseCase,
): Flow<ActivityAdvice> = durations.distinctUntilChanged().flatMapLatest { getActivityAdvice(it) }

/**
 * Pesan saat semua sumber lokasi kosong: izin belum diberikan → ajakan memberi izin; izin ada → minta mengaktifkan
 * Lokasi perangkat (bukan meminta izin lagi, yang menyesatkan bila izin sudah diberikan).
 */
@StringRes
internal fun LocationTracker.noLocationMessage(): Int =
    if (hasLocationPermission()) R.string.air_quality_no_location else R.string.air_quality_no_location_permission

/** Status penyegaran data udara. */
internal data class AirQualityRefreshState(
    val isRefreshing: Boolean = false,
    val hasAttempted: Boolean = false,
    val placeName: String? = null,
    @StringRes val errorRes: Int? = null,
    @StringRes val messageRes: Int? = null,
)

/**
 * Layar kualitas udara (offline-first): UI selalu menampilkan cache Room; [refresh] mengambil data baru di latar.
 * Kegagalan jaringan menjadi pesan Snackbar sementara cache tetap tampil; tanpa cache barulah state [AirQualityUiState.Error].
 *
 * Penyiap data layar Polusi.
 */
class AirQualityViewModel(
    private val airQualityRepository: AirQualityRepository,
    private val locationTracker: LocationTracker,
    getActivityAdviceUseCase: GetActivityAdviceUseCase,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val _refreshState = MutableStateFlow(AirQualityRefreshState())
    private val _activityDuration = MutableStateFlow(DEFAULT_ACTIVITY_DURATION_HOURS)

    // Gabungkan data udara, prakiraan, status segar, dan saran waktu keluar
    val uiState: StateFlow<AirQualityUiState> = combine(
        airQualityRepository.observeLatest(),
        airQualityRepository.observeForecast(),
        _refreshState,
        activityAdviceFlow(_activityDuration, getActivityAdviceUseCase),
        _activityDuration,
    ) { latest, forecast, refresh, advice, duration ->
        toAirQualityUiState(latest, forecast, refresh, clock().toLocalDate(zone), zone, advice, duration)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AirQualityUiState.Loading,
    )

    // Segarkan data saat layar dibuka
    init {
        refresh()
    }

    fun refresh() {
        // Jangan segarkan dua kali bersamaan
        if (_refreshState.value.isRefreshing) return
        _refreshState.update { it.copy(isRefreshing = true, messageRes = null) }
        viewModelScope.launch {
            // Butuh lokasi; tanpa lokasi tampilkan pesan
            val coordinates = locationTracker.getCoordinatesOrLastKnown()
            if (coordinates == null) {
                _refreshState.update {
                    it.copy(
                        isRefreshing = false,
                        hasAttempted = true,
                        errorRes = locationTracker.noLocationMessage(),
                        messageRes = locationTracker.noLocationMessage(),
                    )
                }
                return@launch
            }
            val (latitude, longitude) = coordinates
            // Ambil data baru; gagal = pesan galat, data lama tetap tampil
            val result = airQualityRepository.refresh(latitude, longitude)
            val placeName = locationTracker.getLocalityName(latitude, longitude)
            _refreshState.update {
                it.copy(
                    isRefreshing = false,
                    hasAttempted = true,
                    placeName = placeName ?: it.placeName,
                    errorRes = if (result.isFailure) R.string.air_quality_error else null,
                    messageRes = if (result.isFailure) R.string.air_quality_error else null,
                )
            }
        }
    }

    /** Ganti durasi jendela aktivitas (1–3 jam); nilai lain diabaikan. Hanya state ViewModel, tidak disimpan. */
    fun onActivityDurationChange(hours: Int) {
        if (hours in ACTIVITY_DURATION_OPTIONS) _activityDuration.value = hours
    }

    /** Snackbar sudah tampil; hapus pesan agar tidak muncul lagi. */
    fun onMessageShown() {
        _refreshState.update { it.copy(messageRes = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/**
 * Cache ada → Success (pesan error hanya untuk Snackbar). Tanpa cache: belum pernah mencoba → Loading,
 * sudah mencoba dan gagal → Error (dengan tombol coba lagi).
 */
internal fun toAirQualityUiState(
    latest: AirQuality?,
    forecast: List<AirQuality>,
    refresh: AirQualityRefreshState,
    today: LocalDate,
    zone: ZoneId,
    activityAdvice: ActivityAdvice? = null,
    activityDurationHours: Int = DEFAULT_ACTIVITY_DURATION_HOURS,
): AirQualityUiState = when {
    latest != null -> AirQualityUiState.Success(
        current = latest,
        placeName = refresh.placeName,
        forecast = forecast.toDailyForecasts(today, zone),
        isRefreshing = refresh.isRefreshing,
        messageRes = refresh.messageRes,
        activityAdvice = activityAdvice,
        activityDurationHours = activityDurationHours,
    )
    refresh.hasAttempted -> AirQualityUiState.Error(
        messageRes = refresh.errorRes ?: R.string.air_quality_error,
        isRefreshing = refresh.isRefreshing,
    )
    else -> AirQualityUiState.Loading
}

/** Kelompokkan prakiraan per jam menjadi [days] hari lokal mulai [today]; nilai null diabaikan. */
internal fun List<AirQuality>.toDailyForecasts(today: LocalDate, zone: ZoneId, days: Int = 5): List<DailyForecast> {
    // Kelompokkan prakiraan per tanggal, ambil rata-rata dan maksimum
    val byDate = groupBy { it.observedAt.toLocalDate(zone) }
    return (0 until days).mapNotNull { offset ->
        val date = today.plusDays(offset.toLong())
        val entries = byDate[date] ?: return@mapNotNull null
        val pm25Values = entries.mapNotNull { it.pm25 }
        DailyForecast(
            date = date,
            averagePm25 = pm25Values.takeIf { it.isNotEmpty() }?.average(),
            maxPm25 = pm25Values.maxOrNull(),
            maxUsAqiPm25 = entries.mapNotNull { it.usAqiPm25 }.maxOrNull(),
        )
    }
}

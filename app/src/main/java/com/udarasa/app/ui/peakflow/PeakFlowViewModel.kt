package com.udarasa.app.ui.peakflow

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.domain.pef.PefBaseline
import com.udarasa.app.ui.onboarding.OnboardingViewModel
import com.udarasa.app.util.toLocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Tiupan tertinggi pada satu hari. [percentOfBest] dipakai di mode biasa (warna zona),
 * [bestValueLpm] di mode mencari angka terbaik (batang netral, L/menit). `null` bila hari itu tidak ada catatan.
 *
 * Tiupan tertinggi satu hari.
 */
data class DailyPeakFlow(val date: LocalDate, val percentOfBest: Double?, val bestValueLpm: Int? = null)

/**
 * Kemajuan pencarian angka terbaik.
 *
 * Kemajuan pencarian angka terbaik.
 */
data class BaselineProgress(
    val day: Int,
    val bestSoFar: Int?,
    val morningDone: Boolean,
    val eveningDone: Boolean,
    val recordedDays: List<DailyPeakFlow>,
)

/**
 * Tawaran "Tiupan tertinggi Anda sejauh ini".
 *
 * Tawaran memperbarui angka terbaik.
 */
data class NewBestOffer(val valueLpm: Int, val previousLpm: Int)

/** Data tampilan tiupan napas. */
data class PeakFlowUiState(
    val isLoading: Boolean = true,
    val personalBestPef: Int? = null,
    val lastSevenDays: List<DailyPeakFlow> = emptyList(),
    val baseline: BaselineProgress? = null,
    val isMorningNow: Boolean = true,
    val isSaving: Boolean = false,
    val savedEventId: Long? = null,
    val newBestOffer: NewBestOffer? = null,
    val bestUpdatedLpm: Int? = null,
    @StringRes val errorRes: Int? = null,
) {
    val isSearchingBest: Boolean get() = baseline != null
}

/** State internal penyimpanan. */
private data class SaveState(
    val isSaving: Boolean = false,
    val savedEventId: Long? = null,
    val newBestOffer: NewBestOffer? = null,
    val bestUpdatedLpm: Int? = null,
    @StringRes val errorRes: Int? = null,
)

/**
 * Pencatatan tiupan napas. %PEF dan zona saat mengetik dihitung di layar (derivedStateOf); ViewModel menyimpan
 * nilai dan menyediakan ringkasan 7 hari. Bila angka terbaik belum ada tetapi pencarian berjalan,
 * tiupan tetap disimpan tanpa zona dan pencarian diselesaikan
 * di sini (saat layar dibuka dan setelah simpan) memakai aturan [PefBaseline] — tanpa worker tambahan.
 *
 * Penyiap data tiupan napas.
 */
class PeakFlowViewModel(
    private val asthmaRepository: AsthmaRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val _saveState = MutableStateFlow(SaveState())

    // Gabungkan pengaturan, catatan, dan status simpan jadi satu state
    val uiState: StateFlow<PeakFlowUiState> = combine(
        userPreferencesRepository.userPreferences,
        asthmaRepository.observePeakFlows(),
        _saveState,
    ) { preferences, readings, save ->
        val now = clock()
        PeakFlowUiState(
            isLoading = false,
            personalBestPef = preferences.personalBestPef,
            lastSevenDays = readings.toLastSevenDays(now.toLocalDate(zone), zone, preferences.personalBestPef),
            baseline = preferences.baselineProgress(readings, now),
            isMorningNow = PefBaseline.isMorning(now, zone),
            isSaving = save.isSaving,
            savedEventId = save.savedEventId,
            newBestOffer = save.newBestOffer,
            bestUpdatedLpm = save.bestUpdatedLpm,
            errorRes = save.errorRes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PeakFlowUiState(),
    )

    // Saat layar dibuka, selesaikan pencarian angka terbaik bila sudah cukup
    init {
        viewModelScope.launch {
            try {
                finalizeBaselineIfComplete()?.let { best -> _saveState.update { it.copy(bestUpdatedLpm = best) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveState.update { it.copy(errorRes = R.string.error_save_failed) }
            }
        }
    }

    fun save(valueLpm: Int) {
        if (_saveState.value.isSaving) return
        // Tolak angka di luar rentang wajar
        if (valueLpm !in OnboardingViewModel.PEF_RANGE) {
            _saveState.update { it.copy(errorRes = R.string.error_pef_invalid) }
            return
        }
        _saveState.update { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                val preferences = userPreferencesRepository.userPreferences.first()
                val personalBest = preferences.personalBestPef
                val baselineStartedAt = preferences.pefBaselineStartedAt
                when {
                    // Sudah punya angka terbaik: simpan, tawarkan perbarui bila lebih tinggi
                    personalBest != null -> {
                        val id = asthmaRepository.savePeakFlow(valueLpm, personalBest)
                        val offer = NewBestOffer(valueLpm, personalBest).takeIf { PefBaseline.isNewBest(valueLpm, personalBest) }
                        _saveState.update { it.copy(isSaving = false, savedEventId = id, newBestOffer = offer) }
                    }
                    // Sedang mencari angka terbaik: simpan tanpa zona, lalu cek apakah selesai
                    baselineStartedAt != null -> {
                        val bestSoFar = PefBaseline.bestSoFar(asthmaRepository.observePeakFlows().first(), baselineStartedAt)
                        val id = asthmaRepository.savePeakFlow(valueLpm, maxOf(bestSoFar ?: valueLpm, valueLpm))
                        val completedBest = finalizeBaselineIfComplete()
                        _saveState.update {
                            it.copy(isSaving = false, savedEventId = id, bestUpdatedLpm = completedBest ?: it.bestUpdatedLpm)
                        }
                    }
                    // Belum punya angka terbaik dan tidak sedang mencari
                    else -> _saveState.update { it.copy(isSaving = false, errorRes = R.string.peak_flow_no_best_body) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveState.update { it.copy(isSaving = false, errorRes = R.string.error_save_failed) }
            }
        }
    }

    /** "Ya, perbarui": tiupan baru menjadi angka terbaik dan tanggal cek ulang dimulai lagi. */
    fun acceptNewBest() {
        val offer = _saveState.value.newBestOffer ?: return
        _saveState.update { it.copy(newBestOffer = null) }
        viewModelScope.launch {
            try {
                userPreferencesRepository.setPersonalBestPef(offer.valueLpm, clock())
                _saveState.update { it.copy(bestUpdatedLpm = offer.valueLpm) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveState.update { it.copy(errorRes = R.string.error_save_failed) }
            }
        }
    }

    fun dismissNewBest() {
        _saveState.update { it.copy(newBestOffer = null) }
    }

    fun onBestUpdatedShown() {
        _saveState.update { it.copy(bestUpdatedLpm = null) }
    }

    fun onSavedEventConsumed() {
        _saveState.update { it.copy(savedEventId = null) }
    }

    fun onErrorShown() {
        _saveState.update { it.copy(errorRes = null) }
    }

    /** Menyelesaikan pencarian bila aturan [PefBaseline.isComplete] terpenuhi; mengembalikan angka terbaik baru. */
    private suspend fun finalizeBaselineIfComplete(): Int? {
        val preferences = userPreferencesRepository.userPreferences.first()
        if (!preferences.isSearchingBestPef) return null
        val startedAt = preferences.pefBaselineStartedAt ?: return null
        val readings = PefBaseline.readingsSince(asthmaRepository.observePeakFlows().first(), startedAt)
        val now = clock()
        // Belum cukup hari atau catatan: lanjut mencari
        if (!PefBaseline.isComplete(startedAt, now, readings.size, zone)) return null
        // Angka terbaik = tiupan tertinggi selama pencarian
        val best = readings.maxOfOrNull { it.valueLpm } ?: return null
        userPreferencesRepository.setPersonalBestPef(best, now)
        return best
    }

    private fun UserPreferences.baselineProgress(readings: List<PeakFlowReading>, now: Long): BaselineProgress? {
        if (!isSearchingBestPef) return null
        val startedAt = pefBaselineStartedAt ?: return null
        val since = PefBaseline.readingsSince(readings, startedAt)
        val today = now.toLocalDate(zone)
        val todayReadings = since.filter { it.measuredAt.toLocalDate(zone) == today }
        return BaselineProgress(
            day = PefBaseline.dayIndex(startedAt, now, zone),
            bestSoFar = since.maxOfOrNull { it.valueLpm },
            morningDone = todayReadings.any { PefBaseline.isMorning(it.measuredAt, zone) },
            eveningDone = todayReadings.any { !PefBaseline.isMorning(it.measuredAt, zone) },
            recordedDays = since.toRecordedDays(zone),
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/**
 * Tujuh hari berurutan berakhir di [today]; tiap hari memakai tiupan tertinggi hari itu. Bila [currentBest] ada,
 * persentase dihitung terhadap angka terbaik saat ini (sama seperti penilaian), jika tidak memakai nilai tersimpan.
 */
internal fun List<PeakFlowReading>.toLastSevenDays(
    today: LocalDate,
    zone: ZoneId,
    currentBest: Int? = null,
): List<DailyPeakFlow> {
    val bestPerDay = groupBy { it.measuredAt.toLocalDate(zone) }
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val dayReadings = bestPerDay[date]
        val maxValue = dayReadings?.maxOf { it.valueLpm }
        val percent = when {
            dayReadings == null -> null
            currentBest != null && maxValue != null -> maxValue * 100.0 / currentBest
            else -> dayReadings.maxOf { it.percentOfBest }
        }
        DailyPeakFlow(date = date, percentOfBest = percent, bestValueLpm = maxValue)
    }
}

/** Hanya hari yang punya catatan (urut lama → baru), maksimal [limit] hari terakhir — grafik "Catatan {n} hari". */
internal fun List<PeakFlowReading>.toRecordedDays(zone: ZoneId, limit: Int = 7): List<DailyPeakFlow> =
    groupBy { it.measuredAt.toLocalDate(zone) }
        .toSortedMap()
        .map { (date, readings) -> DailyPeakFlow(date = date, percentOfBest = null, bestValueLpm = readings.maxOf { it.valueLpm }) }
        .takeLast(limit)

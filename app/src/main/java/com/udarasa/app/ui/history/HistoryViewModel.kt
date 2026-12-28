package com.udarasa.app.ui.history

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.util.toLocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Kelompok waktu daftar riwayat; minggu dimulai hari Senin.
 *
 * Kelompok waktu riwayat.
 */
enum class HistoryPeriod(@StringRes val labelRes: Int) {
    THIS_WEEK(R.string.history_this_week),
    LAST_WEEK(R.string.history_last_week),
    EARLIER(R.string.history_earlier),
}

/** Satu kelompok riwayat. */
data class HistorySection(val period: HistoryPeriod, val items: List<RiskAssessment>)

/** Data tampilan Riwayat. */
data class HistoryUiState(
    val isLoading: Boolean = true,
    val filter: RiskLevel? = null,
    val sections: List<HistorySection> = emptyList(),
    val totalCount: Int = 0,
    val pendingDelete: RiskAssessment? = null,
    @StringRes val messageRes: Int? = null,
)

/** State internal: saringan dan hapus. */
private data class HistoryControls(
    val filter: RiskLevel? = null,
    val pendingDeleteId: Long? = null,
    @StringRes val messageRes: Int? = null,
)

/**
 * Riwayat penilaian risiko: terbaru lebih dulu, dapat disaring per [RiskLevel], dikelompokkan per minggu.
 * Penghapusan dua langkah (minta → konfirmasi) agar data tidak hilang karena salah geser.
 *
 * Penyiap data Riwayat.
 */
class HistoryViewModel(
    private val asthmaRepository: AsthmaRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val _controls = MutableStateFlow(HistoryControls())

    val uiState: StateFlow<HistoryUiState> = combine(
        asthmaRepository.observeAssessments(),
        _controls,
    ) { assessments, controls ->
        // Terbaru dulu, lalu saring sesuai pilihan level
        val sorted = assessments.sortedByDescending { it.assessedAt }
        val filtered = controls.filter?.let { level -> sorted.filter { it.riskLevel == level } } ?: sorted
        HistoryUiState(
            isLoading = false,
            filter = controls.filter,
            sections = filtered.toHistorySections(clock().toLocalDate(zone), zone),
            totalCount = sorted.size,
            pendingDelete = controls.pendingDeleteId?.let { id -> sorted.firstOrNull { it.id == id } },
            messageRes = controls.messageRes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HistoryUiState(),
    )

    fun onFilterChange(level: RiskLevel?) {
        _controls.update { it.copy(filter = level) }
    }

    // Hapus dua langkah: minta dulu, lalu konfirmasi
    fun requestDelete(id: Long) {
        _controls.update { it.copy(pendingDeleteId = id) }
    }

    fun cancelDelete() {
        _controls.update { it.copy(pendingDeleteId = null) }
    }

    fun confirmDelete() {
        // Tidak ada yang menunggu hapus: berhenti
        val id = _controls.value.pendingDeleteId ?: return
        _controls.update { it.copy(pendingDeleteId = null) }
        viewModelScope.launch {
            try {
                asthmaRepository.deleteAssessment(id)
                _controls.update { it.copy(messageRes = R.string.history_deleted) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _controls.update { it.copy(messageRes = R.string.error_save_failed) }
            }
        }
    }

    fun onMessageShown() {
        _controls.update { it.copy(messageRes = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** Kelompokkan daftar (sudah terurut) ke minggu ini, minggu lalu, dan sebelumnya; kelompok kosong dilewati. */
internal fun List<RiskAssessment>.toHistorySections(today: LocalDate, zone: ZoneId): List<HistorySection> {
    // Batas minggu (mulai Senin) untuk pengelompokan
    val thisWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val lastWeekStart = thisWeekStart.minusWeeks(1)
    // Kelompok: minggu ini, minggu lalu, sebelumnya
    return groupBy { assessment ->
        val date = assessment.assessedAt.toLocalDate(zone)
        when {
            !date.isBefore(thisWeekStart) -> HistoryPeriod.THIS_WEEK
            !date.isBefore(lastWeekStart) -> HistoryPeriod.LAST_WEEK
            else -> HistoryPeriod.EARLIER
        }
    }.toSortedMap().map { (period, items) -> HistorySection(period, items) }
}

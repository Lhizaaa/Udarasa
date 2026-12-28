package com.udarasa.app.ui.medication

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.util.DAY_MILLIS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Data tampilan layar obat. */
data class MedicationUiState(
    val isLoading: Boolean = true,
    val recentLogs: List<MedicationLog> = emptyList(),
    val relieverUsesLast7Days: Int = 0,
    val isSaving: Boolean = false,
    val savedEventId: Long? = null,
    @StringRes val errorRes: Int? = null,
) {
    val showRelieverWarning: Boolean get() = relieverUsesLast7Days > MedicationType.RELIEVER_WEEKLY_LIMIT
}

/** State internal penyimpanan. */
private data class LogState(
    val isSaving: Boolean = false,
    val savedEventId: Long? = null,
    @StringRes val errorRes: Int? = null,
)

/**
 * Pencatatan obat pengontrol/pelega. Pemakaian pelega 7 hari terakhir dihitung dari Flow log
 * sehingga peringatan "> 2×/minggu" langsung muncul setelah mencatat.
 *
 * Penyiap data layar obat.
 */
class MedicationViewModel(
    private val asthmaRepository: AsthmaRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _logState = MutableStateFlow(LogState())

    val uiState: StateFlow<MedicationUiState> = combine(
        asthmaRepository.observeMedicationLogs(),
        _logState,
    ) { logs, logState ->
        // Hanya catatan 7 hari terakhir
        val weekAgo = clock() - 7 * DAY_MILLIS
        val recent = logs.filter { it.takenAt >= weekAgo }.sortedByDescending { it.takenAt }
        MedicationUiState(
            isLoading = false,
            recentLogs = recent,
            // Jumlah obat darurat, untuk peringatan lebih dari 2x per minggu
            relieverUsesLast7Days = recent.count { it.type == MedicationType.PELEGA },
            isSaving = logState.isSaving,
            savedEventId = logState.savedEventId,
            errorRes = logState.errorRes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MedicationUiState(),
    )

    fun log(type: MedicationType, puffs: Int, note: String) {
        // Cegah simpan ganda
        if (_logState.value.isSaving) return
        _logState.update { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                val id = asthmaRepository.logMedication(
                    type = type,
                    // Jumlah semprotan dibatasi 1-10
                    puffs = puffs.coerceIn(PUFFS_RANGE),
                    // Catatan kosong disimpan sebagai tidak ada
                    note = note.trim().ifBlank { null },
                )
                _logState.update { LogState(savedEventId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _logState.update { LogState(errorRes = R.string.error_save_failed) }
            }
        }
    }

    fun onSavedEventConsumed() {
        _logState.update { it.copy(savedEventId = null) }
    }

    fun onErrorShown() {
        _logState.update { it.copy(errorRes = null) }
    }

    companion object {
        val PUFFS_RANGE = 1..10
        const val MAX_NOTE_LENGTH = 60
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

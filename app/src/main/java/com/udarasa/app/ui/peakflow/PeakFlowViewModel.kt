package com.udarasa.app.ui.peakflow

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.PeakFlowReading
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

/** %PEF tertinggi pada satu hari; `null` bila hari itu tidak ada catatan. */
data class DailyPeakFlow(val date: LocalDate, val percentOfBest: Double?)

data class PeakFlowUiState(
    val isLoading: Boolean = true,
    val personalBestPef: Int? = null,
    val lastSevenDays: List<DailyPeakFlow> = emptyList(),
    val isSaving: Boolean = false,
    val savedEventId: Long? = null,
    @StringRes val errorRes: Int? = null,
)

private data class SaveState(
    val isSaving: Boolean = false,
    val savedEventId: Long? = null,
    @StringRes val errorRes: Int? = null,
)

/**
 * Pencatatan arus puncak ekspirasi. %PEF dan zona saat mengetik dihitung di layar (derivedStateOf);
 * ViewModel menyimpan nilai dengan PEF terbaik saat ini dan menyediakan ringkasan 7 hari.
 */
class PeakFlowViewModel(
    private val asthmaRepository: AsthmaRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val _saveState = MutableStateFlow(SaveState())

    val uiState: StateFlow<PeakFlowUiState> = combine(
        userPreferencesRepository.userPreferences,
        asthmaRepository.observePeakFlows(),
        _saveState,
    ) { preferences, readings, save ->
        PeakFlowUiState(
            isLoading = false,
            personalBestPef = preferences.personalBestPef,
            lastSevenDays = readings.toLastSevenDays(clock().toLocalDate(zone), zone),
            isSaving = save.isSaving,
            savedEventId = save.savedEventId,
            errorRes = save.errorRes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PeakFlowUiState(),
    )

    fun save(valueLpm: Int) {
        if (_saveState.value.isSaving) return
        if (valueLpm !in OnboardingViewModel.PEF_RANGE) {
            _saveState.update { it.copy(errorRes = R.string.error_pef_invalid) }
            return
        }
        _saveState.update { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                val personalBest = userPreferencesRepository.userPreferences.first().personalBestPef
                if (personalBest == null) {
                    _saveState.update { SaveState(errorRes = R.string.peak_flow_no_best_body) }
                    return@launch
                }
                val id = asthmaRepository.savePeakFlow(valueLpm, personalBest)
                _saveState.update { SaveState(savedEventId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _saveState.update { SaveState(errorRes = R.string.error_save_failed) }
            }
        }
    }

    fun onSavedEventConsumed() {
        _saveState.update { it.copy(savedEventId = null) }
    }

    fun onErrorShown() {
        _saveState.update { it.copy(errorRes = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** Tujuh hari berurutan berakhir di [today]; tiap hari memakai %PEF tertinggi hari itu. */
internal fun List<PeakFlowReading>.toLastSevenDays(today: LocalDate, zone: ZoneId): List<DailyPeakFlow> {
    val bestPerDay = groupBy { it.measuredAt.toLocalDate(zone) }
        .mapValues { (_, readings) -> readings.maxOf { it.percentOfBest } }
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        DailyPeakFlow(date = date, percentOfBest = bestPerDay[date])
    }
}

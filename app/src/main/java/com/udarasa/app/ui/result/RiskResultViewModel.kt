package com.udarasa.app.ui.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.evaluator.RECOMMENDATION_DISCLAIMER
import com.udarasa.app.domain.model.DecisionStep
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.ui.navigation.Screen
import com.udarasa.app.ui.simple.SimpleReason
import com.udarasa.app.ui.simple.showEmergencyBanner
import com.udarasa.app.ui.simple.simpleReasons
import com.udarasa.app.ui.simple.simpleSteps
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/**
 * [steps] (resource id langkah), [showEmergencyBanner], dan [reasons] adalah tampilan sederhana (tanpa angka); [decisionSteps], [otherReasons] (catatan hasil versi lama),
 * dan [recommendations] (teks domain) hanya ditampilkan saat Detail perhitungan menyala.
 *
 * Data tampilan Hasil Cek.
 */
data class RiskResultUiState(
    val isLoading: Boolean = true,
    val assessment: RiskAssessment? = null,
    val steps: List<Int> = emptyList(),
    val showEmergencyBanner: Boolean = false,
    val reasons: List<SimpleReason> = emptyList(),
    val decisionSteps: List<DecisionStep> = emptyList(),
    val otherReasons: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
)

/**
 * Menampilkan satu hasil cek tersimpan (id dari argumen rute) dalam bahasa sederhana: status, langkah, dan alasan.
 * [isSearchingBestPef] (dari preferensi) mengganti alasan tiupan "Belum diukur" menjadi "Sedang mencari angka terbaik".
 * Sejak Tahap 13B layar ini tidak memanggil AI; penjelasan dibuka lewat tombol "Tanya Asisten" (tab Asisten).
 *
 * Penyiap layar Hasil Cek.
 */
class RiskResultViewModel(
    savedStateHandle: SavedStateHandle,
    asthmaRepository: AsthmaRepository,
    isSearchingBestPef: Flow<Boolean> = flowOf(false),
) : ViewModel() {

    private val assessmentId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.RiskResult.ARG_ASSESSMENT_ID)) {
        "Argumen ${Screen.RiskResult.ARG_ASSESSMENT_ID} wajib ada untuk layar hasil."
    }

    val uiState: StateFlow<RiskResultUiState> = combine(asthmaRepository.observeAssessment(assessmentId), isSearchingBestPef) { assessment, searching ->
        assessment.toRiskResultUiState(searchingBestPef = searching)
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = RiskResultUiState(),
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

internal fun RiskAssessment?.toRiskResultUiState(searchingBestPef: Boolean = false): RiskResultUiState {
    if (this == null) return RiskResultUiState(isLoading = false)
    val parsed = firedRules.map { it to DecisionStep.fromText(it) }
    return RiskResultUiState(
        isLoading = false,
        assessment = this,
        steps = simpleSteps(riskLevel, actionZone, pm25),
        showEmergencyBanner = showEmergencyBanner(actionZone, riskLevel),
        reasons = simpleReasons(controlLevel, actionZone, pm25, searchingBestPef),
        decisionSteps = parsed.mapNotNull { it.second },
        otherReasons = parsed.filter { it.second == null }.map { it.first },
        recommendations = recommendations.filterNot { it == RECOMMENDATION_DISCLAIMER },
    )
}

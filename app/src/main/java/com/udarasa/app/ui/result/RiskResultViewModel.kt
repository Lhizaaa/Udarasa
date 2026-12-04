package com.udarasa.app.ui.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.evaluator.RECOMMENDATION_DISCLAIMER
import com.udarasa.app.domain.fuzzy.FiredRule
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.ui.navigation.Screen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class RiskResultUiState(
    val isLoading: Boolean = true,
    val assessment: RiskAssessment? = null,
    val rules: List<FiredRule> = emptyList(),
    val otherReasons: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
)

/** Menampilkan satu asesmen tersimpan (id dari argumen rute) beserta aturan fuzzy yang aktif. */
class RiskResultViewModel(
    savedStateHandle: SavedStateHandle,
    asthmaRepository: AsthmaRepository,
) : ViewModel() {

    private val assessmentId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.RiskResult.ARG_ASSESSMENT_ID)) {
        "Argumen ${Screen.RiskResult.ARG_ASSESSMENT_ID} wajib ada untuk layar hasil."
    }

    val uiState: StateFlow<RiskResultUiState> = asthmaRepository.observeAssessment(assessmentId)
        .map { it.toRiskResultUiState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = RiskResultUiState(),
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private val FIRED_RULE_PATTERN = Regex("""^(R\d+): JIKA (.+) MAKA risiko (\w+) \(α=([\d.,]+)\)$""")

/**
 * Mengurai kembali teks aturan yang tersimpan ("R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)")
 * menjadi [FiredRule] dengan deskripsi ringkas "Kontrol SEBAGIAN & PM2.5 SEDANG". `null` bila formatnya lain (mis. GINA).
 */
internal fun parseFiredRule(text: String): FiredRule? {
    val match = FIRED_RULE_PATTERN.matchEntire(text.trim()) ?: return null
    val (id, condition, consequent, alpha) = match.destructured
    val strength = alpha.replace(',', '.').toDoubleOrNull() ?: return null
    val description = condition.replace(" DAN ", " & ").replaceFirstChar { it.uppercaseChar() }
    return FiredRule(ruleId = id, strength = strength, consequent = consequent, description = description)
}

internal fun RiskAssessment?.toRiskResultUiState(): RiskResultUiState {
    if (this == null) return RiskResultUiState(isLoading = false)
    val parsed = firedRules.map { it to parseFiredRule(it) }
    return RiskResultUiState(
        isLoading = false,
        assessment = this,
        rules = parsed.mapNotNull { it.second }.sortedByDescending { it.strength },
        otherReasons = parsed.filter { it.second == null }.map { it.first },
        recommendations = recommendations.filterNot { it == RECOMMENDATION_DISCLAIMER },
    )
}

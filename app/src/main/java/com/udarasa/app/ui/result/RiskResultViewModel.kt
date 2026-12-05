package com.udarasa.app.ui.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AssistantRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.evaluator.RECOMMENDATION_DISCLAIMER
import com.udarasa.app.domain.fuzzy.FiredRule
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.ui.components.AiExplanationState
import com.udarasa.app.ui.navigation.Screen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RiskResultUiState(
    val isLoading: Boolean = true,
    val assessment: RiskAssessment? = null,
    val rules: List<FiredRule> = emptyList(),
    val otherReasons: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val aiExplanation: AiExplanationState = AiExplanationState.Idle,
    val isOffline: Boolean = false,
    val needsAiConsent: Boolean = false,
)

/**
 * Menampilkan satu asesmen tersimpan (id dari argumen rute) beserta aturan fuzzy yang aktif, dan penjelasan AI-nya.
 * Penjelasan yang sudah tersimpan (`aiExplanation`) dibaca saat layar dibuka tanpa memanggil AI; AI hanya dipanggil
 * bila pengguna menekan "Jelaskan", sedang online, dan sudah memberi persetujuan data.
 */
class RiskResultViewModel(
    savedStateHandle: SavedStateHandle,
    asthmaRepository: AsthmaRepository,
    private val assistantRepository: AssistantRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    isOnline: Flow<Boolean>,
) : ViewModel() {

    private val assessmentId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.RiskResult.ARG_ASSESSMENT_ID)) {
        "Argumen ${Screen.RiskResult.ARG_ASSESSMENT_ID} wajib ada untuk layar hasil."
    }

    private val _explanation = MutableStateFlow<AiExplanationState>(AiExplanationState.Idle)

    private val consentGiven: StateFlow<Boolean> = userPreferencesRepository.userPreferences
        .map { it.aiConsentGiven }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = false)

    private val isOnlineState: StateFlow<Boolean> =
        isOnline.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = true)

    val uiState: StateFlow<RiskResultUiState> = combine(
        asthmaRepository.observeAssessment(assessmentId),
        _explanation,
        isOnlineState,
        consentGiven,
    ) { assessment, explanation, online, consent ->
        assessment.toRiskResultUiState().copy(
            aiExplanation = explanation,
            isOffline = !online,
            needsAiConsent = !consent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = RiskResultUiState(),
    )

    init {
        viewModelScope.launch {
            val cached = loadCachedExplanation() ?: return@launch
            _explanation.update { current -> if (current == AiExplanationState.Idle) AiExplanationState.Ready(cached) else current }
        }
    }

    /** Membuat penjelasan AI (atau memakai cache). Tanpa persetujuan/offline tidak ada data yang dikirim. */
    fun explain() {
        if (consentGiven.value) startExplaining()
    }

    /** Dipanggil dari tombol "Setuju" pada dialog persetujuan: simpan persetujuan lalu langsung buat penjelasan. */
    fun giveAiConsentAndExplain() {
        viewModelScope.launch {
            userPreferencesRepository.setAiConsentGiven(true)
            startExplaining()
        }
    }

    private fun startExplaining() {
        val current = _explanation.value
        if (current is AiExplanationState.Loading || current is AiExplanationState.Ready || !isOnlineState.value) return
        _explanation.value = AiExplanationState.Loading
        viewModelScope.launch {
            val result = try {
                assistantRepository.explainAssessment(assessmentId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            _explanation.value = result.fold(
                onSuccess = { AiExplanationState.Ready(it) },
                onFailure = { AiExplanationState.Failed },
            )
        }
    }

    private suspend fun loadCachedExplanation(): String? = try {
        assistantRepository.getCachedExplanation(assessmentId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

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

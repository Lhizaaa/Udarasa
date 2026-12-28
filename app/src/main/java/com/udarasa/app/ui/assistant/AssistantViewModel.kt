package com.udarasa.app.ui.assistant

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AssistantRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.ui.navigation.Screen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State layar Asisten. [contextAssessment] = penilaian yang dibahas (argumen rute) atau penilaian terakhir,
 * ditampilkan sebagai baris konteks agar pengguna tahu data apa yang dipakai asisten.
 *
 * Data tampilan layar Asisten.
 */
data class AssistantUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isSending: Boolean = false,
    val isDemoMode: Boolean = false,
    val needsConsent: Boolean = false,
    val isOffline: Boolean = false,
    @StringRes val errorMessage: Int? = null,
    val contextAssessment: RiskAssessment? = null,
) {
    val canSend: Boolean get() = !isSending && !isOffline && !needsConsent
}

/** State internal: ketikan dan status kirim. */
private data class AssistantControls(
    val input: String = "",
    val isSending: Boolean = false,
    @StringRes val errorMessage: Int? = null,
)

/**
 * ViewModel "Asisten Udarasa": meneruskan pertanyaan ke [AssistantRepository] (yang menangani darurat & persetujuan)
 * dan mengirim prompt dari argumen rute tepat sekali — prompt dihapus dari [SavedStateHandle] sebelum dikirim,
 * sehingga rekomposisi, rotasi, maupun pemulihan proses tidak mengirim ulang.
 *
 * Penghubung layar Asisten ke repository.
 */
class AssistantViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val assistantRepository: AssistantRepository,
    asthmaRepository: AsthmaRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    aiChatClient: AiChatClient,
    isOnline: Flow<Boolean>,
) : ViewModel() {

    // Id hasil cek yang dibahas (bila dibuka dari Hasil Cek)
    private val assessmentId: Long? = savedStateHandle.get<Long>(Screen.Assistant.ARG_ASSESSMENT_ID)
        ?.takeIf { it >= 0 }

    // Tanpa kunci API, asisten berjalan sebagai demo
    private val isDemoMode = !aiChatClient.isConfigured

    private val consentGiven: Flow<Boolean> = userPreferencesRepository.userPreferences.map { it.aiConsentGiven }

    private val _controls = MutableStateFlow(AssistantControls())

    private val contextAssessment: Flow<RiskAssessment?> = assessmentId
        ?.let { asthmaRepository.observeAssessment(it) }
        ?: asthmaRepository.observeLatestAssessment()

    // Gabungkan pesan, izin, status internet, dan hasil cek jadi satu state
    val uiState: StateFlow<AssistantUiState> = combine(
        assistantRepository.observeMessages(),
        consentGiven,
        isOnline,
        contextAssessment,
        _controls,
    ) { messages, consent, online, assessment, controls ->
        AssistantUiState(
            messages = messages,
            input = controls.input,
            isSending = controls.isSending,
            isDemoMode = isDemoMode,
            needsConsent = !consent,
            isOffline = !online,
            errorMessage = controls.errorMessage,
            contextAssessment = assessment,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AssistantUiState(isDemoMode = isDemoMode),
    )

    // Bila dibuka dengan pertanyaan bawaan, kirim sekali setelah ada izin dan online
    init {
        if (!savedStateHandle.get<String>(Screen.Assistant.ARG_PROMPT).isNullOrBlank()) {
            viewModelScope.launch {
                combine(consentGiven, isOnline) { consent, online -> consent && online }.first { it }
                val prompt = savedStateHandle.get<String>(Screen.Assistant.ARG_PROMPT)?.takeIf { it.isNotBlank() }
                    ?: return@launch
                savedStateHandle[Screen.Assistant.ARG_PROMPT] = null
                dispatch(prompt, clearInput = false)
            }
        }
    }

    fun onInputChange(text: String) {
        _controls.update { it.copy(input = text.take(MAX_INPUT_LENGTH), errorMessage = null) }
    }

    fun send() {
        // Kirim hanya bila tidak sedang mengirim, online, dan sudah izin
        if (uiState.value.canSend) dispatch(_controls.value.input, clearInput = true)
    }

    fun onSuggestionClick(text: String) {
        if (uiState.value.canSend) dispatch(text, clearInput = false)
    }

    fun giveConsent() {
        viewModelScope.launch { userPreferencesRepository.setAiConsentGiven(true) }
    }

    fun clearHistory() {
        viewModelScope.launch { assistantRepository.clearHistory() }
    }

    private fun dispatch(text: String, clearInput: Boolean) {
        val question = text.trim()
        // Abaikan pesan kosong dan kirim ganda
        if (question.isEmpty() || _controls.value.isSending) return
        _controls.update {
            it.copy(input = if (clearInput) "" else it.input, isSending = true, errorMessage = null)
        }
        viewModelScope.launch {
            val result = try {
                // Repository yang menangani darurat, izin, dan AI
                assistantRepository.sendMessage(question, assessmentId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            _controls.update {
                it.copy(isSending = false, errorMessage = if (result.isFailure) R.string.assistant_error_send else null)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val MAX_INPUT_LENGTH = 500
    }
}

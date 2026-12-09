package com.udarasa.app.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AssistantRepository
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.ui.onboarding.OnboardingViewModel
import com.udarasa.app.worker.WorkScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Isi dialog "Ubah profil" selama dibuka. */
data class ProfileEditState(
    val name: String,
    val pefText: String,
    @StringRes val nameError: Int? = null,
    @StringRes val pefError: Int? = null,
)

data class SettingsUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val editProfile: ProfileEditState? = null,
    @StringRes val messageRes: Int? = null,
    val isAiDemoMode: Boolean = false,
)

private data class SettingsControls(
    val editProfile: ProfileEditState? = null,
    @StringRes val messageRes: Int? = null,
)

/**
 * Profil & pengaturan: nama dan PEF terbaik (validasi sama dengan onboarding), jam pengingat,
 * notifikasi, tema, Detail perhitungan, dan bagian Asisten AI (cabut izin, hapus riwayat chat).
 * Semua disimpan di DataStore sehingga tema langsung berlaku lewat MainActivity.
 */
class SettingsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val workScheduler: WorkScheduler? = null,
    private val assistantRepository: AssistantRepository? = null,
    aiChatClient: AiChatClient? = null,
) : ViewModel() {

    private val isAiDemoMode = aiChatClient?.isConfigured == false

    private val _controls = MutableStateFlow(SettingsControls())

    val uiState: StateFlow<SettingsUiState> = combine(
        userPreferencesRepository.userPreferences,
        _controls,
    ) { preferences, controls ->
        SettingsUiState(
            isLoading = false,
            preferences = preferences,
            editProfile = controls.editProfile,
            messageRes = controls.messageRes,
            isAiDemoMode = isAiDemoMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SettingsUiState(isAiDemoMode = isAiDemoMode),
    )

    fun startEditProfile() {
        viewModelScope.launch {
            val preferences = userPreferencesRepository.userPreferences.first()
            _controls.update {
                it.copy(
                    editProfile = ProfileEditState(
                        name = preferences.userName,
                        pefText = preferences.personalBestPef?.toString().orEmpty(),
                    ),
                )
            }
        }
    }

    fun onEditNameChange(value: String) {
        _controls.update { controls ->
            controls.copy(editProfile = controls.editProfile?.copy(name = value.take(MAX_NAME_LENGTH), nameError = null))
        }
    }

    fun onEditPefChange(value: String) {
        _controls.update { controls ->
            controls.copy(
                editProfile = controls.editProfile?.copy(
                    pefText = value.filter(Char::isDigit).take(MAX_PEF_DIGITS),
                    pefError = null,
                ),
            )
        }
    }

    fun cancelEditProfile() {
        _controls.update { it.copy(editProfile = null) }
    }

    fun saveProfile() {
        val edit = _controls.value.editProfile ?: return
        val name = edit.name.trim()
        val pef = edit.pefText.toIntOrNull()?.takeIf { it in OnboardingViewModel.PEF_RANGE }
        if (name.isEmpty() || pef == null) {
            _controls.update {
                it.copy(
                    editProfile = edit.copy(
                        nameError = if (name.isEmpty()) R.string.error_name_required else null,
                        pefError = if (pef == null) R.string.error_pef_invalid else null,
                    ),
                )
            }
            return
        }
        persist(successMessage = R.string.settings_saved, closeEditor = true) {
            userPreferencesRepository.setUserName(name)
            userPreferencesRepository.setPersonalBestPef(pef)
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        persist { userPreferencesRepository.setReminderTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59)) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        persist { userPreferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        persist { userPreferencesRepository.setThemeMode(mode) }
    }

    fun setShowCalculationDetails(enabled: Boolean) {
        persist { userPreferencesRepository.setShowCalculationDetails(enabled) }
    }

    fun revokeAiConsent() {
        persist(successMessage = R.string.settings_ai_consent_revoked) {
            userPreferencesRepository.setAiConsentGiven(false)
        }
    }

    fun clearChatHistory() {
        persist(successMessage = R.string.settings_ai_history_cleared) { assistantRepository?.clearHistory() }
    }

    /** Hanya dipanggil dari tombol debug: menjalankan kedua worker sekali untuk demo notifikasi. */
    fun runNotificationTestNow() {
        workScheduler?.runAllNow()
        _controls.update { it.copy(messageRes = R.string.settings_debug_test_started) }
    }

    fun onMessageShown() {
        _controls.update { it.copy(messageRes = null) }
    }

    private fun persist(
        @StringRes successMessage: Int? = null,
        closeEditor: Boolean = false,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            try {
                block()
                _controls.update {
                    it.copy(
                        editProfile = if (closeEditor) null else it.editProfile,
                        messageRes = successMessage,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _controls.update { it.copy(messageRes = R.string.error_save_failed) }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val MAX_NAME_LENGTH = 30
        const val MAX_PEF_DIGITS = 3
    }
}

package com.udarasa.app.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.domain.pef.PefBaseline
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
import java.time.LocalDate
import java.time.ZoneId

/**
 * Isi dialog "Ubah profil" (nama) selama dibuka.
 *
 * Isi dialog ubah nama.
 */
data class ProfileEditState(
    val name: String,
    @StringRes val nameError: Int? = null,
)

/**
 * Isi dialog "Angka tiupan terbaik" selama dibuka: ubah manual atau cari ulang 2 minggu.
 *
 * Isi dialog angka terbaik.
 */
data class PefBestEditState(
    val pefText: String,
    @StringRes val pefError: Int? = null,
)

/** Data tampilan Profil. */
data class SettingsUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val editProfile: ProfileEditState? = null,
    val editPefBest: PefBestEditState? = null,
    /** "Sedang dicari · hari {d} dari 14"; `null` bila tidak sedang mencari. */
    val pefBaselineDay: Int? = null,
    /** "cek ulang {bulan tahun}"; `null` bila tanggal pembaruan tidak diketahui. */
    val pefRecheckDate: LocalDate? = null,
    @StringRes val messageRes: Int? = null,
    val isAiDemoMode: Boolean = false,
)

/** State internal: dialog terbuka. */
private data class SettingsControls(
    val editProfile: ProfileEditState? = null,
    val editPefBest: PefBestEditState? = null,
    @StringRes val messageRes: Int? = null,
)

/**
 * Profil & pengaturan: nama, angka tiupan terbaik (ubah manual dengan validasi onboarding, atau cari ulang
 * 2 minggu), jam pengingat,
 * notifikasi, tema, Izin Asisten AI (hanya bisa dicabut di sini; diberikan di layar Asisten), dan Detail perhitungan.
 * Hapus riwayat chat ada di layar Asisten. Semua disimpan di DataStore sehingga tema
 * langsung berlaku lewat MainActivity.
 *
 * Penyiap layar Profil.
 */
class SettingsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val workScheduler: WorkScheduler? = null,
    aiChatClient: AiChatClient? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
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
            editPefBest = controls.editPefBest,
            pefBaselineDay = preferences.pefBaselineStartedAt
                ?.takeIf { preferences.isSearchingBestPef }
                ?.let { PefBaseline.dayIndex(it, clock(), zone) },
            pefRecheckDate = preferences.personalBestPef?.let { PefBaseline.recheckDate(preferences.bestPefUpdatedAt, zone) },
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
            _controls.update { it.copy(editProfile = ProfileEditState(name = preferences.userName)) }
        }
    }

    fun onEditNameChange(value: String) {
        _controls.update { controls ->
            controls.copy(editProfile = controls.editProfile?.copy(name = value.take(MAX_NAME_LENGTH), nameError = null))
        }
    }

    fun cancelEditProfile() {
        _controls.update { it.copy(editProfile = null) }
    }

    fun saveProfile() {
        val edit = _controls.value.editProfile ?: return
        val name = edit.name.trim()
        if (name.isEmpty()) {
            _controls.update { it.copy(editProfile = edit.copy(nameError = R.string.error_name_required)) }
            return
        }
        persist(successMessage = R.string.settings_saved, closeEditor = true) {
            userPreferencesRepository.setUserName(name)
        }
    }

    fun startEditPefBest() {
        viewModelScope.launch {
            val preferences = userPreferencesRepository.userPreferences.first()
            _controls.update {
                it.copy(editPefBest = PefBestEditState(pefText = preferences.personalBestPef?.toString().orEmpty()))
            }
        }
    }

    fun onEditPefBestChange(value: String) {
        _controls.update { controls ->
            controls.copy(
                editPefBest = controls.editPefBest?.copy(
                    pefText = value.filter(Char::isDigit).take(MAX_PEF_DIGITS),
                    pefError = null,
                ),
            )
        }
    }

    fun cancelEditPefBest() {
        _controls.update { it.copy(editPefBest = null) }
    }

    /** Ubah manual: angka baru menjadi angka terbaik dan tanggal cek ulang dihitung dari sekarang. */
    fun savePefBest() {
        val edit = _controls.value.editPefBest ?: return
        val pef = edit.pefText.toIntOrNull()?.takeIf { it in OnboardingViewModel.PEF_RANGE }
        if (pef == null) {
            _controls.update { it.copy(editPefBest = edit.copy(pefError = R.string.error_pef_invalid)) }
            return
        }
        persist(successMessage = R.string.settings_pef_saved, closeEditor = true) {
            userPreferencesRepository.setPersonalBestPef(pef, clock())
        }
    }

    /** "Cari ulang (2 minggu)": angka terbaik lama dilepas; selama mencari penilaian memakai gejala & polusi. */
    fun restartPefBaseline() {
        persist(successMessage = R.string.settings_pef_restart_started, closeEditor = true) {
            userPreferencesRepository.startPefBaselineSearch(clock())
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
                        editPefBest = if (closeEditor) null else it.editPefBest,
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

package com.udarasa.app.ui.onboarding

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/** Data tampilan perkenalan. */
data class OnboardingUiState(
    val name: String = "",
    val pefText: String = "",
    val pefUnknown: Boolean = false,
    @StringRes val nameError: Int? = null,
    @StringRes val pefError: Int? = null,
    @StringRes val saveError: Int? = null,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false,
)

/**
 * Mengumpulkan nama & angka tiupan terbaik, memvalidasi, lalu menandai onboarding selesai di DataStore.
 * Angka terbaik opsional: "Belum tahu atau belum punya alat" memulai pencarian angka terbaik 2 minggu;
 * sementara itu penilaian memakai gejala dan polusi saja.
 *
 * Penyiap layar perkenalan.
 */
class OnboardingViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        // Batasi panjang nama
        _uiState.update { it.copy(name = value.take(MAX_NAME_LENGTH), nameError = null) }
    }

    fun onPefChange(value: String) {
        // Hanya angka, maksimal 3 digit
        _uiState.update { it.copy(pefText = value.filter(Char::isDigit).take(MAX_PEF_DIGITS), pefError = null) }
    }

    fun onPefUnknownChange(checked: Boolean) {
        _uiState.update { it.copy(pefUnknown = checked, pefError = null) }
    }

    fun complete() {
        val state = _uiState.value
        if (state.isSaving || state.isCompleted) return
        // Validasi: nama wajib; angka tiupan wajib kecuali "belum tahu"
        val name = state.name.trim()
        val pef = state.pefText.toIntOrNull()?.takeIf { it in PEF_RANGE }
        val pefMissing = !state.pefUnknown && pef == null
        if (name.isEmpty() || pefMissing) {
            _uiState.update {
                it.copy(
                    nameError = if (name.isEmpty()) R.string.error_name_required else null,
                    pefError = if (pefMissing) R.string.error_pef_invalid else null,
                )
            }
            return
        }
        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            try {
                val now = clock()
                userPreferencesRepository.setUserName(name)
                // Belum tahu angkanya: mulai pencarian 2 minggu; selain itu simpan angkanya
                if (state.pefUnknown || pef == null) {
                    userPreferencesRepository.startPefBaselineSearch(now)
                } else {
                    userPreferencesRepository.setPersonalBestPef(pef, now)
                }
                // Tandai selesai; layar pindah ke Beranda
                userPreferencesRepository.setOnboardingCompleted(true)
                _uiState.update { it.copy(isSaving = false, isCompleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(isSaving = false, saveError = R.string.error_save_failed) }
            }
        }
    }

    companion object {
        val PEF_RANGE = 50..900
        private const val MAX_NAME_LENGTH = 30
        private const val MAX_PEF_DIGITS = 3
    }
}

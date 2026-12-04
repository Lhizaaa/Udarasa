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

data class OnboardingUiState(
    val name: String = "",
    val pefText: String = "",
    @StringRes val nameError: Int? = null,
    @StringRes val pefError: Int? = null,
    @StringRes val saveError: Int? = null,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false,
)

/** Mengumpulkan nama & PEF terbaik, memvalidasi, lalu menandai onboarding selesai di DataStore. */
class OnboardingViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value.take(MAX_NAME_LENGTH), nameError = null) }
    }

    fun onPefChange(value: String) {
        _uiState.update { it.copy(pefText = value.filter(Char::isDigit).take(MAX_PEF_DIGITS), pefError = null) }
    }

    fun complete() {
        val state = _uiState.value
        if (state.isSaving || state.isCompleted) return
        val name = state.name.trim()
        val pef = state.pefText.toIntOrNull()?.takeIf { it in PEF_RANGE }
        if (name.isEmpty() || pef == null) {
            _uiState.update {
                it.copy(
                    nameError = if (name.isEmpty()) R.string.error_name_required else null,
                    pefError = if (pef == null) R.string.error_pef_invalid else null,
                )
            }
            return
        }
        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            try {
                userPreferencesRepository.setUserName(name)
                userPreferencesRepository.setPersonalBestPef(pef)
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

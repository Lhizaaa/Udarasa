package com.udarasa.app.ui.settings

import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: UserPreferencesRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        val dataStore = InMemoryPreferencesDataStore()
        repository = UserPreferencesRepository(dataStore, ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = SettingsViewModel(repository)
    }

    private fun TestScope.collectState() {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun editProfile_prefillsCurrentValues() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setUserName("Raka")
        repository.setPersonalBestPef(500)
        collectState()

        viewModel.startEditProfile()
        advanceUntilIdle()

        val edit = requireNotNull(viewModel.uiState.value.editProfile) { "Dialog ubah profil belum terbuka" }
        assertEquals("Raka", edit.name)
        assertEquals("500", edit.pefText)
    }

    @Test
    fun saveProfile_invalid_showsErrorsAndKeepsOldValues() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setUserName("Raka")
        repository.setPersonalBestPef(500)
        collectState()
        viewModel.startEditProfile()
        advanceUntilIdle()

        viewModel.onEditNameChange("   ")
        viewModel.onEditPefChange("40")
        viewModel.saveProfile()
        advanceUntilIdle()

        val edit = requireNotNull(viewModel.uiState.value.editProfile) { "Dialog seharusnya tetap terbuka" }
        assertEquals(R.string.error_name_required, edit.nameError)
        assertEquals(R.string.error_pef_invalid, edit.pefError)
        val saved = repository.userPreferences.first()
        assertEquals("Raka", saved.userName)
        assertEquals(500, saved.personalBestPef)
    }

    @Test
    fun saveProfile_valid_persistsAndClosesDialog() = runTest(mainDispatcherRule.testDispatcher) {
        collectState()
        viewModel.startEditProfile()
        advanceUntilIdle()

        viewModel.onEditNameChange(" Sari ")
        viewModel.onEditPefChange("4a20")
        viewModel.saveProfile()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editProfile)
        assertEquals(R.string.settings_saved, state.messageRes)
        assertEquals("Sari", state.preferences.userName)
        assertEquals(420, state.preferences.personalBestPef)
    }

    @Test
    fun reminderNotificationsAndTheme_arePersisted() = runTest(mainDispatcherRule.testDispatcher) {
        collectState()

        viewModel.setReminderTime(6, 30)
        viewModel.setNotificationsEnabled(false)
        viewModel.setThemeMode(ThemeMode.DARK)
        advanceUntilIdle()

        val preferences = repository.userPreferences.first()
        assertEquals(6, preferences.reminderHour)
        assertEquals(30, preferences.reminderMinute)
        assertFalse(preferences.notificationsEnabled)
        assertEquals(ThemeMode.DARK, preferences.themeMode)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.preferences.themeMode)
    }

    @Test
    fun showCalculationDetails_defaultOff_toggleUpdatesUiState() = runTest(mainDispatcherRule.testDispatcher) {
        collectState()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.preferences.showCalculationDetails)

        viewModel.setShowCalculationDetails(true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.preferences.showCalculationDetails)
        assertTrue(repository.userPreferences.first().showCalculationDetails)

        viewModel.setShowCalculationDetails(false)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.preferences.showCalculationDetails)
    }

    @Test
    fun showCalculationDetails_persistsAcrossViewModels() = runTest(mainDispatcherRule.testDispatcher) {
        collectState()
        viewModel.setShowCalculationDetails(true)
        advanceUntilIdle()

        val recreated = SettingsViewModel(repository)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { recreated.uiState.collect {} }
        advanceUntilIdle()
        assertTrue(recreated.uiState.value.preferences.showCalculationDetails)
    }

    @Test
    fun revokeAiConsent_turnsConsentOffWithMessage() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setAiConsentGiven(true)
        collectState()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.preferences.aiConsentGiven)

        viewModel.revokeAiConsent()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.preferences.aiConsentGiven)
        assertEquals(R.string.settings_ai_consent_revoked, viewModel.uiState.value.messageRes)
        assertFalse("detail perhitungan tidak ikut berubah", viewModel.uiState.value.preferences.showCalculationDetails)
    }
}

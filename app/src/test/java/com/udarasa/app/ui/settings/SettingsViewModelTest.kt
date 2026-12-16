package com.udarasa.app.ui.settings

import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.MainDispatcherRule
import com.udarasa.app.util.DAY_MILLIS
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
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val now = 1_796_418_000_000L // Sabtu, 5 Des 2026 04.00 WIB

    private lateinit var repository: UserPreferencesRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        val dataStore = InMemoryPreferencesDataStore()
        repository = UserPreferencesRepository(dataStore, ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = SettingsViewModel(repository, clock = { now }, zone = zone)
    }

    private fun TestScope.collectState() {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun editProfile_prefillsCurrentName() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setUserName("Raka")
        collectState()

        viewModel.startEditProfile()
        advanceUntilIdle()

        val edit = requireNotNull(viewModel.uiState.value.editProfile) { "Dialog ubah profil belum terbuka" }
        assertEquals("Raka", edit.name)
    }

    @Test
    fun saveProfile_blankName_showsErrorAndKeepsOldValue() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setUserName("Raka")
        collectState()
        viewModel.startEditProfile()
        advanceUntilIdle()

        viewModel.onEditNameChange("   ")
        viewModel.saveProfile()
        advanceUntilIdle()

        val edit = requireNotNull(viewModel.uiState.value.editProfile) { "Dialog seharusnya tetap terbuka" }
        assertEquals(R.string.error_name_required, edit.nameError)
        assertEquals("Raka", repository.userPreferences.first().userName)
    }

    @Test
    fun saveProfile_valid_persistsNameAndLeavesPefUntouched() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setPersonalBestPef(500, 1L)
        collectState()
        viewModel.startEditProfile()
        advanceUntilIdle()

        viewModel.onEditNameChange(" Sari ")
        viewModel.saveProfile()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editProfile)
        assertEquals(R.string.settings_saved, state.messageRes)
        assertEquals("Sari", state.preferences.userName)
        assertEquals(500, state.preferences.personalBestPef)
    }

    @Test
    fun pefBest_rowShowsRecheckDateSixMonthsAfterUpdate() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setPersonalBestPef(500, now)
        collectState()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(LocalDate.of(2027, 6, 5), state.pefRecheckDate)
        assertNull(state.pefBaselineDay)
    }

    @Test
    fun pefBest_rowShowsBaselineDayWhileSearching() = runTest(mainDispatcherRule.testDispatcher) {
        repository.startPefBaselineSearch(now - 4 * DAY_MILLIS)
        collectState()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(5, state.pefBaselineDay)
        assertNull(state.pefRecheckDate)
    }

    @Test
    fun savePefBest_invalid_showsErrorAndKeepsOldValue() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setPersonalBestPef(500, 1L)
        collectState()
        viewModel.startEditPefBest()
        advanceUntilIdle()
        assertEquals("500", viewModel.uiState.value.editPefBest?.pefText)

        viewModel.onEditPefBestChange("40")
        viewModel.savePefBest()
        advanceUntilIdle()

        assertEquals(R.string.error_pef_invalid, viewModel.uiState.value.editPefBest?.pefError)
        assertEquals(500, repository.userPreferences.first().personalBestPef)
    }

    @Test
    fun savePefBest_manual_persistsWithUpdateDateAndEndsSearch() = runTest(mainDispatcherRule.testDispatcher) {
        repository.startPefBaselineSearch(now - DAY_MILLIS)
        collectState()
        viewModel.startEditPefBest()
        advanceUntilIdle()

        viewModel.onEditPefBestChange("4a20")
        viewModel.savePefBest()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editPefBest)
        assertEquals(R.string.settings_pef_saved, state.messageRes)
        assertEquals(420, state.preferences.personalBestPef)
        assertEquals(now, state.preferences.bestPefUpdatedAt)
        assertNull(state.preferences.pefBaselineStartedAt)
    }

    @Test
    fun restartPefBaseline_clearsBestAndStartsSearch() = runTest(mainDispatcherRule.testDispatcher) {
        repository.setPersonalBestPef(500, 1L)
        collectState()
        viewModel.startEditPefBest()
        advanceUntilIdle()

        viewModel.restartPefBaseline()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editPefBest)
        assertEquals(R.string.settings_pef_restart_started, state.messageRes)
        assertNull(state.preferences.personalBestPef)
        assertNull(state.preferences.bestPefUpdatedAt)
        assertEquals(now, state.preferences.pefBaselineStartedAt)
        assertEquals(1, state.pefBaselineDay)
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

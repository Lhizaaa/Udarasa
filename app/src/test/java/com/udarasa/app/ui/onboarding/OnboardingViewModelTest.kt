package com.udarasa.app.ui.onboarding

import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_796_418_000_000L

    private lateinit var repository: UserPreferencesRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        repository = UserPreferencesRepository(InMemoryPreferencesDataStore(), ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = OnboardingViewModel(repository, clock = { now })
    }

    @Test
    fun pefUnknown_savesWithoutBestAndStartsBaselineSearch() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onNameChange("Raka")
        viewModel.onPefUnknownChange(true)

        viewModel.complete()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isCompleted)
        val saved = repository.userPreferences.first()
        assertEquals("Raka", saved.userName)
        assertNull(saved.personalBestPef)
        assertNull(saved.bestPefUpdatedAt)
        assertEquals(now, saved.pefBaselineStartedAt)
        assertTrue(saved.isSearchingBestPef)
        assertTrue(saved.onboardingCompleted)
    }

    @Test
    fun pefUnknown_ignoresTypedInvalidValue() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onNameChange("Raka")
        viewModel.onPefChange("12")
        viewModel.onPefUnknownChange(true)

        viewModel.complete()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pefError)
        assertTrue(viewModel.uiState.value.isCompleted)
        assertNull(repository.userPreferences.first().personalBestPef)
    }

    @Test
    fun pefKnown_invalid_showsErrorAndSavesNothing() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onNameChange("Raka")
        viewModel.onPefChange("40")

        viewModel.complete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(R.string.error_pef_invalid, state.pefError)
        assertFalse(state.isCompleted)
        assertFalse(repository.userPreferences.first().onboardingCompleted)
    }

    @Test
    fun pefKnown_valid_savesBestWithUpdateDate() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onNameChange(" Sari ")
        viewModel.onPefChange("450")

        viewModel.complete()
        advanceUntilIdle()

        val saved = repository.userPreferences.first()
        assertEquals("Sari", saved.userName)
        assertEquals(450, saved.personalBestPef)
        assertEquals(now, saved.bestPefUpdatedAt)
        assertNull(saved.pefBaselineStartedAt)
        assertFalse(saved.isSearchingBestPef)
    }

    @Test
    fun emptyName_showsNameErrorEvenWhenPefUnknown() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onPefUnknownChange(true)

        viewModel.complete()
        advanceUntilIdle()

        assertEquals(R.string.error_name_required, viewModel.uiState.value.nameError)
        assertNull(viewModel.uiState.value.pefError)
        assertFalse(viewModel.uiState.value.isCompleted)
    }

    @Test
    fun togglingPefUnknown_clearsPefError() {
        viewModel.complete()
        assertEquals(R.string.error_pef_invalid, viewModel.uiState.value.pefError)

        viewModel.onPefUnknownChange(true)

        assertNull(viewModel.uiState.value.pefError)
        assertTrue(viewModel.uiState.value.pefUnknown)
    }
}

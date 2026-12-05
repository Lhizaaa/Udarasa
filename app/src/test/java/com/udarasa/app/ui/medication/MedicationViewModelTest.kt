package com.udarasa.app.ui.medication

import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.model.MedicationType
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

@OptIn(ExperimentalCoroutinesApi::class)
class MedicationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_796_418_000_000L
    private var repositoryClock = now

    private lateinit var repository: FakeAsthmaRepository
    private lateinit var viewModel: MedicationViewModel

    @Before
    fun setUp() {
        repository = FakeAsthmaRepository { repositoryClock }
        viewModel = MedicationViewModel(repository, clock = { now })
    }

    private fun TestScope.collectState() {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    private suspend fun logAt(time: Long, type: MedicationType) {
        repositoryClock = time
        repository.logMedication(type, puffs = 2, note = null)
        repositoryClock = now
    }

    @Test
    fun relieverCount_onlyRelieverWithinSevenDays() = runTest(mainDispatcherRule.testDispatcher) {
        logAt(now - 8 * DAY_MILLIS, MedicationType.PELEGA)
        logAt(now - 6 * DAY_MILLIS, MedicationType.PELEGA)
        logAt(now - 2 * DAY_MILLIS, MedicationType.PENGONTROL)
        logAt(now - 1 * DAY_MILLIS, MedicationType.PELEGA)
        collectState()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.relieverUsesLast7Days)
        assertFalse(state.showRelieverWarning)
        assertEquals(3, state.recentLogs.size)
        assertEquals(state.recentLogs.map { it.takenAt }.sortedDescending(), state.recentLogs.map { it.takenAt })
    }

    @Test
    fun relieverWarning_appearsAfterThirdUseThisWeek() = runTest(mainDispatcherRule.testDispatcher) {
        logAt(now - 3 * DAY_MILLIS, MedicationType.PELEGA)
        logAt(now - 1 * DAY_MILLIS, MedicationType.PELEGA)
        collectState()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showRelieverWarning)

        viewModel.log(MedicationType.PELEGA, puffs = 2, note = "Setelah naik motor")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3, state.relieverUsesLast7Days)
        assertTrue(state.showRelieverWarning)
    }

    @Test
    fun log_blankNoteBecomesNull_andPuffsAreClamped() = runTest(mainDispatcherRule.testDispatcher) {
        collectState()

        viewModel.log(MedicationType.PENGONTROL, puffs = 25, note = "   ")
        advanceUntilIdle()

        val saved = repository.observeMedicationLogs().first().single()
        assertEquals(MedicationType.PENGONTROL, saved.type)
        assertEquals(MedicationViewModel.PUFFS_RANGE.last, saved.puffs)
        assertNull(saved.note)
        assertEquals(saved.id, viewModel.uiState.value.savedEventId)

        viewModel.onSavedEventConsumed()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.savedEventId)
    }
}

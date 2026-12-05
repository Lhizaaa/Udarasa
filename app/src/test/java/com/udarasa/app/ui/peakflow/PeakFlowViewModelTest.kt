package com.udarasa.app.ui.peakflow

import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class PeakFlowViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val now = 1_796_418_000_000L // Sabtu, 5 Des 2026 04.00 WIB
    private val today = LocalDate.of(2026, 12, 5)

    private lateinit var asthmaRepository: FakeAsthmaRepository
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var viewModel: PeakFlowViewModel

    @Before
    fun setUp() {
        asthmaRepository = FakeAsthmaRepository { now }
        val dataStore = InMemoryPreferencesDataStore()
        userPreferencesRepository = UserPreferencesRepository(dataStore, ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = PeakFlowViewModel(asthmaRepository, userPreferencesRepository, clock = { now }, zone = zone)
    }

    private fun TestScope.collectState() {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun reading(id: Long, date: LocalDate, hour: Int, value: Int) = PeakFlowReading(
        id = id,
        measuredAt = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
        valueLpm = value,
        personalBestLpm = 500,
    )

    @Test
    fun toLastSevenDays_returnsSevenOrderedDaysWithDailyMaximum() {
        val readings = listOf(
            reading(1, today, 6, 300),
            reading(2, today, 20, 400),
            reading(3, today.minusDays(2), 7, 250),
            reading(4, today.minusDays(9), 7, 450),
        )

        val days = readings.toLastSevenDays(today, zone)

        assertEquals(7, days.size)
        assertEquals(today.minusDays(6), days.first().date)
        assertEquals(today, days.last().date)
        assertEquals(80.0, requireNotNull(days.last().percentOfBest), 0.001)
        assertEquals(50.0, requireNotNull(days[4].percentOfBest), 0.001)
        assertEquals(5, days.count { it.percentOfBest == null })
    }

    @Test
    fun save_usesPersonalBestFromPreferences() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setPersonalBestPef(500)
        collectState()
        advanceUntilIdle()

        viewModel.save(375)
        advanceUntilIdle()

        val saved = asthmaRepository.observePeakFlows().first().single()
        assertEquals(375, saved.valueLpm)
        assertEquals(500, saved.personalBestLpm)
        assertEquals(75.0, saved.percentOfBest, 0.001)
        assertEquals(saved.id, viewModel.uiState.value.savedEventId)
        assertEquals(75.0, requireNotNull(viewModel.uiState.value.lastSevenDays.last().percentOfBest), 0.001)

        viewModel.onSavedEventConsumed()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.savedEventId)
    }

    @Test
    fun save_outOfRange_showsErrorAndSavesNothing() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setPersonalBestPef(500)
        collectState()

        viewModel.save(20)
        advanceUntilIdle()

        assertEquals(R.string.error_pef_invalid, viewModel.uiState.value.errorRes)
        assertTrue(asthmaRepository.observePeakFlows().first().isEmpty())
    }

    @Test
    fun save_withoutPersonalBest_showsHint() = runTest(mainDispatcherRule.testDispatcher) {
        collectState()

        viewModel.save(375)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.personalBestPef)
        assertEquals(R.string.peak_flow_no_best_body, state.errorRes)
        assertNotNull(state.lastSevenDays.firstOrNull())
        assertTrue(asthmaRepository.observePeakFlows().first().isEmpty())
    }
}

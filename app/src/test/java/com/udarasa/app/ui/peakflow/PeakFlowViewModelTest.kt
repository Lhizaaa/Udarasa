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
import org.junit.Assert.assertFalse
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
    private var currentTime = now

    private lateinit var asthmaRepository: FakeAsthmaRepository
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var viewModel: PeakFlowViewModel

    @Before
    fun setUp() {
        asthmaRepository = FakeAsthmaRepository { currentTime }
        val dataStore = InMemoryPreferencesDataStore()
        userPreferencesRepository = UserPreferencesRepository(dataStore, ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = createViewModel()
    }

    private fun createViewModel() =
        PeakFlowViewModel(asthmaRepository, userPreferencesRepository, clock = { currentTime }, zone = zone)

    private fun TestScope.collectState() {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    /** Hari ke-[day] pencarian yang dimulai [today] (hari 1), pada jam [hour] WIB. */
    private fun onDay(day: Int, hour: Int = 7): Long =
        today.plusDays(day - 1L).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun TestScope.saveAt(time: Long, value: Int) {
        currentTime = time
        viewModel.save(value)
        advanceUntilIdle()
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
        userPreferencesRepository.setPersonalBestPef(500, now)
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
        userPreferencesRepository.setPersonalBestPef(500, now)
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

    @Test
    fun searching_savesWithRunningMaxAndShowsProgressWithoutZone() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.startPefBaselineSearch(onDay(1, hour = 3))
        collectState()

        saveAt(onDay(1, hour = 4), 380)
        saveAt(onDay(1, hour = 5), 420)
        saveAt(onDay(1, hour = 6), 400)

        val saved = asthmaRepository.observePeakFlows().first().sortedBy { it.measuredAt }
        assertEquals(listOf(380, 420, 420), saved.map { it.personalBestLpm })
        val state = viewModel.uiState.value
        assertNull(state.personalBestPef)
        val baseline = requireNotNull(state.baseline) { "Mode mencari seharusnya aktif" }
        assertTrue(state.isSearchingBest)
        assertEquals(1, baseline.day)
        assertEquals(420, baseline.bestSoFar)
        assertTrue(baseline.morningDone)
        assertFalse(baseline.eveningDone)
        assertEquals(listOf(420), baseline.recordedDays.map { it.bestValueLpm })
        assertNull("tanpa tawaran angka terbaik selama mencari", state.newBestOffer)
        assertNull(state.errorRes)
        assertTrue(userPreferencesRepository.userPreferences.first().isSearchingBestPef)
    }

    @Test
    fun searching_completesOnDay14WithSixReadings() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.startPefBaselineSearch(onDay(1, hour = 6))
        collectState()
        listOf(400, 410, 450, 430, 420).forEachIndexed { index, value -> saveAt(onDay(index + 1), value) }
        assertTrue(userPreferencesRepository.userPreferences.first().isSearchingBestPef)

        saveAt(onDay(14), 440)

        val preferences = userPreferencesRepository.userPreferences.first()
        assertEquals(450, preferences.personalBestPef)
        assertEquals(onDay(14), preferences.bestPefUpdatedAt)
        assertNull(preferences.pefBaselineStartedAt)
        assertEquals(450, viewModel.uiState.value.bestUpdatedLpm)
        assertNull(viewModel.uiState.value.baseline)

        viewModel.onBestUpdatedShown()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.bestUpdatedLpm)
    }

    @Test
    fun searching_day14WithFewReadingsContinues() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.startPefBaselineSearch(onDay(1, hour = 6))
        collectState()
        listOf(400, 410, 450).forEachIndexed { index, value -> saveAt(onDay(index + 1), value) }

        saveAt(onDay(14, hour = 17), 430)

        val preferences = userPreferencesRepository.userPreferences.first()
        assertNull(preferences.personalBestPef)
        assertTrue(preferences.isSearchingBestPef)
        val baseline = requireNotNull(viewModel.uiState.value.baseline) { "Pencarian seharusnya berlanjut" }
        assertEquals(14, baseline.day)
        assertFalse(baseline.morningDone)
        assertTrue(baseline.eveningDone)
        assertNull(viewModel.uiState.value.bestUpdatedLpm)
    }

    @Test
    fun openingScreenAfterDay28_finalizesWithExistingReading() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.startPefBaselineSearch(onDay(1, hour = 6))
        collectState()
        saveAt(onDay(1), 390)
        assertTrue(userPreferencesRepository.userPreferences.first().isSearchingBestPef)

        currentTime = onDay(28)
        viewModel = createViewModel()
        collectState()
        advanceUntilIdle()

        val preferences = userPreferencesRepository.userPreferences.first()
        assertEquals(390, preferences.personalBestPef)
        assertEquals(onDay(28), preferences.bestPefUpdatedAt)
        assertEquals(390, viewModel.uiState.value.bestUpdatedLpm)
    }

    @Test
    fun save_aboveBest_offersNewBestAndAcceptUpdatesPreferences() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setPersonalBestPef(500, now - 1_000L)
        collectState()

        saveAt(now, 520)

        assertEquals(NewBestOffer(valueLpm = 520, previousLpm = 500), viewModel.uiState.value.newBestOffer)
        viewModel.acceptNewBest()
        advanceUntilIdle()

        val preferences = userPreferencesRepository.userPreferences.first()
        assertEquals(520, preferences.personalBestPef)
        assertEquals(now, preferences.bestPefUpdatedAt)
        assertNull(viewModel.uiState.value.newBestOffer)
        assertEquals(520, viewModel.uiState.value.bestUpdatedLpm)
    }

    @Test
    fun save_aboveBest_dismissKeepsOldBest() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setPersonalBestPef(500, now - 1_000L)
        collectState()

        saveAt(now, 520)
        viewModel.dismissNewBest()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.newBestOffer)
        assertEquals(500, userPreferencesRepository.userPreferences.first().personalBestPef)
        assertEquals(now - 1_000L, userPreferencesRepository.userPreferences.first().bestPefUpdatedAt)
    }

    @Test
    fun save_equalToBest_noOffer() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setPersonalBestPef(500, now)
        collectState()

        saveAt(now, 500)

        assertNull(viewModel.uiState.value.newBestOffer)
        assertNotNull(viewModel.uiState.value.savedEventId)
    }

    @Test
    fun toLastSevenDays_usesCurrentBestWhenGiven() {
        val days = listOf(reading(1, today, 6, 400)).toLastSevenDays(today, zone, currentBest = 400)

        assertEquals(100.0, requireNotNull(days.last().percentOfBest), 0.001)
        assertEquals(400, days.last().bestValueLpm)
    }
}

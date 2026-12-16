package com.udarasa.app.ui.history

import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.testutil.MainDispatcherRule
import com.udarasa.app.ui.components.historyItemDetail
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val today = LocalDate.of(2026, 12, 5) // Sabtu; minggu ini mulai Senin 30 Nov
    private val now = today.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

    private val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
    private val gina = GinaSymptomControlEvaluator()

    private lateinit var repository: FakeAsthmaRepository
    private lateinit var viewModel: HistoryViewModel

    private fun at(date: LocalDate, hour: Int = 8): Long = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Asesmen contoh: MENENGAH (hari ini), TINGGI (Senin minggu ini), RENDAH (minggu lalu), RENDAH GINA (lebih lama). */
    private suspend fun seed(): List<Long> = listOf(
        fuzzy.evaluate(RiskInput(1, 75.0, 45.0)).copy(assessedAt = at(today)),
        fuzzy.evaluate(RiskInput(4, 40.0, 100.0)).copy(assessedAt = at(LocalDate.of(2026, 11, 30))),
        fuzzy.evaluate(RiskInput(0, 95.0, 10.0)).copy(assessedAt = at(LocalDate.of(2026, 11, 27))),
        gina.evaluate(RiskInput(0, null, null)).copy(assessedAt = at(LocalDate.of(2026, 11, 20))),
    ).map { repository.saveAssessment(it, symptomCheckId = 1, peakFlowId = null, airQualityId = null) }

    @Before
    fun setUp() {
        repository = FakeAsthmaRepository { now }
        viewModel = HistoryViewModel(repository, clock = { now }, zone = zone)
    }

    private fun TestScope.collectState() {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun HistoryUiState.allItems(): List<RiskAssessment> = sections.flatMap { it.items }

    @Test
    fun toHistorySections_groupsByMondayStartedWeeks() {
        val items = listOf(
            fuzzy.evaluate(RiskInput(1, 75.0, 45.0)).copy(id = 1, assessedAt = at(today)),
            fuzzy.evaluate(RiskInput(1, 75.0, 45.0)).copy(id = 2, assessedAt = at(LocalDate.of(2026, 11, 30), hour = 0)),
            fuzzy.evaluate(RiskInput(1, 75.0, 45.0)).copy(id = 3, assessedAt = at(LocalDate.of(2026, 11, 29), hour = 23)),
            fuzzy.evaluate(RiskInput(1, 75.0, 45.0)).copy(id = 4, assessedAt = at(LocalDate.of(2026, 11, 22))),
        )

        val sections = items.toHistorySections(today, zone)

        assertEquals(listOf(HistoryPeriod.THIS_WEEK, HistoryPeriod.LAST_WEEK, HistoryPeriod.EARLIER), sections.map { it.period })
        assertEquals(listOf(1L, 2L), sections[0].items.map { it.id })
        assertEquals(listOf(3L), sections[1].items.map { it.id })
        assertEquals(listOf(4L), sections[2].items.map { it.id })
    }

    @Test
    fun uiState_sortsNewestFirst() = runTest(mainDispatcherRule.testDispatcher) {
        seed()
        collectState()
        advanceUntilIdle()

        val dates = viewModel.uiState.value.allItems().map { it.assessedAt }
        assertEquals(dates.sortedDescending(), dates)
        assertEquals(4, viewModel.uiState.value.totalCount)
    }

    @Test
    fun onFilterChange_keepsOnlySelectedLevel() = runTest(mainDispatcherRule.testDispatcher) {
        seed()
        collectState()

        viewModel.onFilterChange(RiskLevel.RENDAH)
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(RiskLevel.RENDAH, state.filter)
        assertEquals(2, state.allItems().size)
        assertEquals(setOf(RiskLevel.RENDAH), state.allItems().map { it.riskLevel }.toSet())

        viewModel.onFilterChange(null)
        advanceUntilIdle()
        assertEquals(4, viewModel.uiState.value.allItems().size)
    }

    @Test
    fun delete_requiresConfirmation() = runTest(mainDispatcherRule.testDispatcher) {
        val ids = seed()
        collectState()

        viewModel.requestDelete(ids.first())
        advanceUntilIdle()
        assertEquals(ids.first(), viewModel.uiState.value.pendingDelete?.id)
        assertEquals(4, repository.observeAssessments().first().size)

        viewModel.cancelDelete()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingDelete)
        assertEquals(4, repository.observeAssessments().first().size)

        viewModel.requestDelete(ids.first())
        viewModel.confirmDelete()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertNull(state.pendingDelete)
        assertEquals(R.string.history_deleted, state.messageRes)
        assertEquals(3, state.allItems().size)
        assertEquals(false, state.allItems().any { it.id == ids.first() })
    }

    /** Filter Riwayat sederhana: Aman (RENDAH) · Hati-hati (MENENGAH) · Waspada (TINGGI). */
    @Test
    fun filter_eachSimpleStatus_keepsOnlyThatLevel() = runTest(mainDispatcherRule.testDispatcher) {
        seed()
        collectState()

        mapOf(RiskLevel.RENDAH to 2, RiskLevel.MENENGAH to 1, RiskLevel.TINGGI to 1).forEach { (level, count) ->
            viewModel.onFilterChange(level)
            advanceUntilIdle()
            val items = viewModel.uiState.value.allItems()
            assertEquals("filter $level", count, items.size)
            assertTrue(items.all { it.riskLevel == level })
        }
    }

    @Test
    fun filter_withoutMatches_emptySectionsButTotalCountKept() = runTest(mainDispatcherRule.testDispatcher) {
        val ids = seed()
        collectState()
        viewModel.requestDelete(ids[1])
        viewModel.confirmDelete()
        advanceUntilIdle()

        viewModel.onFilterChange(RiskLevel.TINGGI)
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertTrue("tidak ada hasil Waspada", state.sections.isEmpty())
        assertEquals("Riwayat tidak kosong → pesan 'tidak ada hasil cek dengan status ini'", 3, state.totalCount)
    }

    @Test
    fun historyItemDetail_dateAndTime_methodOnlyWhenGiven() {
        assertEquals("Sab, 5 Des · 08.00", historyItemDetail(at(today), zone, methodLabel = null))
        assertEquals("Sab, 5 Des · 08.00 · Fuzzy", historyItemDetail(at(today), zone, methodLabel = "Fuzzy"))
    }
}

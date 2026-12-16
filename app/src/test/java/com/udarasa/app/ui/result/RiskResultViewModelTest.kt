package com.udarasa.app.ui.result

import androidx.lifecycle.SavedStateHandle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.evaluator.RECOMMENDATION_DISCLAIMER
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.testutil.MainDispatcherRule
import com.udarasa.app.ui.navigation.Screen
import com.udarasa.app.ui.simple.SimpleTone
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Hasil Cek sederhana: status, langkah, banner darurat, dan 3 baris alasan dari asesmen tersimpan.
 * ViewModel tidak lagi menerima `AssistantRepository`, jadi layar ini tidak mungkin memanggil AI;
 * perilaku cache/persetujuan AI diuji di `DefaultAssistantRepositoryTest`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RiskResultViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_796_418_000_000L
    private val asthmaRepository = FakeAsthmaRepository { now }
    private val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())

    private suspend fun save(assessment: RiskAssessment): Long =
        asthmaRepository.saveAssessment(assessment.copy(assessedAt = now), symptomCheckId = 1L, peakFlowId = null, airQualityId = null)

    private fun TestScope.createViewModel(id: Long, searchingBestPef: Boolean = false): RiskResultViewModel {
        val viewModel = RiskResultViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.RiskResult.ARG_ASSESSMENT_ID to id)),
            asthmaRepository = asthmaRepository,
            isSearchingBestPef = flowOf(searchingBestPef),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun mediumRisk_yellowZone_pollutedAir_showsCautionStatusStepsAndReasons() = runTest(mainDispatcherRule.testDispatcher) {
        val id = save(fuzzy.evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0)))
        val viewModel = createViewModel(id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(RiskLevel.MENENGAH, state.assessment?.riskLevel)
        assertEquals(listOf(R.string.step_medium_1, R.string.step_medium_2, R.string.step_pollution), state.steps)
        assertFalse(state.showEmergencyBanner)
        assertEquals(
            listOf(R.string.control_partly, R.string.zone_yellow, R.string.aqi_unhealthy_sensitive),
            state.reasons.map { it.valueRes },
        )
        assertTrue(state.reasons.all { it.tone == SimpleTone.CAUTION })
    }

    @Test
    fun highRisk_redZone_showsEmergencyBannerAndHighSteps() = runTest(mainDispatcherRule.testDispatcher) {
        val id = save(fuzzy.evaluate(RiskInput(controlScore = 4, pefPercent = 40.0, pm25 = 100.0)))
        val viewModel = createViewModel(id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(RiskLevel.TINGGI, state.assessment?.riskLevel)
        assertEquals(ActionZone.MERAH, state.assessment?.actionZone)
        assertTrue(state.showEmergencyBanner)
        assertEquals(listOf(R.string.step_high_1, R.string.step_high_2, R.string.step_pollution), state.steps)
        assertTrue(state.reasons.all { it.tone == SimpleTone.ALERT })
    }

    @Test
    fun lowRisk_cleanAir_showsTwoLowStepsAndGoodReasons() = runTest(mainDispatcherRule.testDispatcher) {
        val id = save(fuzzy.evaluate(RiskInput(controlScore = 0, pefPercent = 95.0, pm25 = 10.0)))
        val viewModel = createViewModel(id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(RiskLevel.RENDAH, state.assessment?.riskLevel)
        assertEquals(listOf(R.string.step_low_1, R.string.step_low_2), state.steps)
        assertFalse(state.showEmergencyBanner)
        assertTrue(state.reasons.all { it.tone == SimpleTone.GOOD })
    }

    @Test
    fun ginaFallback_withoutPeakFlowAndPollution_showsNeutralWords() = runTest(mainDispatcherRule.testDispatcher) {
        val id = save(GinaSymptomControlEvaluator().evaluate(RiskInput(controlScore = 2, pefPercent = null, pm25 = null)))
        val viewModel = createViewModel(id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(RiskLevel.MENENGAH, state.assessment?.riskLevel)
        assertEquals(listOf(R.string.step_medium_1, R.string.step_medium_2, R.string.step_medium_3), state.steps)
        assertEquals(R.string.pef_not_measured, state.reasons[1].valueRes)
        assertEquals(R.string.pollution_no_data, state.reasons[2].valueRes)
        assertEquals(SimpleTone.NEUTRAL, state.reasons[2].tone)
    }

    @Test
    fun unknownId_notLoadingAndEmpty() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel(id = 999L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.assessment)
        assertTrue(state.steps.isEmpty())
        assertTrue(state.reasons.isEmpty())
    }

    @Test
    fun parseFiredRule_readsIdConditionConsequentAndAlpha() {
        val rule = requireNotNull(
            parseFiredRule("R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)"),
        ) { "Aturan tidak terbaca" }
        assertEquals("R5", rule.ruleId)
        assertEquals("Kontrol SEBAGIAN & PM2.5 SEDANG", rule.description)
        assertEquals("MENENGAH", rule.consequent)
        assertEquals(0.80, rule.strength, 1e-9)
    }

    @Test
    fun parseFiredRule_ginaText_returnsNull() {
        assertNull(parseFiredRule("Skor kontrol GINA 1/4 → terkontrol sebagian"))
    }

    @Test
    fun toUiState_fuzzyAssessment_rulesSortedByAlphaAndDisclaimerRemoved() {
        val assessment = fuzzy.evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0))

        val state = assessment.toRiskResultUiState()

        assertEquals(listOf("R5", "R8", "R6", "R9"), state.rules.map { it.ruleId })
        assertEquals(listOf(0.80, 0.33, 0.20, 0.20), state.rules.map { it.strength })
        assertTrue(state.otherReasons.isEmpty())
        assertFalse(state.recommendations.contains(RECOMMENDATION_DISCLAIMER))
        assertEquals(assessment.recommendations.size - 1, state.recommendations.size)
        assertFalse(state.isLoading)
    }

    @Test
    fun toUiState_ginaAssessment_keepsReasonAsText() {
        val assessment = GinaSymptomControlEvaluator().evaluate(RiskInput(controlScore = 1, pefPercent = null, pm25 = null))

        val state = assessment.toRiskResultUiState()

        assertTrue(state.rules.isEmpty())
        assertEquals(assessment.firedRules, state.otherReasons)
    }

    @Test
    fun toUiState_missingAssessment_notLoadingAndEmpty() {
        val state = null.toRiskResultUiState()
        assertFalse(state.isLoading)
        assertNull(state.assessment)
    }

    @Test
    fun searchingBestPef_ginaResult_pefReasonSaysSearching() = runTest(mainDispatcherRule.testDispatcher) {
        val id = save(GinaSymptomControlEvaluator().evaluate(RiskInput(controlScore = 1, pefPercent = null, pm25 = 10.0)))
        val viewModel = createViewModel(id, searchingBestPef = true)
        advanceUntilIdle()

        assertEquals(R.string.pef_searching_best, viewModel.uiState.value.reasons[1].valueRes)
    }
}

package com.udarasa.app.ui.result

import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.evaluator.RECOMMENDATION_DISCLAIMER
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.RiskInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskResultViewModelTest {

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
        val assessment = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
            .evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0))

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
}

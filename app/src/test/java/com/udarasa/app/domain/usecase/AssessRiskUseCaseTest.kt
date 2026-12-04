package com.udarasa.app.domain.usecase

import com.udarasa.app.domain.evaluator.AsthmaRiskEvaluator
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.fuzzy.MamdaniEngine
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AssessRiskUseCaseTest {

    private val tol = 0.01
    private val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
    private val gina = GinaSymptomControlEvaluator()
    private val useCase = AssessRiskUseCase(fuzzy, gina)

    /** Evaluator pembungkus yang menghitung berapa kali dipanggil. */
    private class CountingEvaluator(private val delegate: AsthmaRiskEvaluator) : AsthmaRiskEvaluator {
        var calls = 0
            private set
        override val methodName: String get() = delegate.methodName
        override fun evaluate(input: RiskInput): RiskAssessment {
            calls++
            return delegate.evaluate(input)
        }
    }

    @Test
    fun pefAndPm25Available_usesFuzzy() {
        val result = useCase(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0))
        assertEquals("Fuzzy Mamdani", result.method)
        assertEquals(58.658, requireNotNull(result.riskScore) { "riskScore null" }, tol)
        assertEquals(RiskLevel.MENENGAH, result.riskLevel)
    }

    @Test
    fun pefMissing_usesGina() {
        val result = useCase(RiskInput(controlScore = 1, pefPercent = null, pm25 = 45.0))
        assertEquals("GINA (crisp)", result.method)
        assertNull(result.riskScore)
    }

    @Test
    fun pm25Missing_usesGina() {
        val result = useCase(RiskInput(controlScore = 3, pefPercent = 75.0, pm25 = null))
        assertEquals("GINA (crisp)", result.method)
        assertEquals(RiskLevel.TINGGI, result.riskLevel)
    }

    @Test
    fun bothMissing_usesGina() {
        val result = useCase(RiskInput(controlScore = 0, pefPercent = null, pm25 = null))
        assertEquals("GINA (crisp)", result.method)
        assertEquals(RiskLevel.RENDAH, result.riskLevel)
    }

    @Test
    fun fuzzyCrispOutputNull_fallsBackToGina() {
        val kb = AsthmaFuzzyKnowledgeBase
        val emptyFuzzy = FuzzyExacerbationRiskEvaluator(
            MamdaniEngine(listOf(kb.kontrol, kb.pef, kb.pm25), kb.risiko, rules = emptyList()),
        )
        val result = AssessRiskUseCase(emptyFuzzy, gina)(RiskInput(2, 75.0, 45.0))
        assertEquals("GINA (crisp)", result.method)
        assertEquals(RiskLevel.MENENGAH, result.riskLevel)
    }

    @Test
    fun fuzzySucceeds_ginaNotCalled() {
        val countingFuzzy = CountingEvaluator(fuzzy)
        val countingGina = CountingEvaluator(gina)
        AssessRiskUseCase(countingFuzzy, countingGina)(RiskInput(0, 95.0, 10.0))
        assertEquals(1, countingFuzzy.calls)
        assertEquals(0, countingGina.calls)
    }

    @Test
    fun inputIncomplete_fuzzyNotCalled() {
        val countingFuzzy = CountingEvaluator(fuzzy)
        val countingGina = CountingEvaluator(gina)
        AssessRiskUseCase(countingFuzzy, countingGina)(RiskInput(0, null, 10.0))
        assertEquals(0, countingFuzzy.calls)
        assertEquals(1, countingGina.calls)
    }
}

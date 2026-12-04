package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.fuzzy.MamdaniEngine
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyExacerbationRiskEvaluatorTest {

    private val tol = 0.01
    private val evaluator = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())

    private fun evaluate(score: Int, pef: Double?, pm25: Double?) =
        evaluator.evaluate(RiskInput(controlScore = score, pefPercent = pef, pm25 = pm25))

    private fun score(result: RiskAssessment): Double =
        requireNotNull(result.riskScore) { "riskScore seharusnya tidak null" }

    @Test
    fun methodName() {
        assertEquals("Fuzzy Mamdani", evaluator.methodName)
        assertEquals("Fuzzy Mamdani", evaluate(1, 75.0, 45.0).method)
    }

    @Test
    fun vector_1_75_45_menengah() {
        val result = evaluate(1, 75.0, 45.0)
        assertEquals(58.658, score(result), tol)
        assertEquals(RiskLevel.MENENGAH, result.riskLevel)
        assertEquals(AsthmaControlLevel.TERKONTROL_SEBAGIAN, result.controlLevel)
        assertEquals(ActionZone.KUNING, result.actionZone)
        assertEquals(4, result.firedRules.size)
        assertTrue(result.firedRules[0].startsWith("R5: "))
        assertTrue(result.recommendations.any { it.contains("masker") })
    }

    @Test
    fun vector_0_95_10_rendah() {
        val result = evaluate(0, 95.0, 10.0)
        assertEquals(15.295, score(result), tol)
        assertEquals(RiskLevel.RENDAH, result.riskLevel)
        assertEquals(ActionZone.HIJAU, result.actionZone)
        assertEquals(AsthmaControlLevel.TERKONTROL, result.controlLevel)
    }

    @Test
    fun vector_4_40_100_tinggi() {
        val result = evaluate(4, 40.0, 100.0)
        assertEquals(84.705, score(result), tol)
        assertEquals(RiskLevel.TINGGI, result.riskLevel)
        assertEquals(ActionZone.MERAH, result.actionZone)
        assertEquals(AsthmaControlLevel.TIDAK_TERKONTROL, result.controlLevel)
        assertTrue(result.recommendations.any { it.contains("IGD") })
    }

    @Test
    fun vector_0_95_80_menengah() {
        val result = evaluate(0, 95.0, 80.0)
        assertEquals(50.0, score(result), tol)
        assertEquals(RiskLevel.MENENGAH, result.riskLevel)
    }

    @Test
    fun missingPefOrPm25_riskScoreNull() {
        val noPef = evaluate(2, null, 45.0)
        assertNull(noPef.riskScore)
        assertEquals(RiskLevel.MENENGAH, noPef.riskLevel)
        assertNull(noPef.actionZone)
        assertNull(evaluate(2, 75.0, null).riskScore)
    }

    @Test
    fun crispOutputNull_riskScoreNull() {
        val kb = AsthmaFuzzyKnowledgeBase
        val empty = FuzzyExacerbationRiskEvaluator(
            MamdaniEngine(listOf(kb.kontrol, kb.pef, kb.pm25), kb.risiko, rules = emptyList()),
        )
        val result = empty.evaluate(RiskInput(controlScore = 4, pefPercent = 40.0, pm25 = 100.0))
        assertNull(result.riskScore)
        assertEquals(RiskLevel.TINGGI, result.riskLevel)
        assertTrue(result.firedRules.isEmpty())
    }

    @Test
    fun riskLevelFromScore_boundaries() {
        assertEquals(RiskLevel.RENDAH, RiskLevel.fromScore(0.0))
        assertEquals(RiskLevel.RENDAH, RiskLevel.fromScore(34.99))
        assertEquals(RiskLevel.MENENGAH, RiskLevel.fromScore(35.0))
        assertEquals(RiskLevel.MENENGAH, RiskLevel.fromScore(64.99))
        assertEquals(RiskLevel.TINGGI, RiskLevel.fromScore(65.0))
        assertEquals(RiskLevel.TINGGI, RiskLevel.fromScore(100.0))
    }
}

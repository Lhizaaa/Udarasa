package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GinaSymptomControlEvaluatorTest {

    private val evaluator = GinaSymptomControlEvaluator()

    private fun evaluate(score: Int, pef: Double? = 90.0, pm25: Double? = 10.0) =
        evaluator.evaluate(RiskInput(controlScore = score, pefPercent = pef, pm25 = pm25))

    @Test
    fun methodName() {
        assertEquals("GINA (crisp)", evaluator.methodName)
        assertEquals("GINA (crisp)", evaluate(0).method)
    }

    @Test
    fun score0_terkontrol_rendah() {
        val result = evaluate(0)
        assertEquals(AsthmaControlLevel.TERKONTROL, result.controlLevel)
        assertEquals(RiskLevel.RENDAH, result.riskLevel)
        assertNull(result.riskScore)
    }

    @Test
    fun score1and2_sebagian_menengah() {
        for (score in 1..2) {
            val result = evaluate(score)
            assertEquals(AsthmaControlLevel.TERKONTROL_SEBAGIAN, result.controlLevel)
            assertEquals(RiskLevel.MENENGAH, result.riskLevel)
            assertNull(result.riskScore)
        }
    }

    @Test
    fun score3and4_tidakTerkontrol_tinggi() {
        for (score in 3..4) {
            val result = evaluate(score)
            assertEquals(AsthmaControlLevel.TIDAK_TERKONTROL, result.controlLevel)
            assertEquals(RiskLevel.TINGGI, result.riskLevel)
            assertNull(result.riskScore)
        }
    }

    @Test
    fun copiesInputFields() {
        val result = evaluate(2, pef = 75.0, pm25 = 45.0)
        assertEquals(2, result.controlScore)
        assertEquals(75.0, result.pefPercent)
        assertEquals(45.0, result.pm25)
        assertEquals(0L, result.id)
        assertEquals(1, result.firedRules.size)
    }

    @Test
    fun controlLevelFromScore_outOfRange_throws() {
        assertThrows(IllegalArgumentException::class.java) { AsthmaControlLevel.fromScore(-1) }
        assertThrows(IllegalArgumentException::class.java) { AsthmaControlLevel.fromScore(5) }
    }

    @Test
    fun actionZoneFromPefPercent_boundaries() {
        assertEquals(ActionZone.HIJAU, ActionZone.fromPefPercent(120.0))
        assertEquals(ActionZone.HIJAU, ActionZone.fromPefPercent(80.0))
        assertEquals(ActionZone.KUNING, ActionZone.fromPefPercent(79.99))
        assertEquals(ActionZone.KUNING, ActionZone.fromPefPercent(50.0))
        assertEquals(ActionZone.MERAH, ActionZone.fromPefPercent(49.99))
        assertEquals(ActionZone.MERAH, ActionZone.fromPefPercent(0.0))
        assertNull(ActionZone.fromPefPercent(null))
    }

    @Test
    fun actionZone_inAssessment() {
        assertEquals(ActionZone.KUNING, evaluate(1, pef = 65.0).actionZone)
        assertNull(evaluate(1, pef = null).actionZone)
    }

    @Test
    fun recommendations_redZone_mentionsEmergency() {
        val recs = evaluate(4, pef = 40.0).recommendations
        assertTrue(recs.any { it.contains("IGD") })
    }

    @Test
    fun recommendations_notRedZone_noEmergency() {
        val recs = evaluate(0, pef = 90.0).recommendations
        assertFalse(recs.any { it.contains("IGD") })
    }

    @Test
    fun recommendations_pm25Threshold() {
        assertTrue(evaluate(0, pm25 = 37.5).recommendations.any { it.contains("masker") })
        assertFalse(evaluate(0, pm25 = 37.49).recommendations.any { it.contains("masker") })
        assertFalse(evaluate(0, pm25 = null).recommendations.any { it.contains("masker") })
    }

    @Test
    fun recommendations_disclaimerAlwaysLast() {
        for (score in 0..4) {
            val recs = evaluate(score, pef = 40.0, pm25 = 80.0).recommendations
            assertTrue(recs.last().contains("bukan pengganti dokter"))
        }
    }
}

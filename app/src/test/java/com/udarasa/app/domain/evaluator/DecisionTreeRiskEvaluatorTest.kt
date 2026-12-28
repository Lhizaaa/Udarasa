package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.DecisionStep
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Setiap cabang pohon keputusan, nilai batasnya, dan data yang belum lengkap. */
class DecisionTreeRiskEvaluatorTest {

    private val evaluator = DecisionTreeRiskEvaluator()

    private fun evaluate(score: Int, pef: Double?, pm25: Double?): RiskAssessment =
        evaluator.evaluate(RiskInput(controlScore = score, pefPercent = pef, pm25 = pm25))

    private fun level(score: Int, pef: Double?, pm25: Double?): RiskLevel = evaluate(score, pef, pm25).riskLevel

    private fun answers(result: RiskAssessment): List<String> =
        result.firedRules.map { requireNotNull(DecisionStep.fromText(it)) { "Bukan langkah: $it" }.answer }

    @Test
    fun branches_allFiveOutcomes() {
        assertEquals("berat", RiskLevel.TINGGI, level(4, 95.0, 10.0))
        assertEquals("sedang + polusi tinggi", RiskLevel.TINGGI, level(1, 75.0, 60.0))
        assertEquals("sedang", RiskLevel.MENENGAH, level(1, 75.0, 45.0))
        assertEquals("ringan + polusi tinggi", RiskLevel.MENENGAH, level(0, 95.0, 80.0))
        assertEquals("ringan", RiskLevel.RENDAH, level(0, 95.0, 10.0))
    }

    @Test
    fun severe_symptomsOrRedZone_isEnoughAlone() {
        assertEquals(RiskLevel.TINGGI, level(3, 100.0, 0.0))
        assertEquals(RiskLevel.TINGGI, level(0, 40.0, 0.0))
    }

    @Test
    fun moderate_symptomsOrYellowZone_isEnoughAlone() {
        assertEquals(RiskLevel.MENENGAH, level(2, 100.0, 0.0))
        assertEquals(RiskLevel.MENENGAH, level(0, 60.0, 0.0))
    }

    @Test
    fun peakFlow_boundaries() {
        assertEquals(RiskLevel.TINGGI, level(0, 49.9, 10.0))
        assertEquals(RiskLevel.MENENGAH, level(0, 50.0, 10.0))
        assertEquals(RiskLevel.MENENGAH, level(0, 79.9, 10.0))
        assertEquals(RiskLevel.RENDAH, level(0, 80.0, 10.0))
    }

    @Test
    fun pollution_boundary() {
        assertEquals(RiskLevel.RENDAH, level(0, 95.0, 55.4))
        assertEquals(RiskLevel.MENENGAH, level(0, 95.0, 55.5))
        assertEquals(RiskLevel.MENENGAH, level(1, 95.0, 55.4))
        assertEquals(RiskLevel.TINGGI, level(1, 95.0, 55.5))
    }

    /** Kondisi yang memburuk tidak boleh menurunkan status. */
    @Test
    fun worseInput_neverLowersLevel() {
        val pefs = listOf(100.0, 80.0, 79.0, 50.0, 49.0)
        val pm25s = listOf(0.0, 37.5, 55.4, 55.5, 120.0)
        for (score in 0..4) for (p in pefs.indices) for (m in pm25s.indices) {
            val current = level(score, pefs[p], pm25s[m])
            if (score < 4) assertTrue(level(score + 1, pefs[p], pm25s[m]) >= current)
            if (p < pefs.lastIndex) assertTrue(level(score, pefs[p + 1], pm25s[m]) >= current)
            if (m < pm25s.lastIndex) assertTrue(level(score, pefs[p], pm25s[m + 1]) >= current)
        }
    }

    @Test
    fun missingData_usesWhatIsAvailable() {
        assertEquals("tanpa keduanya", RiskLevel.RENDAH, level(0, null, null))
        assertEquals("tanpa keduanya", RiskLevel.MENENGAH, level(2, null, null))
        assertEquals("tanpa keduanya", RiskLevel.TINGGI, level(3, null, null))
        assertEquals("tanpa tiupan, polusi tinggi", RiskLevel.TINGGI, level(1, null, 60.0))
        assertEquals("tanpa polusi, zona merah", RiskLevel.TINGGI, level(0, 40.0, null))
        assertNull(evaluate(0, null, null).actionZone)
    }

    @Test
    fun path_recordsQuestionsInOrder() {
        val result = evaluate(1, 75.0, 45.0)
        assertEquals("Pohon Keputusan", result.method)
        assertEquals(listOf("Tidak", "Ya", "Tidak"), answers(result))
        assertEquals("Gejala 1–2 \"Ya\" atau tiupan napas 50–79%? → Ya", result.firedRules[1])

        assertEquals("berhenti di pertanyaan pertama", listOf("Ya"), answers(evaluate(4, 40.0, 100.0)))
        assertEquals(listOf("Tidak", "Tidak", "Belum ada data"), answers(evaluate(0, 95.0, null)))
    }

    /** Daftar disimpan di Room dengan pemisah "|", jadi teks langkah tidak boleh memuatnya. */
    @Test
    fun path_hasNoDatabaseSeparator() {
        assertFalse(evaluate(0, 95.0, null).firedRules.any { "|" in it })
    }

    @Test
    fun result_keepsInputsAndRecommendations() {
        val medium = evaluate(1, 75.0, 45.0)
        assertEquals(AsthmaControlLevel.TERKONTROL_SEBAGIAN, medium.controlLevel)
        assertEquals(ActionZone.KUNING, medium.actionZone)
        assertTrue(medium.recommendations.any { it.contains("masker") })
        assertEquals(RECOMMENDATION_DISCLAIMER, medium.recommendations.last())

        val high = evaluate(4, 40.0, 100.0)
        assertEquals(ActionZone.MERAH, high.actionZone)
        assertTrue(high.recommendations.any { it.contains("IGD") })
    }

    @Test
    fun controlLevel_fromScore_boundaries() {
        assertEquals(AsthmaControlLevel.TERKONTROL, AsthmaControlLevel.fromScore(0))
        assertEquals(AsthmaControlLevel.TERKONTROL_SEBAGIAN, AsthmaControlLevel.fromScore(2))
        assertEquals(AsthmaControlLevel.TIDAK_TERKONTROL, AsthmaControlLevel.fromScore(3))
        assertThrows(IllegalArgumentException::class.java) { AsthmaControlLevel.fromScore(-1) }
        assertThrows(IllegalArgumentException::class.java) { AsthmaControlLevel.fromScore(5) }
    }
}

package com.udarasa.app.ui.dashboard

import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.ui.simple.simpleAdviceRes
import com.udarasa.app.ui.simple.simpleLabelRes
import com.udarasa.app.ui.simple.statusLabelRes
import com.udarasa.app.ui.simple.statusSentenceRes
import com.udarasa.app.util.DAY_MILLIS
import com.udarasa.app.util.HOUR_MILLIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Logika murni Beranda (`buildDashboardUiState` + properti turunan [DashboardUiState]). ViewModel-nya sendiri butuh
 * `LocationTracker` (Context), jadi — seperti `AirQualityViewModelTest` — yang diuji adalah pemetaan datanya.
 */
class DashboardViewModelTest {

    private val now = 1_796_418_000_000L
    private val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())

    private fun assessment(assessedAt: Long, input: RiskInput = RiskInput(1, 75.0, 45.0)): RiskAssessment =
        fuzzy.evaluate(input).copy(id = 7L, assessedAt = assessedAt)

    private fun airQuality(usAqiPm25: Int?) = AirQuality(
        latitude = -7.8,
        longitude = 110.4,
        observedAt = now,
        pm25 = 45.0,
        pm10 = null,
        usAqi = usAqiPm25,
        isForecast = false,
        source = "test",
        usAqiPm25 = usAqiPm25,
    )

    private fun state(
        assessment: RiskAssessment? = null,
        airQuality: AirQuality? = null,
        logs: List<MedicationLog> = emptyList(),
    ) = buildDashboardUiState(UserPreferences(userName = "Raka"), assessment, airQuality, logs, now)

    @Test
    fun noAssessment_needsCheckIn_notStale() {
        val state = state()
        assertFalse(state.isLoading)
        assertEquals("Raka", state.userName)
        assertTrue(state.needsCheckIn)
        assertFalse(state.isAssessmentStale)
    }

    @Test
    fun checkIn_boundaryAt24Hours() {
        assertFalse(state(assessment(now - HOUR_MILLIS)).needsCheckIn)
        assertFalse("tepat 24 jam masih segar", state(assessment(now - DAY_MILLIS)).needsCheckIn)

        val stale = state(assessment(now - DAY_MILLIS - 1))
        assertTrue(stale.needsCheckIn)
        assertTrue(stale.isAssessmentStale)
    }

    @Test
    fun latestAssessment_mapsToSimpleStatusWordAndSentence() {
        val medium = requireNotNull(state(assessment(now - HOUR_MILLIS)).latestAssessment)
        assertEquals(R.string.risk_level_medium, medium.riskLevel.statusLabelRes())
        assertEquals(R.string.status_sentence_medium, medium.riskLevel.statusSentenceRes())

        val low = requireNotNull(state(assessment(now - HOUR_MILLIS, RiskInput(0, 95.0, 10.0))).latestAssessment)
        assertEquals(R.string.risk_level_low, low.riskLevel.statusLabelRes())

        val high = requireNotNull(state(assessment(now - HOUR_MILLIS, RiskInput(4, 40.0, 100.0))).latestAssessment)
        assertEquals(R.string.risk_level_high, high.riskLevel.statusLabelRes())
        assertEquals(R.string.status_sentence_high, high.riskLevel.statusSentenceRes())
    }

    @Test
    fun relieverUses_countOnlyRelieverWithinSevenDays() {
        val logs = listOf(
            MedicationLog(takenAt = now - 7 * DAY_MILLIS, type = MedicationType.PELEGA, puffs = 1),
            MedicationLog(takenAt = now - 2 * DAY_MILLIS, type = MedicationType.PELEGA, puffs = 1),
            MedicationLog(takenAt = now - HOUR_MILLIS, type = MedicationType.PELEGA, puffs = 2),
            MedicationLog(takenAt = now - HOUR_MILLIS, type = MedicationType.PENGONTROL, puffs = 2),
            MedicationLog(takenAt = now - 7 * DAY_MILLIS - 1, type = MedicationType.PELEGA, puffs = 1),
        )

        val state = state(logs = logs)

        assertEquals(3, state.relieverUsesLast7Days)
        assertTrue(state.showRelieverWarning)
        assertFalse(state(logs = logs.drop(1)).showRelieverWarning)
    }

    @Test
    fun airQualityCategory_fromPm25SubIndex_withSimpleAdvice() {
        assertNull(state().airQualityCategory)
        assertNull("cache lama tanpa usAqiPm25", state(airQuality = airQuality(null)).airQualityCategory)

        val unhealthy = requireNotNull(state(airQuality = airQuality(124)).airQualityCategory)
        assertEquals(AqiCategory.TIDAK_SEHAT_SENSITIF, unhealthy)
        assertEquals(R.string.aqi_unhealthy_sensitive, unhealthy.simpleLabelRes())
        assertEquals(R.string.step_pollution, unhealthy.simpleAdviceRes())

        assertEquals(AqiCategory.BAIK, state(airQuality = airQuality(40)).airQualityCategory)
    }
}

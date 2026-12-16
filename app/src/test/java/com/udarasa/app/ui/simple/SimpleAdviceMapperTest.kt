package com.udarasa.app.ui.simple

import com.udarasa.app.R
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleAdviceMapperTest {

    private val lowPm25 = 10.0
    private val highPm25 = 80.0
    private val pm25Values = listOf(null, lowPm25, 37.4, 37.5, highPm25)
    private val zones = listOf(null, ActionZone.HIJAU, ActionZone.KUNING, ActionZone.MERAH)

    private val lowSteps = listOf(R.string.step_low_1, R.string.step_low_2)
    private val mediumSteps = listOf(R.string.step_medium_1, R.string.step_medium_2, R.string.step_medium_3)
    private val highSteps = listOf(R.string.step_high_1, R.string.step_high_2, R.string.step_high_3)

    @Test
    fun lowPollution_returnsBaseStepsPerLevel() {
        assertEquals(lowSteps, simpleSteps(RiskLevel.RENDAH, ActionZone.HIJAU, lowPm25))
        assertEquals(mediumSteps, simpleSteps(RiskLevel.MENENGAH, ActionZone.KUNING, lowPm25))
        assertEquals(highSteps, simpleSteps(RiskLevel.TINGGI, ActionZone.KUNING, lowPm25))
    }

    @Test
    fun highPollution_replacesLastStepWithMask() {
        assertEquals(
            listOf(R.string.step_low_1, R.string.step_pollution),
            simpleSteps(RiskLevel.RENDAH, ActionZone.HIJAU, highPm25),
        )
        assertEquals(
            listOf(R.string.step_medium_1, R.string.step_medium_2, R.string.step_pollution),
            simpleSteps(RiskLevel.MENENGAH, ActionZone.HIJAU, highPm25),
        )
        assertEquals(
            listOf(R.string.step_high_1, R.string.step_high_2, R.string.step_pollution),
            simpleSteps(RiskLevel.TINGGI, ActionZone.MERAH, highPm25),
        )
    }

    @Test
    fun pollutionThreshold_isInclusiveAt37_5() {
        assertEquals(mediumSteps, simpleSteps(RiskLevel.MENENGAH, null, 37.4))
        assertEquals(R.string.step_pollution, simpleSteps(RiskLevel.MENENGAH, null, 37.5).last())
    }

    @Test
    fun missingPm25_returnsBaseSteps() {
        assertEquals(lowSteps, simpleSteps(RiskLevel.RENDAH, null, null))
        assertEquals(mediumSteps, simpleSteps(RiskLevel.MENENGAH, null, null))
        assertEquals(highSteps, simpleSteps(RiskLevel.TINGGI, null, null))
    }

    @Test
    fun redZone_doesNotChangeSteps() {
        RiskLevel.entries.forEach { level ->
            pm25Values.forEach { pm25 ->
                assertEquals(simpleSteps(level, null, pm25), simpleSteps(level, ActionZone.MERAH, pm25))
            }
        }
    }

    @Test
    fun everyCombination_hasAtMostThreeDistinctSteps() {
        RiskLevel.entries.forEach { level ->
            zones.forEach { zone ->
                pm25Values.forEach { pm25 ->
                    val steps = simpleSteps(level, zone, pm25)
                    assertTrue("$level/$zone/$pm25 → ${steps.size} langkah", steps.size in 1..MAX_SIMPLE_STEPS)
                    assertEquals(steps.size, steps.toSet().size)
                }
            }
        }
    }

    @Test
    fun emergencyBanner_onlyForRedZone_atAnyLevel() {
        RiskLevel.entries.forEach { level ->
            assertTrue(showEmergencyBanner(ActionZone.MERAH, level))
            assertFalse(showEmergencyBanner(ActionZone.KUNING, level))
            assertFalse(showEmergencyBanner(ActionZone.HIJAU, level))
            assertFalse(showEmergencyBanner(null, level))
        }
    }

    @Test
    fun reasons_threeRowsInOrder_symptomsPeakFlowPollution() {
        val reasons = simpleReasons(AsthmaControlLevel.TERKONTROL_SEBAGIAN, ActionZone.KUNING, 45.0)
        assertEquals(
            listOf(R.string.reason_symptoms, R.string.reason_pef, R.string.reason_pollution),
            reasons.map { it.labelRes },
        )
        assertEquals(
            listOf(R.string.control_partly, R.string.zone_yellow, R.string.aqi_unhealthy_sensitive),
            reasons.map { it.valueRes },
        )
        assertEquals(listOf(SimpleTone.CAUTION, SimpleTone.CAUTION, SimpleTone.CAUTION), reasons.map { it.tone })
    }

    @Test
    fun reasons_tonePerControlLevelAndZone() {
        assertEquals(SimpleTone.GOOD, simpleReasons(AsthmaControlLevel.TERKONTROL, null, null)[0].tone)
        assertEquals(SimpleTone.CAUTION, simpleReasons(AsthmaControlLevel.TERKONTROL_SEBAGIAN, null, null)[0].tone)
        assertEquals(SimpleTone.ALERT, simpleReasons(AsthmaControlLevel.TIDAK_TERKONTROL, null, null)[0].tone)

        assertEquals(SimpleTone.GOOD, simpleReasons(AsthmaControlLevel.TERKONTROL, ActionZone.HIJAU, null)[1].tone)
        assertEquals(SimpleTone.CAUTION, simpleReasons(AsthmaControlLevel.TERKONTROL, ActionZone.KUNING, null)[1].tone)
        assertEquals(SimpleTone.ALERT, simpleReasons(AsthmaControlLevel.TERKONTROL, ActionZone.MERAH, null)[1].tone)
    }

    @Test
    fun reasons_pollutionBandsAtWhoThresholds() {
        fun pollution(pm25: Double) = simpleReasons(AsthmaControlLevel.TERKONTROL, ActionZone.HIJAU, pm25)[2]
        assertEquals(R.string.aqi_good to SimpleTone.GOOD, pollution(15.0).let { it.valueRes to it.tone })
        assertEquals(R.string.aqi_moderate to SimpleTone.CAUTION, pollution(37.5).let { it.valueRes to it.tone })
        assertEquals(R.string.aqi_unhealthy_sensitive to SimpleTone.CAUTION, pollution(75.0).let { it.valueRes to it.tone })
        assertEquals(R.string.aqi_unhealthy to SimpleTone.ALERT, pollution(80.0).let { it.valueRes to it.tone })
    }

    @Test
    fun reasons_missingPeakFlowAndPollution_areNeutralWords() {
        val reasons = simpleReasons(AsthmaControlLevel.TERKONTROL, null, null)
        assertEquals(R.string.pef_not_measured, reasons[1].valueRes)
        assertEquals(SimpleTone.NEUTRAL, reasons[1].tone)
        assertEquals(R.string.pollution_no_data, reasons[2].valueRes)
        assertEquals(SimpleTone.NEUTRAL, reasons[2].tone)
    }

    @Test
    fun simpleReasons_searchingBestPef_noZone_saysSearching() {
        val searching = simpleReasons(AsthmaControlLevel.TERKONTROL, null, null, searchingBestPef = true)[1]
        assertEquals(R.string.pef_searching_best, searching.valueRes)
        assertEquals(SimpleTone.NEUTRAL, searching.tone)
        assertEquals(R.string.pef_not_measured, simpleReasons(AsthmaControlLevel.TERKONTROL, null, null)[1].valueRes)
        assertEquals(
            R.string.zone_green,
            simpleReasons(AsthmaControlLevel.TERKONTROL, ActionZone.HIJAU, null, searchingBestPef = true)[1].valueRes,
        )
    }
}

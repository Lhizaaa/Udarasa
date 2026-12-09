package com.udarasa.app.ui.simple

import com.udarasa.app.R
import com.udarasa.app.domain.model.ActionZone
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
}

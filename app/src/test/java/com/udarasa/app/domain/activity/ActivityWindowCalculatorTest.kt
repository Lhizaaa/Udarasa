package com.udarasa.app.domain.activity

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Vektor uji V1–V10 dari `docs/ACTIVITY_WINDOW.md` (Asia/Jakarta, Senin 7 Desember 2026). */
class ActivityWindowCalculatorTest {

    private val calculator = ActivityWindowCalculator(zoneId = WIB)

    @Test
    fun v1_dataA_recommendedWithBestAndAvoidWindow() {
        val advice = calculator.calculate(DATA_A, now = at(5, 30))

        assertEquals(ActivityAdviceStatus.RECOMMENDED, advice.status)
        assertWindow(advice.bestWindow, startHour = 7, endHour = 9, max = 10.0, mean = 9.5)
        assertWindow(advice.avoidWindow, startHour = 13, endHour = 15, max = 42.0, mean = 41.0)
        assertEquals("jam 20 di luar rentang", (6..19).map { at(it) }, advice.hours.map { it.time })
        assertEquals(2, advice.durationHours)
        assertNull(advice.basedOnRiskLevel)
        assertEquals(at(5, 30), advice.generatedAt)
    }

    @Test
    fun v2_moderateRisk_caution() {
        val advice = calculator.calculate(DATA_A, now = at(5, 30), latestAssessment = assessment(RiskLevel.MENENGAH))

        assertEquals(ActivityAdviceStatus.CAUTION, advice.status)
        assertWindow(advice.bestWindow, startHour = 7, endHour = 9, max = 10.0, mean = 9.5)
        assertEquals(RiskLevel.MENENGAH, advice.basedOnRiskLevel)
    }

    @Test
    fun v3_highRiskOrRedZone_postponeButBestStillCalculated() {
        listOf(
            assessment(RiskLevel.TINGGI),
            assessment(RiskLevel.RENDAH, ActionZone.MERAH),
        ).forEach { latest ->
            val advice = calculator.calculate(DATA_A, now = at(5, 30), latestAssessment = latest)

            assertEquals(ActivityAdviceStatus.POSTPONE_HEALTH, advice.status)
            assertWindow(advice.bestWindow, startHour = 7, endHour = 9, max = 10.0, mean = 9.5)
        }
    }

    @Test
    fun v4_durationOneAndThreeHours() {
        val one = calculator.calculate(DATA_A, now = at(5, 30), durationHours = 1)
        assertWindow(one.bestWindow, startHour = 8, endHour = 9, max = 9.0, mean = 9.0)
        assertWindow(one.avoidWindow, startHour = 14, endHour = 15, max = 42.0, mean = 42.0)

        val three = calculator.calculate(DATA_A, now = at(5, 30), durationHours = 3)
        assertWindow(three.bestWindow, startHour = 6, endHour = 9, max = 12.0, mean = 10.33)
        assertWindow(three.avoidWindow, startHour = 13, endHour = 16, max = 42.0, mean = 40.0)
        assertEquals(3, three.durationHours)
    }

    @Test
    fun v5_pollutedAllDay_stayIndoor() {
        val forecast = (6..19).map { hour -> point(hour, 40.0 + hour) }

        val advice = calculator.calculate(forecast, now = at(5, 30))

        assertEquals(ActivityAdviceStatus.STAY_INDOOR, advice.status)
        assertWindow(advice.bestWindow, startHour = 6, endHour = 8, max = 47.0, mean = 46.5)
        assertWindow(advice.avoidWindow, startHour = 18, endHour = 20, max = 59.0, mean = 58.5)
    }

    @Test
    fun v6_nullHourIsNotCrossed() {
        val forecast = listOf(point(6, 12.0), point(7, null), point(8, 20.0), point(9, 22.0))

        val advice = calculator.calculate(forecast, now = at(5, 30))

        assertEquals(ActivityAdviceStatus.CAUTION, advice.status)
        assertWindow(advice.bestWindow, startHour = 8, endHour = 10, max = 22.0, mean = 21.0)
        assertNull(advice.avoidWindow)
        assertEquals("jam null tetap ada di strip", 4, advice.hours.size)
    }

    @Test
    fun v7_emptyOrPastForecast_noData() {
        listOf(
            calculator.calculate(emptyList(), now = at(5, 30)),
            calculator.calculate(DATA_A, now = at(20, 30)),
        ).forEach { advice ->
            assertEquals(ActivityAdviceStatus.NO_DATA, advice.status)
            assertNull(advice.bestWindow)
            assertNull(advice.avoidWindow)
        }
    }

    @Test
    fun v8_eveningNow_bestWindowTomorrowMorning() {
        val forecast = listOf(
            point(18, 30.0),
            point(19, 26.0),
            point(6, 11.0, TUESDAY),
            point(7, 9.0, TUESDAY),
            point(8, 13.0, TUESDAY),
        )

        val advice = calculator.calculate(forecast, now = at(18, 30))

        assertEquals(ActivityAdviceStatus.RECOMMENDED, advice.status)
        assertWindow(advice.bestWindow, startHour = 6, endHour = 8, max = 11.0, mean = 10.0, day = TUESDAY)
        assertNull(advice.avoidWindow)
    }

    @Test
    fun v9_currentHourIsIncluded() {
        val advice = calculator.calculate(DATA_A, now = at(7, 40))

        assertWindow(advice.bestWindow, startHour = 7, endHour = 9, max = 10.0, mean = 9.5)
        assertEquals(at(7), advice.hours.first().time)
    }

    @Test
    fun v10_figmaMockupData() {
        val plain = calculator.calculate(DATA_B, now = at(7))
        assertEquals(ActivityAdviceStatus.RECOMMENDED, plain.status)
        assertWindow(plain.bestWindow, startHour = 13, endHour = 15, max = 15.0, mean = 14.5)
        assertWindow(plain.avoidWindow, startHour = 18, endHour = 20, max = 46.0, mean = 44.0)
        assertEquals("jam 06 sudah lewat", at(7), plain.hours.first().time)

        listOf(
            assessment(RiskLevel.MENENGAH),
            assessment(RiskLevel.RENDAH, ActionZone.KUNING),
        ).forEach { latest ->
            val advice = calculator.calculate(DATA_B, now = at(7), latestAssessment = latest)
            assertEquals(ActivityAdviceStatus.CAUTION, advice.status)
            assertWindow(advice.bestWindow, startHour = 13, endHour = 15, max = 15.0, mean = 14.5)
        }
    }

    @Test
    fun currentConditionsAndDuplicates_handledAsDocumented() {
        val forecast = DATA_A + point(7, 99.0).copy(isForecast = false) + point(8, 50.0) + point(8, 8.0)

        val advice = calculator.calculate(forecast, now = at(5, 30))

        assertEquals("titik ganda → yang terakhir; isForecast=false diabaikan", 14, advice.hours.size)
        assertEquals(8.0, advice.hours.first { it.time == at(8) }.pm25)
        assertWindow(advice.bestWindow, startHour = 7, endHour = 9, max = 10.0, mean = 9.0)
    }

    private fun assertWindow(
        window: ActivityWindow?,
        startHour: Int,
        endHour: Int,
        max: Double,
        mean: Double,
        day: LocalDate = MONDAY,
    ) {
        val actual = requireNotNull(window) { "jendela diharapkan ada" }
        assertEquals("startAt", at(startHour, day = day), actual.startAt)
        assertEquals("endAt", at(endHour, day = day), actual.endAt)
        assertEquals("maxPm25", max, actual.maxPm25, TOL)
        assertEquals("meanPm25", mean, actual.meanPm25, TOL)
    }

    private companion object {
        const val TOL = 0.01
        val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 7)
        val TUESDAY: LocalDate = MONDAY.plusDays(1)

        /** Data A: pagi bersih, siang tercemar (jam 20 di luar rentang 06–20). */
        val DATA_A = listOf(12, 10, 9, 14, 20, 28, 35, 40, 42, 38, 30, 22, 18, 16, 15)
            .mapIndexed { index, pm25 -> point(6 + index, pm25.toDouble()) }

        /** Data B: contoh mockup Figma, pagi & sore tercemar, bersih tengah hari. */
        val DATA_B = listOf(48, 45, 40, 34, 26, 20, 16, 14, 15, 18, 24, 33, 42, 46)
            .mapIndexed { index, pm25 -> point(6 + index, pm25.toDouble()) }

        fun at(hour: Int, minute: Int = 0, day: LocalDate = MONDAY): Long =
            day.atTime(LocalTime.of(hour, minute)).atZone(WIB).toInstant().toEpochMilli()

        fun point(hour: Int, pm25: Double?, day: LocalDate = MONDAY) = AirQuality(
            latitude = -7.8,
            longitude = 110.37,
            observedAt = at(hour, day = day),
            pm25 = pm25,
            pm10 = null,
            usAqi = null,
            isForecast = true,
            source = "test",
        )

        fun assessment(riskLevel: RiskLevel, zone: ActionZone? = null) = RiskAssessment(
            assessedAt = at(5),
            controlScore = 1,
            controlLevel = AsthmaControlLevel.TERKONTROL_SEBAGIAN,
            pefPercent = null,
            pm25 = null,
            riskScore = null,
            riskLevel = riskLevel,
            actionZone = zone,
            method = "test",
            firedRules = emptyList(),
            recommendations = emptyList(),
        )
    }
}

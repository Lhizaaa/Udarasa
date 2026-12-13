package com.udarasa.app.ui.components

import com.udarasa.app.R
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ActivityWindowFormatterTest {

    @Test
    fun timeRange_usesDotsAndEnDash() {
        assertEquals("07.00–09.00", ActivityWindowFormatter.timeRange(window(7, 9), WIB))
        assertEquals("18.00–20.00", ActivityWindowFormatter.timeRange(window(18, 20), WIB))
        assertEquals("08.00–09.00", ActivityWindowFormatter.timeRange(window(8, 9), WIB))
    }

    @Test
    fun dayOffset_sameDayIsZero() {
        assertEquals(0, ActivityWindowFormatter.dayOffset(window(13, 15), now = at(5, 30), zoneId = WIB))
        assertEquals("jam berjalan tetap hari ini", 0, ActivityWindowFormatter.dayOffset(window(7, 9), at(7, 40), WIB))
    }

    /** V8 `docs/ACTIVITY_WINDOW.md`: now 18.30, jendela terbaik besok 06.00–08.00 → dayOffset = 1. */
    @Test
    fun dayOffset_v8BestWindowTomorrowIsOne() {
        val forecast = listOf(
            point(18, 30.0),
            point(19, 26.0),
            point(6, 11.0, TUESDAY),
            point(7, 9.0, TUESDAY),
            point(8, 13.0, TUESDAY),
        )
        val advice = ActivityWindowCalculator(WIB).calculate(forecast, now = at(18, 30))
        val best = requireNotNull(advice.bestWindow) { "V8 harus punya jendela terbaik" }

        assertEquals(1, ActivityWindowFormatter.dayOffset(best, advice.generatedAt, WIB))
        assertEquals("06.00–08.00", ActivityWindowFormatter.timeRange(best, WIB))
    }

    /** 06.00 WIB = 23.00 UTC hari sebelumnya; hari dihitung di zona lokal, bukan UTC. */
    @Test
    fun dayOffset_usesLocalZoneNotUtc() {
        val tomorrowMorning = window(6, 8, TUESDAY)

        assertEquals(1, ActivityWindowFormatter.dayOffset(tomorrowMorning, now = at(23, 30), zoneId = WIB))
        assertEquals(0, ActivityWindowFormatter.dayOffset(tomorrowMorning, now = at(23, 30), zoneId = ZoneId.of("UTC")))
    }

    @Test
    fun statusTextRes_eachStatusHasOneSentence() {
        assertEquals(R.string.activity_status_recommended, statusRes(ActivityAdviceStatus.RECOMMENDED))
        assertEquals(R.string.activity_status_caution, statusRes(ActivityAdviceStatus.CAUTION))
        assertEquals(R.string.activity_status_stay_indoor, statusRes(ActivityAdviceStatus.STAY_INDOOR))
        assertEquals(R.string.activity_status_postpone, statusRes(ActivityAdviceStatus.POSTPONE_HEALTH))
        assertEquals(R.string.activity_status_no_data, statusRes(ActivityAdviceStatus.NO_DATA, withWindow = false))
    }

    @Test
    fun statusTextRes_postponeWinsEvenWithWindow_noWindowMeansNoData() {
        assertEquals(R.string.activity_status_postpone, statusRes(ActivityAdviceStatus.POSTPONE_HEALTH, withWindow = true))
        assertEquals(R.string.activity_status_postpone, statusRes(ActivityAdviceStatus.POSTPONE_HEALTH, withWindow = false))
        assertEquals(R.string.activity_status_no_data, statusRes(ActivityAdviceStatus.RECOMMENDED, withWindow = false))
    }

    @Test
    fun pillLabelRes_wordsPerStatus_noPillWithoutData() {
        assertEquals(R.string.activity_pill_recommended, ActivityWindowFormatter.pillLabelRes(ActivityAdviceStatus.RECOMMENDED))
        assertEquals(R.string.activity_pill_caution, ActivityWindowFormatter.pillLabelRes(ActivityAdviceStatus.CAUTION))
        assertEquals(R.string.activity_pill_stay_indoor, ActivityWindowFormatter.pillLabelRes(ActivityAdviceStatus.STAY_INDOOR))
        assertEquals(R.string.activity_pill_postpone, ActivityWindowFormatter.pillLabelRes(ActivityAdviceStatus.POSTPONE_HEALTH))
        assertNull(ActivityWindowFormatter.pillLabelRes(ActivityAdviceStatus.NO_DATA))
    }

    @Test
    fun simpleTexts_withoutNumbers_detailTextsWithNumbers() {
        assertEquals(R.string.activity_avoid_simple, ActivityWindowFormatter.avoidTextRes(showDetails = false))
        assertEquals(R.string.activity_avoid, ActivityWindowFormatter.avoidTextRes(showDetails = true))
        assertEquals(
            listOf(R.string.activity_legend_good, R.string.activity_legend_moderate, R.string.activity_legend_poor),
            ActivityWindowFormatter.legendRes(showDetails = false),
        )
        assertEquals(
            listOf(
                R.string.activity_legend_good_detail,
                R.string.activity_legend_moderate_detail,
                R.string.activity_legend_poor_detail,
            ),
            ActivityWindowFormatter.legendRes(showDetails = true),
        )
    }

    @Test
    fun stripDescriptionRes_wordsWhenSimple_numbersWhenDetail() {
        assertEquals(R.string.activity_strip_description_simple, ActivityWindowFormatter.stripDescriptionRes(false, hasWindow = true))
        assertEquals(
            R.string.activity_strip_description_no_window_simple,
            ActivityWindowFormatter.stripDescriptionRes(false, hasWindow = false),
        )
        assertEquals(R.string.activity_strip_description, ActivityWindowFormatter.stripDescriptionRes(true, hasWindow = true))
        assertEquals(R.string.activity_strip_description_no_window, ActivityWindowFormatter.stripDescriptionRes(true, hasWindow = false))
    }

    private fun statusRes(status: ActivityAdviceStatus, withWindow: Boolean = true): Int =
        ActivityWindowFormatter.statusTextRes(
            ActivityAdvice(
                status = status,
                bestWindow = if (withWindow) window(13, 15) else null,
                avoidWindow = null,
                durationHours = 2,
                hours = emptyList(),
                basedOnRiskLevel = if (status == ActivityAdviceStatus.POSTPONE_HEALTH) RiskLevel.TINGGI else null,
                generatedAt = at(7),
            ),
        )

    private companion object {
        val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 7)
        val TUESDAY: LocalDate = MONDAY.plusDays(1)

        fun at(hour: Int, minute: Int = 0, day: LocalDate = MONDAY): Long =
            day.atTime(LocalTime.of(hour, minute)).atZone(WIB).toInstant().toEpochMilli()

        fun window(startHour: Int, endHour: Int, day: LocalDate = MONDAY) =
            ActivityWindow(at(startHour, day = day), at(endHour, day = day), maxPm25 = 10.0, meanPm25 = 9.5)

        fun point(hour: Int, pm25: Double, day: LocalDate = MONDAY) = AirQuality(
            latitude = 0.0,
            longitude = 0.0,
            observedAt = at(hour, day = day),
            pm25 = pm25,
            pm10 = null,
            usAqi = null,
            isForecast = true,
            source = "test",
        )
    }
}

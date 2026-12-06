package com.udarasa.app.ui.components

import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import org.junit.Assert.assertEquals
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

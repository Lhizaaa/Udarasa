package com.udarasa.app.domain.pef

import com.udarasa.app.domain.model.PeakFlowReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PefBaselineTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val start = at(2026, 12, 1, 8)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 9): Long =
        LocalDateTime.of(year, month, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Tanggal pada hari ke-[day] pencarian (hari 1 = 1 Des 2026). */
    private fun onDay(day: Int, hour: Int = 9): Long =
        LocalDate.of(2026, 12, 1).plusDays(day - 1L).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun reading(at: Long, value: Int) = PeakFlowReading(measuredAt = at, valueLpm = value, personalBestLpm = value)

    @Test
    fun dayIndex_firstDayIsOne() {
        assertEquals(1, PefBaseline.dayIndex(start, start, zone))
        assertEquals(1, PefBaseline.dayIndex(start, onDay(1, hour = 23), zone))
    }

    @Test
    fun dayIndex_day14() {
        assertEquals(14, PefBaseline.dayIndex(start, onDay(14), zone))
    }

    @Test
    fun dayIndex_day15IsCappedAt14ForDisplay() {
        assertEquals(14, PefBaseline.dayIndex(start, onDay(15), zone))
        assertEquals(15, PefBaseline.rawDayIndex(start, onDay(15), zone))
    }

    @Test
    fun isComplete_day14WithSixReadings() {
        assertTrue(PefBaseline.isComplete(start, onDay(14), readingsSinceStart = 6, zone = zone))
    }

    @Test
    fun isComplete_day14WithFiveReadingsContinues() {
        assertFalse(PefBaseline.isComplete(start, onDay(14), readingsSinceStart = 5, zone = zone))
        assertFalse(PefBaseline.isComplete(start, onDay(20), readingsSinceStart = 5, zone = zone))
    }

    @Test
    fun isComplete_day13WithManyReadingsNotYet() {
        assertFalse(PefBaseline.isComplete(start, onDay(13), readingsSinceStart = 20, zone = zone))
    }

    @Test
    fun isComplete_day28UsesWhatExistsWhenAtLeastOne() {
        assertFalse(PefBaseline.isComplete(start, onDay(27), readingsSinceStart = 1, zone = zone))
        assertTrue(PefBaseline.isComplete(start, onDay(28), readingsSinceStart = 1, zone = zone))
    }

    @Test
    fun isComplete_day28WithoutReadingsContinues() {
        assertFalse(PefBaseline.isComplete(start, onDay(28), readingsSinceStart = 0, zone = zone))
        assertFalse(PefBaseline.isComplete(start, onDay(40), readingsSinceStart = 0, zone = zone))
    }

    @Test
    fun bestSoFar_ignoresReadingsBeforeStart() {
        val readings = listOf(
            reading(start - 1, 600),
            reading(onDay(2), 380),
            reading(onDay(3, hour = 17), 420),
            reading(onDay(4), 400),
        )

        assertEquals(420, PefBaseline.bestSoFar(readings, start))
        assertEquals(3, PefBaseline.readingsSince(readings, start).size)
    }

    @Test
    fun bestSoFar_nullWithoutReadings() {
        assertNull(PefBaseline.bestSoFar(emptyList(), start))
        assertNull(PefBaseline.bestSoFar(listOf(reading(start - 1, 500)), start))
    }

    @Test
    fun isNewBest_strictlyGreater() {
        assertTrue(PefBaseline.isNewBest(501, 500))
        assertFalse(PefBaseline.isNewBest(500, 500))
        assertFalse(PefBaseline.isNewBest(499, 500))
    }

    @Test
    fun isNewBest_falseWithoutBest() {
        assertFalse(PefBaseline.isNewBest(500, null))
    }

    @Test
    fun recheckDue_exactlySixMonths() {
        val updated = at(2026, 6, 15)

        assertFalse(PefBaseline.recheckDue(updated, at(2026, 12, 14, 23), zone))
        assertTrue(PefBaseline.recheckDue(updated, at(2026, 12, 15, 0), zone))
        assertTrue(PefBaseline.recheckDue(updated, at(2027, 2, 1), zone))
        assertEquals(LocalDate.of(2026, 12, 15), PefBaseline.recheckDate(updated, zone))
    }

    @Test
    fun recheckDue_falseWithoutUpdateDate() {
        assertFalse(PefBaseline.recheckDue(null, at(2030, 1, 1), zone))
        assertNull(PefBaseline.recheckDate(null, zone))
    }

    @Test
    fun isMorning_beforeNoon() {
        assertTrue(PefBaseline.isMorning(onDay(1, hour = 11), zone))
        assertFalse(PefBaseline.isMorning(onDay(1, hour = 12), zone))
    }
}

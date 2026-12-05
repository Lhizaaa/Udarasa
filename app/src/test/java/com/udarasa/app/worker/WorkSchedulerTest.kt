package com.udarasa.app.worker

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class WorkSchedulerTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun at(hour: Int, minute: Int, second: Int = 0): Long =
        LocalDateTime.of(2026, 12, 5, hour, minute, second).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun beforeReminderTime_schedulesLaterToday() {
        assertEquals(TimeUnit.HOURS.toMillis(1), WorkScheduler.millisUntilNext(at(6, 0), 7, 0, zone))
    }

    @Test
    fun minutesAreTakenIntoAccount() {
        assertEquals(TimeUnit.MINUTES.toMillis(31), WorkScheduler.millisUntilNext(at(6, 59), 7, 30, zone))
    }

    @Test
    fun afterReminderTime_schedulesTomorrow() {
        assertEquals(TimeUnit.HOURS.toMillis(23), WorkScheduler.millisUntilNext(at(8, 0), 7, 0, zone))
    }

    @Test
    fun exactlyAtReminderTime_schedulesTomorrow() {
        assertEquals(TimeUnit.DAYS.toMillis(1), WorkScheduler.millisUntilNext(at(7, 0), 7, 0, zone))
    }

    @Test
    fun usesGivenZone_utcMidnightIsSevenWib() {
        val utcMidnight = LocalDateTime.of(2026, 12, 5, 0, 0).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals(TimeUnit.MINUTES.toMillis(30), WorkScheduler.millisUntilNext(utcMidnight, 7, 30, zone))
    }
}

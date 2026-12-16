package com.udarasa.app.util

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class DateTimeExtTest {

    private fun labelAt(zone: ZoneId, hour: Int = 13, minute: Int = 0): String =
        LocalDateTime.of(2026, 12, 5, hour, minute).atZone(zone).toInstant().toEpochMilli().toTimeZoneLabel(zone)

    @Test
    fun jakarta_isWib() = assertEquals("13.00 WIB", labelAt(ZoneId.of("Asia/Jakarta")))

    @Test
    fun bangkokOffsetPlus7_isAlsoWib() = assertEquals("13.00 WIB", labelAt(ZoneId.of("Asia/Bangkok")))

    @Test
    fun makassar_isWita() = assertEquals("07.05 WITA", labelAt(ZoneId.of("Asia/Makassar"), hour = 7, minute = 5))

    @Test
    fun jayapura_isWit() = assertEquals("21.30 WIT", labelAt(ZoneId.of("Asia/Jayapura"), hour = 21, minute = 30))

    @Test
    fun offsetWithMinutes_isGmtWithDotMinutes() = assertEquals("13.00 GMT+5.30", labelAt(ZoneId.of("Asia/Kolkata")))

    @Test
    fun negativeOffset_isGmtMinus() = assertEquals("13.00 GMT\u22123", labelAt(ZoneOffset.ofHours(-3)))

    @Test
    fun utc_isGmt() = assertEquals("13.00 GMT", labelAt(ZoneOffset.UTC))

    @Test
    fun monthYearLabel_isShortIndonesianMonth() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        val millis = LocalDateTime.of(2026, 12, 5, 9, 0).atZone(jakarta).toInstant().toEpochMilli()
        assertEquals("Des 2026", millis.toMonthYearLabel(jakarta))
    }
}

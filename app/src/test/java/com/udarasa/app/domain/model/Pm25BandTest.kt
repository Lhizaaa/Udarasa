package com.udarasa.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Batas pita PM2.5 sama dengan model fuzzy: 15 (WHO AQG) / 37,5 (IT-3) / 75 (IT-1); nilai batas masuk pita bawah. */
class Pm25BandTest {

    @Test
    fun fromPm25_boundariesBelongToLowerBand() {
        mapOf(
            0.0 to Pm25Band.BAIK,
            15.0 to Pm25Band.BAIK,
            15.01 to Pm25Band.SEDANG,
            37.5 to Pm25Band.SEDANG,
            37.51 to Pm25Band.BURUK,
            75.0 to Pm25Band.BURUK,
            75.01 to Pm25Band.SANGAT_BURUK,
            300.0 to Pm25Band.SANGAT_BURUK,
        ).forEach { (pm25, expected) ->
            assertEquals("PM2.5 $pm25", expected, Pm25Band.fromPm25(pm25))
        }
    }

    @Test
    fun bands_areOrderedFromCleanToWorst() {
        assertEquals(
            listOf(Pm25Band.BAIK, Pm25Band.SEDANG, Pm25Band.BURUK, Pm25Band.SANGAT_BURUK),
            Pm25Band.entries.sorted(),
        )
    }
}

package com.udarasa.app.data.location

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Urutan sumber lokasi `LocationTracker`: current (timeout 10 detik) → lastLocation → DataStore. */
class LocationTrackerTest {

    private val current = -7.80 to 110.37
    private val last = -7.70 to 110.40
    private val stored = -6.20 to 106.80

    @Test
    fun currentAvailable_isUsedFirst() = runTest {
        val result = firstAvailableLocation(current = { current }, last = { last }, stored = { stored })
        assertEquals(current, result)
    }

    @Test
    fun currentNull_fallsBackToLastLocation() = runTest {
        val result = firstAvailableLocation(current = { null }, last = { last }, stored = { stored })
        assertEquals(last, result)
    }

    @Test
    fun currentAndLastNull_fallsBackToStoredCoordinates() = runTest {
        val result = firstAvailableLocation<Pair<Double, Double>>(current = { null }, last = { null }, stored = { stored })
        assertEquals(stored, result)
    }

    @Test
    fun allSourcesNull_returnsNull() = runTest {
        assertNull(firstAvailableLocation<Pair<Double, Double>>(current = { null }, last = { null }, stored = { null }))
    }

    @Test
    fun slowCurrentLocation_timesOutAfterTenSeconds_thenUsesLastLocation() = runTest {
        val result = firstAvailableLocation(
            current = {
                delay(60_000)
                current
            },
            last = { last },
            stored = { stored },
        )
        assertEquals(last, result)
        assertEquals(CURRENT_LOCATION_TIMEOUT_MILLIS, currentTime)
    }

    @Test
    fun currentLocationWithinTimeout_isStillUsed() = runTest {
        val result = firstAvailableLocation(
            current = {
                delay(CURRENT_LOCATION_TIMEOUT_MILLIS - 1)
                current
            },
            last = { last },
            stored = { stored },
        )
        assertEquals(current, result)
    }
}

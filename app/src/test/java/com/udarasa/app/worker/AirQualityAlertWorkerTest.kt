package com.udarasa.app.worker

import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AirQualityAlertWorkerTest {

    private val now = 1_796_418_000_000L
    private val hour = 60 * 60 * 1000L

    private fun forecast(offsetHours: Long, pm25: Double?) = AirQuality(
        latitude = -7.7956,
        longitude = 110.3695,
        observedAt = now + offsetHours * hour,
        pm25 = pm25,
        pm10 = null,
        usAqi = null,
        isForecast = true,
        source = "test",
    )

    @Test
    fun maxWithinNext24Hours_ignoresPastAndLaterData() {
        val data = listOf(
            forecast(-3, 120.0),
            forecast(0, 20.0),
            forecast(6, 41.5),
            forecast(24, 30.0),
            forecast(25, 200.0),
        )
        assertEquals(41.5, requireNotNull(AirQualityAlertWorker.maxForecastPm25(data, now)), 0.001)
    }

    @Test
    fun currentHourCountsEvenIfSlightlyInThePast() {
        val data = listOf(forecast(0, 10.0).copy(observedAt = now - 30 * 60 * 1000L, pm25 = 50.0))
        assertEquals(50.0, requireNotNull(AirQualityAlertWorker.maxForecastPm25(data, now)), 0.001)
    }

    @Test
    fun nullValuesIgnored_andEmptyGivesNull() {
        assertEquals(
            22.0,
            requireNotNull(AirQualityAlertWorker.maxForecastPm25(listOf(forecast(1, null), forecast(2, 22.0)), now)),
            0.001,
        )
        assertNull(AirQualityAlertWorker.maxForecastPm25(listOf(forecast(1, null)), now))
        assertNull(AirQualityAlertWorker.maxForecastPm25(emptyList(), now))
    }

    @Test
    fun thresholdMatchesWhoInterimTarget3() {
        assertEquals(37.5, PM25_ALERT_THRESHOLD, 0.0)
        val max = requireNotNull(AirQualityAlertWorker.maxForecastPm25(listOf(forecast(3, 37.5)), now))
        assertTrue(max >= PM25_ALERT_THRESHOLD)
    }

    private fun advice(status: ActivityAdviceStatus, bestMaxPm25: Double?) = ActivityAdvice(
        status = status,
        bestWindow = bestMaxPm25?.let { ActivityWindow(now, now + 2 * hour, maxPm25 = it, meanPm25 = it - 1) },
        avoidWindow = null,
        durationHours = 2,
        hours = emptyList(),
        basedOnRiskLevel = if (status == ActivityAdviceStatus.POSTPONE_HEALTH) RiskLevel.TINGGI else null,
        generatedAt = now,
    )

    @Test
    fun bestWindowForAlert_onlyWhenMaxAtMostThreshold() {
        assertEquals(10.0, AirQualityAlertWorker.bestWindowForAlert(advice(ActivityAdviceStatus.RECOMMENDED, 10.0))?.maxPm25)
        assertEquals(
            "37,5 masih dipakai (≤ ambang)",
            PM25_ALERT_THRESHOLD,
            AirQualityAlertWorker.bestWindowForAlert(advice(ActivityAdviceStatus.CAUTION, PM25_ALERT_THRESHOLD))?.maxPm25,
        )
        assertNull(AirQualityAlertWorker.bestWindowForAlert(advice(ActivityAdviceStatus.STAY_INDOOR, 38.0)))
        assertNull(AirQualityAlertWorker.bestWindowForAlert(advice(ActivityAdviceStatus.NO_DATA, null)))
    }

    @Test
    fun bestWindowForAlert_skippedWhenPostponeHealth() {
        assertNull(
            "jangan sarankan waktu olahraga saat kondisi asma perlu perhatian",
            AirQualityAlertWorker.bestWindowForAlert(advice(ActivityAdviceStatus.POSTPONE_HEALTH, 10.0)),
        )
    }
}

package com.udarasa.app.ui.airquality

import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.domain.model.AirQuality
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Logika murni layar udara: ringkasan prakiraan harian dan pemilihan state Loading/Success/Error. */
class AirQualityViewModelTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val now = 1_796_418_000_000L // Sabtu, 5 Des 2026 04.00 WIB
    private val today = LocalDate.of(2026, 12, 5)

    private fun hourly(date: LocalDate, hour: Int, pm25: Double?, usAqiPm25: Int?) = AirQuality(
        latitude = -7.8,
        longitude = 110.4,
        observedAt = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
        pm25 = pm25,
        pm10 = null,
        usAqi = null,
        isForecast = true,
        source = "test",
        usAqiPm25 = usAqiPm25,
    )

    @Test
    fun toDailyForecasts_averagesAndMaximumPerLocalDay_ignoringNulls() {
        val forecast = listOf(
            hourly(today, 1, 10.0, 40),
            hourly(today, 13, 20.0, 70),
            hourly(today, 22, null, null),
            hourly(today.plusDays(1), 0, 40.0, 112),
            hourly(today.plusDays(1), 23, null, 90),
        )

        val days = forecast.toDailyForecasts(today, zone)

        assertEquals(listOf(today, today.plusDays(1)), days.map { it.date })
        assertEquals(15.0, requireNotNull(days[0].averagePm25), 0.001)
        assertEquals(20.0, requireNotNull(days[0].maxPm25), 0.001)
        assertEquals(70, days[0].maxUsAqiPm25)
        assertEquals(40.0, requireNotNull(days[1].averagePm25), 0.001)
        assertEquals(112, days[1].maxUsAqiPm25)
    }

    @Test
    fun toDailyForecasts_limitsToFiveDaysFromToday() {
        val forecast = (-1..6).map { offset -> hourly(today.plusDays(offset.toLong()), 12, 10.0 + offset, 50) }

        val days = forecast.toDailyForecasts(today, zone)

        assertEquals(5, days.size)
        assertEquals(today, days.first().date)
        assertEquals(today.plusDays(4), days.last().date)
    }

    @Test
    fun toDailyForecasts_fakeSample_matchesDailyMaximum() = runBlocking {
        val forecast = FakeAirQualityRepository(now).observeForecast().first()

        val days = forecast.toDailyForecasts(today, zone)

        assertEquals(listOf(45.0, 38.0, 28.0, 52.0, 33.0), days.map { it.maxPm25 })
        days.forEach { day -> assertTrue(requireNotNull(day.averagePm25) < requireNotNull(day.maxPm25)) }
    }

    @Test
    fun uiState_withCache_isSuccessEvenWhenRefreshFailed() = runBlocking {
        val repository = FakeAirQualityRepository(now)
        val latest = repository.observeLatest().first()

        val state = toAirQualityUiState(
            latest = latest,
            forecast = repository.observeForecast().first(),
            refresh = AirQualityRefreshState(
                hasAttempted = true,
                errorRes = R.string.air_quality_error,
                messageRes = R.string.air_quality_error,
            ),
            today = today,
            zone = zone,
        )

        val success = state as AirQualityUiState.Success
        assertEquals(45.0, requireNotNull(success.current.pm25), 0.001)
        assertEquals(5, success.forecast.size)
        assertEquals(R.string.air_quality_error, success.messageRes)
    }

    @Test
    fun uiState_withoutCache_loadingBeforeFirstAttempt_errorAfterFailure() {
        val loading = toAirQualityUiState(
            latest = null,
            forecast = emptyList(),
            refresh = AirQualityRefreshState(isRefreshing = true),
            today = today,
            zone = zone,
        )
        assertEquals(AirQualityUiState.Loading, loading)

        val error = toAirQualityUiState(
            latest = null,
            forecast = emptyList(),
            refresh = AirQualityRefreshState(hasAttempted = true, errorRes = R.string.air_quality_no_location),
            today = today,
            zone = zone,
        )
        assertEquals(AirQualityUiState.Error(R.string.air_quality_no_location, isRefreshing = false), error)
    }

    @Test
    fun uiState_successWithoutPlaceName_keepsNull() = runBlocking {
        val repository = FakeAirQualityRepository(now)
        val state = toAirQualityUiState(
            latest = repository.observeLatest().first(),
            forecast = emptyList(),
            refresh = AirQualityRefreshState(hasAttempted = true),
            today = today,
            zone = zone,
        ) as AirQualityUiState.Success
        assertNull(state.placeName)
        assertTrue(state.forecast.isEmpty())
    }
}

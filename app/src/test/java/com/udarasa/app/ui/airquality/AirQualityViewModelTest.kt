package com.udarasa.app.ui.airquality

import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.ui.simple.shortLabelRes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Logika murni layar udara: ringkasan prakiraan harian, pemilihan state Loading/Success/Error, dan saran aktivitas. */
@OptIn(ExperimentalCoroutinesApi::class)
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

    /** Chip "Perkiraan 5 hari" (S07): kata dari pita PM2.5 maks harian, tanpa angka. */
    @Test
    fun toDailyForecasts_fakeSample_chipWordsFromDailyMaximumBand() = runBlocking {
        val days = FakeAirQualityRepository(now).observeForecast().first().toDailyForecasts(today, zone)

        val bands = days.map { day -> day.maxPm25?.let(Pm25Band::fromPm25) }

        assertEquals(listOf(Pm25Band.BURUK, Pm25Band.BURUK, Pm25Band.SEDANG, Pm25Band.BURUK, Pm25Band.SEDANG), bands)
        assertEquals(
            "Buruk, Buruk, Sedang, Buruk, Sedang",
            listOf(
                R.string.activity_legend_poor,
                R.string.activity_legend_poor,
                R.string.activity_legend_moderate,
                R.string.activity_legend_poor,
                R.string.activity_legend_moderate,
            ),
            bands.map { requireNotNull(it) { "maks harian ada" }.shortLabelRes() },
        )
    }

    @Test
    fun forecastChipWord_followsThresholds15_37_5_75() {
        fun word(maxPm25: Double): Int {
            val days = listOf(hourly(today, 12, maxPm25, null)).toDailyForecasts(today, zone)
            return Pm25Band.fromPm25(requireNotNull(days.single().maxPm25)).shortLabelRes()
        }
        assertEquals(R.string.activity_legend_good, word(15.0))
        assertEquals(R.string.activity_legend_moderate, word(15.1))
        assertEquals(R.string.activity_legend_moderate, word(37.5))
        assertEquals(R.string.activity_legend_poor, word(37.6))
        assertEquals("di atas 75 tetap \"Buruk\"", R.string.activity_legend_poor, word(75.1))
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

    @Test
    fun activityAdviceFlow_durationChange_recalculatesAdvice() = runTest {
        val dataA = listOf(12, 10, 9, 14, 20, 28, 35, 40, 42, 38, 30, 22, 18, 16)
            .mapIndexed { index, pm25 -> hourly(today, 6 + index, pm25.toDouble(), null) }
        val useCase = GetActivityAdviceUseCase(
            airQualityRepository = FakeAirQualityRepository(now).apply { setForecast(dataA) },
            asthmaRepository = FakeAsthmaRepository { now },
            calculator = ActivityWindowCalculator(zone),
            nowProvider = { now },
        )
        val durations = MutableStateFlow(DEFAULT_ACTIVITY_DURATION_HOURS)
        val emissions = mutableListOf<ActivityAdvice>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            activityAdviceFlow(durations, useCase).toList(emissions)
        }
        advanceUntilIdle()

        durations.value = 1
        advanceUntilIdle()
        durations.value = 3
        advanceUntilIdle()

        assertEquals(listOf(2, 1, 3), emissions.map { it.durationHours })
        assertEquals(
            "best 07–09 → 08–09 → 06–09",
            listOf(7, 8, 6).map { hourly(today, it, null, null).observedAt },
            emissions.map { requireNotNull(it.bestWindow) { "jendela terbaik" }.startAt },
        )
    }

    @Test
    fun uiState_success_carriesActivityAdviceAndDuration() = runBlocking {
        val repository = FakeAirQualityRepository(now)
        val advice = ActivityWindowCalculator(zone).calculate(emptyList(), now, durationHours = 3)

        val state = toAirQualityUiState(
            latest = repository.observeLatest().first(),
            forecast = emptyList(),
            refresh = AirQualityRefreshState(hasAttempted = true),
            today = today,
            zone = zone,
            activityAdvice = advice,
            activityDurationHours = 3,
        ) as AirQualityUiState.Success

        assertEquals(advice, state.activityAdvice)
        assertEquals(3, state.activityDurationHours)
    }
}

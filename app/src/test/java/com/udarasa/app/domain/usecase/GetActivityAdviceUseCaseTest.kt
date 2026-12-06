package com.udarasa.app.domain.usecase

import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class GetActivityAdviceUseCaseTest {

    private val now = at(5, 30)
    private val airQualityRepository = FakeAirQualityRepository(now).apply { setForecast(CLEAN_MORNING) }
    private val asthmaRepository = FakeAsthmaRepository { now }
    private val useCase = GetActivityAdviceUseCase(
        airQualityRepository = airQualityRepository,
        asthmaRepository = asthmaRepository,
        calculator = ActivityWindowCalculator(zoneId = WIB),
        nowProvider = { now },
    )

    @Test
    fun assessmentOlderThan24Hours_isIgnored() = runTest {
        asthmaRepository.saveAssessment(assessment(RiskLevel.TINGGI, assessedAt = now - 25 * HOUR), 1, null, null)

        val advice = useCase().first()

        assertEquals("status hanya dari udara", ActivityAdviceStatus.RECOMMENDED, advice.status)
        assertNull(advice.basedOnRiskLevel)
    }

    @Test
    fun highRiskAssessmentTwoHoursAgo_postponesExercise() = runTest {
        asthmaRepository.saveAssessment(assessment(RiskLevel.TINGGI, assessedAt = now - 2 * HOUR), 1, null, null)

        val advice = useCase().first()

        assertEquals(ActivityAdviceStatus.POSTPONE_HEALTH, advice.status)
        assertEquals(RiskLevel.TINGGI, advice.basedOnRiskLevel)
        assertEquals(at(7), requireNotNull(advice.bestWindow) { "best tetap dihitung" }.startAt)
    }

    @Test
    fun flowEmitsAgainWhenForecastChanges() = runTest {
        val emissions = mutableListOf<ActivityAdvice>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(durationHours = 2).toList(emissions) }
        advanceUntilIdle()

        airQualityRepository.setForecast((6..19).map { hour -> point(hour, 40.0 + hour) })
        advanceUntilIdle()

        assertEquals(
            listOf(ActivityAdviceStatus.RECOMMENDED, ActivityAdviceStatus.STAY_INDOOR),
            emissions.map { it.status },
        )
        assertEquals(at(6), requireNotNull(emissions.last().bestWindow) { "jendela terbaik" }.startAt)
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 7)

        /** Data A dokumen: pagi bersih (terbaik 07.00–09.00, maks 10). */
        val CLEAN_MORNING = listOf(12, 10, 9, 14, 20, 28, 35, 40, 42, 38, 30, 22, 18, 16)
            .mapIndexed { index, pm25 -> point(6 + index, pm25.toDouble()) }

        fun at(hour: Int, minute: Int = 0): Long =
            MONDAY.atTime(LocalTime.of(hour, minute)).atZone(WIB).toInstant().toEpochMilli()

        fun point(hour: Int, pm25: Double) = AirQuality(
            latitude = -7.8,
            longitude = 110.37,
            observedAt = at(hour),
            pm25 = pm25,
            pm10 = null,
            usAqi = null,
            isForecast = true,
            source = "test",
        )

        fun assessment(riskLevel: RiskLevel, assessedAt: Long) = RiskAssessment(
            assessedAt = assessedAt,
            controlScore = 4,
            controlLevel = AsthmaControlLevel.TIDAK_TERKONTROL,
            pefPercent = null,
            pm25 = null,
            riskScore = null,
            riskLevel = riskLevel,
            actionZone = null,
            method = "GINA (crisp)",
            firedRules = emptyList(),
            recommendations = emptyList(),
        )
    }
}

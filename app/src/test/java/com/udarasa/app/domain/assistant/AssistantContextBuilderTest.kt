package com.udarasa.app.domain.assistant

import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.RiskInput
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class AssistantContextBuilderTest {

    private val wib: ZoneId = ZoneId.of("Asia/Jakarta")
    private val builder = AssistantContextBuilder(zoneId = wib)
    private val monday: LocalDate = LocalDate.of(2026, 12, 7)

    private fun at(hour: Int, minute: Int = 0, day: LocalDate = monday): Long =
        day.atTime(LocalTime.of(hour, minute)).atZone(wib).toInstant().toEpochMilli()

    private fun forecastPoint(hour: Int, pm25: Double, day: LocalDate = monday) = airQuality.copy(
        observedAt = at(hour, day = day),
        pm25 = pm25,
        isForecast = true,
    )

    /** Data A `docs/ACTIVITY_WINDOW.md` (V1): terbaik 07.00–09.00, maks 10, RECOMMENDED. */
    private fun adviceV1(): ActivityAdvice {
        val dataA = listOf(12, 10, 9, 14, 20, 28, 35, 40, 42, 38, 30, 22, 18, 16, 15)
            .mapIndexed { index, pm25 -> forecastPoint(6 + index, pm25.toDouble()) }
        return ActivityWindowCalculator(wib).calculate(dataA, now = at(5, 30))
    }

    private val airQuality = AirQuality(
        latitude = -7.7956,
        longitude = 110.3695,
        observedAt = 1_764_900_000_000,
        pm25 = 45.0,
        pm10 = 60.0,
        usAqi = 124,
        isForecast = false,
        source = "CAMS via Open-Meteo",
        usAqiPm25 = 124,
    )

    private val fuzzyAssessment =
        FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()).evaluate(RiskInput(1, 75.0, 45.0))

    @Test
    fun context_hasNoCoordinatesOrName() {
        val context = builder.build(fuzzyAssessment, airQuality, relieverUses7d = 3)

        listOf("-7.7956", "-7,7956", "7.79", "7,79", "110.36", "110,36", "110.3695", "110,3695").forEach {
            assertFalse("konteks memuat koordinat '$it'", it in context)
        }
        listOf("latitude", "longitude", "lintang", "bujur", "koordinat", "nama").forEach {
            assertFalse("konteks memuat '$it'", context.contains(it, ignoreCase = true))
        }
    }

    @Test
    fun fuzzyContext_containsSystemResults() {
        val context = builder.build(fuzzyAssessment, airQuality, relieverUses7d = 3)

        assertTrue(context, "Fuzzy Mamdani" in context)
        assertTrue(context, "skor 58,7/100" in context)
        assertTrue(context, "tingkat menengah" in context)
        assertTrue(context, "1/4 (terkontrol sebagian)" in context)
        assertTrue(context, "75% dari nilai terbaik (zona kuning)" in context)
        assertTrue(context, "AQI PM2.5 124" in context)
        assertTrue(context, "3 kali" in context)
    }

    @Test
    fun ginaContext_saysNoScore() {
        val gina = GinaSymptomControlEvaluator().evaluate(RiskInput(3, null, null))
        val context = builder.build(gina, null, relieverUses7d = 0)

        assertTrue(context, "tanpa skor (metode GINA)" in context)
        assertTrue(context, "tingkat tinggi" in context)
        assertTrue(context, "PEF: tidak dicatat." in context)
        assertTrue(context, "Kualitas udara terkini: belum tersedia." in context)
    }

    @Test
    fun emptyInputs_stillValidContext() {
        val context = builder.build(null, null, relieverUses7d = 0)

        assertTrue(context, "Penilaian risiko: belum ada." in context)
        assertTrue(context, "0 kali" in context)
    }

    @Test
    fun activityAdvice_addsWindowLineComputedByApp() {
        val context = builder.build(fuzzyAssessment, airQuality, relieverUses7d = 3, activityAdvice = adviceV1())

        assertTrue(
            context,
            "- Jendela aktivitas (dihitung aplikasi): 07.00–09.00, PM2.5 maks 10 µg/m³, status RECOMMENDED." in context,
        )
    }

    @Test
    fun activityAdvice_tomorrowAndNoData_variants() {
        val tomorrow = ActivityWindowCalculator(wib).calculate(
            listOf(
                forecastPoint(18, 30.0),
                forecastPoint(19, 26.0),
                forecastPoint(6, 11.0, monday.plusDays(1)),
                forecastPoint(7, 9.0, monday.plusDays(1)),
            ),
            now = at(18, 30),
        )
        val tomorrowContext = builder.build(null, null, relieverUses7d = 0, activityAdvice = tomorrow)
        assertTrue(tomorrowContext, "besok 06.00–08.00, PM2.5 maks 11 µg/m³, status RECOMMENDED" in tomorrowContext)

        val noData = ActivityWindowCalculator(wib).calculate(emptyList(), now = at(5, 30))
        val noDataContext = builder.build(null, null, relieverUses7d = 0, activityAdvice = noData)
        assertTrue(noDataContext, "Jendela aktivitas (dihitung aplikasi): prakiraan belum tersedia." in noDataContext)
    }

    @Test
    fun withoutActivityAdvice_noWindowLine() {
        val context = builder.build(fuzzyAssessment, airQuality, relieverUses7d = 3)

        assertFalse(context, "Jendela aktivitas" in context)
    }

    @Test
    fun activityAdvice_stillHasNoCoordinatesOrName() {
        val context = builder.build(fuzzyAssessment, airQuality, relieverUses7d = 3, activityAdvice = adviceV1())

        listOf("-7.7956", "-7,7956", "7.79", "7,79", "110.36", "110,36", "110.3695", "110,3695").forEach {
            assertFalse("konteks memuat koordinat '$it'", it in context)
        }
        listOf("latitude", "longitude", "lintang", "bujur", "koordinat", "nama").forEach {
            assertFalse("konteks memuat '$it'", context.contains(it, ignoreCase = true))
        }
    }
}

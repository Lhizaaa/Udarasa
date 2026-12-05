package com.udarasa.app.domain.assistant

import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.RiskInput
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantContextBuilderTest {

    private val builder = AssistantContextBuilder()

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
}

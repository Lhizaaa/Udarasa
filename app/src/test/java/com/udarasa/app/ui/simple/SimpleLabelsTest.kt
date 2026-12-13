package com.udarasa.app.ui.simple

import com.udarasa.app.R
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class SimpleLabelsTest {

    @Test
    fun riskLevel_mapsToStatusWordAndSentence() {
        assertEquals(R.string.risk_level_low, RiskLevel.RENDAH.statusLabelRes())
        assertEquals(R.string.risk_level_medium, RiskLevel.MENENGAH.statusLabelRes())
        assertEquals(R.string.risk_level_high, RiskLevel.TINGGI.statusLabelRes())

        assertEquals(R.string.status_sentence_low, RiskLevel.RENDAH.statusSentenceRes())
        assertEquals(R.string.status_sentence_medium, RiskLevel.MENENGAH.statusSentenceRes())
        assertEquals(R.string.status_sentence_high, RiskLevel.TINGGI.statusSentenceRes())
    }

    @Test
    fun controlLevel_mapsToSymptomWords() {
        assertEquals(R.string.control_controlled, AsthmaControlLevel.TERKONTROL.simpleLabelRes())
        assertEquals(R.string.control_partly, AsthmaControlLevel.TERKONTROL_SEBAGIAN.simpleLabelRes())
        assertEquals(R.string.control_uncontrolled, AsthmaControlLevel.TIDAK_TERKONTROL.simpleLabelRes())
    }

    @Test
    fun actionZone_mapsToPeakFlowWords_nullIsNotMeasured() {
        assertEquals(R.string.zone_green, ActionZone.HIJAU.simpleLabelRes())
        assertEquals(R.string.zone_yellow, ActionZone.KUNING.simpleLabelRes())
        assertEquals(R.string.zone_red, ActionZone.MERAH.simpleLabelRes())
        val notMeasured: ActionZone? = null
        assertEquals(R.string.pef_not_measured, notMeasured.simpleLabelRes())
    }

    @Test
    fun pm25Band_mapsToPollutionWords() {
        assertEquals(R.string.aqi_good, Pm25Band.BAIK.simpleLabelRes())
        assertEquals(R.string.aqi_moderate, Pm25Band.SEDANG.simpleLabelRes())
        assertEquals(R.string.aqi_unhealthy_sensitive, Pm25Band.BURUK.simpleLabelRes())
        assertEquals(R.string.aqi_unhealthy, Pm25Band.SANGAT_BURUK.simpleLabelRes())
    }

    @Test
    fun aqiCategory_mapsToPollutionWords() {
        assertEquals(R.string.aqi_good, AqiCategory.BAIK.simpleLabelRes())
        assertEquals(R.string.aqi_moderate, AqiCategory.SEDANG.simpleLabelRes())
        assertEquals(R.string.aqi_unhealthy_sensitive, AqiCategory.TIDAK_SEHAT_SENSITIF.simpleLabelRes())
        assertEquals(R.string.aqi_unhealthy, AqiCategory.TIDAK_SEHAT.simpleLabelRes())
        assertEquals(R.string.aqi_very_unhealthy, AqiCategory.SANGAT_TIDAK_SEHAT.simpleLabelRes())
        assertEquals(R.string.aqi_hazardous, AqiCategory.BERBAHAYA.simpleLabelRes())
    }

    @Test
    fun eachMapping_givesDistinctLabelPerValue() {
        assertEquals(RiskLevel.entries.size, RiskLevel.entries.map { it.statusLabelRes() }.toSet().size)
        assertEquals(RiskLevel.entries.size, RiskLevel.entries.map { it.statusSentenceRes() }.toSet().size)
        assertEquals(
            AsthmaControlLevel.entries.size,
            AsthmaControlLevel.entries.map { it.simpleLabelRes() }.toSet().size,
        )
        assertEquals(
            ActionZone.entries.size + 1,
            (ActionZone.entries + listOf<ActionZone?>(null)).map { it.simpleLabelRes() }.toSet().size,
        )
        assertEquals(Pm25Band.entries.size, Pm25Band.entries.map { it.simpleLabelRes() }.toSet().size)
        assertEquals(AqiCategory.entries.size, AqiCategory.entries.map { it.simpleLabelRes() }.toSet().size)
    }

    @Test
    fun aqiCategory_mapsToOneAdviceSentence_unhealthyAndAboveUseMaskStep() {
        assertEquals(R.string.air_advice_good, AqiCategory.BAIK.simpleAdviceRes())
        assertEquals(R.string.air_advice_moderate, AqiCategory.SEDANG.simpleAdviceRes())
        listOf(
            AqiCategory.TIDAK_SEHAT_SENSITIF,
            AqiCategory.TIDAK_SEHAT,
            AqiCategory.SANGAT_TIDAK_SEHAT,
            AqiCategory.BERBAHAYA,
        ).forEach { assertEquals("$it", R.string.step_pollution, it.simpleAdviceRes()) }
    }

    @Test
    fun pm25Band_shortLabel_isGoodModeratePoor_forChipAndLegend() {
        assertEquals(R.string.activity_legend_good, Pm25Band.BAIK.shortLabelRes())
        assertEquals(R.string.activity_legend_moderate, Pm25Band.SEDANG.shortLabelRes())
        assertEquals(R.string.activity_legend_poor, Pm25Band.BURUK.shortLabelRes())
        assertEquals("sangat buruk tetap \"Buruk\"", R.string.activity_legend_poor, Pm25Band.SANGAT_BURUK.shortLabelRes())
    }
}

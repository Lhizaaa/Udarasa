package com.udarasa.app.ui.simple

import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.RiskLevel

/** Batas langkah di layar utama ("satu layar, satu pesan utama"). */
const val MAX_SIMPLE_STEPS = 3

/**
 * Langkah "Yang perlu Anda lakukan" (resource id, paling banyak [MAX_SIMPLE_STEPS]) dari hasil cek.
 * Bila polusi tinggi (PM2.5 ≥ 37,5 µg/m³, ambang yang sama dengan rekomendasi domain), langkah terakhir
 * diganti saran masker. Rekomendasi domain tidak diubah; ini hanya versi singkat untuk orang awam.
 * [actionZone] dipertahankan di signature (docs/SIMPLE_UX.md); zona merah ditangani [showEmergencyBanner].
 */
@Suppress("UNUSED_PARAMETER")
fun simpleSteps(riskLevel: RiskLevel, actionZone: ActionZone?, pm25: Double?): List<Int> {
    val base = when (riskLevel) {
        RiskLevel.RENDAH -> listOf(R.string.step_low_1, R.string.step_low_2)
        RiskLevel.MENENGAH -> listOf(R.string.step_medium_1, R.string.step_medium_2, R.string.step_medium_3)
        RiskLevel.TINGGI -> listOf(R.string.step_high_1, R.string.step_high_2, R.string.step_high_3)
    }
    val highPollution = pm25 != null && pm25 >= PM25_ALERT_THRESHOLD
    val steps = if (highPollution) base.dropLast(1) + R.string.step_pollution else base
    return steps.take(MAX_SIMPLE_STEPS)
}

/**
 * Banner darurat merah ("Sesak berat? …") tampil bila tiupan napas sangat menurun (zona MERAH),
 * apa pun status hasil cek. [riskLevel] dipertahankan di signature (docs/SIMPLE_UX.md).
 */
@Suppress("UNUSED_PARAMETER")
fun showEmergencyBanner(actionZone: ActionZone?, riskLevel: RiskLevel): Boolean = actionZone == ActionZone.MERAH

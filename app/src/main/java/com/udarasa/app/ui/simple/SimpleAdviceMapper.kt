package com.udarasa.app.ui.simple

import androidx.annotation.StringRes
import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.model.RiskLevel

/** Batas langkah di layar utama ("satu layar, satu pesan utama"). */
const val MAX_SIMPLE_STEPS = 3

/**
 * Langkah "Yang perlu Anda lakukan" (resource id, paling banyak [MAX_SIMPLE_STEPS]) dari hasil cek.
 * Bila polusi tinggi (PM2.5 ≥ 37,5 µg/m³, ambang yang sama dengan rekomendasi domain), langkah terakhir
 * diganti saran masker. Rekomendasi domain tidak diubah; ini hanya versi singkat untuk orang awam.
 * [actionZone] dipertahankan di signature; zona merah ditangani [showEmergencyBanner].
 */
@Suppress("UNUSED_PARAMETER")
fun simpleSteps(riskLevel: RiskLevel, actionZone: ActionZone?, pm25: Double?): List<Int> {
    val base = when (riskLevel) {
        RiskLevel.RENDAH -> listOf(R.string.step_low_1, R.string.step_low_2)
        RiskLevel.MENENGAH -> listOf(R.string.step_medium_1, R.string.step_medium_2, R.string.step_medium_3)
        RiskLevel.TINGGI -> listOf(R.string.step_high_1, R.string.step_high_2, R.string.step_high_3)
    }
    // Polusi tinggi: langkah terakhir diganti saran masker
    val highPollution = pm25 != null && pm25 >= PM25_ALERT_THRESHOLD
    val steps = if (highPollution) base.dropLast(1) + R.string.step_pollution else base
    return steps.take(MAX_SIMPLE_STEPS)
}

/**
 * Banner darurat merah ("Sesak berat? …") tampil bila tiupan napas sangat menurun (zona MERAH),
 * apa pun status hasil cek. [riskLevel] dipertahankan di signature.
 */
@Suppress("UNUSED_PARAMETER")
fun showEmergencyBanner(actionZone: ActionZone?, riskLevel: RiskLevel): Boolean = actionZone == ActionZone.MERAH

/**
 * Nada warna titik di "Kenapa hasilnya begini?": hijau / kuning / merah, atau netral bila data belum ada.
 *
 * Nada warna alasan.
 */
enum class SimpleTone { GOOD, CAUTION, ALERT, NEUTRAL }

/**
 * Satu baris alasan: label tebal ("Gejala:") + nilai kata ("belum sepenuhnya terkendali") + nada warna.
 *
 * Satu baris alasan hasil.
 */
data class SimpleReason(@StringRes val labelRes: Int, @StringRes val valueRes: Int, val tone: SimpleTone)

/**
 * Tiga baris "Kenapa hasilnya begini?" (gejala, tiupan napas, polusi saat dicek) dari input penilaian, tanpa angka.
 * [searchingBestPef]: tiupan belum dinilai karena angka terbaik masih dicari (13E) → "Sedang mencari angka terbaik".
 * Polusi memakai pita PM2.5 yang sama dengan saran aktivitas; "kurang sehat" tetap kuning, merah hanya "tidak sehat".
 */
fun simpleReasons(
    controlLevel: AsthmaControlLevel,
    actionZone: ActionZone?,
    pm25: Double?,
    searchingBestPef: Boolean = false,
): List<SimpleReason> {
    val symptoms = SimpleReason(
        labelRes = R.string.reason_symptoms,
        valueRes = controlLevel.simpleLabelRes(),
        tone = when (controlLevel) {
            AsthmaControlLevel.TERKONTROL -> SimpleTone.GOOD
            AsthmaControlLevel.TERKONTROL_SEBAGIAN -> SimpleTone.CAUTION
            AsthmaControlLevel.TIDAK_TERKONTROL -> SimpleTone.ALERT
        },
    )
    val peakFlow = SimpleReason(
        labelRes = R.string.reason_pef,
        valueRes = if (actionZone == null && searchingBestPef) R.string.pef_searching_best else actionZone.simpleLabelRes(),
        tone = when (actionZone) {
            ActionZone.HIJAU -> SimpleTone.GOOD
            ActionZone.KUNING -> SimpleTone.CAUTION
            ActionZone.MERAH -> SimpleTone.ALERT
            null -> SimpleTone.NEUTRAL
        },
    )
    val band = pm25?.let(Pm25Band::fromPm25)
    val pollution = SimpleReason(
        labelRes = R.string.reason_pollution,
        valueRes = band?.simpleLabelRes() ?: R.string.pollution_no_data,
        tone = when (band) {
            Pm25Band.BAIK -> SimpleTone.GOOD
            Pm25Band.SEDANG, Pm25Band.BURUK -> SimpleTone.CAUTION
            Pm25Band.SANGAT_BURUK -> SimpleTone.ALERT
            null -> SimpleTone.NEUTRAL
        },
    )
    // Tiga alasan: gejala, tiupan napas, polusi
    return listOf(symptoms, peakFlow, pollution)
}

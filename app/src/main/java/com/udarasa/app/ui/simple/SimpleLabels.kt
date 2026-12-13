package com.udarasa.app.ui.simple

import androidx.annotation.StringRes
import com.udarasa.app.R
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.model.RiskLevel

/*
 * Label bahasa sederhana (docs/SIMPLE_UX.md, "Kamus istilah") untuk hasil domain. Satu-satunya pemetaan
 * enum → teks di UI, agar istilah teknis (risiko RENDAH, Zona Merah, AQI) tidak bocor ke layar utama.
 * Teks berawalan kapital; bila disisipkan di tengah kalimat, pemanggil menurunkannya ke huruf kecil.
 */

/** Kata status hasil cek: Aman / Hati-hati / Waspada. */
@StringRes
fun RiskLevel.statusLabelRes(): Int = when (this) {
    RiskLevel.RENDAH -> R.string.risk_level_low
    RiskLevel.MENENGAH -> R.string.risk_level_medium
    RiskLevel.TINGGI -> R.string.risk_level_high
}

/** Satu kalimat status di bawah kata status. */
@StringRes
fun RiskLevel.statusSentenceRes(): Int = when (this) {
    RiskLevel.RENDAH -> R.string.status_sentence_low
    RiskLevel.MENENGAH -> R.string.status_sentence_medium
    RiskLevel.TINGGI -> R.string.status_sentence_high
}

/** Gejala: Terkendali / Belum sepenuhnya terkendali / Belum terkendali. */
@StringRes
fun AsthmaControlLevel.simpleLabelRes(): Int = when (this) {
    AsthmaControlLevel.TERKONTROL -> R.string.control_controlled
    AsthmaControlLevel.TERKONTROL_SEBAGIAN -> R.string.control_partly
    AsthmaControlLevel.TIDAK_TERKONTROL -> R.string.control_uncontrolled
}

/** Tiupan napas: Baik / Menurun / Sangat menurun; `null` (belum ada tiupan napas) → Belum diukur. */
@StringRes
fun ActionZone?.simpleLabelRes(): Int = when (this) {
    ActionZone.HIJAU -> R.string.zone_green
    ActionZone.KUNING -> R.string.zone_yellow
    ActionZone.MERAH -> R.string.zone_red
    null -> R.string.pef_not_measured
}

/** Polusi dari pita PM2.5: Baik / Sedang / Kurang sehat / Tidak sehat. */
@StringRes
fun Pm25Band.simpleLabelRes(): Int = when (this) {
    Pm25Band.BAIK -> R.string.aqi_good
    Pm25Band.SEDANG -> R.string.aqi_moderate
    Pm25Band.BURUK -> R.string.aqi_unhealthy_sensitive
    Pm25Band.SANGAT_BURUK -> R.string.aqi_unhealthy
}

/**
 * Kata pendek pita PM2.5 untuk tempat sempit (chip Perkiraan 5 hari, legenda strip): Baik / Sedang / Buruk.
 * BURUK dan SANGAT_BURUK sama-sama "Buruk"; warnanya tetap dibedakan.
 */
@StringRes
fun Pm25Band.shortLabelRes(): Int = when (this) {
    Pm25Band.BAIK -> R.string.activity_legend_good
    Pm25Band.SEDANG -> R.string.activity_legend_moderate
    Pm25Band.BURUK, Pm25Band.SANGAT_BURUK -> R.string.activity_legend_poor
}

/** Polusi dari kategori US AQI: Baik … Berbahaya. */
@StringRes
fun AqiCategory.simpleLabelRes(): Int = when (this) {
    AqiCategory.BAIK -> R.string.aqi_good
    AqiCategory.SEDANG -> R.string.aqi_moderate
    AqiCategory.TIDAK_SEHAT_SENSITIF -> R.string.aqi_unhealthy_sensitive
    AqiCategory.TIDAK_SEHAT -> R.string.aqi_unhealthy
    AqiCategory.SANGAT_TIDAK_SEHAT -> R.string.aqi_very_unhealthy
    AqiCategory.BERBAHAYA -> R.string.aqi_hazardous
}

/**
 * Satu kalimat saran polusi (Beranda & Polusi): Baik → aman di luar, Sedang → bawa obat darurat,
 * Kurang sehat ke atas → kurangi kegiatan di luar dan pakai masker (teks sama dengan langkah polusi Hasil Cek).
 */
@StringRes
fun AqiCategory.simpleAdviceRes(): Int = when (this) {
    AqiCategory.BAIK -> R.string.air_advice_good
    AqiCategory.SEDANG -> R.string.air_advice_moderate
    AqiCategory.TIDAK_SEHAT_SENSITIF,
    AqiCategory.TIDAK_SEHAT,
    AqiCategory.SANGAT_TIDAK_SEHAT,
    AqiCategory.BERBAHAYA,
    -> R.string.step_pollution
}

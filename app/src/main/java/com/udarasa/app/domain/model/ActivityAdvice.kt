package com.udarasa.app.domain.model

import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD

/** Batas atas pita PM2.5 (µg/m³) dari pedoman WHO AQG 2021 dan interim target 1. */
private const val PM25_GUIDELINE = 15.0
private const val PM25_INTERIM_TARGET_1 = 75.0

/**
 * Status saran aktivitas luar ruang: udara bersih, hati-hati, lebih baik di dalam ruangan,
 * tunda karena kondisi asma (penilaian terakhir), atau prakiraan belum tersedia.
 *
 * Jenis saran keluar rumah.
 */
enum class ActivityAdviceStatus { RECOMMENDED, CAUTION, STAY_INDOOR, POSTPONE_HEALTH, NO_DATA }

/**
 * Pita PM2.5 per jam dengan ambang WHO (15 / 37,5 / 75 µg/m³), dipakai status &
 * warna strip.
 *
 * Tingkat polusi PM2.5.
 */
enum class Pm25Band {
    BAIK,
    SEDANG,
    BURUK,
    SANGAT_BURUK,
    ;

    companion object {
        /** ≤15 BAIK · ≤37,5 SEDANG · ≤75 BURUK · >75 SANGAT_BURUK. */
        fun fromPm25(v: Double): Pm25Band = when {
            v <= PM25_GUIDELINE -> BAIK
            v <= PM25_ALERT_THRESHOLD -> SEDANG
            v <= PM25_INTERIM_TARGET_1 -> BURUK
            else -> SANGAT_BURUK
        }
    }
}

/**
 * Satu titik prakiraan per jam; [pm25] null bila API tidak mengirim nilai untuk jam itu.
 *
 * PM2.5 pada satu jam.
 */
data class HourlyPm25(val time: Long, val pm25: Double?)

/**
 * Rentang waktu `[startAt, endAt)` berisi titik per jam berurutan, dengan PM2.5 maksimum & rata-ratanya.
 *
 * Rentang waktu beserta PM2.5-nya.
 */
data class ActivityWindow(val startAt: Long, val endAt: Long, val maxPm25: Double, val meanPm25: Double)

/**
 * Saran waktu aktivitas luar yang dihitung kode (bukan AI) dari prakiraan PM2.5 per jam
 * dan penilaian risiko terakhir ≤24 jam ([basedOnRiskLevel]).
 *
 * Paket saran keluar rumah.
 */
data class ActivityAdvice(
    val status: ActivityAdviceStatus,
    val bestWindow: ActivityWindow?,
    val avoidWindow: ActivityWindow?,
    val durationHours: Int,
    val hours: List<HourlyPm25>,
    val basedOnRiskLevel: RiskLevel?,
    val generatedAt: Long,
)

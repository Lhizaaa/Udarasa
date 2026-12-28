package com.udarasa.app.ui.components

import androidx.annotation.StringRes
import com.udarasa.app.R
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toTimeLabel
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Format jendela aktivitas untuk UI & notifikasi: rentang jam lokal ("07.00–09.00"), selisih hari terhadap
 * `now` (0 = hari ini, 1 = besok) agar label "Besok" bisa ditambahkan, dan pemilihan teks kartu
 * (versi kata vs versi angka untuk Detail perhitungan). Fungsi murni agar bisa dites tanpa Compose.
 *
 * Pemformat teks jendela waktu.
 */
object ActivityWindowFormatter {

    fun timeRange(window: ActivityWindow, zoneId: ZoneId = ZoneId.systemDefault()): String =
        "${window.startAt.toTimeLabel(zoneId)}–${window.endAt.toTimeLabel(zoneId)}"

    fun dayOffset(window: ActivityWindow, now: Long, zoneId: ZoneId = ZoneId.systemDefault()): Int =
        ChronoUnit.DAYS.between(now.toLocalDate(zoneId), window.startAt.toLocalDate(zoneId)).toInt()

    /** Satu kalimat saran: tunda olahraga selalu menang; tanpa jendela terbaik → perkiraan belum tersedia. */
    @StringRes
    fun statusTextRes(advice: ActivityAdvice): Int = when {
        advice.status == ActivityAdviceStatus.POSTPONE_HEALTH -> R.string.activity_status_postpone
        advice.bestWindow == null -> R.string.activity_status_no_data
        else -> when (advice.status) {
            ActivityAdviceStatus.RECOMMENDED -> R.string.activity_status_recommended
            ActivityAdviceStatus.CAUTION -> R.string.activity_status_caution
            ActivityAdviceStatus.STAY_INDOOR -> R.string.activity_status_stay_indoor
            ActivityAdviceStatus.POSTPONE_HEALTH,
            ActivityAdviceStatus.NO_DATA,
            -> R.string.activity_status_no_data
        }
    }

    /** Label pill: Aman / Hati-hati / Di dalam saja / Tunda olahraga; `null` (tanpa pill) untuk NO_DATA. */
    @StringRes
    fun pillLabelRes(status: ActivityAdviceStatus): Int? = when (status) {
        ActivityAdviceStatus.RECOMMENDED -> R.string.activity_pill_recommended
        ActivityAdviceStatus.CAUTION -> R.string.activity_pill_caution
        ActivityAdviceStatus.STAY_INDOOR -> R.string.activity_pill_stay_indoor
        ActivityAdviceStatus.POSTPONE_HEALTH -> R.string.activity_pill_postpone
        ActivityAdviceStatus.NO_DATA -> null
    }

    /** "Hindari {waktu}"; Detail perhitungan: "Hindari {waktu} · PM2.5 maks n µg/m³" (argumen ke-2 = maks bulat). */
    @StringRes
    fun avoidTextRes(showDetails: Boolean): Int =
        if (showDetails) R.string.activity_avoid else R.string.activity_avoid_simple

    /** Legenda strip Baik · Sedang · Buruk; Detail perhitungan memakai ambang angka (≤15 · ≤37,5 · >37,5). */
    fun legendRes(showDetails: Boolean): List<Int> = if (showDetails) {
        listOf(R.string.activity_legend_good_detail, R.string.activity_legend_moderate_detail, R.string.activity_legend_poor_detail)
    } else {
        listOf(R.string.activity_legend_good, R.string.activity_legend_moderate, R.string.activity_legend_poor)
    }

    /**
     * Deskripsi pembaca layar untuk strip per jam. Versi kata: argumen jam mulai, jam selesai (+ rentang waktu aman);
     * versi Detail perhitungan: + PM2.5 maks µg/m³ jendela terbaik.
     */
    @StringRes
    fun stripDescriptionRes(showDetails: Boolean, hasWindow: Boolean): Int = when {
        showDetails && hasWindow -> R.string.activity_strip_description
        showDetails -> R.string.activity_strip_description_no_window
        hasWindow -> R.string.activity_strip_description_simple
        else -> R.string.activity_strip_description_no_window_simple
    }
}

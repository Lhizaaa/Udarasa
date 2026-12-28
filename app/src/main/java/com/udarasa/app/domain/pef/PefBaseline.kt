package com.udarasa.app.domain.pef

import com.udarasa.app.domain.model.PeakFlowReading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Aturan pencarian angka tiupan terbaik sebagai fungsi murni.
 * Hari dihitung per tanggal kalender lokal (hari mulai = hari 1) supaya "pagi dan sore selama 2 minggu"
 * sesuai dengan yang dirasakan pengguna, bukan per 24 jam. Tidak menyentuh pohon keputusan: selama mencari,
 * %PEF tidak tersedia sehingga pohon keputusan memakai gejala dan polusi saja.
 *
 * Aturan mencari angka tiupan terbaik dan cek ulang.
 */
object PefBaseline {
    const val TARGET_DAYS = 14
    const val MIN_READINGS = 6
    const val MAX_DAYS = 28
    const val RECHECK_MONTHS = 6L

    /** Batas pagi: catatan sebelum jam ini dihitung "pagi", sesudahnya "sore". */
    const val MORNING_END_HOUR = 12

    /** Hari ke-berapa sejak mulai, tanpa batas atas (hari mulai = 1). */
    fun rawDayIndex(startedAt: Long, now: Long, zone: ZoneId): Int {
        val days = ChronoUnit.DAYS.between(startedAt.localDate(zone), now.localDate(zone))
        // Hari mulai dihitung sebagai hari ke-1
        return (days + 1).coerceAtLeast(1).toInt()
    }

    /** Hari untuk tampilan "Hari {d} dari 14": maksimal 14 selama belum selesai. */
    fun dayIndex(startedAt: Long, now: Long, zone: ZoneId): Int =
        rawDayIndex(startedAt, now, zone).coerceAtMost(TARGET_DAYS)

    /** Catatan yang termasuk pencarian (diukur sejak [startedAt]). */
    fun readingsSince(readings: List<PeakFlowReading>, startedAt: Long): List<PeakFlowReading> =
        readings.filter { it.measuredAt >= startedAt }

    /** Tiupan tertinggi sejak mulai; `null` bila belum ada catatan. */
    fun bestSoFar(readings: List<PeakFlowReading>, startedAt: Long): Int? =
        readingsSince(readings, startedAt).maxOfOrNull { it.valueLpm }

    /**
     * Selesai bila sudah hari ke-14 dengan ≥ 6 catatan; bila catatan kurang, pencarian diperpanjang
     * sampai hari ke-28, lalu memakai yang ada asal minimal 1 catatan.
     */
    fun isComplete(startedAt: Long, now: Long, readingsSinceStart: Int, zone: ZoneId): Boolean {
        val day = rawDayIndex(startedAt, now, zone)
        // Selesai: hari ke-14 dengan >= 6 catatan, atau hari ke-28 dengan >= 1 catatan
        return (day >= TARGET_DAYS && readingsSinceStart >= MIN_READINGS) ||
            (day >= MAX_DAYS && readingsSinceStart >= 1)
    }

    /** Tiupan baru lebih tinggi (bukan sama dengan) dari angka terbaik yang tersimpan. */
    fun isNewBest(valueLpm: Int, bestPef: Int?): Boolean = bestPef != null && valueLpm > bestPef

    /** Tanggal cek ulang angka terbaik: 6 bulan setelah terakhir diperbarui. */
    fun recheckDate(bestPefUpdatedAt: Long?, zone: ZoneId): LocalDate? =
        bestPefUpdatedAt?.localDate(zone)?.plusMonths(RECHECK_MONTHS)

    /** Sudah waktunya cek ulang (tepat 6 bulan atau lebih sejak diperbarui). */
    fun recheckDue(bestPefUpdatedAt: Long?, now: Long, zone: ZoneId): Boolean {
        val due = recheckDate(bestPefUpdatedAt, zone) ?: return false
        return !now.localDate(zone).isBefore(due)
    }

    /** Catatan dibuat pagi (sebelum 12.00 waktu lokal). */
    fun isMorning(measuredAt: Long, zone: ZoneId): Boolean =
        Instant.ofEpochMilli(measuredAt).atZone(zone).hour < MORNING_END_HOUR

    private fun Long.localDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
}

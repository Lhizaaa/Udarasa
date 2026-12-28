package com.udarasa.app.domain.model

/**
 * Pengukuran arus puncak ekspirasi (L/menit) beserta nilai terbaik pribadi saat itu.
 * Persentase dihitung dari keduanya sehingga tetap benar walau nilai terbaik berubah kemudian.
 *
 * Satu catatan tiupan napas.
 */
data class PeakFlowReading(
    val id: Long = 0,
    val measuredAt: Long,
    val valueLpm: Int,
    val personalBestLpm: Int,
) {
    init {
        require(personalBestLpm > 0) { "personalBestLpm harus > 0, didapat $personalBestLpm" }
    }

    val percentOfBest: Double
        get() = valueLpm * 100.0 / personalBestLpm
}

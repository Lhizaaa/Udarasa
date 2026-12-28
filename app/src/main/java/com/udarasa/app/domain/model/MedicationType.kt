package com.udarasa.app.domain.model

/**
 * Jenis obat inhaler: pengontrol (rutin) atau pelega (saat gejala).
 *
 * Obat pencegah atau obat darurat.
 */
enum class MedicationType {
    PENGONTROL,
    PELEGA;

    companion object {
        /** GINA: pelega lebih dari 2× per minggu menandakan asma belum terkontrol. */
        const val RELIEVER_WEEKLY_LIMIT = 2
    }
}

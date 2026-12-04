package com.udarasa.app.domain.model

/**
 * Tingkat kontrol gejala asma menurut GINA 2025 (4 pertanyaan, 4 minggu terakhir).
 * Dipakai evaluator GINA dan sebagai input kontrol untuk SPK fuzzy.
 */
enum class AsthmaControlLevel {
    TERKONTROL,
    TERKONTROL_SEBAGIAN,
    TIDAK_TERKONTROL;

    companion object {
        /** Skor = jumlah jawaban "Ya": 0 → terkontrol, 1–2 → sebagian, 3–4 → tidak terkontrol. */
        fun fromScore(score: Int): AsthmaControlLevel {
            require(score in 0..4) { "Skor kontrol GINA harus 0..4, didapat $score" }
            return when (score) {
                0 -> TERKONTROL
                in 1..2 -> TERKONTROL_SEBAGIAN
                else -> TIDAK_TERKONTROL
            }
        }
    }
}

package com.udarasa.app.domain.model

/**
 * Tingkat risiko eksaserbasi hasil SPK. Titik potong mengikuti perpotongan kurva output fuzzy `risiko`.
 */
enum class RiskLevel {
    RENDAH,
    MENENGAH,
    TINGGI;

    companion object {
        /** Skor 0–100: <35 → RENDAH, <65 → MENENGAH, ≥65 → TINGGI. */
        fun fromScore(s: Double): RiskLevel = when {
            s < 35.0 -> RENDAH
            s < 65.0 -> MENENGAH
            else -> TINGGI
        }
    }
}

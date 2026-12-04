package com.udarasa.app.domain.model

/**
 * Zona rencana aksi asma berdasarkan persentase arus puncak ekspirasi (PEF) terhadap nilai terbaik pribadi.
 */
enum class ActionZone {
    HIJAU,
    KUNING,
    MERAH;

    companion object {
        /** ≥80% → HIJAU, ≥50% → KUNING, <50% → MERAH; tanpa data PEF → `null`. */
        fun fromPefPercent(p: Double?): ActionZone? = when {
            p == null -> null
            p >= 80.0 -> HIJAU
            p >= 50.0 -> KUNING
            else -> MERAH
        }
    }
}

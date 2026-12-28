package com.udarasa.app.domain.model

/**
 * Catatan pemakaian obat inhaler; dipakai untuk memantau frekuensi pelega per minggu.
 *
 * Catatan satu kali pakai obat.
 */
data class MedicationLog(
    val id: Long = 0,
    val takenAt: Long,
    val type: MedicationType,
    val puffs: Int,
    val note: String? = null,
)

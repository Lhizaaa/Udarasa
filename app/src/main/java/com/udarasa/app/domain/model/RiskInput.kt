package com.udarasa.app.domain.model

/**
 * Input SPK risiko eksaserbasi. PEF dan PM2.5 opsional: yang tidak ada dilewati,
 * dan penilaian memakai data yang tersedia.
 *
 * Bahan hitung risiko.
 */
data class RiskInput(
    val controlScore: Int,
    val pefPercent: Double?,
    val pm25: Double?,
)

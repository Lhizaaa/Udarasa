package com.udarasa.app.domain.model

/**
 * Input SPK risiko eksaserbasi. PEF dan PM2.5 opsional: bila salah satunya tidak ada,
 * penilaian jatuh ke evaluator GINA.
 */
data class RiskInput(
    val controlScore: Int,
    val pefPercent: Double?,
    val pm25: Double?,
)

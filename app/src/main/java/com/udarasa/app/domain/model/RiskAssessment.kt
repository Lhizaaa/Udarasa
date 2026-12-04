package com.udarasa.app.domain.model

/**
 * Hasil penilaian risiko eksaserbasi beserta jejak penalarannya (aturan aktif & rekomendasi),
 * disimpan agar riwayat dapat dijelaskan ulang. `riskScore` null untuk metode GINA (crisp).
 */
data class RiskAssessment(
    val id: Long = 0,
    val assessedAt: Long,
    val controlScore: Int,
    val controlLevel: AsthmaControlLevel,
    val pefPercent: Double?,
    val pm25: Double?,
    val riskScore: Double?,
    val riskLevel: RiskLevel,
    val actionZone: ActionZone?,
    val method: String,
    val firedRules: List<String>,
    val recommendations: List<String>,
)

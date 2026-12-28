package com.udarasa.app.domain.model

/**
 * Hasil penilaian risiko eksaserbasi beserta jejak penalarannya, disimpan agar riwayat dapat dijelaskan ulang.
 * [firedRules] berisi jalur pohon keputusan yang dilewati (lihat [DecisionStep]).
 *
 * Hasil akhir penilaian risiko.
 */
data class RiskAssessment(
    val id: Long = 0,
    val assessedAt: Long,
    val controlScore: Int,
    val controlLevel: AsthmaControlLevel,
    val pefPercent: Double?,
    val pm25: Double?,
    val riskLevel: RiskLevel,
    val actionZone: ActionZone?,
    val method: String,
    val firedRules: List<String>,
    val recommendations: List<String>,
)

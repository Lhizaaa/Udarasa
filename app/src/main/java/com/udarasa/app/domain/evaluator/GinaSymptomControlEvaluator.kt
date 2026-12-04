package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel

/**
 * Penilaian crisp berbasis kontrol gejala GINA saja. Menjadi fallback saat PEF atau PM2.5
 * tidak tersedia (mis. offline), sehingga pengguna tetap mendapat hasil.
 */
class GinaSymptomControlEvaluator : AsthmaRiskEvaluator {

    override val methodName: String = "GINA (crisp)"

    override fun evaluate(input: RiskInput): RiskAssessment {
        val controlLevel = AsthmaControlLevel.fromScore(input.controlScore)
        val riskLevel = when (controlLevel) {
            AsthmaControlLevel.TERKONTROL -> RiskLevel.RENDAH
            AsthmaControlLevel.TERKONTROL_SEBAGIAN -> RiskLevel.MENENGAH
            AsthmaControlLevel.TIDAK_TERKONTROL -> RiskLevel.TINGGI
        }
        val actionZone = ActionZone.fromPefPercent(input.pefPercent)
        return RiskAssessment(
            assessedAt = System.currentTimeMillis(),
            controlScore = input.controlScore,
            controlLevel = controlLevel,
            pefPercent = input.pefPercent,
            pm25 = input.pm25,
            riskScore = null,
            riskLevel = riskLevel,
            actionZone = actionZone,
            method = methodName,
            firedRules = listOf("Skor kontrol GINA ${input.controlScore}/4 → ${controlLevel.labelId()}"),
            recommendations = buildRecommendations(riskLevel, actionZone, input.pm25),
        )
    }

    private fun AsthmaControlLevel.labelId(): String = when (this) {
        AsthmaControlLevel.TERKONTROL -> "terkontrol"
        AsthmaControlLevel.TERKONTROL_SEBAGIAN -> "terkontrol sebagian"
        AsthmaControlLevel.TIDAK_TERKONTROL -> "tidak terkontrol"
    }
}

package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.fuzzy.MamdaniEngine
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel

/**
 * Penilaian risiko eksaserbasi dengan fuzzy Mamdani atas kontrol GINA, %PEF, dan PM2.5.
 * Bila input tidak lengkap atau tidak ada aturan aktif, `riskScore` = null (level dari kontrol)
 * sebagai sinyal bagi use case untuk beralih ke GINA, tanpa melempar exception.
 */
class FuzzyExacerbationRiskEvaluator(private val engine: MamdaniEngine) : AsthmaRiskEvaluator {

    override val methodName: String = "Fuzzy Mamdani"

    override fun evaluate(input: RiskInput): RiskAssessment {
        val controlLevel = AsthmaControlLevel.fromScore(input.controlScore)
        val pefPercent = input.pefPercent
        val pm25 = input.pm25

        val result = if (pefPercent != null && pm25 != null) {
            engine.infer(
                mapOf(
                    AsthmaFuzzyKnowledgeBase.KONTROL to input.controlScore.toDouble(),
                    AsthmaFuzzyKnowledgeBase.PEF to pefPercent,
                    AsthmaFuzzyKnowledgeBase.PM25 to pm25,
                ),
            )
        } else {
            null
        }
        val riskScore = result?.crispOutput
        val riskLevel = riskScore?.let(RiskLevel::fromScore) ?: controlLevel.toRiskLevel()
        val actionZone = ActionZone.fromPefPercent(pefPercent)

        return RiskAssessment(
            assessedAt = System.currentTimeMillis(),
            controlScore = input.controlScore,
            controlLevel = controlLevel,
            pefPercent = pefPercent,
            pm25 = pm25,
            riskScore = riskScore,
            riskLevel = riskLevel,
            actionZone = actionZone,
            method = methodName,
            firedRules = result?.firedRules?.map { it.description }.orEmpty(),
            recommendations = buildRecommendations(riskLevel, actionZone, pm25),
        )
    }

    private fun AsthmaControlLevel.toRiskLevel(): RiskLevel = when (this) {
        AsthmaControlLevel.TERKONTROL -> RiskLevel.RENDAH
        AsthmaControlLevel.TERKONTROL_SEBAGIAN -> RiskLevel.MENENGAH
        AsthmaControlLevel.TIDAK_TERKONTROL -> RiskLevel.TINGGI
    }
}

package com.udarasa.app.domain.usecase

import com.udarasa.app.domain.evaluator.AsthmaRiskEvaluator
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput

/**
 * Memilih metode penilaian: fuzzy bila PEF dan PM2.5 tersedia, selain itu GINA.
 * Bila fuzzy tidak menghasilkan skor (tidak ada aturan aktif), hasil GINA dipakai agar selalu ada keputusan.
 */
class AssessRiskUseCase(
    private val fuzzyEvaluator: AsthmaRiskEvaluator,
    private val ginaEvaluator: AsthmaRiskEvaluator,
) {
    operator fun invoke(input: RiskInput): RiskAssessment {
        if (input.pefPercent == null || input.pm25 == null) return ginaEvaluator.evaluate(input)
        val fuzzy = fuzzyEvaluator.evaluate(input)
        return if (fuzzy.riskScore == null) ginaEvaluator.evaluate(input) else fuzzy
    }
}

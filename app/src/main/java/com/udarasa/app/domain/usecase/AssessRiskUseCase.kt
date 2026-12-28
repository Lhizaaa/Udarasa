package com.udarasa.app.domain.usecase

import com.udarasa.app.domain.evaluator.AsthmaRiskEvaluator
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput

/**
 * Satu pintu untuk menilai risiko. ViewModel tidak perlu tahu metodenya, sehingga evaluator bisa diganti
 * tanpa mengubah layar. Data yang belum lengkap (mis. offline) ditangani oleh evaluator.
 *
 * Nilai risiko dari gejala, tiupan napas, dan polusi.
 */
class AssessRiskUseCase(private val evaluator: AsthmaRiskEvaluator) {
    operator fun invoke(input: RiskInput): RiskAssessment = evaluator.evaluate(input)
}

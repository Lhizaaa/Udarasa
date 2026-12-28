package com.udarasa.app.domain.usecase

import com.udarasa.app.domain.evaluator.AsthmaRiskEvaluator
import com.udarasa.app.domain.evaluator.DecisionTreeRiskEvaluator
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class AssessRiskUseCaseTest {

    /** Evaluator pembungkus yang mencatat input yang diterima. */
    private class RecordingEvaluator(private val delegate: AsthmaRiskEvaluator) : AsthmaRiskEvaluator {
        val inputs = mutableListOf<RiskInput>()
        override val methodName: String get() = delegate.methodName
        override fun evaluate(input: RiskInput): RiskAssessment {
            inputs += input
            return delegate.evaluate(input)
        }
    }

    @Test
    fun invoke_passesInputToEvaluatorOnce() {
        val evaluator = RecordingEvaluator(DecisionTreeRiskEvaluator())
        val input = RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0)

        val result = AssessRiskUseCase(evaluator)(input)

        assertEquals(listOf(input), evaluator.inputs)
        assertEquals("Pohon Keputusan", result.method)
        assertEquals(RiskLevel.MENENGAH, result.riskLevel)
    }

    @Test
    fun invoke_incompleteData_stillReturnsResult() {
        val result = AssessRiskUseCase(DecisionTreeRiskEvaluator())(RiskInput(controlScore = 3, pefPercent = null, pm25 = null))
        assertEquals(RiskLevel.TINGGI, result.riskLevel)
    }
}

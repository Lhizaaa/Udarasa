package com.udarasa.app.domain.fuzzy

import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mesin inferensi fuzzy Mamdani: AND = [andOperator] (default min), implikasi min (clip),
 * agregasi max, defuzzifikasi centroid diskrit dengan langkah [step] di semesta output.
 * Operator AND berupa fungsi higher-order agar varian (mis. produk) dapat dibandingkan tanpa mengubah engine.
 */
class MamdaniEngine(
    val inputs: List<FuzzyVariable>,
    val output: FuzzyVariable,
    val rules: List<FuzzyRule>,
    val step: Double = 1.0,
    val andOperator: (List<Double>) -> Double = { it.min() },
) {
    private val inputsByName = inputs.associateBy { it.name }

    init {
        require(step > 0.0) { "step harus > 0, didapat $step" }
        require(inputsByName.size == inputs.size) { "Nama variabel input harus unik" }
        rules.forEach { rule ->
            rule.antecedents.forEach { (variable, term) ->
                val input = requireNotNull(inputsByName[variable]) { "Aturan ${rule.id}: variabel '$variable' tidak dikenal" }
                requireNotNull(input.term(term)) { "Aturan ${rule.id}: term '$term' tidak ada pada '$variable'" }
            }
            requireNotNull(output.term(rule.consequent)) {
                "Aturan ${rule.id}: term output '${rule.consequent}' tidak ada pada '${output.name}'"
            }
        }
    }

    fun infer(crisp: Map<String, Double>): FuzzyResult {
        val memberships = inputs.associate { variable ->
            val x = requireNotNull(crisp[variable.name]) { "Input '${variable.name}' tidak tersedia" }
            variable.name to variable.fuzzify(x)
        }

        val firedRules = rules.mapNotNull { rule ->
            val degrees = rule.antecedents.map { (variable, term) -> memberships.getValue(variable).getValue(term) }
            val strength = andOperator(degrees)
            if (strength > 0.0) {
                FiredRule(rule.id, strength, rule.consequent, "${rule.id}: ${rule.description} (α=${formatAlpha(strength)})")
            } else {
                null
            }
        }

        val aggregated = output.terms.associate { term ->
            term.label to (firedRules.filter { it.consequent == term.label }.maxOfOrNull { it.strength } ?: 0.0)
        }

        return FuzzyResult(
            crispOutput = centroid(aggregated),
            inputMemberships = memberships,
            firedRules = firedRules,
            aggregated = aggregated,
        )
    }

    private fun centroid(aggregated: Map<String, Double>): Double? {
        val samples = ((output.max - output.min) / step).roundToInt()
        var numerator = 0.0
        var denominator = 0.0
        for (i in 0..samples) {
            val z = output.min + i * step
            val mu = output.terms.fold(0.0) { acc, term ->
                max(acc, min(aggregated.getValue(term.label), term.degree(z)))
            }
            numerator += z * mu
            denominator += mu
        }
        return if (denominator == 0.0) null else numerator / denominator
    }

    private fun formatAlpha(value: Double): String = String.format(ID_LOCALE, "%.2f", value)

    private companion object {
        val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    }
}

package com.udarasa.app.domain.fuzzy

/**
 * Variabel linguistik dengan semesta [min, max] dan himpunan term-nya.
 * Input di luar semesta di-coerce ke tepi agar nilai ekstrem tetap tergolong term terluar.
 */
class FuzzyVariable(
    val name: String,
    val min: Double,
    val max: Double,
    val terms: List<MembershipFunction>,
) {
    init {
        require(min < max) { "FuzzyVariable '$name' butuh min < max, didapat [$min, $max]" }
        require(terms.isNotEmpty()) { "FuzzyVariable '$name' harus memiliki minimal satu term" }
        require(terms.map { it.label }.toSet().size == terms.size) { "Label term pada '$name' harus unik" }
    }

    /** Derajat keanggotaan x di setiap term (urutan sesuai [terms]). */
    fun fuzzify(x: Double): Map<String, Double> {
        val clamped = x.coerceIn(min, max)
        return terms.associate { it.label to it.degree(clamped) }
    }

    /** Term dengan label tertentu, atau `null` bila tidak ada. */
    fun term(label: String): MembershipFunction? = terms.firstOrNull { it.label == label }
}

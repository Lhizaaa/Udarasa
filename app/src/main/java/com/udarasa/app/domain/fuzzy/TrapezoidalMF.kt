package com.udarasa.app.domain.fuzzy

/**
 * Kurva trapesium (a, b, c, d): naik di [a, b], datar 1 di [b, c], turun di [c, d].
 * Bahu kiri/kanan dinyatakan dengan a == b atau c == d (derajat 1 sampai tepi).
 */
class TrapezoidalMF(
    label: String,
    val a: Double,
    val b: Double,
    val c: Double,
    val d: Double,
) : MembershipFunction(label) {

    init {
        require(a <= b && b <= c && c <= d) { "TrapezoidalMF '$label' butuh a ≤ b ≤ c ≤ d, didapat ($a, $b, $c, $d)" }
    }

    override fun degree(x: Double): Double = when {
        x < a || x > d -> 0.0
        x in b..c -> 1.0
        x < b -> (x - a) / (b - a)
        else -> (d - x) / (d - c)
    }
}

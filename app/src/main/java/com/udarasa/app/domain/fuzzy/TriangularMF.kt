package com.udarasa.app.domain.fuzzy

/**
 * Kurva segitiga (a, b, c) dengan puncak di b. Bahu kiri/kanan dinyatakan dengan a == b atau b == c.
 * Diturunkan sebagai trapesium dengan b == c agar perilaku tepinya identik.
 */
class TriangularMF(
    label: String,
    val a: Double,
    val b: Double,
    val c: Double,
) : MembershipFunction(label) {

    init {
        require(a <= b && b <= c) { "TriangularMF '$label' butuh a ≤ b ≤ c, didapat ($a, $b, $c)" }
    }

    private val shape = TrapezoidalMF(label, a, b, b, c)

    override fun degree(x: Double): Double = shape.degree(x)
}

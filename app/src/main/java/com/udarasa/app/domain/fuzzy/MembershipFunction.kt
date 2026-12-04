package com.udarasa.app.domain.fuzzy

/**
 * Fungsi keanggotaan satu himpunan fuzzy (term linguistik), mis. "KUNING" pada variabel PEF.
 * Abstrak agar engine tidak bergantung pada bentuk kurva tertentu.
 */
abstract class MembershipFunction(val label: String) {
    /** Derajat keanggotaan μ(x) ∈ [0, 1]. Tidak meng-coerce x; pembatasan rentang dilakukan [FuzzyVariable.fuzzify]. */
    abstract fun degree(x: Double): Double
}

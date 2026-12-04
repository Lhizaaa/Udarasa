package com.udarasa.app.domain.fuzzy

/**
 * Hasil inferensi lengkap (bukan hanya angka) agar layar hasil dapat menjelaskan
 * derajat keanggotaan, aturan yang aktif, dan agregasi output.
 * `crispOutput` null bila tidak ada aturan yang aktif (penyebut centroid 0).
 */
data class FuzzyResult(
    val crispOutput: Double?,
    val inputMemberships: Map<String, Map<String, Double>>,
    val firedRules: List<FiredRule>,
    val aggregated: Map<String, Double>,
)

/** Aturan yang aktif (α > 0) beserta kekuatan dan deskripsi berbahasa Indonesia. */
data class FiredRule(
    val ruleId: String,
    val strength: Double,
    val consequent: String,
    val description: String,
)

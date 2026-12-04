package com.udarasa.app.domain.fuzzy

/**
 * Aturan JIKA–MAKA Mamdani. `antecedents` memetakan nama variabel input → label term;
 * variabel yang tidak disebut bersifat bebas (tidak membatasi aturan).
 */
data class FuzzyRule(
    val id: String,
    val antecedents: Map<String, String>,
    val consequent: String,
    val description: String,
) {
    init {
        require(antecedents.isNotEmpty()) { "Aturan $id harus memiliki minimal satu antecedent" }
    }
}

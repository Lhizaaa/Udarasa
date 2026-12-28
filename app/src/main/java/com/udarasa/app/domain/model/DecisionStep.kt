package com.udarasa.app.domain.model

/**
 * Satu pertanyaan pohon keputusan beserta jawabannya. Disimpan sebagai teks "pertanyaan? → jawaban"
 * di `RiskAssessment.firedRules`, lalu dibaca kembali untuk Detail perhitungan.
 *
 * Satu langkah di pohon keputusan.
 */
data class DecisionStep(val question: String, val answer: String) {

    fun toText(): String = question + SEPARATOR + answer

    companion object {
        private const val SEPARATOR = " → "

        /** `null` bila teks bukan langkah pohon keputusan (mis. hasil lama dari versi sebelumnya). */
        fun fromText(text: String): DecisionStep? {
            val question = text.substringBefore(SEPARATOR, missingDelimiterValue = "")
            return if (question.endsWith("?")) DecisionStep(question, text.substringAfter(SEPARATOR)) else null
        }
    }
}

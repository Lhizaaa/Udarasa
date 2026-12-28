package com.udarasa.app.domain.assistant

/**
 * Pendeteksi tanda bahaya asma dari teks bahasa Indonesia (sesak berat, sulit bicara, kebiruan, obat darurat/pelega tidak
 * membantu, pingsan). Sengaja konservatif: lebih baik salah memperingatkan daripada melewatkan keadaan darurat,
 * karena pesan darurat dijawab aplikasi tanpa AI.
 *
 * Deteksi kata tanda bahaya; dijawab tanpa AI.
 */
class RedFlagDetector {

    fun isEmergency(text: String): Boolean {
        // Rapikan teks: huruf kecil, buang tanda baca
        val normalized = text.lowercase()
            .replace(NON_LETTER, " ")
            .replace(SPACES, " ")
            .trim()
        if (normalized.isEmpty()) return false
        // Darurat bila salah satu pola cocok
        return PATTERNS.any { it.containsMatchIn(normalized) }
    }

    private companion object {
        val NON_LETTER = Regex("[^a-z0-9 ]")
        val SPACES = Regex("\\s+")
        private const val NOT = "(tidak|tak|gak|ga|nggak|enggak|ngga|gk|tdk)"
        private const val BREATHE = "(ber)?(napas|nafas)"

        val PATTERNS = listOf(
            Regex("\\bsesak (yang )?(berat|parah|sekali|banget|hebat)\\b"),
            Regex("\\b(sangat|amat|parah) sesak\\b"),
            Regex("\\b$NOT (bisa|dapat|mampu|sanggup) $BREATHE\\b"),
            Regex("\\b(sulit|susah|tidak bisa|gak bisa|nggak bisa|tak bisa) (ber)?bicara\\b"),
            Regex("\\b(bibir|kuku|wajah|muka)( \\w+)? (ke)?biru(an)?\\b"),
            Regex("\\b(pelega|obat darurat|inhaler|obat semprot|ventolin|salbutamol)( \\w+){0,2} $NOT (membantu|mempan|ngefek|berefek|bekerja|menolong)\\b"),
            Regex("\\b(pingsan|tidak sadar|hilang kesadaran|kesadaran menurun)\\b"),
        )
    }
}

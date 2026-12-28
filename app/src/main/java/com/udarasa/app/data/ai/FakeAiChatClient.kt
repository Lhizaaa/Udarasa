package com.udarasa.app.data.ai

import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import java.util.Locale

/**
 * [AiChatClient] demo tanpa jaringan: jawaban tetap berdasarkan kata kunci pesan pengguna terakhir.
 * Dipakai otomatis saat kunci API kosong (mode demo Expo) serta di Preview dan test; [isConfigured] selalu false.
 * Gaya jawaban sama dengan instruksi asisten: maks 3 kalimat, tanpa angka dan istilah teknis.
 * Penjelasan hasil cek disusun dari baris "Label untuk pengguna" di konteks agar demo tetap sesuai data pengguna.
 *
 * AI pura-pura untuk mode demo.
 */
class FakeAiChatClient : AiChatClient {

    override val isConfigured: Boolean = false

    override suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String> {
        val question = history.lastOrNull { it.role == ChatRole.USER }?.text?.lowercase(ID_LOCALE).orEmpty()
        val answer = when {
            "jelaskan" in question || "kenapa" in question || "hasil" in question ->
                explainFromLabels(systemInstruction) ?: EXPLAIN
            "beda" in question || "pencegah" in question -> MEDICATION
            "igd" in question || "119" in question || "gawat" in question -> EMERGENCY_ROOM
            listOf("polusi", "masker", "tips", "udara").any { it in question } -> AIR_QUALITY
            else -> GENERAL
        }
        return Result.success("$answer $DEMO_TAG")
    }

    /** "Kondisi Anda hari ini perlu hati-hati. Gejala … dan polusi …. Pakai …" dari baris label konteks; null bila tidak ada. */
    private fun explainFromLabels(systemInstruction: String): String? {
        val line = systemInstruction.lineSequence().firstOrNull { it.startsWith(LABEL_PREFIX) } ?: return null
        val labels = line.removePrefix(LABEL_PREFIX).trimEnd('.').split("; ").associate { part ->
            val key = LABEL_KEYS.firstOrNull { part.startsWith("$it ") } ?: ""
            key to part.removePrefix(key).trim()
        }
        val status = labels["status"] ?: return null
        val condition = when (status) {
            "Aman" -> "Kondisi Anda hari ini aman."
            "Hati-hati" -> "Kondisi Anda hari ini perlu hati-hati."
            "Waspada" -> "Kondisi Anda hari ini perlu waspada."
            else -> return null
        }
        val reason = "Gejala ${labels["gejala"] ?: "belum dicek"} dan polusi ${labels["polusi"] ?: "belum ada data"}."
        val action = when (status) {
            "Aman" -> "Tetap pakai obat pencegah dan bawa obat darurat saat bepergian."
            "Hati-hati" -> "Pakai obat pencegah, bawa obat darurat, dan kurangi kegiatan di luar."
            else -> "Ikuti rencana aksi dari dokter dan siapkan obat darurat."
        }
        return "$condition $reason $action"
    }

    private companion object {
        val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
        const val LABEL_PREFIX = "- Label untuk pengguna: "
        val LABEL_KEYS = listOf("status", "gejala", "tiupan napas", "polusi")
        const val DEMO_TAG = "(Mode demo)"
        const val EXPLAIN =
            "Hasil cek menggabungkan gejala Anda, tiupan napas, dan polusi di sekitar. " +
                "Makin banyak gejala dan makin buruk polusi, makin perlu hati-hati. " +
                "Ikuti langkah di layar Hasil Cek."
        const val MEDICATION =
            "Obat pencegah dipakai rutin setiap hari agar asma tetap terkendali. " +
                "Obat darurat dipakai saat sesak untuk melegakan napas dengan cepat. " +
                "Ikuti cara pakai dari dokter Anda."
        const val EMERGENCY_ROOM =
            "Segera ke IGD atau hubungi 119 bila sesak berat atau sulit bicara. " +
                "Juga bila bibir kebiruan atau obat darurat tidak membantu. " +
                "Jangan menunggu sampai gejala makin parah."
        const val AIR_QUALITY =
            "Saat polusi tinggi, kurangi kegiatan di luar dan pakai masker. " +
                "Pilih jam paling aman di layar Polusi. " +
                "Selalu bawa obat darurat."
        const val GENERAL =
            "Saya bisa menjelaskan hasil cek, tiupan napas, obat, dan polusi. " +
                "Silakan tanyakan dengan kalimat sederhana."
    }
}

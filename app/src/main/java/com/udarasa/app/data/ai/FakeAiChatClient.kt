package com.udarasa.app.data.ai

import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole

/**
 * [AiChatClient] demo tanpa jaringan: jawaban tetap berdasarkan kata kunci pesan pengguna terakhir.
 * Dipakai otomatis saat kunci API kosong (mode demo Expo) serta di Preview dan test; [isConfigured] selalu false.
 */
class FakeAiChatClient : AiChatClient {

    override val isConfigured: Boolean = false

    override suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String> {
        val question = history.lastOrNull { it.role == ChatRole.USER }?.text?.lowercase().orEmpty()
        val answer = when {
            "jelaskan" in question -> EXPLAIN
            "kuning" in question -> YELLOW_ZONE
            "igd" in question || "darurat" in question -> EMERGENCY_ROOM
            "risiko" in question || "kenapa" in question -> WHY_RISK
            "pm2" in question || "udara" in question || "polusi" in question -> AIR_QUALITY
            else -> GENERAL
        }
        return Result.success("$answer $REMINDER")
    }

    private companion object {
        const val REMINDER = "(Mode demo · Ini bukan pengganti dokter.)"
        const val EXPLAIN =
            "Hasil ini menggabungkan jawaban kontrol gejala, nilai PEF, dan kadar PM2.5. " +
                "Makin banyak gejala, makin rendah PEF, dan makin buruk udara, makin tinggi risikonya."
        const val YELLOW_ZONE =
            "Zona kuning berarti PEF Anda 50–79% dari nilai terbaik. Saluran napas mulai menyempit, " +
                "jadi ikuti langkah zona kuning di rencana aksi asma dari dokter dan pantau gejala lebih sering."
        const val EMERGENCY_ROOM =
            "Segera ke IGD atau hubungi 119 bila sesak berat, sulit bicara, bibir kebiruan, " +
                "atau obat pelega tidak membantu. Jangan menunggu sampai gejala makin parah."
        const val WHY_RISK =
            "Tingkat risiko dihitung sistem dari kontrol gejala 4 minggu terakhir, persentase PEF, dan PM2.5 di sekitar Anda. " +
                "Lihat kartu \"Detail teknis\" di Hasil Risiko untuk aturan yang paling berpengaruh."
        const val AIR_QUALITY =
            "PM2.5 adalah partikel halus yang dapat memicu asma. Pedoman WHO 2021 untuk rata-rata 24 jam adalah ≤ 15 µg/m³; " +
                "saat udara buruk, kurangi aktivitas luar ruang dan gunakan masker."
        const val GENERAL =
            "Saya bisa membantu menjelaskan hasil penilaian, zona PEF, dan kualitas udara terkait asma."
    }
}

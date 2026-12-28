package com.udarasa.app.domain.assistant

/**
 * Teks tetap asisten: instruksi sistem untuk model, permintaan penjelasan hasil, dan balasan yang dibuat
 * aplikasi tanpa AI (darurat & gagal). AI hanya menjelaskan; hasil cek tetap berasal dari SPK.
 * Aturan menulis: maks 3 kalimat, tanpa angka hasil ukur dan istilah teknis.
 *
 * Teks tetap untuk AI dan balasan otomatis.
 */
object AssistantPrompts {

    const val SYSTEM_INSTRUCTION: String =
        "Kamu \"Asisten Udarasa\", pendamping edukasi asma untuk orang awam yang baru terdiagnosis. " +
            "Aturan menulis: jawab paling banyak 3 kalimat pendek (≤ 15 kata per kalimat), bahasa sehari-hari, " +
            "sapa dengan \"Anda\", tanpa salam pembuka. " +
            "Jangan menulis angka hasil ukur, satuan, persen, skor, atau istilah teknis (PM2.5, µg/m³, AQI, PEF, GINA, " +
            "pohon keputusan, eksaserbasi). Jam seperti 15.00–17.00 boleh. Pakai kata: Aman/Hati-hati/Waspada, " +
            "gejala terkendali/belum terkendali, tiupan napas baik/menurun, polusi baik/sedang/kurang sehat/tidak sehat, " +
            "obat pencegah, obat darurat, kambuh. " +
            "Pola jawaban hasil cek: (1) kondisi Anda, (2) alasannya, (3) yang perlu dilakukan. " +
            "Gunakan hanya konteks yang diberikan, jangan mengarang. Jangan mendiagnosis, jangan menyarankan atau " +
            "mengubah obat/dosis, jangan membantah hasil aplikasi. " +
            "Untuk keputusan pengobatan arahkan ke dokter. Bila ada tanda bahaya (sesak berat, sulit bicara, " +
            "bibir kebiruan, obat darurat tidak membantu) minta segera ke IGD atau 119. " +
            "Tolak topik di luar asma dan polusi dengan sopan. Jangan menulis disclaimer; aplikasi sudah menampilkannya."

    /** Balasan tetap saat [RedFlagDetector] mendeteksi tanda bahaya; dikirim tanpa memanggil AI. */
    const val EMERGENCY_REPLY: String =
        "Ini bisa tanda serangan asma berat. Segera pakai obat darurat sesuai rencana aksi dari dokter Anda. " +
            "Bila tidak membaik, sulit bicara, atau bibir kebiruan, hubungi 119 atau segera ke IGD."

    /** Balasan saat respons AI kosong, diblokir, atau gagal. */
    const val FALLBACK_REPLY: String = "Maaf, asisten sedang tidak bisa menjawab. Coba lagi nanti."

    /** Permintaan penjelasan sederhana untuk satu hasil cek (pola kondisi–alasan–tindakan). */
    fun explainPrompt(context: String): String =
        "Jelaskan hasil cek asma berikut untuk orang awam dalam 3 kalimat dengan pola kondisi–alasan–tindakan. " +
            "Jangan menulis angka hasil ukur, skor, satuan, atau istilah teknis. Pakai label sederhana di konteks.\n\n" +
            context
}

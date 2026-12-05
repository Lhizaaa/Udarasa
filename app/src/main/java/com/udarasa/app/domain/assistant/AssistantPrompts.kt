package com.udarasa.app.domain.assistant

/**
 * Teks tetap asisten: instruksi sistem untuk model, permintaan penjelasan hasil, dan balasan yang dibuat
 * aplikasi tanpa AI (darurat & gagal). AI hanya menjelaskan; skor tetap berasal dari SPK.
 */
object AssistantPrompts {

    const val SYSTEM_INSTRUCTION: String =
        "Kamu \"Tanya Udarasa\", asisten edukasi asma. Jawab singkat (≤ 5 kalimat), ramah, bahasa awam. " +
            "Gunakan konteks penilaian yang diberikan, jangan mengarang angka. Jangan mendiagnosis, jangan " +
            "menyarankan/mengubah dosis atau obat, jangan membantah skor sistem. Untuk keputusan pengobatan arahkan " +
            "ke rencana aksi asma dari dokter. Bila ada tanda bahaya (sesak berat, sulit bicara, bibir kebiruan, " +
            "pelega tidak membantu) minta segera ke IGD/119. Tolak topik di luar asma/kualitas udara dengan sopan. " +
            "Akhiri jawaban klinis dengan pengingat bahwa ini bukan pengganti dokter."

    /** Balasan tetap saat [RedFlagDetector] mendeteksi tanda bahaya; dikirim tanpa memanggil AI. */
    const val EMERGENCY_REPLY: String =
        "Ini bisa tanda serangan asma berat. Segera gunakan obat pelega sesuai rencana aksi asma Anda. " +
            "Bila tidak membaik dalam beberapa menit, sulit bicara, atau bibir kebiruan, hubungi 119 atau segera ke IGD terdekat. " +
            "Jangan menunggu jawaban aplikasi."

    /** Balasan saat respons AI kosong, diblokir, atau gagal. */
    const val FALLBACK_REPLY: String = "Maaf, asisten sedang tidak bisa menjawab. Coba lagi nanti."

    /** Permintaan "Jelaskan dengan bahasa sederhana" untuk satu hasil penilaian. */
    fun explainPrompt(context: String): String =
        "Jelaskan hasil penilaian risiko asma berikut dengan bahasa sederhana dalam 2–3 kalimat. " +
            "Gunakan hanya angka dari konteks, jangan menghitung ulang atau membantah skor, dan jangan menyarankan obat.\n\n" +
            context
}

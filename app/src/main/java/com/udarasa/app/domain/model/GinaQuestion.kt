package com.udarasa.app.domain.model

/**
 * Empat pertanyaan kontrol gejala GINA (parafrase berbahasa Indonesia) untuk periode 4 minggu terakhir.
 * Tiap jawaban "Ya" menambah 1 poin skor kontrol.
 *
 * Empat pertanyaan gejala; tiap "Ya" = 1 poin.
 */
enum class GinaQuestion(val text: String) {
    DAYTIME_SYMPTOMS("Dalam 4 minggu terakhir, apakah gejala asma muncul di siang hari lebih dari 2 kali seminggu?"),
    NIGHT_WAKING("Dalam 4 minggu terakhir, apakah Anda pernah terbangun di malam hari karena asma?"),
    RELIEVER_NEED("Dalam 4 minggu terakhir, apakah Anda memakai obat pelega lebih dari 2 kali seminggu?"),
    ACTIVITY_LIMITATION("Dalam 4 minggu terakhir, apakah aktivitas Anda terbatas karena asma?"),
}

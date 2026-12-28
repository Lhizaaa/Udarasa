package com.udarasa.app.domain.model

/**
 * Satu pengisian cek gejala GINA. Skor dan tingkat kontrol diturunkan dari jawaban
 * agar tidak pernah tidak sinkron dengan jawaban yang tersimpan.
 *
 * Satu kali isi pertanyaan gejala.
 */
data class SymptomCheck(
    val id: Long = 0,
    val checkedAt: Long,
    val daytimeSymptoms: Boolean,
    val nightWaking: Boolean,
    val relieverNeed: Boolean,
    val activityLimitation: Boolean,
) {
    val controlScore: Int
        get() = listOf(daytimeSymptoms, nightWaking, relieverNeed, activityLimitation).count { it }

    val controlLevel: AsthmaControlLevel
        get() = AsthmaControlLevel.fromScore(controlScore)
}

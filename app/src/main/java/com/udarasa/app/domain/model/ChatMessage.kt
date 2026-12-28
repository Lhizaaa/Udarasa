package com.udarasa.app.domain.model

/**
 * Satu pesan percakapan asisten. [assessmentId] mengaitkan pertanyaan dengan penilaian yang sedang dibahas;
 * [isSafetyNotice] menandai balasan darurat tetap yang dibuat aplikasi tanpa AI.
 *
 * Satu pesan chat.
 */
data class ChatMessage(
    val id: Long = 0,
    val role: ChatRole,
    val text: String,
    val createdAt: Long,
    val assessmentId: Long?,
    val isSafetyNotice: Boolean = false,
)

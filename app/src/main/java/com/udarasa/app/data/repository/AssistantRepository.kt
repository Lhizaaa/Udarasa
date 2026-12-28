package com.udarasa.app.data.repository

import com.udarasa.app.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

/**
 * Sumber data "Asisten Udarasa": riwayat chat (Room) dan penjelasan hasil cek. AI hanya menjelaskan;
 * skor dan tingkat risiko tetap berasal dari SPK.
 * Sejak Tahap 13B, Hasil Cek tidak lagi memanggil [explainAssessment]/[getCachedExplanation] (diganti tombol
 * "Tanya Asisten"). Keduanya dipertahankan karena tercantum di diagram dan memakai
 * `AssistantPrompts.explainPrompt` serta cache `aiExplanation` yang masih ada.
 *
 * Kontrak layanan chat asisten.
 */
interface AssistantRepository {
    fun observeMessages(): Flow<List<ChatMessage>>
    suspend fun sendMessage(text: String, assessmentId: Long?): Result<Unit>
    suspend fun explainAssessment(assessmentId: Long): Result<String>

    /** Penjelasan tersimpan (cache `aiExplanation`) tanpa memanggil AI; `null` bila belum pernah dibuat. */
    suspend fun getCachedExplanation(assessmentId: Long): String?
    suspend fun clearHistory()
}

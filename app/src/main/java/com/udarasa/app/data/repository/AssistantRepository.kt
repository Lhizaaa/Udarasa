package com.udarasa.app.data.repository

import com.udarasa.app.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

/**
 * Sumber data asisten "Tanya Udarasa": riwayat chat (Room) dan penjelasan hasil penilaian. AI hanya menjelaskan;
 * skor dan tingkat risiko tetap berasal dari SPK.
 */
interface AssistantRepository {
    fun observeMessages(): Flow<List<ChatMessage>>
    suspend fun sendMessage(text: String, assessmentId: Long?): Result<Unit>
    suspend fun explainAssessment(assessmentId: Long): Result<String>

    /** Penjelasan tersimpan (cache `aiExplanation`) tanpa memanggil AI; `null` bila belum pernah dibuat. */
    suspend fun getCachedExplanation(assessmentId: Long): String?
    suspend fun clearHistory()
}

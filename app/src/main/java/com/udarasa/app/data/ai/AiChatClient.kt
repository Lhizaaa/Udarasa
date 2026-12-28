package com.udarasa.app.data.ai

import com.udarasa.app.domain.model.ChatMessage

/**
 * Penyedia jawaban AI. Dibuat interface agar penyedia (Gemini) dapat diganti dan agar test serta mode demo
 * memakai [FakeAiChatClient] tanpa jaringan. [isConfigured] = false menandai mode demo (tanpa kunci API).
 *
 * Kontrak penyedia jawaban AI (Gemini atau demo).
 */
interface AiChatClient {
    val isConfigured: Boolean
    suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String>
}

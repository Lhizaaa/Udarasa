package com.udarasa.app.testutil

import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.domain.model.ChatMessage

/**
 * Membungkus klien AI untuk menghitung berapa kali AI benar-benar dipanggil dan menyimpan instruksi terakhir
 * ([lastSystemInstruction]); [failure] memaksa jawaban gagal.
 */
class CountingAiChatClient(
    private val delegate: AiChatClient,
    override val isConfigured: Boolean = delegate.isConfigured,
) : AiChatClient {
    var calls = 0
        private set
    var failure: Throwable? = null
    var lastSystemInstruction: String? = null
        private set

    override suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String> {
        calls++
        lastSystemInstruction = systemInstruction
        failure?.let { return Result.failure(it) }
        return delegate.generate(systemInstruction, history)
    }
}

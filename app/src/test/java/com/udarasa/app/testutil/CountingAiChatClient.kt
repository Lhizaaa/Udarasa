package com.udarasa.app.testutil

import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.domain.model.ChatMessage

/** Membungkus klien AI untuk menghitung berapa kali AI benar-benar dipanggil; [failure] memaksa jawaban gagal. */
class CountingAiChatClient(
    private val delegate: AiChatClient,
    override val isConfigured: Boolean = delegate.isConfigured,
) : AiChatClient {
    var calls = 0
        private set
    var failure: Throwable? = null

    override suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String> {
        calls++
        failure?.let { return Result.failure(it) }
        return delegate.generate(systemInstruction, history)
    }
}

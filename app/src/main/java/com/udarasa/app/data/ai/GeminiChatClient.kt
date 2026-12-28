package com.udarasa.app.data.ai

import com.udarasa.app.data.ai.dto.ContentDto
import com.udarasa.app.data.ai.dto.GenerateContentRequest
import com.udarasa.app.data.ai.dto.PartDto
import com.udarasa.app.data.ai.dto.firstText
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import kotlinx.coroutines.CancellationException

/**
 * [AiChatClient] berbasis Gemini API. Balasan darurat tetap (`isSafetyNotice`) tidak dikirim ke model, dan riwayat
 * selalu dimulai dari pesan pengguna. Respons diblokir, kosong, terpotong karena keamanan, atau galat jaringan
 * dikembalikan sebagai [Result.failure] agar pemanggil menampilkan balasan ramah.
 *
 * AI asli: kirim percakapan ke Gemini, ambil jawabannya.
 */
class GeminiChatClient(
    private val api: GeminiApi,
    private val apiKey: String,
    model: String,
) : AiChatClient {

    private val model: String = model.ifBlank { DEFAULT_MODEL }

    override val isConfigured: Boolean = apiKey.isNotBlank()

    override suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String> {
        // Susun riwayat: buang balasan darurat, mulai dari pesan pengguna
        val contents = history
            .filterNot { it.isSafetyNotice }
            .dropWhile { it.role != ChatRole.USER }
            .map { ContentDto(role = it.role.toGeminiRole(), parts = listOf(PartDto(it.text))) }
        if (contents.isEmpty()) return Result.failure(IllegalArgumentException("Riwayat tanpa pesan pengguna"))

        return try {
            val response = api.generateContent(
                model = model,
                key = apiKey,
                body = GenerateContentRequest(
                    contents = contents,
                    systemInstruction = ContentDto(parts = listOf(PartDto(systemInstruction))),
                ),
            )
            // Periksa apakah jawaban diblokir atau kosong
            val finishReason = response.candidates.firstOrNull()?.finishReason
            val text = response.firstText()
            when {
                finishReason in BLOCKED_FINISH_REASONS -> Result.failure(IllegalStateException("Respons diblokir: $finishReason"))
                text == null -> Result.failure(IllegalStateException("Respons Gemini kosong ($finishReason)"))
                else -> Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun ChatRole.toGeminiRole(): String = when (this) {
        ChatRole.USER -> "user"
        ChatRole.ASSISTANT -> "model"
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash"
        private val BLOCKED_FINISH_REASONS = setOf("SAFETY", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII", "RECITATION")
    }
}

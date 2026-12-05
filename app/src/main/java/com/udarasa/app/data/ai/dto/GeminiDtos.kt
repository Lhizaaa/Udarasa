package com.udarasa.app.data.ai.dto

import kotlinx.serialization.Serializable

/**
 * DTO REST Gemini `generateContent` (JSON camelCase). Semua field respons opsional dan dibaca dengan
 * `ignoreUnknownKeys`, karena API menambah field (mis. `usageMetadata`, `modelVersion`) tanpa pemberitahuan.
 */
@Serializable
data class GenerateContentRequest(
    val contents: List<ContentDto>,
    val systemInstruction: ContentDto? = null,
    val generationConfig: GenerationConfigDto = GenerationConfigDto(),
)

@Serializable
data class ContentDto(
    val role: String? = null,
    val parts: List<PartDto> = emptyList(),
)

@Serializable
data class PartDto(
    val text: String? = null,
)

@Serializable
data class GenerationConfigDto(
    val temperature: Double = 0.3,
    val maxOutputTokens: Int = 512,
)

@Serializable
data class GenerateContentResponse(
    val candidates: List<CandidateDto> = emptyList(),
    val promptFeedback: PromptFeedbackDto? = null,
)

@Serializable
data class CandidateDto(
    val content: ContentDto? = null,
    val finishReason: String? = null,
)

@Serializable
data class PromptFeedbackDto(
    val blockReason: String? = null,
)

/** Teks gabungan `parts` kandidat pertama; `null` bila prompt diblokir, tanpa kandidat, atau teksnya kosong. */
fun GenerateContentResponse.firstText(): String? {
    if (promptFeedback?.blockReason != null) return null
    val text = candidates.firstOrNull()?.content?.parts
        ?.mapNotNull { it.text }
        ?.joinToString("")
        ?.trim()
    return text?.takeIf { it.isNotEmpty() }
}

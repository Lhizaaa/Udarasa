package com.udarasa.app.data.ai

import com.udarasa.app.data.ai.dto.GenerateContentRequest
import com.udarasa.app.data.ai.dto.GenerateContentResponse
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Endpoint Gemini API. Kunci dikirim lewat header (bukan query) agar tidak tercatat di URL.
 *
 * Alamat server Gemini.
 */
interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header(API_KEY_HEADER) key: String,
        @Body body: GenerateContentRequest,
    ): GenerateContentResponse

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/"
        const val API_KEY_HEADER = "x-goog-api-key"
    }
}

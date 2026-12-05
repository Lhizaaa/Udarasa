package com.udarasa.app.data.ai

import com.udarasa.app.data.ai.dto.ContentDto
import com.udarasa.app.data.ai.dto.GenerateContentRequest
import com.udarasa.app.data.ai.dto.GenerateContentResponse
import com.udarasa.app.data.ai.dto.PartDto
import com.udarasa.app.data.ai.dto.firstText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiDtosTest {

    /** Konfigurasi sama dengan `AppContainer.geminiJson`. */
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    /** Bentuk respons `generateContent` (dua part teks, field yang tidak dipakai aplikasi ikut disertakan). */
    private val successResponse = """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  { "text": "Risiko Anda menengah karena kontrol gejala sebagian dan PEF di zona kuning. " },
                  { "text": "Ini bukan pengganti dokter." }
                ],
                "role": "model"
              },
              "finishReason": "STOP",
              "index": 0,
              "safetyRatings": [ { "category": "HARM_CATEGORY_DANGEROUS_CONTENT", "probability": "NEGLIGIBLE" } ]
            }
          ],
          "usageMetadata": { "promptTokenCount": 312, "candidatesTokenCount": 41, "totalTokenCount": 353 },
          "modelVersion": "gemini-3.5-flash",
          "responseId": "abc123"
        }
    """.trimIndent()

    private val blockedResponse = """
        {
          "promptFeedback": { "blockReason": "SAFETY", "safetyRatings": [] },
          "usageMetadata": { "promptTokenCount": 12, "totalTokenCount": 12 }
        }
    """.trimIndent()

    @Test
    fun parseSuccessResponse_joinsPartsAndIgnoresUnknownFields() {
        val response = json.decodeFromString<GenerateContentResponse>(successResponse)

        assertEquals("STOP", response.candidates.single().finishReason)
        assertEquals("model", response.candidates.single().content?.role)
        assertEquals(
            "Risiko Anda menengah karena kontrol gejala sebagian dan PEF di zona kuning. Ini bukan pengganti dokter.",
            response.firstText(),
        )
    }

    @Test
    fun parseBlockedResponse_hasNoText() {
        val response = json.decodeFromString<GenerateContentResponse>(blockedResponse)

        assertEquals("SAFETY", response.promptFeedback?.blockReason)
        assertNull(response.firstText())
    }

    @Test
    fun emptyOrMaxTokensWithoutText_hasNoText() {
        assertNull(json.decodeFromString<GenerateContentResponse>("{}").firstText())
        val truncated = """{ "candidates": [ { "content": { "role": "model" }, "finishReason": "MAX_TOKENS" } ] }"""
        assertNull(json.decodeFromString<GenerateContentResponse>(truncated).firstText())
    }

    @Test
    fun serializeRequest_usesGeminiFieldNamesAndDefaults() {
        val request = GenerateContentRequest(
            contents = listOf(
                ContentDto(role = "user", parts = listOf(PartDto("Apa arti zona kuning?"))),
                ContentDto(role = "model", parts = listOf(PartDto("Zona kuning berarti …"))),
            ),
            systemInstruction = ContentDto(parts = listOf(PartDto("Kamu \"Tanya Udarasa\"…"))),
        )

        val encoded = json.parseToJsonElement(json.encodeToString(GenerateContentRequest.serializer(), request)).jsonObject

        val contents = encoded.getValue("contents").jsonArray
        assertEquals("user", contents[0].jsonObject.getValue("role").jsonPrimitive.content)
        assertEquals("model", contents[1].jsonObject.getValue("role").jsonPrimitive.content)
        val systemInstruction = encoded.getValue("systemInstruction").jsonObject
        assertFalse("role null tidak dikirim", "role" in systemInstruction)
        assertEquals(
            "Kamu \"Tanya Udarasa\"…",
            systemInstruction.getValue("parts").jsonArray[0].jsonObject.getValue("text").jsonPrimitive.content,
        )
        val config = encoded.getValue("generationConfig").jsonObject
        assertEquals(0.3, config.getValue("temperature").jsonPrimitive.double, 0.0)
        assertEquals(512, config.getValue("maxOutputTokens").jsonPrimitive.int)
    }
}

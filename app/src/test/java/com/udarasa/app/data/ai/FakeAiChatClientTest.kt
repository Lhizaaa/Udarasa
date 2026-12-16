package com.udarasa.app.data.ai

import com.udarasa.app.domain.assistant.AssistantContextBuilder
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import com.udarasa.app.domain.model.RiskInput
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** Jawaban mode demo mengikuti gaya asisten: maks 3 kalimat, tanpa angka, satuan, atau istilah teknis. */
class FakeAiChatClientTest {

    private val client = FakeAiChatClient()

    private val context = AssistantContextBuilder(ZoneId.of("Asia/Jakarta")).build(
        assessment = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()).evaluate(RiskInput(1, 75.0, 45.0)),
        airQuality = null,
        relieverUses7d = 3,
    )

    private suspend fun answer(question: String, systemInstruction: String = ""): String =
        client.generate(systemInstruction, listOf(ChatMessage(role = ChatRole.USER, text = question, createdAt = 0L, assessmentId = null)))
            .getOrThrow()

    private val questions = listOf(
        "Jelaskan hasil cek saya dengan bahasa sederhana",
        "Kenapa hasil saya hati-hati?",
        "Apa beda obat pencegah dan obat darurat?",
        "Kapan harus ke IGD?",
        "Tips saat polusi tinggi",
        "Halo",
    )

    @Test
    fun demoAnswers_haveNoNumbersOrTechnicalTerms() = runTest {
        questions.forEach { question ->
            listOf("", context).forEach { instruction ->
                val text = answer(question, instruction)
                FORBIDDEN.forEach { term ->
                    assertFalse("'$question' → memuat \"$term\": $text", text.contains(term, ignoreCase = true))
                }
                // Nomor darurat 119 bukan hasil ukur, jadi boleh (instruksi asisten juga menyebutnya).
                assertFalse("'$question' → memuat angka: $text", text.replace("119", "").any(Char::isDigit))
            }
        }
    }

    @Test
    fun demoAnswers_atMostThreeSentences_andTaggedAsDemo() = runTest {
        questions.forEach { question ->
            val text = answer(question, context)
            assertTrue(text, text.endsWith("(Mode demo)"))
            val sentences = text.removeSuffix("(Mode demo)").trim().split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
            assertTrue("'$question' → ${sentences.size} kalimat: $text", sentences.size <= 3)
        }
    }

    @Test
    fun medicationQuestion_isNotAnsweredAsEmergency() = runTest {
        val text = answer("Apa beda obat pencegah dan obat darurat?")

        assertTrue(text, "Obat pencegah dipakai rutin" in text)
        assertFalse(text, "IGD" in text)
    }

    @Test
    fun explain_usesSimpleLabelsFromContext() = runTest {
        val text = answer("Jelaskan hasil cek saya dengan bahasa sederhana", context)

        assertEquals(
            "Kondisi Anda hari ini perlu hati-hati. Gejala belum sepenuhnya terkendali dan polusi kurang sehat. " +
                "Pakai obat pencegah, bawa obat darurat, dan kurangi kegiatan di luar. (Mode demo)",
            text,
        )
    }

    private companion object {
        val FORBIDDEN = listOf("µg", "%", "skor", "PM2.5", "PEF", "AQI", "GINA", "fuzzy", "pelega", "eksaserbasi")
    }
}

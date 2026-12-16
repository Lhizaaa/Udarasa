package com.udarasa.app.domain.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan menulis asisten (docs/SIMPLE_UX.md §Asisten AI): 3 kalimat, tanpa angka/istilah teknis, tanpa disclaimer. */
class AssistantPromptsTest {

    private val instruction = AssistantPrompts.SYSTEM_INSTRUCTION

    @Test
    fun systemInstruction_limitsLengthAndTone() {
        listOf("Asisten Udarasa", "paling banyak 3 kalimat", "≤ 15 kata", "\"Anda\"", "tanpa salam pembuka").forEach {
            assertTrue("instruksi tidak memuat '$it'", it in instruction)
        }
    }

    @Test
    fun systemInstruction_forbidsNumbersAndTechnicalTerms() {
        assertTrue("Jangan menulis angka hasil ukur, satuan, persen, skor, atau istilah teknis" in instruction)
        listOf("PM2.5", "µg/m³", "AQI", "PEF", "GINA", "fuzzy", "eksaserbasi").forEach {
            assertTrue("istilah terlarang '$it' tidak disebut", it in instruction)
        }
        assertTrue("jam tetap boleh", "Jam seperti 15.00–17.00 boleh" in instruction)
    }

    @Test
    fun systemInstruction_usesSimpleVocabularyAndAnswerPattern() {
        listOf("Aman/Hati-hati/Waspada", "obat pencegah", "obat darurat", "kambuh").forEach {
            assertTrue("kosakata '$it' tidak ada", it in instruction)
        }
        assertTrue("(1) kondisi Anda, (2) alasannya, (3) yang perlu dilakukan" in instruction)
    }

    @Test
    fun systemInstruction_keepsSafetyRules() {
        listOf("jangan mengarang", "Jangan mendiagnosis", "dokter", "IGD atau 119", "Jangan menulis disclaimer").forEach {
            assertTrue("aturan '$it' tidak ada", it in instruction)
        }
        listOf("Tanya Udarasa", "pelega", "≤ 5 kalimat").forEach {
            assertFalse("teks lama '$it' masih ada", it in instruction)
        }
    }

    @Test
    fun explainPrompt_followsDocumentThenContext() {
        val prompt = AssistantPrompts.explainPrompt("KONTEKS")

        assertTrue(
            prompt.startsWith(
                "Jelaskan hasil cek asma berikut untuk orang awam dalam 3 kalimat dengan pola kondisi–alasan–tindakan. " +
                    "Jangan menulis angka hasil ukur, skor, satuan, atau istilah teknis. Pakai label sederhana di konteks.",
            ),
        )
        assertTrue(prompt.endsWith("\n\nKONTEKS"))
    }

    @Test
    fun emergencyReply_usesSimpleWords() {
        val reply = AssistantPrompts.EMERGENCY_REPLY

        assertTrue("obat darurat" in reply)
        assertTrue("119" in reply && "IGD" in reply)
        assertFalse("pelega" in reply)
        assertTrue("maks 3 kalimat", reply.split(". ").size <= 3)
    }
}

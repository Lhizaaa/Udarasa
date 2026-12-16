package com.udarasa.app.domain.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedFlagDetectorTest {

    private val detector = RedFlagDetector()

    @Test
    fun severeBreathlessness_isEmergency() {
        listOf(
            "sesak berat",
            "Saya TIDAK BISA bernapas!",
            "gak bisa napas dari tadi",
            "sangat sesak sejak pagi",
            "sesaknya... sesak sekali",
        ).forEach { assertTrue(it, detector.isEmergency(it)) }
    }

    @Test
    fun otherDangerSigns_isEmergency() {
        listOf(
            "bibir saya kebiruan",
            "kuku jadi biru",
            "susah bicara karena sesak",
            "pelega tidak membantu",
            "Inhaler saya gak mempan",
            "obat darurat tidak mempan",
            "Obat darurat saya sudah tidak membantu",
            "anak saya pingsan",
        ).forEach { assertTrue(it, detector.isEmergency(it)) }
    }

    @Test
    fun ordinaryQuestions_isNotEmergency() {
        listOf(
            "Apa arti zona kuning?",
            "Kapan harus ke IGD?",
            "Apa beda obat pencegah dan obat darurat?",
            "Kenapa risiko saya menengah?",
            "sesak ringan setelah lari",
            "Bagaimana cara memakai inhaler?",
            "",
            "   ",
        ).forEach { assertFalse("'$it'", detector.isEmergency(it)) }
    }
}

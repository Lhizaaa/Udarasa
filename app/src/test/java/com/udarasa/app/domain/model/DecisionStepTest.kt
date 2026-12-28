package com.udarasa.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DecisionStepTest {

    @Test
    fun toText_thenFromText_returnsSameStep() {
        val step = DecisionStep("Polusi tinggi?", "Ya")
        assertEquals("Polusi tinggi? → Ya", step.toText())
        assertEquals(step, DecisionStep.fromText(step.toText()))
    }

    /** Riwayat dari versi lama tetap bisa dibuka: teksnya tidak dianggap langkah pohon keputusan. */
    @Test
    fun fromText_oldVersionText_returnsNull() {
        assertNull(DecisionStep.fromText("R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)"))
        assertNull(DecisionStep.fromText("Skor kontrol GINA 1/4 → terkontrol sebagian"))
        assertNull(DecisionStep.fromText(""))
    }
}

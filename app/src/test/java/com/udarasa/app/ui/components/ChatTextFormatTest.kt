package com.udarasa.app.ui.components

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatTextFormatTest {

    @Test
    fun formatChatText_stripsMarkdownAndKeepsStyles() {
        val formatted = formatChatText("## Ringkas\nRisiko **tinggi** hari ini.\n* pakai masker\n*Ingat, bukan pengganti dokter.*")

        assertEquals("Ringkas\nRisiko tinggi hari ini.\n• pakai masker\nIngat, bukan pengganti dokter.", formatted.text)
        val bold = formatted.spanStyles.single { it.item.fontWeight == FontWeight.SemiBold }
        assertEquals("tinggi", formatted.text.substring(bold.start, bold.end))
        val italic = formatted.spanStyles.single { it.item.fontStyle == FontStyle.Italic }
        assertEquals("Ingat, bukan pengganti dokter.", formatted.text.substring(italic.start, italic.end))
    }

    @Test
    fun formatChatText_leavesLoneAsterisksAndMathAlone() {
        val formatted = formatChatText("Nilai 2 * 3 dan tanda * tetap.")

        assertEquals("Nilai 2 * 3 dan tanda * tetap.", formatted.text)
        assertEquals(0, formatted.spanStyles.size)
    }
}

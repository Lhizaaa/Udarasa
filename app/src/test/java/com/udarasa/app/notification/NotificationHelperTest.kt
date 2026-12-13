package com.udarasa.app.notification

import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD
import com.udarasa.app.domain.model.ActivityWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.xml.parsers.DocumentBuilderFactory

/** Isi notifikasi polusi (docs/SIMPLE_UX.md §Notifikasi): pilihan judul/isi, baris "Waktu paling aman", tanpa angka. */
class NotificationHelperTest {

    @Test
    fun atThreshold_highTitleAndBody_withSafestTime() {
        val text = NotificationHelper.airQualityAlertText(PM25_ALERT_THRESHOLD, window(15, 17), now = at(7), zoneId = WIB)

        assertEquals(R.string.notification_air_quality_title, text.titleRes)
        assertEquals(R.string.notification_air_quality_body, text.bodyRes)
        assertEquals("15.00–17.00", text.bestWindowRange)
        assertFalse(text.bestWindowTomorrow)
    }

    @Test
    fun belowThreshold_safeTexts_neverAddSafestTime() {
        val text = NotificationHelper.airQualityAlertText(37.4, window(15, 17), now = at(7), zoneId = WIB)

        assertEquals(R.string.notification_air_quality_ok_title, text.titleRes)
        assertEquals(R.string.notification_air_quality_ok_body, text.bodyRes)
        assertNull(text.bestWindowRange)
        assertFalse(text.bestWindowTomorrow)
    }

    /** Worker sudah menyaring POSTPONE_HEALTH / jendela kotor menjadi `null` ([AirQualityAlertWorkerTest]). */
    @Test
    fun highWithoutWindow_noSafestTimeLine() {
        val text = NotificationHelper.airQualityAlertText(80.0, bestWindow = null, now = at(7), zoneId = WIB)

        assertEquals(R.string.notification_air_quality_title, text.titleRes)
        assertNull(text.bestWindowRange)
    }

    @Test
    fun windowTomorrow_flaggedForBesokLabel() {
        val text = NotificationHelper.airQualityAlertText(50.0, window(6, 8, MONDAY.plusDays(1)), now = at(18, 30), zoneId = WIB)

        assertEquals("06.00–08.00", text.bestWindowRange)
        assertTrue(text.bestWindowTomorrow)
    }

    /** strings.xml dibaca langsung (test JVM tanpa Robolectric); direktori kerja test = modul `app`. */
    @Test
    fun notificationStrings_useSimpleWords_withoutNumbersOrTechnicalTerms() {
        val strings = readStrings()
        val keys = listOf(
            "notification_channel_air_quality",
            "notification_channel_air_quality_description",
            "notification_channel_medication",
            "notification_channel_medication_description",
            "notification_air_quality_title",
            "notification_air_quality_body",
            "notification_air_quality_best_window",
            "notification_air_quality_ok_title",
            "notification_air_quality_ok_body",
            "notification_medication_title",
            "notification_medication_body",
        )
        keys.forEach { key ->
            val value = requireNotNull(strings[key]) { "$key tidak ada di strings.xml" }
            val withoutPlaceholders = value.replace(Regex("""%\d+\$[sd]"""), "")
            FORBIDDEN.forEach { term -> assertFalse("$key memuat \"$term\": $value", withoutPlaceholders.contains(term, ignoreCase = true)) }
            // Deskripsi channel (Pengaturan sistem) boleh menyebut durasi "24 jam"; judul & isi notifikasi tanpa angka.
            if (!key.startsWith("notification_channel_")) {
                assertFalse("$key memuat angka: $value", withoutPlaceholders.any(Char::isDigit))
            }
        }
        assertEquals("Peringatan polusi", strings["notification_channel_air_quality"])
        assertEquals("Pengingat obat", strings["notification_channel_medication"])
        assertEquals("Polusi diperkirakan tinggi", strings["notification_air_quality_title"])
        assertEquals("Waktu paling aman: %1\$s.", strings["notification_air_quality_best_window"])
    }

    private fun readStrings(): Map<String, String> {
        val file = File("src/main/res/values/strings.xml")
        require(file.exists()) { "strings.xml tidak ditemukan dari ${File(".").absolutePath}" }
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val node = nodes.item(index)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }

    private companion object {
        val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 7)
        val FORBIDDEN = listOf("PM2.5", "µg", "AQI", "PEF", "GINA", "fuzzy", "pelega", "pengontrol")

        fun at(hour: Int, minute: Int = 0, day: LocalDate = MONDAY): Long =
            day.atTime(LocalTime.of(hour, minute)).atZone(WIB).toInstant().toEpochMilli()

        fun window(startHour: Int, endHour: Int, day: LocalDate = MONDAY) =
            ActivityWindow(at(startHour, day = day), at(endHour, day = day), maxPm25 = 12.0, meanPm25 = 10.0)
    }
}

package com.udarasa.app.domain.assistant

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toTimeLabel
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Menyusun konteks teks untuk AI dari hasil SPK, kualitas udara, dan pemakaian obat darurat.
 * Data minimal demi privasi: tanpa nama pengguna dan tanpa koordinat (`latitude`/`longitude` tidak pernah dibaca),
 * dan angka disajikan sebagai hasil sistem yang tidak boleh dihitung ulang oleh AI (termasuk jendela aktivitas,
 * yang dihitung aplikasi; AI hanya boleh menjelaskannya). [zoneId] menentukan jam lokal jendela aktivitas.
 *
 * Baris pertama "Label untuk pengguna" memuat kata sederhana tanpa angka (kecuali jam) agar AI menulis dengan istilah
 * yang sama dengan layar (docs/SIMPLE_UX.md). Teksnya sengaja ditulis di sini supaya domain tetap bebas Android;
 * `AssistantContextBuilderTest` memastikan sama dengan label `ui/simple/SimpleLabels` di strings.xml.
 */
class AssistantContextBuilder(private val zoneId: ZoneId = ZoneId.systemDefault()) {

    fun build(
        assessment: RiskAssessment?,
        airQuality: AirQuality?,
        relieverUses7d: Int,
        activityAdvice: ActivityAdvice? = null,
    ): String = buildString {
        appendLine("Konteks dari aplikasi Udarasa (hasil sistem, jangan dihitung ulang):")
        appendLine(simpleLabelLine(assessment, airQuality, activityAdvice))
        if (assessment == null) {
            appendLine("- Penilaian risiko: belum ada.")
        } else {
            val score = assessment.riskScore?.let { "skor ${it.format()}/100" } ?: "tanpa skor (metode GINA)"
            appendLine("- Penilaian risiko: ${assessment.method}, $score, tingkat ${assessment.riskLevel.label()}.")
            appendLine("- Kontrol gejala GINA: ${assessment.controlScore}/4 (${assessment.controlLevel.label()}).")
            val pef = assessment.pefPercent
            appendLine(
                if (pef == null) {
                    "- PEF: tidak dicatat."
                } else {
                    "- PEF: ${pef.format(0)}% dari nilai terbaik" + (assessment.actionZone?.let { " (zona ${it.label()})" } ?: "") + "."
                },
            )
            assessment.pm25?.let { appendLine("- PM2.5 saat penilaian: ${it.format()} µg/m³.") }
            if (assessment.firedRules.isNotEmpty()) {
                appendLine("- Aturan yang aktif: ${assessment.firedRules.joinToString("; ")}.")
            }
        }
        if (airQuality == null) {
            appendLine("- Kualitas udara terkini: belum tersedia.")
        } else {
            val pm25 = airQuality.pm25?.let { "PM2.5 ${it.format()} µg/m³" } ?: "PM2.5 tidak tersedia"
            val aqi = airQuality.usAqiPm25?.let { "; AQI PM2.5 $it (${AqiCategory.fromUsAqi(it).label()})" } ?: ""
            appendLine("- Kualitas udara terkini (prakiraan model CAMS): $pm25$aqi.")
        }
        activityAdvice?.let { appendLine(it.contextLine()) }
        append("- Pemakaian obat darurat (pelega) 7 hari terakhir: $relieverUses7d kali.")
    }

    /** "- Label untuk pengguna: status Hati-hati; gejala …; tiupan napas …; polusi …; waktu paling aman 15.00–17.00." */
    private fun simpleLabelLine(
        assessment: RiskAssessment?,
        airQuality: AirQuality?,
        activityAdvice: ActivityAdvice?,
    ): String {
        val parts = buildList {
            if (assessment == null) {
                add("status belum ada hasil cek")
            } else {
                add("status ${simpleStatus(assessment.riskLevel)}")
                add("gejala ${simpleControl(assessment.controlLevel)}")
                add("tiupan napas ${simpleZone(assessment.actionZone)}")
            }
            val pollution = assessment?.pm25?.let { simplePm25(Pm25Band.fromPm25(it)) }
                ?: airQuality?.usAqiPm25?.let { simpleAqi(AqiCategory.fromUsAqi(it)) }
                ?: "belum ada data"
            add("polusi $pollution")
            activityAdvice?.simpleTimePart()?.let(::add)
        }
        return "- Label untuk pengguna: ${parts.joinToString("; ")}."
    }

    private fun ActivityAdvice.simpleTimePart(): String? {
        val best = bestWindow
        return when {
            status == ActivityAdviceStatus.POSTPONE_HEALTH -> "tunda olahraga hari ini"
            status == ActivityAdviceStatus.NO_DATA || best == null -> null
            else -> "waktu paling aman ${best.timeRange(generatedAt)}"
        }
    }

    /** "- Jendela aktivitas (dihitung aplikasi): 07.00–09.00, PM2.5 maks 10 µg/m³, status RECOMMENDED." */
    private fun ActivityAdvice.contextLine(): String {
        val best = bestWindow
        return if (status == ActivityAdviceStatus.NO_DATA || best == null) {
            "- Jendela aktivitas (dihitung aplikasi): prakiraan belum tersedia."
        } else {
            "- Jendela aktivitas (dihitung aplikasi): ${best.timeRange(generatedAt)}, " +
                "PM2.5 maks ${best.maxPm25.roundToInt()} µg/m³, status $status."
        }
    }

    private fun ActivityWindow.timeRange(now: Long): String {
        val range = "${startAt.toTimeLabel(zoneId)}–${endAt.toTimeLabel(zoneId)}"
        return if (startAt.toLocalDate(zoneId) > now.toLocalDate(zoneId)) "besok $range" else range
    }

    private fun Double.format(digits: Int = 1): String = String.format(ID_LOCALE, "%.${digits}f", this)

    private fun RiskLevel.label(): String = when (this) {
        RiskLevel.RENDAH -> "rendah"
        RiskLevel.MENENGAH -> "menengah"
        RiskLevel.TINGGI -> "tinggi"
    }

    private fun AsthmaControlLevel.label(): String = when (this) {
        AsthmaControlLevel.TERKONTROL -> "terkontrol"
        AsthmaControlLevel.TERKONTROL_SEBAGIAN -> "terkontrol sebagian"
        AsthmaControlLevel.TIDAK_TERKONTROL -> "tidak terkontrol"
    }

    private fun ActionZone.label(): String = when (this) {
        ActionZone.HIJAU -> "hijau"
        ActionZone.KUNING -> "kuning"
        ActionZone.MERAH -> "merah"
    }

    private fun AqiCategory.label(): String = when (this) {
        AqiCategory.BAIK -> "baik"
        AqiCategory.SEDANG -> "sedang"
        AqiCategory.TIDAK_SEHAT_SENSITIF -> "tidak sehat bagi kelompok sensitif"
        AqiCategory.TIDAK_SEHAT -> "tidak sehat"
        AqiCategory.SANGAT_TIDAK_SEHAT -> "sangat tidak sehat"
        AqiCategory.BERBAHAYA -> "berbahaya"
    }

    /** Kata sederhana yang sama dengan `ui/simple/SimpleLabels` (status berhuruf kapital, sisanya huruf kecil). */
    internal companion object {
        private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

        fun simpleStatus(level: RiskLevel): String = when (level) {
            RiskLevel.RENDAH -> "Aman"
            RiskLevel.MENENGAH -> "Hati-hati"
            RiskLevel.TINGGI -> "Waspada"
        }

        fun simpleControl(level: AsthmaControlLevel): String = when (level) {
            AsthmaControlLevel.TERKONTROL -> "terkendali"
            AsthmaControlLevel.TERKONTROL_SEBAGIAN -> "belum sepenuhnya terkendali"
            AsthmaControlLevel.TIDAK_TERKONTROL -> "belum terkendali"
        }

        fun simpleZone(zone: ActionZone?): String = when (zone) {
            ActionZone.HIJAU -> "baik"
            ActionZone.KUNING -> "menurun"
            ActionZone.MERAH -> "sangat menurun"
            null -> "belum diukur"
        }

        fun simplePm25(band: Pm25Band): String = when (band) {
            Pm25Band.BAIK -> "baik"
            Pm25Band.SEDANG -> "sedang"
            Pm25Band.BURUK -> "kurang sehat"
            Pm25Band.SANGAT_BURUK -> "tidak sehat"
        }

        fun simpleAqi(category: AqiCategory): String = when (category) {
            AqiCategory.BAIK -> "baik"
            AqiCategory.SEDANG -> "sedang"
            AqiCategory.TIDAK_SEHAT_SENSITIF -> "kurang sehat"
            AqiCategory.TIDAK_SEHAT -> "tidak sehat"
            AqiCategory.SANGAT_TIDAK_SEHAT -> "sangat tidak sehat"
            AqiCategory.BERBAHAYA -> "berbahaya"
        }
    }
}

package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.DecisionStep
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel

/** Mulai angka ini (µg/m³) polusi dianggap tinggi: batas bawah kategori "Tidak Sehat" PM2.5 BMKG. */
const val PM25_HIGH_THRESHOLD = 55.5

/**
 * Menilai risiko kambuh dengan pohon keputusan, dari pertanyaan yang paling berat:
 *
 * 1. Gejala 3–4 "Ya" ATAU tiupan napas < 50%? Ya → TINGGI, selesai.
 * 2. Gejala 1–2 "Ya" ATAU tiupan napas 50–79%? Jawabannya menentukan level awal (Ya: MENENGAH, Tidak: RENDAH).
 * 3. Polusi tinggi (PM2.5 ≥ 55,5)? Ya → naik satu tingkat. Tidak → tetap.
 *
 * Tiupan napas atau polusi yang belum ada cukup dilewati, jadi hasil tetap keluar saat offline.
 * Jalur yang dilewati disimpan di `firedRules` agar hasilnya bisa dijelaskan ulang.
 *
 * Penilai risiko: pohon keputusan.
 */
class DecisionTreeRiskEvaluator : AsthmaRiskEvaluator {

    override val methodName: String = "Pohon Keputusan"

    override fun evaluate(input: RiskInput): RiskAssessment {
        val controlLevel = AsthmaControlLevel.fromScore(input.controlScore)
        val actionZone = ActionZone.fromPefPercent(input.pefPercent)
        val (riskLevel, path) = decide(controlLevel, actionZone, input.pm25)

        return RiskAssessment(
            assessedAt = System.currentTimeMillis(),
            controlScore = input.controlScore,
            controlLevel = controlLevel,
            pefPercent = input.pefPercent,
            pm25 = input.pm25,
            riskLevel = riskLevel,
            actionZone = actionZone,
            method = methodName,
            firedRules = path.map(DecisionStep::toText),
            recommendations = buildRecommendations(riskLevel, actionZone, input.pm25),
        )
    }

    /** Menelusuri pohon; mengembalikan level risiko dan jalur pertanyaan yang dilewati. */
    private fun decide(
        controlLevel: AsthmaControlLevel,
        actionZone: ActionZone?,
        pm25: Double?,
    ): Pair<RiskLevel, List<DecisionStep>> {
        // Pertanyaan 1: kondisi berat langsung Waspada
        val severe = controlLevel == AsthmaControlLevel.TIDAK_TERKONTROL || actionZone == ActionZone.MERAH
        val severeStep = DecisionStep(QUESTION_SEVERE, yesNo(severe))
        if (severe) return RiskLevel.TINGGI to listOf(severeStep)

        // Pertanyaan 2: ada gejala atau tiupan menurun?
        val moderate = controlLevel == AsthmaControlLevel.TERKONTROL_SEBAGIAN || actionZone == ActionZone.KUNING
        val moderateStep = DecisionStep(QUESTION_MODERATE, yesNo(moderate))

        // Pertanyaan 3: polusi tinggi menaikkan satu tingkat
        val highPollution = pm25 != null && pm25 >= PM25_HIGH_THRESHOLD
        val pollutionStep = DecisionStep(QUESTION_POLLUTION, if (pm25 == null) ANSWER_NO_DATA else yesNo(highPollution))

        val riskLevel = when {
            moderate && highPollution -> RiskLevel.TINGGI
            moderate || highPollution -> RiskLevel.MENENGAH
            else -> RiskLevel.RENDAH
        }
        return riskLevel to listOf(severeStep, moderateStep, pollutionStep)
    }

    private fun yesNo(answer: Boolean): String = if (answer) ANSWER_YES else ANSWER_NO

    companion object {
        const val QUESTION_SEVERE = "Gejala 3–4 \"Ya\" atau tiupan napas di bawah 50%?"
        const val QUESTION_MODERATE = "Gejala 1–2 \"Ya\" atau tiupan napas 50–79%?"
        const val QUESTION_POLLUTION = "Polusi tinggi (PM2.5 mulai 55,5 µg/m³)?"
        const val ANSWER_YES = "Ya"
        const val ANSWER_NO = "Tidak"
        const val ANSWER_NO_DATA = "Belum ada data"
    }
}

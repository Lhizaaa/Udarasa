package com.udarasa.app.domain.evaluator

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel

/**
 * Strategi penilaian risiko eksaserbasi. Dua implementasi (Fuzzy Mamdani & GINA crisp)
 * dapat dipertukarkan oleh [com.udarasa.app.domain.usecase.AssessRiskUseCase].
 */
interface AsthmaRiskEvaluator {
    val methodName: String
    fun evaluate(input: RiskInput): RiskAssessment
}

/** Ambang PM2.5 (µg/m³) WHO interim target 3; di atas ini aktivitas luar ruang sebaiknya dikurangi. */
internal const val PM25_ALERT_THRESHOLD = 37.5

/** Kalimat penutup setiap daftar rekomendasi; UI dapat menampilkannya terpisah sebagai catatan. */
const val RECOMMENDATION_DISCLAIMER = "Informasi ini bersifat edukatif dan bukan pengganti dokter."

/**
 * Rekomendasi umum & edukatif yang sama untuk semua metode: satu kalimat per tingkat risiko,
 * tambahan untuk zona MERAH dan PM2.5 tinggi, lalu disclaimer selalu di akhir.
 */
internal fun buildRecommendations(riskLevel: RiskLevel, actionZone: ActionZone?, pm25: Double?): List<String> = buildList {
    add(
        when (riskLevel) {
            RiskLevel.RENDAH ->
                "Risiko eksaserbasi rendah. Lanjutkan obat pengontrol sesuai anjuran dan tetap pantau gejala harian."
            RiskLevel.MENENGAH ->
                "Risiko eksaserbasi menengah. Pastikan obat pengontrol dipakai rutin, selalu bawa pelega, dan ukur PEF lebih sering."
            RiskLevel.TINGGI ->
                "Risiko eksaserbasi tinggi. Ikuti rencana aksi asma Anda dan hubungi tenaga kesehatan bila gejala memburuk."
        },
    )
    if (actionZone == ActionZone.MERAH) {
        add("Zona merah: gunakan pelega sesuai rencana aksi; ke IGD bila tidak membaik.")
    }
    if (pm25 != null && pm25 >= PM25_ALERT_THRESHOLD) {
        add("PM2.5 tinggi: kurangi aktivitas luar ruang dan gunakan masker.")
    }
    add(RECOMMENDATION_DISCLAIMER)
}

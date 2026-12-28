package com.udarasa.app.domain.model

/**
 * Kategori US AQI (6 tingkat EPA). Menentukan warna AQI dan latar langit hero di UI.
 *
 * Kategori kualitas udara (Baik sampai Berbahaya).
 */
enum class AqiCategory {
    BAIK,
    SEDANG,
    TIDAK_SEHAT_SENSITIF,
    TIDAK_SEHAT,
    SANGAT_TIDAK_SEHAT,
    BERBAHAYA;

    companion object {
        /** 0–50 BAIK, 51–100 SEDANG, 101–150 TIDAK_SEHAT_SENSITIF, 151–200 TIDAK_SEHAT, 201–300 SANGAT_TIDAK_SEHAT, ≥301 BERBAHAYA. */
        fun fromUsAqi(aqi: Int): AqiCategory = when {
            aqi <= 50 -> BAIK
            aqi <= 100 -> SEDANG
            aqi <= 150 -> TIDAK_SEHAT_SENSITIF
            aqi <= 200 -> TIDAK_SEHAT
            aqi <= 300 -> SANGAT_TIDAK_SEHAT
            else -> BERBAHAYA
        }
    }
}

package com.udarasa.app.domain.model

/**
 * Snapshot kualitas udara (kondisi kini atau prakiraan per jam) untuk satu lokasi.
 * Nilai polutan nullable karena API dapat tidak mengirim data untuk jam tertentu.
 */
data class AirQuality(
    val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val observedAt: Long,
    val pm25: Double?,
    val pm10: Double?,
    val usAqi: Int?,
    val isForecast: Boolean,
    val source: String,
)

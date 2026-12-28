package com.udarasa.app.domain.model

/**
 * Snapshot kualitas udara (kondisi kini atau prakiraan per jam) untuk satu lokasi.
 * Nilai polutan nullable karena API dapat tidak mengirim data untuk jam tertentu.
 * [usAqiPm25] = sub-indeks US AQI khusus PM2.5 (EPA, rata-rata 24 jam); dipakai untuk kategori AQI di UI
 * karena aplikasi berfokus pada PM2.5, sedangkan [usAqi] gabungan bisa didominasi polutan lain (mis. O₃).
 *
 * Data udara pada satu waktu dan lokasi.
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
    val usAqiPm25: Int? = null,
)

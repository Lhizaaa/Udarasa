package com.udarasa.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Respons `GET v1/air-quality` Open-Meteo (disesuaikan dengan JSON nyata). Semua angka nullable karena
 * ujung prakiraan di luar horizon CAMS bernilai `null`; `time` adalah waktu lokal tanpa offset,
 * sehingga [utcOffsetSeconds] wajib dipakai untuk mengonversinya.
 *
 * Cetakan JSON jawaban Open-Meteo.
 */
@Serializable
data class AirQualityResponseDto(
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("utc_offset_seconds") val utcOffsetSeconds: Int = 0,
    val timezone: String? = null,
    val current: CurrentAirQualityDto? = null,
    val hourly: HourlyAirQualityDto? = null,
)

/** Bagian kondisi saat ini. */
@Serializable
data class CurrentAirQualityDto(
    val time: String,
    val interval: Int? = null,
    @SerialName("pm2_5") val pm25: Double? = null,
    val pm10: Double? = null,
    @SerialName("us_aqi") val usAqi: Double? = null,
    @SerialName("us_aqi_pm2_5") val usAqiPm25: Double? = null,
)

/** Bagian prakiraan per jam. */
@Serializable
data class HourlyAirQualityDto(
    val time: List<String> = emptyList(),
    @SerialName("pm2_5") val pm25: List<Double?> = emptyList(),
    val pm10: List<Double?> = emptyList(),
    @SerialName("us_aqi") val usAqi: List<Double?> = emptyList(),
    @SerialName("us_aqi_pm2_5") val usAqiPm25: List<Double?> = emptyList(),
)

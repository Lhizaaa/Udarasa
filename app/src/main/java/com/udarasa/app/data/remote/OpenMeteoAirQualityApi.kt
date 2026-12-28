package com.udarasa.app.data.remote

import com.udarasa.app.data.remote.dto.AirQualityResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Open-Meteo Air Quality API (tanpa API key). Domain `cams_global` dipakai karena CAMS Europe
 * tidak mencakup Indonesia; data diperbarui ±12 jam sekali.
 *
 * Alamat API data udara Open-Meteo.
 */
interface OpenMeteoAirQualityApi {

    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "pm2_5,pm10,us_aqi,us_aqi_pm2_5",
        @Query("hourly") hourly: String = "pm2_5,pm10,us_aqi,us_aqi_pm2_5",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 5,
        @Query("domains") domains: String = "cams_global",
    ): AirQualityResponseDto

    companion object {
        const val BASE_URL = "https://air-quality-api.open-meteo.com/"
    }
}

package com.udarasa.app.data.repository.fake

import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.domain.model.AirQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * [AirQualityRepository] di memori berisi data contoh Yogyakarta: kondisi kini PM2.5 45 µg/m³ (US AQI 124)
 * dan prakiraan 5 hari tiap 3 jam. Isi [refreshError] untuk mensimulasikan kegagalan jaringan.
 *
 * Data udara palsu untuk Preview dan test.
 */
class FakeAirQualityRepository(
    private val now: Long = System.currentTimeMillis(),
) : AirQualityRepository {

    var refreshError: Throwable? = null

    private val latest = MutableStateFlow<AirQuality?>(sampleCurrent(YOGYAKARTA_LAT, YOGYAKARTA_LON))
    private val forecast = MutableStateFlow(sampleForecast(YOGYAKARTA_LAT, YOGYAKARTA_LON))

    override fun observeLatest(): Flow<AirQuality?> = latest.asStateFlow()

    override fun observeForecast(): Flow<List<AirQuality>> = forecast.asStateFlow()

    override suspend fun refresh(latitude: Double, longitude: Double): Result<AirQuality> {
        refreshError?.let { return Result.failure(it) }
        val current = sampleCurrent(latitude, longitude)
        latest.update { current }
        forecast.update { sampleForecast(latitude, longitude) }
        return Result.success(current)
    }

    override suspend fun getLatestCached(): AirQuality? = latest.value

    /** Mengganti seluruh prakiraan (seperti batch baru di Room), mis. untuk menguji Flow yang bereaksi pada prakiraan. */
    fun setForecast(forecast: List<AirQuality>) {
        this.forecast.value = forecast
    }

    private fun startOfToday(): Long =
        Instant.ofEpochMilli(now).atZone(WIB).toLocalDate().atStartOfDay(WIB).toInstant().toEpochMilli()

    private fun sampleCurrent(latitude: Double, longitude: Double) = AirQuality(
        id = 1,
        latitude = latitude,
        longitude = longitude,
        observedAt = now - now % HOUR,
        pm25 = 45.0,
        pm10 = 60.0,
        usAqi = 124,
        isForecast = false,
        source = SOURCE,
        usAqiPm25 = 124,
    )

    private fun sampleForecast(latitude: Double, longitude: Double): List<AirQuality> {
        val start = startOfToday()
        return DAILY_MAX_PM25.flatMapIndexed { day, dailyMax ->
            DIURNAL_FACTOR.mapIndexed { slot, factor ->
                val pm25 = (dailyMax * factor * 10).roundToInt() / 10.0
                AirQuality(
                    id = 100L + day * DIURNAL_FACTOR.size + slot,
                    latitude = latitude,
                    longitude = longitude,
                    observedAt = start + day * DAY + slot * 3 * HOUR,
                    pm25 = pm25,
                    pm10 = (pm25 * 1.4 * 10).roundToInt() / 10.0,
                    usAqi = pm25ToUsAqi(pm25),
                    isForecast = true,
                    source = SOURCE,
                    usAqiPm25 = pm25ToUsAqi(pm25),
                )
            }
        }
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR
        const val YOGYAKARTA_LAT = -7.7956
        const val YOGYAKARTA_LON = 110.3695
        const val SOURCE = "CAMS via Open-Meteo"
        val WIB: ZoneId = ZoneId.of("Asia/Jakarta")

        /** Maksimum PM2.5 harian (µg/m³) untuk 5 hari prakiraan. */
        val DAILY_MAX_PM25 = listOf(45.0, 38.0, 28.0, 52.0, 33.0)

        /** Faktor per slot 3 jam (00, 03, …, 21 WIB); puncak pagi & malam seperti pola lalu lintas kota. */
        val DIURNAL_FACTOR = listOf(0.75, 0.65, 0.8, 1.0, 0.7, 0.6, 0.85, 0.9)

        /** Konversi PM2.5 → US AQI dengan titik potong EPA 2024 (interpolasi linear). */
        fun pm25ToUsAqi(pm25: Double): Int {
            val breakpoints = listOf(
                Triple(0.0, 9.0, 0 to 50),
                Triple(9.1, 35.4, 51 to 100),
                Triple(35.5, 55.4, 101 to 150),
                Triple(55.5, 125.4, 151 to 200),
                Triple(125.5, 225.4, 201 to 300),
                Triple(225.5, 325.4, 301 to 500),
            )
            val (cLow, cHigh, aqi) = breakpoints.firstOrNull { pm25 <= it.second } ?: breakpoints.last()
            val (iLow, iHigh) = aqi
            val c = pm25.coerceIn(cLow, cHigh)
            return ((iHigh - iLow) / (cHigh - cLow) * (c - cLow) + iLow).roundToInt()
        }
    }
}

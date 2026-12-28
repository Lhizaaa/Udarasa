package com.udarasa.app.data.repository

import com.udarasa.app.domain.model.AirQuality
import kotlinx.coroutines.flow.Flow

/**
 * Sumber data kualitas udara. UI selalu membaca cache (Flow); `refresh` mengambil data baru
 * dan melaporkan kegagalan lewat [Result] tanpa menghapus cache yang ada.
 *
 * Kontrak sumber data udara.
 */
interface AirQualityRepository {
    fun observeLatest(): Flow<AirQuality?>
    fun observeForecast(): Flow<List<AirQuality>>
    suspend fun refresh(latitude: Double, longitude: Double): Result<AirQuality>
    suspend fun getLatestCached(): AirQuality?
}

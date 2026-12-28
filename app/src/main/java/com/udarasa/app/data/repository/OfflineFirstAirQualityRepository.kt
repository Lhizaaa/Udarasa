package com.udarasa.app.data.repository

import com.udarasa.app.data.local.dao.AirQualityDao
import com.udarasa.app.data.mapper.toDomain
import com.udarasa.app.data.mapper.toEntities
import com.udarasa.app.data.remote.OpenMeteoAirQualityApi
import com.udarasa.app.domain.model.AirQuality
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Kualitas udara offline-first: UI selalu membaca Room, `refresh` mengambil Open-Meteo lalu menyimpan
 * kondisi kini + prakiraan dalam satu transaksi. Kegagalan dikembalikan sebagai [Result.failure]
 * tanpa menyentuh cache, sehingga data terakhir tetap tampil saat offline.
 *
 * Ambil udara dari internet, simpan di HP, tampilkan dari simpanan.
 */
class OfflineFirstAirQualityRepository(
    private val api: OpenMeteoAirQualityApi,
    private val airQualityDao: AirQualityDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AirQualityRepository {

    override fun observeLatest(): Flow<AirQuality?> =
        airQualityDao.observeLatestCurrent().map { it?.toDomain() }

    override fun observeForecast(): Flow<List<AirQuality>> =
        airQualityDao.observeForecast().map { list -> list.map { it.toDomain() } }

    override suspend fun refresh(latitude: Double, longitude: Double): Result<AirQuality> = withContext(ioDispatcher) {
        try {
            // Ambil dari internet, lalu ubah ke baris database
            val entities = api.getAirQuality(latitude, longitude).toEntities(fetchedAt = clock())
            val current = entities.firstOrNull { !it.isForecast }
            if (current == null) {
                Result.failure(IllegalStateException("Respons Open-Meteo tanpa data current"))
            } else {
                // Simpan kondisi kini dan prakiraan dalam satu transaksi
                val id = airQualityDao.replaceSnapshot(current, entities.filter { it.isForecast })
                Result.success(current.copy(id = id).toDomain())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getLatestCached(): AirQuality? = withContext(ioDispatcher) {
        airQualityDao.getLatestCurrent()?.toDomain()
    }
}

package com.udarasa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.udarasa.app.data.local.entity.AirQualityEntity
import kotlinx.coroutines.flow.Flow

/** Perintah baca/tulis tabel data udara. */
@Dao
interface AirQualityDao {
    @Insert
    suspend fun insert(entity: AirQualityEntity): Long

    @Insert
    suspend fun insertAll(entities: List<AirQualityEntity>): List<Long>

    @Update
    suspend fun update(entity: AirQualityEntity)

    @Delete
    suspend fun delete(entity: AirQualityEntity)

    @Query("SELECT * FROM air_quality_snapshots WHERE isForecast = 0 ORDER BY fetchedAt DESC, observedAt DESC LIMIT 1")
    fun observeLatestCurrent(): Flow<AirQualityEntity?>

    @Query("SELECT * FROM air_quality_snapshots WHERE isForecast = 0 ORDER BY fetchedAt DESC, observedAt DESC LIMIT 1")
    suspend fun getLatestCurrent(): AirQualityEntity?

    @Query("SELECT * FROM air_quality_snapshots WHERE isForecast = 1 ORDER BY observedAt ASC")
    fun observeForecast(): Flow<List<AirQualityEntity>>

    @Query("DELETE FROM air_quality_snapshots WHERE isForecast = 1")
    suspend fun deleteForecasts(): Int

    /** Simpan kondisi kini dan ganti seluruh prakiraan secara atomik; mengembalikan id snapshot kini. */
    @Transaction
    suspend fun replaceSnapshot(current: AirQualityEntity, forecast: List<AirQualityEntity>): Long {
        deleteForecasts()
        val id = insert(current)
        insertAll(forecast)
        return id
    }
}

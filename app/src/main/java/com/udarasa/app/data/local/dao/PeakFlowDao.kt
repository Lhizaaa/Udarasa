package com.udarasa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.udarasa.app.data.local.entity.PeakFlowEntity
import kotlinx.coroutines.flow.Flow

/** Perintah baca/tulis tabel tiupan napas. */
@Dao
interface PeakFlowDao {
    @Insert
    suspend fun insert(entity: PeakFlowEntity): Long

    @Update
    suspend fun update(entity: PeakFlowEntity)

    @Delete
    suspend fun delete(entity: PeakFlowEntity)

    @Query("SELECT * FROM peak_flow_readings ORDER BY measuredAt DESC")
    fun observeAll(): Flow<List<PeakFlowEntity>>

    @Query("SELECT * FROM peak_flow_readings WHERE measuredAt >= :since ORDER BY measuredAt DESC LIMIT 1")
    suspend fun getLatestSince(since: Long): PeakFlowEntity?
}

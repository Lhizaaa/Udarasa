package com.udarasa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.udarasa.app.data.local.entity.MedicationLogEntity
import com.udarasa.app.domain.model.MedicationType
import kotlinx.coroutines.flow.Flow

/** Perintah baca/tulis tabel catatan obat. */
@Dao
interface MedicationLogDao {
    @Insert
    suspend fun insert(entity: MedicationLogEntity): Long

    @Update
    suspend fun update(entity: MedicationLogEntity)

    @Delete
    suspend fun delete(entity: MedicationLogEntity)

    @Query("SELECT * FROM medication_logs ORDER BY takenAt DESC")
    fun observeAll(): Flow<List<MedicationLogEntity>>

    @Query("SELECT COUNT(*) FROM medication_logs WHERE type = :type AND takenAt >= :since")
    suspend fun countByTypeSince(type: MedicationType, since: Long): Int
}

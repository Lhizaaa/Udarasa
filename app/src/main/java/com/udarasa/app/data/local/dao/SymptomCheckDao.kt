package com.udarasa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.udarasa.app.data.local.entity.SymptomCheckEntity
import kotlinx.coroutines.flow.Flow

/** Perintah baca/tulis tabel cek gejala. */
@Dao
interface SymptomCheckDao {
    @Insert
    suspend fun insert(entity: SymptomCheckEntity): Long

    @Update
    suspend fun update(entity: SymptomCheckEntity)

    @Delete
    suspend fun delete(entity: SymptomCheckEntity)

    @Query("SELECT * FROM symptom_checks WHERE id = :id")
    suspend fun getById(id: Long): SymptomCheckEntity?

    @Query("SELECT * FROM symptom_checks ORDER BY checkedAt DESC")
    fun observeAll(): Flow<List<SymptomCheckEntity>>
}

package com.udarasa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.udarasa.app.data.local.entity.RiskAssessmentEntity
import kotlinx.coroutines.flow.Flow

/** Perintah baca/tulis tabel hasil penilaian. */
@Dao
interface RiskAssessmentDao {
    @Insert
    suspend fun insert(entity: RiskAssessmentEntity): Long

    @Update
    suspend fun update(entity: RiskAssessmentEntity)

    @Delete
    suspend fun delete(entity: RiskAssessmentEntity)

    @Query("DELETE FROM risk_assessments WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM risk_assessments ORDER BY assessedAt DESC")
    fun observeAll(): Flow<List<RiskAssessmentEntity>>

    @Query("SELECT * FROM risk_assessments WHERE id = :id")
    fun observeById(id: Long): Flow<RiskAssessmentEntity?>

    @Query("SELECT * FROM risk_assessments ORDER BY assessedAt DESC LIMIT 1")
    fun observeLatest(): Flow<RiskAssessmentEntity?>

    @Query("SELECT aiExplanation FROM risk_assessments WHERE id = :id")
    suspend fun getAiExplanation(id: Long): String?

    @Query("UPDATE risk_assessments SET aiExplanation = :text WHERE id = :id")
    suspend fun updateAiExplanation(id: Long, text: String): Int
}

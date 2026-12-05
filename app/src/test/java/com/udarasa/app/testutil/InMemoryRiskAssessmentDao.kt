package com.udarasa.app.testutil

import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.local.entity.RiskAssessmentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * [RiskAssessmentDao] minimal untuk test asisten: hanya kolom cache `aiExplanation` yang disimpan (per id),
 * karena data asesmen sendiri dibaca lewat `FakeAsthmaRepository`.
 */
class InMemoryRiskAssessmentDao : RiskAssessmentDao {
    val explanations = mutableMapOf<Long, String>()

    override suspend fun insert(entity: RiskAssessmentEntity): Long = 0
    override suspend fun update(entity: RiskAssessmentEntity) = Unit
    override suspend fun delete(entity: RiskAssessmentEntity) = Unit
    override suspend fun deleteById(id: Long): Int = 0
    override fun observeAll(): Flow<List<RiskAssessmentEntity>> = flowOf(emptyList())
    override fun observeById(id: Long): Flow<RiskAssessmentEntity?> = flowOf(null)
    override fun observeLatest(): Flow<RiskAssessmentEntity?> = flowOf(null)
    override suspend fun getAiExplanation(id: Long): String? = explanations[id]

    override suspend fun updateAiExplanation(id: Long, text: String): Int {
        explanations[id] = text
        return 1
    }
}

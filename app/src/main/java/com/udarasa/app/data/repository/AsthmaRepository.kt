package com.udarasa.app.data.repository

import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.SymptomCheck
import kotlinx.coroutines.flow.Flow

/**
 * Sumber data catatan asma (cek gejala, PEF, obat, asesmen). Interface agar ViewModel
 * dapat diuji/di-preview dengan implementasi palsu tanpa database.
 *
 * Kontrak penyimpanan catatan asma.
 */
interface AsthmaRepository {
    fun observeAssessments(): Flow<List<RiskAssessment>>
    fun observeAssessment(id: Long): Flow<RiskAssessment?>
    fun observeLatestAssessment(): Flow<RiskAssessment?>
    fun observePeakFlows(): Flow<List<PeakFlowReading>>
    fun observeMedicationLogs(): Flow<List<MedicationLog>>

    suspend fun saveSymptomCheck(check: SymptomCheck): Long
    suspend fun savePeakFlow(valueLpm: Int, personalBestLpm: Int): Long
    suspend fun getLatestPeakFlowSince(since: Long): PeakFlowReading?
    suspend fun saveAssessment(assessment: RiskAssessment, symptomCheckId: Long, peakFlowId: Long?, airQualityId: Long?): Long
    suspend fun deleteAssessment(id: Long)
    suspend fun logMedication(type: MedicationType, puffs: Int, note: String?): Long
    suspend fun countRelieverUsesSince(since: Long): Int
}

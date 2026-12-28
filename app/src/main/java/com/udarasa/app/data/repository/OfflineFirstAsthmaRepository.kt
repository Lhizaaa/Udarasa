package com.udarasa.app.data.repository

import com.udarasa.app.data.local.dao.MedicationLogDao
import com.udarasa.app.data.local.dao.PeakFlowDao
import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.local.dao.SymptomCheckDao
import com.udarasa.app.data.local.entity.MedicationLogEntity
import com.udarasa.app.data.mapper.toDomain
import com.udarasa.app.data.mapper.toEntity
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.SymptomCheck
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Implementasi [AsthmaRepository] di atas Room. Semua data asma hanya ada di perangkat,
 * sehingga Room adalah satu-satunya sumber kebenaran; waktu diambil dari [clock] agar dapat diuji.
 *
 * Simpan dan baca catatan asma di Room.
 */
class OfflineFirstAsthmaRepository(
    private val symptomCheckDao: SymptomCheckDao,
    private val peakFlowDao: PeakFlowDao,
    private val medicationLogDao: MedicationLogDao,
    private val riskAssessmentDao: RiskAssessmentDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AsthmaRepository {

    // Semua observe* mengalirkan data Room, diubah ke model domain
    override fun observeAssessments(): Flow<List<RiskAssessment>> =
        riskAssessmentDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeAssessment(id: Long): Flow<RiskAssessment?> =
        riskAssessmentDao.observeById(id).map { it?.toDomain() }

    override fun observeLatestAssessment(): Flow<RiskAssessment?> =
        riskAssessmentDao.observeLatest().map { it?.toDomain() }

    override fun observePeakFlows(): Flow<List<PeakFlowReading>> =
        peakFlowDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMedicationLogs(): Flow<List<MedicationLog>> =
        medicationLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveSymptomCheck(check: SymptomCheck): Long = withContext(ioDispatcher) {
        symptomCheckDao.insert(check.toEntity())
    }

    override suspend fun savePeakFlow(valueLpm: Int, personalBestLpm: Int): Long = withContext(ioDispatcher) {
        // Waktu dicatat saat ini
        val reading = PeakFlowReading(measuredAt = clock(), valueLpm = valueLpm, personalBestLpm = personalBestLpm)
        peakFlowDao.insert(reading.toEntity())
    }

    override suspend fun getLatestPeakFlowSince(since: Long): PeakFlowReading? = withContext(ioDispatcher) {
        peakFlowDao.getLatestSince(since)?.toDomain()
    }

    override suspend fun saveAssessment(
        assessment: RiskAssessment,
        symptomCheckId: Long,
        peakFlowId: Long?,
        airQualityId: Long?,
    ): Long = withContext(ioDispatcher) {
        riskAssessmentDao.insert(assessment.toEntity(symptomCheckId, peakFlowId, airQualityId))
    }

    override suspend fun deleteAssessment(id: Long) {
        withContext(ioDispatcher) { riskAssessmentDao.deleteById(id) }
    }

    override suspend fun logMedication(type: MedicationType, puffs: Int, note: String?): Long = withContext(ioDispatcher) {
        medicationLogDao.insert(MedicationLogEntity(takenAt = clock(), type = type, puffs = puffs, note = note))
    }

    override suspend fun countRelieverUsesSince(since: Long): Int = withContext(ioDispatcher) {
        // Hanya hitung obat darurat (pelega)
        medicationLogDao.countByTypeSince(MedicationType.PELEGA, since)
    }
}

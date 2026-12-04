package com.udarasa.app.data.repository.fake

import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.SymptomCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * [AsthmaRepository] di memori (MutableStateFlow) untuk Preview, demo, dan unit test.
 * Perilakunya meniru versi Room: id bertambah otomatis dan daftar diurutkan terbaru lebih dulu.
 */
class FakeAsthmaRepository(
    private val clock: () -> Long = System::currentTimeMillis,
) : AsthmaRepository {

    private val nextId = AtomicLong(1)

    private val symptomChecks = MutableStateFlow<List<SymptomCheck>>(emptyList())
    private val peakFlows = MutableStateFlow<List<PeakFlowReading>>(emptyList())
    private val medicationLogs = MutableStateFlow<List<MedicationLog>>(emptyList())
    private val assessments = MutableStateFlow<List<RiskAssessment>>(emptyList())

    /** Semua cek gejala yang tersimpan (untuk verifikasi di test). */
    val savedSymptomChecks: Flow<List<SymptomCheck>> = symptomChecks.asStateFlow()

    override fun observeAssessments(): Flow<List<RiskAssessment>> =
        assessments.map { list -> list.sortedByDescending { it.assessedAt } }

    override fun observeAssessment(id: Long): Flow<RiskAssessment?> =
        assessments.map { list -> list.firstOrNull { it.id == id } }

    override fun observeLatestAssessment(): Flow<RiskAssessment?> =
        assessments.map { list -> list.maxByOrNull { it.assessedAt } }

    override fun observePeakFlows(): Flow<List<PeakFlowReading>> =
        peakFlows.map { list -> list.sortedByDescending { it.measuredAt } }

    override fun observeMedicationLogs(): Flow<List<MedicationLog>> =
        medicationLogs.map { list -> list.sortedByDescending { it.takenAt } }

    override suspend fun saveSymptomCheck(check: SymptomCheck): Long {
        val id = nextId.getAndIncrement()
        symptomChecks.update { it + check.copy(id = id) }
        return id
    }

    override suspend fun savePeakFlow(valueLpm: Int, personalBestLpm: Int): Long {
        val id = nextId.getAndIncrement()
        peakFlows.update { it + PeakFlowReading(id, clock(), valueLpm, personalBestLpm) }
        return id
    }

    override suspend fun getLatestPeakFlowSince(since: Long): PeakFlowReading? =
        peakFlows.value.filter { it.measuredAt >= since }.maxByOrNull { it.measuredAt }

    override suspend fun saveAssessment(
        assessment: RiskAssessment,
        symptomCheckId: Long,
        peakFlowId: Long?,
        airQualityId: Long?,
    ): Long {
        val id = nextId.getAndIncrement()
        assessments.update { it + assessment.copy(id = id) }
        return id
    }

    override suspend fun deleteAssessment(id: Long) {
        assessments.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun logMedication(type: MedicationType, puffs: Int, note: String?): Long {
        val id = nextId.getAndIncrement()
        medicationLogs.update { it + MedicationLog(id, clock(), type, puffs, note) }
        return id
    }

    override suspend fun countRelieverUsesSince(since: Long): Int =
        medicationLogs.value.count { it.type == MedicationType.PELEGA && it.takenAt >= since }

    companion object {
        private const val HOUR = 60 * 60 * 1000L
        private const val DAY = 24 * HOUR

        /**
         * Repository berisi data contoh: asesmen fuzzy (1, 75 %, 45 µg/m³) → 58,66 MENENGAH hari ini,
         * asesmen GINA terkontrol 3 hari lalu, PEF 7 hari terakhir, dan log obat (3× pelega minggu ini).
         */
        fun withSampleData(now: Long = System.currentTimeMillis()): FakeAsthmaRepository {
            val repo = FakeAsthmaRepository { now }
            val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
            val gina = GinaSymptomControlEvaluator()

            val pefValues = listOf(360, 340, 350, 320, 330, 310, 300)
            val peakFlows = pefValues.mapIndexed { index, value ->
                PeakFlowReading(
                    id = repo.nextId.getAndIncrement(),
                    measuredAt = now - (pefValues.size - 1 - index) * DAY - HOUR,
                    valueLpm = value,
                    personalBestLpm = 400,
                )
            }
            repo.peakFlows.value = peakFlows

            repo.symptomChecks.value = listOf(
                SymptomCheck(repo.nextId.getAndIncrement(), now - 3 * DAY, false, false, false, false),
                SymptomCheck(repo.nextId.getAndIncrement(), now - HOUR, true, false, false, false),
            )

            repo.assessments.value = listOf(
                gina.evaluate(RiskInput(controlScore = 0, pefPercent = 87.5, pm25 = null))
                    .copy(id = repo.nextId.getAndIncrement(), assessedAt = now - 3 * DAY),
                fuzzy.evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0))
                    .copy(id = repo.nextId.getAndIncrement(), assessedAt = now - HOUR),
            )

            repo.medicationLogs.value = listOf(
                MedicationLog(repo.nextId.getAndIncrement(), now - 6 * DAY, MedicationType.PENGONTROL, 2, null),
                MedicationLog(repo.nextId.getAndIncrement(), now - 4 * DAY, MedicationType.PELEGA, 2, "Setelah naik tangga"),
                MedicationLog(repo.nextId.getAndIncrement(), now - 2 * DAY, MedicationType.PELEGA, 1, null),
                MedicationLog(repo.nextId.getAndIncrement(), now - 5 * HOUR, MedicationType.PELEGA, 2, "Udara berdebu"),
            )
            return repo
        }
    }
}

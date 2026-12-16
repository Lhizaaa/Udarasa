package com.udarasa.app.ui.symptom

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.GinaQuestion
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.domain.usecase.AssessRiskUseCase
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SymptomCheckViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_796_418_000_000L
    private var repositoryClock = now

    private lateinit var asthmaRepository: RecordingAsthmaRepository
    private lateinit var fakeAsthma: FakeAsthmaRepository
    private lateinit var airQualityRepository: FakeAirQualityRepository
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var viewModel: SymptomCheckViewModel

    /** Membungkus repository palsu untuk merekam argumen relasi (FK) saat asesmen disimpan. */
    private class RecordingAsthmaRepository(private val delegate: FakeAsthmaRepository) : AsthmaRepository by delegate {
        var lastSymptomCheckId: Long? = null
        var lastPeakFlowId: Long? = null
        var lastAirQualityId: Long? = null

        override suspend fun saveAssessment(
            assessment: RiskAssessment,
            symptomCheckId: Long,
            peakFlowId: Long?,
            airQualityId: Long?,
        ): Long {
            lastSymptomCheckId = symptomCheckId
            lastPeakFlowId = peakFlowId
            lastAirQualityId = airQualityId
            return delegate.saveAssessment(assessment, symptomCheckId, peakFlowId, airQualityId)
        }
    }

    /** Cache udara yang dapat diatur: `null` (belum pernah ada data) atau data tanpa PM2.5. */
    private class CachedAirQualityRepository(
        private val delegate: FakeAirQualityRepository,
        private val cached: AirQuality?,
    ) : AirQualityRepository by delegate {
        override suspend fun getLatestCached(): AirQuality? = cached
    }

    private val fuzzyMethod = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()).methodName
    private val ginaMethod = GinaSymptomControlEvaluator().methodName

    @Before
    fun setUp() {
        fakeAsthma = FakeAsthmaRepository { repositoryClock }
        asthmaRepository = RecordingAsthmaRepository(fakeAsthma)
        airQualityRepository = FakeAirQualityRepository(now)
        val dataStore = InMemoryPreferencesDataStore(preferencesOf(intPreferencesKey("personal_best_pef") to 500))
        userPreferencesRepository = UserPreferencesRepository(dataStore, ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = createViewModel(airQualityRepository)
    }

    private fun createViewModel(airRepository: AirQualityRepository) = SymptomCheckViewModel(
        asthmaRepository = asthmaRepository,
        airQualityRepository = airRepository,
        userPreferencesRepository = userPreferencesRepository,
        assessRiskUseCase = AssessRiskUseCase(
            FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()),
            GinaSymptomControlEvaluator(),
        ),
        clock = { now },
    )

    private fun TestScope.submitAndAwait(): SymptomCheckUiState {
        viewModel.submit()
        advanceUntilIdle()
        return viewModel.uiState.value
    }

    private suspend fun savedAssessment(id: Long): RiskAssessment =
        requireNotNull(asthmaRepository.observeAssessment(id).first()) { "Asesmen $id tidak tersimpan" }

    @Test
    fun initialState_allNo_scoreZeroControlled() {
        val state = viewModel.uiState.value
        assertEquals(0, state.score)
        assertEquals(AsthmaControlLevel.TERKONTROL, state.controlLevel)
        assertNull(state.savedAssessmentId)
    }

    @Test
    fun onAnswerChange_updatesScoreAndControlLevel() {
        viewModel.onAnswerChange(GinaQuestion.DAYTIME_SYMPTOMS, true)
        assertEquals(1, viewModel.uiState.value.score)
        assertEquals(AsthmaControlLevel.TERKONTROL_SEBAGIAN, viewModel.uiState.value.controlLevel)

        viewModel.onAnswerChange(GinaQuestion.NIGHT_WAKING, true)
        viewModel.onAnswerChange(GinaQuestion.RELIEVER_NEED, true)
        assertEquals(3, viewModel.uiState.value.score)
        assertEquals(AsthmaControlLevel.TIDAK_TERKONTROL, viewModel.uiState.value.controlLevel)

        viewModel.onAnswerChange(GinaQuestion.NIGHT_WAKING, false)
        assertEquals(2, viewModel.uiState.value.score)
        assertEquals(AsthmaControlLevel.TERKONTROL_SEBAGIAN, viewModel.uiState.value.controlLevel)
    }

    @Test
    fun submit_withPefAndAirQuality_usesFuzzyAndSavesAllRelations() = runTest(mainDispatcherRule.testDispatcher) {
        val peakFlowId = asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 500)
        userPreferencesRepository.setLastLocation(-7.7956, 110.3695)
        viewModel.onAnswerChange(GinaQuestion.DAYTIME_SYMPTOMS, true)

        val state = submitAndAwait()

        val id = requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" }
        val assessment = savedAssessment(id)
        assertEquals(fuzzyMethod, assessment.method)
        assertEquals(58.658, requireNotNull(assessment.riskScore) { "riskScore null" }, 0.01)
        assertEquals(RiskLevel.MENENGAH, assessment.riskLevel)
        assertEquals(1, assessment.controlScore)
        assertEquals(75.0, requireNotNull(assessment.pefPercent) { "pefPercent null" }, 1e-9)
        assertEquals(45.0, requireNotNull(assessment.pm25) { "pm25 null" }, 1e-9)
        assertEquals(now, assessment.assessedAt)
        assertNotNull(asthmaRepository.lastSymptomCheckId)
        assertEquals(peakFlowId, asthmaRepository.lastPeakFlowId)
        assertEquals(1L, asthmaRepository.lastAirQualityId)
    }

    @Test
    fun submit_savesSymptomCheckWithScore() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onAnswerChange(GinaQuestion.NIGHT_WAKING, true)
        viewModel.onAnswerChange(GinaQuestion.ACTIVITY_LIMITATION, true)

        submitAndAwait()

        val check = fakeAsthma.savedSymptomChecks.first().single()
        assertEquals(asthmaRepository.lastSymptomCheckId, check.id)
        assertEquals(2, check.controlScore)
        assertEquals(now, check.checkedAt)
        assertEquals(true, check.nightWaking)
        assertEquals(false, check.daytimeSymptoms)
    }

    @Test
    fun submit_withoutPef_fallsBackToGina() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel.onAnswerChange(GinaQuestion.DAYTIME_SYMPTOMS, true)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(ginaMethod, assessment.method)
        assertNull(assessment.riskScore)
        assertEquals(RiskLevel.MENENGAH, assessment.riskLevel)
        assertNull(asthmaRepository.lastPeakFlowId)
    }

    @Test
    fun submit_withPefButNoPm25_fallsBackToGina() = runTest(mainDispatcherRule.testDispatcher) {
        val withoutPm25 = requireNotNull(airQualityRepository.getLatestCached()) { "Data contoh udara kosong" }
            .copy(pm25 = null)
        viewModel = createViewModel(CachedAirQualityRepository(airQualityRepository, withoutPm25))
        val peakFlowId = asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 500)
        viewModel.onAnswerChange(GinaQuestion.DAYTIME_SYMPTOMS, true)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(ginaMethod, assessment.method)
        assertNull(assessment.riskScore)
        assertNull(assessment.pm25)
        assertEquals(75.0, requireNotNull(assessment.pefPercent) { "pefPercent null" }, 1e-9)
        assertEquals(RiskLevel.MENENGAH, assessment.riskLevel)
        assertEquals(peakFlowId, asthmaRepository.lastPeakFlowId)
        assertEquals(withoutPm25.id, asthmaRepository.lastAirQualityId)
    }

    @Test
    fun submit_withPefAndNoAirCache_fallsBackToGina() = runTest(mainDispatcherRule.testDispatcher) {
        viewModel = createViewModel(CachedAirQualityRepository(airQualityRepository, cached = null))
        asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 500)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(ginaMethod, assessment.method)
        assertEquals(RiskLevel.RENDAH, assessment.riskLevel)
        assertNull(assessment.pm25)
        assertNull(asthmaRepository.lastAirQualityId)
    }

    @Test
    fun submit_ignoresOldPeakFlow() = runTest(mainDispatcherRule.testDispatcher) {
        repositoryClock = now - 25 * 60 * 60 * 1000L
        asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 500)
        repositoryClock = now
        userPreferencesRepository.setLastLocation(-7.7956, 110.3695)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(ginaMethod, assessment.method)
        assertNull(asthmaRepository.lastPeakFlowId)
    }

    @Test
    fun submit_airRefreshFails_stillUsesCachedAirQuality() = runTest(mainDispatcherRule.testDispatcher) {
        asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 500)
        userPreferencesRepository.setLastLocation(-7.7956, 110.3695)
        airQualityRepository.refreshError = IOException("offline")
        viewModel.onAnswerChange(GinaQuestion.DAYTIME_SYMPTOMS, true)

        val state = submitAndAwait()

        assertNull(state.errorRes)
        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(fuzzyMethod, assessment.method)
        assertEquals(45.0, requireNotNull(assessment.pm25) { "pm25 null" }, 1e-9)
    }

    @Test
    fun submit_searchingBestPef_ignoresPefAndFallsBackToGina() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.startPefBaselineSearch(now - 60_000L)
        val peakFlowId = asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 375)
        userPreferencesRepository.setLastLocation(-7.7956, 110.3695)
        viewModel.onAnswerChange(GinaQuestion.DAYTIME_SYMPTOMS, true)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(ginaMethod, assessment.method)
        assertNull(assessment.pefPercent)
        assertNull(assessment.riskScore)
        assertEquals(RiskLevel.MENENGAH, assessment.riskLevel)
        assertEquals("relasi tiupan tetap disimpan", peakFlowId, asthmaRepository.lastPeakFlowId)
    }

    @Test
    fun submit_pefPercentUsesCurrentPersonalBest() = runTest(mainDispatcherRule.testDispatcher) {
        asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 400)
        userPreferencesRepository.setLastLocation(-7.7956, 110.3695)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals(fuzzyMethod, assessment.method)
        assertEquals(75.0, requireNotNull(assessment.pefPercent) { "pefPercent null" }, 1e-9)
    }
}

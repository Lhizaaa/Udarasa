package com.udarasa.app.ui.symptom

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.GinaQuestion
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.domain.usecase.AssessRiskUseCase
import com.udarasa.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SymptomCheckViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val now = 1_796_418_000_000L
    private var repositoryClock = now
    private lateinit var dataStoreScope: CoroutineScope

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

    @Before
    fun setUp() {
        fakeAsthma = FakeAsthmaRepository { repositoryClock }
        asthmaRepository = RecordingAsthmaRepository(fakeAsthma)
        airQualityRepository = FakeAirQualityRepository(now)
        dataStoreScope = CoroutineScope(mainDispatcherRule.testDispatcher + SupervisorJob())
        val dataStore = PreferenceDataStoreFactory.create(scope = dataStoreScope) {
            File(temporaryFolder.root, "test.preferences_pb")
        }
        userPreferencesRepository = UserPreferencesRepository(dataStore, ioDispatcher = mainDispatcherRule.testDispatcher)
        viewModel = SymptomCheckViewModel(
            asthmaRepository = asthmaRepository,
            airQualityRepository = airQualityRepository,
            userPreferencesRepository = userPreferencesRepository,
            assessRiskUseCase = AssessRiskUseCase(
                FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()),
                GinaSymptomControlEvaluator(),
            ),
            clock = { now },
        )
    }

    @After
    fun tearDown() {
        dataStoreScope.cancel()
    }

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
        assertEquals("Fuzzy Mamdani", assessment.method)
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
        assertEquals("GINA (crisp)", assessment.method)
        assertNull(assessment.riskScore)
        assertEquals(RiskLevel.MENENGAH, assessment.riskLevel)
        assertNull(asthmaRepository.lastPeakFlowId)
    }

    @Test
    fun submit_ignoresOldPeakFlow() = runTest(mainDispatcherRule.testDispatcher) {
        repositoryClock = now - 25 * 60 * 60 * 1000L
        asthmaRepository.savePeakFlow(valueLpm = 375, personalBestLpm = 500)
        repositoryClock = now
        userPreferencesRepository.setLastLocation(-7.7956, 110.3695)

        val state = submitAndAwait()

        val assessment = savedAssessment(requireNotNull(state.savedAssessmentId) { "savedAssessmentId kosong" })
        assertEquals("GINA (crisp)", assessment.method)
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
        assertEquals("Fuzzy Mamdani", assessment.method)
        assertEquals(45.0, requireNotNull(assessment.pm25) { "pm25 null" }, 1e-9)
    }
}

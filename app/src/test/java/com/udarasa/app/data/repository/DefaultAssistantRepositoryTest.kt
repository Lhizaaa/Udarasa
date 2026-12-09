package com.udarasa.app.data.repository

import com.udarasa.app.data.ai.FakeAiChatClient
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.assistant.AssistantContextBuilder
import com.udarasa.app.domain.assistant.RedFlagDetector
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.testutil.CountingAiChatClient
import com.udarasa.app.testutil.InMemoryChatMessageDao
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.InMemoryRiskAssessmentDao
import com.udarasa.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/**
 * Penjelasan hasil cek oleh AI (`explainAssessment`/`getCachedExplanation`): cache `aiExplanation`, persetujuan, dan
 * kegagalan. Dipindah dari `RiskResultViewModelTest` (Tahap 13B) karena Hasil Cek tidak lagi memanggil AI.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAssistantRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_796_418_000_000L

    private lateinit var riskAssessmentDao: InMemoryRiskAssessmentDao
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var aiChatClient: CountingAiChatClient
    private lateinit var repository: DefaultAssistantRepository
    private var assessmentId = 0L

    @Before
    fun setUp() = runTest(mainDispatcherRule.testDispatcher) {
        val asthmaRepository = FakeAsthmaRepository { now }
        val airQualityRepository = FakeAirQualityRepository(now)
        riskAssessmentDao = InMemoryRiskAssessmentDao()
        userPreferencesRepository = UserPreferencesRepository(
            InMemoryPreferencesDataStore(),
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
        aiChatClient = CountingAiChatClient(FakeAiChatClient())
        repository = DefaultAssistantRepository(
            chatMessageDao = InMemoryChatMessageDao(),
            riskAssessmentDao = riskAssessmentDao,
            asthmaRepository = asthmaRepository,
            airQualityRepository = airQualityRepository,
            userPreferencesRepository = userPreferencesRepository,
            aiChatClient = aiChatClient,
            contextBuilder = AssistantContextBuilder(),
            redFlagDetector = RedFlagDetector(),
            getActivityAdviceUseCase = GetActivityAdviceUseCase(
                airQualityRepository,
                asthmaRepository,
                ActivityWindowCalculator(),
                nowProvider = { now },
            ),
            nowProvider = { now },
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
        val assessment = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
            .evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0))
            .copy(assessedAt = now)
        assessmentId = asthmaRepository.saveAssessment(assessment, symptomCheckId = 1L, peakFlowId = null, airQualityId = null)
    }

    @Test
    fun explainAssessment_cachesExplanation_aiCalledOnce() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setAiConsentGiven(true)
        assertNull(repository.getCachedExplanation(assessmentId))

        val first = repository.explainAssessment(assessmentId).getOrThrow()
        val second = repository.explainAssessment(assessmentId).getOrThrow()

        assertEquals(first, second)
        assertEquals(1, aiChatClient.calls)
        assertEquals(first, repository.getCachedExplanation(assessmentId))
        assertEquals(1, aiChatClient.calls)
    }

    @Test
    fun explainAssessment_withoutConsent_sendsNothing() = runTest(mainDispatcherRule.testDispatcher) {
        val result = repository.explainAssessment(assessmentId)

        assertTrue(result.isFailure)
        assertEquals(0, aiChatClient.calls)
        assertNull(repository.getCachedExplanation(assessmentId))
    }

    @Test
    fun explainAssessment_failure_notCachedThenRetrySucceeds() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setAiConsentGiven(true)
        aiChatClient.failure = IOException("jaringan putus")

        assertTrue(repository.explainAssessment(assessmentId).isFailure)
        assertNull("kegagalan tidak disimpan ke cache", riskAssessmentDao.explanations[assessmentId])

        aiChatClient.failure = null
        assertTrue(repository.explainAssessment(assessmentId).isSuccess)
        assertEquals(2, aiChatClient.calls)
    }
}

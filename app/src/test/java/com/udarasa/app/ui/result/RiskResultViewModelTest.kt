package com.udarasa.app.ui.result

import androidx.lifecycle.SavedStateHandle
import com.udarasa.app.data.ai.FakeAiChatClient
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.DefaultAssistantRepository
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.assistant.AssistantContextBuilder
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.assistant.RedFlagDetector
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.evaluator.RECOMMENDATION_DISCLAIMER
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.testutil.CountingAiChatClient
import com.udarasa.app.testutil.InMemoryChatMessageDao
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.InMemoryRiskAssessmentDao
import com.udarasa.app.testutil.MainDispatcherRule
import com.udarasa.app.ui.components.AiExplanationState
import com.udarasa.app.ui.navigation.Screen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RiskResultViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_796_418_000_000L

    private lateinit var asthmaRepository: FakeAsthmaRepository
    private lateinit var riskAssessmentDao: InMemoryRiskAssessmentDao
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var aiChatClient: CountingAiChatClient
    private lateinit var assistantRepository: DefaultAssistantRepository
    private var assessmentId = 0L

    @Before
    fun setUp() = runTest(mainDispatcherRule.testDispatcher) {
        asthmaRepository = FakeAsthmaRepository { now }
        riskAssessmentDao = InMemoryRiskAssessmentDao()
        userPreferencesRepository = UserPreferencesRepository(
            InMemoryPreferencesDataStore(),
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
        aiChatClient = CountingAiChatClient(FakeAiChatClient())
        val airQualityRepository = FakeAirQualityRepository(now)
        assistantRepository = DefaultAssistantRepository(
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

    private fun TestScope.createViewModel(online: Boolean = true): RiskResultViewModel {
        val viewModel = RiskResultViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.RiskResult.ARG_ASSESSMENT_ID to assessmentId)),
            asthmaRepository = asthmaRepository,
            assistantRepository = assistantRepository,
            userPreferencesRepository = userPreferencesRepository,
            isOnline = flowOf(online),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun RiskResultViewModel.explanation(): AiExplanationState = uiState.value.aiExplanation

    @Test
    fun explain_usesCachedAiExplanation_clientCalledOnce() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setAiConsentGiven(true)
        val first = createViewModel()
        advanceUntilIdle()
        assertEquals(AiExplanationState.Idle, first.explanation())

        first.explain()
        advanceUntilIdle()
        val ready = first.explanation()
        assertTrue("$ready", ready is AiExplanationState.Ready)
        assertEquals(1, aiChatClient.calls)
        assertEquals((ready as AiExplanationState.Ready).text, riskAssessmentDao.explanations[assessmentId])

        first.explain()
        advanceUntilIdle()
        assertEquals("Ready tidak memanggil AI lagi", 1, aiChatClient.calls)

        val reopened = createViewModel()
        advanceUntilIdle()
        assertEquals("dibaca dari cache saat layar dibuka", ready, reopened.explanation())
        reopened.explain()
        advanceUntilIdle()
        assertEquals("Fake client hanya dipanggil satu kali", 1, aiChatClient.calls)
    }

    @Test
    fun explain_offline_doesNothing() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setAiConsentGiven(true)
        val viewModel = createViewModel(online = false)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isOffline)

        viewModel.explain()
        advanceUntilIdle()

        assertEquals(AiExplanationState.Idle, viewModel.explanation())
        assertEquals(0, aiChatClient.calls)
    }

    @Test
    fun explain_failure_showsFailedThenRetrySucceeds() = runTest(mainDispatcherRule.testDispatcher) {
        userPreferencesRepository.setAiConsentGiven(true)
        aiChatClient.failure = IOException("jaringan putus")
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.explain()
        advanceUntilIdle()
        assertEquals(AiExplanationState.Failed, viewModel.explanation())
        assertNull("kegagalan tidak disimpan ke cache", riskAssessmentDao.explanations[assessmentId])

        aiChatClient.failure = null
        viewModel.explain()
        advanceUntilIdle()
        assertTrue(viewModel.explanation() is AiExplanationState.Ready)
        assertEquals(2, aiChatClient.calls)
    }

    @Test
    fun explain_withoutConsent_sendsNothingUntilConsentGiven() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.needsAiConsent)

        viewModel.explain()
        advanceUntilIdle()
        assertEquals(AiExplanationState.Idle, viewModel.explanation())
        assertEquals(0, aiChatClient.calls)

        viewModel.giveAiConsentAndExplain()
        advanceUntilIdle()
        assertTrue(viewModel.explanation() is AiExplanationState.Ready)
        assertEquals(1, aiChatClient.calls)
        assertFalse(viewModel.uiState.value.needsAiConsent)
    }

    @Test
    fun parseFiredRule_readsIdConditionConsequentAndAlpha() {
        val rule = requireNotNull(
            parseFiredRule("R5: JIKA kontrol SEBAGIAN DAN PM2.5 SEDANG MAKA risiko MENENGAH (α=0,80)"),
        ) { "Aturan tidak terbaca" }
        assertEquals("R5", rule.ruleId)
        assertEquals("Kontrol SEBAGIAN & PM2.5 SEDANG", rule.description)
        assertEquals("MENENGAH", rule.consequent)
        assertEquals(0.80, rule.strength, 1e-9)
    }

    @Test
    fun parseFiredRule_ginaText_returnsNull() {
        assertNull(parseFiredRule("Skor kontrol GINA 1/4 → terkontrol sebagian"))
    }

    @Test
    fun toUiState_fuzzyAssessment_rulesSortedByAlphaAndDisclaimerRemoved() {
        val assessment = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
            .evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0))

        val state = assessment.toRiskResultUiState()

        assertEquals(listOf("R5", "R8", "R6", "R9"), state.rules.map { it.ruleId })
        assertEquals(listOf(0.80, 0.33, 0.20, 0.20), state.rules.map { it.strength })
        assertTrue(state.otherReasons.isEmpty())
        assertFalse(state.recommendations.contains(RECOMMENDATION_DISCLAIMER))
        assertEquals(assessment.recommendations.size - 1, state.recommendations.size)
        assertFalse(state.isLoading)
    }

    @Test
    fun toUiState_ginaAssessment_keepsReasonAsText() {
        val assessment = GinaSymptomControlEvaluator().evaluate(RiskInput(controlScore = 1, pefPercent = null, pm25 = null))

        val state = assessment.toRiskResultUiState()

        assertTrue(state.rules.isEmpty())
        assertEquals(assessment.firedRules, state.otherReasons)
    }

    @Test
    fun toUiState_missingAssessment_notLoadingAndEmpty() {
        val state = null.toRiskResultUiState()
        assertFalse(state.isLoading)
        assertNull(state.assessment)
    }
}

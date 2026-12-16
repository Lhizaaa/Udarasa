package com.udarasa.app.ui.assistant

import androidx.lifecycle.SavedStateHandle
import com.udarasa.app.R
import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.data.ai.FakeAiChatClient
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.DefaultAssistantRepository
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.assistant.AssistantContextBuilder
import com.udarasa.app.domain.assistant.AssistantPrompts
import com.udarasa.app.domain.assistant.RedFlagDetector
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.testutil.CountingAiChatClient
import com.udarasa.app.testutil.InMemoryChatMessageDao
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import com.udarasa.app.testutil.InMemoryRiskAssessmentDao
import com.udarasa.app.testutil.MainDispatcherRule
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

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private var clock = 1_796_418_000_000L

    private lateinit var chatMessageDao: InMemoryChatMessageDao
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var aiChatClient: CountingAiChatClient
    private lateinit var repository: DefaultAssistantRepository

    @Before
    fun setUp() {
        chatMessageDao = InMemoryChatMessageDao()
        userPreferencesRepository = UserPreferencesRepository(
            InMemoryPreferencesDataStore(),
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
        aiChatClient = CountingAiChatClient(FakeAiChatClient())
        repository = createRepository(aiChatClient)
    }

    private fun createRepository(client: AiChatClient): DefaultAssistantRepository {
        val asthmaRepository = FakeAsthmaRepository { clock }
        val airQualityRepository = FakeAirQualityRepository(clock)
        return DefaultAssistantRepository(
            chatMessageDao = chatMessageDao,
            riskAssessmentDao = InMemoryRiskAssessmentDao(),
            asthmaRepository = asthmaRepository,
            airQualityRepository = airQualityRepository,
            userPreferencesRepository = userPreferencesRepository,
            aiChatClient = client,
            contextBuilder = AssistantContextBuilder(),
            redFlagDetector = RedFlagDetector(),
            getActivityAdviceUseCase = GetActivityAdviceUseCase(
                airQualityRepository,
                asthmaRepository,
                ActivityWindowCalculator(),
                nowProvider = { clock },
            ),
            nowProvider = { clock++ },
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
    }

    private fun TestScope.createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        client: AiChatClient = aiChatClient,
        online: Boolean = true,
    ): AssistantViewModel {
        val viewModel = AssistantViewModel(
            savedStateHandle = savedStateHandle,
            assistantRepository = if (client === aiChatClient) repository else createRepository(client),
            asthmaRepository = FakeAsthmaRepository { clock },
            userPreferencesRepository = userPreferencesRepository,
            aiChatClient = client,
            isOnline = flowOf(online),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private suspend fun giveConsent() = userPreferencesRepository.setAiConsentGiven(true)

    private fun AssistantViewModel.messages(): List<ChatMessage> = uiState.value.messages

    @Test
    fun send_normalQuestion_savesUserAndAiReply() = runTest(mainDispatcherRule.testDispatcher) {
        giveConsent()
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onInputChange("Apa beda obat pencegah dan obat darurat?")
        viewModel.send()
        advanceUntilIdle()

        assertEquals("input dikosongkan setelah kirim", "", viewModel.uiState.value.input)
        val messages = viewModel.messages()
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), messages.map { it.role })
        assertEquals("Apa beda obat pencegah dan obat darurat?", messages[0].text)
        assertFalse(messages[1].isSafetyNotice)
        assertTrue(messages[1].text, "Obat pencegah" in messages[1].text)
        assertEquals(1, aiChatClient.calls)
        assertFalse(viewModel.uiState.value.isSending)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun send_emergency_repliesSafetyNoticeWithoutCallingAi() = runTest(mainDispatcherRule.testDispatcher) {
        giveConsent()
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onInputChange("Sesak berat, pelega tidak membantu")
        viewModel.send()
        advanceUntilIdle()

        val reply = viewModel.messages().last()
        assertEquals(ChatRole.ASSISTANT, reply.role)
        assertTrue(reply.isSafetyNotice)
        assertEquals(AssistantPrompts.EMERGENCY_REPLY, reply.text)
        assertEquals("AI tidak boleh dipanggil pada jalur darurat", 0, aiChatClient.calls)
    }

    @Test
    fun demoMode_followsClientConfiguration() = runTest(mainDispatcherRule.testDispatcher) {
        giveConsent()
        val demo = createViewModel()
        advanceUntilIdle()
        assertTrue(demo.uiState.value.isDemoMode)

        demo.onSuggestionClick("Kapan harus ke IGD?")
        advanceUntilIdle()
        assertTrue(demo.messages().last().text, "Mode demo" in demo.messages().last().text)

        val configured = createViewModel(client = CountingAiChatClient(FakeAiChatClient(), isConfigured = true))
        advanceUntilIdle()
        assertFalse(configured.uiState.value.isDemoMode)
    }

    @Test
    fun initialPrompt_sentOnceAfterConsent_notResentOnRecreate() = runTest(mainDispatcherRule.testDispatcher) {
        val prompt = "Kenapa risiko saya menengah hari ini?"
        val handle = SavedStateHandle(
            mapOf(
                Screen.Assistant.ARG_PROMPT to prompt,
                Screen.Assistant.ARG_ASSESSMENT_ID to Screen.Assistant.NO_ASSESSMENT_ID,
            ),
        )
        val first = createViewModel(savedStateHandle = handle)
        advanceUntilIdle()
        assertTrue(first.uiState.value.needsConsent)
        assertTrue("tanpa persetujuan prompt belum dikirim", first.messages().isEmpty())

        first.giveConsent()
        advanceUntilIdle()
        assertEquals(listOf(prompt), first.messages().filter { it.role == ChatRole.USER }.map { it.text })
        assertNull(handle.get<String>(Screen.Assistant.ARG_PROMPT))

        val recreated = createViewModel(savedStateHandle = handle)
        advanceUntilIdle()
        assertEquals(1, recreated.messages().count { it.role == ChatRole.USER })
        assertEquals(1, aiChatClient.calls)
    }

    @Test
    fun send_offlineOrWithoutConsent_doesNothing() = runTest(mainDispatcherRule.testDispatcher) {
        val noConsent = createViewModel()
        advanceUntilIdle()
        noConsent.onInputChange("Apa arti zona kuning?")
        noConsent.send()
        advanceUntilIdle()
        assertTrue(noConsent.messages().isEmpty())

        giveConsent()
        val offline = createViewModel(online = false)
        advanceUntilIdle()
        assertTrue(offline.uiState.value.isOffline)
        offline.onInputChange("Apa arti zona kuning?")
        offline.send()
        advanceUntilIdle()
        assertTrue(offline.messages().isEmpty())
        assertEquals("Apa arti zona kuning?", offline.uiState.value.input)
        assertEquals(0, aiChatClient.calls)
    }

    @Test
    fun send_aiFailure_showsErrorAndFallbackReply() = runTest(mainDispatcherRule.testDispatcher) {
        giveConsent()
        val failing = object : AiChatClient {
            override val isConfigured = true
            override suspend fun generate(systemInstruction: String, history: List<ChatMessage>): Result<String> =
                Result.failure(IllegalStateException("diblokir"))
        }
        val viewModel = createViewModel(client = failing)
        advanceUntilIdle()

        viewModel.onSuggestionClick("Apa arti zona kuning?")
        advanceUntilIdle()

        assertEquals(AssistantPrompts.FALLBACK_REPLY, viewModel.messages().last().text)
        assertEquals(R.string.assistant_error_send, viewModel.uiState.value.errorMessage)

        viewModel.onInputChange("x")
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun clearHistory_removesAllMessages() = runTest(mainDispatcherRule.testDispatcher) {
        giveConsent()
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onSuggestionClick("Apa arti zona kuning?")
        advanceUntilIdle()
        assertEquals(2, viewModel.messages().size)

        viewModel.clearHistory()
        advanceUntilIdle()
        assertTrue(viewModel.messages().isEmpty())
    }

    private fun resultPromptHandle(assessmentId: Long) = SavedStateHandle(
        mapOf(
            Screen.Assistant.ARG_PROMPT to RESULT_PROMPT,
            Screen.Assistant.ARG_ASSESSMENT_ID to assessmentId,
        ),
    )

    @Test
    fun resultPrompt_withConsent_sentImmediatelyWithAssessmentAndSimpleInstruction() =
        runTest(mainDispatcherRule.testDispatcher) {
            giveConsent()
            val viewModel = createViewModel(savedStateHandle = resultPromptHandle(assessmentId = 42L))
            advanceUntilIdle()

            val question = viewModel.messages().single { it.role == ChatRole.USER }
            assertEquals(RESULT_PROMPT, question.text)
            assertEquals(42L, question.assessmentId)
            assertEquals("input tidak diisi; prompt langsung terkirim", "", viewModel.uiState.value.input)
            assertEquals(1, aiChatClient.calls)
            val instruction = requireNotNull(aiChatClient.lastSystemInstruction) { "AI tidak dipanggil" }
            assertTrue(instruction.startsWith(AssistantPrompts.SYSTEM_INSTRUCTION))
            assertTrue(instruction, "- Label untuk pengguna:" in instruction)
        }

    @Test
    fun resultPrompt_withoutConsent_waitsForConsentDialog() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = createViewModel(savedStateHandle = resultPromptHandle(assessmentId = 42L))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.needsConsent)
        assertTrue(viewModel.messages().isEmpty())
        assertEquals(0, aiChatClient.calls)

        viewModel.giveConsent()
        advanceUntilIdle()
        assertEquals(listOf(RESULT_PROMPT), viewModel.messages().filter { it.role == ChatRole.USER }.map { it.text })
        assertEquals(1, aiChatClient.calls)
    }

    @Test
    fun remainingSuggestions_hidesAlreadyAskedQuestions() {
        val suggestions = listOf("Kenapa hasil saya hati-hati?", "Apa beda obat pencegah dan obat darurat?", "Kapan harus ke IGD?")
        val messages = listOf(
            ChatMessage(1, ChatRole.USER, " kapan harus ke igd? ", 0L, null),
            ChatMessage(2, ChatRole.ASSISTANT, "Apa beda obat pencegah dan obat darurat?", 0L, null),
        )

        assertEquals(suggestions.take(2), remainingSuggestions(suggestions, messages))
        assertEquals(suggestions, remainingSuggestions(suggestions, emptyList()))
    }

    private companion object {
        const val RESULT_PROMPT = "Jelaskan hasil cek saya dengan bahasa sederhana"
    }
}

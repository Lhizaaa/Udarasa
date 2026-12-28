package com.udarasa.app.data.repository

import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.data.local.dao.ChatMessageDao
import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.mapper.toDomain
import com.udarasa.app.data.mapper.toEntity
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.domain.assistant.AssistantContextBuilder
import com.udarasa.app.domain.assistant.AssistantPrompts
import com.udarasa.app.domain.assistant.RedFlagDetector
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * [AssistantRepository] berbasis Room + [AiChatClient]. Pesan darurat dijawab balasan tetap tanpa memanggil AI;
 * data hanya dikirim ke AI setelah persetujuan pengguna (`aiConsentGiven`), berupa konteks tanpa nama/koordinat
 * (termasuk jendela aktivitas dari [GetActivityAdviceUseCase]) dan maksimal [HISTORY_LIMIT] pesan terakhir. Kegagalan AI disimpan sebagai balasan ramah agar percakapan tetap utuh.
 *
 * Alur chat: cek darurat, cek izin, tanya AI, simpan.
 */
class DefaultAssistantRepository(
    private val chatMessageDao: ChatMessageDao,
    private val riskAssessmentDao: RiskAssessmentDao,
    private val asthmaRepository: AsthmaRepository,
    private val airQualityRepository: AirQualityRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val aiChatClient: AiChatClient,
    private val contextBuilder: AssistantContextBuilder,
    private val redFlagDetector: RedFlagDetector,
    private val getActivityAdviceUseCase: GetActivityAdviceUseCase,
    private val nowProvider: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AssistantRepository {

    override fun observeMessages(): Flow<List<ChatMessage>> =
        chatMessageDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun sendMessage(text: String, assessmentId: Long?): Result<Unit> = withContext(ioDispatcher) {
        val question = text.trim()
        if (question.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Pesan kosong"))
        // Tanda bahaya dijawab aplikasi sendiri, tanpa AI
        val isEmergency = redFlagDetector.isEmergency(question)
        // Tanpa persetujuan, data tidak dikirim ke AI
        if (!isEmergency && !hasConsent()) return@withContext Result.failure(IllegalStateException(CONSENT_REQUIRED))
        save(ChatRole.USER, question, assessmentId)

        if (isEmergency) {
            save(ChatRole.ASSISTANT, AssistantPrompts.EMERGENCY_REPLY, assessmentId, isSafetyNotice = true)
            return@withContext Result.success(Unit)
        }

        // Kirim 10 pesan terakhir beserta konteks tanpa nama/lokasi
        val history = chatMessageDao.observeRecent(HISTORY_LIMIT).first().map { it.toDomain() }
        val systemInstruction = AssistantPrompts.SYSTEM_INSTRUCTION + "\n\n" + buildContext(findAssessment(assessmentId))
        // Tanya AI; bila gagal, simpan balasan ramah
        aiChatClient.generate(systemInstruction, history).fold(
            onSuccess = { reply ->
                save(ChatRole.ASSISTANT, reply, assessmentId)
                Result.success(Unit)
            },
            onFailure = { error ->
                save(ChatRole.ASSISTANT, AssistantPrompts.FALLBACK_REPLY, assessmentId)
                Result.failure(error)
            },
        )
    }

    override suspend fun explainAssessment(assessmentId: Long): Result<String> = withContext(ioDispatcher) {
        riskAssessmentDao.getAiExplanation(assessmentId)?.let { return@withContext Result.success(it) }
        val assessment = asthmaRepository.observeAssessment(assessmentId).first()
            ?: return@withContext Result.failure(NoSuchElementException("Penilaian $assessmentId tidak ditemukan"))
        if (!hasConsent()) return@withContext Result.failure(IllegalStateException(CONSENT_REQUIRED))

        val prompt = ChatMessage(
            role = ChatRole.USER,
            text = AssistantPrompts.explainPrompt(buildContext(assessment)),
            createdAt = nowProvider(),
            assessmentId = assessmentId,
        )
        aiChatClient.generate(AssistantPrompts.SYSTEM_INSTRUCTION, listOf(prompt)).onSuccess { explanation ->
            riskAssessmentDao.updateAiExplanation(assessmentId, explanation)
        }
    }

    override suspend fun getCachedExplanation(assessmentId: Long): String? = withContext(ioDispatcher) {
        riskAssessmentDao.getAiExplanation(assessmentId)
    }

    override suspend fun clearHistory() = withContext(ioDispatcher) {
        chatMessageDao.deleteAll()
    }

    private suspend fun hasConsent(): Boolean = userPreferencesRepository.userPreferences.first().aiConsentGiven

    private suspend fun findAssessment(assessmentId: Long?): RiskAssessment? =
        if (assessmentId != null) {
            asthmaRepository.observeAssessment(assessmentId).first()
        } else {
            asthmaRepository.observeLatestAssessment().first()
        }

    private suspend fun buildContext(assessment: RiskAssessment?): String = contextBuilder.build(
        assessment = assessment,
        airQuality = airQualityRepository.getLatestCached(),
        relieverUses7d = asthmaRepository.countRelieverUsesSince(nowProvider() - WEEK_MILLIS),
        activityAdvice = getActivityAdviceUseCase().first(),
    )

    private suspend fun save(role: ChatRole, text: String, assessmentId: Long?, isSafetyNotice: Boolean = false) {
        chatMessageDao.insert(
            ChatMessage(
                role = role,
                text = text,
                createdAt = nowProvider(),
                assessmentId = assessmentId,
                isSafetyNotice = isSafetyNotice,
            ).toEntity(),
        )
    }

    private companion object {
        const val HISTORY_LIMIT = 10
        const val CONSENT_REQUIRED = "Persetujuan data asisten AI belum diberikan"
        val WEEK_MILLIS = TimeUnit.DAYS.toMillis(7)
    }
}

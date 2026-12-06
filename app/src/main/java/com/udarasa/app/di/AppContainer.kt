package com.udarasa.app.di

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.udarasa.app.BuildConfig
import com.udarasa.app.data.ai.AiChatClient
import com.udarasa.app.data.ai.FakeAiChatClient
import com.udarasa.app.data.ai.GeminiApi
import com.udarasa.app.data.ai.GeminiChatClient
import com.udarasa.app.data.local.UdarasaDatabase
import com.udarasa.app.data.local.dao.AirQualityDao
import com.udarasa.app.data.local.dao.ChatMessageDao
import com.udarasa.app.data.local.dao.MedicationLogDao
import com.udarasa.app.data.local.dao.PeakFlowDao
import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.local.dao.SymptomCheckDao
import com.udarasa.app.data.location.LocationTracker
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.preferences.userPreferencesDataStore
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AssistantRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.data.remote.OpenMeteoAirQualityApi
import com.udarasa.app.data.repository.DefaultAssistantRepository
import com.udarasa.app.data.repository.OfflineFirstAirQualityRepository
import com.udarasa.app.data.repository.OfflineFirstAsthmaRepository
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.assistant.AssistantContextBuilder
import com.udarasa.app.domain.assistant.RedFlagDetector
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.usecase.AssessRiskUseCase
import com.udarasa.app.domain.usecase.GetActivityAdviceUseCase
import com.udarasa.app.notification.NotificationHelper
import com.udarasa.app.worker.WorkScheduler
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Wadah DI manual (tanpa Hilt). Setiap dependensi diekspos sebagai properti `by lazy`
 * sehingga baru dibuat saat pertama dipakai dan hidup selama proses aplikasi.
 */
class AppContainer(private val context: Context) {

    val database: UdarasaDatabase by lazy { UdarasaDatabase.getDatabase(context) }

    val symptomCheckDao: SymptomCheckDao by lazy { database.symptomCheckDao() }
    val peakFlowDao: PeakFlowDao by lazy { database.peakFlowDao() }
    val medicationLogDao: MedicationLogDao by lazy { database.medicationLogDao() }
    val airQualityDao: AirQualityDao by lazy { database.airQualityDao() }
    val riskAssessmentDao: RiskAssessmentDao by lazy { database.riskAssessmentDao() }
    val chatMessageDao: ChatMessageDao by lazy { database.chatMessageDao() }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context.userPreferencesDataStore)
    }

    val asthmaRepository: AsthmaRepository by lazy {
        OfflineFirstAsthmaRepository(symptomCheckDao, peakFlowDao, medicationLogDao, riskAssessmentDao)
    }

    private val json = Json { ignoreUnknownKeys = true }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
                }
            }
            .build()
    }

    val openMeteoAirQualityApi: OpenMeteoAirQualityApi by lazy {
        Retrofit.Builder()
            .baseUrl(OpenMeteoAirQualityApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OpenMeteoAirQualityApi::class.java)
    }

    val airQualityRepository: AirQualityRepository by lazy {
        OfflineFirstAirQualityRepository(openMeteoAirQualityApi, airQualityDao)
    }

    val locationTracker: LocationTracker by lazy { LocationTracker(context, userPreferencesRepository) }

    val assessRiskUseCase: AssessRiskUseCase by lazy {
        AssessRiskUseCase(
            fuzzyEvaluator = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()),
            ginaEvaluator = GinaSymptomControlEvaluator(),
        )
    }

    val activityWindowCalculator: ActivityWindowCalculator by lazy { ActivityWindowCalculator() }

    val getActivityAdviceUseCase: GetActivityAdviceUseCase by lazy {
        GetActivityAdviceUseCase(airQualityRepository, asthmaRepository, activityWindowCalculator)
    }

    /**
     * Klien Gemini memakai OkHttp sendiri: timeout lebih panjang untuk respons AI, dan log debug hanya BASIC
     * (tanpa header & isi) dengan header kunci disensor, sehingga kunci API dan konteks kesehatan tidak masuk logcat.
     */
    private val geminiHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(AI_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AI_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(AI_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                            redactHeader(GeminiApi.API_KEY_HEADER)
                        },
                    )
                }
            }
            .build()
    }

    private val geminiJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    val geminiApi: GeminiApi by lazy {
        Retrofit.Builder()
            .baseUrl(GeminiApi.BASE_URL)
            .client(geminiHttpClient)
            .addConverterFactory(geminiJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(GeminiApi::class.java)
    }

    /** Gemini bila kunci API tersedia di `local.properties`; selain itu mode demo tanpa jaringan. */
    val aiChatClient: AiChatClient by lazy {
        if (BuildConfig.GEMINI_API_KEY.isNotBlank()) {
            GeminiChatClient(geminiApi, BuildConfig.GEMINI_API_KEY, BuildConfig.GEMINI_MODEL)
        } else {
            FakeAiChatClient()
        }
    }

    val assistantContextBuilder: AssistantContextBuilder by lazy { AssistantContextBuilder() }

    val redFlagDetector: RedFlagDetector by lazy { RedFlagDetector() }

    val assistantRepository: AssistantRepository by lazy {
        DefaultAssistantRepository(
            chatMessageDao = chatMessageDao,
            riskAssessmentDao = riskAssessmentDao,
            asthmaRepository = asthmaRepository,
            airQualityRepository = airQualityRepository,
            userPreferencesRepository = userPreferencesRepository,
            aiChatClient = aiChatClient,
            contextBuilder = assistantContextBuilder,
            redFlagDetector = redFlagDetector,
            getActivityAdviceUseCase = getActivityAdviceUseCase,
        )
    }

    /**
     * Status koneksi internet (jaringan default punya kapabilitas INTERNET) untuk menonaktifkan kirim pesan saat offline.
     * Flow dingin: callback hanya terdaftar selama ada kolektor.
     */
    val isOnline: Flow<Boolean> by lazy {
        callbackFlow {
            val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            if (connectivityManager == null) {
                trySend(true)
                awaitClose()
                return@callbackFlow
            }
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    trySend(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                }

                override fun onLost(network: Network) {
                    trySend(false)
                }
            }
            val active = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
            trySend(active?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true)
            connectivityManager.registerDefaultNetworkCallback(callback)
            awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
        }.distinctUntilChanged().conflate()
    }

    val notificationHelper: NotificationHelper by lazy { NotificationHelper(context) }

    val workScheduler: WorkScheduler by lazy { WorkScheduler(context) }

    private companion object {
        const val NETWORK_TIMEOUT_SECONDS = 15L
        const val AI_TIMEOUT_SECONDS = 30L
    }
}

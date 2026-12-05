package com.udarasa.app.di

import android.content.Context
import com.udarasa.app.BuildConfig
import com.udarasa.app.data.local.UdarasaDatabase
import com.udarasa.app.data.local.dao.AirQualityDao
import com.udarasa.app.data.local.dao.MedicationLogDao
import com.udarasa.app.data.local.dao.PeakFlowDao
import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.local.dao.SymptomCheckDao
import com.udarasa.app.data.location.LocationTracker
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.preferences.userPreferencesDataStore
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.data.remote.OpenMeteoAirQualityApi
import com.udarasa.app.data.repository.OfflineFirstAirQualityRepository
import com.udarasa.app.data.repository.OfflineFirstAsthmaRepository
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.usecase.AssessRiskUseCase
import com.udarasa.app.notification.NotificationHelper
import com.udarasa.app.worker.WorkScheduler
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

    val notificationHelper: NotificationHelper by lazy { NotificationHelper(context) }

    val workScheduler: WorkScheduler by lazy { WorkScheduler(context) }

    private companion object {
        const val NETWORK_TIMEOUT_SECONDS = 15L
    }
}

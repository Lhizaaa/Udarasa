package com.udarasa.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.udarasa.app.UdarasaApplication
import com.udarasa.app.ui.airquality.AirQualityViewModel
import com.udarasa.app.ui.assistant.AssistantViewModel
import com.udarasa.app.ui.dashboard.DashboardViewModel
import com.udarasa.app.ui.history.HistoryViewModel
import com.udarasa.app.ui.medication.MedicationViewModel
import com.udarasa.app.ui.onboarding.OnboardingViewModel
import com.udarasa.app.ui.peakflow.PeakFlowViewModel
import com.udarasa.app.ui.result.RiskResultViewModel
import com.udarasa.app.ui.settings.SettingsViewModel
import com.udarasa.app.ui.symptom.SymptomCheckViewModel

/** Factory tunggal untuk semua ViewModel; dependensi diambil dari [com.udarasa.app.di.AppContainer] (DI manual). */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            OnboardingViewModel(udarasaApplication().container.userPreferencesRepository)
        }
        initializer {
            val container = udarasaApplication().container
            DashboardViewModel(
                userPreferencesRepository = container.userPreferencesRepository,
                asthmaRepository = container.asthmaRepository,
                airQualityRepository = container.airQualityRepository,
                locationTracker = container.locationTracker,
                getActivityAdviceUseCase = container.getActivityAdviceUseCase,
            )
        }
        initializer {
            val container = udarasaApplication().container
            SymptomCheckViewModel(
                asthmaRepository = container.asthmaRepository,
                airQualityRepository = container.airQualityRepository,
                userPreferencesRepository = container.userPreferencesRepository,
                assessRiskUseCase = container.assessRiskUseCase,
            )
        }
        initializer {
            val container = udarasaApplication().container
            RiskResultViewModel(
                savedStateHandle = createSavedStateHandle(),
                asthmaRepository = container.asthmaRepository,
                assistantRepository = container.assistantRepository,
                userPreferencesRepository = container.userPreferencesRepository,
                isOnline = container.isOnline,
            )
        }
        initializer {
            val container = udarasaApplication().container
            PeakFlowViewModel(
                asthmaRepository = container.asthmaRepository,
                userPreferencesRepository = container.userPreferencesRepository,
            )
        }
        initializer {
            val container = udarasaApplication().container
            AirQualityViewModel(
                airQualityRepository = container.airQualityRepository,
                locationTracker = container.locationTracker,
                getActivityAdviceUseCase = container.getActivityAdviceUseCase,
            )
        }
        initializer {
            HistoryViewModel(asthmaRepository = udarasaApplication().container.asthmaRepository)
        }
        initializer {
            MedicationViewModel(asthmaRepository = udarasaApplication().container.asthmaRepository)
        }
        initializer {
            val container = udarasaApplication().container
            SettingsViewModel(
                userPreferencesRepository = container.userPreferencesRepository,
                workScheduler = container.workScheduler,
                assistantRepository = container.assistantRepository,
                aiChatClient = container.aiChatClient,
            )
        }
        initializer {
            val container = udarasaApplication().container
            AssistantViewModel(
                savedStateHandle = createSavedStateHandle(),
                assistantRepository = container.assistantRepository,
                asthmaRepository = container.asthmaRepository,
                userPreferencesRepository = container.userPreferencesRepository,
                aiChatClient = container.aiChatClient,
                isOnline = container.isOnline,
            )
        }
    }
}

private fun CreationExtras.udarasaApplication(): UdarasaApplication =
    requireNotNull(this[APPLICATION_KEY] as? UdarasaApplication) {
        "CreationExtras tidak memuat UdarasaApplication; pastikan android:name di manifest benar."
    }

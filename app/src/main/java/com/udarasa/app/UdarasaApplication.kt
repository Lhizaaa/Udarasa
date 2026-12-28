package com.udarasa.app

import android.app.Application
import com.udarasa.app.di.AppContainer
import com.udarasa.app.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/**
 * Titik masuk aplikasi; memegang [AppContainer] tunggal agar dependensi (database, API, repository)
 * dibuat sekali dan dibagikan ke seluruh layar tanpa framework DI. Juga membuat channel notifikasi dan
 * menyelaraskan jadwal worker setiap kali onboarding selesai atau pengaturan notifikasi/jam pengingat berubah.
 *
 * Titik awal aplikasi: siapkan AppContainer, notifikasi, dan jadwal worker.
 */
class UdarasaApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Satu gudang alat untuk seluruh aplikasi
        container = AppContainer(this)
        container.notificationHelper.createChannels()
        // Pantau perubahan pengaturan, lalu sesuaikan jadwal worker
        applicationScope.launch {
            container.userPreferencesRepository.userPreferences
                .distinctUntilChangedBy(UserPreferences::scheduleSettings)
                .collect { container.workScheduler.sync(it) }
        }
    }
}

private fun UserPreferences.scheduleSettings(): List<Any> =
    listOf(onboardingCompleted, notificationsEnabled, reminderHour, reminderMinute)

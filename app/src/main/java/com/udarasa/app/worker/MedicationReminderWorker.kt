package com.udarasa.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.udarasa.app.UdarasaApplication
import kotlinx.coroutines.flow.first

/**
 * Worker harian yang mengingatkan penggunaan obat pengontrol pada jam pilihan pengguna.
 * Preferensi dibaca ulang setiap kali berjalan sehingga mematikan notifikasi langsung berlaku;
 * [AirQualityAlertWorker.KEY_FORCE] dipakai tombol uji debug.
 *
 * Pengingat obat harian.
 */
class MedicationReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as UdarasaApplication).container
        val force = inputData.getBoolean(AirQualityAlertWorker.KEY_FORCE, false)
        val preferences = container.userPreferencesRepository.userPreferences.first()
        // Ingatkan hanya bila notifikasi menyala (atau mode uji)
        if (force || (preferences.onboardingCompleted && preferences.notificationsEnabled)) {
            container.notificationHelper.showMedicationReminder()
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "medication_reminder"
    }
}

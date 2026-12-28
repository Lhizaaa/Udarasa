package com.udarasa.app.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.udarasa.app.domain.model.UserPreferences
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Menjadwalkan worker periodik dengan nama unik sesuai preferensi pengguna. Dipanggil otomatis oleh
 * [com.udarasa.app.UdarasaApplication] setiap kali status onboarding, notifikasi, atau jam pengingat berubah.
 *
 * Atur jadwal worker sesuai pengaturan.
 */
class WorkScheduler(
    context: Context,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val workManager = WorkManager.getInstance(context)

    /** Worker hanya aktif setelah onboarding selesai dan notifikasi dinyalakan. */
    fun sync(preferences: UserPreferences) {
        // Worker aktif hanya bila onboarding selesai dan notifikasi menyala
        if (preferences.onboardingCompleted && preferences.notificationsEnabled) {
            scheduleAirQualityAlert()
            scheduleMedicationReminder(preferences.reminderHour, preferences.reminderMinute)
        } else {
            cancelAll()
        }
    }

    /** KEEP: jadwal 12 jam yang sudah berjalan tidak di-reset setiap aplikasi dibuka. */
    fun scheduleAirQualityAlert() {
        // Tiap 12 jam, hanya saat ada jaringan
        val request = PeriodicWorkRequestBuilder<AirQualityAlertWorker>(AIR_QUALITY_INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(AirQualityAlertWorker.WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /**
     * UPDATE mempertahankan riwayat work, tetapi WorkManager mengabaikan `initialDelay` setelah run pertama;
     * `setNextScheduleTimeOverride` memastikan jam pengingat yang baru tetap berlaku.
     */
    fun scheduleMedicationReminder(hour: Int, minute: Int) {
        val now = clock()
        // Tunda sampai jam pengingat berikutnya, lalu ulang tiap 24 jam
        val delayMillis = millisUntilNext(now, hour, minute, zone)
        val request = PeriodicWorkRequestBuilder<MedicationReminderWorker>(MEDICATION_INTERVAL_HOURS, TimeUnit.HOURS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setNextScheduleTimeOverride(now + delayMillis)
            .build()
        workManager.enqueueUniquePeriodicWork(MedicationReminderWorker.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(AirQualityAlertWorker.WORK_NAME)
        workManager.cancelUniqueWork(MedicationReminderWorker.WORK_NAME)
    }

    /** Untuk demo (tombol debug): jalankan kedua worker sekali sekarang, mengabaikan preferensi & ambang. */
    fun runAllNow() {
        val force = workDataOf(AirQualityAlertWorker.KEY_FORCE to true)
        workManager.enqueue(
            listOf(
                OneTimeWorkRequestBuilder<AirQualityAlertWorker>().setInputData(force).build(),
                OneTimeWorkRequestBuilder<MedicationReminderWorker>().setInputData(force).build(),
            ),
        )
    }

    companion object {
        private const val AIR_QUALITY_INTERVAL_HOURS = 12L
        private const val MEDICATION_INTERVAL_HOURS = 24L
        private const val BACKOFF_MINUTES = 30L

        /** Jeda hingga jam:menit berikutnya di zona [zone]: hari ini bila belum lewat, selain itu besok. */
        internal fun millisUntilNext(now: Long, hour: Int, minute: Int, zone: ZoneId): Long {
            val current = Instant.ofEpochMilli(now).atZone(zone)
            val today = current.toLocalDate().atTime(hour, minute).atZone(zone)
            // Bila jam hari ini sudah lewat, pakai besok
            val target = if (today.isAfter(current)) today else current.toLocalDate().plusDays(1).atTime(hour, minute).atZone(zone)
            return Duration.between(current, target).toMillis()
        }
    }
}

package com.udarasa.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.udarasa.app.UdarasaApplication
import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.Pm25Band
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Worker periodik (±12 jam, mengikuti siklus pembaruan CAMS global): memperbarui data udara di koordinat
 * terakhir yang tersimpan (tanpa lokasi latar belakang), lalu memberi notifikasi bila PM2.5 maksimum
 * prakiraan 24 jam ke depan ≥ 37,5 µg/m³ (WHO AQG 2021 IT-3), ditambah "Waktu paling aman: …" bila aman
 * ([bestWindowForAlert]). Dengan [KEY_FORCE] (tombol uji debug) preferensi dan ambang diabaikan agar notifikasi
 * selalu dapat didemokan.
 *
 * Cek polusi tiap 12 jam; notifikasi bila tinggi.
 */
class AirQualityAlertWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as UdarasaApplication).container
        // Mode uji (force) mengabaikan pengaturan dan ambang
        val force = inputData.getBoolean(KEY_FORCE, false)
        val preferences = container.userPreferencesRepository.userPreferences.first()
        // Notifikasi dimatikan: tidak ada pekerjaan
        if (!force && !(preferences.onboardingCompleted && preferences.notificationsEnabled)) return Result.success()

        val latitude = preferences.lastLatitude
        val longitude = preferences.lastLongitude
        if (latitude != null && longitude != null) {
            // Perbarui data udara; gagal = coba lagi (maks 3 kali)
            val refreshed = container.airQualityRepository.refresh(latitude, longitude)
            if (refreshed.isFailure && !force && runAttemptCount < MAX_ATTEMPTS) return Result.retry()
        } else if (!force) {
            return Result.success()
        }

        val forecast = container.airQualityRepository.observeForecast().first()
        // PM2.5 tertinggi dalam 24 jam ke depan
        val maxPm25 = maxForecastPm25(forecast, System.currentTimeMillis()) ?: return Result.success()
        // Kirim notifikasi bila polusi diperkirakan tinggi
        if (force || maxPm25 >= PM25_ALERT_THRESHOLD) {
            val advice = container.getActivityAdviceUseCase().first()
            container.notificationHelper.showAirQualityAlert(maxPm25, bestWindowForAlert(advice), advice.generatedAt)
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "air_quality_alert"
        const val KEY_FORCE = "force"
        private const val MAX_ATTEMPTS = 3
        private val LOOKBACK_MILLIS = TimeUnit.HOURS.toMillis(1)
        private val WINDOW_MILLIS = TimeUnit.HOURS.toMillis(24)

        /** PM2.5 tertinggi dari prakiraan per jam dalam 24 jam ke depan (jam berjalan ikut dihitung); `null` bila tidak ada data. */
        internal fun maxForecastPm25(forecast: List<AirQuality>, now: Long): Double? =
            forecast
                .filter { it.observedAt in (now - LOOKBACK_MILLIS)..(now + WINDOW_MILLIS) }
                .mapNotNull { it.pm25 }
                .maxOrNull()

        /**
         * Jendela untuk baris "Waktu paling aman" di notifikasi: hanya bila PM2.5 maksnya ≤ 37,5 µg/m³ dan status bukan
         * POSTPONE_HEALTH (aplikasi tidak menyarankan waktu olahraga saat kondisi asma sedang perlu perhatian).
         */
        internal fun bestWindowForAlert(advice: ActivityAdvice): ActivityWindow? =
            advice.bestWindow?.takeIf {
                advice.status != ActivityAdviceStatus.POSTPONE_HEALTH && Pm25Band.fromPm25(it.maxPm25) <= Pm25Band.SEDANG
            }
    }
}

package com.udarasa.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.udarasa.app.MainActivity
import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.PM25_ALERT_THRESHOLD
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.ui.components.ActivityWindowFormatter
import java.time.ZoneId

/**
 * Membuat channel dan menampilkan notifikasi peringatan polusi & pengingat obat.
 * Setiap notifikasi diperiksa izinnya dulu (POST_NOTIFICATIONS di API 33+) sehingga worker
 * tidak pernah crash bila pengguna menolak notifikasi; tap notifikasi membuka Beranda.
 *
 * Pembuat dan penampil notifikasi.
 */
class NotificationHelper(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)

    /** Aman dipanggil berulang; channel yang sudah ada tidak diubah oleh sistem. */
    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_AIR_QUALITY,
                    context.getString(R.string.notification_channel_air_quality),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = context.getString(R.string.notification_channel_air_quality_description) },
                NotificationChannel(
                    CHANNEL_MEDICATION,
                    context.getString(R.string.notification_channel_medication),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { description = context.getString(R.string.notification_channel_medication_description) },
            ),
        )
    }

    fun canPostNotifications(): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionGranted && notificationManager.areNotificationsEnabled()
    }

    /**
     * Teks tanpa angka. Di bawah ambang hanya terjadi lewat tombol uji debug; teksnya lalu
     * menyatakan polusi masih aman. [bestWindow] (sudah disaring worker) ditambahkan sebagai "Waktu paling aman: …"
     * hanya pada peringatan polusi tinggi.
     */
    fun showAirQualityAlert(maxPm25: Double, bestWindow: ActivityWindow? = null, now: Long = System.currentTimeMillis()) {
        val content = airQualityAlertText(maxPm25, bestWindow, now)
        val bestWindowText = content.bestWindowRange?.let { range ->
            val time = if (content.bestWindowTomorrow) context.getString(R.string.activity_range_tomorrow, range) else range
            context.getString(R.string.notification_air_quality_best_window, time)
        }
        notify(
            id = NOTIFICATION_ID_AIR_QUALITY,
            channelId = CHANNEL_AIR_QUALITY,
            title = context.getString(content.titleRes),
            text = listOfNotNull(context.getString(content.bodyRes), bestWindowText).joinToString(" "),
        )
    }

    fun showMedicationReminder() {
        notify(
            id = NOTIFICATION_ID_MEDICATION,
            channelId = CHANNEL_MEDICATION,
            title = context.getString(R.string.notification_medication_title),
            text = context.getString(R.string.notification_medication_body),
        )
    }

    private fun notify(id: Int, channelId: String, title: String, text: String) {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.udarasa_primary))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openDashboardIntent())
            .setAutoCancel(true)
            .setCategory(
                if (channelId == CHANNEL_MEDICATION) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_RECOMMENDATION,
            )
            .build()
        try {
            notificationManager.notify(id, notification)
        } catch (e: SecurityException) {
            // Izin dicabut tepat di antara pemeriksaan dan notify: abaikan, notifikasi bersifat opsional.
        }
    }

    /** Task dibuat ulang sehingga NavHost mulai dari start destination, yaitu Beranda setelah onboarding. */
    private fun openDashboardIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_DASHBOARD,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_AIR_QUALITY = "air_quality_alerts"
        const val CHANNEL_MEDICATION = "medication_reminders"
        const val NOTIFICATION_ID_AIR_QUALITY = 1001
        const val NOTIFICATION_ID_MEDICATION = 1002
        private const val REQUEST_CODE_OPEN_DASHBOARD = 0

        /**
         * Isi notifikasi polusi tanpa Context (bisa dites): PM2.5 maks ≥ ambang → "Polusi diperkirakan tinggi" +
         * rentang "Waktu paling aman" bila ada; di bawah ambang → "Perkiraan polusi hari ini", tanpa rentang.
         */
        internal fun airQualityAlertText(
            maxPm25: Double,
            bestWindow: ActivityWindow?,
            now: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): AirQualityAlertText {
            val unhealthy = maxPm25 >= PM25_ALERT_THRESHOLD
            val window = bestWindow?.takeIf { unhealthy }
            return AirQualityAlertText(
                titleRes = if (unhealthy) R.string.notification_air_quality_title else R.string.notification_air_quality_ok_title,
                bodyRes = if (unhealthy) R.string.notification_air_quality_body else R.string.notification_air_quality_ok_body,
                bestWindowRange = window?.let { ActivityWindowFormatter.timeRange(it, zoneId) },
                bestWindowTomorrow = window != null && ActivityWindowFormatter.dayOffset(window, now, zoneId) == 1,
            )
        }
    }
}

/**
 * Pilihan teks notifikasi polusi: id judul & isi, plus rentang waktu paling aman (`null` = baris tidak
 * ditambahkan).
 *
 * Pilihan teks notifikasi polusi.
 */
internal data class AirQualityAlertText(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    val bestWindowRange: String?,
    val bestWindowTomorrow: Boolean,
)

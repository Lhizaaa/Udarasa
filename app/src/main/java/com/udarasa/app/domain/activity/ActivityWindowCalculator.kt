package com.udarasa.app.domain.activity

import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.HourlyPm25
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Mencari jendela aktivitas luar terbaik (dan yang perlu dihindari) dengan jendela geser atas prakiraan PM2.5 per jam,
 * lalu menentukan status dengan penilaian risiko terakhir. Fungsi murni tanpa Android, sehingga deterministik dan
 * bisa diuji; jam lokal dihitung dengan [zoneId] dan hanya jam di `[dayStartHour, dayEndHour)` yang dipertimbangkan.
 *
 * Mencari jam paling bersih untuk keluar rumah.
 */
class ActivityWindowCalculator(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val dayStartHour: Int = 6,
    private val dayEndHour: Int = 20,
) {

    fun calculate(
        forecast: List<AirQuality>,
        now: Long,
        durationHours: Int = 2,
        latestAssessment: RiskAssessment? = null,
    ): ActivityAdvice {
        require(durationHours >= 1) { "durationHours minimal 1, didapat $durationHours" }

        // Ambil jam prakiraan yang relevan, lalu bentuk jendela berurutan
        val hours = candidateHours(forecast, now)
        val windows = hours.windowed(durationHours).mapNotNull(::toWindow)

        // Terbaik: PM2.5 maksimum paling rendah
        val bestWindow = windows.minWithOrNull(
            compareBy<ActivityWindow> { it.maxPm25 }.thenBy { it.meanPm25 }.thenBy { it.startAt },
        )
        // Dihindari: tingkat Buruk ke atas, yang paling parah
        val avoidWindow = windows
            .filter { Pm25Band.fromPm25(it.maxPm25) >= Pm25Band.BURUK }
            .minWithOrNull(
                compareByDescending<ActivityWindow> { it.maxPm25 }.thenByDescending { it.meanPm25 }.thenBy { it.startAt },
            )

        return ActivityAdvice(
            status = bestWindow?.let { status(it, latestAssessment) } ?: ActivityAdviceStatus.NO_DATA,
            bestWindow = bestWindow,
            avoidWindow = avoidWindow,
            durationHours = durationHours,
            hours = hours,
            basedOnRiskLevel = latestAssessment?.riskLevel,
            generatedAt = now,
        )
    }

    /** Titik prakiraan dari awal jam berjalan s.d. <24 jam ke depan pada jam siang; `observedAt` ganda → yang terakhir. */
    private fun candidateHours(forecast: List<AirQuality>, now: Long): List<HourlyPm25> {
        val currentHourStart = Instant.ofEpochMilli(now).atZone(zoneId).truncatedTo(ChronoUnit.HOURS)
            .toInstant().toEpochMilli()
        // Hanya 24 jam ke depan dan jam siang (06-20)
        val horizon = now + HORIZON_MILLIS
        return forecast
            .filter { point ->
                point.isForecast &&
                    point.observedAt >= currentHourStart &&
                    point.observedAt < horizon &&
                    localHour(point.observedAt) in dayStartHour until dayEndHour
            }
            .associateBy { it.observedAt }
            .values
            .sortedBy { it.observedAt }
            .map { HourlyPm25(time = it.observedAt, pm25 = it.pm25) }
    }

    /** Rangkaian titik berurutan tepat 1 jam, pada hari yang sama, tanpa PM2.5 null → jendela; selain itu `null`. */
    private fun toWindow(points: List<HourlyPm25>): ActivityWindow? {
        // Sah bila jamnya berurutan, satu hari, dan tanpa data kosong
        val values = points.mapNotNull { it.pm25 }
        if (values.size != points.size) return null
        val isHourly = points.zipWithNext().all { (a, b) -> b.time - a.time == HOUR_MILLIS }
        val sameDay = points.map { localDate(it.time) }.distinct().size == 1
        if (!isHourly || !sameDay) return null
        val startAt = points.first().time
        return ActivityWindow(
            startAt = startAt,
            endAt = startAt + points.size * HOUR_MILLIS,
            maxPm25 = values.max(),
            meanPm25 = values.average(),
        )
    }

    private fun status(best: ActivityWindow, assessment: RiskAssessment?): ActivityAdviceStatus {
        val riskLevel = assessment?.riskLevel
        val zone = assessment?.actionZone
        val band = Pm25Band.fromPm25(best.maxPm25)
        return when {
            // Kondisi asma lebih penting daripada kondisi udara
            riskLevel == RiskLevel.TINGGI || zone == ActionZone.MERAH -> ActivityAdviceStatus.POSTPONE_HEALTH
            // Udara buruk: sebaiknya di dalam ruangan
            band >= Pm25Band.BURUK -> ActivityAdviceStatus.STAY_INDOOR
            band >= Pm25Band.SEDANG || riskLevel == RiskLevel.MENENGAH || zone == ActionZone.KUNING ->
                ActivityAdviceStatus.CAUTION
            else -> ActivityAdviceStatus.RECOMMENDED
        }
    }

    private fun localHour(epochMillis: Long): Int = Instant.ofEpochMilli(epochMillis).atZone(zoneId).hour

    private fun localDate(epochMillis: Long): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    private companion object {
        const val HOUR_MILLIS = 60 * 60 * 1000L
        const val HORIZON_MILLIS = 24 * HOUR_MILLIS
    }
}

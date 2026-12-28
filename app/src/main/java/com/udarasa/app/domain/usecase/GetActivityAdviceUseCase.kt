package com.udarasa.app.domain.usecase

import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.model.ActivityAdvice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Menggabungkan prakiraan PM2.5 di cache dengan penilaian risiko terakhir menjadi [ActivityAdvice].
 * Penilaian yang lebih tua dari 24 jam diabaikan karena kondisi asma sudah bisa berubah;
 * Flow menghitung ulang setiap kali prakiraan atau penilaian berubah, dan tetap jalan offline.
 *
 * Gabungkan prakiraan dan hasil cek jadi saran keluar rumah.
 */
class GetActivityAdviceUseCase(
    private val airQualityRepository: AirQualityRepository,
    private val asthmaRepository: AsthmaRepository,
    private val calculator: ActivityWindowCalculator,
    private val nowProvider: () -> Long = System::currentTimeMillis,
) {

    operator fun invoke(durationHours: Int = 2): Flow<ActivityAdvice> =
        // Hitung ulang saran setiap prakiraan atau hasil cek berubah
        combine(
            airQualityRepository.observeForecast(),
            asthmaRepository.observeLatestAssessment(),
        ) { forecast, latestAssessment ->
            val now = nowProvider()
            // Hasil cek lebih dari 24 jam dianggap kedaluwarsa
            val recentAssessment = latestAssessment?.takeIf { now - it.assessedAt <= ASSESSMENT_MAX_AGE_MILLIS }
            calculator.calculate(forecast, now, durationHours, recentAssessment)
        }

    private companion object {
        const val ASSESSMENT_MAX_AGE_MILLIS = 24 * 60 * 60 * 1000L
    }
}

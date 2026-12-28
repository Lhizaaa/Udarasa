package com.udarasa.app.ui.symptom

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.udarasa.app.R
import com.udarasa.app.data.preferences.UserPreferencesRepository
import com.udarasa.app.data.repository.AirQualityRepository
import com.udarasa.app.data.repository.AsthmaRepository
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.GinaQuestion
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.SymptomCheck
import com.udarasa.app.domain.usecase.AssessRiskUseCase
import com.udarasa.app.util.DAY_MILLIS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Jawaban yang sedang diisi. */
data class SymptomCheckUiState(
    val answers: Map<GinaQuestion, Boolean> = GinaQuestion.entries.associateWith { false },
    val isSubmitting: Boolean = false,
    val savedAssessmentId: Long? = null,
    @StringRes val errorRes: Int? = null,
) {
    val score: Int get() = answers.count { it.value }
    val controlLevel: AsthmaControlLevel get() = AsthmaControlLevel.fromScore(score)
}

/**
 * Cek kontrol asma GINA (4 pertanyaan). [submit] menyimpan cek gejala, menggabungkannya dengan PEF ≤ 24 jam
 * dan PM2.5 terbaru, menilai risiko, lalu menyimpan asesmen beserta ketiga relasinya.
 *
 * Alur cek gejala: simpan, hitung, simpan hasil.
 */
class SymptomCheckViewModel(
    private val asthmaRepository: AsthmaRepository,
    private val airQualityRepository: AirQualityRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val assessRiskUseCase: AssessRiskUseCase,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SymptomCheckUiState())
    val uiState: StateFlow<SymptomCheckUiState> = _uiState.asStateFlow()

    fun onAnswerChange(question: GinaQuestion, value: Boolean) {
        // Simpan jawaban baru dan hapus pesan galat
        _uiState.update { it.copy(answers = it.answers + (question to value), errorRes = null) }
    }

    fun submit() {
        val state = _uiState.value
        // Cegah kirim ganda
        if (state.isSubmitting || state.savedAssessmentId != null) return
        _uiState.update { it.copy(isSubmitting = true, errorRes = null) }
        viewModelScope.launch {
            try {
                val now = clock()
                // 1. Susun dan simpan jawaban cek gejala
                val check = SymptomCheck(
                    checkedAt = now,
                    daytimeSymptoms = state.answers[GinaQuestion.DAYTIME_SYMPTOMS] == true,
                    nightWaking = state.answers[GinaQuestion.NIGHT_WAKING] == true,
                    relieverNeed = state.answers[GinaQuestion.RELIEVER_NEED] == true,
                    activityLimitation = state.answers[GinaQuestion.ACTIVITY_LIMITATION] == true,
                )
                val symptomCheckId = asthmaRepository.saveSymptomCheck(check)
                // 2. Ambil tiupan napas 24 jam terakhir dan angka terbaik
                val peakFlow = asthmaRepository.getLatestPeakFlowSince(now - DAY_MILLIS)
                val personalBest = userPreferencesRepository.userPreferences.first().personalBestPef
                // 3. Segarkan data udara, lalu ambil yang terbaru
                refreshAirQualityIfPossible()
                val airQuality = airQualityRepository.getLatestCached()
                // 4. Hitung risiko
                val assessment = assessRiskUseCase(
                    RiskInput(
                        controlScore = check.controlScore,
                        pefPercent = peakFlow?.percentOfBest(personalBest),
                        pm25 = airQuality?.pm25,
                    ),
                ).copy(assessedAt = now)
                // 5. Simpan hasil; layar lalu pindah ke Hasil
                val assessmentId = asthmaRepository.saveAssessment(
                    assessment = assessment,
                    symptomCheckId = symptomCheckId,
                    peakFlowId = peakFlow?.id,
                    airQualityId = airQuality?.id,
                )
                _uiState.update { it.copy(isSubmitting = false, savedAssessmentId = assessmentId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, errorRes = R.string.error_save_failed) }
            }
        }
    }

    /**
     * %PEF terhadap angka terbaik saat ini. Tanpa angka terbaik (belum tahu / sedang mencari) hasilnya `null`
     * sehingga [AssessRiskUseCase] menilai dari gejala dan polusi saja.
     */
    private fun PeakFlowReading.percentOfBest(personalBest: Int?): Double? =
        personalBest?.takeIf { it > 0 }?.let { valueLpm * 100.0 / it }

    private suspend fun refreshAirQualityIfPossible() {
        val preferences = userPreferencesRepository.userPreferences.first()
        val latitude = preferences.lastLatitude ?: return
        val longitude = preferences.lastLongitude ?: return
        airQualityRepository.refresh(latitude, longitude)
    }
}

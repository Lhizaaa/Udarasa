package com.udarasa.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.domain.model.RiskLevel

/**
 * Baris hasil penilaian risiko. Cek gejala adalah sumber wajib (CASCADE: ikut terhapus),
 * sedangkan PEF & snapshot udara opsional (SET_NULL: asesmen tetap ada bila sumbernya dibersihkan).
 * [riskScore] kolom lama (skor versi sebelumnya); tidak dipakai lagi, tetapi dipertahankan supaya struktur tabel
 * tidak berubah dan riwayat pengguna tidak terhapus.
 * [aiExplanation] menyimpan penjelasan AI agar tidak meminta ulang (hemat kuota, tetap tampil offline).
 *
 * Satu baris tabel hasil penilaian.
 */
@Entity(
    tableName = "risk_assessments",
    foreignKeys = [
        ForeignKey(
            entity = SymptomCheckEntity::class,
            parentColumns = ["id"],
            childColumns = ["symptomCheckId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PeakFlowEntity::class,
            parentColumns = ["id"],
            childColumns = ["peakFlowId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = AirQualityEntity::class,
            parentColumns = ["id"],
            childColumns = ["airQualityId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("symptomCheckId"), Index("peakFlowId"), Index("airQualityId")],
)
data class RiskAssessmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assessedAt: Long,
    val symptomCheckId: Long,
    val peakFlowId: Long?,
    val airQualityId: Long?,
    val controlScore: Int,
    val pefPercent: Double?,
    val pm25: Double?,
    val riskScore: Double? = null,
    val riskLevel: RiskLevel,
    val actionZone: ActionZone?,
    val method: String,
    val firedRules: List<String>,
    val recommendations: List<String>,
    val aiExplanation: String? = null,
)

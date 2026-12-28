package com.udarasa.app.data.mapper

import com.udarasa.app.data.local.entity.AirQualityEntity
import com.udarasa.app.data.local.entity.ChatMessageEntity
import com.udarasa.app.data.local.entity.MedicationLogEntity
import com.udarasa.app.data.local.entity.PeakFlowEntity
import com.udarasa.app.data.local.entity.RiskAssessmentEntity
import com.udarasa.app.data.local.entity.SymptomCheckEntity
import com.udarasa.app.data.remote.dto.AirQualityResponseDto
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.PeakFlowReading
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.SymptomCheck
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.roundToInt

// ---- Cek gejala ----

fun SymptomCheckEntity.toDomain(): SymptomCheck = SymptomCheck(
    id = id,
    checkedAt = checkedAt,
    daytimeSymptoms = daytimeSymptoms,
    nightWaking = nightWaking,
    relieverNeed = relieverNeed,
    activityLimitation = activityLimitation,
)

fun SymptomCheck.toEntity(): SymptomCheckEntity = SymptomCheckEntity(
    id = id,
    checkedAt = checkedAt,
    daytimeSymptoms = daytimeSymptoms,
    nightWaking = nightWaking,
    relieverNeed = relieverNeed,
    activityLimitation = activityLimitation,
    controlScore = controlScore,
)

// ---- PEF ----

fun PeakFlowEntity.toDomain(): PeakFlowReading = PeakFlowReading(
    id = id,
    measuredAt = measuredAt,
    valueLpm = valueLpm,
    personalBestLpm = personalBestLpm,
)

fun PeakFlowReading.toEntity(): PeakFlowEntity = PeakFlowEntity(
    id = id,
    measuredAt = measuredAt,
    valueLpm = valueLpm,
    personalBestLpm = personalBestLpm,
    percentOfBest = percentOfBest,
)

// ---- Obat ----

fun MedicationLogEntity.toDomain(): MedicationLog = MedicationLog(
    id = id,
    takenAt = takenAt,
    type = type,
    puffs = puffs,
    note = note,
)

fun MedicationLog.toEntity(): MedicationLogEntity = MedicationLogEntity(
    id = id,
    takenAt = takenAt,
    type = type,
    puffs = puffs,
    note = note,
)

// ---- Kualitas udara ----

fun AirQualityEntity.toDomain(): AirQuality = AirQuality(
    id = id,
    latitude = latitude,
    longitude = longitude,
    observedAt = observedAt,
    pm25 = pm25,
    pm10 = pm10,
    usAqi = usAqi,
    isForecast = isForecast,
    source = source,
    usAqiPm25 = usAqiPm25,
)

/** `fetchedAt` hanya ada di lapisan data (kapan cache diambil), sehingga diberikan pemanggil. */
fun AirQuality.toEntity(fetchedAt: Long): AirQualityEntity = AirQualityEntity(
    id = id,
    latitude = latitude,
    longitude = longitude,
    observedAt = observedAt,
    fetchedAt = fetchedAt,
    pm25 = pm25,
    pm10 = pm10,
    usAqi = usAqi,
    usAqiPm25 = usAqiPm25,
    isForecast = isForecast,
    source = source,
)

/** Atribusi sumber data (CC BY 4.0) yang disimpan di setiap snapshot. */
const val OPEN_METEO_SOURCE = "CAMS via Open-Meteo"

/**
 * Respons Open-Meteo → baris cache: kondisi kini (`isForecast = false`) lebih dulu, lalu prakiraan per jam.
 * Waktu lokal dikonversi dengan `utc_offset_seconds`; jam yang seluruh nilainya null (di luar horizon CAMS) dilewati.
 * Respons tanpa koordinat dianggap tidak valid → list kosong.
 */
fun AirQualityResponseDto.toEntities(fetchedAt: Long): List<AirQualityEntity> {
    val lat = latitude ?: return emptyList()
    val lon = longitude ?: return emptyList()
    // Waktu API berupa jam lokal; ubah ke epoch dengan offset UTC
    val offset = ZoneOffset.ofTotalSeconds(utcOffsetSeconds)
    fun epochMillis(localTime: String): Long = LocalDateTime.parse(localTime).toInstant(offset).toEpochMilli()

    val currentEntity = current?.let { dto ->
        AirQualityEntity(
            latitude = lat,
            longitude = lon,
            observedAt = epochMillis(dto.time),
            fetchedAt = fetchedAt,
            pm25 = dto.pm25,
            pm10 = dto.pm10,
            usAqi = dto.usAqi?.roundToInt(),
            usAqiPm25 = dto.usAqiPm25?.roundToInt(),
            isForecast = false,
            source = OPEN_METEO_SOURCE,
        )
    }

    val forecastEntities = hourly?.let { dto ->
        dto.time.indices.mapNotNull { i ->
            val pm25 = dto.pm25.getOrNull(i)
            val pm10 = dto.pm10.getOrNull(i)
            val usAqi = dto.usAqi.getOrNull(i)
            val usAqiPm25 = dto.usAqiPm25.getOrNull(i)
            // Lewati jam tanpa data sama sekali (di luar jangkauan prakiraan)
            if (pm25 == null && pm10 == null && usAqi == null && usAqiPm25 == null) {
                null
            } else {
                AirQualityEntity(
                    latitude = lat,
                    longitude = lon,
                    observedAt = epochMillis(dto.time[i]),
                    fetchedAt = fetchedAt,
                    pm25 = pm25,
                    pm10 = pm10,
                    usAqi = usAqi?.roundToInt(),
                    usAqiPm25 = usAqiPm25?.roundToInt(),
                    isForecast = true,
                    source = OPEN_METEO_SOURCE,
                )
            }
        }
    }.orEmpty()

    // Kondisi kini dulu, lalu prakiraan per jam
    return listOfNotNull(currentEntity) + forecastEntities
}

// ---- Asesmen risiko ----

fun RiskAssessmentEntity.toDomain(): RiskAssessment = RiskAssessment(
    id = id,
    assessedAt = assessedAt,
    controlScore = controlScore,
    controlLevel = AsthmaControlLevel.fromScore(controlScore),
    pefPercent = pefPercent,
    pm25 = pm25,
    riskLevel = riskLevel,
    actionZone = actionZone,
    method = method,
    firedRules = firedRules,
    recommendations = recommendations,
)

fun RiskAssessment.toEntity(symptomCheckId: Long, peakFlowId: Long?, airQualityId: Long?): RiskAssessmentEntity =
    RiskAssessmentEntity(
        id = id,
        assessedAt = assessedAt,
        symptomCheckId = symptomCheckId,
        peakFlowId = peakFlowId,
        airQualityId = airQualityId,
        controlScore = controlScore,
        pefPercent = pefPercent,
        pm25 = pm25,
        riskLevel = riskLevel,
        actionZone = actionZone,
        method = method,
        firedRules = firedRules,
        recommendations = recommendations,
    )

// ---- Pesan asisten ----

fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    role = role,
    text = text,
    createdAt = createdAt,
    assessmentId = assessmentId,
    isSafetyNotice = isSafetyNotice,
)

fun ChatMessage.toEntity(): ChatMessageEntity = ChatMessageEntity(
    id = id,
    role = role,
    text = text,
    createdAt = createdAt,
    assessmentId = assessmentId,
    isSafetyNotice = isSafetyNotice,
)

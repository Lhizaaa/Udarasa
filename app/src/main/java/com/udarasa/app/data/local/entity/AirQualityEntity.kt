package com.udarasa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Satu baris tabel data udara. */
@Entity(tableName = "air_quality_snapshots")
data class AirQualityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val observedAt: Long,
    val fetchedAt: Long,
    val pm25: Double?,
    val pm10: Double?,
    val usAqi: Int?,
    val usAqiPm25: Int?,
    val isForecast: Boolean,
    val source: String,
)

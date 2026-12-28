package com.udarasa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Satu baris tabel tiupan napas. */
@Entity(tableName = "peak_flow_readings")
data class PeakFlowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measuredAt: Long,
    val valueLpm: Int,
    val personalBestLpm: Int,
    val percentOfBest: Double,
)

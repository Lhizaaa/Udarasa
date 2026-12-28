package com.udarasa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.udarasa.app.domain.model.MedicationType

/** Satu baris tabel catatan obat. */
@Entity(tableName = "medication_logs")
data class MedicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val takenAt: Long,
    val type: MedicationType,
    val puffs: Int,
    val note: String?,
)

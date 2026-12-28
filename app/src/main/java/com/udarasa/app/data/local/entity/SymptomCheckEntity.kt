package com.udarasa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Satu baris tabel cek gejala. */
@Entity(tableName = "symptom_checks")
data class SymptomCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val checkedAt: Long,
    val daytimeSymptoms: Boolean,
    val nightWaking: Boolean,
    val relieverNeed: Boolean,
    val activityLimitation: Boolean,
    val controlScore: Int,
)

package com.udarasa.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.udarasa.app.data.local.dao.AirQualityDao
import com.udarasa.app.data.local.dao.MedicationLogDao
import com.udarasa.app.data.local.dao.PeakFlowDao
import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.local.dao.SymptomCheckDao
import com.udarasa.app.data.local.entity.AirQualityEntity
import com.udarasa.app.data.local.entity.MedicationLogEntity
import com.udarasa.app.data.local.entity.PeakFlowEntity
import com.udarasa.app.data.local.entity.RiskAssessmentEntity
import com.udarasa.app.data.local.entity.SymptomCheckEntity

/**
 * Database lokal Udarasa (sumber kebenaran offline-first). Satu instance per proses
 * karena membuka Room mahal dan beberapa instance dapat membaca data yang tidak sinkron.
 */
@Database(
    entities = [
        SymptomCheckEntity::class,
        PeakFlowEntity::class,
        MedicationLogEntity::class,
        AirQualityEntity::class,
        RiskAssessmentEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class UdarasaDatabase : RoomDatabase() {
    abstract fun symptomCheckDao(): SymptomCheckDao
    abstract fun peakFlowDao(): PeakFlowDao
    abstract fun medicationLogDao(): MedicationLogDao
    abstract fun airQualityDao(): AirQualityDao
    abstract fun riskAssessmentDao(): RiskAssessmentDao

    companion object {
        private const val DATABASE_NAME = "udarasa.db"

        @Volatile
        private var instance: UdarasaDatabase? = null

        fun getDatabase(context: Context): UdarasaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, UdarasaDatabase::class.java, DATABASE_NAME)
                    .build()
                    .also { instance = it }
            }
    }
}

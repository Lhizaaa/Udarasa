package com.udarasa.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.udarasa.app.data.local.dao.AirQualityDao
import com.udarasa.app.data.local.dao.ChatMessageDao
import com.udarasa.app.data.local.dao.MedicationLogDao
import com.udarasa.app.data.local.dao.PeakFlowDao
import com.udarasa.app.data.local.dao.RiskAssessmentDao
import com.udarasa.app.data.local.dao.SymptomCheckDao
import com.udarasa.app.data.local.entity.AirQualityEntity
import com.udarasa.app.data.local.entity.ChatMessageEntity
import com.udarasa.app.data.local.entity.MedicationLogEntity
import com.udarasa.app.data.local.entity.PeakFlowEntity
import com.udarasa.app.data.local.entity.RiskAssessmentEntity
import com.udarasa.app.data.local.entity.SymptomCheckEntity

/**
 * v1 → v2: kolom `usAqiPm25` (sub-indeks US AQI PM2.5) ditambahkan ke cache udara. Kolom nullable,
 * sehingga riwayat asesmen/PEF/obat tetap utuh; nilainya terisi pada refresh berikutnya.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE air_quality_snapshots ADD COLUMN usAqiPm25 INTEGER")
    }
}

/**
 * Database lokal Udarasa (sumber kebenaran offline-first). Satu instance per proses
 * karena membuka Room mahal dan beberapa instance dapat membaca data yang tidak sinkron.
 * v3 (asisten AI: `chat_messages` + `risk_assessments.aiExplanation`) sengaja tanpa migrasi 2→3 karena aplikasi
 * belum rilis: `fallbackToDestructiveMigration` menghapus data lama sekali saat pembaruan.
 *
 * Database lokal (6 tabel); jalan tanpa internet.
 */
@Database(
    entities = [
        SymptomCheckEntity::class,
        PeakFlowEntity::class,
        MedicationLogEntity::class,
        AirQualityEntity::class,
        RiskAssessmentEntity::class,
        ChatMessageEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class UdarasaDatabase : RoomDatabase() {
    abstract fun symptomCheckDao(): SymptomCheckDao
    abstract fun peakFlowDao(): PeakFlowDao
    abstract fun medicationLogDao(): MedicationLogDao
    abstract fun airQualityDao(): AirQualityDao
    abstract fun riskAssessmentDao(): RiskAssessmentDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        private const val DATABASE_NAME = "udarasa.db"

        @Volatile
        private var instance: UdarasaDatabase? = null

        fun getDatabase(context: Context): UdarasaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, UdarasaDatabase::class.java, DATABASE_NAME)
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}

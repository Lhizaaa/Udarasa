package com.udarasa.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.udarasa.app.domain.model.ChatRole

/**
 * Pesan asisten "Tanya Udarasa". Penilaian yang dibahas bersifat opsional (SET_NULL): percakapan tetap ada
 * walau penilaiannya dihapus dari Riwayat.
 *
 * Satu baris tabel chat asisten.
 */
@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = RiskAssessmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["assessmentId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("assessmentId")],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: ChatRole,
    val text: String,
    val createdAt: Long,
    val assessmentId: Long?,
    val isSafetyNotice: Boolean,
)

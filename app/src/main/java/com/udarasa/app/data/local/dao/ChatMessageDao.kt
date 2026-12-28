package com.udarasa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.udarasa.app.data.local.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

/** Perintah baca/tulis tabel chat asisten. */
@Dao
interface ChatMessageDao {
    @Insert
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query(
        "SELECT * FROM (SELECT * FROM chat_messages ORDER BY createdAt DESC, id DESC LIMIT :limit) " +
            "ORDER BY createdAt ASC, id ASC",
    )
    fun observeRecent(limit: Int): Flow<List<ChatMessageEntity>>

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}

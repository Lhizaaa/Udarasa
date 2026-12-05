package com.udarasa.app.testutil

import com.udarasa.app.data.local.dao.ChatMessageDao
import com.udarasa.app.data.local.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** [ChatMessageDao] di memori dengan urutan sama seperti query Room (createdAt, id). */
class InMemoryChatMessageDao : ChatMessageDao {
    private val rows = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    private var nextId = 1L

    override suspend fun insert(entity: ChatMessageEntity): Long {
        val id = nextId++
        rows.update { it + entity.copy(id = id) }
        return id
    }

    override fun observeAll(): Flow<List<ChatMessageEntity>> =
        rows.map { list -> list.sortedWith(compareBy({ it.createdAt }, { it.id })) }

    override fun observeRecent(limit: Int): Flow<List<ChatMessageEntity>> = observeAll().map { it.takeLast(limit) }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}

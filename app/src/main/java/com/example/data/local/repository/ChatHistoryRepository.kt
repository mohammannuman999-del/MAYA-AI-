package com.example.data.local.repository

import com.example.data.local.db.ChatDao
import com.example.data.local.db.ChatMessageEntity
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageRole
import com.example.security.SensitiveDataFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatHistoryRepository(
    private val chatDao: ChatDao,
) {
    val messages: Flow<List<ChatMessage>> = chatDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun addMessage(
        role: MessageRole,
        content: String,
        isError: Boolean = false,
        actionSummary: String? = null,
        modelUsed: String? = null,
    ): Long {
        val sanitized = SensitiveDataFilter.redactSensitiveSecrets(content)
        return chatDao.insert(
            ChatMessageEntity(
                role = role.name,
                content = sanitized,
                timestamp = System.currentTimeMillis(),
                isError = isError,
                actionSummary = actionSummary,
                modelUsed = modelUsed,
            )
        )
    }

    suspend fun getRecentHistory(limit: Int = 16): List<ChatMessage> {
        return chatDao.getRecentDescending(limit)
            .asReversed()
            .map { it.toDomain() }
    }

    suspend fun clearHistory() {
        chatDao.clearAll()
    }

    private fun ChatMessageEntity.toDomain(): ChatMessage {
        val parsedRole = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.ASSISTANT)
        return ChatMessage(
            id = id,
            role = parsedRole,
            content = content,
            timestamp = timestamp,
            isError = isError,
            actionSummary = actionSummary,
            modelUsed = modelUsed,
        )
    }
}

package com.example.data.local.repository

import com.example.data.local.db.MemoryDao
import com.example.data.local.db.MemoryEntity
import com.example.domain.model.MemoryCategory
import com.example.domain.model.MemoryItem
import com.example.security.SensitiveDataFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MemoryRepository(
    private val memoryDao: MemoryDao,
) {
    val memories: Flow<List<MemoryItem>> = memoryDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureDefaultOwnerMemories() {
        if (memoryDao.count() == 0) {
            val now = System.currentTimeMillis()
            memoryDao.insert(
                MemoryEntity(
                    category = MemoryCategory.PROFILE.name,
                    title = "Owner Identity",
                    content = "Owner is Numan. Always address him respectfully and warmly as 'Numan boss'.",
                    importance = 5,
                    isUserApproved = true,
                    createdAt = now,
                    updatedAt = now,
                )
            )
            memoryDao.insert(
                MemoryEntity(
                    category = MemoryCategory.PREFERENCE.name,
                    title = "Language Preference",
                    content = "Primary language is natural Bengali (Bangla); secondary is English and Banglish.",
                    importance = 5,
                    isUserApproved = true,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        }
    }

    suspend fun saveMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        importance: Int = 3,
        isUserApproved: Boolean = true,
    ): Result<Long> {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isBlank() || cleanContent.isBlank()) {
            return Result.failure(IllegalArgumentException("Memory title and content cannot be empty."))
        }
        if (SensitiveDataFilter.containsSensitiveSecret(cleanTitle) ||
            SensitiveDataFilter.containsSensitiveSecret(cleanContent)
        ) {
            return Result.failure(
                SecurityException("Sensitive secrets (passwords, OTPs, API keys, banking PINs) cannot be saved in memory.")
            )
        }

        // Prevent duplicate near-identical facts
        val existing = memoryDao.getAllSnapshot()
        val duplicate = existing.firstOrNull {
            it.title.equals(cleanTitle, ignoreCase = true) ||
                it.content.equals(cleanContent, ignoreCase = true)
        }
        val now = System.currentTimeMillis()
        if (duplicate != null) {
            val updated = duplicate.copy(
                category = category.name,
                title = cleanTitle,
                content = cleanContent,
                importance = importance.coerceIn(1, 5),
                isUserApproved = isUserApproved,
                updatedAt = now,
            )
            memoryDao.update(updated)
            return Result.success(duplicate.id)
        }

        val id = memoryDao.insert(
            MemoryEntity(
                category = category.name,
                title = cleanTitle,
                content = cleanContent,
                importance = importance.coerceIn(1, 5),
                isUserApproved = isUserApproved,
                createdAt = now,
                updatedAt = now,
            )
        )
        return Result.success(id)
    }

    suspend fun updateMemory(item: MemoryItem): Result<Unit> {
        if (item.title.isBlank() || item.content.isBlank()) {
            return Result.failure(IllegalArgumentException("Memory title and content cannot be empty."))
        }
        if (SensitiveDataFilter.containsSensitiveSecret(item.title) ||
            SensitiveDataFilter.containsSensitiveSecret(item.content)
        ) {
            return Result.failure(
                SecurityException("Sensitive secrets cannot be saved in memory.")
            )
        }
        memoryDao.update(
            MemoryEntity(
                id = item.id,
                category = item.category.name,
                title = item.title.trim(),
                content = item.content.trim(),
                importance = item.importance.coerceIn(1, 5),
                isUserApproved = item.isUserApproved,
                createdAt = item.createdAt,
                updatedAt = System.currentTimeMillis(),
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteMemory(id: Long) {
        memoryDao.deleteById(id)
    }

    suspend fun clearAllMemories() {
        memoryDao.clearAll()
    }

    suspend fun findRelevantMemories(query: String, limit: Int = 8): List<MemoryItem> {
        val all = memoryDao.getAllSnapshot().map { it.toDomain() }
        if (all.isEmpty()) return emptyList()

        val tokens = query.lowercase()
            .split(Regex("""[\s,.;:!?।/\\()\[\]{}"']+"""))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .toSet()

        return all.sortedByDescending { item ->
            var score = item.importance * 2
            if (item.category == MemoryCategory.PROFILE || item.category == MemoryCategory.PREFERENCE) {
                score += 4
            }
            val haystack = "${item.title} ${item.content}".lowercase()
            tokens.forEach { token ->
                if (haystack.contains(token)) {
                    score += 5
                }
            }
            score
        }.take(limit)
    }

    private fun MemoryEntity.toDomain(): MemoryItem {
        val cat = runCatching { MemoryCategory.valueOf(category) }.getOrDefault(MemoryCategory.FACT)
        return MemoryItem(
            id = id,
            category = cat,
            title = title,
            content = content,
            importance = importance,
            isUserApproved = isUserApproved,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }
}

package com.example.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String,
    val content: String,
    val timestamp: Long,
    val isError: Boolean = false,
    val actionSummary: String? = null,
    val modelUsed: String? = null,
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val title: String,
    val content: String,
    val importance: Int = 3,
    val isUserApproved: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "task_plans")
data class TaskPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val goal: String,
    val status: String,
    val permissionNote: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "task_steps",
    foreignKeys = [
        ForeignKey(
            entity = TaskPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["taskId"])],
)
data class TaskStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val stepOrder: Int,
    val description: String,
    val isCompleted: Boolean = false,
)

data class TaskPlanWithSteps(
    @Embedded val plan: TaskPlanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId",
    )
    val steps: List<TaskStepEntity>,
)

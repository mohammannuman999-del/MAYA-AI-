package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentDescending(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY importance DESC, updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY importance DESC, updatedAt DESC")
    suspend fun getAllSnapshot(): List<MemoryEntity>

    @Query("SELECT COUNT(*) FROM memories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity): Long

    @Update
    suspend fun update(entity: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memories")
    suspend fun clearAll()
}

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM task_plans ORDER BY updatedAt DESC, id DESC")
    fun observeTasksWithSteps(): Flow<List<TaskPlanWithSteps>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: TaskPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<TaskStepEntity>)

    @Query("SELECT * FROM task_steps WHERE id = :stepId LIMIT 1")
    suspend fun getStepById(stepId: Long): TaskStepEntity?

    @Query("UPDATE task_steps SET isCompleted = :completed WHERE id = :stepId")
    suspend fun setStepCompleted(stepId: Long, completed: Boolean)

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepOrder ASC")
    suspend fun getStepsForTask(taskId: Long): List<TaskStepEntity>

    @Query("UPDATE task_plans SET status = :status, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updatePlanStatus(taskId: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM task_plans WHERE id = :taskId")
    suspend fun deletePlan(taskId: Long)
}

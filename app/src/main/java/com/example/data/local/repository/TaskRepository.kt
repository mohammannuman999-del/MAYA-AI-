package com.example.data.local.repository

import com.example.data.local.db.TaskDao
import com.example.data.local.db.TaskPlanEntity
import com.example.data.local.db.TaskPlanWithSteps
import com.example.data.local.db.TaskStepEntity
import com.example.domain.model.TaskPlan
import com.example.domain.model.TaskStatus
import com.example.domain.model.TaskStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRepository(
    private val taskDao: TaskDao,
) {
    val tasks: Flow<List<TaskPlan>> = taskDao.observeTasksWithSteps().map { items ->
        items.map { it.toDomain() }
    }

    suspend fun createTaskPlan(
        title: String,
        goal: String,
        steps: List<String>,
        permissionNote: String? = null,
    ): Long {
        val cleanTitle = title.trim().ifBlank { "New Task Plan" }
        val cleanGoal = goal.trim().ifBlank { cleanTitle }
        val now = System.currentTimeMillis()
        val planId = taskDao.insertPlan(
            TaskPlanEntity(
                title = cleanTitle,
                goal = cleanGoal,
                status = TaskStatus.PLANNED.name,
                permissionNote = permissionNote?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now,
            )
        )
        val cleanSteps = steps.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanSteps.isNotEmpty()) {
            taskDao.insertSteps(
                cleanSteps.mapIndexed { index, desc ->
                    TaskStepEntity(
                        taskId = planId,
                        stepOrder = index + 1,
                        description = desc,
                        isCompleted = false,
                    )
                }
            )
        }
        return planId
    }

    suspend fun toggleStep(stepId: Long) {
        val step = taskDao.getStepById(stepId) ?: return
        val nextState = !step.isCompleted
        taskDao.setStepCompleted(stepId, nextState)
        val allSteps = taskDao.getStepsForTask(step.taskId)
        val nextStatus = when {
            allSteps.isNotEmpty() && allSteps.all { it.isCompleted } -> TaskStatus.COMPLETED
            allSteps.any { it.isCompleted } -> TaskStatus.IN_PROGRESS
            else -> TaskStatus.PLANNED
        }
        taskDao.updatePlanStatus(step.taskId, nextStatus.name, System.currentTimeMillis())
    }

    suspend fun updateStatus(taskId: Long, status: TaskStatus) {
        taskDao.updatePlanStatus(taskId, status.name, System.currentTimeMillis())
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deletePlan(taskId)
    }

    private fun TaskPlanWithSteps.toDomain(): TaskPlan {
        val statusEnum = runCatching { TaskStatus.valueOf(plan.status) }.getOrDefault(TaskStatus.PLANNED)
        return TaskPlan(
            id = plan.id,
            title = plan.title,
            goal = plan.goal,
            status = statusEnum,
            permissionNote = plan.permissionNote,
            steps = steps.sortedBy { it.stepOrder }.map {
                TaskStep(
                    id = it.id,
                    taskId = it.taskId,
                    stepOrder = it.stepOrder,
                    description = it.description,
                    isCompleted = it.isCompleted,
                )
            },
            createdAt = plan.createdAt,
            updatedAt = plan.updatedAt,
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChatMessage
import com.example.domain.model.TaskPlan
import com.example.domain.model.TaskStatus
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.BorderVioletGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanCore
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private enum class TaskFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Completed"),
    TODAY("Today"),
}

@Composable
fun TasksScreen(
    tasks: List<TaskPlan>,
    messages: List<ChatMessage>,
    onToggleStep: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCreateTask: (title: String, goal: String, stepsRaw: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(TaskFilter.ALL) }

    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val isToday: (Long) -> Boolean = remember(zone, today) {
        { millis ->
            runCatching {
                Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() == today
            }.getOrDefault(false)
        }
    }

    val pendingCount = remember(tasks) { tasks.count { it.status != TaskStatus.COMPLETED } }
    val completedCount = remember(tasks) { tasks.count { it.status == TaskStatus.COMPLETED } }
    val reminderCount = remember(tasks, messages) {
        tasks.count { !it.permissionNote.isNullOrBlank() || it.title.contains("reminder", ignoreCase = true) } +
            messages.count { it.actionSummary?.contains("Reminder", ignoreCase = true) == true }
    }
    val totalSteps = remember(tasks) { tasks.sumOf { it.steps.size } }
    val doneSteps = remember(tasks) { tasks.sumOf { it.completedCount } }
    val overallProgress = if (totalSteps == 0) 0f else doneSteps.toFloat() / totalSteps.toFloat()
    val todayTasksCount = remember(tasks) { tasks.count { isToday(it.updatedAt) } }
    val todayTurnsCount = remember(messages) { messages.count { isToday(it.timestamp) } }

    val filteredTasks = remember(tasks, activeFilter) {
        when (activeFilter) {
            TaskFilter.ALL -> tasks
            TaskFilter.PENDING -> tasks.filter { it.status != TaskStatus.COMPLETED }
            TaskFilter.COMPLETED -> tasks.filter { it.status == TaskStatus.COMPLETED }
            TaskFilter.TODAY -> tasks.filter { isToday(it.updatedAt) || isToday(it.createdAt) }
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Task & Activity Dashboard",
                style = MaterialTheme.typography.headlineSmall,
                color = TextStarlight,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "ভেক্সারা বড় কাজকে ছোট ধাপে ভাগ করে আজকের কার্যক্রমের ট্র্যাক রাখে",
                style = MaterialTheme.typography.bodySmall,
                color = TextLavender,
            )
            Spacer(modifier = Modifier.height(10.dp))

            // KPI Telemetry Grid
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TaskMetricTile(
                    label = "Pending",
                    value = pendingCount.toString(),
                    accent = NeonOrange,
                    modifier = Modifier.weight(1f).testTag("metric_pending_tasks"),
                )
                TaskMetricTile(
                    label = "Completed",
                    value = completedCount.toString(),
                    accent = NeonGreen,
                    modifier = Modifier.weight(1f).testTag("metric_completed_tasks"),
                )
                TaskMetricTile(
                    label = "Reminders",
                    value = reminderCount.toString(),
                    accent = CyanCore,
                    modifier = Modifier.weight(1f).testTag("metric_reminders_count"),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Overall Progress + Today's Activity Card
            Surface(
                color = HudGlassPanel,
                border = BorderStroke(1.dp, BorderCyanGlow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_activity_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Today, contentDescription = null, tint = CyanCore, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Today's Activity: $todayTasksCount task updates • $todayTurnsCount chat turns",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextStarlight,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(overallProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { overallProgress },
                        color = CyanCore,
                        trackColor = ObsidianElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TaskFilter.entries) { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("task_filter_${filter.name}"),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filteredTasks.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = HudGlassPanel),
                    border = BorderStroke(1.dp, BorderVioletGlow),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = CyanCore,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (tasks.isEmpty()) "এখনো কোনো টাস্ক প্ল্যান নেই" else "এই ফিল্টারে কোনো টাস্ক নেই",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextStarlight,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "চ্যাটে বলুন যেমন: \"আমার পরীক্ষার জন্য ৭ দিনের স্টাডি প্ল্যান বানাও\" অথবা নিচের + বাটন ব্যবহার করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedIndigo,
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tasks_list"),
                ) {
                    items(items = filteredTasks, key = { it.id }) { plan ->
                        TaskPlanCard(
                            plan = plan,
                            onToggleStep = onToggleStep,
                            onDeleteTask = { onDeleteTask(plan.id) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = CyanCore,
            contentColor = AbyssalBlack,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_task_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create new task plan")
        }
    }

    if (showAddDialog) {
        CreateTaskDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, goal, steps ->
                onCreateTask(title, goal, steps)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun TaskMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = HudGlassPanel,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextLavender,
            )
        }
    }
}

@Composable
private fun TaskPlanCard(
    plan: TaskPlan,
    onToggleStep: (Long) -> Unit,
    onDeleteTask: () -> Unit,
) {
    val statusColor = when (plan.status) {
        TaskStatus.COMPLETED -> NeonGreen
        TaskStatus.IN_PROGRESS -> CyanCore
        TaskStatus.BLOCKED -> CoralAlert
        TaskStatus.PLANNED -> NeonViolet
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = HudGlassPanel),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = statusColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "${plan.status.label} • ${plan.completedCount}/${plan.steps.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextStarlight,
                        fontWeight = FontWeight.Bold,
                    )
                    if (plan.goal != plan.title) {
                        Text(
                            text = plan.goal,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextLavender,
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteTask,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_task_${plan.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete task plan",
                        tint = CoralAlert,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { plan.progressFraction },
                color = statusColor,
                trackColor = ObsidianElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )

            plan.permissionNote?.let { note ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = CyanCore,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanCore,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            plan.steps.forEach { step ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleStep(step.id) }
                        .padding(vertical = 3.dp)
                        .testTag("task_step_${step.id}"),
                ) {
                    Checkbox(
                        checked = step.isCompleted,
                        onCheckedChange = { onToggleStep(step.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = NeonGreen,
                            uncheckedColor = TextLavender,
                            checkmarkColor = AbyssalBlack,
                        ),
                    )
                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (step.isCompleted) TextMutedIndigo else TextStarlight,
                        textDecoration = if (step.isCompleted) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateTaskDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, goal: String, stepsRaw: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var stepsRaw by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Create Task Plan", color = TextStarlight) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Plan Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("Goal (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stepsRaw,
                    onValueChange = { stepsRaw = it },
                    label = { Text("Steps (one per line)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_steps_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, goal, stepsRaw) },
                enabled = title.isNotBlank() && stepsRaw.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = AbyssalBlack),
                modifier = Modifier.testTag("save_task_button"),
            ) {
                Text("Save Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextLavender)
            }
        },
    )
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.MemoryCategory
import com.example.domain.model.MemoryItem
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.BorderVioletGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanCore
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight

@Composable
fun MemoriesScreen(
    memories: List<MemoryItem>,
    onSaveNewMemory: (MemoryCategory, String, String, Int) -> Unit,
    onUpdateMemory: (MemoryItem) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearConversationHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    val filtered = remember(memories, searchQuery, selectedCategory) {
        memories.filter { item ->
            val catOk = selectedCategory == null || item.category == selectedCategory
            val q = searchQuery.trim()
            val queryOk = q.isBlank() ||
                item.title.contains(q, ignoreCase = true) ||
                item.content.contains(q, ignoreCase = true)
            catOk && queryOk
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Memory Dashboard",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextStarlight,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "পাসওয়ার্ড, OTP, API Key ও ব্যাংক পিন কখনোই সেভ হয় না",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen,
                        )
                    }
                }
                OutlinedButton(
                    onClick = { confirmClearHistory = true },
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("memory_clear_chat_button"),
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear Chat")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search memories...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_search_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${memories.size})") },
                    )
                }
                items(MemoryCategory.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        label = { Text(category.label) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (filtered.isEmpty()) {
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
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = NeonViolet,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "কোনো মেমোরি পাওয়া যায়নি",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextStarlight,
                        )
                        Text(
                            text = "নতুন তথ্য যোগ করতে + বাটন চাপুন।",
                            style = MaterialTheme.typography.bodyMedium,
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
                        .testTag("memories_list"),
                ) {
                    items(items = filtered, key = { it.id }) { item ->
                        MemoryCard(
                            item = item,
                            onEdit = { editingMemory = item },
                            onDelete = { onDeleteMemory(item.id) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = NeonViolet,
            contentColor = AbyssalBlack,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_memory_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add memory")
        }
    }

    if (showCreateDialog) {
        MemoryEditorDialog(
            initialItem = null,
            onDismiss = { showCreateDialog = false },
            onSave = { cat, title, content, importance ->
                onSaveNewMemory(cat, title, content, importance)
                showCreateDialog = false
            },
        )
    }

    editingMemory?.let { target ->
        MemoryEditorDialog(
            initialItem = target,
            onDismiss = { editingMemory = null },
            onSave = { cat, title, content, importance ->
                onUpdateMemory(
                    target.copy(
                        category = cat,
                        title = title,
                        content = content,
                        importance = importance,
                    )
                )
                editingMemory = null
            },
        )
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = ObsidianSurface,
            title = { Text("Clear Conversation History?", color = TextStarlight) },
            text = {
                Text(
                    "All chat and transcript messages will be deleted from local storage while keeping your saved memories.",
                    color = TextLavender,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearConversationHistory()
                        confirmClearHistory = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = AbyssalBlack),
                ) {
                    Text("Clear Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text("Cancel", color = TextLavender)
                }
            },
        )
    }
}

@Composable
private fun MemoryCard(
    item: MemoryItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = HudGlassPanel),
        border = BorderStroke(1.dp, BorderVioletGlow),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderCyanGlow),
                    ) {
                        Text(
                            text = item.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanCore,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "Priority ${item.importance}/5",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMutedIndigo,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextStarlight,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLavender,
                )
            }
            Column {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_memory_${item.id}"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = CyanCore)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_memory_${item.id}"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = CoralAlert)
                }
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    initialItem: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String, Int) -> Unit,
) {
    var category by remember { mutableStateOf(initialItem?.category ?: MemoryCategory.FACT) }
    var title by remember { mutableStateOf(initialItem?.title.orEmpty()) }
    var content by remember { mutableStateOf(initialItem?.content.orEmpty()) }
    var importance by remember { mutableIntStateOf(initialItem?.importance ?: 3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = if (initialItem == null) "Save New Memory" else "Edit Memory",
                color = TextStarlight,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_title_input"),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Details") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_content_input"),
                )
                Text(
                    text = "Importance: $importance / 5",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextLavender,
                )
                Slider(
                    value = importance.toFloat(),
                    onValueChange = { importance = it.toInt().coerceIn(1, 5) },
                    valueRange = 1f..5f,
                    steps = 3,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, title, content, importance) },
                enabled = title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = AbyssalBlack),
                modifier = Modifier.testTag("save_memory_dialog_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextLavender)
            }
        },
    )
}

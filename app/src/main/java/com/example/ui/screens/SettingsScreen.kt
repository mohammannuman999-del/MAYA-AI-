package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.VoiceLanguageMode
import com.example.ui.VexaraUiState
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanCore
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight
import java.util.Locale

@Composable
fun SettingsScreen(
    state: VexaraUiState,
    onSaveApiKey: (String) -> Unit,
    onDeleteApiKey: () -> Unit,
    onVerifyModels: () -> Unit,
    onSelectModel: (String) -> Unit,
    onVoiceLanguageChange: (VoiceLanguageMode) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onContinuousToggle: (Boolean) -> Unit,
    onAutoSpeakToggle: (Boolean) -> Unit,
    onTestBanglaVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOwnerNameSave: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClearMemories: () -> Unit,
    onOpenMemoriesTab: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenWriteSettingsPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var apiKeyInput by remember { mutableStateOf("") }
    var ownerNameDraft by remember(state.settings.ownerPreferredName) {
        mutableStateOf(state.settings.ownerPreferredName)
    }
    var confirmDeleteKey by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmClearMemories by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("settings_list"),
        ) {
            item {
                Text(
                    text = "VEXARA 3.0 Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextStarlight,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Version 3.0.0 • Android Keystore Protected",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextLavender,
                )
            }

            // 1. Secure Gemini API Key Section
            item {
                val context = LocalContext.current
                var showDraftKey by remember { mutableStateOf(false) }
                var localKeyValidationError by remember { mutableStateOf<String?>(null) }

                SettingsSectionCard(
                    title = "Gemini API Key (Keystore Encrypted)",
                    icon = Icons.Rounded.Key,
                ) {
                    val keyStatus = state.apiKeyStatus
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = if (keyStatus.isConfigured) Icons.Rounded.Lock else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (keyStatus.isConfigured) NeonGreen else NeonOrange,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (keyStatus.isConfigured) {
                                    "Stored securely: ${keyStatus.maskedPreview}"
                                } else {
                                    "No API key saved yet"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (keyStatus.isConfigured) NeonGreen else NeonOrange,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (keyStatus.isConfigured && keyStatus.lastVerifiedAt != null) {
                                Text(
                                    text = "Verified with Gemini API • Key encrypted in Android Keystore",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonGreen.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                    keyStatus.keystoreError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(err, style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = {
                            apiKeyInput = it
                            localKeyValidationError = null
                        },
                        label = {
                            Text(
                                if (keyStatus.isConfigured) "Replace Gemini API Key" else "Paste or Type Gemini API Key"
                            )
                        },
                        placeholder = { Text("AIza...") },
                        visualTransformation = if (showDraftKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done,
                        ),
                        singleLine = true,
                        isError = localKeyValidationError != null,
                        supportingText = localKeyValidationError?.let { err ->
                            { Text(err, color = CoralAlert) }
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showDraftKey = !showDraftKey },
                                    modifier = Modifier.testTag("toggle_api_key_visibility_button"),
                                ) {
                                    Icon(
                                        imageVector = if (showDraftKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showDraftKey) "Hide draft key" else "Show draft key",
                                        tint = TextLavender,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = clipboard?.primaryClip
                                            ?.takeIf { it.itemCount > 0 }
                                            ?.getItemAt(0)
                                            ?.coerceToText(context)
                                            ?.toString()
                                            ?.trim()
                                            .orEmpty()
                                        if (clipText.isNotEmpty()) {
                                            apiKeyInput = clipText
                                            localKeyValidationError = null
                                        } else {
                                            localKeyValidationError = "Clipboard is empty. Copy your Gemini API key first."
                                        }
                                    },
                                    modifier = Modifier.testTag("paste_api_key_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = "Paste API key from clipboard",
                                        tint = CyanCore,
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_key_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                val cleaned = apiKeyInput.trim()
                                when {
                                    cleaned.isBlank() ->
                                        localKeyValidationError = "API key cannot be empty."
                                    cleaned.any { it.isWhitespace() } ->
                                        localKeyValidationError = "API key must not contain spaces."
                                    cleaned.length < 20 ->
                                        localKeyValidationError = "API key looks too short."
                                    else -> {
                                        onSaveApiKey(cleaned)
                                        apiKeyInput = ""
                                        showDraftKey = false
                                        localKeyValidationError = null
                                    }
                                }
                            },
                            enabled = apiKeyInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanCore,
                                contentColor = AbyssalBlack,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("save_api_key_button"),
                        ) {
                            Text(if (keyStatus.isConfigured) "Replace Key" else "Save Key")
                        }
                        if (keyStatus.isConfigured) {
                            OutlinedButton(
                                onClick = { confirmDeleteKey = true },
                                border = BorderStroke(1.dp, CoralAlert),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_api_key_button"),
                            ) {
                                Text("Delete")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onVerifyModels,
                        enabled = keyStatus.isConfigured && !state.isVerifyingModels,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("verify_models_button"),
                    ) {
                        if (state.isVerifyingModels) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verify Key & Refresh Available Models")
                    }
                }
            }

            // 2. Gemini Model Selection
            item {
                SettingsSectionCard(
                    title = "Gemini AI Model",
                    icon = Icons.Rounded.AutoAwesome,
                ) {
                    state.availableModels.forEach { model ->
                        val selected = state.settings.selectedModelId == model.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectModel(model.id) }
                                .padding(vertical = 6.dp)
                                .testTag("model_option_${model.id}"),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectModel(model.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = CyanCore),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${model.displayName} (${model.id})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) CyanCore else TextStarlight,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = model.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedIndigo,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Voice, Language & Bangla TTS
            item {
                SettingsSectionCard(
                    title = "Bangla Voice & Text-to-Speech",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                ) {
                    val tts = state.ttsAvailability
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (tts.isBanglaAvailable) NeonGreen.copy(alpha = 0.5f) else AmberNotice.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (tts.isBanglaAvailable) "Bangla TTS Ready" else "Bangla TTS Fallback Mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (tts.isBanglaAvailable) NeonGreen else AmberNotice,
                            )
                            Text(
                                text = tts.statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextLavender,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Voice Recognition & Reply Language", style = MaterialTheme.typography.labelLarge, color = TextStarlight)
                    VoiceLanguageMode.entries.forEach { mode ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onVoiceLanguageChange(mode) }
                                .padding(vertical = 4.dp)
                                .testTag("voice_mode_${mode.name}"),
                        ) {
                            RadioButton(
                                selected = state.settings.voiceLanguageMode == mode,
                                onClick = { onVoiceLanguageChange(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = NeonViolet),
                            )
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextStarlight,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Speech Speed: ${String.format(Locale.US, "%.2fx", state.settings.speechRate)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextLavender,
                    )
                    Slider(
                        value = state.settings.speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.6f..1.6f,
                        modifier = Modifier.testTag("speech_rate_slider"),
                    )

                    Text(
                        text = "Voice Pitch: ${String.format(Locale.US, "%.2fx", state.settings.speechPitch)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextLavender,
                    )
                    Slider(
                        value = state.settings.speechPitch,
                        onValueChange = onSpeechPitchChange,
                        valueRange = 0.7f..1.4f,
                        modifier = Modifier.testTag("speech_pitch_slider"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Speak Replies", style = MaterialTheme.typography.bodyMedium, color = TextStarlight)
                            Text("Speak VEXARA answers aloud automatically", style = MaterialTheme.typography.labelSmall, color = TextMutedIndigo)
                        }
                        Switch(
                            checked = state.settings.autoSpeakReplies,
                            onCheckedChange = onAutoSpeakToggle,
                            modifier = Modifier.testTag("auto_speak_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Continuous Conversation", style = MaterialTheme.typography.bodyMedium, color = TextStarlight)
                            Text("Re-listen automatically after VEXARA finishes speaking", style = MaterialTheme.typography.labelSmall, color = TextMutedIndigo)
                        }
                        Switch(
                            checked = state.settings.continuousConversation,
                            onCheckedChange = onContinuousToggle,
                            modifier = Modifier.testTag("continuous_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTestBanglaVoice,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepViolet, contentColor = TextStarlight),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("test_bangla_voice_button"),
                        ) {
                            Text("Test Bangla Voice")
                        }
                        OutlinedButton(
                            onClick = onOpenTtsSettings,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("open_tts_settings_button"),
                        ) {
                            Text("Android TTS")
                        }
                    }
                }
            }

            // 4. Memory & History Controls
            item {
                SettingsSectionCard(
                    title = "Identity, Memory & History",
                    icon = Icons.Rounded.Memory,
                ) {
                    OutlinedTextField(
                        value = ownerNameDraft,
                        onValueChange = { ownerNameDraft = it },
                        label = { Text("Preferred Owner Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_name_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onOwnerNameSave(ownerNameDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = AbyssalBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("save_owner_name_button"),
                    ) {
                        Text("Save Addressing Name")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenMemoriesTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("manage_memories_button"),
                    ) {
                        Text("Review & Edit Saved Memories (${state.memories.size})")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { confirmClearHistory = true },
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("clear_history_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Chat")
                        }
                        OutlinedButton(
                            onClick = { confirmClearMemories = true },
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("clear_memories_button"),
                        ) {
                            Text("Reset Memory")
                        }
                    }
                }
            }

            // 5. Android Permissions Status
            item {
                SettingsSectionCard(
                    title = "Android Permissions Status",
                    icon = Icons.Rounded.Security,
                ) {
                    val perms = state.permissionStatus
                    PermissionRow(
                        label = "Microphone (RECORD_AUDIO)",
                        granted = perms.audioGranted,
                        actionLabel = "Grant",
                        onAction = onRequestAudioPermission,
                    )
                    if (perms.cameraHardwareAvailable) {
                        PermissionRow(
                            label = "Camera Vision (CAMERA)",
                            granted = perms.cameraGranted,
                            actionLabel = "Grant",
                            onAction = onRequestCameraPermission,
                        )
                    }
                    PermissionRow(
                        label = "Notifications (POST_NOTIFICATIONS)",
                        granted = perms.notificationsGranted,
                        actionLabel = "Grant",
                        onAction = onRequestNotificationPermission,
                    )
                    PermissionRow(
                        label = "Brightness Control (WRITE_SETTINGS)",
                        granted = perms.writeSettingsGranted,
                        actionLabel = "Open",
                        onAction = onOpenWriteSettingsPermission,
                    )
                    PermissionRow(
                        label = "Speech Recognition Service",
                        granted = perms.speechRecognitionAvailable,
                        actionLabel = null,
                        onAction = {},
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (confirmDeleteKey) {
        ConfirmDialog(
            title = "Delete API Key?",
            message = "This removes your encrypted Gemini API key from Android Keystore storage.",
            onDismiss = { confirmDeleteKey = false },
            onConfirm = {
                onDeleteApiKey()
                confirmDeleteKey = false
            },
        )
    }
    if (confirmClearHistory) {
        ConfirmDialog(
            title = "Clear Conversation History?",
            message = "All chat messages will be permanently deleted from local storage.",
            onDismiss = { confirmClearHistory = false },
            onConfirm = {
                onClearHistory()
                confirmClearHistory = false
            },
        )
    }
    if (confirmClearMemories) {
        ConfirmDialog(
            title = "Reset Custom Memories?",
            message = "Custom saved facts will be removed while preserving default Numan boss preferences.",
            onDismiss = { confirmClearMemories = false },
            onConfirm = {
                onClearMemories()
                confirmClearMemories = false
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = HudGlassPanel),
        border = BorderStroke(1.dp, BorderCyanGlow),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = CyanCore, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextStarlight,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (granted) NeonGreen else AmberNotice,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextStarlight)
            Text(
                text = if (granted) "Granted / Available" else "Not granted",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) NeonGreen else AmberNotice,
            )
        }
        if (!granted && actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = CyanCore)
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(title, color = TextStarlight) },
        text = { Text(message, color = TextLavender) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = AbyssalBlack),
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextLavender)
            }
        },
    )
}

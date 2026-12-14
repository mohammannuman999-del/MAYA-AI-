package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.VexaraUiState
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.LiveVoiceWaveform
import com.example.ui.components.MemorySuggestionCard
import com.example.ui.components.PendingActionCard
import com.example.ui.components.VexaraCoreAvatar
import com.example.ui.components.VoiceStatusStrip
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.BorderVioletGlow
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
import com.example.voice.VoiceState

@Composable
fun ChatScreen(
    state: VexaraUiState,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onStartAiClick: () -> Unit,
    onStopAiClick: () -> Unit,
    onMicClick: () -> Unit,
    onStopSpeakingClick: () -> Unit,
    onContinuousToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onConfirmAction: () -> Unit,
    onDismissAction: () -> Unit,
    onApproveMemory: () -> Unit,
    onDismissMemory: () -> Unit,
    onClearVoiceError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var coreExpanded by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
        ) {
            if (!state.apiKeyStatus.isConfigured) {
                Surface(
                    color = NeonOrange.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonOrange.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clickable(onClick = onOpenSettings)
                        .testTag("api_key_setup_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = NeonOrange,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gemini API Key সেট করা নেই। Settings-এ গিয়ে Key পেস্ট করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextStarlight,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Setup",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanCore,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Central VEXARA 3.0 Animated AI Avatar + Voice Control HUD
            Surface(
                color = HudGlassPanel,
                border = BorderStroke(1.dp, BorderCyanGlow),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("avatar_command_deck"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "NEURAL CORE • ${state.settings.soulPersona.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanCore,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = state.settings.continuousConversation,
                            onClick = { onContinuousToggle(!state.settings.continuousConversation) },
                            label = { Text("Loop", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Loop,
                                    contentDescription = stringResource(id = R.string.continuous_mode_desc),
                                    modifier = Modifier.size(14.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGreen.copy(alpha = 0.2f),
                                selectedLabelColor = NeonGreen,
                                selectedLeadingIconColor = NeonGreen,
                                containerColor = ObsidianElevated,
                                labelColor = TextLavender,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = state.settings.continuousConversation,
                                borderColor = BorderVioletGlow,
                                selectedBorderColor = NeonGreen,
                            ),
                            modifier = Modifier.testTag("continuous_mode_toggle"),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { coreExpanded = !coreExpanded },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toggle_core_avatar_button"),
                        ) {
                            Icon(
                                imageVector = if (coreExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (coreExpanded) "Compact avatar deck" else "Expand avatar deck",
                                tint = TextLavender,
                            )
                        }
                    }

                    AnimatedVisibility(visible = coreExpanded) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            VexaraCoreAvatar(
                                voiceState = state.voiceState,
                                isSending = state.isSending,
                                size = if (state.messages.isEmpty()) 156.dp else 118.dp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LiveVoiceWaveform(
                                voiceState = state.voiceState,
                                isSending = state.isSending,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    // Start AI / Large Mic / Stop AI Control Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = onStartAiClick,
                            enabled = !state.isSending,
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("start_ai_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start AI", maxLines = 1)
                        }

                        val isListening = state.voiceState is VoiceState.Listening
                        val micColor by animateColorAsState(
                            targetValue = if (isListening) CyanCore else DeepViolet,
                            label = "core_mic_bg",
                        )
                        IconButton(
                            onClick = onMicClick,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(micColor)
                                .border(2.dp, if (isListening) TextStarlight else CyanCore, CircleShape)
                                .testTag("microphone_button"),
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isListening) {
                                    stringResource(id = R.string.mic_stop_desc)
                                } else {
                                    stringResource(id = R.string.mic_start_desc)
                                },
                                tint = if (isListening) AbyssalBlack else TextStarlight,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        OutlinedButton(
                            onClick = onStopAiClick,
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.75f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("stop_ai_button"),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop AI", maxLines = 1)
                        }
                    }
                }
            }

            // Conversation Feed or Empty Suggestions
            if (state.messages.isEmpty()) {
                QuickCommandChipsRow(
                    ownerName = state.settings.ownerPreferredName,
                    onQuickPromptClick = onQuickPromptClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("chat_message_list"),
                ) {
                    items(items = state.messages, key = { it.id }) { msg ->
                        ChatMessageBubble(
                            message = msg,
                            onSpeakClick = onSpeakMessage,
                        )
                    }
                }
            }

            state.pendingAction?.let { pending ->
                PendingActionCard(
                    action = pending,
                    onConfirm = onConfirmAction,
                    onDismiss = onDismissAction,
                )
            }

            state.pendingMemorySuggestion?.let { memory ->
                MemorySuggestionCard(
                    suggestion = memory,
                    onApprove = onApproveMemory,
                    onDismiss = onDismissMemory,
                )
            }

            VoiceStatusStrip(
                voiceState = state.voiceState,
                isSending = state.isSending,
                onStopSpeaking = onStopSpeakingClick,
                onClearVoiceError = onClearVoiceError,
            )

            ComposerBar(
                inputText = state.inputText,
                isSending = state.isSending,
                voiceState = state.voiceState,
                onInputChanged = onInputChanged,
                onSendClick = onSendClick,
                onStopSpeakingClick = onStopSpeakingClick,
            )
        }
    }
}

@Composable
private fun QuickCommandChipsRow(
    ownerName: String,
    onQuickPromptClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val suggestions = listOf(
        "কেমন আছো ভেক্সারা? আজকের তারিখ ও ব্যাটারি জানাও",
        "আমার জন্য আজকের একটা প্রোডাক্টিভ স্টাডি প্ল্যান বানাও",
        "সকাল ৭টার জন্য একটা অ্যালার্ম সেট করো",
        "Amar phone er YouTube app open koro",
        "Explain AI agents simply in Bangla",
    )

    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(horizontal = 14.dp),
    ) {
        Surface(
            color = HudGlassPanel,
            border = BorderStroke(1.dp, BorderVioletGlow),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CyanCore,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "স্বাগতম $ownerName • বাংলা, Banglish বা English-এ শুরু করুন",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanCore,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    suggestions.forEachIndexed { idx, prompt ->
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderCyanGlow),
                            modifier = Modifier
                                .clickable { onQuickPromptClick(prompt) }
                                .testTag("quick_prompt_$idx"),
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextStarlight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerBar(
    inputText: String,
    isSending: Boolean,
    voiceState: VoiceState,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onStopSpeakingClick: () -> Unit,
) {
    val isSpeaking = voiceState is VoiceState.Speaking

    Surface(
        color = ObsidianSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, BorderCyanGlow),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChanged,
                placeholder = {
                    Text(
                        text = stringResource(id = R.string.input_placeholder),
                        color = TextMutedIndigo,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanCore,
                    unfocusedBorderColor = BorderVioletGlow,
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated,
                    focusedTextColor = TextStarlight,
                    unfocusedTextColor = TextStarlight,
                    cursorColor = CyanCore,
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_text_input"),
            )

            if (isSpeaking) {
                IconButton(
                    onClick = onStopSpeakingClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CoralAlert.copy(alpha = 0.2f))
                        .border(1.dp, CoralAlert, CircleShape)
                        .testTag("stop_speaking_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = stringResource(id = R.string.stop_speaking_desc),
                        tint = CoralAlert,
                    )
                }
            }

            Button(
                onClick = onSendClick,
                enabled = inputText.isNotBlank() && !isSending,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanCore,
                    contentColor = AbyssalBlack,
                    disabledContainerColor = ObsidianElevated,
                    disabledContentColor = TextMutedIndigo,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_message_button"),
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        color = CyanCore,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(id = R.string.send_message_desc),
                    )
                }
            }
        }
    }
}

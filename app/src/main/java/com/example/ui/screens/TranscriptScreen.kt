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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageRole
import com.example.ui.VexaraUiState
import com.example.ui.components.LiveVoiceWaveform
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
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight
import com.example.voice.VoiceState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TranscriptScreen(
    state: VexaraUiState,
    onStartAiClick: () -> Unit,
    onStopAiClick: () -> Unit,
    onMicClick: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                text = "Live Voice & AI Transcript",
                style = MaterialTheme.typography.headlineSmall,
                color = TextStarlight,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "আপনার বলা কথা এবং Gemini-এর আসল উত্তর আলাদাভাবে প্রদর্শিত হচ্ছে",
                style = MaterialTheme.typography.bodySmall,
                color = TextLavender,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Real-time speech recognition monitor (strictly labeled as User Speech)
            Surface(
                color = HudGlassPanel,
                border = BorderStroke(
                    1.dp,
                    when (state.voiceState) {
                        is VoiceState.Listening -> CyanCore
                        is VoiceState.Processing -> NeonOrange
                        is VoiceState.Speaking -> NeonGreen
                        is VoiceState.Error -> CoralAlert
                        VoiceState.Idle -> BorderVioletGlow
                    },
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_transcript_monitor"),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = CyanCore,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val statusTitle = when (val v = state.voiceState) {
                            is VoiceState.Listening -> "USER RECOGNIZED SPEECH (LIVE)"
                            is VoiceState.Processing -> "USER SPEECH SENT TO GEMINI AI"
                            is VoiceState.Speaking -> "VEXARA SPEAKING (${v.chunkIndex}/${v.totalChunks})"
                            is VoiceState.Error -> "VOICE ENGINE NOTICE"
                            VoiceState.Idle -> "VOICE MONITOR • STANDBY"
                        }
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanCore,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val liveText = when (val v = state.voiceState) {
                        is VoiceState.Listening -> v.partialTranscript.ifBlank { "শুনছি... বাংলা বা English-এ কথা বলুন" }
                        is VoiceState.Processing -> v.recognizedText
                        is VoiceState.Speaking -> v.currentText
                        is VoiceState.Error -> v.message
                        VoiceState.Idle -> "Start AI বা মাইক বাটন চাপলে এখানে লাইভ ট্রান্সক্রিপ্ট দেখা যাবে।"
                    }
                    Text(
                        text = liveText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextStarlight,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LiveVoiceWaveform(voiceState = state.voiceState, isSending = state.isSending)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.messages.isEmpty()) {
                Surface(
                    color = HudGlassPanel,
                    border = BorderStroke(1.dp, BorderVioletGlow),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                    ) {
                        Text(
                            text = "এখনো কোনো ট্রান্সক্রিপ্ট নেই",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextStarlight,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "নিচের Start AI বা মাইক বাটন চাপুন — আপনার স্পিচ এবং Gemini-এর উত্তর এখানে আলাদা কার্ডে সেভ হবে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedIndigo,
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("transcript_log_list"),
                ) {
                    items(items = state.messages, key = { it.id }) { msg ->
                        TranscriptEntryCard(
                            message = msg,
                            ownerName = state.settings.ownerPreferredName,
                            onSpeakClick = { onSpeakMessage(msg.content) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onStartAiClick,
                    enabled = !state.isSending,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = AbyssalBlack),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("transcript_start_ai_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Start AI")
                }
                Button(
                    onClick = onMicClick,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = AbyssalBlack),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("transcript_mic_button"),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.voiceState is VoiceState.Listening) "Listening" else "Mic")
                }
                OutlinedButton(
                    onClick = onStopAiClick,
                    border = BorderStroke(1.dp, CoralAlert),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("transcript_stop_ai_button"),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stop AI")
                }
            }
        }
    }
}

@Composable
private fun TranscriptEntryCard(
    message: ChatMessage,
    ownerName: String,
    onSpeakClick: () -> Unit,
) {
    val isUser = message.role == MessageRole.USER
    val accent = when {
        message.isError -> CoralAlert
        isUser -> CyanCore
        else -> NeonViolet
    }
    val timeLabel = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(message.timestamp))

    Surface(
        color = ObsidianElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isUser) Icons.Rounded.Person else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isUser -> "$ownerName (Recognized Speech / Input)"
                        message.isError -> "VEXARA System Notice"
                        else -> "VEXARA Gemini Response"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedIndigo,
                )
                if (!isUser && !message.isError) {
                    IconButton(
                        onClick = onSpeakClick,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Speak response",
                            tint = CyanCore,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextStarlight,
            )
            message.modelUsed?.let { model ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Generated by $model",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonGreen.copy(alpha = 0.85f),
                )
            }
        }
    }
}

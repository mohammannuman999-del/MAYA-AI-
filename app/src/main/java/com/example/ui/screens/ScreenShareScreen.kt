package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.VexaraUiState
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanCore
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight

@Composable
fun ScreenShareScreen(
    state: VexaraUiState,
    onConsentResult: (resultCode: Int, data: Intent?) -> Unit,
    onStopScreenShare: () -> Unit,
    onAnalyzeCurrentScreen: (prompt: String) -> Unit,
    onSpeakAnalysis: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var promptDraft by remember { mutableStateOf("") }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        onConsentResult(result.resultCode, result.data)
    }

    val screenState = state.screenShareState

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
                .testTag("screen_share_panel"),
        ) {
            item {
                Text(
                    text = "Screen Share & AI Vision",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextStarlight,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Android MediaProjection দিয়ে আপনার স্পষ্ট সম্মতিতে স্ক্রিন শেয়ার এবং AI বিশ্লেষণ",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextLavender,
                )
            }

            item {
                val active = screenState.isActive
                val statusAccent = if (active) NeonGreen else NeonOrange
                Surface(
                    color = HudGlassPanel,
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (active) Icons.Rounded.CastConnected else Icons.Rounded.ScreenShare,
                                contentDescription = null,
                                tint = statusAccent,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (active) "SCREEN SHARE ACTIVE" else "SCREEN SHARE STANDBY",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = statusAccent,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = screenState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextLavender,
                                )
                            }
                        }

                        screenState.lastError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralAlert,
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = {
                                    val mgr = context.getSystemService(MediaProjectionManager::class.java)
                                    if (mgr != null) {
                                        mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
                                    } else {
                                        onConsentResult(Activity.RESULT_CANCELED, null)
                                    }
                                },
                                enabled = !active,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanCore,
                                    contentColor = AbyssalBlack,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_screen_share_button"),
                            ) {
                                Icon(Icons.Rounded.ScreenShare, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Share")
                            }

                            OutlinedButton(
                                onClick = onStopScreenShare,
                                enabled = active,
                                border = BorderStroke(1.dp, if (active) CoralAlert else TextMutedIndigo),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("stop_screen_share_button"),
                            ) {
                                Icon(Icons.Rounded.StopScreenShare, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop Share")
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = HudGlassPanel,
                    border = BorderStroke(1.dp, BorderCyanGlow),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Analyze Shared Screen with Gemini",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanCore,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "স্ক্রিন শেয়ার চালু করে অন্য অ্যাপ খুলুন বা এখান থেকেই নিচের বাটনে ট্যাপ করে বর্তমান স্ক্রিন বিশ্লেষণ করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedIndigo,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = promptDraft,
                            onValueChange = { promptDraft = it },
                            label = { Text("স্ক্রিন নিয়ে প্রশ্ন লিখুন (Optional)") },
                            placeholder = { Text("যেমন: এই স্ক্রিনে কোনো এরর আছে কিনা বলো") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("screen_share_prompt_input"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onAnalyzeCurrentScreen(promptDraft) },
                            enabled = screenState.isActive && !state.isSending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGreen,
                                contentColor = AbyssalBlack,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("analyze_screen_button"),
                        ) {
                            if (state.isSending) {
                                CircularProgressIndicator(
                                    color = AbyssalBlack,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing Screen...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Capture & Analyze Current Screen")
                            }
                        }
                    }
                }
            }

            state.lastVisionResult?.takeIf { it.sourceLabel == "Screen Share" }?.let { result ->
                item {
                    VisionResultCard(
                        title = "Screen Share Analysis Result",
                        prompt = result.prompt,
                        response = result.response,
                        jpegBytes = result.jpegBytes,
                        modelUsed = result.modelUsed,
                        isError = result.isError,
                        onSpeak = { onSpeakAnalysis(result.response) },
                    )
                }
            }
        }
    }
}

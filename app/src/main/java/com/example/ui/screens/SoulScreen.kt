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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.SoulPersona
import com.example.ui.VexaraUiState
import com.example.ui.components.VexaraCoreAvatar
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.BorderVioletGlow
import com.example.ui.theme.CyanCore
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight
import java.util.Locale

@Composable
fun SoulScreen(
    state: VexaraUiState,
    onSelectPersona: (SoulPersona) -> Unit,
    onCreativityChange: (Float) -> Unit,
    onSaveSoulConfig: (ownerTitle: String, customDirective: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ownerDraft by remember(state.settings.ownerPreferredName) {
        mutableStateOf(state.settings.ownerPreferredName)
    }
    var directiveDraft by remember(state.settings.customSoulDirective) {
        mutableStateOf(state.settings.customSoulDirective)
    }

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
                .testTag("soul_panel"),
        ) {
            item {
                Surface(
                    color = HudGlassPanel,
                    border = BorderStroke(1.dp, BorderCyanGlow),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        VexaraCoreAvatar(
                            voiceState = state.voiceState,
                            isSending = state.isSending,
                            size = 112.dp,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "VEXARA SOUL MATRIX 3.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanCore,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Dedicated to ${state.settings.ownerPreferredName} • বাংলা • Banglish • English",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextLavender,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Original VEXARA Identity • Keystore & Privacy Guard Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonGreen,
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    color = HudGlassPanel,
                    border = BorderStroke(1.dp, BorderVioletGlow),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Personality & Response Tone",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextStarlight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SoulPersona.entries.forEach { persona ->
                            val selected = state.settings.soulPersona == persona
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectPersona(persona) }
                                    .padding(vertical = 6.dp)
                                    .testTag("soul_persona_${persona.name}"),
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectPersona(persona) },
                                    colors = RadioButtonDefaults.colors(selectedColor = CyanCore),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = persona.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) CyanCore else TextStarlight,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = persona.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedIndigo,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Gemini Creativity (Temperature): ${String.format(Locale.US, "%.2f", state.settings.responseCreativity)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextLavender,
                        )
                        Slider(
                            value = state.settings.responseCreativity,
                            onValueChange = onCreativityChange,
                            valueRange = 0.2f..1.0f,
                            modifier = Modifier.testTag("soul_creativity_slider"),
                        )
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanCore, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Custom Soul Directive",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextStarlight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = ownerDraft,
                            onValueChange = { ownerDraft = it },
                            label = { Text("Owner Addressing Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("soul_owner_title_input"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = directiveDraft,
                            onValueChange = { directiveDraft = it },
                            label = { Text("Extra Guidance for VEXARA (Bangla/English)") },
                            placeholder = { Text("যেমন: পড়াশোনা ও কোডিংয়ে আমাকে ফোকাসড রাখো") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("soul_custom_directive_input"),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onSaveSoulConfig(ownerDraft, directiveDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = AbyssalBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("save_soul_button"),
                        ) {
                            Text("Save Soul Matrix")
                        }
                    }
                }
            }
        }
    }
}

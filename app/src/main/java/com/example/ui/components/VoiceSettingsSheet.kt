package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VoiceSettings
import com.example.model.PunjabiScriptMode
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.voice.ParsedAction
import com.example.voice.TtsVoiceOption
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSettingsSheet(
    settings: VoiceSettings,
    availableVoices: List<TtsVoiceOption>,
    activeVoiceLabel: String,
    torchEnabled: Boolean,
    primaryAccent: Color,
    onDismiss: () -> Unit,
    onScriptModeChange: (PunjabiScriptMode) -> Unit,
    onWakeModeChange: (Boolean) -> Unit,
    onAutoListenChange: (Boolean) -> Unit,
    onRgbGlowChange: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onPitchOffsetChange: (Float) -> Unit,
    onVoiceSelected: (String?) -> Unit,
    onQuickAction: (ParsedAction) -> Unit,
    onToggleTorch: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var testPrompt by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.label_voice_tuning),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "TTS: $activeVoiceLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextSecondary,
                        )
                    }
                }
            }

            // Script Mode Toggle (Gurmukhi vs Roman Desi Punjabi)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_script_mode),
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryAccent,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = settings.scriptMode == PunjabiScriptMode.GURMUKHI,
                        onClick = { onScriptModeChange(PunjabiScriptMode.GURMUKHI) },
                        label = {
                            Text(
                                text = stringResource(R.string.label_script_gurmukhi),
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("chip_script_gurmukhi"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryAccent.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                    FilterChip(
                        selected = settings.scriptMode == PunjabiScriptMode.ROMAN,
                        onClick = { onScriptModeChange(PunjabiScriptMode.ROMAN) },
                        label = {
                            Text(
                                text = stringResource(R.string.label_script_roman),
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("chip_script_roman"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryAccent.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            // Quick Phone Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_quick_actions),
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryAccent,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.CameraAlt,
                            label = stringResource(R.string.label_action_camera),
                            accent = primaryAccent,
                            onClick = { onQuickAction(ParsedAction.OpenCamera) },
                            tag = "action_camera",
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.FlashlightOn,
                            label = if (torchEnabled) "Torch ON" else stringResource(R.string.label_action_torch),
                            accent = if (torchEnabled) Color(0xFFFFD54F) else primaryAccent,
                            onClick = onToggleTorch,
                            tag = "action_torch",
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.Alarm,
                            label = stringResource(R.string.label_action_alarm),
                            accent = primaryAccent,
                            onClick = { onQuickAction(ParsedAction.SetAlarm(7, 0, "Jarvis Wake")) },
                            tag = "action_alarm",
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.PlayCircle,
                            label = stringResource(R.string.label_action_youtube),
                            accent = primaryAccent,
                            onClick = { onQuickAction(ParsedAction.OpenYouTube("Punjabi songs")) },
                            tag = "action_youtube",
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.Map,
                            label = stringResource(R.string.label_action_maps),
                            accent = primaryAccent,
                            onClick = { onQuickAction(ParsedAction.OpenMaps("Chandigarh")) },
                            tag = "action_maps",
                        )
                    }
                    item {
                        QuickActionPill(
                            icon = Icons.Filled.Settings,
                            label = stringResource(R.string.label_action_settings),
                            accent = primaryAccent,
                            onClick = { onQuickAction(ParsedAction.OpenSettings) },
                            tag = "action_settings",
                        )
                    }
                }
            }

            HorizontalDivider(color = ObsidianGlassBorder)

            // Toggles
            SettingToggleRow(
                title = "Hello Jarvis Wake Mode",
                checked = settings.wakeModeEnabled,
                accent = primaryAccent,
                onCheckedChange = onWakeModeChange,
                tag = "toggle_wake_mode",
            )
            SettingToggleRow(
                title = stringResource(R.string.label_auto_listen),
                checked = settings.autoListenAfterReply,
                accent = primaryAccent,
                onCheckedChange = onAutoListenChange,
                tag = "toggle_auto_listen",
            )
            SettingToggleRow(
                title = stringResource(R.string.label_rgb_edge_glow),
                checked = settings.rgbEdgeGlowEnabled,
                accent = primaryAccent,
                onCheckedChange = onRgbGlowChange,
                tag = "toggle_rgb_glow",
            )

            // Speech Rate & Pitch Sliders
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.label_speech_speed),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "${((settings.speechRateMultiplier * 100f).roundToInt())}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryAccent,
                    )
                }
                Slider(
                    value = settings.speechRateMultiplier,
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.70f..1.40f,
                    colors = SliderDefaults.colors(
                        thumbColor = primaryAccent,
                        activeTrackColor = primaryAccent,
                    ),
                    modifier = Modifier.testTag("slider_speech_rate"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.label_speech_pitch),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val pct = (settings.pitchOffset * 100f).roundToInt()
                    Text(
                        text = if (pct >= 0) "+$pct%" else "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryAccent,
                    )
                }
                Slider(
                    value = settings.pitchOffset,
                    onValueChange = onPitchOffsetChange,
                    valueRange = -0.30f..0.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = primaryAccent,
                        activeTrackColor = primaryAccent,
                    ),
                    modifier = Modifier.testTag("slider_pitch_offset"),
                )
            }

            // Installed TTS Voices Selector
            if (availableVoices.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.label_device_voices),
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryAccent,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = settings.selectedVoiceName == null,
                                onClick = { onVoiceSelected(null) },
                                label = { Text(stringResource(R.string.label_auto_voice)) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryAccent.copy(alpha = 0.24f),
                                ),
                            )
                        }
                        items(availableVoices, key = { it.name }) { voice ->
                            FilterChip(
                                selected = settings.selectedVoiceName == voice.name,
                                onClick = { onVoiceSelected(voice.name) },
                                label = { Text(voice.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryAccent.copy(alpha = 0.24f),
                                ),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ObsidianGlassBorder)

            // Quick single-line command input (useful when mic unavailable on emulator; main HUD stays 100% voice-only)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = testPrompt,
                    onValueChange = { testPrompt = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.label_test_voice_prompt),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryAccent,
                        unfocusedBorderColor = ObsidianGlassBorder,
                        focusedContainerColor = ObsidianSurfaceHigh,
                        unfocusedContainerColor = ObsidianSurfaceHigh,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_command_input"),
                )
                IconButton(
                    onClick = {
                        if (testPrompt.isNotBlank()) {
                            onSubmitTextCommand(testPrompt)
                            testPrompt = ""
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(primaryAccent)
                        .testTag("settings_command_send"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.label_send_command),
                        tint = ObsidianVoid,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("settings_close_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianSurfaceHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.label_close))
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = accent,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceHigh)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

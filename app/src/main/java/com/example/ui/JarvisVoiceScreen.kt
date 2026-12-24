package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.HearingDisabled
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AiCharacter
import com.example.model.CharacterCatalog
import com.example.model.PunjabiScriptMode
import com.example.model.VoiceGender
import com.example.ui.components.RgbEdgeGlow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.VoiceEqualizerBars
import com.example.ui.components.VoiceReactorOrb
import com.example.ui.components.VoiceSettingsSheet
import com.example.ui.theme.GurmukhiFontFamily
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusError
import com.example.voice.ParsedAction

@Composable
fun JarvisVoiceScreen(
    uiState: JarvisUiState,
    onRequestMicPermission: () -> Unit,
    onOrbClick: () -> Unit,
    onSelectCharacter: (Int) -> Unit,
    onCycleCharacter: (Int) -> Unit,
    onToggleWakeMode: (Boolean) -> Unit,
    onOpenSettings: (Boolean) -> Unit,
    onScriptModeChange: (PunjabiScriptMode) -> Unit,
    onAutoListenChange: (Boolean) -> Unit,
    onRgbGlowChange: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onPitchOffsetChange: (Float) -> Unit,
    onVoiceSelected: (String?) -> Unit,
    onQuickAction: (ParsedAction) -> Unit,
    onToggleTorch: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
) {
    val character = uiState.activeCharacter
    val primaryAccent by animateColorAsState(
        targetValue = character.primaryColor,
        animationSpec = tween(420),
        label = "primary_accent",
    )
    val secondaryAccent by animateColorAsState(
        targetValue = character.secondaryColor,
        animationSpec = tween(420),
        label = "secondary_accent",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            ExpandedVoiceStage(
                uiState = uiState,
                primaryAccent = primaryAccent,
                secondaryAccent = secondaryAccent,
                onRequestMicPermission = onRequestMicPermission,
                onOrbClick = onOrbClick,
                onSelectCharacter = onSelectCharacter,
                onCycleCharacter = onCycleCharacter,
                onToggleWakeMode = onToggleWakeMode,
                onOpenSettings = onOpenSettings,
            )
        } else {
            CompactVoiceStage(
                uiState = uiState,
                primaryAccent = primaryAccent,
                secondaryAccent = secondaryAccent,
                onRequestMicPermission = onRequestMicPermission,
                onOrbClick = onOrbClick,
                onSelectCharacter = onSelectCharacter,
                onCycleCharacter = onCycleCharacter,
                onToggleWakeMode = onToggleWakeMode,
                onOpenSettings = onOpenSettings,
            )
        }

        // Full-screen animated RGB glowing edge lights
        RgbEdgeGlow(
            enabled = uiState.settings.rgbEdgeGlowEnabled,
            phase = uiState.phase,
            primaryAccent = primaryAccent,
            secondaryAccent = secondaryAccent,
            amplitude = uiState.amplitude,
            modifier = Modifier.fillMaxSize(),
        )
    }

    if (uiState.isSettingsOpen) {
        VoiceSettingsSheet(
            settings = uiState.settings,
            availableVoices = uiState.availableVoices,
            activeVoiceLabel = uiState.activeVoiceLabel,
            torchEnabled = uiState.torchEnabled,
            primaryAccent = primaryAccent,
            onDismiss = { onOpenSettings(false) },
            onScriptModeChange = onScriptModeChange,
            onWakeModeChange = onToggleWakeMode,
            onAutoListenChange = onAutoListenChange,
            onRgbGlowChange = onRgbGlowChange,
            onSpeechRateChange = onSpeechRateChange,
            onPitchOffsetChange = onPitchOffsetChange,
            onVoiceSelected = onVoiceSelected,
            onQuickAction = onQuickAction,
            onToggleTorch = onToggleTorch,
            onSubmitTextCommand = onSubmitTextCommand,
        )
    }
}

@Composable
private fun CompactVoiceStage(
    uiState: JarvisUiState,
    primaryAccent: Color,
    secondaryAccent: Color,
    onRequestMicPermission: () -> Unit,
    onOrbClick: () -> Unit,
    onSelectCharacter: (Int) -> Unit,
    onCycleCharacter: (Int) -> Unit,
    onToggleWakeMode: (Boolean) -> Unit,
    onOpenSettings: (Boolean) -> Unit,
) {
    val character = uiState.activeCharacter
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(character.number) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum < -95f) onCycleCharacter(1)
                        else if (dragAccum > 95f) onCycleCharacter(-1)
                        dragAccum = 0f
                    },
                )
            },
    ) {
        // Full-body standing holographic character stage
        CharacterPortraitBackdrop(
            character = character,
            primaryAccent = primaryAccent,
            secondaryAccent = secondaryAccent,
            isActive = uiState.phase == VoicePhase.SPEAKING || uiState.phase == VoicePhase.LISTENING,
            modifier = Modifier.fillMaxSize(),
        )

        // Foreground HUD overlay (Voice-only, ZERO chat stream!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HudTopBar(
                character = character,
                phase = uiState.phase,
                wakeEnabled = uiState.settings.wakeModeEnabled,
                primaryAccent = primaryAccent,
                onToggleWake = { onToggleWakeMode(!uiState.settings.wakeModeEnabled) },
                onOpenSettings = { onOpenSettings(true) },
            )

            ActionConfirmationBadge(
                badge = uiState.lastActionBadge,
                primaryAccent = primaryAccent,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserTranscriptPill(
                    transcript = uiState.userTranscript,
                    visible = uiState.userTranscript.isNotBlank() &&
                        (uiState.phase == VoicePhase.LISTENING || uiState.phase == VoicePhase.THINKING),
                    secondaryAccent = secondaryAccent,
                )

                LiveSpokenCaptionCard(
                    captionText = uiState.errorMessage ?: uiState.captionText,
                    isError = uiState.errorMessage != null,
                    scriptMode = uiState.settings.scriptMode,
                    primaryAccent = primaryAccent,
                    secondaryAccent = secondaryAccent,
                    phase = uiState.phase,
                    amplitude = uiState.amplitude,
                )

                if (!uiState.hasMicPermission) {
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryAccent,
                            contentColor = ObsidianVoid,
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("grant_mic_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.label_grant_mic),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                } else {
                    if (uiState.phase == VoicePhase.IDLE || uiState.phase == VoicePhase.WAKE_LISTENING) {
                        Text(
                            text = stringResource(R.string.label_tap_to_speak) + " • Switch 1–7",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextMuted,
                            maxLines = 1,
                        )
                    }
                    VoiceReactorOrb(
                        phase = uiState.phase,
                        amplitude = uiState.amplitude,
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        onClick = onOrbClick,
                    )
                }

                CharacterNumberDock(
                    activeNumber = character.number,
                    onSelect = onSelectCharacter,
                )
            }
        }
    }
}

@Composable
private fun ExpandedVoiceStage(
    uiState: JarvisUiState,
    primaryAccent: Color,
    secondaryAccent: Color,
    onRequestMicPermission: () -> Unit,
    onOrbClick: () -> Unit,
    onSelectCharacter: (Int) -> Unit,
    onCycleCharacter: (Int) -> Unit,
    onToggleWakeMode: (Boolean) -> Unit,
    onOpenSettings: (Boolean) -> Unit,
) {
    val character = uiState.activeCharacter
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                .pointerInput(character.number) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                        onDragEnd = {
                            if (dragAccum < -95f) onCycleCharacter(1)
                            else if (dragAccum > 95f) onCycleCharacter(-1)
                            dragAccum = 0f
                        },
                    )
                },
        ) {
            CharacterPortraitBackdrop(
                character = character,
                primaryAccent = primaryAccent,
                secondaryAccent = secondaryAccent,
                isActive = uiState.phase == VoicePhase.SPEAKING || uiState.phase == VoicePhase.LISTENING,
                modifier = Modifier.fillMaxSize(),
            )
            ActionConfirmationBadge(
                badge = uiState.lastActionBadge,
                primaryAccent = primaryAccent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            )
            StatusPillBadge(
                phase = uiState.phase,
                accent = primaryAccent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
            )
        }

        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HudTopBar(
                character = character,
                phase = uiState.phase,
                wakeEnabled = uiState.settings.wakeModeEnabled,
                primaryAccent = primaryAccent,
                onToggleWake = { onToggleWakeMode(!uiState.settings.wakeModeEnabled) },
                onOpenSettings = { onOpenSettings(true) },
            )

            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                UserTranscriptPill(
                    transcript = uiState.userTranscript,
                    visible = uiState.userTranscript.isNotBlank() &&
                        (uiState.phase == VoicePhase.LISTENING || uiState.phase == VoicePhase.THINKING),
                    secondaryAccent = secondaryAccent,
                )

                LiveSpokenCaptionCard(
                    captionText = uiState.errorMessage ?: uiState.captionText,
                    isError = uiState.errorMessage != null,
                    scriptMode = uiState.settings.scriptMode,
                    primaryAccent = primaryAccent,
                    secondaryAccent = secondaryAccent,
                    phase = uiState.phase,
                    amplitude = uiState.amplitude,
                )

                if (!uiState.hasMicPermission) {
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryAccent,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.label_grant_mic))
                    }
                } else {
                    VoiceReactorOrb(
                        phase = uiState.phase,
                        amplitude = uiState.amplitude,
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        onClick = onOrbClick,
                    )
                }
            }

            CharacterNumberDock(
                activeNumber = character.number,
                onSelect = onSelectCharacter,
            )
        }
    }
}

@Composable
private fun ActionConfirmationBadge(
    badge: String?,
    primaryAccent: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = badge != null,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier,
    ) {
        badge?.let {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primaryAccent.copy(alpha = 0.24f))
                    .border(1.dp, primaryAccent, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = HudTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun UserTranscriptPill(
    transcript: String,
    visible: Boolean,
    secondaryAccent: Color,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Text(
            text = "\"$transcript\"",
            style = MaterialTheme.typography.bodyMedium,
            color = secondaryAccent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianGlass)
                .border(1.dp, secondaryAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun CharacterPortraitBackdrop(
    character: AiCharacter,
    primaryAccent: Color,
    secondaryAccent: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "portrait_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 2200 else 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_y",
    )

    Box(modifier = modifier.background(ObsidianVoid)) {
        // Radial neon aura behind the standing hologram
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = if (isActive) 0.30f else 0.17f),
                            secondaryAccent.copy(alpha = if (isActive) 0.12f else 0.05f),
                            Color.Transparent,
                        ),
                        radius = 880f,
                    ),
                ),
        )

        // Glowing holographic floor ring beneath standing character
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 180.dp),
        ) {
            val ovalW = size.width * 0.72f
            val ovalH = 38.dp.toPx()
            val left = (size.width - ovalW) / 2f
            val top = (size.height - ovalH) / 2f
            drawOval(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, primaryAccent.copy(alpha = 0.55f), secondaryAccent.copy(alpha = 0.55f), Color.Transparent),
                ),
                topLeft = Offset(left, top),
                size = Size(ovalW, ovalH),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawOval(
                brush = Brush.radialGradient(
                    listOf(primaryAccent.copy(alpha = if (isActive) 0.28f else 0.14f), Color.Transparent),
                ),
                topLeft = Offset(left + 12.dp.toPx(), top - 6.dp.toPx()),
                size = Size(ovalW - 24.dp.toPx(), ovalH + 12.dp.toPx()),
            )
        }

        val isPreview = LocalInspectionMode.current
        AnimatedContent(
            targetState = character,
            transitionSpec = {
                (fadeIn(tween(380)) + scaleIn(initialScale = 0.94f, animationSpec = tween(380)))
                    .togetherWith(fadeOut(tween(260)))
            },
            label = "portrait_swap",
            modifier = Modifier
                .fillMaxSize()
                .offset(y = floatOffset.dp),
        ) { target ->
            val previewPainter = if (isPreview) painterResource(target.portraitRes) else null
            val portraitCd = stringResource(R.string.cd_character_portrait, target.name)
            AsyncImage(
                model = target.portraitRes,
                contentDescription = portraitCd,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Fit,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, bottom = 148.dp),
            )
        }

        // Top & bottom obsidian gradient scrims for crisp HUD contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianVoid.copy(alpha = 0.88f), Color.Transparent),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianVoid.copy(alpha = 0.78f),
                            ObsidianVoid,
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun HudTopBar(
    character: AiCharacter,
    phase: VoicePhase,
    wakeEnabled: Boolean,
    primaryAccent: Color,
    onToggleWake: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "0${character.number}",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = primaryAccent,
                )
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = HudTextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = character.punjabiName,
                    fontFamily = GurmukhiFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = primaryAccent.copy(alpha = 0.9f),
                    maxLines = 1,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPillBadge(phase = phase, accent = primaryAccent)
                Text(
                    text = if (character.gender == VoiceGender.FEMALE) {
                        stringResource(R.string.label_gender_female)
                    } else {
                        stringResource(R.string.label_gender_male)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextSecondary,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleWake,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (wakeEnabled) primaryAccent.copy(alpha = 0.24f) else ObsidianGlass)
                    .border(
                        width = 1.dp,
                        color = if (wakeEnabled) primaryAccent else ObsidianGlassBorder,
                        shape = CircleShape,
                    )
                    .testTag("wake_toggle_button"),
            ) {
                Icon(
                    imageVector = if (wakeEnabled) Icons.Filled.Hearing else Icons.Filled.HearingDisabled,
                    contentDescription = stringResource(R.string.cd_wake_toggle),
                    tint = if (wakeEnabled) primaryAccent else HudTextSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianGlass)
                    .border(1.dp, ObsidianGlassBorder, CircleShape)
                    .testTag("voice_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = stringResource(R.string.cd_settings_button),
                    tint = HudTextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun LiveSpokenCaptionCard(
    captionText: String,
    isError: Boolean,
    scriptMode: PunjabiScriptMode,
    primaryAccent: Color,
    secondaryAccent: Color,
    phase: VoicePhase,
    amplitude: Float,
) {
    val borderColor = if (isError) StatusError else primaryAccent.copy(alpha = 0.48f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianGlass)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VoiceEqualizerBars(
            active = phase == VoicePhase.SPEAKING || phase == VoicePhase.LISTENING || phase == VoicePhase.THINKING,
            amplitude = amplitude,
            primaryAccent = primaryAccent,
            secondaryAccent = secondaryAccent,
        )
        Text(
            text = captionText,
            fontFamily = if (scriptMode == PunjabiScriptMode.GURMUKHI && !isError) {
                GurmukhiFontFamily
            } else {
                SpaceGroteskFontFamily
            },
            fontWeight = FontWeight.Medium,
            fontSize = if (isError) 14.sp else 17.sp,
            lineHeight = if (isError) 20.sp else 26.sp,
            color = if (isError) StatusError else HudTextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("live_spoken_caption"),
        )
    }
}

@Composable
private fun CharacterNumberDock(
    activeNumber: Int,
    onSelect: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeNumber) {
        listState.animateScrollToItem((activeNumber - 1).coerceIn(0, 6))
    }

    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("character_dock"),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        items(CharacterCatalog.all, key = { it.number }) { item ->
            val selected = item.number == activeNumber
            val cdLabel = stringResource(R.string.cd_character_badge, item.number, item.name)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) item.primaryColor.copy(alpha = 0.22f) else ObsidianGlass,
                    )
                    .border(
                        width = if (selected) 1.6.dp else 1.dp,
                        color = if (selected) item.primaryColor else ObsidianGlassBorder,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onSelect(item.number) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .semantics { contentDescription = cdLabel }
                    .testTag("char_pill_${item.number}"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) item.primaryColor else Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.number.toString(),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (selected) ObsidianVoid else HudTextPrimary,
                    )
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) HudTextPrimary else HudTextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

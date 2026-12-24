package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.VoicePhase
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RgbViolet
import com.example.ui.theme.StatusError
import kotlin.math.sin

@Composable
fun VoiceReactorOrb(
    phase: VoicePhase,
    amplitude: Float,
    primaryAccent: Color,
    secondaryAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.THINKING -> 1200
                    VoicePhase.SPEAKING -> 2400
                    VoicePhase.LISTENING -> 2800
                    else -> 8000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_angle",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_pulse",
    )

    val ampScale by animateFloatAsState(
        targetValue = 1f + amplitude.coerceIn(0f, 1f) * 0.18f,
        animationSpec = spring(stiffness = 300f, dampingRatio = 0.6f),
        label = "orb_amp_scale",
    )

    val activeColor = when (phase) {
        VoicePhase.ERROR -> StatusError
        VoicePhase.THINKING -> RgbViolet
        else -> primaryAccent
    }
    val cdText = stringResource(R.string.cd_mic_button)

    Box(
        modifier = modifier
            .size(92.dp)
            .semantics { contentDescription = cdText }
            .testTag("voice_orb_button"),
        contentAlignment = Alignment.Center,
    ) {
        // Outer spinning holographic arcs
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(if (phase == VoicePhase.IDLE) pulse else ampScale),
        ) {
            val strokeW = 3.dp.toPx()
            val pad = 4.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = if (phase == VoicePhase.IDLE) 0.16f else 0.36f),
                        Color.Transparent,
                    ),
                ),
                radius = size.minDimension / 2f,
            )

            rotate(angle) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(activeColor, secondaryAccent, Color.Transparent, activeColor)),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
            }
            rotate(-angle * 1.4f) {
                drawArc(
                    color = secondaryAccent.copy(alpha = 0.65f),
                    startAngle = 40f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(pad + 6.dp.toPx(), pad + 6.dp.toPx()),
                    size = Size(arcSize.width - 12.dp.toPx(), arcSize.height - 12.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Tactile core button (>= 48.dp guaranteed at 66.dp)
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = when (phase) {
                            VoicePhase.SPEAKING, VoicePhase.LISTENING -> listOf(activeColor, secondaryAccent)
                            VoicePhase.THINKING -> listOf(RgbViolet, primaryAccent)
                            VoicePhase.ERROR -> listOf(StatusError, secondaryAccent)
                            else -> listOf(activeColor.copy(alpha = 0.92f), ObsidianVoid)
                        },
                    ),
                )
                .border(
                    width = 1.5.dp,
                    color = Color.White.copy(alpha = 0.45f),
                    shape = CircleShape,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = Color.White),
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (phase) {
                    VoicePhase.SPEAKING -> Icons.Filled.Stop
                    VoicePhase.THINKING -> Icons.Filled.GraphicEq
                    else -> Icons.Filled.Mic
                },
                contentDescription = null,
                tint = if (phase == VoicePhase.IDLE || phase == VoicePhase.WAKE_LISTENING) {
                    Color.White
                } else {
                    ObsidianVoid
                },
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
fun VoiceEqualizerBars(
    active: Boolean,
    amplitude: Float,
    primaryAccent: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eq")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "eq_phase",
    )

    Row(
        modifier = modifier.height(26.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val barCount = 9
        for (i in 0 until barCount) {
            val factor = if (active) {
                val wave = ((sin(phase + i * 0.72f) + 1f) * 0.5f)
                (0.25f + wave * (0.45f + amplitude * 0.55f)).coerceIn(0.18f, 1f)
            } else {
                0.16f + (if (i == barCount / 2) 0.14f else 0.04f)
            }
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height((24f * factor).dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(primaryAccent, secondaryAccent),
                        ),
                    ),
            )
        }
    }
}

@Composable
fun StatusPillBadge(
    phase: VoicePhase,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val label = when (phase) {
        VoicePhase.IDLE -> stringResource(R.string.status_idle)
        VoicePhase.WAKE_LISTENING -> stringResource(R.string.status_wake_listening)
        VoicePhase.LISTENING -> stringResource(R.string.status_listening)
        VoicePhase.THINKING -> stringResource(R.string.status_thinking)
        VoicePhase.SPEAKING -> stringResource(R.string.status_speaking)
        VoicePhase.ERROR -> stringResource(R.string.status_error)
    }
    val dotColor = when (phase) {
        VoicePhase.ERROR -> StatusError
        VoicePhase.IDLE -> accent.copy(alpha = 0.65f)
        else -> accent
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ObsidianGlass)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

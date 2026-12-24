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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.VoicePhase
import com.example.ui.theme.RgbBlue
import com.example.ui.theme.RgbCyan
import com.example.ui.theme.RgbLime
import com.example.ui.theme.RgbMagenta
import com.example.ui.theme.RgbViolet
import com.example.ui.theme.StatusError

@Composable
fun RgbEdgeGlow(
    enabled: Boolean,
    phase: VoicePhase,
    primaryAccent: Color,
    secondaryAccent: Color,
    amplitude: Float,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return

    val infiniteTransition = rememberInfiniteTransition(label = "rgb_edge")
    val spinDuration = when (phase) {
        VoicePhase.THINKING -> 1400
        VoicePhase.SPEAKING -> 2200
        VoicePhase.LISTENING -> 2600
        VoicePhase.WAKE_LISTENING -> 5000
        VoicePhase.ERROR -> 1600
        VoicePhase.IDLE -> 7000
    }
    val phaseShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = spinDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rgb_shift",
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rgb_breathe",
    )

    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.65f),
        label = "rgb_amp",
    )

    val baseIntensity = when (phase) {
        VoicePhase.SPEAKING -> 0.85f + smoothAmp * 0.15f
        VoicePhase.LISTENING -> 0.82f + smoothAmp * 0.18f
        VoicePhase.THINKING -> 0.90f
        VoicePhase.WAKE_LISTENING -> 0.55f * breathe
        VoicePhase.ERROR -> 0.88f * breathe
        VoicePhase.IDLE -> 0.42f * breathe
    }

    val palette = if (phase == VoicePhase.ERROR) {
        listOf(StatusError, secondaryAccent, StatusError, primaryAccent, StatusError)
    } else {
        listOf(primaryAccent, RgbCyan, RgbViolet, RgbMagenta, secondaryAccent, RgbLime, RgbBlue, primaryAccent)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shiftX = (phaseShift * 2f - 1f) * w * 0.5f

        val sweepBrush = Brush.linearGradient(
            colors = palette,
            start = Offset(shiftX, 0f),
            end = Offset(w + shiftX, h),
        )
        val reverseBrush = Brush.linearGradient(
            colors = palette.reversed(),
            start = Offset(w - shiftX, 0f),
            end = Offset(-shiftX, h),
        )

        val outerThickness = (18.dp.toPx() + smoothAmp * 16.dp.toPx()) * baseIntensity
        val midThickness = 8.dp.toPx() + smoothAmp * 6.dp.toPx()
        val crispThickness = 2.6.dp.toPx() + smoothAmp * 1.4.dp.toPx()
        val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())

        // Outer ambient inward halo
        drawRoundRect(
            brush = sweepBrush,
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = corner,
            alpha = 0.20f * baseIntensity,
            style = Stroke(width = outerThickness),
        )

        // Mid neon glow
        drawRoundRect(
            brush = reverseBrush,
            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
            size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
            cornerRadius = corner,
            alpha = 0.46f * baseIntensity,
            style = Stroke(width = midThickness),
        )

        // Crisp high-voltage RGB rim line
        drawRoundRect(
            brush = sweepBrush,
            topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
            size = Size(w - 3.dp.toPx(), h - 3.dp.toPx()),
            cornerRadius = corner,
            alpha = (0.78f + smoothAmp * 0.22f).coerceIn(0f, 1f),
            style = Stroke(width = crispThickness),
        )

        // Corner bloom nodes for futuristic monitor look
        val bloomRadius = (w * 0.42f) * (0.85f + smoothAmp * 0.25f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryAccent.copy(alpha = 0.28f * baseIntensity), Color.Transparent),
                center = Offset(0f, 0f),
                radius = bloomRadius,
            ),
            radius = bloomRadius,
            center = Offset(0f, 0f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryAccent.copy(alpha = 0.26f * baseIntensity), Color.Transparent),
                center = Offset(w, 0f),
                radius = bloomRadius,
            ),
            radius = bloomRadius,
            center = Offset(w, 0f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(RgbMagenta.copy(alpha = 0.20f * baseIntensity), Color.Transparent),
                center = Offset(0f, h),
                radius = bloomRadius,
            ),
            radius = bloomRadius,
            center = Offset(0f, h),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryAccent.copy(alpha = 0.24f * baseIntensity), Color.Transparent),
                center = Offset(w, h),
                radius = bloomRadius,
            ),
            radius = bloomRadius,
            center = Offset(w, h),
        )
    }
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun JarvisVoiceTheme(
    accentPrimary: Color = JarvisPrimary,
    accentSecondary: Color = JarvisSecondary,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentPrimary,
        onPrimary = ObsidianVoid,
        secondary = accentSecondary,
        onSecondary = ObsidianVoid,
        tertiary = RgbViolet,
        background = ObsidianVoid,
        onBackground = HudTextPrimary,
        surface = ObsidianSurface,
        onSurface = HudTextPrimary,
        surfaceVariant = ObsidianSurfaceHigh,
        onSurfaceVariant = HudTextSecondary,
        outline = ObsidianGlassBorder,
        error = StatusError,
        onError = ObsidianVoid,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content,
    )
}

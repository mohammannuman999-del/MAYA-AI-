package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VexaraDarkColorScheme = darkColorScheme(
    primary = CyanCore,
    onPrimary = AbyssalBlack,
    primaryContainer = CobaltBlue,
    onPrimaryContainer = TextStarlight,
    secondary = NeonViolet,
    onSecondary = AbyssalBlack,
    secondaryContainer = DeepViolet,
    onSecondaryContainer = TextStarlight,
    tertiary = NeonOrange,
    onTertiary = AbyssalBlack,
    background = AbyssalBlack,
    onBackground = TextStarlight,
    surface = ObsidianSurface,
    onSurface = TextStarlight,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextLavender,
    outline = BorderCyanGlow,
    outlineVariant = BorderVioletGlow,
    error = CoralAlert,
    onError = AbyssalBlack,
)

private val VexaraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun VexaraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VexaraDarkColorScheme,
        typography = VexaraTypography,
        shapes = VexaraShapes,
        content = content,
    )
}

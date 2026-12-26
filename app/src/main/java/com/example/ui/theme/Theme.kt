package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowFireDarkColorScheme = darkColorScheme(
    primary = TacticalAmber,
    onPrimary = ObsidianBg,
    primaryContainer = SlateSurfaceElevated,
    onPrimaryContainer = TacticalGold,
    secondary = TacticalCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = SlateSurfaceVariant,
    onSecondaryContainer = TacticalCyan,
    tertiary = TacticalGold,
    onTertiary = ObsidianBg,
    error = TacticalCrimson,
    onError = InkLight,
    background = ObsidianBg,
    onBackground = InkLight,
    surface = SlateSurface,
    onSurface = InkLight,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = SteelBorder,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun ShadowFireTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ShadowFireDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BattlezoneDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = NeonMagentaContainer,
    onSecondaryContainer = NeonMagenta,
    tertiary = CyberLime,
    onTertiary = ObsidianBg,
    tertiaryContainer = CyberLimeContainer,
    onTertiaryContainer = CyberLime,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = NeonBorder,
    outlineVariant = OutlineSubtle,
    error = AlertRed,
    onError = ObsidianBg
)

private val BattlezoneShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BattlezoneTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BattlezoneDarkColorScheme,
        typography = BattlezoneTypography,
        shapes = BattlezoneShapes,
        content = content
    )
}

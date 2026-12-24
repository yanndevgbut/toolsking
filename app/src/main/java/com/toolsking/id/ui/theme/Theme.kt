package com.toolsking.id.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ToolsKingScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    primaryContainer = InkSoft,
    onPrimaryContainer = Gold,
    secondary = GoldDeep,
    onSecondary = Ink,
    tertiary = Gold,
    onTertiary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = InkElevated,
    onSurface = TextPrimary,
    surfaceVariant = InkSoft,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = InkElevated,
    surfaceContainerHigh = InkSoft,
    surfaceContainerLow = InkElevated,
    outline = HairlineStrong,
    outlineVariant = Hairline,
    error = Danger,
    onError = Ink
)

@Composable
fun ToolsKingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ToolsKingScheme,
        typography = Typography,
        content = content
    )
}

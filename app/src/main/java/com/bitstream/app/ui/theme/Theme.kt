package com.bitstream.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BitDarkColors = darkColorScheme(
    primary = BitBlue,
    onPrimary = Ink,
    primaryContainer = BitBlueDim,
    onPrimaryContainer = CloudWhite,
    secondary = BitCyan,
    onSecondary = Ink,
    tertiary = BitViolet,
    onTertiary = Ink,
    background = Ink,
    onBackground = CloudWhite,
    surface = InkSurface,
    onSurface = CloudWhite,
    surfaceVariant = InkSurfaceVariant,
    onSurfaceVariant = CloudMuted,
    outline = InkOutline,
    outlineVariant = InkOutline,
    error = BitMagenta,
    onError = Ink
)

@Composable
fun BitstreamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BitDarkColors,
        typography = BitTypography,
        shapes = BitShapes,
        content = content
    )
}

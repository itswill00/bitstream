package com.bitstream.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.ui.tv.LocalIsTv

/**
 * The app's single dark scheme, with **every** Material 3 role pinned.
 *
 * Unset roles fall back to Material's baseline palette, which differs between
 * Material versions and carries a purple tint, so a component that reached for
 * one of them (a card, an elevated surface, a bottom sheet) could come out a
 * different shade than the rest of the app. Pinning them all keeps every surface
 * on the same greys on every device.
 *
 * `surfaceTint` is transparent on purpose: Material 3 tints elevated surfaces
 * with it, and with the monochrome accent (near-white primary) that overlay made
 * cards lighter the higher they sat. With flat, explicit surfaces instead, a card
 * is the same grey everywhere.
 */
private fun bitDarkColors(palette: AccentPalette) = darkColorScheme(
    primary = palette.primary,
    onPrimary = Ink,
    primaryContainer = BitBlueDim,
    onPrimaryContainer = CloudWhite,
    inversePrimary = Ink,
    secondary = palette.accent,
    onSecondary = Ink,
    secondaryContainer = InkSurfaceVariant,
    onSecondaryContainer = CloudWhite,
    tertiary = palette.tertiary,
    onTertiary = Ink,
    tertiaryContainer = InkSurfaceVariant,
    onTertiaryContainer = CloudWhite,
    background = Ink,
    onBackground = CloudWhite,
    surface = InkSurface,
    onSurface = CloudWhite,
    surfaceVariant = InkSurfaceVariant,
    onSurfaceVariant = CloudMuted,
    surfaceTint = Color.Transparent,
    surfaceBright = InkSurfaceVariant,
    surfaceDim = Ink,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkSurfaceVariant,
    surfaceContainerHigh = InkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF22252E),
    inverseSurface = CloudWhite,
    inverseOnSurface = Ink,
    outline = InkOutline,
    outlineVariant = InkOutline,
    scrim = Color.Black,
    // Errors must not read like ordinary text on the dark surfaces.
    error = Color(0xFFFF8A80),
    onError = Ink,
    errorContainer = Color(0xFF3D2222),
    onErrorContainer = Color(0xFFF2F2F2)
)

@Composable
fun BitstreamTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val revision = InterfacePrefs.revision
    val accentIndex = remember(revision) { InterfacePrefs.accentColor(context) }
    val palette = AccentState.palette(accentIndex)
    SideEffect { AccentState.apply(accentIndex) }
    MaterialTheme(
        colorScheme = remember(palette) { bitDarkColors(palette) },
        typography = if (LocalIsTv.current) TvTypography else BitTypography,
        shapes = BitShapes,
        content = content
    )
}

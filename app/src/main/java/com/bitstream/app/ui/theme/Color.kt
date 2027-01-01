package com.bitstream.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Brand: the mark and the launcher keep their identity, so these stay colourful. */
val BrandBlue = Color(0xFF5B8CFF)
val BrandCyan = Color(0xFF22D3EE)
val BrandViolet = Color(0xFFA78BFA)

/** Selectable accent palettes, in the order shown in Interface settings. */
data class AccentPalette(
    val accent: Color,
    val primary: Color,
    val tertiary: Color
)

/**
 * Holds the active accent. [BitCyan] and friends are getters backed by these
 * snapshot states, so changing the accent in settings recolours the app without
 * a restart. White keeps the original monochrome look.
 */
object AccentState {
    private val palettes = listOf(
        AccentPalette(Color(0xFFFFFFFF), Color(0xFFE8E8E8), Color(0xFFBDBDBD)),
        AccentPalette(Color(0xFFF5D547), Color(0xFFF5D547), Color(0xFFE6C200)),
        AccentPalette(Color(0xFF22D3EE), Color(0xFF22D3EE), Color(0xFF67E8F9)),
        AccentPalette(Color(0xFF4ADE80), Color(0xFF4ADE80), Color(0xFF86EFAC)),
        AccentPalette(Color(0xFFF472B6), Color(0xFFF472B6), Color(0xFFF9A8D4)),
        AccentPalette(Color(0xFFFB923C), Color(0xFFFB923C), Color(0xFFFDBA74))
    )
    val count: Int get() = palettes.size
    var index by mutableIntStateOf(0)
        private set
    var accent by mutableStateOf(palettes[0].accent)
        private set
    var primary by mutableStateOf(palettes[0].primary)
        private set
    var tertiary by mutableStateOf(palettes[0].tertiary)
        private set

    fun palette(index: Int): AccentPalette = palettes[index.coerceIn(0, palettes.lastIndex)]

    fun apply(index: Int) {
        val i = index.coerceIn(0, palettes.lastIndex)
        val p = palettes[i]
        this.index = i
        accent = p.accent
        primary = p.primary
        tertiary = p.tertiary
    }
}

val BitBlue: Color get() = AccentState.primary
val BitCyan: Color get() = AccentState.accent
val BitViolet: Color get() = AccentState.tertiary
val BitMagenta: Color get() = AccentState.primary
val BitBlueDim = Color(0xFF2A2A2A)

/** Surfaces (dark-first) */
val Ink = Color(0xFF0B0D12)
val InkSurface = Color(0xFF12141A)
val InkSurfaceVariant = Color(0xFF1A1D26)
val InkOutline = Color(0xFF2A2E3A)

/** Text */
val CloudWhite = Color(0xFFE6E9F0)
val CloudMuted = Color(0xFF9AA0AE)
val CloudFaint = Color(0xFF80889A)
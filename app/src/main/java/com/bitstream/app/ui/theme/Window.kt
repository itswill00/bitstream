package com.bitstream.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Size-aware layout values shared by every screen.
 *
 * The app is touch-first, but a phone rotated to landscape is only around 360 to
 * 430 dp tall. A portrait layout that spends 120 dp of that height on a heading
 * and a hero leaves almost nothing for the catalog. These values let a screen
 * switch to a denser chrome without duplicating the breakpoints in every file.
 */
@Immutable
data class BitWindow(
    val width: Dp,
    val height: Dp,
    val isLandscape: Boolean,
    val isWide: Boolean,
    val isExpanded: Boolean,
    val isShort: Boolean,
    val isCompactLandscape: Boolean,
    val isTwoPane: Boolean,
    val pagePadding: Dp,
    /**
     * Page padding for reading/settings content. On a very wide window this
     * grows past [pagePadding] so the content centres at about 760 dp wide
     * instead of stretching full bleed; on phones it equals [pagePadding].
     */
    val contentPadding: Dp,
    val bottomPadding: Dp
) {
    companion object {
        fun from(widthDp: Int, heightDp: Int): BitWindow {
            val width = widthDp.coerceAtLeast(1)
            val height = heightDp.coerceAtLeast(1)
            val landscape = width > height
            val basePadding = when {
                width >= 1200 -> 40.dp
                width >= 840 -> 32.dp
                width >= 600 -> 24.dp
                else -> 20.dp
            }
            return BitWindow(
                width = width.dp,
                height = height.dp,
                isLandscape = landscape,
                isWide = width >= 600,
                isExpanded = width >= 840,
                // A phone in landscape is short even though it is wide. Tablets
                // and desktop windows keep their normal vertical rhythm.
                isShort = height < 480,
                isCompactLandscape = landscape && height < 520,
                // Only give two panes to a window that can hold both without
                // squeezing the content into phone-width columns.
                isTwoPane = landscape && width >= 900 && height >= 500,
                pagePadding = basePadding,
                contentPadding = if (width > 760) {
                    maxOf(basePadding, ((width - 760) / 2).dp)
                } else {
                    basePadding
                },
                bottomPadding = if (landscape) 96.dp else 120.dp
            )
        }
    }
}

/** Current window metrics, provided once at the Compose root. */
val LocalBitWindow = staticCompositionLocalOf { BitWindow.from(360, 640) }

@Composable
fun rememberBitWindow(): BitWindow {
    val configuration = LocalConfiguration.current
    return BitWindow.from(configuration.screenWidthDp, configuration.screenHeightDp)
}
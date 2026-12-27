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
     * grows past [pagePadding] so the content centres at about 680 dp wide
     * instead of stretching full bleed; on phones it equals [pagePadding].
     */
    val contentPadding: Dp,
    /** Width of the vertical navigation rail in landscape, 0 in portrait. */
    val navRailWidth: Dp,
    /** Bottom clearance for tab roots, which sit above the bottom navigation. */
    val bottomPadding: Dp,
    /**
     * Bottom clearance for pushed pages (detail, settings), which cover the
     * bottom navigation and only need breathing room above the system bar.
     */
    val overlayBottomPadding: Dp
) {
    companion object {
        fun from(widthDp: Int, heightDp: Int, tv: Boolean = false): BitWindow {
            val width = widthDp.coerceAtLeast(1)
            val height = heightDp.coerceAtLeast(1)
            val landscape = width > height
            // TVs can crop the picture edges, so pages keep a safe margin there.
            val basePadding = if (tv) 48.dp else when {
                width >= 1200 -> 40.dp
                width >= 840 -> 32.dp
                width >= 600 -> 24.dp
                else -> 20.dp
            }
            // Landscape moves navigation to a left rail, so the bottom
            // clearance the portrait bar needed is free again.
            val railWidth = when {
                !landscape -> 0.dp
                height < 520 -> 84.dp
                else -> 88.dp
            }
            // Centering maths run on the width left after the rail (plus its
            // 12 dp gap in MainActivity), so content stays centred in the
            // space it actually gets instead of drifting right.
            val availableWidth = if (landscape) {
                (width - (railWidth.value + 12f).toInt()).coerceAtLeast(1)
            } else {
                width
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
                contentPadding = if (availableWidth > 680) {
                    maxOf(basePadding, ((availableWidth - 680) / 2).dp)
                } else {
                    basePadding
                },
                navRailWidth = railWidth,
                bottomPadding = if (landscape) 32.dp else 120.dp,
                overlayBottomPadding = if (landscape) 28.dp else 40.dp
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
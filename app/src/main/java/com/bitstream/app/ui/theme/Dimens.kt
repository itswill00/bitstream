package com.bitstream.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.data.InterfacePrefs

/**
 * Minimum poster width for the browse grids, following Settings -> Interface.
 *
 * The grids use [androidx.compose.foundation.lazy.grid.GridCells.Adaptive] with
 * this value, so a phone lays out a few columns and a tablet or landscape window
 * fills the width with more posters instead of stretching a few oversized ones.
 */
@Composable
fun rememberPosterMinWidth(): Dp {
    val context = LocalContext.current
    val revision = InterfacePrefs.revision
    val scale = posterScale()
    return remember(revision, scale) { InterfacePrefs.posterMinWidthDp(context).dp * scale }
}

/** TV text is larger and seen from across the room, so posters are too. */
@Composable
private fun posterScale(): Float = if (LocalIsTv.current) 1.3f else 1f

/**
 * Poster width for the horizontal rows (Home, Continue watching, My list), which
 * need an explicit width instead of an adaptive grid cell. It follows the same
 * three steps as [rememberPosterMinWidth] so one setting sizes every poster row.
 */
@Composable
fun rememberPosterCardWidth(): Dp {
    val context = LocalContext.current
    val revision = InterfacePrefs.revision
    val scale = posterScale()
    return remember(revision, scale) {
        when (InterfacePrefs.posterSize(context)) {
            0 -> 112.dp
            2 -> 160.dp
            else -> 132.dp
        } * scale
    }
}
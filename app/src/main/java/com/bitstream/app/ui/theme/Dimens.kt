package com.bitstream.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Smallest acceptable poster width in the browse grids.
 *
 * The grids use [androidx.compose.foundation.lazy.grid.GridCells.Adaptive] with
 * this value, so a phone still lays out three columns, while a tablet or a
 * landscape window fills the extra width with more posters instead of stretching
 * three oversized ones.
 */
val PosterGridMinWidth = 96.dp

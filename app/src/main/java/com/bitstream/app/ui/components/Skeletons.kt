package com.bitstream.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.rememberPosterCardWidth
import com.bitstream.app.ui.theme.rememberPosterMinWidth

/**
 * Skeleton pieces that mirror the real layouts, so a loading state does not
 * reflow when the content lands: the same adaptive grid columns and row card
 * width (both from the poster size setting), the same hero height.
 */

@Composable
fun ShimmerPosterRow(count: Int = 3) {
    val width = rememberPosterCardWidth()
    val window = LocalBitWindow.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = window.pagePadding),
        horizontalArrangement = Arrangement.spacedBy(
            if (window.isCompactLandscape) 10.dp else 14.dp
        )
    ) {
        repeat(count) {
            ShimmerPosterCard(modifier = Modifier.width(width))
        }
    }
}

@Composable
fun ShimmerSectionHeader(width: Dp = 150.dp) {
    val window = LocalBitWindow.current
    ShimmerBox(
        modifier = Modifier
            .padding(start = window.pagePadding)
            .width(width)
            .height(20.dp),
        corner = 7.dp
    )
}

/** Mirrors [HomeScreen]: a hero, then poster sections. */
@Composable
fun ShimmerHomeFeed() {
    val window = LocalBitWindow.current
    // Mirror the real hero: scaled to the window height in landscape instead
    // of the portrait 500 dp, so loading does not reflow on rotation.
    val heroHeight = when {
        // The compact landscape hero is a banner, not a wall: the first row of
        // the feed has to be visible without scrolling past a portrait-sized
        // banner that happens to be wide.
        window.isCompactLandscape -> (window.height * 0.36f).coerceIn(128.dp, 200.dp)
        window.isLandscape -> (window.height * 0.58f).coerceIn(240.dp, 380.dp)
        else -> (window.height * 0.60f).coerceIn(360.dp, 500.dp)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item(key = "hero") {
            ShimmerBox(
                modifier = Modifier
                    .padding(horizontal = window.pagePadding)
                    .fillMaxWidth()
                    .height(heroHeight),
                corner = 26.dp
            )
        }
        repeat(3) { index ->
            item(key = "section-$index") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShimmerSectionHeader()
                    ShimmerPosterRow(count = 3)
                }
            }
        }
    }
}

/** Mirrors the search / library result grids, including their adaptive columns. */
@Composable
fun ShimmerGrid(count: Int = 12, bottomPadding: Dp = 120.dp) {
    val compact = LocalBitWindow.current.isCompactLandscape
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
        contentPadding = PaddingValues(bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp),
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize()
    ) {
        items(count) {
            ShimmerPosterCard(modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Mirrors the live detail page. */
@Composable
fun ShimmerDetail() {
    val window = LocalBitWindow.current
    Column(modifier = Modifier.fillMaxSize()) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    when {
                        window.isCompactLandscape -> 140.dp
                        window.isLandscape -> 200.dp
                        else -> (window.height * 0.36f).coerceIn(200.dp, 300.dp)
                    }
                ),
            corner = 0.dp
        )
        Column(
            modifier = Modifier.padding(horizontal = window.contentPadding, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.72f).height(30.dp), corner = 9.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    ShimmerBox(modifier = Modifier.width(66.dp).height(26.dp), corner = 13.dp)
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    corner = 25.dp
                )
                ShimmerBox(modifier = Modifier.size(50.dp), corner = 25.dp)
            }
            Spacer(Modifier.height(6.dp))
            repeat(4) {
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp), corner = 6.dp)
            }
        }
    }
}

/** Small reusable rounded shimmer tile matching an icon button. */
@Composable
fun ShimmerCircle(size: Dp = 42.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
    )
}

/** Placeholder rows for the provider / plugin lists. */
@Composable
fun ShimmerProviderRows(count: Int = 6) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(count) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(66.dp), corner = 18.dp)
        }
    }
}

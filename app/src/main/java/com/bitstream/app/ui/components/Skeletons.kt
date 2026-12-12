package com.bitstream.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

/**
 * Skeleton pieces that mirror the real layouts one-to-one, so loading states
 * never look "misaligned". Cards share the available width with weights instead
 * of fixed sizes, which keeps them tidy on any screen.
 */

@Composable
fun ShimmerPosterRow(count: Int = 3) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(count) {
            ShimmerPosterCard(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun ShimmerSectionHeader(width: Dp = 150.dp) {
    ShimmerBox(
        modifier = Modifier
            .padding(start = 20.dp)
            .width(width)
            .height(20.dp),
        corner = 7.dp
    )
}

/** Mirrors [HomeScreen]: a hero, then poster sections. */
@Composable
fun ShimmerHomeFeed() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        ShimmerBox(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .aspectRatio(16f / 10f),
            corner = 26.dp
        )
        repeat(3) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerSectionHeader()
                ShimmerPosterRow(count = 3)
            }
        }
    }
}

/** Mirrors the search / library result grids. */
@Composable
fun ShimmerGrid(count: Int = 6, columns: Int = 3, bottomPadding: Dp = 24.dp) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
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
    Column(modifier = Modifier.fillMaxSize()) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
            corner = 0.dp
        )
        Column(
            modifier = Modifier.padding(20.dp),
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

package com.bitstream.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

/** Floating, pill-shaped bottom navigation with an expanding active item. */
@Composable
fun BitNavigationBar(
    active: BitTab,
    homeLabel: String,
    searchLabel: String,
    libraryLabel: String,
    sourcesLabel: String,
    settingsLabel: String,
    modifier: Modifier = Modifier,
    onSelect: (BitTab) -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(30.dp),
        color = InkSurface,
        tonalElevation = 6.dp,
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(R.drawable.ic_nav_home, homeLabel, active == BitTab.Home) { onSelect(BitTab.Home) }
            NavItem(R.drawable.ic_nav_search, searchLabel, active == BitTab.Search) { onSelect(BitTab.Search) }
            NavItem(R.drawable.ic_nav_library, libraryLabel, active == BitTab.Library) { onSelect(BitTab.Library) }
            NavItem(R.drawable.ic_nav_sources, sourcesLabel, active == BitTab.Sources) { onSelect(BitTab.Sources) }
            NavItem(R.drawable.ic_nav_settings, settingsLabel, active == BitTab.Settings) { onSelect(BitTab.Settings) }
        }
    }
}

@Composable
private fun NavItem(iconRes: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = if (selected) BitCyan else CloudMuted,
        label = "navColor"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.94f,
        label = "navScale"
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 15.dp else 13.dp,
        label = "navPad"
    )

    Pressable(onClick = onClick) {
        Row(
            modifier = Modifier
                .scale(scale)
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan.copy(alpha = 0.14f) else InkSurfaceVariant.copy(alpha = 0f))
                .padding(horizontal = horizontalPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    color = color,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

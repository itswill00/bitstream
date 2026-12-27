package com.bitstream.app.ui.tv

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitstream.app.R
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.InkOutline
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

/** Width reserved for the TV navigation rail, including its right edge. */
val TvRailWidth = 124.dp

/**
 * Persistent left rail for the TV shell. It replaces the phone's glass bottom
 * bar and draggable rail, both of which depend on touch.
 */
@Composable
fun TvNavigationRail(
    active: BitTab,
    homeLabel: String,
    searchLabel: String,
    libraryLabel: String,
    sourcesLabel: String,
    settingsLabel: String,
    onSelect: (BitTab) -> Unit,
    modifier: Modifier = Modifier,
    /** Attached to the current tab, so Back and Left return to it. */
    current: FocusRequester = remember { FocusRequester() },
    onFocusChange: (Boolean) -> Unit = {}
) {
    val items = listOf(
        Triple(BitTab.Home, homeLabel, R.drawable.ic_nav_home),
        Triple(BitTab.Search, searchLabel, R.drawable.ic_nav_search),
        Triple(BitTab.Library, libraryLabel, R.drawable.ic_nav_library),
        Triple(BitTab.Sources, sourcesLabel, R.drawable.ic_nav_sources),
        Triple(BitTab.Settings, settingsLabel, R.drawable.ic_nav_settings)
    )
    Column(
        modifier = modifier
            .width(TvRailWidth)
            .fillMaxHeight()
            .background(InkSurface)
            .drawBehind {
                drawLine(
                    color = InkOutline,
                    start = androidx.compose.ui.geometry.Offset(size.width - 1f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width - 1f, size.height),
                    strokeWidth = 1f
                )
            }
            .padding(horizontal = 10.dp, vertical = TvDimens.OverscanVertical)
            .onFocusChanged { onFocusChange(it.hasFocus) }
            // Moving left from the page lands on the current tab, not the
            // one that happens to be level with it.
            .focusProperties { onEnter = { current.requestFocus() } }
            .focusGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        BitstreamMark(size = 44.dp)
        Spacer(Modifier.height(26.dp))
        items.forEach { (tab, label, icon) ->
            val requester = remember(tab) { FocusRequester() }
            val selected = tab == active
            TvFocusable(
                onClick = { onSelect(tab) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .then(if (selected) Modifier.focusRequester(current) else Modifier)
                    .tvInitialFocus(requester, enabled = selected),
                shape = TvDimens.ButtonShape,
                focusedScale = 1.03f
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selected) InkSurfaceVariant else Color.Transparent)
                        .padding(vertical = 11.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = null,
                            tint = if (selected) CloudWhite else CloudMuted,
                            modifier = Modifier.size(27.dp)
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = label,
                            color = if (selected) CloudWhite else CloudMuted,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

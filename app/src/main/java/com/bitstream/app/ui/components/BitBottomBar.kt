package com.bitstream.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurface

enum class BitTab { Home, Search, Library, Sources, Settings }

@Composable
fun BitBottomBar(
    active: BitTab,
    homeLabel: String,
    searchLabel: String,
    libraryLabel: String,
    sourcesLabel: String,
    settingsLabel: String,
    onSelect: (BitTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(InkSurface)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(homeLabel, active == BitTab.Home) { onSelect(BitTab.Home) }
            NavItem(searchLabel, active == BitTab.Search) { onSelect(BitTab.Search) }
            NavItem(libraryLabel, active == BitTab.Library) { onSelect(BitTab.Library) }
            NavItem(sourcesLabel, active == BitTab.Sources) { onSelect(BitTab.Sources) }
            NavItem(settingsLabel, active == BitTab.Settings) { onSelect(BitTab.Settings) }
        }
    }
}

@Composable
private fun NavItem(label: String, active: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(
        targetValue = if (active) BitCyan else CloudMuted,
        label = "navColor"
    )
    Pressable(onClick = onClick) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) BitCyan else Color.Transparent)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
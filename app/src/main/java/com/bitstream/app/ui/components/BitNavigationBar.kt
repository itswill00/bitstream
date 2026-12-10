package com.bitstream.app.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.bitstream.app.R
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

@Composable
fun BitNavigationBar(
    active: BitTab,
    homeLabel: String,
    searchLabel: String,
    settingsLabel: String,
    onSelect: (BitTab) -> Unit
) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = BitCyan,
        selectedTextColor = BitCyan,
        indicatorColor = InkSurfaceVariant,
        unselectedIconColor = CloudMuted,
        unselectedTextColor = CloudMuted
    )

    NavigationBar(containerColor = InkSurface) {
        NavigationBarItem(
            selected = active == BitTab.Home,
            onClick = { onSelect(BitTab.Home) },
            icon = { Icon(painterResource(R.drawable.ic_nav_home), contentDescription = homeLabel) },
            label = { Text(homeLabel) },
            colors = colors
        )
        NavigationBarItem(
            selected = active == BitTab.Search,
            onClick = { onSelect(BitTab.Search) },
            icon = { Icon(painterResource(R.drawable.ic_nav_search), contentDescription = searchLabel) },
            label = { Text(searchLabel) },
            colors = colors
        )
        NavigationBarItem(
            selected = active == BitTab.Settings,
            onClick = { onSelect(BitTab.Settings) },
            icon = { Icon(painterResource(R.drawable.ic_nav_settings), contentDescription = settingsLabel) },
            label = { Text(settingsLabel) },
            colors = colors
        )
    }
}
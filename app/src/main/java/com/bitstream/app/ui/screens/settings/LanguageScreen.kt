package com.bitstream.app.ui.screens.settings

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.findActivity
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape

@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val current = AppLanguage.tag(context).orEmpty()

    LazyVerticalGrid(
        columns = GridCells.Fixed(
            if (window.isLandscape && window.width >= 720.dp) 2 else 1
        ),
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding(),
        contentPadding = PaddingValues(horizontal = window.contentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(if (window.isCompactLandscape) 4.dp else 12.dp))
                BackPill(label = "‹ ${s.back}", onClick = onBack)
                Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 20.dp))
                SettingsPageHeader(
                    R.drawable.ic_set_language,
                    s.extra.appLanguage,
                    s.extra.appLanguageDesc
                )
                Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 20.dp))
            }
        }
        items(AppLanguage.choices, key = { it.tag }) { choice ->
            LanguageRow(
                label = if (choice.tag.isEmpty()) s.extra.languageSystemDefault else choice.label,
                selected = choice.tag == current
            ) {
                if (choice.tag != current) {
                    // The locale is applied in attachBaseContext, so recreating is
                    // how the whole tree (strings and layout direction) switches.
                    AppLanguage.set(context, choice.tag)
                    context.findActivity()?.recreate()
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(window.overlayBottomPadding))
        }
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(16.dp), tint = InkSurface)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.titleMedium,
                    color = BitCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

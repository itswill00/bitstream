package com.bitstream.app.ui.screens.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.plugins.PluginManager

@Composable
fun ProvidersScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val version = ProviderPrefs.version

    val apis = remember(version) {
        APIHolder.apis.toList().distinctBy { it.name }.sortedBy { it.name }
    }
    val plugins = remember(version) {
        PluginManager.plugins.values.map { it.filename?.substringAfterLast('/') ?: "plugin" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Pressable(onClick = onBack) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("‹ ${s.back}", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = s.providersTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(14.dp))

        Pressable(onClick = {
            HomeFeedCache.clear(context)
            Engine.resync(context)
        }) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(s.reloadPlugins, color = BitCyan, style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(18.dp))

        if (apis.isEmpty()) {
            Text(s.providersActive(0), color = CloudMuted, style = MaterialTheme.typography.bodyLarge)
        } else {
            apis.forEach { api ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(InkSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = api.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(text = api.mainUrl, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
                    }
                    Switch(
                        checked = ProviderPrefs.isEnabled(api.name, context),
                        onCheckedChange = { on ->
                            ProviderPrefs.setEnabled(api.name, on, context)
                            HomeFeedCache.clear(context)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = BitCyan)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = s.installedPlugins,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        plugins.forEach { name ->
            Text("• $name", color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(32.dp))
    }
}
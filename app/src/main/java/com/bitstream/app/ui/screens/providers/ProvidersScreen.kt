package com.bitstream.app.ui.screens.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.engine.AvailableProvider
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.installProvider
import com.bitstream.app.engine.loadProviderCatalog
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.launch

@Composable
fun ProvidersScreen(onBack: () -> Unit, showBack: Boolean = true) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val providerVersion = ProviderPrefs.version

    var tab by remember { mutableIntStateOf(0) } // 0 = installed, 1 = available
    var query by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    var catalog by remember { mutableStateOf<List<AvailableProvider>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf<String?>(null) }
    var showAddRepo by remember { mutableStateOf(false) }

    LaunchedEffect(tab, version) {
        if (tab == 1) {
            loading = true
            catalog = runCatching { loadProviderCatalog(context) }.getOrDefault(emptyList())
            loading = false
        }
    }

    val apis = remember(providerVersion, version) {
        APIHolder.apis.toList().distinctBy { it.name }.sortedBy { it.name }
    }
    val installedPlugins = remember(version) { PluginManager.plugins.entries.toList() }

    val filtered = remember(catalog, query) {
        if (query.isBlank()) catalog
        else catalog.filter {
            it.name.contains(query, true) ||
                it.internalName.contains(query, true) ||
                (it.language ?: "").contains(query, true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp)
    ) {
        item {
            if (showBack) {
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
                Spacer(Modifier.height(18.dp))
            }
            Text(
                text = s.providersTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(s.providersHint, color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TabChip(s.installed, tab == 0) { tab = 0 }
                TabChip(s.available, tab == 1) { tab = 1 }
                TabChip(s.addRepository, false) { showAddRepo = true }
                TabChip(s.reloadPlugins, false) {
                    HomeFeedCache.clear(context)
                    Engine.resync(context)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (tab == 1) {
            item {
                SearchField(query, s.searchProviders) { query = it }
                Spacer(Modifier.height(12.dp))
            }
            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BitCyan)
                    }
                }
            } else if (filtered.isEmpty()) {
                item { Text("-", color = CloudMuted) }
            } else {
                items(filtered, key = { it.internalName }) { provider ->
                    AvailableRow(
                        provider = provider,
                        installing = installing == provider.internalName,
                        installLabel = s.install,
                        installedLabel = s.installed
                    ) {
                        if (!provider.installed && installing == null) {
                            installing = provider.internalName
                            scope.launch {
                                installProvider(context, provider)
                                installing = null
                                version++
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            item {
                SectionLabel("${s.enabled} (${apis.size})")
            }
            items(apis) { api ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(InkSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(api.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(api.mainUrl, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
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
            item {
                Spacer(Modifier.height(18.dp))
                SectionLabel("${s.installedPlugins} (${installedPlugins.size})")
            }
            items(installedPlugins, key = { it.key }) { entry ->
                val path = entry.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(InkSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        path.substringAfterLast('/'),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Pressable(onClick = {
                        PluginManager.uninstallByPath(path)
                        HomeFeedCache.clear(context)
                        version++
                    }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(InkSurfaceVariant)
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(s.uninstall, color = CloudMuted, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showAddRepo) {
        AddRepositoryDialog(
            onDismiss = { showAddRepo = false },
            onAdded = {
                showAddRepo = false
                version++
                HomeFeedCache.clear(context)
                Engine.resync(context)
            }
        )
    }
}

@Composable
private fun AddRepositoryDialog(onDismiss: () -> Unit, onAdded: () -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(s.addRepository) },
        text = {
            Column {
                RepoField(value = url, placeholder = s.repoUrl) { url = it }
                Spacer(Modifier.height(10.dp))
                RepoField(value = name, placeholder = s.repoName) { name = it }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && url.isNotBlank(), onClick = {
                busy = true
                error = null
                scope.launch {
                    val normalized = RepositoryManager.normalizeRepoUrl(url)
                    val repo = runCatching {
                        RepositoryManager.parseRepository(normalized)
                    }.getOrNull()
                    busy = false
                    if (repo == null) {
                        error = s.invalidRepo
                    } else {
                        RepositoryManager.addRepository(
                            RepositoryData(
                                iconUrl = repo.iconUrl,
                                name = name.ifBlank { repo.name.ifBlank { normalized } },
                                url = normalized,
                                description = repo.description
                            )
                        )
                        onAdded()
                    }
                }
            }) {
                if (busy) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(s.add)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(s.close) }
        }
    )
}

@Composable
private fun RepoField(value: String, placeholder: String, onChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(InkSurfaceVariant)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = CloudFaint, style = MaterialTheme.typography.bodyLarge)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize
            ),
            cursorBrush = SolidColor(BitCyan),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = CloudMuted,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurfaceVariant)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Ink else CloudMuted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchField(query: String, placeholder: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurfaceVariant)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(placeholder, color = CloudFaint, style = MaterialTheme.typography.bodyLarge)
            }
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = CloudMuted,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize
                ),
                cursorBrush = SolidColor(BitCyan),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AvailableRow(
    provider: AvailableProvider,
    installing: Boolean,
    installLabel: String,
    installedLabel: String,
    onInstall: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurface)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(provider.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = listOfNotNull(
                    provider.language?.uppercase(),
                    provider.tvTypes.take(3).joinToString(", "),
                    provider.repoName
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = CloudMuted
            )
        }
        if (provider.installed) {
            Text(installedLabel, color = BitCyan, style = MaterialTheme.typography.labelLarge)
        } else {
            Pressable(onClick = onInstall) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(InkSurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    if (installing) {
                        CircularProgressIndicator(color = BitCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text(installLabel, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
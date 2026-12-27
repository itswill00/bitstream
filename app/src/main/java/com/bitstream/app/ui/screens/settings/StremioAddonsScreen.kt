package com.bitstream.app.ui.screens.settings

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.data.StremioAddon
import com.bitstream.app.data.StremioStore
import com.bitstream.app.engine.StremioAddons
import com.bitstream.app.engine.StremioInstallError
import com.bitstream.app.engine.StremioInstallResult
import com.bitstream.app.engine.parseStremioManifest
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.switchRow
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.GlassButton
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SectionLabel
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.launch

@Composable
fun StremioAddonsScreen(onBack: () -> Unit) {
    var pendingRemove by remember { mutableStateOf<StremioAddon?>(null) }
    val s = LocalStrings.current
    val extra = s.extra4
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val scope = rememberCoroutineScope()
    val revision = StremioStore.revision
    val addons = remember(revision) { StremioStore.all(context) }
    var url by rememberSaveable { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun addAddon() {
        if (adding) return
        adding = true
        error = null
        scope.launch {
            when (val result = StremioAddons.install(context, url)) {
                is StremioInstallResult.Ok -> {
                    url = ""
                    NoticeBus.show(extra.stremioAdded)
                }
                is StremioInstallResult.Failure -> {
                    error = when (result.error) {
                        StremioInstallError.InvalidUrl -> extra.stremioInvalidUrl
                        StremioInstallError.Network -> extra.stremioNetworkFailed
                        StremioInstallError.NeedsConfiguration ->
                            extra.stremioNeedsConfiguration
                        StremioInstallError.InvalidManifest -> extra.stremioInvalidManifest
                    }
                }
            }
            adding = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = window.contentPadding)
    ) {
        Spacer(Modifier.height(if (window.isCompactLandscape) 4.dp else 12.dp))
        BackPill(label = "‹ ${s.back}", onClick = onBack)
        Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 20.dp))
        SettingsPageHeader(R.drawable.ic_set_link, extra.stremioTitle, extra.stremioDesc)
        Spacer(Modifier.height(if (window.isCompactLandscape) 12.dp else 20.dp))

        GlassSearchField(
            value = url,
            placeholder = extra.stremioUrlHint,
            onChange = {
                url = it
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            onSearch = { addAddon() },
            url = true
        )
        Spacer(Modifier.height(10.dp))
        GlassButton(
            text = if (adding) extra.stremioAdding else extra.stremioAdd,
            busy = adding,
            onClick = { addAddon() },
            modifier = Modifier.fillMaxWidth()
        )
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = extra.stremioHint,
            color = CloudMuted,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(if (window.isCompactLandscape) 12.dp else 20.dp))

        SectionLabel(extra.stremioInstalled, R.drawable.ic_set_extensions)
        if (addons.isEmpty()) {
            EmptyState(extra.stremioEmpty, icon = R.drawable.ic_set_link)
        } else {
            val manifests = remember(addons) {
                addons.associate { addon ->
                    addon.id to runCatching {
                        parseStremioManifest(addon.manifestJson)
                    }.getOrNull()
                }
            }
            val hasBrowse = addons.any { addon ->
                addon.enabled && manifests[addon.id]?.let {
                    it.hasResource("catalog") || it.hasResource("meta")
                } == true
            }
            val hasStream = addons.any { addon ->
                addon.enabled && manifests[addon.id]?.hasResource("stream") == true
            }
            if (!hasBrowse) {
                Text(
                    text = extra.stremioNeedCatalog,
                    color = BitCyan,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            if (!hasStream) {
                Text(
                    text = extra.stremioNeedStream,
                    color = BitCyan,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            SettingsMasonry(
                columns = if (window.isLandscape && window.width >= 720.dp) 2 else 1,
                gap = 10.dp,
                columnGap = 12.dp
            ) {
                addons.forEach { addon ->
                    StremioAddonRow(
                        addon = addon,
                        manifest = manifests[addon.id],
                        removeLabel = s.libraryRemove,
                        onToggle = { enabled ->
                            StremioAddons.setAddonEnabled(context, addon.id, enabled)
                        },
                        onRemove = { pendingRemove = addon }
                    )
                }
            }
        }
        Spacer(Modifier.height(window.overlayBottomPadding))
    }
    pendingRemove?.let { addon ->
        ConfirmDialog(
            title = addon.name,
            message = extra.stremioRemoveConfirm,
            confirmLabel = s.libraryRemove,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingRemove = null
                StremioAddons.removeAddon(context, addon.id)
                NoticeBus.show(extra.stremioRemoved)
            },
            onCancel = { pendingRemove = null }
        )
    }
}

@Composable
private fun StremioAddonRow(
    addon: StremioAddon,
    manifest: com.bitstream.app.engine.StremioManifest?,
    removeLabel: String,
    onToggle: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalStrings.current
    val extra = s.extra4
    val haptics = rememberHaptics()
    val resourceLabels = manifest?.resources?.mapNotNull { name ->
        when (name) {
            "catalog" -> extra.stremioResourceCatalog
            "meta" -> extra.stremioResourceMeta
            "stream" -> extra.stremioResourceStream
            "subtitles" -> extra.stremioResourceSubtitles
            else -> null
        }
    }.orEmpty()
    val subtitle = listOfNotNull(
        addon.version?.let { "v$it" },
        resourceLabels.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    ).joinToString(" · ")
    // Remove is a sibling of the switch area, not inside it, so a remote can
    // reach it and a near miss cannot delete the addon.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmoothCornerShape(18.dp))
            .background(InkSurface)
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .switchRow(
                checked = addon.enabled,
                onChange = {
                    haptics.play(if (it) Haptic.ToggleOn else Haptic.ToggleOff)
                    onToggle(it)
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = addon.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        BitToggle(
            checked = addon.enabled,
            onCheckedChange = {},
            visualOnly = true
        )
    }
    Pressable(
        onClick = onRemove,
        modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = removeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = CloudMuted
            )
        }
    }
    }
}

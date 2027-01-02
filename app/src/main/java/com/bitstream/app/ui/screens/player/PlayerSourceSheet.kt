package com.bitstream.app.ui.screens.player

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.engine.SourceHealth
import com.bitstream.app.engine.SourceProbe
import com.bitstream.app.engine.declaredQualityLabel
import com.bitstream.app.engine.heightLabel
import com.bitstream.app.engine.linkHeight
import com.bitstream.app.engine.resolutionHeight
import com.bitstream.app.engine.resolutionOptions
import com.bitstream.app.ui.components.PickerBadge
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.PickerOverlayLazy
import com.bitstream.app.ui.components.PickerRow
import com.bitstream.app.ui.components.PickerSectionLabel
import com.bitstream.app.ui.components.SourceHealthBadge
import com.bitstream.app.ui.components.SourceHealthLegend
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The player's source/quality picker. Kept out of PlayerScreen so the screen's
 * register count stays well below the DEX method limit and this sheet can change
 * without touching the rest of the player.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerSourceSheet(
    sources: List<ExtractorLink>,
    currentUrl: String,
    sourcesLoading: Boolean,
    canPickSource: Boolean,
    videoHeights: List<Int>,
    maxHeight: Int,
    onApplyMaxHeight: (Int) -> Unit,
    onSwitchSource: (ExtractorLink) -> Unit,
    onReloadSources: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentSourceName = sources.firstOrNull { it.url == currentUrl }
        ?.let { it.name.ifBlank { it.source } }
        ?.takeIf { it.isNotBlank() }
    // Rank and label the sources once per list change instead of on every
    // recomposition; linkHeight and the quality label both run a regex.
    val rankedSources = remember(sources) {
        sources
            .map { Triple(it, linkHeight(it), declaredQualityLabel(it)) }
            .sortedByDescending { it.second }
    }
    val resolutionChoices = remember(sources) { resolutionOptions(sources) }
    var sourceResolution by remember { mutableStateOf<Int?>(null) }
    var bestSourceBusy by remember { mutableStateOf(false) }
    // Bumped on a manual source reload so rows re-probe even when the URL list
    // is unchanged (the probe cache was just cleared).
    var probeEpoch by remember { mutableStateOf(0) }
    LaunchedEffect(resolutionChoices) {
        if (sourceResolution != null && sourceResolution !in resolutionChoices) {
            sourceResolution = null
        }
    }
    val shownSources = if (sourceResolution == null) {
        rankedSources
    } else {
        rankedSources.filter { it.second == sourceResolution }
    }
    PickerOverlayLazy(
        windowInsets = rememberSymmetricSafeDrawing(),
        title = if (canPickSource) s.source else s.quality,
        subtitle = currentSourceName?.let { "${s.extra.sourcesNowPlaying}: $it" },
        onClose = onDismiss
    ) {
        if (videoHeights.size > 1) {
            item(key = "quality") {
                if (canPickSource) {
                    PickerSectionLabel(s.quality)
                    Spacer(Modifier.height(8.dp))
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill(label = s.auto, selected = maxHeight == 0) {
                        onApplyMaxHeight(0)
                    }
                    videoHeights.forEach { height ->
                        ChoicePill(label = heightLabel(height), selected = maxHeight == height) {
                            onApplyMaxHeight(height)
                        }
                    }
                }
                if (canPickSource) {
                    Spacer(Modifier.height(18.dp))
                    PickerSectionLabel(s.source)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (sourcesLoading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (resolutionChoices.size > 1) {
            item {
                PickerSectionLabel(s.extra4.sourceFilter)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PickerChoiceChip(s.all, sourceResolution == null) {
                        sourceResolution = null
                    }
                    resolutionChoices.forEach { h ->
                        PickerChoiceChip(heightLabel(h), sourceResolution == h) {
                            sourceResolution = h
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
        items(shownSources, key = { it.first.url }) { (link, _, quality) ->
            val isCurrent = link.url == currentUrl
            val name = link.name.ifBlank { link.source.ifBlank { s.source } }
            // Probe only while the row is on screen, so a long list does not
            // fire a request for every source at once.
            var health by remember(link.url, probeEpoch) {
                mutableStateOf(SourceProbe.cached(link.url))
            }
            LaunchedEffect(link.url, probeEpoch) {
                if (health == null) health = SourceProbe.probe(link)
            }
            PickerRow(
                title = name,
                subtitle = link.source.takeIf { it.isNotBlank() && !name.equals(it, true) },
                selected = isCurrent,
                leading = { PickerBadge(quality ?: health?.resolution, accent = isCurrent) },
                trailing = { SourceHealthBadge(health) }
            ) {
                if (!isCurrent) {
                    onSwitchSource(link)
                } else {
                    onDismiss()
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (canPickSource && sources.isEmpty() && !sourcesLoading) {
            item {
                Text(
                    text = s.noPlayableLink,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (canPickSource) {
            item {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sources.isNotEmpty()) {
                        GhostPill(
                            if (bestSourceBusy) s.findingLink
                            else s.extra4.pickBestSource
                        ) {
                            if (!bestSourceBusy) {
                                bestSourceBusy = true
                                scope.launch {
                                    val probed = coroutineScope {
                                        sources.map { link ->
                                            async { link to SourceProbe.probe(link) }
                                        }.awaitAll()
                                    }
                                    val target = SettingsPrefs.defaultQualityHeight(context)
                                    val best = probed
                                        .filter { it.second.playable }
                                        .minWithOrNull(
                                            compareBy<Pair<ExtractorLink, SourceHealth>> { (link, health) ->
                                                val height = linkHeight(link)
                                                    .takeIf { it > 0 }
                                                    ?: resolutionHeight(health.resolution)
                                                if (target > 0) {
                                                    if (height > 0) abs(height - target) else 10_000
                                                } else {
                                                    -height
                                                }
                                            }.thenByDescending { it.second.bytesPerSec ?: 0L }
                                                .thenBy { it.second.latencyMs }
                                        )
                                    bestSourceBusy = false
                                    if (best != null) onSwitchSource(best.first)
                                }
                            }
                        }
                    }
                    GhostPill(s.reloadSources) {
                        probeEpoch++
                        onReloadSources()
                    }
                }
                Spacer(Modifier.height(12.dp))
                SourceHealthLegend()
            }
        }
    }
}

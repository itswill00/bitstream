package com.bitstream.app.ui.screens.settings

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.BuildConfig
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.ui.glass.GlassPolicy
import com.bitstream.app.ui.glass.isRenderEffectSupported
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.RowDivider
import com.bitstream.app.ui.components.SettingsGroup
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.SettingsToggleRow
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.AccentState
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape

@Composable
fun InterfaceSettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current

    var posterSize by remember { mutableIntStateOf(InterfacePrefs.posterSize(context)) }
    var accentColor by remember { mutableIntStateOf(InterfacePrefs.accentColor(context)) }
    val renderEffectsSupported = remember { isRenderEffectSupported() }
    var glassEffects by remember { mutableStateOf(GlassPolicy.effectsEnabled(context)) }
    var navAutoHide by remember { mutableStateOf(InterfacePrefs.navAutoHide(context)) }
    var showTitle by remember { mutableStateOf(InterfacePrefs.showPosterTitle(context)) }
    var showProvider by remember { mutableStateOf(InterfacePrefs.showPosterProvider(context)) }
    var showRating by remember { mutableStateOf(InterfacePrefs.showPosterRating(context)) }
    var heroRotate by remember { mutableStateOf(InterfacePrefs.heroAutoRotate(context)) }
    var showStreamingApps by remember { mutableStateOf(InterfacePrefs.showStreamingApps(context)) }
    var showContinue by remember { mutableStateOf(InterfacePrefs.showContinueWatching(context)) }
    var showMyList by remember { mutableStateOf(InterfacePrefs.showMyList(context)) }
    var showCast by remember { mutableStateOf(InterfacePrefs.showCast(context)) }
    var showSimilar by remember { mutableStateOf(InterfacePrefs.showSimilar(context)) }
    var playerSource by remember { mutableStateOf(InterfacePrefs.playerShowSource(context)) }
    var playerEpisode by remember { mutableStateOf(InterfacePrefs.playerShowEpisode(context)) }
    var playerResolution by remember { mutableStateOf(InterfacePrefs.playerShowResolution(context)) }
    var playerProgress by remember { mutableStateOf(InterfacePrefs.playerShowProgress(context)) }
    var playerChips by remember { mutableStateOf(InterfacePrefs.playerShowChips(context)) }
    var playerIconsOnly by remember { mutableStateOf(InterfacePrefs.playerIconsOnly(context)) }
    var playerStats by remember { mutableStateOf(InterfacePrefs.playerShowStats(context)) }
    var playerTitle by remember { mutableStateOf(InterfacePrefs.playerShowTitle(context)) }
    var playerLock by remember { mutableStateOf(InterfacePrefs.playerShowLock(context)) }
    // Landscape splits the independent groups across two balanced columns;
    // portrait keeps the familiar single rail.
    val settingsColumns = if (window.isLandscape && window.width >= 720.dp) 2 else 1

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
        SettingsPageHeader(R.drawable.ic_set_layout, s.extra.interfaceSettings, s.extra.interfaceDesc)

        Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 22.dp))
        val isTv = LocalIsTv.current
        SettingsMasonry(
            columns = settingsColumns,
            gap = if (window.isCompactLandscape) 12.dp else 18.dp
        ) {
        if (!isTv) {
            SettingsGroup(s.extra3.sectionNavigation, R.drawable.ic_set_swipe) {
                SettingsToggleRow(
                    R.drawable.ic_set_swipe,
                    s.extra3.navAutoHide,
                    s.extra3.navAutoHideDesc,
                    navAutoHide
                ) { on ->
                    navAutoHide = on
                    InterfacePrefs.setNavAutoHide(context, on)
                }
            }
        }

        SettingsGroup(s.extra2.sectionEffects, R.drawable.ic_set_sparkles) {
            // Below Android 12 there is no RenderEffect blur. Offering a switch
            // that silently does nothing was worse than showing it disabled.
            SettingsToggleRow(
                R.drawable.ic_set_sparkles,
                s.extra2.glassEffects,
                if (renderEffectsSupported) s.extra2.glassEffectsDesc else s.extra4.glassNeedsAndroid12,
                checked = glassEffects,
                enabled = renderEffectsSupported
            ) { on ->
                glassEffects = on
                InterfacePrefs.setEffectsMode(context, if (on) 1 else 2)
            }
        }

        SettingsGroup(s.extra4.accentColorTitle, R.drawable.ic_set_sparkles) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text(
                    text = s.extra4.accentColorDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val labels = listOf(
                        s.extra4.colorWhite,
                        s.extra4.colorYellow,
                        s.extra4.colorCyan,
                        s.extra4.colorGreen,
                        s.extra4.colorPink,
                        s.extra4.colorOrange
                    )
                    labels.forEachIndexed { index, label ->
                        AccentColorChip(
                            label = label,
                            color = AccentState.palette(index).accent,
                            selected = accentColor == index
                        ) {
                            accentColor = index
                            AccentState.apply(index)
                            InterfacePrefs.setAccentColor(context, index)
                        }
                    }
                }
            }
        }

        SettingsGroup(s.extra.sectionPosters, R.drawable.ic_set_poster) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsIcon(R.drawable.ic_set_poster)
                    Spacer(Modifier.width(13.dp))
                    Text(
                        text = s.extra.posterSize,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SizeChip(s.extra.posterSizeCompact, posterSize == 0, Modifier.weight(1f)) {
                        posterSize = 0
                        InterfacePrefs.setPosterSize(context, 0)
                    }
                    SizeChip(s.extra.posterSizeNormal, posterSize == 1, Modifier.weight(1f)) {
                        posterSize = 1
                        InterfacePrefs.setPosterSize(context, 1)
                    }
                    SizeChip(s.extra.posterSizeLarge, posterSize == 2, Modifier.weight(1f)) {
                        posterSize = 2
                        InterfacePrefs.setPosterSize(context, 2)
                    }
                }
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_text, s.extra.showPosterTitle, s.extra.showPosterTitleDesc, showTitle) {
                showTitle = it
                InterfacePrefs.setShowPosterTitle(context, it)
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_tag, s.extra.showPosterProvider, s.extra.showPosterProviderDesc, showProvider) {
                showProvider = it
                InterfacePrefs.setShowPosterProvider(context, it)
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_star, s.extra.showPosterRating, s.extra.showPosterRatingDesc, showRating) {
                showRating = it
                InterfacePrefs.setShowPosterRating(context, it)
            }
        }

        SettingsGroup(s.extra.sectionHome, R.drawable.ic_set_progress) {
            SettingsToggleRow(R.drawable.ic_set_rotate, s.extra.heroAutoRotate, null, heroRotate) {
                heroRotate = it
                InterfacePrefs.setHeroAutoRotate(context, it)
            }
            RowDivider()
            SettingsToggleRow(
                R.drawable.ic_set_layers,
                s.extra4.showStreamingApps,
                s.extra4.showStreamingAppsDesc,
                showStreamingApps
            ) {
                showStreamingApps = it
                InterfacePrefs.setShowStreamingApps(context, it)
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_progress, s.extra.showContinueWatching, null, showContinue) {
                showContinue = it
                InterfacePrefs.setShowContinueWatching(context, it)
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_bookmark, s.extra.showMyList, s.extra.showMyListDesc, showMyList) {
                showMyList = it
                InterfacePrefs.setShowMyList(context, it)
            }
        }

        SettingsGroup(s.extra.sectionDetails, R.drawable.ic_set_layers) {
            SettingsToggleRow(R.drawable.ic_set_people, s.extra.showCast, null, showCast) {
                showCast = it
                InterfacePrefs.setShowCast(context, it)
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_layers, s.extra.showSimilar, null, showSimilar) {
                showSimilar = it
                InterfacePrefs.setShowSimilar(context, it)
            }
        }

        SettingsGroup(s.extra.sectionPlayer, R.drawable.ic_set_play_circle) {
            SettingsToggleRow(R.drawable.ic_set_film, s.extra.playerShowSource, s.extra.playerShowSourceDesc, playerSource) {
                playerSource = it
                InterfacePrefs.setPlayerShowSource(context, it)
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_list, s.extra.playerShowEpisode, s.extra.playerShowEpisodeDesc, playerEpisode) {
                playerEpisode = it
                InterfacePrefs.setPlayerShowEpisode(context, it)
            }
            RowDivider()
            SettingsToggleRow(
                R.drawable.ic_set_quality,
                s.extra.playerShowResolution,
                s.extra.playerShowResolutionDesc,
                playerResolution
            ) {
                playerResolution = it
                InterfacePrefs.setPlayerShowResolution(context, it)
            }
            // The TV controls always show the seek bar and their own buttons.
            if (!isTv) {
                RowDivider()
                SettingsToggleRow(
                    R.drawable.ic_set_progress,
                    s.extra.playerShowProgress,
                    s.extra.playerShowProgressDesc,
                    playerProgress
                ) {
                    playerProgress = it
                    InterfacePrefs.setPlayerShowProgress(context, it)
                }
                RowDivider()
                SettingsToggleRow(R.drawable.ic_set_chips, s.extra2.playerActionBarLabel, s.extra2.playerActionBarDesc, playerChips) {
                    playerChips = it
                    InterfacePrefs.setPlayerShowChips(context, it)
                }
            }
            RowDivider()
            SettingsToggleRow(R.drawable.ic_set_text, s.extra2.playerShowTitleLabel, s.extra2.playerShowTitleDesc, playerTitle) {
                playerTitle = it
                InterfacePrefs.setPlayerShowTitle(context, it)
            }
            if (!isTv) {
                RowDivider()
                SettingsToggleRow(R.drawable.ic_set_lock, s.extra2.playerShowLockLabel, s.extra2.playerShowLockDesc, playerLock) {
                    playerLock = it
                    InterfacePrefs.setPlayerShowLock(context, it)
                }
                RowDivider()
                SettingsToggleRow(R.drawable.ic_set_dots, s.extra2.playerIconsOnlyLabel, s.extra2.playerIconsOnlyDesc, playerIconsOnly) {
                    playerIconsOnly = it
                    InterfacePrefs.setPlayerIconsOnly(context, it)
                }
            }
            if (BuildConfig.DEBUG) {
                RowDivider()
                SettingsToggleRow(R.drawable.ic_set_stats, s.extra2.playerStatsLabel, s.extra2.playerStatsDesc, playerStats) {
                    playerStats = it
                    InterfacePrefs.setPlayerShowStats(context, it)
                }
            }
        }

        }
        Spacer(Modifier.height(window.overlayBottomPadding))
    }
}

@Composable
private fun AccentColorChip(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = Modifier.semantics { this.selected = selected }) {
        Row(
            modifier = Modifier
                .glassSurface(
                    SmoothCornerShape(50.dp),
                    tint = if (selected) BitCyan.copy(alpha = 0.22f) else InkSurface
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(SmoothCornerShape(50.dp))
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) BitCyan else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SizeChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = modifier.semantics { this.selected = selected }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(
                    SmoothCornerShape(14.dp),
                    tint = if (selected) BitCyan.copy(alpha = 0.24f) else InkSurface
                )
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) BitCyan else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}


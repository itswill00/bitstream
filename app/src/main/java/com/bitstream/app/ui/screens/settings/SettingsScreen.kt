package com.bitstream.app.ui.screens.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bitstream.app.BuildConfig
import com.bitstream.app.R
import com.bitstream.app.data.AppInfo
import com.bitstream.app.data.EpisodeProgressStore
import com.bitstream.app.data.RecentSearches
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.SupportPromptPrefs
import com.bitstream.app.data.UpdatePrefs
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.EpisodeCheckScheduler
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.PlaybackResolver
import com.bitstream.app.engine.UpdateBus
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.foldForSearch
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.GlassDialog
import com.bitstream.app.ui.components.GlassDialogActions
import com.bitstream.app.ui.components.GlassDialogButton
import com.bitstream.app.ui.components.GlassDialogTitle
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RowDivider
import com.bitstream.app.ui.components.SettingsGroup
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.SettingsRow
import com.bitstream.app.ui.components.SettingsToggleRow
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun SettingsScreen(
    onOpenProviders: () -> Unit,
    onOpenStremioAddons: () -> Unit,
    onOpenPlayerSettings: () -> Unit,
    onOpenSmoothMotion: () -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onOpenOnlineSubtitles: () -> Unit,
    onOpenTmdbSettings: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenConnections: () -> Unit,
    onOpenInterface: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBugReport: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val scope = rememberCoroutineScope()

    var cacheLabel by remember { mutableStateOf("") }
    var cacheRev by remember { mutableIntStateOf(0) }
    var episodeNotif by remember { mutableStateOf(SettingsPrefs.episodeNotifications(context)) }
    var hapticsOn by remember { mutableStateOf(SettingsPrefs.haptics(context)) }
    var nsfwOn by remember { mutableStateOf(InterfacePrefs.nsfwEnabled(context)) }
    var autoUpdate by remember { mutableStateOf(UpdatePrefs.autoCheck(context)) }
    // Risky actions ask for confirmation first.
    var confirmTitle by remember { mutableStateOf<String?>(null) }
    // Landscape has the width for two balanced settings columns; the cards
    // stay in one column on phones held upright or narrow windows.
    val settingsColumns = if (window.isLandscape && window.width >= 720.dp) 2 else 1
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Shown when the user turns on episode alerts but the runtime permission is
    // denied: without it, Android drops every notification silently.
    var showNotifHelp by remember { mutableStateOf(false) }
    // Settings search: hides the groups and the banner that do not match.
    var query by remember { mutableStateOf("") }
    // Android 13+ requires an explicit grant, and the toggle used to schedule the
    // worker without ever asking. Requesting here keeps the promise the toggle makes.
    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (!granted) showNotifHelp = true }
    // Episode checks run through WorkManager; some OEM skins delay that unless the
    // app is exempt from battery optimization. The row only shows while it is not.
    var batteryExempt by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    val batteryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { batteryExempt = isIgnoringBatteryOptimizations(context) }
    LaunchedEffect(cacheRev) {
        val bytes = withContext(Dispatchers.IO) { dirSize(context.cacheDir) }
        cacheLabel = formatBytes(bytes)
    }

    fun toast(message: String) {
        NoticeBus.show(message)
    }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = window.contentPadding)
    ) {
        Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 16.dp))
        SettingsPageHeader(R.drawable.ic_set_gear, s.settingsTitle)

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 10.dp else 16.dp))
        val searching = query.isNotBlank()
        fun hit(vararg texts: String) =
            !searching || texts.any { foldForSearch(it).contains(foldForSearch(query)) }
        // One predicate per group, so a search keeps only the groups that match.
        val playbackVisible = hit(
            s.sectionPlayback, s.player, s.playerDesc,
            s.extra2.smoothMotion, s.extra2.smoothMotionDesc,
            s.subtitleSettings, s.subtitleSettingsDesc,
            s.onlineSubtitles, s.onlineSubtitlesDesc,
            // Labels inside the Player, Smooth motion, Subtitle and Online
            // subtitles pages, so a search for a specific toggle still lands
            // on the right group from the settings root.
            s.playerTitle, s.sectionControls, s.sectionGestures,
            s.autoPlayNextSource, s.autoNextEpisode, s.autoSubtitle, s.autoSubtitleDesc,
            s.defaultQuality, s.defaultQualityDesc,
            s.doubleTapSeek, s.doubleTapSeekDesc,
            s.keepScreenOn, s.keepScreenOnDesc,
            s.longPressSpeed, s.longPressSpeedDesc,
            s.gestureBrightness, s.gestureSeek, s.gestureVolume,
            s.skipIntro, s.skipIntroDesc,
            s.controlsTimeout, s.controlsTimeoutDesc,
            s.extra.orientation, s.extra.orientationDesc,
            s.extra.pictureInPicture, s.extra.skipStamps, s.extra.skipStampsDesc,
            s.extra.bufferTitle, s.extra.bufferDesc,
            s.extra.preferredSubtitleLang, s.extra.preferredSubtitleLangDesc,
            s.extra.deviceLanguage,
            s.extra2.previewSeekBarTitle, s.extra2.previewSeekBarDesc,
            s.extra2.autoSkipTitle, s.extra2.autoSkipDesc,
            s.extra2.autoPipTitle, s.extra2.autoPipDesc,
            s.extra2.softwareDecodingTitle, s.extra2.softwareDecodingDesc,
            s.extra2.sectionPerformance, s.extra2.sectionSkip,
            s.extra2.smRateCap, s.extra2.smShowStats,
            s.extra2.smToggleDesc, s.extra2.smToggleStatsDesc,
            s.extra2.smMatchScreen, s.extra2.smNotesSection,
            s.extra2.smStatusSection, s.extra2.smBatteryNote,
            s.osUsername, s.osPassword, s.osApiKey, s.osSignIn, s.osSignOut,
            s.extra2.subtitleProvidersHint, s.extra2.signOutConfirm,
            s.extra4.tmdbTitle, s.extra4.tmdbDesc, s.extra4.tmdbApiKey
        )
        val providersVisible = hit(
            s.extra2.tabProviders, s.sourceProvider, s.sourceProviderDesc,
            s.extra4.stremioTitle, s.extra4.stremioDesc
        )
        val appVisible = hit(
            s.sectionApp, s.extra.interfaceSettings, s.extra.interfaceDesc,
            s.extra.appLanguage, s.extra.appLanguageDesc,
            s.extra.haptics, s.extra.hapticsDesc,
            s.extra4.nsfwTitle, s.extra4.nsfwDesc,
            // Labels inside Interface settings.
            s.extra.sectionHome, s.extra.heroAutoRotate,
            s.extra.posterSize, s.extra.sectionPosters,
            s.extra.sectionDetails, s.extra.showCast, s.extra.showSimilar,
            s.extra.showContinueWatching, s.extra.showMyList, s.extra.showMyListDesc,
            s.extra.showPosterTitle, s.extra.showPosterTitleDesc,
            s.extra.showPosterProvider, s.extra.showPosterProviderDesc,
            s.extra.showPosterRating, s.extra.showPosterRatingDesc,
            s.extra.sectionPlayer,
            s.extra.playerShowSource, s.extra.playerShowSourceDesc,
            s.extra.playerShowEpisode, s.extra.playerShowEpisodeDesc,
            s.extra.playerShowResolution, s.extra.playerShowResolutionDesc,
            s.extra.playerShowProgress, s.extra.playerShowProgressDesc,
            s.extra2.playerShowTitleLabel, s.extra2.playerShowTitleDesc,
            s.extra2.playerShowLockLabel, s.extra2.playerShowLockDesc,
            s.extra2.playerActionBarLabel, s.extra2.playerActionBarDesc,
            s.extra2.playerIconsOnlyLabel, s.extra2.playerIconsOnlyDesc,
            s.extra2.playerSmoothChipLabel, s.extra2.playerSmoothChipDesc,
            s.extra2.playerStatsLabel, s.extra2.playerStatsDesc,
            s.extra2.glassEffects, s.extra2.glassEffectsDesc,
            s.extra3.sectionNavigation, s.extra3.navAutoHide, s.extra3.navAutoHideDesc
        )
        val alertsVisible = hit(
            s.extra2.sectionAlerts,
            s.extra.episodeNotifications, s.extra.episodeNotificationsDesc,
            s.extra.batteryTitle, s.extra.batteryDesc,
            s.extra2.updateAutoCheck, s.extra2.updateAutoCheckDesc,
            s.checkUpdates, s.checkUpdatesDesc
        )
        val networkVisible = hit(
            s.extra2.sectionNetwork, s.extra.network, s.extra.networkDesc,
            s.extra2.connectionsTitle, s.extra2.connectionsDesc,
            s.extra2.traktTitle, s.extra2.traktDesc,
            // Labels inside Network and Connections.
            s.extra.proxy, s.extra.proxyDesc, s.extra.proxyHost, s.extra.proxyPort,
            s.extra.proxyTypeHttp, s.extra.proxyTypeSocks,
            s.extra.dnsOverHttps, s.extra.dnsOff,
            s.extra4.netDiagnosticsSection, s.extra4.netRunDiagnostics,
            s.extra4.netConnectionSection, s.extra4.netLinkSpeed,
            s.extra4.netDnsServers,
            s.extra2.traktScrobble, s.extra2.traktScrobbleDesc,
            s.extra2.traktConnect, s.extra2.traktDisconnect,
            s.extra2.traktNotConfigured
        )
        val dataVisible = hit(
            s.dataStorage, s.extra.backupTitle, s.extra.backupDesc,
            s.clearWatchHistory, s.clearWatchHistoryDesc,
            s.clearSearches, s.clearSearchesDesc,
            s.clearCache, s.clearCacheDesc,
            s.clearMyList, s.clearMyListDesc
        )
        val debugVisible = hit(
            s.sectionDebug, s.settingsLogs, s.settingsLogsDesc,
            s.reportBug, s.reportBugDesc
        )
        GlassSearchField(
            value = query,
            placeholder = s.extra.settingsSearch,
            onChange = { query = it }
        )

        if (!searching) {
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 10.dp else 16.dp))
            AboutCard(onOpenAbout)

            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
            Pressable(
                onClick = {
                    SupportPromptPrefs.markSupportOpened(context)
                    openUrl(AppInfo.DONATION_URL)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIcon(R.drawable.ic_set_heart)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = s.extra.support,
                            style = MaterialTheme.typography.titleMedium,
                            color = BitCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.extra.supportDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "›",
                        color = Color(0xFF5F6675),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }

        val visibleGroupCount = listOf(
            playbackVisible, providersVisible, appVisible, alertsVisible,
            networkVisible, dataVisible, debugVisible
        ).count { it }
        if (visibleGroupCount > 0) {
            // The banner above is outside the masonry, so its first group had no
            // gap before the playback label and sat right against the card.
            Spacer(Modifier.height(if (window.isCompactLandscape) 14.dp else 18.dp))
        } else if (searching) {
            EmptyState(
                message = s.extra2.noMatches,
                action = s.extra2.clearFilter,
                onAction = { query = "" },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (window.isCompactLandscape) 120.dp else 180.dp)
            )
        }
        SettingsMasonry(
            // A single search hit should span the page, not sit in half of it.
            columns = if (visibleGroupCount > 1) settingsColumns else 1,
            gap = if (window.isCompactLandscape) 14.dp else 18.dp
        ) {
        if (playbackVisible) {
            SettingsGroup(s.sectionPlayback, R.drawable.ic_set_play_circle) {
                SettingsRow(
                    R.drawable.ic_set_play_circle,
                    s.player, s.playerDesc, onOpenPlayerSettings
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_motion,
                    s.extra2.smoothMotion, s.extra2.smoothMotionDesc, onOpenSmoothMotion
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_captions,
                    s.subtitleSettings, s.subtitleSettingsDesc, onOpenSubtitleSettings
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_cloud_cc,
                    s.onlineSubtitles, s.onlineSubtitlesDesc, onOpenOnlineSubtitles
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_film,
                    s.extra4.tmdbTitle, s.extra4.tmdbDesc, onOpenTmdbSettings
                )
            }
        }

        if (providersVisible) {
            SettingsGroup(s.extra2.tabProviders, R.drawable.ic_set_extensions) {
                SettingsRow(
                    R.drawable.ic_set_extensions,
                    s.sourceProvider, s.sourceProviderDesc, onOpenProviders
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_link,
                    s.extra4.stremioTitle, s.extra4.stremioDesc, onOpenStremioAddons
                )
            }
        }

        if (appVisible) {
            SettingsGroup(s.sectionApp, R.drawable.ic_set_layout) {
                SettingsRow(
                    R.drawable.ic_set_layout,
                    s.extra.interfaceSettings, s.extra.interfaceDesc, onOpenInterface
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_language,
                    s.extra.appLanguage, s.extra.appLanguageDesc, onOpenLanguage
                )
                RowDivider()
                SettingsToggleRow(
                    icon = R.drawable.ic_set_vibrate,
                    title = s.extra.haptics,
                    desc = s.extra.hapticsDesc,
                    checked = hapticsOn,
                    onChange = {
                        hapticsOn = it
                        SettingsPrefs.setHaptics(context, it)
                    }
                )
                RowDivider()
                SettingsToggleRow(
                    icon = R.drawable.ic_set_extensions,
                    title = s.extra4.nsfwTitle,
                    desc = s.extra4.nsfwDesc,
                    checked = nsfwOn,
                    onChange = {
                        nsfwOn = it
                        InterfacePrefs.setNsfwEnabled(context, it)
                        HomeFeedCache.clear(context)
                        ProviderPrefs.bumpVersion()
                    }
                )
            }
        }

        if (alertsVisible) {
            SettingsGroup(s.extra2.sectionAlerts, R.drawable.ic_set_bell) {
                SettingsToggleRow(
                    icon = R.drawable.ic_set_bell,
                    title = s.extra.episodeNotifications,
                    desc = s.extra.episodeNotificationsDesc,
                    checked = episodeNotif,
                    onChange = {
                        episodeNotif = it
                        SettingsPrefs.setEpisodeNotifications(context, it)
                        if (it) {
                            EpisodeCheckScheduler.schedule(context)
                            if (needsNotificationPermission(context)) {
                                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            EpisodeCheckScheduler.cancel(context)
                        }
                    }
                )
                if (!batteryExempt) {
                    RowDivider()
                    SettingsRow(
                        R.drawable.ic_set_battery,
                        s.extra.batteryTitle, s.extra.batteryDesc
                    ) {
                        // Some TV/OEM builds do not expose the direct request screen.
                        // Fall back to the battery optimization list instead of crashing.
                        val ok = runCatching {
                            batteryLauncher.launch(batteryOptimizationIntent(context))
                        }.isSuccess
                        if (!ok) {
                            runCatching {
                                batteryLauncher.launch(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            }
                        }
                    }
                }
                RowDivider()
                SettingsToggleRow(
                    icon = R.drawable.ic_set_download,
                    title = s.extra2.updateAutoCheck,
                    desc = s.extra2.updateAutoCheckDesc,
                    checked = autoUpdate,
                    onChange = {
                        autoUpdate = it
                        UpdatePrefs.setAutoCheck(context, it)
                    }
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_refresh,
                    s.checkUpdates, s.checkUpdatesDesc
                ) { UpdateBus.requestCheck() }
            }
        }

        if (networkVisible) {
            SettingsGroup(s.extra2.sectionNetwork, R.drawable.ic_set_wifi) {
                SettingsRow(
                    R.drawable.ic_set_wifi,
                    s.extra.network, s.extra.networkDesc, onOpenNetwork
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_link,
                    s.extra2.connectionsTitle, s.extra2.connectionsDesc, onOpenConnections
                )
            }
        }

        if (dataVisible) {
            SettingsGroup(s.dataStorage, R.drawable.ic_set_storage) {
                SettingsRow(
                    R.drawable.ic_set_archive,
                    s.extra.backupTitle, s.extra.backupDesc, onOpenBackup
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_history,
                    s.clearWatchHistory, s.clearWatchHistoryDesc
                ) {
                    confirmTitle = s.clearWatchHistory
                    confirmAction = {
                        WatchStore.clear(context)
                        EpisodeProgressStore.clear(context)
                        toast(s.done)
                    }
                }
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_search,
                    s.clearSearches, s.clearSearchesDesc
                ) {
                    confirmTitle = s.clearSearches
                    confirmAction = {
                        RecentSearches.clear(context)
                        toast(s.done)
                    }
                }
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_trash,
                    s.clearCache,
                    if (cacheLabel.isBlank()) s.clearCacheDesc
                    else "${s.clearCacheDesc} · ${s.cacheUsage(cacheLabel)}"
                ) {
                    confirmTitle = s.clearCache
                    confirmAction = {
                        HomeFeedCache.clear(context)
                        PlaybackResolver.clear()
                        com.bitstream.app.engine.ProviderCatalogCache.clear()
                        com.bitstream.app.engine.ProviderSearchCache.clear()
                        // The size shown above covers the whole cache dir, so clear the
                        // image cache and side-loaded subtitles too or it barely drops.
                        // Clearing touches disk, so keep it off the main thread.
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    val loader = coil3.SingletonImageLoader.get(context)
                                    loader.memoryCache?.clear()
                                    loader.diskCache?.clear()
                                }
                                runCatching {
                                    com.bitstream.app.engine.SubtitleFiles.dir(context)
                                        .listFiles()?.forEach { it.delete() }
                                }
                            }
                            toast(s.done)
                            cacheRev++
                        }
                    }
                }
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_bookmark,
                    s.clearMyList, s.clearMyListDesc
                ) {
                    confirmTitle = s.clearMyList
                    confirmAction = {
                        WatchlistStore.clear(context)
                        toast(s.done)
                    }
                }
            }
        }

        if (debugVisible) {
            SettingsGroup(s.sectionDebug, R.drawable.ic_set_terminal) {
                SettingsRow(
                    R.drawable.ic_set_terminal,
                    s.settingsLogs, s.settingsLogsDesc, onOpenLogs
                )
                RowDivider()
                SettingsRow(
                    R.drawable.ic_set_bug,
                    s.reportBug, s.reportBugDesc, onOpenBugReport
                )
            }
        }

        }

        if (searching && !playbackVisible && !providersVisible && !appVisible &&
            !alertsVisible && !networkVisible && !dataVisible && !debugVisible
        ) {
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 14.dp else 24.dp))
            Text(
                text = s.noResults(query),
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(Modifier.height(window.bottomPadding))
    }

    if (confirmTitle != null) {
        ConfirmDialog(
            title = confirmTitle.orEmpty(),
            message = s.confirmUndo,
            confirmLabel = s.confirm,
            cancelLabel = s.cancel,
            onConfirm = {
                confirmAction?.invoke()
                confirmTitle = null
                confirmAction = null
            },
            onCancel = {
                confirmTitle = null
                confirmAction = null
            }
        )
    }

    if (showNotifHelp) {
        GlassDialog(onDismiss = { showNotifHelp = false }) {
            GlassDialogTitle(s.extra.notifHelpTitle)
            Spacer(Modifier.height(10.dp))
            Text(
                s.extra.notifHelpDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = CloudMuted
            )
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
            GlassDialogActions {
                GlassDialogButton(
                    label = s.close,
                    onClick = { showNotifHelp = false },
                    modifier = Modifier.weight(1f)
                )
                GlassDialogButton(
                    label = s.extra.notifOpenSettings,
                    onClick = {
                        showNotifHelp = false
                        openNotificationSettings(context)
                    },
                    modifier = Modifier.weight(1f),
                    primary = true
                )
            }
        }
    }
}

/** Compact app banner opening the About screen. */
@Composable
private fun AboutCard(onOpenAbout: () -> Unit) {
    val s = LocalStrings.current
    Pressable(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BitstreamMark(size = 42.dp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BitCyan
                )
            }
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Total size of a directory tree, used for the "cache" figure in Data & storage. */
private fun dirSize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
    }.getOrDefault(0L)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

/** True when this device needs a runtime notification grant and does not have it. */
private fun needsNotificationPermission(ctx: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/** Pre-Android 6 has no battery optimization, so the app counts as exempt. */
private fun isIgnoringBatteryOptimizations(ctx: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
    val power = ctx.getSystemService(PowerManager::class.java) ?: return true
    return power.isIgnoringBatteryOptimizations(ctx.packageName)
}

private fun batteryOptimizationIntent(ctx: Context): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        .setData(Uri.parse("package:${ctx.packageName}"))

private fun openNotificationSettings(ctx: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    } else {
        // The notification-settings action arrived in Android 8.0; on 7.x the
        // app details page is the closest place the user can reach it.
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${ctx.packageName}")
        )
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(intent) }
}

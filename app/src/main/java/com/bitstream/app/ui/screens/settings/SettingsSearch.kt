package com.bitstream.app.ui.screens.settings

import com.bitstream.app.ui.components.foldForSearch
import com.bitstream.app.ui.components.matchesFolded
import com.bitstream.app.ui.i18n.BitStrings

internal enum class SettingsSection {
    PLAYBACK,
    PROVIDERS,
    APP,
    ALERTS,
    NETWORK,
    DATA,
    DEBUG
}

/**
 * Which settings groups survive a search query.
 *
 * Each group lists its own rows plus the labels inside the pages it opens, so a
 * search for a nested toggle still lands on the right group. Debug-only rows
 * stay out of the index in release builds, matching what the group can show.
 */
internal object SettingsSearch {
    /** Whether the About card, which has version and community links, matches. */
    fun about(s: BitStrings, query: String): Boolean {
        val folded = foldForSearch(query)
        return listOf(
            s.appName, "about", "version", "telegram",
            s.extra2.telegramTitle, s.extra2.telegramChannel, s.extra2.telegramSupport
        ).any { foldForSearch(it).matchesFolded(folded) }
    }

    fun visible(
        section: SettingsSection,
        s: BitStrings,
        query: String,
        debugBuild: Boolean
    ): Boolean {
        if (query.isBlank()) return true
        val folded = foldForSearch(query)
        fun hit(vararg texts: String) =
            texts.any { foldForSearch(it).matchesFolded(folded) }

        return when (section) {
            SettingsSection.PLAYBACK -> hit(
                s.sectionPlayback, s.player, s.playerDesc,
                s.subtitleSettings, s.subtitleSettingsDesc,
                s.onlineSubtitles, s.onlineSubtitlesDesc,
                // Labels inside the Player, Smooth motion, Subtitle and Online
                // subtitles pages, so a search for a specific toggle still lands
                // on the right group from the settings root.
                s.playerTitle, s.sectionControls, s.sectionGestures,
                s.resumePlayback, s.autoPlayFirst,
                s.autoPlayNextSource, s.autoNextEpisode, s.autoSubtitle, s.autoSubtitleDesc,
                s.defaultQuality, s.defaultQualityDesc,
                s.doubleTapSeek, s.doubleTapSeekDesc,
                s.keepScreenOn, s.keepScreenOnDesc,
                s.longPressSpeed, s.longPressSpeedDesc,
                s.gestureBrightness, s.gestureSeek, s.gestureVolume,
                s.extra.gestureHintsTitle, s.extra4.gestureHintsReplayDesc,
                s.controlsTimeout, s.controlsTimeoutDesc,
                s.extra.orientation, s.extra.orientationDesc,
                s.extra.pictureInPicture, s.extra2.pipDesc,
                s.extra.skipStamps, s.extra.skipStampsDesc,
                s.extra.bufferTitle, s.extra.bufferDesc,
                s.extra.preferredSubtitleLang, s.extra.preferredSubtitleLangDesc,
                s.extra.deviceLanguage,
                // Subtitle style controls.
                s.textSize, s.position, s.textColor, s.bold, s.uppercase, s.outline, s.background,
                s.extra2.previewSeekBarTitle, s.extra2.previewSeekBarDesc,
                s.extra2.autoSkipTitle, s.extra2.autoSkipDesc,
                s.extra2.autoSkipCountdownTitle, s.extra3.autoSkipCountdownDesc,
                s.extra4.autoSkipTypesTitle, s.extra4.autoSkipTypesDesc,
                s.extra4.autoSkipInstant, s.extra4.autoSkipTypesNone,
                s.extra4.skipTypeIntro, s.extra4.skipTypeRecap,
                s.extra4.skipTypeCredits, s.extra4.skipTypePreview,
                s.extra2.autoPipTitle, s.extra2.autoPipDesc,
                s.extra2.softwareDecodingTitle, s.extra2.softwareDecodingDesc,
                s.extra2.sectionPerformance, s.extra2.sectionSkip,
                s.osUsername, s.osPassword, s.osApiKey, s.osSignIn, s.osSignOut,
                s.extra2.subtitleProvidersHint, s.extra2.signOutConfirm,
                s.extra4.tmdbTitle, s.extra4.tmdbDesc, s.extra4.tmdbApiKey,
                s.extra2.aspectLabel, s.quality, s.source, s.subtitles, s.audio,
                s.extra4.audioSection,
                s.extra4.preferredAudioLang, s.extra4.preferredAudioLangDesc
            ) || (debugBuild && hit(
                s.extra2.smoothMotion, s.extra2.smoothMotionDesc,
                s.extra2.smRateCap, s.extra2.smShowStats,
                s.extra2.smToggleDesc, s.extra2.smToggleStatsDesc,
                s.extra2.smMatchScreen, s.extra2.smNotesSection,
                s.extra2.smStatusSection, s.extra2.smBatteryNote
            ))

            SettingsSection.PROVIDERS -> hit(
                s.extra2.tabProviders, s.sourceProvider, s.sourceProviderDesc,
                s.extra4.stremioTitle, s.extra4.stremioDesc
            )

            SettingsSection.APP -> hit(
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
                s.extra2.glassEffects, s.extra2.glassEffectsDesc,
                s.extra3.sectionNavigation, s.extra3.navAutoHide, s.extra3.navAutoHideDesc,
                s.extra4.accentColorTitle, s.extra4.accentColorDesc,
                s.extra4.showStreamingApps, s.extra4.showStreamingAppsDesc
            ) || (debugBuild && hit(
                s.extra2.playerStatsLabel, s.extra2.playerStatsDesc
            ))

            SettingsSection.ALERTS -> hit(
                s.extra2.sectionAlerts,
                s.extra.episodeNotifications, s.extra.episodeNotificationsDesc,
                s.extra.batteryTitle, s.extra.batteryDesc,
                s.extra2.updateAutoCheck, s.extra2.updateAutoCheckDesc,
                s.checkUpdates, s.checkUpdatesDesc
            )

            SettingsSection.NETWORK -> hit(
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

            SettingsSection.DATA -> hit(
                s.dataStorage, s.extra.backupTitle, s.extra.backupDesc,
                s.extra.backupExport, s.extra.backupImport,
                s.clearWatchHistory, s.clearWatchHistoryDesc,
                s.clearSearches, s.clearSearchesDesc,
                s.clearMyList, s.clearMyListDesc,
                s.extra4.storageTitle, s.extra4.storageDesc,
                s.extra4.storageCacheTitle, s.extra4.storageCacheDesc,
                s.extra4.storageClearCache, s.extra4.storageDownloadsTitle,
                s.extra4.storageDownloadsDesc, s.extra4.storageFreeTitle,
                s.extra4.storageFreeDesc, s.extra4.storageOpenDownloads
            )

            SettingsSection.DEBUG -> hit(
                s.sectionDebug, s.settingsLogs, s.settingsLogsDesc,
                s.reportBug, s.reportBugDesc
            )
        }
    }
}

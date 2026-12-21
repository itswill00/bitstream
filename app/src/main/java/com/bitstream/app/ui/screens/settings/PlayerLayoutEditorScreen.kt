package com.bitstream.app.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.PlayerControlId
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.data.PlayerLayoutPrefs
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.screens.player.PlayerControlSpec
import com.bitstream.app.ui.screens.player.PlayerLayoutEditorOverlay
import com.bitstream.app.ui.theme.LocalBitWindow

/**
 * Standalone entry point for the player button layout editor, reachable from
 * Interface settings before a video is open. It edits the same saved layout the
 * in-player editor uses, with separate layouts for landscape and portrait.
 */
@Composable
fun PlayerLayoutEditorScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val landscapeLayout = remember {
        mutableStateMapOf<String, PlayerControlPlacement>().apply {
            putAll(PlayerLayoutPrefs.load(context, landscape = true))
        }
    }
    val portraitLayout = remember {
        mutableStateMapOf<String, PlayerControlPlacement>().apply {
            putAll(PlayerLayoutPrefs.load(context, landscape = false))
        }
    }
    val placements = if (window.isLandscape) landscapeLayout else portraitLayout
    val iconsOnly = remember { InterfacePrefs.playerIconsOnly(context) }
    val showProgress = remember { InterfacePrefs.playerShowProgress(context) }

    fun close() {
        PlayerLayoutPrefs.save(context, window.isLandscape, placements.toMap())
        onClose()
    }

    fun setPlacement(id: PlayerControlId, placement: PlayerControlPlacement) {
        placements[id.key] = PlayerLayoutPrefs.sanitize(placement)
    }

    val specs = listOf(
        PlayerControlSpec(
            id = PlayerControlId.BACK,
            icon = R.drawable.ic_player_back,
            title = s.back,
            contentDescription = s.back,
            circle = true,
            sizeDp = 42
        ),
        PlayerControlSpec(
            id = PlayerControlId.LOCK,
            icon = R.drawable.ic_player_lock,
            title = s.extra.lock,
            contentDescription = s.extra.lock,
            circle = true,
            sizeDp = 40
        ),
        PlayerControlSpec(
            id = PlayerControlId.SETTINGS,
            icon = R.drawable.ic_player_settings,
            title = s.extra4.playerSettings,
            contentDescription = s.extra4.playerSettings,
            circle = true,
            sizeDp = 40
        ),
        PlayerControlSpec(
            id = PlayerControlId.REWIND,
            icon = R.drawable.ic_player_replay,
            title = s.extra.rewind,
            contentDescription = s.extra.rewind,
            circle = true,
            sizeDp = 56
        ),
        PlayerControlSpec(
            id = PlayerControlId.PLAY,
            icon = R.drawable.ic_player_play,
            title = s.extra.playerPlay,
            contentDescription = s.extra.playerPlay,
            circle = true,
            large = true,
            sizeDp = 74
        ),
        PlayerControlSpec(
            id = PlayerControlId.FORWARD,
            icon = R.drawable.ic_player_forward,
            title = s.extra.forward,
            contentDescription = s.extra.forward,
            circle = true,
            sizeDp = 56
        ),
        PlayerControlSpec(
            id = PlayerControlId.SMOOTH,
            icon = R.drawable.ic_player_smooth,
            title = s.extra2.smoothMotion,
            contentDescription = s.extra2.smoothMotion
        ),
        PlayerControlSpec(
            id = PlayerControlId.SUBTITLES,
            icon = R.drawable.ic_player_cc,
            label = if (iconsOnly) null else "CC",
            title = s.subtitles,
            contentDescription = s.subtitles
        ),
        PlayerControlSpec(
            id = PlayerControlId.AUDIO,
            icon = R.drawable.ic_player_audio,
            label = if (iconsOnly) null else s.audio,
            title = s.audio,
            contentDescription = s.audio
        ),
        PlayerControlSpec(
            id = PlayerControlId.SPEED,
            icon = R.drawable.ic_player_speed,
            label = if (iconsOnly) null else s.speed,
            title = s.speed,
            contentDescription = s.speed
        ),
        PlayerControlSpec(
            id = PlayerControlId.ASPECT,
            icon = R.drawable.ic_player_aspect,
            label = if (iconsOnly) null else s.extra2.aspectLabel,
            title = s.extra2.aspectLabel,
            contentDescription = s.extra2.aspectLabel
        ),
        PlayerControlSpec(
            id = PlayerControlId.QUALITY,
            icon = R.drawable.ic_player_quality,
            label = if (iconsOnly) null else s.quality,
            title = s.quality,
            contentDescription = s.quality
        ),
        PlayerControlSpec(
            id = PlayerControlId.SOURCE,
            icon = R.drawable.ic_player_sources,
            label = if (iconsOnly) null else s.source,
            title = s.source,
            contentDescription = s.source
        ),
        PlayerControlSpec(
            id = PlayerControlId.NEXT,
            icon = R.drawable.ic_player_next,
            label = if (iconsOnly) null else s.nextEpisode,
            title = s.nextEpisode,
            contentDescription = s.nextEpisode
        ),
        PlayerControlSpec(
            id = PlayerControlId.EPISODES,
            icon = R.drawable.ic_player_episodes,
            label = if (iconsOnly) null else s.episodes,
            title = s.episodes,
            contentDescription = s.episodes
        )
    )

    BackHandler { close() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1C2A3A), Color(0xFF0B1018), Color(0xFF05070B))
                )
            )
    ) {
        PlayerLayoutEditorOverlay(
            specs = specs,
            placements = placements,
            showProgress = showProgress,
            onPlacementChange = { id, placement -> setPlacement(id, placement) },
            onReset = { placements.clear() },
            onDone = { close() }
        )
    }
}

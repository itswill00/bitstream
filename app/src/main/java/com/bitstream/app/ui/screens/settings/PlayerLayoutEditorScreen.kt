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
 * in-player editor uses.
 */
@Composable
fun PlayerLayoutEditorScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val placements = remember {
        mutableStateMapOf<String, PlayerControlPlacement>().apply {
            putAll(PlayerLayoutPrefs.load(context))
        }
    }

    fun close() {
        PlayerLayoutPrefs.save(context, placements.toMap())
        onClose()
    }

    fun move(id: PlayerControlId, dx: Float, dy: Float) {
        val current = PlayerLayoutPrefs.resolve(placements, id, window.isLandscape)
        val next = current.copy(
            x = (current.x + dx).coerceIn(0.02f, 0.98f),
            y = (current.y + dy).coerceIn(0.04f, 0.96f)
        )
        if (PlayerLayoutPrefs.isDefault(id, next, window.isLandscape)) {
            placements.remove(id.key)
        } else {
            placements[id.key] = next
        }
    }

    fun resize(id: PlayerControlId, scale: Float) {
        val current = PlayerLayoutPrefs.resolve(placements, id, window.isLandscape)
        val next = current.copy(scale = scale)
        if (PlayerLayoutPrefs.isDefault(id, next, window.isLandscape)) {
            placements.remove(id.key)
        } else {
            placements[id.key] = next
        }
    }

    val specs = listOf(
        PlayerControlSpec(
            id = PlayerControlId.BACK,
            icon = R.drawable.ic_player_back,
            contentDescription = s.back,
            circle = true
        ),
        PlayerControlSpec(
            id = PlayerControlId.LOCK,
            icon = R.drawable.ic_player_lock,
            contentDescription = s.extra.lock,
            circle = true
        ),
        PlayerControlSpec(
            id = PlayerControlId.SETTINGS,
            icon = R.drawable.ic_player_settings,
            contentDescription = s.extra4.playerSettings,
            circle = true
        ),
        PlayerControlSpec(
            id = PlayerControlId.REWIND,
            icon = R.drawable.ic_player_replay,
            contentDescription = s.extra.rewind,
            circle = true
        ),
        PlayerControlSpec(
            id = PlayerControlId.PLAY,
            icon = R.drawable.ic_player_play,
            contentDescription = s.extra.playerPlay,
            circle = true,
            large = true
        ),
        PlayerControlSpec(
            id = PlayerControlId.FORWARD,
            icon = R.drawable.ic_player_forward,
            contentDescription = s.extra.forward,
            circle = true
        ),
        PlayerControlSpec(
            id = PlayerControlId.SMOOTH,
            icon = R.drawable.ic_player_smooth,
            contentDescription = s.extra2.smoothMotion
        ),
        PlayerControlSpec(
            id = PlayerControlId.SUBTITLES,
            icon = R.drawable.ic_player_cc,
            label = s.subtitles,
            contentDescription = s.subtitles
        ),
        PlayerControlSpec(
            id = PlayerControlId.AUDIO,
            icon = R.drawable.ic_player_audio,
            label = s.audio,
            contentDescription = s.audio
        ),
        PlayerControlSpec(
            id = PlayerControlId.SPEED,
            icon = R.drawable.ic_player_speed,
            label = s.speed,
            contentDescription = s.speed
        ),
        PlayerControlSpec(
            id = PlayerControlId.ASPECT,
            icon = R.drawable.ic_player_aspect,
            label = s.extra2.aspectLabel,
            contentDescription = s.extra2.aspectLabel
        ),
        PlayerControlSpec(
            id = PlayerControlId.QUALITY,
            icon = R.drawable.ic_player_quality,
            label = s.quality,
            contentDescription = s.quality
        ),
        PlayerControlSpec(
            id = PlayerControlId.SOURCE,
            icon = R.drawable.ic_player_sources,
            label = s.source,
            contentDescription = s.source
        ),
        PlayerControlSpec(
            id = PlayerControlId.NEXT,
            icon = R.drawable.ic_player_next,
            label = s.nextEpisode,
            contentDescription = s.nextEpisode
        ),
        PlayerControlSpec(
            id = PlayerControlId.EPISODES,
            icon = R.drawable.ic_player_episodes,
            label = s.episodes,
            contentDescription = s.episodes
        )
    )

    BackHandler { close() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF12151C), Color(0xFF05070B))))
    ) {
        PlayerLayoutEditorOverlay(
            specs = specs,
            placements = placements,
            landscape = window.isLandscape,
            onMove = { id, dx, dy -> move(id, dx, dy) },
            onResize = { id, scale -> resize(id, scale) },
            onReset = { placements.clear() },
            onDone = { close() }
        )
    }
}

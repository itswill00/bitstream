package com.bitstream.app.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.PlayerControlAction
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.data.PlayerControlSlot
import com.bitstream.app.data.PlayerLayoutPrefs
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.screens.player.PlayerLayoutEditorOverlay
import com.bitstream.app.ui.screens.player.playerControlSpec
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
    val defaults = remember { PlayerLayoutPrefs.defaultAssignments() }
    var assignments by remember { mutableStateOf(PlayerLayoutPrefs.loadAssignments(context)) }
    var hiddenSlots by remember { mutableStateOf(PlayerLayoutPrefs.loadHidden(context)) }
    val iconsOnly = remember { InterfacePrefs.playerIconsOnly(context) }
    val showProgress = remember { InterfacePrefs.playerShowProgress(context) }

    fun close() {
        PlayerLayoutPrefs.save(context, window.isLandscape, placements.toMap())
        PlayerLayoutPrefs.saveAssignments(context, assignments)
        PlayerLayoutPrefs.saveHidden(context, hiddenSlots)
        onClose()
    }

    fun setPlacement(id: PlayerControlSlot, placement: PlayerControlPlacement) {
        placements[id.key] = PlayerLayoutPrefs.sanitize(placement)
    }

    fun assignAction(slot: PlayerControlSlot, action: PlayerControlAction) {
        assignments = PlayerLayoutPrefs.reassign(assignments, slot, action)
    }

    fun toggleVisibility(slot: PlayerControlSlot) {
        hiddenSlots = PlayerLayoutPrefs.toggleHidden(hiddenSlots, slot)
    }

    val specs = PlayerControlSlot.values().map { slot ->
        val action = assignments[slot] ?: defaults.getValue(slot)
        playerControlSpec(
            slot = slot,
            action = action,
            s = s,
            iconsOnly = iconsOnly,
            hidden = slot in hiddenSlots
        )
    }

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
            onActionChange = { slot, action -> assignAction(slot, action) },
            onVisibilityToggle = { slot -> toggleVisibility(slot) },
            onReset = {
                placements.clear()
                assignments = defaults
                hiddenSlots = emptySet()
            },
            onDone = { close() }
        )
    }
}

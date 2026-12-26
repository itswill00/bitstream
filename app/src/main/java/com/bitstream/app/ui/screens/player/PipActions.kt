package com.bitstream.app.ui.screens.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Bridges the picture in picture window's action buttons back to the player.
 *
 * The player registers the callbacks while it is on screen and clears them when
 * it is disposed, so nothing outlives the player. The actions themselves are
 * [android.app.RemoteAction]s whose PendingIntents target [PipActionReceiver].
 */
object PipActions {
    var onPlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null

    /** The player left the screen for good: PiP closed, or Home pressed on TV. */
    var onLeave: (() -> Unit)? = null

    fun clear() {
        onPlayPause = null
        onNext = null
        onLeave = null
    }
}

/** Receives the PiP window's buttons. Declared not exported in the manifest. */
class PipActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PLAY_PAUSE -> PipActions.onPlayPause?.invoke()
            ACTION_NEXT -> PipActions.onNext?.invoke()
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.bitstream.app.pip.PLAY_PAUSE"
        const val ACTION_NEXT = "com.bitstream.app.pip.NEXT"
    }
}

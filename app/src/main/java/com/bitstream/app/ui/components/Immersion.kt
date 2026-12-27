package com.bitstream.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * A dialog opens its own window, which brings the system bars back. Call inside
 * dialog content so they stay hidden over a full screen video.
 */
@Composable
internal fun KeepImmersion() {
    val dialog = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val activity = LocalContext.current.findActivity() ?: return
    SideEffect {
        val host = ViewCompat.getRootWindowInsets(activity.window.decorView) ?: return@SideEffect
        if (host.isVisible(WindowInsetsCompat.Type.statusBars())) return@SideEffect
        WindowCompat.getInsetsController(dialog, dialog.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

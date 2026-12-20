package com.bitstream.app.ui.tv

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether the app is running on a television. Layout branches on this instead
 * of window size, because a 1080p TV is only about 960 dp wide and otherwise
 * looks like a large phone in landscape.
 */
object TvMode {
    @Volatile
    private var cached: Boolean? = null

    fun isTv(context: Context): Boolean {
        cached?.let { return it }
        val app = context.applicationContext
        val uiMode = app.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val leanback = app.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        val tv = resolve(uiMode?.currentModeType, leanback)
        cached = tv
        return tv
    }

    /**
     * Pure decision used by both the device check and unit tests. A TV reports
     * either the television UI mode or the leanback feature.
     */
    fun resolve(uiModeType: Int?, hasLeanback: Boolean): Boolean =
        uiModeType == Configuration.UI_MODE_TYPE_TELEVISION || hasLeanback
}

/** True while the composition is rendering the Android TV shell. */
val LocalIsTv = staticCompositionLocalOf { false }

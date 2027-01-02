package com.bitstream.app.data

import android.content.Context

/** An installed streaming or media app that can be opened from the Home shortcuts row. */
data class StreamingApp(
    val label: String,
    val packageName: String
)

/**
 * Well-known streaming apps. Bitstream cannot play official services itself, so
 * these are shortcuts that open the installed official app when one exists.
 */
object StreamingApps {
    private val known = listOf(
        StreamingApp("Netflix", "com.netflix.mediaclient"),
        StreamingApp("Prime Video", "com.amazon.avod.thirdpartyclient"),
        StreamingApp("Disney+", "com.disney.disneyplus"),
        StreamingApp("Crunchyroll", "com.crunchyroll.crunchyroid"),
        StreamingApp("YouTube", "com.google.android.youtube"),
        StreamingApp("Max", "com.wbd.stream"),
        StreamingApp("Hulu", "com.hulu.plus"),
        StreamingApp("JioHotstar", "com.jio.media.ondemand"),
        StreamingApp("Hotstar", "in.startv.hotstar"),
        StreamingApp("ZEE5", "com.graymatrix.did"),
        StreamingApp("SonyLIV", "com.sonyliv"),
        StreamingApp("MX Player", "com.mxtech.videoplayer.ad"),
        StreamingApp("Stremio", "com.stremio.one"),
        StreamingApp("Kodi", "org.xbmc.kodi"),
        StreamingApp("VLC", "org.videolan.vlc")
    )

    /** Known streaming apps that are actually installed and launchable. */
    fun installed(context: Context): List<StreamingApp> {
        val pm = context.packageManager
        return known.filter { app ->
            runCatching { pm.getLaunchIntentForPackage(app.packageName) != null }
                .getOrDefault(false)
        }
    }
}

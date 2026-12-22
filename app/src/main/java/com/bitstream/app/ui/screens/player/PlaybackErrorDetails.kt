package com.bitstream.app.ui.screens.player

import android.content.Context
import androidx.media3.common.PlaybackException
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.DeviceInfo
import com.bitstream.app.engine.redactUrlForLog
import com.bitstream.app.engine.redactUrlsInText

/**
 * Diagnostics copied from the playback error overlay. URLs carrying tokens are
 * redacted the same way as the in-app logs so the clipboard text is safe to
 * paste into a public issue.
 */
internal fun formatPlaybackErrorDetails(
    device: String,
    codeName: String,
    code: Int,
    message: String?,
    cause: String?,
    url: String,
    logTail: String? = null
): String = buildString {
    appendLine("Bitstream playback error")
    appendLine(device.trim())
    appendLine("Error: $codeName ($code)")
    message?.takeIf { it.isNotBlank() }?.let {
        appendLine("Message: ${redactUrlsInText(it)}")
    }
    cause?.takeIf { it.isNotBlank() }?.let {
        appendLine("Cause: ${redactUrlsInText(it)}")
    }
    appendLine("Stream: ${redactUrlForLog(url)}")
    logTail?.takeIf { it.isNotBlank() }?.let {
        appendLine()
        appendLine("--- recent log ---")
        append(redactUrlsInText(it))
    }
}

internal fun playbackErrorDetails(
    error: PlaybackException,
    url: String,
    context: Context
): String = formatPlaybackErrorDetails(
    device = DeviceInfo.summary(context),
    codeName = error.errorCodeName,
    code = error.errorCode,
    message = error.message,
    cause = error.cause?.let { "${it.javaClass.simpleName}: ${it.message.orEmpty()}" },
    url = url,
    logTail = AppLog.text(40)
)

package com.bitstream.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Shares a title as a `bitstream://` deep link, in the same format the app
 * already handles on open, so the receiving device lands on the detail page.
 */
fun shareTitle(
    context: Context,
    title: String,
    apiName: String?,
    url: String,
    chooserLabel: String
) {
    val link = "bitstream://detail?api=${Uri.encode(apiName.orEmpty())}&url=${Uri.encode(url)}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "$title\n$link")
    }
    runCatching { context.startActivity(Intent.createChooser(intent, chooserLabel)) }
}

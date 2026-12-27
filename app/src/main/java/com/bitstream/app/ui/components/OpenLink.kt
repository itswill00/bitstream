package com.bitstream.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Opens a web page, or shows its address when nothing can, as on most TVs. */
fun openLink(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { NoticeBus.show(url) }
}

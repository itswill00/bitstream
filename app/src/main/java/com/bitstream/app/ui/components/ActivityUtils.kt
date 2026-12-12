package com.bitstream.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** The Activity hosting a (possibly wrapped) context, or null. */
internal fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

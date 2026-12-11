package com.bitstream.app.ui.components

import kotlin.math.abs

/** "+1.20 s" / "-0.50 s" / "0.00 s" — shared subtitle delay readout. */
fun subtitleOffsetText(ms: Long): String {
    if (ms == 0L) return "0.00 s"
    val sign = if (ms > 0) "+" else "\u2212"
    return "%s%.2f s".format(sign, abs(ms) / 1000.0)
}

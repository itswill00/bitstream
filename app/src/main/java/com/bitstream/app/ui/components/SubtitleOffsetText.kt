package com.bitstream.app.ui.components

import java.util.Locale
import kotlin.math.abs

/** "+1.20 s" / "-0.50 s" / "0.00 s", the shared subtitle delay readout. */
fun subtitleOffsetText(ms: Long): String {
    if (ms == 0L) return "0.00 s"
    val sign = if (ms > 0) "+" else "\u2212"
    // Force the US locale so the digits and the decimal point stay ASCII in every
    // app language (Arabic, Persian and others would otherwise use own numerals).
    return String.format(Locale.US, "%s%.2f s", sign, abs(ms) / 1000.0)
}

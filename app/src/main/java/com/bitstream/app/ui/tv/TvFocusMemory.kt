package com.bitstream.app.ui.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/** The item last focused on each page, so Back lands on it again. */
object TvFocusMemory {
    private val lastByPage = HashMap<String, String>()

    /** True while a page is shown again because the one above it closed. */
    var returning = false

    /** The item that had focus last, so an overlay can hand it back. */
    private var lastFocused: FocusRequester? = null

    /** Gives focus back to that item, if it is still on screen. */
    fun restoreLast() {
        lastFocused?.let { runCatching { it.requestFocus() } }
    }

    fun last(page: String): String? = lastByPage[page]

    fun remember(page: String, id: String) {
        lastByPage[page] = id
    }

    fun rememberFocused(requester: FocusRequester) {
        lastFocused = requester
    }
}

/**
 * On TV, takes focus again after Back when this was the last item in use on
 * [page], instead of leaving focus on the rail. [id] names the item on its page.
 */
@Composable
fun Modifier.tvRemembersFocus(page: String, id: String): Modifier {
    if (!LocalIsTv.current) return this
    val requester = remember { FocusRequester() }
    // Decided once when the item is built, not on every focus move.
    val restore = remember { TvFocusMemory.returning && TvFocusMemory.last(page) == id }
    if (restore) {
        LaunchedEffect(Unit) {
            // After the rail and the page have taken their initial focus.
            withFrameNanos { }
            withFrameNanos { }
            runCatching { requester.requestFocus() }
            // Items composed later, by scrolling, must not take focus back.
            TvFocusMemory.returning = false
        }
    }
    return this
        .focusRequester(requester)
        .onFocusChanged {
            if (it.isFocused || it.hasFocus) {
                TvFocusMemory.remember(page, id)
                TvFocusMemory.rememberFocused(requester)
            }
        }
}

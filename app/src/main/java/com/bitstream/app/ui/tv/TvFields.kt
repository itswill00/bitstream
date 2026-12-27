package com.bitstream.app.ui.tv

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.SoftwareKeyboardController

/**
 * Leaves a text field after the keyboard's action. A remote needs somewhere to
 * go, so on TV focus moves on instead of vanishing to the rail.
 */
fun FocusManager.leaveField(isTv: Boolean, keyboard: SoftwareKeyboardController?) {
    if (!isTv) {
        clearFocus()
        return
    }
    keyboard?.hide()
    moveFocus(FocusDirection.Down)
}

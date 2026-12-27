package com.bitstream.app.ui.components

import com.bitstream.app.ui.i18n.LocalStrings
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.TvFocusColor
import com.bitstream.app.ui.tv.leaveField

/**
 * A compact glass search field: magnifier, hint, text and a clear button. Shared
 * so the settings, library and provider screens all look the same.
 */
@Composable
fun GlassSearchField(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    /** A link rather than a search: URL keyboard and no autocorrect. */
    url: Boolean = false
) {
    val focusManager = LocalFocusManager.current
    val s = LocalStrings.current
    val isTv = LocalIsTv.current
    var focused by remember { mutableStateOf(false) }
    val input = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = SmoothCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.hasFocus }
            .then(
                if (isTv && focused) {
                    Modifier.border(3.dp, TvFocusColor, shape)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(InkSurfaceVariant)
            // Same height with and without the clear button.
            .heightIn(min = 44.dp)
            .padding(start = 16.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchGlyph(size = 20.dp, color = CloudMuted)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = CloudFaint,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(BitCyan),
                // A remote passing over the field must not open the keyboard.
                keyboardOptions = if (url) {
                    KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                        showKeyboardOnFocus = !isTv
                    )
                } else {
                    KeyboardOptions(imeAction = ImeAction.Search, showKeyboardOnFocus = !isTv)
                },
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.leaveField(isTv, keyboard)
                        onSearch?.invoke()
                    },
                    onDone = {
                        focusManager.leaveField(isTv, keyboard)
                        onSearch?.invoke()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(input)
                    // The label only while empty, or it hides the typed text from TalkBack.
                    .then(if (value.isEmpty()) Modifier.semantics { contentDescription = placeholder } else Modifier)
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Pressable(
                onClick = {
                    onChange("")
                    // The keyboard stays as it was, ready for a new query. A
                    // remote needs somewhere to go once this button is gone.
                    if (isTv) input.requestFocus()
                },
                modifier = Modifier.semantics { contentDescription = s.clear }
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(InkSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✕",
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

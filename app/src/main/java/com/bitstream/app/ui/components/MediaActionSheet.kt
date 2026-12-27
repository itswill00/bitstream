package com.bitstream.app.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.ui.tv.swallowHeldSelect
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape

/** One row in a [MediaActionSheet]. [icon] is a drawable resource, or null. */
data class MediaAction(
    val label: String,
    val icon: Int? = null,
    val onClick: () -> Unit
)

/**
 * A bottom action sheet for a poster long-press: add or remove from the list,
 * share, and so on. A [Dialog] anchored to the bottom keeps the glass language
 * without pulling in a Material bottom-sheet dependency, and tapping outside or
 * pressing back dismisses it.
 */
@Composable
fun MediaActionSheet(
    title: String,
    subtitle: String?,
    actions: List<MediaAction>,
    onDismiss: () -> Unit
) {
    val window = LocalBitWindow.current
    val actionsMaxHeight = if (window.isLandscape) {
        (window.height * 0.58f).coerceIn(120.dp, 320.dp)
    } else {
        (window.height * 0.55f).coerceIn(200.dp, 420.dp)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            // The sheet must reach the real bottom edge; with the default the
            // window is already inset and navigationBarsPadding double-pads it.
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            // Taps beside and below the sheet dismiss it too, as on tablets.
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
        ) {
            // Tapping the empty area above the sheet dismisses it.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .navigationBarsPadding()
                    .swallowHeldSelect()
                    .glassSurface(SmoothCornerShape(24.dp), tint = InkSurface)
                    // Taps inside stay on the sheet.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(vertical = if (window.isCompactLandscape) 8.dp else 12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = actionsMaxHeight)
                        .verticalScroll(rememberScrollState())
                ) {
                    actions.forEach { action ->
                        Pressable(
                            onClick = {
                                onDismiss()
                                action.onClick()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start
                            ) {
                                if (action.icon != null) {
                                    Icon(
                                        painter = painterResource(action.icon),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(16.dp))
                                }
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.bitstream.app.ui.components

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.navigation.NavUnfold
import com.bitstream.app.ui.theme.CloudMuted

/**
 * The one "nothing here" surface: a centred message with an optional action.
 *
 * Screens used to hand-roll this with different spacing, wording and button
 * styles (or, worse, reuse an unrelated error string). A single component keeps
 * empty and error states looking and behaving the same everywhere.
 *
 * [modifier] defaults to the full size, which is the common case. A caller that
 * sits inside a list item passes a bounded height instead.
 */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier.fillMaxSize(),
    icon: Int? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    // Nothing here scrolls, so a folded nav bar could not be swiped back.
    LaunchedEffect(Unit) { NavUnfold.request() }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = CloudMuted,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.height(12.dp))
            }
            Text(
                text = message,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            if (action != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                GhostButton(text = action, onClick = onAction)
            }
        }
    }
}

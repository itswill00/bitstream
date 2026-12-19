package com.bitstream.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted

/**
 * Optional, low-frequency request to support Bitstream. Triggering and
 * frequency live in SupportPromptPrefs / MainActivity, so this dialog only
 * handles presentation and the three choices.
 */
@Composable
fun SupportPromptDialog(
    onSupport: () -> Unit,
    onLater: () -> Unit,
    onNever: () -> Unit
) {
    val s = LocalStrings.current
    GlassDialog(onDismiss = onLater) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BitCyan.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_set_heart),
                    contentDescription = null,
                    tint = BitCyan,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.extra.supportPromptTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = s.extra.supportPromptBody,
            style = MaterialTheme.typography.bodyMedium,
            color = CloudMuted
        )
        Spacer(Modifier.height(20.dp))
        GlassDialogActions {
            GlassDialogButton(
                label = s.extra.supportPromptLater,
                onClick = onLater,
                modifier = Modifier.weight(1f)
            )
            GlassDialogButton(
                label = s.extra.supportPromptAction,
                onClick = onSupport,
                modifier = Modifier.weight(1f),
                primary = true
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Pressable(onClick = onNever) {
                Text(
                    text = s.extra.supportPromptNever,
                    color = CloudMuted,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

package com.bitstream.app.ui.components

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.R
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.i18n.LocalStrings

/**
 * Compact trigger for choosing a provider. Shows the active source in a single
 * pill so it can sit in an existing bar instead of taking a row of its own,
 * mirroring CloudStream's single home source control.
 */
@Composable
fun ProviderPickerPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Pressable(
        onClick = onClick,
        modifier = modifier.semantics {
            if (!contentDescription.isNullOrBlank()) {
                this.contentDescription = contentDescription
            }
        }
    ) {
        Row(
            // The natural width: in a scrolling row the space is unbounded, and a
            // weighted name would measure as nothing.
            modifier = Modifier
                .width(IntrinsicSize.Max)
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_set_layers),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Shrinks first, so a long name keeps the arrow on screen.
                modifier = Modifier.weight(1f, fill = false).widthIn(max = 150.dp)
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                painter = painterResource(R.drawable.ic_set_expand),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * Bottom sheet for picking the active provider. CloudStream lists sources in a
 * scrollable sheet instead of a persistent chip row; one row per provider keeps
 * long lists readable and gives the current choice a clear check mark.
 */
@Composable
fun ProviderPickerSheet(
    title: String,
    providers: List<String>,
    selected: String?,
    allLabel: String,
    pinned: Set<String> = emptySet(),
    onTogglePin: ((String) -> Unit)? = null,
    /** Providers that can actually appear on Home; others cannot be pinned. */
    pinnable: Set<String>? = null,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val ordered = remember(providers, pinned) {
        providers.sortedBy { if (it in pinned) 0 else 1 }
    }
    val sheetScrollMax = if (window.isLandscape) {
        (window.height * 0.52f).coerceIn(150.dp, 380.dp)
    } else {
        (window.height * 0.58f).coerceIn(240.dp, 480.dp)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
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
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .navigationBarsPadding()
                    .glassSurface(SmoothCornerShape(24.dp), tint = InkSurface)
                    // Taps inside stay on the sheet.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(vertical = if (window.isCompactLandscape) 10.dp else 16.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                val anyPinnable = onTogglePin != null &&
                    (pinnable == null || providers.any { it in pinnable })
                if (anyPinnable) {
                    Text(
                        text = s.extra4.pinProviderHint,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                // Open on the current provider, not at the top of a long list.
                LazyColumn(
                    state = rememberLazyListState(
                        initialFirstVisibleItemIndex = if (selected == null) 0
                        else ordered.indexOf(selected).coerceAtLeast(0)
                    ),
                    modifier = Modifier
                        .heightIn(max = sheetScrollMax)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "all") {
                        PickerRow(
                            title = allLabel,
                            selected = selected == null,
                            onClick = { onSelect(null) }
                        )
                    }
                    items(ordered, key = { it }) { provider ->
                        val isPinned = provider in pinned
                        val canPin = onTogglePin != null &&
                            (pinnable == null || provider in pinnable)
                        PickerRow(
                            title = provider,
                            selected = selected == provider,
                            trailing = if (isPinned) {
                                {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_set_bookmark),
                                        contentDescription = s.extra4.pinnedLabel,
                                        tint = BitCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            onLongClick = if (canPin) {
                                onTogglePin?.let { toggle -> { toggle(provider) } }
                            } else {
                                null
                            },
                            onClick = { onSelect(provider) }
                        )
                    }
                    item(key = "tail") { Spacer(Modifier.height(4.dp)) }
                }
            }
        }
    }
}

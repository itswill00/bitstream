package com.bitstream.app.ui.components

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.engine.SourceHealth
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkOutline
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvInitialFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * The shared window and motion for the picker overlays: one opaque surface that
 * fades and lifts as a whole, and an exit that plays before the host is told to
 * drop it. The window used to appear with the page already hidden and vanish the
 * frame it was dismissed.
 *
 * [content] receives the close action so the header can play the same exit as
 * the back gesture.
 */
@Composable
private fun PickerFrame(
    onClose: () -> Unit,
    windowInsets: WindowInsets,
    content: @Composable (hide: () -> Unit) -> Unit
) {
    var closing by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun hide() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, Motion.settle())
            onClose()
        }
    }

    LaunchedEffect(Unit) { progress.animateTo(1f, Motion.travel()) }

    Dialog(
        onDismissRequest = { hide() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            // Without this the dialog window is inset to the safe area, so the
            // status bar and navigation bar show whatever is behind the picker.
            decorFitsSystemWindows = false
        )
    ) {
        KeepImmersion()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    alpha = p
                    // The sheet pushes in from the same side, and by the same
                    // fraction, as a page change, so a picker and a pushed screen
                    // are the same movement.
                    translationX = size.width * (1f - p) / Motion.SheetTravel
                    val scale = 0.96f + 0.04f * p
                    scaleX = scale
                    scaleY = scale
                }
                .background(Ink)
                .windowInsetsPadding(windowInsets)
        ) {
            content(::hide)
        }
    }
}

/**
 * Fullscreen picker overlay (CloudStream style), shared by the player (source,
 * subtitle, episode, quality, audio, speed, style) and the detail page (source),
 * so both stay visually identical.
 */
@Composable
fun PickerOverlay(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable () -> Unit
) {
    val window = LocalBitWindow.current
    PickerFrame(onClose = onClose, windowInsets = windowInsets) { hide ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = window.pagePadding)
            ) {
                Spacer(Modifier.height(if (window.isCompactLandscape) 6.dp else 12.dp))
                PickerHeader(title, subtitle, hide)
                Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    content()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/**
 * Centered, content-sized counterpart of [PickerOverlay] for settings and short
 * pickers. ExoPlayer keeps its settings and track choices in a dialog over the
 * video instead of taking over the whole screen; this keeps that context while
 * still fitting tall content by scrolling inside a capped card.
 */
@Composable
fun PickerDialog(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    maxWidth: Dp = 560.dp,
    maxHeightFraction: Float = 0.88f,
    content: @Composable () -> Unit
) {
    val window = LocalBitWindow.current
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    fun hide() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, Motion.settle())
            onClose()
        }
    }

    LaunchedEffect(Unit) { progress.animateTo(1f, Motion.settle()) }
    val maxHeight = (window.height * maxHeightFraction).coerceAtLeast(200.dp)
    val compact = window.isCompactLandscape
    val maxContentHeight = (maxHeight - if (compact) 56.dp else 72.dp)
        .coerceAtLeast(80.dp)
    Dialog(
        onDismissRequest = { hide() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        KeepImmersion()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = 0.58f * progress.value.coerceIn(0f, 1f)))
                }
                .windowInsetsPadding(windowInsets)
                .pointerInput(Unit) { detectTapGestures { hide() } },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = if (compact) 12.dp else 16.dp)
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1f)
                        alpha = p
                        scaleX = 0.95f + 0.05f * p
                        scaleY = 0.95f + 0.05f * p
                    }
                    .glassSurface(SmoothCornerShape(24.dp), tint = Ink)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(
                        horizontal = if (compact) 16.dp else 20.dp,
                        vertical = if (compact) 10.dp else 14.dp
                    )
            ) {
                PickerHeader(title, subtitle, ::hide)
                Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxContentHeight)
                        .verticalScroll(rememberScrollState())
                ) {
                    content()
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/**
 * Lazy counterpart of [PickerOverlay] for lists that can run long, such as the
 * source picker. A plain [Column] composes and lays out every row the moment the
 * overlay opens, which is what made a long source list freeze on open; a
 * [LazyColumn] only builds the rows that are on screen and recycles as the list
 * scrolls. The header, background and entrance animation are identical, so the
 * two are interchangeable from the outside.
 */
@Composable
fun PickerOverlayLazy(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: LazyListScope.() -> Unit
) {
    val window = LocalBitWindow.current
    PickerFrame(onClose = onClose, windowInsets = windowInsets) { hide ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = window.pagePadding)
            ) {
                Spacer(Modifier.height(if (window.isCompactLandscape) 6.dp else 12.dp))
                PickerHeader(title, subtitle, hide)
                Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 16.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

/** The back button plus title/subtitle header shared by every picker overlay. */
@Composable
fun PickerHeader(title: String, subtitle: String?, onClose: () -> Unit) {
    val s = LocalStrings.current
    val isTv = LocalIsTv.current
    val requester = remember { FocusRequester() }
    var backFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    if (isTv) {
        // With no chosen row to take focus, move from Back to the first option,
        // waiting a moment for lists that are still loading.
        LaunchedEffect(Unit) {
            repeat(3) { withFrameNanos { } }
            // Slow lists can take a while; stop as soon as focus leaves Back.
            while (backFocused && !focusManager.moveFocus(FocusDirection.Down)) {
                delay(150)
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Pressable(
            onClick = onClose,
            modifier = Modifier
                .onFocusChanged { backFocused = it.hasFocus }
                .semantics { contentDescription = s.back }
                .tvInitialFocus(requester, enabled = isTv)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "‹",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CloudMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Fullscreen split picker: a fixed panel on the left for actions or groups, and a
 * scrollable list on the right. The single long column used to bury the actions
 * at the bottom of a scroll; here they are always reachable, and every picker
 * (subtitles, download, episodes) shares the header and the panel width.
 */
@Composable
fun PickerSplitOverlay(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    panelWidth: Dp = LocalBitWindow.current.let { window ->
        // A narrow portrait window cannot spare a 220dp panel: the list beside
        // it would be too thin to read. Let the panel shrink with the window.
        val minWidth = if (window.width < 480.dp) 136f else 220f
        (
            window.width.value *
                if (window.isLandscape) 0.30f else 0.34f
            ).coerceIn(minWidth, 340f).dp
    },
    showPanel: Boolean = true,
    contentState: LazyListState = rememberLazyListState(),
    panel: LazyListScope.() -> Unit,
    content: LazyListScope.() -> Unit
) {
    val window = LocalBitWindow.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            // Drawn over the player, not in a dialog: swallow taps on empty
            // space so they cannot reach the hidden controls underneath.
            .pointerInput(Unit) { detectTapGestures { } }
            .windowInsetsPadding(windowInsets)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = window.pagePadding)
        ) {
            Spacer(Modifier.height(if (window.isCompactLandscape) 6.dp else 12.dp))
            PickerHeader(title, subtitle, onClose)
            Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 16.dp))
            Row(Modifier.fillMaxWidth().weight(1f)) {
                // Left: actions or groups, always reachable without scrolling.
                if (showPanel) {
                    LazyColumn(modifier = Modifier.width(panelWidth).fillMaxHeight()) {
                        panel()
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                    Spacer(Modifier.width(if (window.width < 480.dp) 10.dp else 16.dp))
                }
                // Right: the list.
                LazyColumn(
                    state = contentState,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    content()
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

/** One row in a picker overlay (source, subtitle, episode, quality, ...). */
@Composable
fun PickerRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean = false,
    showChevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan.copy(alpha = 0.14f) else InkSurfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(Motion.Standard),
        label = "optionBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) BitCyan else Color.White,
        animationSpec = tween(Motion.Standard),
        label = "optionFg"
    )
    val haptics = rememberHaptics()
    val isTv = LocalIsTv.current
    val requester = remember { FocusRequester() }
    Pressable(onClick = {
        haptics.play(Haptic.Tap)
        onClick()
    }, onLongClick = onLongClick, modifier = Modifier
        .fillMaxWidth()
        .semantics { this.selected = selected }
        .tvInitialFocus(requester, enabled = isTv && selected)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(16.dp), tint = bg)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                // A single layout with a faded trailing edge instead of FitTitle's
                // stepping auto-size: fitting a size does several text layouts per
                // row, and a long source list does that for every row on open.
                FadingText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = fg,
                    maxLines = 1
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
            if (selected) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "✓",
                    color = BitCyan,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (showChevron) {
                Spacer(Modifier.width(10.dp))
                Text(text = "›", color = CloudMuted, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

/**
 * A selectable chip for the picker's filter rows (resolution, language, genre).
 *
 * Unselected chips use the full surface variant plus an outline instead of a
 * translucent variant: over the picker sheet's InkSurface the translucent fill
 * was nearly invisible and the chips read as a flat field. The selected chip
 * mirrors the other selected pills in the app (white fill, ink text) so the
 * choice has maximum contrast and does not rely on white text on a grey tint.
 */
@Composable
fun PickerChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(Motion.Standard),
        label = "chipFg"
    )
    val outline by animateColorAsState(
        targetValue = if (selected) Color.Transparent else InkOutline,
        animationSpec = tween(Motion.Standard),
        label = "chipOutline"
    )
    val shape = RoundedCornerShape(50)
    Pressable(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(bg)
                .border(1.dp, outline, shape)
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun PickerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = CloudMuted
    )
}

/** Fixed-width badge used as a leading glyph (resolution or language). */
@Composable
fun PickerBadge(text: String?, accent: Boolean) {
    val has = !text.isNullOrBlank()
    val bg by animateColorAsState(
        targetValue = if (accent && has) BitCyan.copy(alpha = 0.16f) else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "badgeBg"
    )
    val fg by animateColorAsState(
        targetValue = if (accent && has) BitCyan else CloudMuted,
        animationSpec = tween(Motion.Standard),
        label = "badgeFg"
    )
    Box(
        modifier = Modifier
            // Grows with large text instead of cutting it off.
            .widthIn(min = 52.dp)
            .clip(SmoothCornerShape(11.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text ?: "-",
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Compact result of a source probe, shown at the end of a source row: a spinner
 * while checking, the measured speed when it works, or a red cross when the
 * source could not be reached at all.
 */
@Composable
fun SourceHealthBadge(health: SourceHealth?) {
    val s = LocalStrings.current
    if (health == null) {
        CircularProgressIndicator(
            color = CloudMuted,
            strokeWidth = 2.dp,
            modifier = Modifier.size(14.dp)
        )
        return
    }
    if (!health.playable) {
        Text(
            text = s.extra4.sourceHealthOffline,
            color = Color(0xFFE57373),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        return
    }
    val speed = health.bytesPerSec
    val (label, color) = when {
        speed != null && speed >= 1_500_000L -> s.extra4.sourceHealthFast to Color(0xFF7ED887)
        speed != null && speed >= 400_000L -> s.extra4.sourceHealthOk to Color(0xFFF2C14E)
        speed != null -> s.extra4.sourceHealthSlow to Color(0xFFE57373)
        health.latencyMs <= 400L -> s.extra4.sourceHealthFast to Color(0xFF7ED887)
        health.latencyMs <= 1500L -> s.extra4.sourceHealthOk to Color(0xFFF2C14E)
        else -> s.extra4.sourceHealthSlow to Color(0xFFE57373)
    }
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = speed?.let { speedLabel(it) } ?: "${health.latencyMs} ms",
            color = CloudMuted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

/** Explains the source speed badge labels and units under a source list. */
@Composable
fun SourceHealthLegend(modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Text(
        text = s.extra4.sourceHealthLegend,
        color = CloudMuted,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier
    )
}

/** Bytes per second as a short human label ("1.4 MB/s", "820 KB/s"). */
fun speedLabel(bytesPerSec: Long): String = when {
    bytesPerSec >= 1_000_000 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1_000_000.0)
    bytesPerSec >= 1_000 -> "${bytesPerSec / 1_000} KB/s"
    else -> "$bytesPerSec B/s"
}

package com.bitstream.app.ui.components

import androidx.compose.ui.semantics.heading
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import java.util.Locale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.R
import com.bitstream.app.ui.glass.glassSurface
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitMagenta
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.SmoothCornerShape
import android.text.TextDirectionHeuristics

// Neutral placeholder gradients for posters that have not loaded yet. They used
// to carry the brand colours, which made a slow or failed poster stand out as a
// blue or violet card against the monochrome UI.
private val PosterGradients = listOf(
    listOf(Color(0xFF1A1D26), Color(0xFF2A2E3A)),
    listOf(Color(0xFF14161C), Color(0xFF23262F)),
    listOf(Color(0xFF1E2129), Color(0xFF31353F)),
    listOf(Color(0xFF171A21), Color(0xFF272B34)),
    listOf(Color(0xFF20232B), Color(0xFF343844)),
    listOf(Color(0xFF181B22), Color(0xFF282C36))
)

private fun posterBrush(index: Int): Brush =
    Brush.linearGradient(
        PosterGradients[index % PosterGradients.size],
        Offset.Zero,
        Offset.Infinite
    )

/**
 * The primary call to action as a liquid-glass pill: a translucent, tinted
 * surface with a sheen and a rim, so the main buttons (watch / continue) share
 * the app's glass language instead of an opaque gradient.
 */
@Composable
fun GlassButton(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White.copy(alpha = 0.92f),
    busy: Boolean = false,
    onClick: () -> Unit
) {
    Pressable(
        onClick = { if (!busy) onClick() },
        modifier = modifier.glassSurface(RoundedCornerShape(50), tint = tint),
        // Full-width buttons centre their label instead of hugging the start.
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (busy) {
                CircularProgressIndicator(
                    color = Ink,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = text,
                    color = Ink,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = modifier.glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** The round back button that starts the header of a pushed page. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Pressable(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = s.back }
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_player_back),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun Chip(text: String, modifier: Modifier = Modifier, icon: Int? = null) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
            // A fixed minimum height keeps every chip on a row the same size, even
            // when one carries a glyph or icon the font renders taller.
            .heightIn(min = 34.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FadingText(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { heading() }
        )
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            if (onAction != null) {
                Pressable(onClick = onAction) {
                    Text(
                        text = action,
                        color = BitCyan,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Text(
                    text = action,
                    color = CloudMuted,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Text whose trailing edge fades out when it overflows, instead of ending in a
 * hard ellipsis. The fade only appears when the text actually runs past its
 * bounds, so short titles are drawn untouched.
 *
 * The fade is painted with [BlendMode.DstOut] inside an offscreen layer: it
 * erases the glyph pixels rather than covering them with a rectangle, so it sits
 * correctly on any background (poster art, glass, plain black) with no colour
 * guessing.
 */
@Composable
fun FadingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    minLines: Int = 1,
    fadeWidth: Dp = 22.dp,
    textAlign: TextAlign? = null,
    autoSize: TextAutoSize? = null
) {
    var overflow by remember { mutableStateOf(false) }
    // Only the last line fades; earlier lines of a long title stay solid.
    var lastLineTop by remember { mutableFloatStateOf(0f) }
    // Fade where the words run out, which follows the text, not the layout.
    val rtlText = remember(text) {
        TextDirectionHeuristics.FIRSTSTRONG_LTR.isRtl(text, 0, text.length)
    }
    val fadePx = with(LocalDensity.current) { fadeWidth.toPx() }
    val layerPaint = remember { Paint() }
    Text(
        text = text,
        modifier = modifier
            .drawWithContent {
                // The fade only needs a save layer while the text actually
                // overflows. A per-title graphicsLayer with Offscreen
                // compositing stays alive for every card in every list, and
                // those nested render nodes are what made Home and Search
                // stutter while other pages stayed smooth. A transient
                // save layer also keeps the title out of the page's own
                // layer graph, so the nav glass can still sample it.
                if (overflow && fadePx > 0f) {
                    drawIntoCanvas { canvas ->
                        canvas.saveLayer(
                            Rect(0f, 0f, size.width, size.height),
                            layerPaint
                        )
                        this@drawWithContent.drawContent()
                        val from = if (rtlText) fadePx else (size.width - fadePx).coerceAtLeast(0f)
                        // A last line cut off by the height fades the whole box.
                        val top = if (lastLineTop < size.height) lastLineTop else 0f
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.Black),
                                startX = from,
                                endX = if (rtlText) 0f else size.width
                            ),
                            topLeft = Offset(if (rtlText) 0f else from, top),
                            size = Size(fadePx, size.height - top),
                            blendMode = BlendMode.DstOut
                        )
                        canvas.restore()
                    }
                } else {
                    drawContent()
                }
            },
        color = color,
        style = style,
        fontWeight = fontWeight,
        maxLines = maxLines,
        minLines = minLines,
        textAlign = textAlign,
        overflow = TextOverflow.Clip,
        // Without wrapping, one line clips mid-word under the fade instead of
        // silently dropping the last words. Right-to-left text would lose its
        // beginning that way, so it still wraps.
        softWrap = maxLines > 1 || rtlText,
        autoSize = autoSize,
        onTextLayout = {
            overflow = it.hasVisualOverflow
            lastLineTop = if (it.lineCount > 1) it.getLineTop(it.lineCount - 1) else 0f
        }
    )
}

/**
 * Play badge ringed by the watch progress, the way CloudStream draws its
 * resume cards: one element in the middle of the poster instead of a badge plus
 * a separate bar. [progress] null still draws the play badge, without the ring,
 * for a stream that has no duration yet.
 */
@Composable
private fun ResumeProgressBadge(progress: Float?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        if (progress != null) {
            val fraction = progress.coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 3.dp.toPx()
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                val arcStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                drawArc(
                    color = Color(0x33FFFFFF),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = arcStyle
                )
                if (fraction > 0f) {
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = arcStyle
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .glassSurface(RoundedCornerShape(50), tint = Color(0x59000000)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_player_play),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Continue-watching poster in CloudStream's resume layout.
 *
 * The poster carries the episode label and the play/progress badge; the title
 * stays in the normal row below it. That keeps the series name outside the
 * artwork while the episode sits where the eye already is, on the still.
 */
@Composable
fun ResumePosterCard(
    title: String,
    episode: String?,
    posterUrl: String?,
    index: Int,
    progress: Float?,
    modifier: Modifier = Modifier,
    width: Dp = 132.dp
) {
    val context = LocalContext.current
    val interfaceRevision = InterfacePrefs.revision
    val showTitle = remember(interfaceRevision) { InterfacePrefs.showPosterTitle(context) }
    val background = remember(index) { posterBrush(index) }
    val scrim = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.62f to Color.Transparent,
            0.86f to Color(0x66000000),
            1f to Color(0xB3000000)
        )
    }
    Column(modifier = modifier.width(width)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(SmoothCornerShape(18.dp))
                .background(background)
        ) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = title.takeIf { !showTitle },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrim)
            )
            ResumeProgressBadge(
                progress = progress,
                modifier = Modifier.align(Alignment.Center)
            )
            if (!episode.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99000000))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = episode,
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (showTitle) {
            FitTitle(
                text = title,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2
            )
        }
    }
}

/**
 * A title that shows its full text when it fits and shrinks the font (down to
 * [minFontSize]) instead of truncating when it does not. It always reserves
 * [maxLines] lines, so cards in a row or grid stay aligned. Whatever still
 * overflows at the smallest size fades out at the trailing edge.
 */
@Composable
fun FitTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
    maxLines: Int = 2,
    maxFontSize: TextUnit = 15.sp,
    minFontSize: TextUnit = 11.sp,
    textAlign: TextAlign? = null
) {
    val maxSize = if (style.fontSize.isSpecified) style.fontSize else maxFontSize
    FadingText(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        maxLines = maxLines,
        minLines = maxLines,
        textAlign = textAlign,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = maxSize,
            stepSize = 0.5.sp
        )
    )
}

/** Poster card that loads a remote image (provider result), with a gradient fallback. */
@Composable
fun RemotePosterCard(
    title: String,
    subtitle: String,
    posterUrl: String?,
    index: Int,
    modifier: Modifier = Modifier,
    width: Dp = 132.dp,
    fillWidth: Boolean = false,
    progress: Float? = null,
    /** Score out of 10, shown as a small pill on the poster, or null. */
    rating: Double? = null,
    /** Poster aspect (2:3 portrait by default; 16:9 for horizontal rows). */
    aspectRatio: Float = 2f / 3f,
    /** Use single-pass fading text instead of per-card auto-size measurement. */
    autoSizeTitle: Boolean = true,
    /** Show [subtitle] even when provider names are turned off, where it tells cards apart. */
    forceSubtitle: Boolean = false,
    footer: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val interfaceRevision = InterfacePrefs.revision
    val showTitle = remember(interfaceRevision) { InterfacePrefs.showPosterTitle(context) }
    val showProvider = forceSubtitle ||
        remember(interfaceRevision) { InterfacePrefs.showPosterProvider(context) }
    val showRating = remember(interfaceRevision) { InterfacePrefs.showPosterRating(context) }
    val background = remember(index) { posterBrush(index) }
    val scrim = remember {
        Brush.verticalGradient(colors = listOf(Color.Transparent, Color(0x99000000)))
    }
    Column(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(width))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(SmoothCornerShape(18.dp))
                .background(background)
        ) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = title.takeIf { !showTitle },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrim)
            )
            if (rating != null && showRating) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f", rating),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_star),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            if (progress != null) {
                ResumeProgressBadge(
                    progress = progress,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        if (showTitle) {
            if (autoSizeTitle) {
                FitTitle(
                    text = title,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2
                )
            } else {
                FadingText(
                    text = title,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    minLines = 2
                )
            }
        }
        if (showProvider && subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (footer != null) {
            Spacer(Modifier.height(5.dp))
            footer()
        }
    }
}

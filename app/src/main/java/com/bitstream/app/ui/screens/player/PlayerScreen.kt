package com.bitstream.app.ui.screens.player

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Rational
import android.util.TypedValue
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.ViewCompat
import androidx.media3.common.C
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Effect
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.offline.Download
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import io.github.ivorisnoob.smoothmotion.core.FrameInterpolationSupport
import io.github.ivorisnoob.smoothmotion.media3.FrameInterpolationControl
import io.github.ivorisnoob.smoothmotion.media3.FrameInterpolationEffect
import io.github.ivorisnoob.smoothmotion.media3.FrameInterpolationStatus
import io.github.ivorisnoob.smoothmotion.ui.keepKnownAspectRatio
import io.github.ivorisnoob.smoothmotion.ui.releaseKnownAspectRatio
import com.bitstream.app.R
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.SupportPromptPrefs
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.EpisodeProgressStore
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.PlayerControlAction
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.data.PlayerControlSlot
import com.bitstream.app.data.PlayerLayoutPrefs
import com.bitstream.app.data.ResumePolicy
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.matchesEpisode
import com.bitstream.app.data.decodeEpisodes
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.AudioPrefs
import com.bitstream.app.engine.AudioTitleState
import com.bitstream.app.engine.BoostRenderersFactory
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.OfflineStore
import com.bitstream.app.engine.OpenSubtitlesSource
import com.bitstream.app.engine.PlaybackEvent
import com.bitstream.app.engine.PlaybackResolver
import com.bitstream.app.engine.normalizePlaybackType
import com.bitstream.app.engine.redactUrlForLog
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.playbackTypeFor
import com.bitstream.app.engine.SkipStamps
import com.bitstream.app.engine.SubtitleCue
import com.bitstream.app.engine.SubtitleCues
import com.bitstream.app.engine.SubtitleParserFactoryImpl
import com.bitstream.app.engine.SubtitlePrefs
import com.bitstream.app.engine.SubtitleFileRef
import com.bitstream.app.engine.SubtitleFiles
import com.bitstream.app.engine.subtitleLineAt
import com.bitstream.app.engine.SubtitleTitleState
import com.bitstream.app.engine.SubtitleStyle
import com.bitstream.app.engine.VideoPreview
import com.bitstream.app.engine.SubtitleAuthKind
import com.bitstream.app.engine.SubtitleHit
import com.bitstream.app.engine.SubtitleRequest
import com.bitstream.app.engine.SubtitleSources
import com.bitstream.app.engine.TmdbMeta
import com.bitstream.app.engine.TraktScrobbler
import com.bitstream.app.engine.VolumeBoost
import com.bitstream.app.engine.SubtitleTrack
import com.bitstream.app.engine.decodeHeaders
import com.bitstream.app.engine.decodeSubtitles
import com.bitstream.app.engine.declaredQualityLabel
import com.bitstream.app.engine.heightLabel
import com.bitstream.app.engine.linkHeight
import com.bitstream.app.engine.releaseHintFromUrl
import com.bitstream.app.engine.resolutionOptions
import com.bitstream.app.engine.SourceProbe
import com.bitstream.app.engine.encodeHeaders
import com.bitstream.app.engine.encodeSubtitles
import com.bitstream.app.engine.subtitleDisplayLabel
import com.bitstream.app.engine.watchKey
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.PickerBadge
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.PickerDialog
import com.bitstream.app.ui.components.PickerOverlayLazy
import com.bitstream.app.ui.components.PickerRow
import com.bitstream.app.ui.components.PickerSectionLabel
import com.bitstream.app.ui.components.SourceHealthBadge
import com.bitstream.app.ui.components.PickerSplitOverlay
import com.bitstream.app.ui.components.PlayerSeekBar
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SubtitleStyleEditor
import com.bitstream.app.ui.components.subtitleOffsetText
import com.bitstream.app.ui.i18n.BitStrings
import com.bitstream.app.ui.i18n.BitStringsExtra
import com.bitstream.app.ui.i18n.BitStringsExtra2
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.i18n.flagForLanguage
import com.bitstream.app.ui.i18n.languageCodeLabel
import com.bitstream.app.ui.screens.player.motion.MotionController
import com.bitstream.app.ui.glass.GlassTint
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.TvPlayerControls
import com.bitstream.app.ui.tv.tvInitialFocus
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val ASPECT_MODES = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT,
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
    AspectRatioFrameLayout.RESIZE_MODE_FILL
)

private fun mimeForType(type: String?): String? = when (type) {
    "M3U8" -> MimeTypes.APPLICATION_M3U8
    "DASH" -> MimeTypes.APPLICATION_MPD
    else -> null
}

/** Mirrors CloudStream's subtitle mime detection, defaulting to SubRip. */
private fun mimeForSubtitle(url: String): String {
    // Signed subtitle URLs carry query tokens (?token=...), so never match the
    // extension against the full URL; VTT/ASS/TTML would fall through to SubRip.
    val path = url.substringBefore('#').substringBefore('?').lowercase()
    return when {
        path.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        path.endsWith(".xml") || path.endsWith(".ttml") || path.endsWith(".dfxp") ->
            MimeTypes.APPLICATION_TTML
        path.endsWith(".ass") || path.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

/** Some extensions omit the protocol; media3 needs an absolute URL. */
private fun fixedSubtitleUrl(url: String): String =
    if (url.startsWith("//")) "https:$url" else url

/** Applies the user's subtitle appearance to a [PlayerView]'s subtitle view. */
private fun applySubtitleStyle(view: PlayerView, style: SubtitleStyle, inPip: Boolean = false) {
    val subtitleView = view.subtitleView ?: return
    val edgeType = if (style.outline) {
        CaptionStyleCompat.EDGE_TYPE_OUTLINE
    } else {
        CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
    }
    val backgroundColor =
        if (style.background) 0x99000000.toInt() else android.graphics.Color.TRANSPARENT
    val typeface = if (style.bold) {
        Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    } else {
        Typeface.DEFAULT
    }
    subtitleView.setStyle(
        CaptionStyleCompat(
            style.textColor,
            backgroundColor,
            android.graphics.Color.TRANSPARENT,
            edgeType,
            android.graphics.Color.BLACK,
            typeface
        )
    )
    subtitleView.setApplyEmbeddedStyles(false)
    subtitleView.setApplyEmbeddedFontSizes(false)
    if (inPip) {
        // A fixed sp is enormous in the small window, so size the caption as a
        // fraction of the window height, which is what actually scales.
        subtitleView.setFractionalTextSize(0.06f)
    } else {
        subtitleView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, style.fontSizeSp)
    }
    subtitleView.setBottomPaddingFraction(0f)
}

/** Lift (dp) applied to captions while the controls are on screen. */
private const val SUBTITLE_RAISED_LIFT = 94

/** Watch time that makes leaving the player count as a real support-prompt session. */
private const val SUPPORT_SESSION_MIN_MS = 60_000L

/**
 * Live caption position, kept outside Compose state on purpose. Reading window
 * insets in the composable body made the whole screen recompose while the system
 * bars animate, which is what made showing/hiding the controls stutter.
 */
private class SubtitleLayout {
    var elevationDp: Int = 20
    var raised: Boolean = false
}

/**
 * Places the caption view: lift it off the bottom (raising further while the
 * controls are up) and inset it from the display cutout, using the View insets
 * instead of Compose. The lift is animated so it glides instead of jumping.
 */
private fun applySubtitleLayout(view: PlayerView, layout: SubtitleLayout) {
    val subtitleView = view.subtitleView ?: return
    val insets = ViewCompat.getRootWindowInsets(view)
    val cutout = insets?.getInsets(WindowInsetsCompat.Type.displayCutout())
    val bars = insets?.getInsets(WindowInsetsCompat.Type.systemBars())
    val density = view.resources.displayMetrics.density
    val lift = layout.elevationDp * density +
        (if (layout.raised) SUBTITLE_RAISED_LIFT * density else 0f) +
        (bars?.bottom ?: 0)
    val target = -lift
    if (subtitleView.translationY != target) {
        subtitleView.animate().translationY(target).setDuration(180L).start()
    }
    // Mirror the larger side inset so centered captions stay centered even when
    // the cutout is only on one side in landscape.
    val side = maxOf(cutout?.left ?: 0, cutout?.right ?: 0)
    (subtitleView.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
        if (lp.leftMargin != side || lp.rightMargin != side) {
            lp.leftMargin = side
            lp.rightMargin = side
            subtitleView.layoutParams = lp
        }
    }
}

/**
 * [WindowInsets] that mirrors the larger horizontal inset on both sides. In
 * landscape the display cutout is only on one side, which would otherwise push
 * centered content (subtitles, transport controls) off-centre. Applied as a
 * normal insets modifier, so it still resolves at layout time and never forces a
 * recomposition.
 */
private class SymmetricHorizontalInsets(private val base: WindowInsets) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int =
        maxOf(
            base.getLeft(density, layoutDirection),
            base.getRight(density, layoutDirection)
        )

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int =
        getLeft(density, layoutDirection)

    override fun getTop(density: Density): Int = base.getTop(density)

    override fun getBottom(density: Density): Int = base.getBottom(density)
}

/**
 * Window insets with the larger horizontal inset mirrored to both sides, so
 * centered content stays centered when the cutout is only on one side
 * (landscape). Shared by the player overlay and the subtitle sync screen.
 */
@Composable
internal fun rememberSymmetricSafeDrawing(): WindowInsets {
    val base = WindowInsets.safeDrawing
    return remember(base) { SymmetricHorizontalInsets(base) }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        // Fixed locale: timecodes must stay ASCII in every app language.
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

private fun speedLabel(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}x" else "${speed}x"

/** media3 prefixes side-loaded subtitle ids with their index ("287:…"); strip it. */
private val SubtitleIndexPrefix = Regex("^\\d+:")

private fun stripSubtitleIndex(id: String): String = id.replaceFirst(SubtitleIndexPrefix, "")

private val SUBTITLE_FORMATS = setOf("srt", "vtt", "ass", "ssa", "ttml", "dfxp", "xml")

/**
 * Host and file format of a side-loaded subtitle, shown next to the language so
 * two "Indonesian" tracks are distinguishable by where they came from instead of
 * an arbitrary number.
 */
private fun subtitleSourceDetail(raw: String): String? {
    val url = stripSubtitleIndex(raw)
    val isUri = url.startsWith("http://") || url.startsWith("https://") ||
        url.startsWith("content://") || url.startsWith("file://")
    if (!isUri) return null
    val host = if (url.startsWith("http")) {
        runCatching { java.net.URI(url).host }.getOrNull()
            ?.removePrefix("www.")
            ?.takeIf { it.isNotBlank() }
    } else {
        null
    }
    val ext = url.substringBefore('?')
        .substringAfterLast('.', "")
        .lowercase()
        .takeIf { it in SUBTITLE_FORMATS }
    return listOfNotNull(host, ext?.uppercase())
        .joinToString(" · ")
        .takeIf { it.isNotBlank() }
}

@Suppress("DEPRECATION")
private fun subtitleFile(lang: String, url: String): SubtitleFile = SubtitleFile(lang, url)

/** Stable identity for a text track, independent of the track list order. */
private fun trackKey(format: Format): String =
    stripSubtitleIndex(format.id ?: "${format.language.orEmpty()}|${format.label.orEmpty()}")

private fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * The OS can block picture in picture for the app, on top of the app's own switch
 * (some OEMs disable it, or the user turned it off in the system settings). When
 * it is blocked, requesting it throws, so the player checks first.
 */
private fun pipAllowedBySystem(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
    val ops = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return true
    return runCatching {
        ops.checkOpNoThrow(
            AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
            android.os.Process.myUid(),
            context.packageName
        ) == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(true)
}

private data class StreamVariant(
    val url: String,
    val referer: String?,
    val headers: String?,
    val source: String?,
    val type: String?
)

/**
 * A [DataSource.Factory] whose delegate can be swapped at runtime. The ExoPlayer
 * is created once and reuses this factory, so every new source still gets its own
 * headers/referer/interceptor without rebuilding the player.
 */
private class MutableDataSourceFactory(initial: DataSource.Factory) : DataSource.Factory {
    @Volatile
    var delegate: DataSource.Factory = initial
    override fun createDataSource(): DataSource = delegate.createDataSource()
}

private data class PlayerScreenPrefs(
    val doubleTapMs: Int,
    val keepScreenOnPref: Boolean,
    val longPressEnabled: Boolean,
    val controlsTimeoutSec: Int,
    val gestureSeekEnabled: Boolean,
    val gestureBrightnessEnabled: Boolean,
    val gestureVolumeEnabled: Boolean,
    val autoNextSource: Boolean,
    val autoNextEpisode: Boolean,
    val skipIntroSeconds: Int,
    val skipStampsEnabled: Boolean,
    val autoSkipEnabled: Boolean,
    val autoSkipCountdownSec: Int,
    val defaultQuality: Int,
    val showPlayerSource: Boolean,
    val showPlayerEpisode: Boolean,
    val showPlayerResolution: Boolean,
    val showPlayerProgress: Boolean,
    val showPlayerChips: Boolean,
    val playerIconsOnly: Boolean,
    val showSmoothChip: Boolean,
    val showPlayerTitle: Boolean,
    val showPlayerLock: Boolean,
    val showPlayerSettings: Boolean,
    val orientationPref: Int,
    val autoSubtitle: Boolean,
    val pipEnabled: Boolean,
    val autoPip: Boolean,
)

private class PlayerSheetState {
    var showSubtitleSheet by mutableStateOf(false)
    var showSourceSheet by mutableStateOf(false)
    var showQualitySheet by mutableStateOf(false)
    var showSpeedSheet by mutableStateOf(false)
    var showSyncSheet by mutableStateOf(false)
    var showAudioSheet by mutableStateOf(false)
    var showSubtitleStyleSheet by mutableStateOf(false)
    var showDownloadSheet by mutableStateOf(false)
    var showImportLinkSheet by mutableStateOf(false)
    var importLink by mutableStateOf("")
    var showEpisodeSheet by mutableStateOf(false)
    var showBoostSheet by mutableStateOf(false)
    var showSleepSheet by mutableStateOf(false)
    var showSettingsSheet by mutableStateOf(false)
    var showSmoothSheet by mutableStateOf(false)
    var showLayoutEditor by mutableStateOf(false)
}

private enum class PlayerSettingsSection { Playback, Tracks, Tools }

private class PlayerSettingsActions(
    val onClose: () -> Unit,
    val onSpeed: () -> Unit,
    val onAspect: () -> Unit,
    val onQuality: () -> Unit,
    val onSource: () -> Unit,
    val onVolumeBoost: () -> Unit,
    val onSubtitles: () -> Unit,
    val onAudio: () -> Unit,
    val onSubtitleStyle: () -> Unit,
    val onSync: () -> Unit,
    val onSmoothMotion: () -> Unit,
    val onEpisodes: () -> Unit,
    val onDownload: () -> Unit,
    val onSleep: () -> Unit,
    val onPip: () -> Unit,
    val onExternal: () -> Unit,
    val onEditLayout: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    title: String,
    url: String,
    referer: String?,
    headers: String?,
    subtitles: String?,
    key: String?,
    posterUrl: String?,
    apiName: String?,
    source: String?,
    type: String?,
    resolveData: String? = null,
    detailUrl: String? = null,
    episodes: String? = null,
    episodeIndex: Int = 0,
    season: Int? = null,
    episode: Int? = null,
    year: Int? = null,
    malId: Int? = null,
    /** Adult-content flag from the title, stored with watch history. */
    isNsfw: Boolean = false,
    /** True while the activity is shown as a picture in picture window. */
    inPip: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val aspectLabels = listOf(s.extra4.aspectFit, s.extra4.aspectZoom, s.extra4.aspectFill)
    val isTv = LocalIsTv.current
    val playerWindow = LocalBitWindow.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val watchKeyValue = key ?: watchKey(apiName, title)

    // Player preferences (read once; settings aren't reachable from the player).
    val prefs = remember { loadPlayerScreenPrefs(context) }
    // Outlives the composition, so the last progress write still lands when the
    // player is closed (a composition-scoped job would be cancelled mid-write).
    val progressScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
    DisposableEffect(progressScope) {
        onDispose { progressScope.cancel() }
    }

    var volumeBoostDb by remember { mutableIntStateOf(SettingsPrefs.volumeBoostDb(context)) }
    LaunchedEffect(volumeBoostDb) { VolumeBoost.setGainDb(volumeBoostDb.toFloat()) }
    // Which player elements to show, from Settings > Interface.
    // Live stats overlay: toggled here so the sheet switch applies without reopening.
    var showStatsOverlay by remember { mutableStateOf(InterfacePrefs.playerShowStats(context)) }
    // Smooth motion choices are hoisted so the player sheet, the engine and the
    // display mode lock all read the same values.
    var smoothEnabled by remember { mutableStateOf(!isTv && SettingsPrefs.smoothMotion(context)) }
    var smoothCap by remember { mutableIntStateOf(SettingsPrefs.smoothMotionMaxFps(context)) }
    // Highest mode at the current resolution. "Match screen" asks for the panel
    // rate, so the output does not beat against the panel.
    val panelMax = remember { maxDisplayHz(context).roundToInt().coerceAtLeast(60) }
    // A low-RAM device should not open at the panel maximum just to stutter: it
    // starts at 60 and can be raised by hand.
    val lowRam = remember {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
            ?.isLowRamDevice == true
    }
    val matchTarget = remember(panelMax, lowRam) {
        if (lowRam) minOf(60, panelMax) else panelMax
    }
    // The rate the engine is asked to hold: the stored cap clamped to the panel,
    // or the phone-matched rate when the cap is "Match screen". It changes only
    // when the user changes the cap.
    val initialTarget = if (smoothCap != 0) minOf(smoothCap, panelMax) else matchTarget
    var smoothTargetFps by remember { mutableIntStateOf(initialTarget) }
    LaunchedEffect(smoothCap, matchTarget, panelMax) {
        smoothTargetFps = if (smoothCap != 0) minOf(smoothCap, panelMax) else matchTarget
    }
    // Follows the panel's actual mode, so the readout does not lie after a switch.
    val screenHz = rememberDisplayRefreshRate(context)
    val bufferProfile = remember { SettingsPrefs.BUFFER_PROFILES[SettingsPrefs.bufferProfile(context)] }

    // The currently playing stream; swapping a source / episode replaces this.
    var variant by remember {
        mutableStateOf(
            StreamVariant(url, referer, headers, source, normalizePlaybackType(type, url))
        )
    }
    var playingTitle by remember { mutableStateOf(title) }
    // Resolve-data + subtitles for the current episode (change when auto-advancing).
    var currentData by remember { mutableStateOf(resolveData) }
    var currentSubtitles by remember { mutableStateOf(subtitles) }
    val episodeList = remember { decodeEpisodes(episodes) }
    var episodeIdx by remember { mutableIntStateOf(episodeIndex.coerceAtLeast(0)) }
    // Season/episode of the current stream, for accurate subtitle search. The
    // route values describe the initial episode only, so do not reuse them
    // after switching to an episode whose own metadata is missing.
    val initialEpisodeIndex = episodeIndex.coerceAtLeast(0)
    val currentSubSeason = episodeList.getOrNull(episodeIdx)?.season
        ?: season?.takeIf { episodeIdx == initialEpisodeIndex }
    val currentSubEpisode = episodeList.getOrNull(episodeIdx)?.episode
        ?: episode?.takeIf { episodeIdx == initialEpisodeIndex }
    // Trakt scrobbling: one instance per session resolves the TMDB id once. The
    // season/episode are passed per call, so auto-next closes one scrobble and
    // opens the next without rebuilding the player.
    val scrobbler = remember(title, year, episodeList.isNotEmpty()) {
        TraktScrobbler(context, title, year, episodeList.isNotEmpty())
    }
    // Links that already failed, so "next source" doesn't loop.
    var failedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var appliedDefaultQuality by remember { mutableStateOf(false) }
    // Position to restore after the player is recreated (source switch), if any.
    var pendingSeekMs by remember { mutableStateOf<Long?>(null) }

    // Self-heal subtitles: when a stream was resumed without any attached
    // subtitles (e.g. Continue watching), resolve them from the provider and
    // attach them so the subtitle picker is populated.
    var extraSubtitles by remember { mutableStateOf<String?>(null) }
    val subtitleResolveKey = "$apiName|${currentData.orEmpty()}"
    var subtitlesResolvingFor by remember { mutableStateOf<String?>(null) }
    val subtitlesResolving = subtitlesResolvingFor == subtitleResolveKey
    val effectiveSubtitles = currentSubtitles?.takeIf { it.isNotBlank() } ?: extraSubtitles
    val effectiveTracks = remember(effectiveSubtitles) { decodeSubtitles(effectiveSubtitles) }
    // Side-loaded subtitles remembered for this title (downloads, imports), so
    // they are re-attached on the next play instead of being gone.
    val savedSubtitleState = remember(watchKeyValue) {
        SubtitlePrefs.titleState(context, watchKeyValue)
    }
    var downloadedSubs by remember {
        mutableStateOf(initialDownloadedSubs(context, savedSubtitleState, currentData))
    }
    // The user's subtitle choice, remembered so it survives source rebuilds.
    var selectedSubtitleKey by remember { mutableStateOf<String?>(null) }
    var selectedSubtitleLabel by remember { mutableStateOf<String?>(null) }
    var selectedSubtitleLang by remember { mutableStateOf<String?>(null) }
    var subtitlesOff by remember { mutableStateOf(false) }
    // Subtitle sync screen state (CloudStream-style cue list + offset editor).
    var syncEditMs by remember { mutableLongStateOf(0L) }
    var syncCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var syncLoading by remember { mutableStateOf(false) }
    var syncPosition by remember { mutableLongStateOf(0L) }

    LaunchedEffect(apiName, currentData) {
        val api = apiName ?: return@LaunchedEffect
        val data = currentData?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val episodeData = currentData
        val needSubs = currentSubtitles.isNullOrBlank()
        if (needSubs) subtitlesResolvingFor = subtitleResolveKey
        try {
            val collected = mutableListOf<SubtitleFile>()
            // Subscribing also warms the session so the Sources list opens instantly.
            withTimeoutOrNull(if (needSubs) 20_000 else 6_000) {
                PlaybackResolver.session(api, data).flow
                    .takeWhile { it !is PlaybackEvent.Done }
                    .collect { event ->
                        if (needSubs && event is PlaybackEvent.Subtitle &&
                            currentData == episodeData
                        ) {
                            if (collected.none { it.url == event.file.url }) {
                                collected.add(event.file)
                                extraSubtitles = encodeSubtitles(collected)
                            }
                        }
                    }
            }
        } finally {
            if (subtitlesResolvingFor == subtitleResolveKey) subtitlesResolvingFor = null
        }
    }

    val hasNextEpisode = episodeList.size > 1 && episodeIdx < episodeList.size - 1

    // Header info: for a series the season/episode and episode name are folded
    // into the title below, CloudStream style, so it is obvious what is playing.
    val currentEpisodeRef = episodeList.getOrNull(episodeIdx)
    val episodeName = currentEpisodeRef?.title
        ?.takeIf { it.isNotBlank() && it != title }

    // Header title, formatted like CloudStream: the series, then the season and
    // episode in quotes, then the episode name after a dash
    // (The Body "S1:E3" - Unholy Thought). For a film it is just the title. The
    // episode name is optional (Settings > Interface); the source, when shown,
    // goes on the line below.
    val episodeTag = when {
        currentSubSeason != null && currentSubEpisode != null ->
            "\"S$currentSubSeason:E$currentSubEpisode\""
        currentSubEpisode != null -> "${s.extra2.episodeTag} $currentSubEpisode"
        else -> null
    }
    val headerTitle = buildString {
        append(title)
        episodeTag?.let { append(' ').append(it) }
        if (prefs.showPlayerEpisode) {
            episodeName?.let { append(" - ").append(it) }
        }
    }
    val headerSource = (variant.source ?: source)
        ?.takeIf { it.isNotBlank() && prefs.showPlayerSource }

    // Mirror CloudStream: app OkHttp client (+provider interceptor), real UA.
    val dataSourceFactory = remember(variant) {
        buildPlayerDataSourceFactory(context, variant, title, apiName)
    }

    // The player is created once and kept alive; each new source is applied as a
    // new media item (like CloudStream). Recreating the ExoPlayer per source left
    // the PlayerView bound to a released player, which showed as "audio plays but
    // the video is frozen". The factory below still swaps in the current source's
    // headers/referer/interceptor on every (re)load, and the whole chain runs
    // through the offline cache so a downloaded URL plays from disk.
    val liveDataSourceFactory = remember { MutableDataSourceFactory(dataSourceFactory) }
    liveDataSourceFactory.delegate = OfflineStore.readThroughFactory(context, dataSourceFactory)

    val subStyleState = remember { mutableStateOf(SubtitlePrefs.style(context)) }
    val subOffsetState = remember(watchKeyValue) {
        mutableLongStateOf(SubtitlePrefs.offsetMs(context, watchKeyValue))
    }

    val subtitleParserFactory = remember {
        // The delay is applied when rendering (see the subtitle overlay below),
        // which keeps it live and needs no re-parse. The parser is only kept to
        // apply the uppercase transform to embedded tracks.
        SubtitleParserFactoryImpl(
            offsetMs = { 0L },
            uppercase = { subStyleState.value.uppercase }
        )
    }

    val allSubtitleTracks = remember(effectiveTracks, downloadedSubs) {
        mergeSubtitleTracks(effectiveTracks, downloadedSubs)
    }

    val uppercaseSubtitles = subStyleState.value.uppercase
    val mediaItem = remember(variant, effectiveSubtitles, downloadedSubs, uppercaseSubtitles) {
        buildSubtitleMediaItem(
            variant = variant,
            subtitles = effectiveSubtitles,
            downloaded = downloadedSubs,
            uppercase = uppercaseSubtitles,
            tracks = allSubtitleTracks
        )
    }

    val exo = remember {
        createPlayer(context, liveDataSourceFactory, subtitleParserFactory, bufferProfile)
    }

    // Optional GPU frame interpolation. Media3 decides on the first prepare whether
    // video goes through an effect pipeline, so it has to be installed before that.
    // A GPU without the required features leaves this null and playback is normal.
    // The engine and the decision to run it are the app's own: nothing pauses it
    // behind the user's back. The library still owns the clock and the shaders.
    val smoothMotion = remember(exo) {
        createSmoothMotion(context, exo, isTv, smoothEnabled, initialTarget)
    }

    // Ask the panel to run in a mode that matches the engine's output. Without
    // this a 120 Hz phone can stay at 90 or 60 and the output beats against the
    // panel, which is exactly the periodic hitch the user feels.
    LaunchedEffect(smoothEnabled, smoothTargetFps, activity, smoothMotion) {
        val maxHz = maxDisplayHz(context)
        val installed = smoothMotion?.effectInstalled == true
        val target = if (smoothEnabled && installed) minOf(smoothTargetFps.toFloat(), maxHz) else 0f
        applyPreferredMode(activity, target)
    }
    // Interpolation runs until the user switches it off. The old governor also
    // stepped the rate down, and eventually turned the whole thing off, when it
    // judged the phone slow; on a phone that plays fine that tripped at random
    // and dropped the picture back to 24/30 fps with no warning.
    DisposableEffect(activity) {
        onDispose { applyPreferredMode(activity, 0f) }
    }

    // Status and counters are collected inside the small composables that show
    // them (the chip, the telemetry overlay, the sheet), so a 500 ms stats tick
    // does not recompose the whole player.

    // The initial media item waits for the effect to be installed; later changes are
    // handled by the mediaItem effect below.
    LaunchedEffect(exo) {
        exo.setMediaItem(mediaItem)
        exo.setPlaybackSpeed(SettingsPrefs.playbackSpeed(context))
        exo.prepare()
        exo.playWhenReady = true
    }

    // Lock-screen / notification controls. The platform session is claimed here
    // so the media template and headset buttons drive this player.
    val playbackNotification = remember(exo) {
        PlaybackNotification(context, exo) { playingTitle }
    }
    DisposableEffect(playbackNotification) {
        onDispose { playbackNotification.release() }
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        // Ask for the playback-notification permission once, not on every open.
        if (!isTv && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !SettingsPrefs.notifAsked(context)
        ) {
            SettingsPrefs.setNotifAsked(context, true)
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Swap the media item on the same player: source switch, next episode, or a
    // subtitle/sync/uppercase change. The position is preserved (`pendingSeekMs`)
    // or reset to 0 for a new episode.
    LaunchedEffect(mediaItem) {
        if (exo.currentMediaItem?.mediaId != mediaItem.mediaId) {
            AppLog.d("Subtitles", "media item swap, subtitles=${mediaItem.localConfiguration?.subtitleConfigurations?.size}")
            val wasPlaying = exo.playWhenReady
            // During an episode switch the subtitle list is cleared before the new
            // source resolves, so the media id changes while the old source is still
            // loaded. Only a real source change may consume `pendingSeekMs`; a
            // same-source subtitle refresh must keep the current position.
            val sameSource = exo.currentMediaItem?.localConfiguration?.uri ==
                mediaItem.localConfiguration?.uri
            val target = if (sameSource) {
                exo.currentPosition.coerceAtLeast(0L)
            } else {
                val seek = pendingSeekMs ?: exo.currentPosition.coerceAtLeast(0L)
                pendingSeekMs = null
                seek
            }
            exo.setMediaItem(mediaItem, target)
            exo.prepare()
            exo.playWhenReady = wasPlaying
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var playerDurationMs by remember { mutableLongStateOf(0L) }
    var buffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    // First-run gesture guide. Shown once per install, then never again.
    var showGestureHints by remember {
        mutableStateOf(!isTv && !SettingsPrefs.gestureHintsSeen(context))
    }
    LaunchedEffect(showGestureHints) {
        if (showGestureHints) {
            delay(8_000)
            showGestureHints = false
            SettingsPrefs.setGestureHintsSeen(context, true)
        }
    }
    var speedIndex by remember {
        mutableIntStateOf(
            SPEEDS.indexOfFirst { it == SettingsPrefs.playbackSpeed(context) }
                .takeIf { it >= 0 } ?: SPEEDS.indexOf(1.0f)
        )
    }
    var aspectIndex by remember { mutableIntStateOf(0) }
    var trackInfo by remember { mutableStateOf<Tracks?>(null) }
    // Community intro/recap/credits timestamps (TheIntroDB) for the skip buttons.
    var skipStamps by remember { mutableStateOf<List<SkipStamps.Stamp>>(emptyList()) }
    val sheets = remember { PlayerSheetState() }
    val landscapeLayout = remember {
        mutableStateMapOf<String, PlayerControlPlacement>().apply {
            putAll(PlayerLayoutPrefs.load(context, landscape = true))
        }
    }
    val portraitLayout = remember {
        mutableStateMapOf<String, PlayerControlPlacement>().apply {
            putAll(PlayerLayoutPrefs.load(context, landscape = false))
        }
    }
    val layoutOverrides = if (playerWindow.isLandscape) landscapeLayout else portraitLayout
    // Real on-screen bounds of the default band controls, used to seed the editor
    // so entering edit mode does not move or restyle anything.
    val measuredControls = remember(playerWindow.isLandscape) {
        mutableStateMapOf<PlayerControlSlot, PlayerControlPlacement>()
    }
    var safeBounds by remember { mutableStateOf(ComposeRect(0f, 0f, 0f, 0f)) }
    var defaultChipRowHeightPx by remember(playerWindow.isLandscape) { mutableIntStateOf(0) }
    var resolutionWidthPx by remember(playerWindow.isLandscape) { mutableIntStateOf(0) }
    var editorBaseline by remember { mutableStateOf<Map<String, PlayerControlPlacement>>(emptyMap()) }
    val defaultAssignments = remember { PlayerLayoutPrefs.defaultAssignments() }
    var controlAssignments by remember { mutableStateOf(PlayerLayoutPrefs.loadAssignments(context)) }
    var hiddenSlots by remember { mutableStateOf(PlayerLayoutPrefs.loadHidden(context)) }
    var confirmRemoveDownload by remember { mutableStateOf(false) }
    // Any picker/sheet open. While one is open the player gestures are disabled
    // and Back closes the sheet instead of leaving the player.
    val anySheetOpen = sheets.showSubtitleSheet || sheets.showSourceSheet || sheets.showQualitySheet ||
        sheets.showSpeedSheet || sheets.showSyncSheet || sheets.showAudioSheet ||
        sheets.showSubtitleStyleSheet ||
        sheets.showDownloadSheet || sheets.showImportLinkSheet || sheets.showEpisodeSheet ||
        sheets.showBoostSheet || sheets.showSleepSheet || sheets.showSettingsSheet || sheets.showSmoothSheet ||
        sheets.showLayoutEditor
    // Sleep timer: ms still left to play before pausing. 0 = off.

    var sleepRemainingMs by remember { mutableLongStateOf(0L) }
    // True = stop when the current episode finishes instead of a fixed countdown.
    var sleepEndOfEpisode by remember { mutableStateOf(false) }
    // Bumped whenever the timer is set, so the countdown effect restarts without
    // keying on sleepRemainingMs (which recomposed the whole player every second).
    var sleepEpoch by remember { mutableIntStateOf(0) }
    // Live download state for the current source URL. `state` mirrors media3's
    // Download state; `percent` is only meaningful while it is downloading.
    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }
    var downloadPercent by remember { mutableIntStateOf(0) }
    DisposableEffect(variant.url) {
        val url = variant.url
        val listener = OfflineStore.observe(context, url) { state, percent ->
            downloadState = state
            downloadPercent = percent
        }
        onDispose { OfflineStore.unobserve(context, listener) }
    }

    // Snapshot the current index once so the chip is right before the first
    // listener callback arrives. The download index is a disk database, so this
    // read must not run on the main thread while the player is opening.
    LaunchedEffect(variant.url) {
        // Switching to another source must not inherit the previous URL's
        // downloaded state when the new URL has no download row yet.
        downloadState = Download.STATE_STOPPED
        downloadPercent = 0
        val row = withContext(Dispatchers.IO) {
            OfflineStore.listDownloads(context)
                .firstOrNull { it.url == OfflineStore.cacheKey(variant.url) }
        }
        if (row != null) {
            downloadState = row.state
            downloadPercent = row.percent
        }
    }

    // Load skip timestamps for the current title/episode: TheIntroDB by TMDB id,
    // plus AniSkip by MyAnimeList id for anime. Best effort.
    var skipStampsKey by remember { mutableStateOf("") }
    LaunchedEffect(
        prefs.skipStampsEnabled, title, currentSubSeason, currentSubEpisode, malId,
        episodeIdx, currentData, playerDurationMs / 1_000L
    ) {
        val key = listOf(title, currentSubSeason, currentSubEpisode, malId, episodeIdx, currentData)
            .joinToString("|")
        if (skipStampsKey != key) {
            skipStampsKey = key
            skipStamps = emptyList()
        }
        if (!prefs.skipStampsEnabled) {
            skipStamps = emptyList()
            return@LaunchedEffect
        }
        val isTv = episodeList.isNotEmpty()
        val tmdb = TmdbMeta.tmdbId(title, year, isTv) ?: 0
        skipStamps = SkipStamps.load(
            tmdbId = tmdb,
            isTv = isTv,
            season = currentSubSeason,
            episode = currentSubEpisode,
            malId = malId,
            episodeNumber = currentSubEpisode,
            durationMs = playerDurationMs
        )
    }

    var sourceLinks by remember { mutableStateOf<List<ExtractorLink>>(emptyList()) }
    var sourcesLoading by remember { mutableStateOf(false) }
    var sourceJob by remember { mutableStateOf<Job?>(null) }
    var episodeSwitchJob by remember { mutableStateOf<Job?>(null) }
    var episodeSwitchToken by remember { mutableIntStateOf(0) }
    var maxHeight by remember { mutableIntStateOf(0) }
    var videoSize by remember { mutableStateOf<VideoSize?>(null) }
    // With an interpolation effect installed the player reports videoSize 0x0, so
    // the resolution badge falls back to the selected video track's format.
    var trackVideoSize by remember { mutableStateOf<VideoSize?>(null) }
    var controlsEpoch by remember { mutableIntStateOf(0) }
    var seekFlash by remember { mutableStateOf<String?>(null) }
    // Resume hint shown briefly after restoring the saved position.
    var resumeCardPosition by remember { mutableStateOf<Long?>(null) }
    // Countdown (seconds) to the next episode; null when not counting.
    var nextCountdown by remember { mutableStateOf<Int?>(null) }
    // Set when the user dismisses the auto-next card for the current episode.
    var autoNextCancelled by remember { mutableStateOf(false) }

    fun bumpControls() {
        controlsVisible = true
        controlsEpoch++
    }

    val subStyle = subStyleState.value
    val subOffset = subOffsetState.longValue

    // The delay is applied at render time, so no re-parse is needed here.
    fun updateStyle(style: SubtitleStyle) {
        subStyleState.value = style
        SubtitlePrefs.saveStyle(context, style)
    }

    fun updateOffset(ms: Long) {
        val clamped = ms.coerceIn(-30_000L, 30_000L)
        subOffsetState.longValue = clamped
        SubtitlePrefs.saveOffset(context, watchKeyValue, clamped)
    }

    // Pause while a picker/settings sheet is open, then resume when it closes.
    // [sheetPauseHeld] keeps the pause across chained sheets (subtitle -> style,
    // subtitle -> sync) so the original play state is restored only when the last
    // one closes.
    var resumeAfterSheet by remember { mutableStateOf(false) }
    var sheetPauseHeld by remember { mutableStateOf(false) }

    fun pauseForSheet() {
        if (sheetPauseHeld) return
        sheetPauseHeld = true
        // While buffering isPlaying is false even though playWhenReady is true;
        // playback could start behind an open picker if we tested only isPlaying.
        resumeAfterSheet = exo.playWhenReady || exo.isPlaying
        if (resumeAfterSheet) runCatching { exo.pause() }
    }

    fun resumeAfterSheetIfNeeded() {
        sheetPauseHeld = false
        if (resumeAfterSheet) runCatching { exo.play() }
        resumeAfterSheet = false
    }

    fun persistLayoutEditor() {
        val willUseCustomLayout = layoutOverrides.isNotEmpty() ||
            controlAssignments != defaultAssignments ||
            hiddenSlots.isNotEmpty()
        if (willUseCustomLayout && layoutOverrides.isEmpty() && measuredControls.isNotEmpty()) {
            measuredControls.forEach { (slot, placement) ->
                layoutOverrides[slot.key] = placement
            }
        }
        PlayerLayoutPrefs.save(context, playerWindow.isLandscape, layoutOverrides.toMap())
        PlayerLayoutPrefs.saveAssignments(context, controlAssignments)
        PlayerLayoutPrefs.saveHidden(context, hiddenSlots)
    }

    fun closeLayoutEditor() {
        persistLayoutEditor()
        sheets.showLayoutEditor = false
        resumeAfterSheetIfNeeded()
    }

    fun openLayoutEditor() {
        editorBaseline = measuredControls.entries.associate { it.key.key to it.value }
        controlsVisible = true
        controlsEpoch++
        sheets.showLayoutEditor = true
    }

    fun Modifier.controlMeasureModifier(slot: PlayerControlSlot): Modifier =
        onGloballyPositioned { coordinates ->
            val safe = safeBounds
            if (safe.width > 0f && safe.height > 0f) {
                val position = coordinates.positionInRoot()
                val cx = position.x + coordinates.size.width / 2f
                val cy = position.y + coordinates.size.height / 2f
                val nx = (cx - safe.left) / safe.width
                val ny = (cy - safe.top) / safe.height
                if (nx in 0f..1f && ny in 0f..1f) {
                    measuredControls[slot] = PlayerControlPlacement(nx, ny, 1f)
                }
                if (slot == PlayerControlSlot.RESOLUTION) {
                    resolutionWidthPx = coordinates.size.width
                }
            }
        }

    fun setLayoutControl(id: PlayerControlSlot, placement: PlayerControlPlacement) {
        if (layoutOverrides.isEmpty() && measuredControls.isNotEmpty()) {
            measuredControls.forEach { (slot, measured) ->
                layoutOverrides[slot.key] = measured
            }
        }
        layoutOverrides[id.key] = PlayerLayoutPrefs.sanitize(placement)
    }

    fun assignControlAction(slot: PlayerControlSlot, action: PlayerControlAction) {
        controlAssignments = PlayerLayoutPrefs.reassign(controlAssignments, slot, action)
    }

    fun toggleControlVisibility(slot: PlayerControlSlot) {
        hiddenSlots = PlayerLayoutPrefs.toggleHidden(hiddenSlots, slot)
    }

    // ---- Gesture / HUD state ----
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var locked by remember { mutableStateOf(false) }
    // The unlock pill only appears for a moment (on lock, or on a tap while
    // locked) so it never sits over the video.
    var lockHintEpoch by remember { mutableIntStateOf(0) }
    var lockHintVisible by remember { mutableStateOf(false) }
    LaunchedEffect(lockHintEpoch) {
        if (lockHintEpoch > 0) {
            lockHintVisible = true
            delay(2500)
            lockHintVisible = false
        }
    }
    var speedBoost by remember { mutableStateOf(false) }
    var hudBrightness by remember { mutableFloatStateOf(-1f) }
    var hudVolume by remember { mutableFloatStateOf(-1f) }
    // Pinch to zoom: 1 = fit, up to 3x. Reset back to 1 when the pinch ends near
    // the bottom, so it can never get stuck slightly zoomed.
    var videoZoom by remember { mutableFloatStateOf(1f) }
    var hudZoom by remember { mutableFloatStateOf(-1f) }
    var seekPreviewMs by remember { mutableStateOf<Long?>(null) }
    // Warm the lookup before the first scrub: direct files open their retriever,
    // HLS parses the playlist, both off the main thread.
    val previewHeaders = remember(variant.url) {
        buildMap {
            putAll(decodeHeaders(variant.headers))
            variant.referer?.takeIf { it.isNotBlank() }?.let { ref ->
                if (keys.none { it.equals("referer", true) }) put("referer", ref)
            }
        }
    }
    LaunchedEffect(variant.url, previewHeaders) {
        if (SettingsPrefs.previewSeekBar(context)) {
            VideoPreview.prepare(variant.url, previewHeaders)
        }
    }
    val lastTapMs = remember { mutableLongStateOf(0L) }

    fun applyBrightness(delta: Float) {
        val window = activity?.window ?: return
        val current = window.attributes.screenBrightness.takeIf { it >= 0f } ?: 0.5f
        val next = (current + delta).coerceIn(0.02f, 1f)
        window.attributes = window.attributes.apply { screenBrightness = next }
        hudBrightness = next
    }

    fun currentVolumeFraction(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    fun setVolumeLevel(level: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (level * max).roundToInt().coerceIn(0, max)
        runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
        hudVolume = target.toFloat() / max
    }

    fun startSpeedBoost() {
        if (!speedBoost) {
            speedBoost = true
            runCatching { exo.setPlaybackSpeed(2f) }
        }
    }

    fun stopSpeedBoost() {
        if (speedBoost) {
            speedBoost = false
            runCatching { exo.setPlaybackSpeed(SPEEDS[speedIndex]) }
        }
    }

    /** CloudStream-style tap zones: sides seek ±10s, center toggles play/pause. */
    fun handleTap(x: Float, width: Int) {
        // While locked, a tap only reveals the unlock hint for a moment.
        if (locked) {
            lockHintEpoch++
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastTapMs.longValue < 260L) {
            lastTapMs.longValue = 0L
            val fraction = x / width.coerceAtLeast(1)
            val secs = prefs.doubleTapMs / 1000
            when {
                fraction < 0.35f -> {
                    val target = (exo.currentPosition - prefs.doubleTapMs).coerceAtLeast(0)
                    exo.seekTo(target)
                    seekFlash = "−${secs}s"
                }
                fraction > 0.65f -> {
                    val raw = exo.currentPosition + prefs.doubleTapMs
                    // Unknown durations (live streams) report TIME_UNSET, which is
                    // negative. Clamping to it used to send the seek to 0.
                    val target = if (exo.duration > 0) raw.coerceAtMost(exo.duration) else raw
                    exo.seekTo(target)
                    seekFlash = "+${secs}s"
                }
                else -> if (exo.playWhenReady) exo.pause() else exo.play()
            }
        } else {
            lastTapMs.longValue = now
            val token = now
            scope.launch {
                delay(260)
                if (lastTapMs.longValue == token) {
                    controlsVisible = !controlsVisible
                    controlsEpoch++
                }
            }
        }
    }

    fun currentWatchEntry(positionMs: Long, durationMs: Long) = WatchEntry(
        key = watchKeyValue,
        // Keep the series/movie title (stable), not the episode name.
        title = title,
        url = variant.url,
        referer = variant.referer,
        headers = variant.headers,
        posterUrl = posterUrl,
        apiName = apiName,
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = System.currentTimeMillis(),
        source = variant.source,
        type = variant.type,
        subtitles = effectiveSubtitles,
        resolveData = currentData,
        detailUrl = detailUrl,
        episodes = episodes,
        episodeIndex = episodeIdx,
        // Read the position here instead of closing over the values captured at
        // the first composition: this runs from long-lived effects, and the
        // season/episode change when the player auto-advances.
        season = episodeList.getOrNull(episodeIdx)?.season
            ?: season?.takeIf { episodeIdx == initialEpisodeIndex },
        episode = episodeList.getOrNull(episodeIdx)?.episode
            ?: episode?.takeIf { episodeIdx == initialEpisodeIndex },
        year = year,
        malId = malId,
        isNsfw = isNsfw
    )

    fun persistProgress() {
        val d = exo.duration
        val p = exo.currentPosition
        if (d > 0 && p > 0) {
            val entry = currentWatchEntry(p, d)
            val episodeKey = EpisodeProgressStore.key(watchKeyValue, currentData)
            // Both stores rewrite a JSON blob in SharedPreferences. Doing that on the
            // main thread every few seconds was a visible periodic hitch, so the write
            // is handed to the IO dispatcher; the snapshot is taken here, on the main
            // thread, while the player values are still consistent.
            progressScope.launch {
                WatchStore.save(context, entry)
                EpisodeProgressStore.save(context, episodeKey, p, d, entry.updatedAt)
            }
        }
    }

    /** Final write when the player closes; the scope is about to be cancelled. */
    fun persistProgressNow() {
        val d = exo.duration
        val p = exo.currentPosition
        if (d > 0 && p > 0) {
            val entry = currentWatchEntry(p, d)
            WatchStore.save(context, entry)
            EpisodeProgressStore.save(
                context,
                EpisodeProgressStore.key(watchKeyValue, currentData),
                p,
                d,
                entry.updatedAt
            )
        }
    }

    fun switchVariant(link: ExtractorLink) {
        playbackError = null
        buffering = true
        sheets.showSourceSheet = false
        // A manual source switch supersedes a pending next-episode resolution.
        episodeSwitchJob?.cancel()
        episodeSwitchJob = null
        episodeSwitchToken++
        resumeCardPosition = null
        trackInfo = null
        trackVideoSize = null
        videoSize = null
        appliedDefaultQuality = false
        maxHeight = 0
        runCatching {
            exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .build()
        }
        // Opening the source sheet paused playback. Remember that here: the swap
        // effect only restores playWhenReady, so without this the new stream would
        // load and sit paused. Error-driven switches have nothing held.
        val resume = resumeAfterSheet
        resumeAfterSheet = false
        sheetPauseHeld = false
        failedUrls = failedUrls + variant.url
        pendingSeekMs = exo.currentPosition
        variant = StreamVariant(
            url = link.url,
            referer = link.referer.takeIf { it.isNotBlank() },
            headers = encodeHeaders(link.getAllHeaders()),
            source = link.source.takeIf { it.isNotBlank() },
            type = playbackTypeFor(link.url, link.isM3u8, link.isDash)
        )
        if (resume) runCatching { exo.play() }
    }

    fun loadSources(reload: Boolean) {
        val data = currentData
        if (apiName == null || data.isNullOrBlank()) {
            sourceLinks = emptyList()
            sourcesLoading = false
            return
        }
        sourcesLoading = true
        val session = if (reload) PlaybackResolver.reload(apiName, data)
        else PlaybackResolver.session(apiName, data)
        sourceLinks = session.links.distinctBy { it.url }
        sourceJob?.cancel()
        sourceJob = scope.launch {
            session.flow
                .takeWhile { it !is PlaybackEvent.Done }
                .collect { event ->
                    if (event is PlaybackEvent.Link && sourceLinks.none { it.url == event.link.url }) {
                        sourceLinks = sourceLinks + event.link
                    }
                }
            sourcesLoading = false
        }
    }

    // Warm and populate the source list as soon as playback starts. Without
    // this, prefs.autoNextSource had nothing to switch to on an error and the settings
    // hub opened an empty Sources sheet until the user visited the bottom chip.
    LaunchedEffect(apiName, currentData) {
        loadSources(reload = false)
    }

    fun nextUntriedSource(): ExtractorLink? {
        val tried = failedUrls + variant.url
        return sourceLinks.firstOrNull { it.url !in tried }
    }

    /** Retry the current stream from the same URL (e.g. a transient network error). */
    fun retryPlayback() {
        playbackError = null
        buffering = true
        runCatching {
            val at = exo.currentPosition
            exo.prepare()
            if (at > 0) exo.seekTo(at)
        }
    }

    /** Move to another resolved source, or open the picker when none is known yet. */
    fun tryAnotherSource() {
        playbackError = null
        val known = nextUntriedSource()
        if (known != null) {
            switchVariant(known)
            return
        }
        if (apiName != null && !currentData.isNullOrBlank()) {
            loadSources(reload = true)
            sheets.showSourceSheet = true
        }
    }

    /** Switch to the episode at [index] in the queued list (next, or a pick). */
    fun playEpisode(index: Int) {
        val api = apiName ?: return
        val next = episodeList.getOrNull(index) ?: return
        // Resolve first, then swap the episode state atomically. The old code set
        // episodeIdx/currentData before firstLink returned, so progress writes and
        // an ended stream could be attributed to the next episode, and a failed
        // lookup left the UI pointing at an episode that never started.
        episodeSwitchJob?.cancel()
        val token = ++episodeSwitchToken
        playbackError = null
        episodeSwitchJob = scope.launch {
            val link = PlaybackResolver.firstLink(api, next.data)
            if (token != episodeSwitchToken) return@launch
            if (link == null) {
                // Keep the current episode untouched and just report the failed
                // switch; showing an error overlay over the still-playing stream
                // made Retry act on the wrong episode.
                Toast.makeText(context, s.noPlayableLink, Toast.LENGTH_SHORT).show()
                return@launch
            }
            // Save the outgoing episode before episodeIdx/currentData change so
            // the ticker cannot lose the last few seconds of progress.
            persistProgress()
            val savedPosition = if (SettingsPrefs.resume(context)) {
                ResumePolicy.positionMs(
                    watchEntry = null,
                    matchesWatchEntry = false,
                    episodeProgress = EpisodeProgressStore.get(context, watchKeyValue, next.data)
                )
            } else {
                null
            }
            episodeIdx = index
            playingTitle = next.title
            currentData = next.data
            currentSubtitles = null
            extraSubtitles = null
            downloadedSubs = emptyList()
            // A new episode must not inherit the previous one's side-loaded track:
            // the stale key would keep drawing the old file and block auto-select.
            selectedSubtitleKey = null
            selectedSubtitleLabel = null
            selectedSubtitleLang = null
            syncCues = emptyList()
            failedUrls = emptySet()
            appliedDefaultQuality = false
            pendingSeekMs = savedPosition ?: 0L
            maxHeight = 0
            sourceLinks = emptyList()
            sourcesLoading = false
            sourceJob?.cancel()
            resumeCardPosition = null
            trackInfo = null
            trackVideoSize = null
            videoSize = null
            // The quality cap is player-level, so it has to be dropped explicitly
            // or the new episode stays at the old height while the chip reads Auto.
            runCatching {
                exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
                    .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                    .build()
            }
            buffering = true
            resumeAfterSheet = false
            sheetPauseHeld = false
            variant = StreamVariant(
                url = link.url,
                referer = link.referer.takeIf { it.isNotBlank() },
                headers = encodeHeaders(link.getAllHeaders()),
                source = link.source.takeIf { it.isNotBlank() },
                type = playbackTypeFor(link.url, link.isM3u8, link.isDash)
            )
        }
    }

    /** Auto-advance to the next episode in the queued list. */
    fun playNextEpisode() = playEpisode(episodeIdx + 1)

    // Auto-rotate for playback. The default forces landscape, like CloudStream;
    // the user can instead follow the device or lock to portrait. TV is always
    // landscape, so it never asks the window manager to rotate.
    DisposableEffect(activity) {
        if (isTv) {
            onDispose { }
        } else {
            val previous = activity?.requestedOrientation
            val target = when (prefs.orientationPref) {
                0 -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                2 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            activity?.requestedOrientation = target
            onDispose {
                activity?.requestedOrientation =
                    previous ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // The sync screen is a left/right layout, so force landscape while it is open
    // (the player already defaults to landscape) and restore the choice on close.
    DisposableEffect(sheets.showSyncSheet) {
        val act = activity
        if (!isTv && sheets.showSyncSheet && act != null) {
            val previous = act.requestedOrientation
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            onDispose {
                act.requestedOrientation = previous
            }
        } else {
            onDispose { }
        }
    }

    // Let the video use the notch/cutout area while the player is open, like
    // CloudStream. Without this the system can letterbox the screen around the
    // cutout. The controls and subtitles still keep clear of it through the safe
    // drawing insets.
    DisposableEffect(activity) {
        val window = activity?.window
        // The field itself does not exist below Android 9, so even reading it must
        // stay behind the version check.
        val previous = if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode
        } else null
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        onDispose {
            if (window != null && previous != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = previous
                }
            }
        }
    }

    // Restore the app window's original brightness when leaving the player.
    val originalBrightness = remember {
        activity?.window?.attributes?.screenBrightness ?: -1f
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { window ->
                window.attributes = window.attributes.apply {
                    screenBrightness = originalBrightness
                }
            }
        }
    }

    // Immersive for the whole session: the system bars stay hidden and are only
    // revealed transiently by a swipe. Tying them to the controls meant every tap
    // animated the status/nav bars and churned the window insets for hundreds of
    // milliseconds, which read as a shutter and forced the whole overlay to
    // relayout on each frame of that animation.
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.window?.let {
                WindowCompat.getInsetsController(it, it.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Expanding the PiP window brings the activity back to full screen, which can
    // reveal the system bars; hide them again without the show-on-dispose of the
    // effect above (that would flash the bars during the transition).
    LaunchedEffect(inPip) {
        if (inPip) return@LaunchedEffect
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    // Ease the player volume down before the sleep timer pauses, then restore it
    // while paused so the next manual resume is not silent.
    fun pauseWithFade() {
        scope.launch {
            val startVolume = exo.volume.coerceIn(0f, 1f)
            if (startVolume > 0f && exo.isPlaying) {
                val steps = 10
                for (step in 1..steps) {
                    if (!exo.isPlaying) break
                    exo.volume = startVolume * (1f - step / steps.toFloat())
                    delay(80L)
                }
            }
            runCatching { exo.pause() }
            runCatching { exo.volume = 1f }
        }
    }

    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                Engine.note(
                    "Player error: ${error.errorCodeName} ${error.message.orEmpty()} @ " +
                        redactUrlForLog(variant.url)
                )
                val next = if (prefs.autoNextSource) nextUntriedSource() else null
                if (next != null) {
                    buffering = true
                    switchVariant(next)
                } else {
                    playbackError = friendlyPlaybackError(error, s)
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                playerDurationMs = exo.duration.coerceAtLeast(0L)
                if (state == Player.STATE_ENDED) {
                    // Save the final position before auto-next changes currentData:
                    // the five-second ticker can be up to five seconds behind, and
                    // otherwise the just-finished episode may not be marked watched.
                    persistProgress()
                    scrobbler.noteProgress(100f)
                    scrobbler.stopAsync()
                    // A finished movie leaves Continue watching even when the
                    // reported duration runs a little past the content (credits or
                    // trailing filler), which the 90 percent rule alone can miss.
                    if (episodeList.isEmpty()) WatchStore.remove(context, watchKeyValue)
                }
                // "Sleep until the episode ends" wins over auto-next: the user asked
                // the player to stop here, so advancing would defeat the timer.
                if (state == Player.STATE_ENDED && sleepEndOfEpisode) {
                    sleepEndOfEpisode = false
                    pauseWithFade()
                } else if (state == Player.STATE_ENDED && prefs.autoNextEpisode &&
                    episodeList.size > 1 && episodeIdx < episodeList.size - 1 &&
                    !autoNextCancelled
                ) {
                    // Computed here on purpose: this listener is created once, so
                    // a captured hasNextEpisode kept the answer for the first episode.
                    playNextEpisode()
                }
            }

            override fun onVideoSizeChanged(size: VideoSize) {
                videoSize = size
            }

            override fun onTracksChanged(tracks: Tracks) {
                trackInfo = tracks
                val group = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO }
                trackVideoSize = if (group == null) {
                    null
                } else {
                    val formats = (0 until group.length).map { group.getTrackFormat(it) }
                    val activeIndex = (0 until group.length).firstOrNull { group.isTrackSelected(it) }
                    // The active rendition normally carries the size; some streams
                    // report it only on another one, so any positive size is used.
                    val ordered = if (activeIndex != null) {
                        listOf(formats[activeIndex]) + formats
                    } else {
                        formats
                    }
                    ordered.firstOrNull { it.width > 0 && it.height > 0 }
                        ?.let { VideoSize(it.width, it.height) }
                }
            }
        }
        exo.addListener(listener)
        onDispose { exo.removeListener(listener) }
    }

    LaunchedEffect(exo) {
        val pending = pendingSeekMs
        if (pending != null) {
            pendingSeekMs = null
            if (pending > 0) exo.seekTo(pending)
        } else if (SettingsPrefs.resume(context)) {
            val saved = WatchStore.get(context, watchKeyValue)
            // Only use the series entry when it belongs to this episode; otherwise
            // fall back to the per-episode progress so an older part-watched
            // episode picked from the detail page still resumes.
            val sameEpisode = saved != null && (
                saved.matchesEpisode(currentData, currentSubSeason, currentSubEpisode) ||
                    (saved.resolveData.isNullOrBlank() &&
                        saved.season == null && saved.episode == null &&
                        currentSubSeason == null && currentSubEpisode == null &&
                        saved.episodeIndex == episodeIdx)
                )
            val savedPosition = ResumePolicy.positionMs(
                watchEntry = saved,
                matchesWatchEntry = sameEpisode,
                episodeProgress = EpisodeProgressStore.get(context, watchKeyValue, currentData)
            )
            if (savedPosition != null) {
                exo.seekTo(savedPosition)
                // Offer a "start over" only when the jump is meaningful.
                if (savedPosition > 30_000) resumeCardPosition = savedPosition
            }
        }
    }

    // Hide the resume hint after a few seconds.
    LaunchedEffect(resumeCardPosition) {
        if (resumeCardPosition != null) {
            delay(8_000)
            resumeCardPosition = null
        }
    }

    LaunchedEffect(exo) {
        while (true) {
            val playing = exo.isPlaying
            isPlaying = playing
            val position = exo.currentPosition.coerceAtLeast(0L)
            playbackNotification.sync(playing, position)
            val duration = exo.duration
            if (duration > 0) {
                if (duration != playerDurationMs) playerDurationMs = duration
                scrobbler.noteProgress(position * 100f / duration)
            }
            delay(400)
        }
    }

    // Trakt: mirror play/pause for the current episode. The effect re-runs when
    // the episode changes, which is what closes the previous scrobble.
    LaunchedEffect(scrobbler, isPlaying, currentSubSeason, currentSubEpisode) {
        scrobbler.onPlayState(isPlaying, currentSubSeason, currentSubEpisode)
    }

    // Warm the next episode's links once the current one is nearly over, so
    // "Next episode" starts from the cache instead of resolving on tap. Keyed on
    // the episode so a manual jump restarts the countdown.
    LaunchedEffect(exo, episodeIdx, currentData) {
        val api = apiName
        val next = episodeList.getOrNull(episodeIdx + 1)
        if (!prefs.autoNextEpisode || api == null || next == null) return@LaunchedEffect
        while (true) {
            val duration = exo.duration
            val position = exo.currentPosition
            if (duration > 0 && position > 0 && duration - position <= 120_000L) {
                PlaybackResolver.prefetch(api, next.data)
                break
            }
            delay(2_000)
        }
    }

    // Reset the auto-next dismissal whenever the episode changes.
    LaunchedEffect(episodeIdx, currentData) {
        autoNextCancelled = false
        nextCountdown = null
    }

    // Countdown to the next episode for the last stretch of the current one. The
    // actual advance still happens on STATE_ENDED; this only drives the card.
    LaunchedEffect(exo, episodeIdx, currentData, prefs.autoNextEpisode, autoNextCancelled) {
        nextCountdown = null
        if (!prefs.autoNextEpisode || !hasNextEpisode || autoNextCancelled) return@LaunchedEffect
        while (true) {
            val duration = exo.duration
            val position = exo.currentPosition
            if (duration > 0 && position > 0) {
                val remainingMs = duration - position
                nextCountdown = if (remainingMs in 0L..15_000L) {
                    ((remainingMs + 999L) / 1000L).toInt()
                } else {
                    null
                }
            }
            delay(500)
        }
    }

    LaunchedEffect(exo) {
        trackInfo = exo.currentTracks
    }

    // Subtitle tracks exposed by the current media (side-loaded + embedded),
    // deduped by their visible label like CloudStream does.
    val textGroups = remember(trackInfo) {
        trackInfo?.groups?.filter { it.type == C.TRACK_TYPE_TEXT } ?: emptyList()
    }
    val subtitleEntries = remember(textGroups) {
        buildList {
            textGroups.forEach { group ->
                for (trackIndex in 0 until group.length) {
                    val format = group.getTrackFormat(trackIndex)
                    val label = format.label ?: format.language ?: s.extra2.subtitleNumber(size + 1)
                    add(
                        SubtitleEntry(
                            key = trackKey(format),
                            label = label,
                            lang = format.language,
                            selected = group.isSelected && group.isTrackSelected(trackIndex)
                        )
                    )
                }
            }
        }.distinctBy { it.key }
    }

    // Which text tracks are side-loaded (ours) versus embedded in the stream, so
    // the picker can label them clearly.
    val sideLoadedKeys = remember(allSubtitleTracks) {
        allSubtitleTracks.map { stripSubtitleIndex(it.url) }.toSet()
    }
    val downloadedKeys = remember(downloadedSubs) {
        downloadedSubs.map { stripSubtitleIndex(it.url) }.toSet()
    }
    fun subtitleKind(key: String): String {
        val k = stripSubtitleIndex(key)
        return when {
            k in downloadedKeys -> s.extra.subtitleKindDownloaded
            k in sideLoadedKeys -> s.extra.subtitleKindExternal
            else -> s.extra.subtitleKindEmbedded
        }
    }

    val activeSubtitle = subtitleEntries.firstOrNull { it.selected }?.label
        ?: selectedSubtitleLabel?.takeIf { !subtitlesOff && selectedSubtitleKey != null }

    // Select by a stable key (not by list index), so a re-prepare that rebuilds
    // the track groups can't point the override at the wrong/old track. Signed
    // provider subtitle URLs change on every re-prepare, so if the exact key is
    // gone we fall back to the label, then the language.
    fun applySubtitleOverride(key: String, label: String?, lang: String?): Boolean {
        var found: Tracks.Group? = null
        var foundIndex = -1
        fun scan(pred: (Format) -> Boolean) {
            if (found != null) return
            for (group in textGroups) {
                for (i in 0 until group.length) {
                    if (pred(group.getTrackFormat(i))) {
                        found = group
                        foundIndex = i
                        return
                    }
                }
            }
        }

        scan { trackKey(it) == key }
        if (label != null) scan { (it.label ?: "").trim().equals(label.trim(), ignoreCase = true) }
        if (lang != null) scan { it.language != null && it.language.equals(lang, true) }

        val group = found ?: return false
        val i = foundIndex
        // Keep the stored key in sync so the next apply matches directly.
        val newKey = trackKey(group.getTrackFormat(i))
        if (newKey != key) selectedSubtitleKey = newKey
        if (group.isSelected && group.isTrackSelected(i)) return true
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
            .build()
        return true
    }

    fun applySubtitleDisabled() {
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
    }

    // Remember the choice (and the side-loaded files) for this title, so the next
    // play restores it. Auto-selected tracks do not persist: they are recomputed
    // from the device language whenever the user has not chosen one.
    fun persistSubtitleState() {
        SubtitlePrefs.saveTitleState(
            context,
            watchKeyValue,
            SubtitleTitleState(
                off = subtitlesOff,
                key = selectedSubtitleKey,
                label = selectedSubtitleLabel,
                lang = selectedSubtitleLang,
                episode = currentData,
                files = downloadedSubs.map { SubtitleFileRef(it.url, it.lang) }
            )
        )
    }

    fun chooseSubtitle(
        key: String,
        label: String,
        lang: String? = null,
        persist: Boolean = true
    ) {
        subtitlesOff = false
        selectedSubtitleKey = key
        selectedSubtitleLabel = label
        selectedSubtitleLang = lang
        val applied = applySubtitleOverride(key, label, lang)
        if (persist) persistSubtitleState()
        AppLog.i("Subtitles", "Selected '$label' (${if (applied) "applied" else "pending"})")
    }

    fun disableSubtitles(persist: Boolean = true) {
        subtitlesOff = true
        selectedSubtitleKey = null
        selectedSubtitleLabel = null
        selectedSubtitleLang = null
        applySubtitleDisabled()
        if (persist) persistSubtitleState()
    }

    // Import an external subtitle from a local file (copied into the same cache
    // folder the online downloads use) or from a pasted link, without touching the
    // existing provider / OpenSubtitles paths.
    val subtitleImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            // The file picker was dismissed without a file: the sheet is already
            // closed, so let playback continue instead of leaving it paused.
            resumeAfterSheetIfNeeded()
            return@rememberLauncherForActivityResult
        }
        val copied = runCatching {
            // Keep the file's own format: naming every import ".srt" made media3
            // parse a VTT/ASS body with the SubRip parser (no cues) and the startup
            // cache sanitize then deleted it as a mismatch. Detect the format from
            // the payload and write it with the matching extension.
            val dir = SubtitleFiles.dir(context)
            val bytes = context.contentResolver.openInputStream(uri)?.use {
                SubtitleFiles.readLimited(it)
            } ?: error("no input stream")
            val ext = SubtitleFiles.extensionFor(String(bytes, Charsets.UTF_8))
                ?: error("not a subtitle")
            val file = File(dir, "imported_${System.currentTimeMillis()}.$ext")
            file.writeBytes(bytes)
            SubtitleFiles.prune(context)
            file
        }.getOrNull()
        if (copied == null) {
            Toast.makeText(context, s.extra.subtitleImportFailed, Toast.LENGTH_SHORT).show()
            resumeAfterSheetIfNeeded()
            return@rememberLauncherForActivityResult
        }
        val url = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copied).toString()
        }.getOrElse { Uri.fromFile(copied).toString() }
        downloadedSubs = downloadedSubs + subtitleFile(s.extra.subtitleImported, url)
        chooseSubtitle(url, s.extra.subtitleImported, null)
        resumeAfterSheetIfNeeded()
    }

    fun importSubtitleLink(raw: String) {
        val link = raw.trim()
        if (link.isBlank()) {
            resumeAfterSheetIfNeeded()
            return
        }
        // Only an actual URL can be fetched later; anything else would become a
        // selected track that renders nothing, so reject it up front.
        val looksLikeUrl = link.startsWith("http://") || link.startsWith("https://") ||
            link.startsWith("content://") || link.startsWith("file://")
        if (!looksLikeUrl) {
            Toast.makeText(context, s.extra.subtitleImportFailed, Toast.LENGTH_SHORT).show()
            resumeAfterSheetIfNeeded()
            return
        }
        downloadedSubs = downloadedSubs + subtitleFile(s.extra.subtitleImported, link)
        chooseSubtitle(link, s.extra.subtitleImported, null)
        resumeAfterSheetIfNeeded()
    }

    // Re-assert the choice whenever the tracks are rebuilt (sync/uppercase
    // change, source switch, download, re-prepare). This is what stops the
    // "subtitle selected but not showing" case: the override is re-applied
    // instead of silently pointing at a discarded track group.
    LaunchedEffect(trackInfo, selectedSubtitleKey, selectedSubtitleLabel, selectedSubtitleLang, subtitlesOff) {
        when {
            subtitlesOff -> applySubtitleDisabled()
            selectedSubtitleKey != null -> {
                val key = selectedSubtitleKey!!
                if (!applySubtitleOverride(key, selectedSubtitleLabel, selectedSubtitleLang)) {
                    // A side-loaded URL is rendered by our own overlay, so waiting
                    // for a media3 text group is expected, not an error.
                    val isFile = key.startsWith("http://") || key.startsWith("https://") ||
                        key.startsWith("content://") || key.startsWith("file://")
                    if (!isFile) {
                        AppLog.w(
                            "Subtitles",
                            "Selected embedded track not present yet; ${textGroups.size} text groups available"
                        )
                    }
                }
            }
        }
    }

    // URL of the currently selected side-loaded subtitle (null for embedded ones,
    // which have no file to list). Drives both the on-screen overlay and the sync
    // screen's cue list. A remote/file key is accepted as-is even before media3
    // reports the track, so selecting a subtitle does not wait for the player to
    // finish preparing: the overlay can load and draw it right away.
    val selectedSideSubtitleUrl = remember(selectedSubtitleKey, allSubtitleTracks) {
        selectedSubtitleKey?.let { key ->
            allSubtitleTracks.firstOrNull {
                stripSubtitleIndex(it.url) == stripSubtitleIndex(key)
            }?.url ?: stripSubtitleIndex(key).takeIf { raw ->
                raw.startsWith("http://") || raw.startsWith("https://") ||
                    raw.startsWith("content://") || raw.startsWith("file://")
            }
        }
    }

    // Load the cues of the selected side-loaded track. The delay is applied when
    // rendering them, so this only needs to re-run when the selected track changes.
    LaunchedEffect(selectedSideSubtitleUrl) {
        // Clear immediately so the previous track cannot keep drawing while the
        // new file loads (or stay on screen if the new one fails to parse).
        syncCues = emptyList()
        if (selectedSideSubtitleUrl == null) {
            syncLoading = false
            return@LaunchedEffect
        }
        syncLoading = true
        val headers = buildMap {
            putAll(decodeHeaders(variant.headers))
            variant.referer?.takeIf { it.isNotBlank() }?.let { ref ->
                if (keys.none { it.equals("referer", true) }) put("referer", ref)
            }
        }
        syncCues = SubtitleCues.load(context, fixedSubtitleUrl(selectedSideSubtitleUrl), headers)
        syncLoading = false
    }

    // Side-loaded subtitles are drawn by us (see the overlay below), so the delay
    // can be applied live and the position is not tied to the video zoom mode.
    val hasSideSubtitle = !subtitlesOff && selectedSideSubtitleUrl != null
    val sideSubtitleActive = hasSideSubtitle && syncCues.isNotEmpty()
    val overlayOffsetMs = if (sheets.showSyncSheet) syncEditMs else subOffset

    // Fast position ticker for the sync screen's cue highlight (only while it is
    // open). The on-screen overlay keeps its own ticker so it can update without
    // recomposing the whole player.
    LaunchedEffect(sheets.showSyncSheet) {
        while (sheets.showSyncSheet) {
            syncPosition = exo.currentPosition.coerceAtLeast(0)
            delay(100)
        }
    }

    // ---- Audio tracks ----
    // The audio track the user chose for this title, remembered so Continue
    // watching (and any re-open or source switch) resumes with the same track
    // instead of the stream's default. Kept as state so a manual change in this
    // session is what the re-assert effect below reapplies.
    var savedAudioState by remember(watchKeyValue) {
        mutableStateOf(AudioPrefs.titleState(context, watchKeyValue))
    }
    val audioGroups = remember(trackInfo) {
        trackInfo?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO } ?: emptyList()
    }
    val audioEntries = remember(audioGroups) {
        buildAudioTrackOptions(
            audioGroups.flatMap { group ->
                (0 until group.length).map { index ->
                    val format = group.getTrackFormat(index)
                    AudioTrackCandidate(
                        handle = group,
                        trackIndex = index,
                        key = audioTrackKey(format.id, format.language, format.label),
                        label = format.label,
                        lang = format.language,
                        selected = group.isSelected && group.isTrackSelected(index)
                    )
                }
            }
        ) { number -> s.extra3.audioNumber(number) }
    }
    val activeAudio = audioEntries.firstOrNull { it.selected }?.label

    fun selectAudio(
        group: Tracks.Group,
        trackIndex: Int,
        persist: Boolean = true
    ) {
        val format = group.getTrackFormat(trackIndex)
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
            .build()
        if (persist) {
            val state = AudioTitleState(
                key = audioTrackKey(format.id, format.language, format.label),
                label = format.label ?: format.language,
                lang = format.language,
                episode = currentData
            )
            AudioPrefs.saveTitleState(context, watchKeyValue, state)
            savedAudioState = state
        }
    }

    // Re-assert the remembered audio track whenever the track list is rebuilt.
    // Match by the stored key, then label, then language: a source switch builds
    // new groups and provider keys are not stable, so the key alone is not enough.
    LaunchedEffect(trackInfo, watchKeyValue) {
        if (audioGroups.isEmpty()) return@LaunchedEffect
        val saved = savedAudioState ?: return@LaunchedEffect
        val wantKey = saved.key
        val wantLabel = saved.label
        val wantLang = saved.lang
        if (wantKey == null && wantLabel == null && wantLang == null) return@LaunchedEffect
        var group: Tracks.Group? = null
        var index = -1
        fun scan(pred: (Format) -> Boolean) {
            if (group != null) return
            for (g in audioGroups) {
                for (i in 0 until g.length) {
                    if (pred(g.getTrackFormat(i))) {
                        group = g
                        index = i
                        return
                    }
                }
            }
        }
        if (wantKey != null) {
            scan { audioTrackKey(it.id, it.language, it.label) == wantKey }
        }
        if (group == null && wantLabel != null) {
            scan {
                (it.label ?: it.language)?.trim().equals(wantLabel.trim(), ignoreCase = true) == true
            }
        }
        if (group == null && wantLang != null) scan { it.language?.equals(wantLang, true) == true }
        val found = group ?: return@LaunchedEffect
        val i = index
        // Already active: leave it, so the user's own change is not fought.
        if (found.isSelected && found.isTrackSelected(i)) return@LaunchedEffect
        selectAudio(found, i, persist = false)
    }

    // Restore the subtitle the user picked for this title last time, so Continue
    // watching (and any re-open) resumes with the same track instead of asking
    // again. The re-assert effect above applies it as soon as the track list
    // exists, so this does not wait for the tracks to load.
    LaunchedEffect(watchKeyValue) {
        val saved = savedSubtitleState ?: return@LaunchedEffect
        if (subtitlesOff || selectedSubtitleKey != null) return@LaunchedEffect
        when {
            saved.off -> disableSubtitles(persist = false)
            // Only restore a chosen track/file for the same episode it was saved
            // for. Otherwise opening another episode of the series re-selected the
            // previous episode's side-loaded file, which then matched no track and
            // showed nothing. The init path already filters files this way.
            saved.key != null && saved.episode == currentData -> {
                if (SubtitleFiles.isUsableRef(context, saved.key)) {
                    chooseSubtitle(saved.key, saved.label.orEmpty(), saved.lang, persist = false)
                } else {
                    // The remembered file is gone or unreadable (for example a
                    // download that failed). Drop the reference so it is not
                    // re-attached on every resume.
                    AppLog.w("Subtitles", "Not restoring an unusable saved subtitle")
                    SubtitlePrefs.saveTitleState(
                        context,
                        watchKeyValue,
                        saved.copy(key = null, label = null, lang = null)
                    )
                }
            }
        }
    }

    // Auto-select a subtitle matching the device language, once per stream, when
    // enabled and the user has not chosen one. If the stream carries no matching
    // track, fetch one from the enabled providers instead.
    var autoSubtitleAppliedFor by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(trackInfo, prefs.autoSubtitle, selectedSubtitleKey, subtitlesOff) {
        if (!prefs.autoSubtitle || subtitlesOff || selectedSubtitleKey != null) return@LaunchedEffect
        val mediaId = exo.currentMediaItem?.mediaId ?: return@LaunchedEffect
        if (autoSubtitleAppliedFor == mediaId) return@LaunchedEffect
        val wantLang = SettingsPrefs.preferredSubtitleLang(context)
            ?: Locale.getDefault().language
        val base = wantLang.substringBefore('-')
        val match = subtitleEntries.firstOrNull { entry ->
            val lang = entry.lang ?: return@firstOrNull false
            lang.equals(wantLang, true) || lang.startsWith("$base-", true) ||
                lang.substringBefore('-').equals(base, true)
        }
        if (match != null) {
            autoSubtitleAppliedFor = mediaId
            // Not persisted: an auto pick is derived from the device language, so it
            // should follow a language change rather than freeze for this title.
            chooseSubtitle(match.key, match.label, match.lang, persist = false)
            return@LaunchedEffect
        }
        // No embedded track in the wanted language. A download is a network round
        // trip, so it only happens when a provider is configured and enabled.
        if (SubtitleSources.enabled(context).isEmpty()) return@LaunchedEffect
        val isTv = episodeList.isNotEmpty()
        val imdb = catchingCancellation { TmdbMeta.imdbId(title, year, isTv) }.getOrNull()
        val picked = SubtitleSources.autoDownload(
            context,
            SubtitleRequest(
                query = title,
                language = wantLang,
                imdbId = imdb?.removePrefix("tt")?.toIntOrNull(),
                year = if (isTv) null else year,
                season = currentSubSeason,
                episode = currentSubEpisode,
                isTv = isTv,
                releaseHint = releaseHintFromUrl(variant.url)
            )
        ) ?: return@LaunchedEffect
        val file = picked.first
        // The user may have picked a track while the download was in flight.
        if (subtitlesOff || selectedSubtitleKey != null) return@LaunchedEffect
        val url = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            ).toString()
        }.getOrElse { Uri.fromFile(file).toString() }
        AppLog.i("Subtitles", "Auto subtitle (${picked.second.language}) -> ${file.name}")
        val lang = picked.second.language.ifBlank { wantLang }
        autoSubtitleAppliedFor = mediaId
        downloadedSubs = downloadedSubs + subtitleFile(lang, url)
        // Persist the downloaded track so reopening the title reuses the file instead
        // of searching and downloading again; the saved entry is dropped if the file
        // is pruned later.
        chooseSubtitle(url, lang, lang)
    }

    // Distinct video heights exposed by the stream (adaptive manifests expose many).
    val videoHeights = remember(trackInfo) {
        trackInfo?.groups
            ?.filter { it.type == C.TRACK_TYPE_VIDEO }
            ?.flatMap { group -> (0 until group.length).map { group.getTrackFormat(it).height } }
            ?.filter { it > 0 }
            ?.distinct()
            ?.sortedDescending()
            ?: emptyList()
    }

    fun applyMaxHeight(height: Int) {
        maxHeight = height
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, if (height > 0) height else Int.MAX_VALUE)
            .build()
        sheets.showQualitySheet = false
        resumeAfterSheetIfNeeded()
    }

    // Apply the preferred default quality once per stream, as soon as qualities are
    // known. episodeIdx is a key because a new episode resets maxHeight to Auto and
    // the height list can compare equal, which used to skip the reapply.
    LaunchedEffect(videoHeights, prefs.defaultQuality, episodeIdx) {
        if (!appliedDefaultQuality && prefs.defaultQuality > 0 && videoHeights.isNotEmpty()) {
            appliedDefaultQuality = true
            val target = videoHeights.firstOrNull { it <= prefs.defaultQuality } ?: videoHeights.last()
            maxHeight = target
            exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
                .setMaxVideoSize(Int.MAX_VALUE, target)
                .build()
        }
    }

    // Auto-hide the controls while playing (0 = never; keep open while syncing).
    // Keyed on controlsEpoch (bumped whenever the controls are shown) instead of
    // controlsVisible, so the screen body does not subscribe to the visibility
    // flag; reading it inside the block is not a composition read.
    LaunchedEffect(
        controlsEpoch, isPlaying, playbackError, prefs.controlsTimeoutSec,
        sheets.showSyncSheet, sheets.showEpisodeSheet, sheets.showSettingsSheet, sheets.showSmoothSheet,
        sheets.showLayoutEditor, seekPreviewMs
    ) {
        if (controlsVisible && isPlaying && playbackError == null && prefs.controlsTimeoutSec > 0 &&
            seekPreviewMs == null &&
            !sheets.showSyncSheet && !sheets.showEpisodeSheet && !sheets.showSettingsSheet &&
            !sheets.showSmoothSheet && !sheets.showLayoutEditor
        ) {
            delay(prefs.controlsTimeoutSec * 1000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFlash) {
        if (seekFlash != null) {
            delay(900)
            seekFlash = null
        }
    }

    fun seekBy(deltaMs: Long) {
        val raw = exo.currentPosition + deltaMs
        // Same trap as the double tap: TIME_UNSET must not bound the target.
        val target = if (exo.duration > 0) raw.coerceIn(0, exo.duration) else raw.coerceAtLeast(0)
        exo.seekTo(target)
        val secs = (abs(deltaMs) / 1000).coerceAtLeast(1)
        seekFlash = if (deltaMs < 0) "−${secs}s" else "+${secs}s"
    }

    LaunchedEffect(exo) {
        while (true) {
            delay(5_000)
            persistProgress()
        }
    }

    // Sleep timer: pause when the countdown reaches zero, or when the episode
    // ends in "until the end" mode. Keyed on sleepEpoch rather than
    // sleepRemainingMs so the per-second tick updates only the chip, not the
    // whole player. The chip reads this state from the More sheet.
    LaunchedEffect(exo, sleepEpoch, sleepEndOfEpisode) {
        if (sleepEndOfEpisode) return@LaunchedEffect
        var remaining = sleepRemainingMs
        if (remaining <= 0L) return@LaunchedEffect
        while (remaining > 0L) {
            delay(1_000)
            remaining = (remaining - 1_000).coerceAtLeast(0L)
            sleepRemainingMs = remaining
        }
        pauseWithFade()
    }

    DisposableEffect(exo) {
        onDispose {
            // Count a session only when the user actually watched for a while,
            // not when a source failed to open or they immediately backed out.
            if (exo.currentPosition >= SUPPORT_SESSION_MIN_MS) {
                SupportPromptPrefs.recordPlaybackSession(context)
            }
            persistProgressNow()
            scrobbler.stopAsync()
            // Release the interpolation engine before the player it is attached to.
            smoothMotion?.release()
            VideoPreview.release()
            exo.release()
        }
    }

    // With the interpolation effect installed the player reports 0x0 for the
    // video size, so a zero size has to be skipped before falling back to the
    // selected track's format. Reading it as `videoSize ?: trackVideoSize` picked
    // the 0x0 value and then dropped it, which left the badge spinning even
    // though the real resolution was known.
    val resolutionLabel = listOfNotNull(videoSize, trackVideoSize)
        .firstOrNull { it.width > 0 && it.height > 0 }
        ?.let { "${it.width}×${it.height}" }

    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    // With the effect installed the player reports no video size, so the frame
    // takes its shape from the engine's own ratio. The library's bind helper
    // needs its facade; the known-aspect keeper underneath it is public.
    LaunchedEffect(smoothMotion, playerView) {
        val motion = smoothMotion ?: return@LaunchedEffect
        if (!motion.effectInstalled) return@LaunchedEffect
        val view = playerView ?: return@LaunchedEffect
        motion.videoAspectRatio.collect { view.keepKnownAspectRatio(it) }
    }
    // Caption position lives in a plain holder so moving it never recomposes the
    // player (see SubtitleLayout).
    val subtitleLayout = remember { SubtitleLayout() }

    // Subtitle appearance is driven by an effect: AndroidView's update block is
    // not reliably re-run for style-only changes, which is why it "did nothing".
    LaunchedEffect(subStyle, playerView, inPip) {
        playerView?.let { applySubtitleStyle(it, subStyle, inPip) }
    }
    // Position and cutout insets are applied without a Compose style rebuild, and
    // the lift is animated, so showing/hiding the controls stays smooth.
    LaunchedEffect(subStyle, playerView, inPip) {
        // The full-size lift would push captions across the whole PiP window.
        subtitleLayout.elevationDp = if (inPip) 4 else subStyle.elevationDp
        playerView?.let { applySubtitleLayout(it, subtitleLayout) }
    }
    // Watch the controls through snapshotFlow rather than reading the flag in
    // composition, so toggling them does not recompose the whole screen body.
    // Controls are hidden in PiP, so captions never raise there.
    LaunchedEffect(playerView, inPip) {
        val view = playerView ?: return@LaunchedEffect
        snapshotFlow { controlsVisible && !inPip }.collect { raised ->
            subtitleLayout.raised = raised
            applySubtitleLayout(view, subtitleLayout)
        }
    }

    // When we draw a side-loaded track ourselves, hide media3's caption view so
    // the two renderers can't overlap.
    LaunchedEffect(hasSideSubtitle, playerView) {
        // Hide media3's caption view as soon as a side-loaded track is chosen,
        // not only after cue parsing, otherwise the file flashes in default
        // styling at offset zero while the overlay loads.
        playerView?.subtitleView?.visibility =
            if (hasSideSubtitle) View.INVISIBLE else View.VISIBLE
    }

    // Back: close an open sheet first, then unlock, reveal the controls, leave.
    // On TV Back hides the controls first and leaves on the next press, which is
    // the standard remote back stack for a fullscreen player.
    PlayerBackHandler(enabled = !inPip) {
        when {
            anySheetOpen -> {
                if (sheets.showLayoutEditor) {
                    persistLayoutEditor()
                }
                sheets.showSubtitleSheet = false
                sheets.showSourceSheet = false
                sheets.showQualitySheet = false
                sheets.showSpeedSheet = false
                sheets.showSyncSheet = false
                sheets.showAudioSheet = false
                sheets.showSubtitleStyleSheet = false
                sheets.showDownloadSheet = false
                sheets.showImportLinkSheet = false
                sheets.showEpisodeSheet = false
                sheets.showBoostSheet = false
                sheets.showSleepSheet = false
                sheets.showSettingsSheet = false
                sheets.showSmoothSheet = false
                sheets.showLayoutEditor = false
                resumeAfterSheetIfNeeded()
            }
            locked -> locked = false
            isTv -> if (controlsVisible) controlsVisible = false else onBack()
            !controlsVisible -> bumpControls()
            else -> onBack()
        }
    }

    // PiP must be available to the OS as well as switched on in the app. TV
    // does not offer picture in picture, so skip the platform checks there.
    val pipPossible = remember(context) {
        !isTv &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            pipAllowedBySystem(context)
    }

    /** PiP window shape, actions and auto-enter, derived from the current video. */
    @RequiresApi(Build.VERSION_CODES.O)
    fun pipParams(autoEnter: Boolean): PictureInPictureParams {
        // The interpolation effect reports a 0x0 video size, so the selected track's
        // format is the fallback, exactly like the resolution badge.
        val size = videoSize?.takeIf { it.width > 0 && it.height > 0 } ?: trackVideoSize
        val ratio = if (size != null && size.width > 0 && size.height > 0) {
            // The system rejects an aspect ratio outside [0.41841, 2.39] with an
            // IllegalArgumentException, which would leave the window unshaped.
            val raw = size.width.toFloat() / size.height.toFloat()
            val clamped = raw.coerceIn(0.41841f, 2.39f)
            Rational((clamped * 100_000f).roundToInt(), 100_000)
        } else {
            Rational(16, 9)
        }
        val builder = PictureInPictureParams.Builder().setAspectRatio(ratio)
        // The window grows out of the video rectangle instead of the whole
        // activity, which is what the system uses for the transition.
        playerView?.let { view ->
            if (view.width > 0 && view.height > 0) {
                val location = IntArray(2)
                view.getLocationOnScreen(location)
                builder.setSourceRectHint(
                    Rect(
                        location[0],
                        location[1],
                        location[0] + view.width,
                        location[1] + view.height
                    )
                )
            }
        }
        // Auto-enter is Android 12+, where a swipe home becomes a PiP gesture.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnter)
            // A smooth transition while the window is resized instead of a jump.
            builder.setSeamlessResizeEnabled(true)
        }
        // Window buttons: play/pause, and next episode when there is one. They are
        // dispatched through PipActionReceiver so the window does not need the UI.
        runCatching {
            val playPauseLabel = if (isPlaying) s.extra.playerPause else s.extra.playerPlay
            val actions = mutableListOf(
                RemoteAction(
                    Icon.createWithResource(
                        context,
                        if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play
                    ),
                    playPauseLabel,
                    playPauseLabel,
                    PendingIntent.getBroadcast(
                        context,
                        1,
                        Intent(context, PipActionReceiver::class.java)
                            .setAction(PipActionReceiver.ACTION_PLAY_PAUSE),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                )
            )
            if (episodeList.size > 1 && episodeIdx < episodeList.size - 1) {
                actions.add(
                    RemoteAction(
                        Icon.createWithResource(context, R.drawable.ic_player_next),
                        s.nextEpisode,
                        s.nextEpisode,
                        PendingIntent.getBroadcast(
                            context,
                            2,
                            Intent(context, PipActionReceiver::class.java)
                                .setAction(PipActionReceiver.ACTION_NEXT),
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )
                    )
                )
            }
            builder.setActions(actions)
        }
        return builder.build()
    }

    fun enterPip() {
        val act = activity ?: return
        if (!pipPossible) return
        // Picture in picture with parameters is Android 8.0+, and that is the only
        // version the menu item is shown on.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching { act.enterPictureInPictureMode(pipParams(autoEnter = false)) }
    }

    // Keep the system's PiP parameters current, so while a video plays a swipe home
    // enters PiP automatically (Android 12+) instead of leaving the app.
    LaunchedEffect(isPlaying, buffering, videoSize, trackVideoSize, playbackError, anySheetOpen) {
        if (isTv) return@LaunchedEffect
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@LaunchedEffect
        val act = activity ?: return@LaunchedEffect
        runCatching {
            act.setPictureInPictureParams(
                pipParams(
                    // A dialog would break the PiP transition, so do not enter while
                    // a picker is open. Buffering counts as active, like CloudStream.
                    autoEnter = pipPossible && prefs.pipEnabled && prefs.autoPip &&
                        (isPlaying || buffering) && playbackError == null && !anySheetOpen
                )
            )
        }
    }

    // The PiP window's buttons act on this player. Cleared on dispose so nothing
    // outlives the screen.
    DisposableEffect(exo, s) {
        PipActions.onPlayPause = {
            runCatching { if (exo.playWhenReady) exo.pause() else exo.play() }
        }
        PipActions.onNext = { runCatching { playNextEpisode() } }
        onDispose { PipActions.clear() }
    }

    // Coming back from the window (the user tapped to expand) should greet them
    // with the controls instead of a bare video.
    var wasInPip by remember { mutableStateOf(inPip) }
    LaunchedEffect(inPip) {
        if (wasInPip && !inPip) bumpControls()
        wasInPip = inPip
    }

    // Leaving the player must turn auto-enter back off. The parameters live on the
    // Activity, so leaving them enabled let a later swipe home from Home enter PiP
    // with nothing playing.
    DisposableEffect(Unit) {
        onDispose {
            if (!isTv && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    activity?.setPictureInPictureParams(pipParams(autoEnter = false))
                }
            }
        }
    }

    fun openInExternalPlayer() {
        runCatching {
            val baseTitle = playingTitle.trim()
            val formattedTitle = buildString {
                append(baseTitle)
                when {
                    currentSubSeason != null && currentSubEpisode != null -> {
                        val tag = "S%02dE%02d".format(currentSubSeason, currentSubEpisode)
                        if (!baseTitle.contains(tag, ignoreCase = true)) {
                            if (isNotEmpty()) append(' ')
                            append(tag)
                        }
                    }
                    currentSubEpisode != null -> {
                        val tag = "E%02d".format(currentSubEpisode)
                        if (!baseTitle.contains(tag, ignoreCase = true)) {
                            if (isNotEmpty()) append(' ')
                            append(tag)
                        }
                    }
                    year != null -> {
                        if (!baseTitle.contains(year.toString())) {
                            if (isNotEmpty()) append(' ')
                            append('(').append(year).append(')')
                        }
                    }
                }
            }.trim()

            val headerMap = decodeHeaders(variant.headers).toMutableMap()
            val ref = variant.referer?.takeIf { it.isNotBlank() }
            if (ref != null && headerMap.keys.none { it.equals("Referer", ignoreCase = true) }) {
                headerMap["Referer"] = ref
            }
            val headersArray = headerMap.entries
                .flatMap { (k, v) -> listOf(k, v) }
                .toTypedArray()

            val posMs = exo.currentPosition.coerceAtLeast(0L)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(variant.url), "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (formattedTitle.isNotEmpty()) {
                    putExtra("title", formattedTitle)
                    putExtra(Intent.EXTRA_TITLE, formattedTitle)
                }
                if (posMs > 0L) {
                    putExtra("position", posMs.toInt())
                }
                if (headersArray.isNotEmpty()) {
                    putExtra("headers", headersArray)
                }
            }
            context.startActivity(Intent.createChooser(intent, s.extra.externalPlayer))
        }
    }

    // Edges that belong to the system, so a drag that starts there must not become
    // a volume, brightness or seek gesture. The player is immersive, so the bars
    // are hidden and these areas are invisible on screen: the top reveals the
    // status bar, the bottom is the home gesture, the sides are back. The
    // transient bar swipe is not reported as an inset, so fall back to the status
    // bar height and the display cutout.
    val systemGestureInsets = WindowInsets.systemGestures
    val mandatoryGestureInsets = WindowInsets.mandatorySystemGestures
    val cutoutInsets = WindowInsets.displayCutout
    val localDensity = LocalDensity.current
    val statusBarHeightPx = remember {
        val res = context.resources
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) runCatching { res.getDimensionPixelSize(id) }.getOrDefault(0) else 0
    }
    val topEdgeGuardPx = remember(localDensity, statusBarHeightPx) {
        maxOf(statusBarHeightPx, with(localDensity) { 32.dp.roundToPx() })
    }
    val sideEdgeGuardPx = remember(localDensity) { with(localDensity) { 16.dp.roundToPx() } }
    val bottomEdgeGuardPx = remember(localDensity) { with(localDensity) { 24.dp.roundToPx() } }

    // TV remote focus lives in two places: the root player node while the
    // controls are hidden, and the play/pause button while the overlay is up.
    val tvRootFocus = remember { FocusRequester() }
    val tvPlayFocus = remember { FocusRequester() }
    LaunchedEffect(isTv, controlsVisible, anySheetOpen, playbackError) {
        if (!isTv || anySheetOpen || playbackError != null) return@LaunchedEffect
        withFrameNanos { }
        val target = if (controlsVisible) tvPlayFocus else tvRootFocus
        runCatching { target.requestFocus() }
    }

    // The chrome is split into small local composables. Each becomes its own
    // method, which keeps PlayerScreen itself under ART's method-size and register
    // limits: as one giant composable it failed verification on some devices
    // (VerifyError on PlayerScreen) even though the dex was valid.
    @Composable
    fun BoxScope.PlayerTopBand(freeform: Boolean = false, ghost: Boolean = false) {
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            PlayerTopBandLayout(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(remember { Brush.verticalGradient(listOf(Color(0xE6000000), Color.Transparent)) })
                    .windowInsetsPadding(rememberSymmetricSafeDrawing())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                left = {
                    if (!freeform) {
                        if (ghost) {
                            Spacer(Modifier.size(42.dp))
                        } else {
                            Box(Modifier.controlMeasureModifier(PlayerControlSlot.BACK)) {
                                CircleButton(R.drawable.ic_player_back, contentDescription = s.back) { onBack() }
                            }
                        }
                    } else {
                        // Freeform buttons are drawn by the custom layer; reserve
                        // the real back-button slot so the anchored title keeps the
                        // default row height and centring. The layout gap adds the
                        // 12 dp that used to sit beside the button.
                        Spacer(
                            Modifier.size(
                                width = if (prefs.showPlayerTitle) 42.dp else 0.dp,
                                height = 42.dp
                            )
                        )
                    }
                },
                title = {
                    if (prefs.showPlayerTitle) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FitTitle(
                                text = headerTitle,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                minFontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            if (headerSource != null) {
                                Text(
                                    text = headerSource,
                                    color = CloudMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                },
                right = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!freeform && prefs.showPlayerResolution) {
                            val label = resolutionLabel
                            when {
                                label != null -> {
                                    Box(
                                        Modifier
                                            .controlMeasureModifier(PlayerControlSlot.RESOLUTION)
                                            .alpha(if (ghost) 0f else 1f)
                                    ) {
                                        InfoPill(label)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }
                                // Only genuinely unknown before the track list arrives;
                                // after that a missing size must not spin forever.
                                trackInfo == null && playbackError == null -> {
                                    Box(
                                        Modifier
                                            .controlMeasureModifier(PlayerControlSlot.RESOLUTION)
                                            .alpha(if (ghost) 0f else 1f)
                                    ) {
                                        InfoPillLoading()
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }
                            }
                        }
                        if (!freeform) {
                            if (prefs.showPlayerLock) {
                                if (ghost) {
                                    Spacer(Modifier.size(40.dp))
                                } else {
                                    Box(Modifier.controlMeasureModifier(PlayerControlSlot.LOCK)) {
                                        CircleButton(R.drawable.ic_player_lock, size = 40, contentDescription = s.extra.lock) {
                                            locked = true
                                            controlsVisible = false
                                            lockHintEpoch++
                                        }
                                    }
                                }
                            }
                            if (prefs.showPlayerSettings) {
                                Spacer(Modifier.width(10.dp))
                                if (ghost) {
                                    Spacer(Modifier.size(40.dp))
                                } else {
                                    Box(Modifier.controlMeasureModifier(PlayerControlSlot.SETTINGS)) {
                                        CircleButton(
                                            R.drawable.ic_player_settings,
                                            size = 40,
                                            contentDescription = s.extra2.playbackSettings
                                        ) {
                                            pauseForSheet()
                                            sheets.showSettingsSheet = true
                                            bumpControls()
                                        }
                                    }
                                }
                            }
                        } else {
                            // The resolution badge is a movable freeform control now. Keep
                            // its default slot reserved so the anchored title does not jump
                            // under it until the user moves or hides it.
                            val resolutionAction = controlAssignments[PlayerControlSlot.RESOLUTION]
                                ?: PlayerControlAction.RESOLUTION
                            val resolutionShown = prefs.showPlayerResolution &&
                                resolutionAction == PlayerControlAction.RESOLUTION &&
                                PlayerControlSlot.RESOLUTION !in hiddenSlots
                            if (resolutionShown) {
                                val measured = if (resolutionWidthPx > 0) {
                                    with(localDensity) { resolutionWidthPx.toDp() }
                                } else {
                                    64.dp
                                }
                                val scale = layoutOverrides[PlayerControlSlot.RESOLUTION.key]?.scale ?: 1f
                                Spacer(Modifier.size(width = measured * scale + 10.dp, height = 0.dp))
                            }
                            // Reserve the right slots used by the default lock and gear
                            // buttons so the top row keeps the default title width and
                            // vertical centring in freeform mode.
                            if (prefs.showPlayerLock) Spacer(Modifier.size(width = 40.dp, height = 40.dp))
                            if (prefs.showPlayerSettings) Spacer(Modifier.size(width = 50.dp, height = 40.dp))
                        }
                    }
                }
            )
        }
    }

    @Composable
    fun BoxScope.PlayerBottomBand(freeform: Boolean = false, ghost: Boolean = false) {
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(remember { Brush.verticalGradient(listOf(Color.Transparent, Color(0xF2000000))) })
                    .windowInsetsPadding(rememberSymmetricSafeDrawing())
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp)
            ) {
                if (prefs.showPlayerProgress) {
                    PlayerProgressRow(
                        exo = exo,
                        onScrub = { seekPreviewMs = it },
                        onSeek = {
                            exo.seekTo(it)
                            controlsEpoch++
                        }
                    )
                }
                if (freeform && prefs.showPlayerChips) {
                    // The default band puts the action chips below the seek bar.
                    // Reserve the exact measured strip in freeform mode so the seek
                    // bar stays at the same height as the default HUD.
                    val fallback = if (prefs.playerIconsOnly ||
                        (smoothMotion != null && prefs.showSmoothChip)
                    ) {
                        44.dp
                    } else {
                        40.dp
                    }
                    val measured = if (defaultChipRowHeightPx > 0) {
                        with(localDensity) { defaultChipRowHeightPx.toDp() }
                    } else {
                        fallback
                    }
                    Spacer(Modifier.height(measured + 10.dp))
                }
                if (prefs.showPlayerChips && !freeform) {
                    Spacer(Modifier.height(10.dp))
                    // One centred, scrollable action bar, like ExoPlayer's bottom
                    // bar and MX Player's option row. The direct buttons are the
                    // frequent ones; everything else lives in the settings gear.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .onSizeChanged { defaultChipRowHeightPx = it.height }
                                .alpha(if (ghost) 0f else 1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (smoothMotion != null && prefs.showSmoothChip) {
                                Box(Modifier.controlMeasureModifier(PlayerControlSlot.SMOOTH)) {
                                    SmoothMotionChip(smoothMotion) {
                                        pauseForSheet()
                                        sheets.showSmoothSheet = true
                                        bumpControls()
                                    }
                                }
                            }
                            Box(Modifier.controlMeasureModifier(PlayerControlSlot.SUBTITLES)) {
                                OptionChip(
                                    icon = R.drawable.ic_player_cc,
                                    label = if (prefs.playerIconsOnly) null else "CC",
                                    active = activeSubtitle != null,
                                    contentDescription = s.subtitles
                                ) {
                                    pauseForSheet()
                                    sheets.showSubtitleSheet = true
                                    bumpControls()
                                }
                            }
                            if (audioEntries.size > 1) {
                                Box(Modifier.controlMeasureModifier(PlayerControlSlot.AUDIO)) {
                                    OptionChip(
                                        icon = R.drawable.ic_player_audio,
                                        label = if (prefs.playerIconsOnly) null else s.audio,
                                        active = false,
                                        contentDescription = s.audio
                                    ) {
                                        pauseForSheet()
                                        sheets.showAudioSheet = true
                                        bumpControls()
                                    }
                                }
                            }
                            Box(Modifier.controlMeasureModifier(PlayerControlSlot.SPEED)) {
                                OptionChip(
                                    icon = R.drawable.ic_player_speed,
                                    label = if (prefs.playerIconsOnly) null else speedLabel(SPEEDS[speedIndex]),
                                    active = SPEEDS[speedIndex] != 1.0f,
                                    contentDescription = s.speed
                                ) {
                                    pauseForSheet()
                                    sheets.showSpeedSheet = true
                                    bumpControls()
                                }
                            }
                            Box(Modifier.controlMeasureModifier(PlayerControlSlot.ASPECT)) {
                                OptionChip(
                                    icon = R.drawable.ic_player_aspect,
                                    label = if (prefs.playerIconsOnly) null else aspectLabels[aspectIndex],
                                    active = aspectIndex != 0,
                                    contentDescription = s.extra2.aspectLabel
                                ) {
                                    aspectIndex = (aspectIndex + 1) % ASPECT_MODES.size
                                    bumpControls()
                                }
                            }
                            if (videoHeights.size > 1) {
                                Box(Modifier.controlMeasureModifier(PlayerControlSlot.QUALITY)) {
                                    OptionChip(
                                        icon = R.drawable.ic_player_quality,
                                        label = if (prefs.playerIconsOnly) {
                                            null
                                        } else if (maxHeight > 0) {
                                            "${maxHeight}p"
                                        } else {
                                            s.auto
                                        },
                                        active = maxHeight > 0,
                                        contentDescription = s.quality
                                    ) {
                                        pauseForSheet()
                                        sheets.showQualitySheet = true
                                        bumpControls()
                                    }
                                }
                            }
                            if (apiName != null && !currentData.isNullOrBlank()) {
                                Box(Modifier.controlMeasureModifier(PlayerControlSlot.SOURCE)) {
                                    OptionChip(
                                        icon = R.drawable.ic_player_sources,
                                        label = if (prefs.playerIconsOnly) null else s.source,
                                        active = false,
                                        contentDescription = s.source
                                    ) {
                                        pauseForSheet()
                                        loadSources(reload = false)
                                        sheets.showSourceSheet = true
                                        bumpControls()
                                    }
                                }
                            }
                            if (hasNextEpisode) {
                                Box(Modifier.controlMeasureModifier(PlayerControlSlot.NEXT)) {
                                    OptionChip(
                                        icon = R.drawable.ic_player_next,
                                        label = if (prefs.playerIconsOnly) null else s.nextEpisode,
                                        active = false,
                                        contentDescription = s.nextEpisode
                                    ) {
                                        playNextEpisode()
                                        bumpControls()
                                    }
                                }
                            }
                            if (episodeList.isNotEmpty()) {
                                Box(Modifier.controlMeasureModifier(PlayerControlSlot.EPISODES)) {
                                    OptionChip(
                                        icon = R.drawable.ic_player_episodes,
                                        label = if (prefs.playerIconsOnly) null else s.episodes,
                                        active = sheets.showEpisodeSheet,
                                        contentDescription = s.episodes
                                    ) {
                                        pauseForSheet()
                                        sheets.showEpisodeSheet = true
                                        bumpControls()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun performControlAction(action: PlayerControlAction) {
        when (action) {
            PlayerControlAction.BACK -> onBack()
            PlayerControlAction.LOCK -> {
                locked = true
                controlsVisible = false
                lockHintEpoch++
            }
            PlayerControlAction.SETTINGS -> {
                pauseForSheet()
                sheets.showSettingsSheet = true
                bumpControls()
            }
            PlayerControlAction.REWIND -> {
                seekBy(-prefs.doubleTapMs.toLong())
                controlsEpoch++
            }
            PlayerControlAction.PLAY -> {
                if (exo.playWhenReady) exo.pause() else exo.play()
                bumpControls()
            }
            PlayerControlAction.FORWARD -> {
                seekBy(prefs.doubleTapMs.toLong())
                controlsEpoch++
            }
            PlayerControlAction.SMOOTH -> {
                pauseForSheet()
                sheets.showSmoothSheet = true
                bumpControls()
            }
            PlayerControlAction.SUBTITLES -> {
                pauseForSheet()
                sheets.showSubtitleSheet = true
                bumpControls()
            }
            PlayerControlAction.AUDIO -> {
                pauseForSheet()
                sheets.showAudioSheet = true
                bumpControls()
            }
            PlayerControlAction.SPEED -> {
                pauseForSheet()
                sheets.showSpeedSheet = true
                bumpControls()
            }
            PlayerControlAction.ASPECT -> {
                aspectIndex = (aspectIndex + 1) % ASPECT_MODES.size
                bumpControls()
            }
            PlayerControlAction.QUALITY -> {
                pauseForSheet()
                sheets.showQualitySheet = true
                bumpControls()
            }
            PlayerControlAction.SOURCE -> {
                pauseForSheet()
                loadSources(reload = false)
                sheets.showSourceSheet = true
                bumpControls()
            }
            PlayerControlAction.NEXT -> {
                playNextEpisode()
                bumpControls()
            }
            PlayerControlAction.EPISODES -> {
                pauseForSheet()
                sheets.showEpisodeSheet = true
                bumpControls()
            }
            PlayerControlAction.SUBTITLE_STYLE -> {
                pauseForSheet()
                sheets.showSubtitleStyleSheet = true
                bumpControls()
            }
            PlayerControlAction.SYNC -> {
                if (selectedSideSubtitleUrl != null) {
                    pauseForSheet()
                    syncEditMs = subOffset
                    syncPosition = exo.currentPosition.coerceAtLeast(0L)
                    sheets.showSyncSheet = true
                    bumpControls()
                }
            }
            PlayerControlAction.VOLUME -> {
                pauseForSheet()
                sheets.showBoostSheet = true
                bumpControls()
            }
            PlayerControlAction.DOWNLOAD -> {
                when (downloadState) {
                    Download.STATE_COMPLETED,
                    Download.STATE_QUEUED,
                    Download.STATE_DOWNLOADING -> confirmRemoveDownload = true
                    else -> {
                        OfflineStore.enqueue(
                            context,
                            variant.url,
                            OfflineStore.mimeForType(variant.type),
                            title
                        )
                        downloadState = Download.STATE_QUEUED
                        bumpControls()
                    }
                }
            }
            PlayerControlAction.SLEEP -> {
                pauseForSheet()
                sheets.showSleepSheet = true
                bumpControls()
            }
            PlayerControlAction.PIP -> enterPip()
            PlayerControlAction.EXTERNAL -> {
                runCatching { exo.pause() }
                resumeAfterSheet = false
                sheetPauseHeld = false
                openInExternalPlayer()
            }
            PlayerControlAction.RESOLUTION -> Unit
        }
    }

    fun actionAvailable(action: PlayerControlAction): Boolean = when (action) {
        PlayerControlAction.BACK,
        PlayerControlAction.REWIND,
        PlayerControlAction.PLAY,
        PlayerControlAction.FORWARD,
        PlayerControlAction.SUBTITLE_STYLE,
        PlayerControlAction.VOLUME,
        PlayerControlAction.DOWNLOAD,
        PlayerControlAction.SLEEP,
        PlayerControlAction.EXTERNAL -> true
        PlayerControlAction.LOCK -> prefs.showPlayerLock
        PlayerControlAction.SETTINGS -> prefs.showPlayerSettings
        PlayerControlAction.SMOOTH -> prefs.showPlayerChips && smoothMotion != null && prefs.showSmoothChip
        PlayerControlAction.SUBTITLES -> prefs.showPlayerChips
        PlayerControlAction.AUDIO -> prefs.showPlayerChips && audioEntries.size > 1
        PlayerControlAction.SPEED -> prefs.showPlayerChips
        PlayerControlAction.ASPECT -> prefs.showPlayerChips
        PlayerControlAction.QUALITY -> prefs.showPlayerChips && videoHeights.size > 1
        PlayerControlAction.SOURCE ->
            prefs.showPlayerChips && apiName != null && !currentData.isNullOrBlank()
        PlayerControlAction.NEXT -> prefs.showPlayerChips && hasNextEpisode
        PlayerControlAction.EPISODES -> prefs.showPlayerChips && episodeList.isNotEmpty()
        PlayerControlAction.SYNC -> selectedSideSubtitleUrl != null
        PlayerControlAction.PIP -> pipPossible && prefs.pipEnabled && playbackError == null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        PlayerControlAction.RESOLUTION -> prefs.showPlayerResolution
    }

    fun playerControlSpecs(forEditor: Boolean = false): List<PlayerControlSpec> {
        val labelOverrides = buildMap<PlayerControlAction, String> {
            put(PlayerControlAction.SPEED, speedLabel(SPEEDS[speedIndex]))
            put(PlayerControlAction.ASPECT, aspectLabels[aspectIndex])
            put(
                PlayerControlAction.QUALITY,
                if (maxHeight > 0) "${maxHeight}p" else s.auto
            )
            put(
                PlayerControlAction.DOWNLOAD,
                when (downloadState) {
                    Download.STATE_COMPLETED -> s.extra.downloaded
                    Download.STATE_QUEUED, Download.STATE_DOWNLOADING ->
                        s.extra.downloading(downloadPercent)
                    else -> s.extra.download
                }
            )
            put(
                PlayerControlAction.SLEEP,
                when {
                    sleepEndOfEpisode -> s.extra.sleepTimerEnd
                    sleepRemainingMs > 0 -> sleepLabel(s.extra, sleepRemainingMs)
                    else -> s.extra.sleepTimer
                }
            )
            put(PlayerControlAction.RESOLUTION, resolutionLabel ?: s.auto)
        }
        val activeActions = buildSet<PlayerControlAction> {
            if (activeSubtitle != null) add(PlayerControlAction.SUBTITLES)
            if (SPEEDS[speedIndex] != 1.0f) add(PlayerControlAction.SPEED)
            if (aspectIndex != 0) add(PlayerControlAction.ASPECT)
            if (maxHeight > 0) add(PlayerControlAction.QUALITY)
            if (sheets.showEpisodeSheet) add(PlayerControlAction.EPISODES)
            if (downloadState == Download.STATE_COMPLETED ||
                downloadState == Download.STATE_QUEUED ||
                downloadState == Download.STATE_DOWNLOADING
            ) {
                add(PlayerControlAction.DOWNLOAD)
            }
            if (sleepEndOfEpisode || sleepRemainingMs > 0) add(PlayerControlAction.SLEEP)
        }
        return PlayerControlSlot.values().mapNotNull { slot ->
            val action = controlAssignments[slot] ?: defaultAssignments.getValue(slot)
            val hidden = slot in hiddenSlots
            if (forEditor) {
                if (!actionAvailable(action) && !hidden) return@mapNotNull null
            } else if (hidden || !actionAvailable(action)) {
                return@mapNotNull null
            }
            playerControlSpec(
                slot = slot,
                action = action,
                s = s,
                iconsOnly = prefs.playerIconsOnly,
                hidden = hidden,
                labelOverrides = labelOverrides,
                activeActions = activeActions,
                onClick = { clicked -> performControlAction(clicked) }
            )
        }
    }

    @Composable
    fun BoxScope.PlayerCustomControls(specs: List<PlayerControlSpec>) {
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerControlCanvas(
                items = specs,
                placements = layoutOverrides,
                showProgress = prefs.showPlayerProgress,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(rememberSymmetricSafeDrawing())
            ) { spec ->
                if (spec.pillText != null) {
                    InfoPill(spec.pillText)
                } else when (spec.action) {
                    PlayerControlAction.PLAY -> PlayPauseButton(
                        isPlaying = isPlaying,
                        buffering = buffering
                    ) {
                        performControlAction(PlayerControlAction.PLAY)
                    }
                    PlayerControlAction.REWIND -> SeekHoldButton(
                        icon = R.drawable.ic_player_replay,
                        contentDescription = s.extra.rewind,
                        direction = -1,
                        stepMs = prefs.doubleTapMs.toLong()
                    ) {
                        seekBy(it)
                        controlsEpoch++
                    }
                    PlayerControlAction.FORWARD -> SeekHoldButton(
                        icon = R.drawable.ic_player_forward,
                        contentDescription = s.extra.forward,
                        direction = 1,
                        stepMs = prefs.doubleTapMs.toLong()
                    ) {
                        seekBy(it)
                        controlsEpoch++
                    }
                    PlayerControlAction.SMOOTH -> smoothMotion?.let { motion ->
                        SmoothMotionChip(motion) { spec.onClick() }
                    }
                    else -> if (spec.circle) {
                        CircleButton(
                            icon = spec.icon,
                            size = spec.sizeDp,
                            contentDescription = spec.contentDescription,
                            onClick = spec.onClick
                        )
                    } else {
                        OptionChip(
                            icon = spec.icon,
                            label = spec.label,
                            active = spec.active,
                            contentDescription = spec.contentDescription,
                            onClick = spec.onClick
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun BoxScope.PlayerNotices() {
        // Transient notices share one top-centre column, so resume and auto-next
        // can never land on top of each other. They drop below the telemetry
        // readout when it is on, and the clearance follows the window height so
        // short landscape screens keep more of the video clear.
        val statsSpace = showStatsOverlay && smoothMotion != null
        val noticeTop = if (statsSpace) {
            (playerWindow.height * 0.28f).coerceIn(96.dp, 120.dp)
        } else {
            (playerWindow.height * 0.16f).coerceIn(56.dp, 72.dp)
        }
        val noticePad = if (playerWindow.isCompactLandscape) 12.dp else 16.dp
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
                .padding(
                    top = noticeTop,
                    start = noticePad,
                    end = noticePad
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Resume status: playback already resumed from here, so the text just
            // states that and the only action is to restart. Phrasing it as a
            // statement avoids it reading like a second button next to "Start over".
            AnimatedVisibility(
                visible = resumeCardPosition != null,
                enter = fadeIn(Motion.fade(Motion.Standard)),
                exit = fadeOut(Motion.fade(Motion.Exit))
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE6000000))
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.extra.resumeFrom(formatTime(resumeCardPosition ?: 0L)),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(10.dp))
                    Pressable(onClick = {
                        runCatching { exo.seekTo(0) }
                        resumeCardPosition = null
                        bumpControls()
                    }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x33FFFFFF))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = s.extra.startOver,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Auto-next: countdown to the next episode, with a manual trigger.
            AnimatedVisibility(
                visible = nextCountdown != null,
                enter = fadeIn(Motion.fade(Motion.Standard)),
                exit = fadeOut(Motion.fade(Motion.Exit))
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE6000000))
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.extra.nextIn(nextCountdown ?: 0),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(10.dp))
                    Pressable(onClick = {
                        nextCountdown = null
                        playNextEpisode()
                    }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x33FFFFFF))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = s.watch,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Pressable(onClick = {
                        autoNextCancelled = true
                        nextCountdown = null
                    }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x33FFFFFF))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = s.cancel,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun BoxScope.SkipOverlay() {
        var pos by remember { mutableLongStateOf(0L) }
        LaunchedEffect(exo) {
            while (true) {
                pos = exo.currentPosition.coerceAtLeast(0L)
                delay(300)
            }
        }
        val duration = exo.duration
        val stamp = skipStamps.firstOrNull { pos >= it.startMs && pos < it.endMs }
        // CloudStream shows "Next episode" when the stamp ends within 20 seconds of
        // the video and there is an episode after this one.
        val toNextEpisode = stamp != null && hasNextEpisode && duration > 0 &&
            duration - stamp.endMs < NEXT_EPISODE_TAIL_MS
        val fallbackActive = stamp == null && prefs.skipIntroSeconds > 0 &&
            pos in 1L..(prefs.skipIntroSeconds * 1000L)
        val baseLabel = when {
            toNextEpisode -> s.nextEpisode
            stamp != null -> when (stamp.kind) {
                SkipStamps.Kind.Intro -> s.skipIntroButton
                SkipStamps.Kind.Recap -> s.extra.skipRecapButton
                SkipStamps.Kind.Credits -> s.extra.skipCreditsButton
                SkipStamps.Kind.Preview -> s.extra.skipPreviewButton
            }
            fallbackActive -> s.skipIntroButton
            else -> null
        }

        fun skipNow() {
            if (toNextEpisode) {
                playNextEpisode()
            } else if (stamp != null) {
                val end = stamp.endMs.coerceAtMost(duration.coerceAtLeast(0L))
                exo.seekTo(if (end > 0) end else stamp.endMs)
            } else {
                val end = duration.coerceAtLeast(0L)
                exo.seekTo((prefs.skipIntroSeconds * 1000L).coerceIn(0L, end))
            }
            bumpControls()
        }

        // Auto-skip runs a short countdown once per segment, and cancels if the
        // user pauses. CloudStream's "auto skip intro/outro".
        var countdown by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(stamp, toNextEpisode, prefs.autoSkipEnabled, prefs.autoSkipCountdownSec, isPlaying) {
            countdown = null
            if (!prefs.autoSkipEnabled || stamp == null || !isPlaying) return@LaunchedEffect
            for (i in prefs.autoSkipCountdownSec downTo 1) {
                countdown = i
                delay(1_000)
            }
            countdown = null
            skipNow()
        }

        val label = baseLabel?.let { if (countdown != null) "$it (${countdown})" else it }
        var lastLabel by remember { mutableStateOf("") }
        SideEffect { if (label != null) lastLabel = label }

        // CloudStream hides the button a few seconds after it appears so it does
        // not sit on screen through a long intro. It comes back on the next segment.
        var hiddenFor by remember { mutableStateOf<SkipStamps.Stamp?>(null) }
        LaunchedEffect(stamp, prefs.autoSkipEnabled, isPlaying) {
            if (stamp == null || !isPlaying || prefs.autoSkipEnabled) return@LaunchedEffect
            delay(6_000)
            hiddenFor = stamp
        }
        LaunchedEffect(stamp) { if (stamp == null) hiddenFor = null }

        val skipBottom = (playerWindow.height * 0.33f).coerceIn(104.dp, 132.dp)
        AnimatedVisibility(
            visible = label != null && !locked && (stamp == null || hiddenFor != stamp),
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
                .padding(end = 18.dp, bottom = skipBottom)
        ) {
            OptionChip(
                icon = R.drawable.ic_player_skip_intro,
                label = lastLabel.ifBlank { baseLabel.orEmpty() },
                active = true
            ) { skipNow() }
        }
    }

    @Composable
    fun BoxScope.PlayerLockHint() {
        // Lock indicator: only for a moment while locked; tap to unlock.
        AnimatedVisibility(
            visible = locked && lockHintVisible,
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
                .padding(16.dp)
        ) {
            Pressable(onClick = { locked = false }) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99000000))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_player_lock_open),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.unlock,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    @Composable
    fun BoxScope.PlayerTransport() {
        // Center transport controls (hidden while the sync panel is open).
        AnimatedVisibility(
            visible = controlsVisible && !locked && !sheets.showSyncSheet,
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.controlMeasureModifier(PlayerControlSlot.REWIND)) {
                    SeekHoldButton(
                        icon = R.drawable.ic_player_replay,
                        contentDescription = s.extra.rewind,
                        direction = -1,
                        stepMs = prefs.doubleTapMs.toLong()
                    ) { seekBy(it); controlsEpoch++ }
                }
                Box(Modifier.controlMeasureModifier(PlayerControlSlot.PLAY)) {
                    PlayPauseButton(isPlaying = isPlaying, buffering = buffering) {
                        if (exo.playWhenReady) exo.pause() else exo.play()
                        bumpControls()
                    }
                }
                Box(Modifier.controlMeasureModifier(PlayerControlSlot.FORWARD)) {
                    SeekHoldButton(
                        icon = R.drawable.ic_player_forward,
                        contentDescription = s.extra.forward,
                        direction = 1,
                        stepMs = prefs.doubleTapMs.toLong()
                    ) { seekBy(it); controlsEpoch++ }
                }
            }
        }
    }

    // The chrome is one local composable so the giant PlayerScreen method does
    // not inline another layout tree and its temporary registers. With the whole
    // overlay inline, D8 reused the BoxScope register for an int and
    // Modifier.align crashed with a null receiver.
    @Composable
    fun BoxScope.PlayerChrome() {
        val customLayout = layoutOverrides.isNotEmpty() ||
            controlAssignments != defaultAssignments ||
            hiddenSlots.isNotEmpty()
        if (!isTv) {
            // Invisible safe-area probe used to normalize measured default controls.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .windowInsetsPadding(rememberSymmetricSafeDrawing())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { safeBounds = it.boundsInRoot() }
                )
            }
            GestureHudLayer(
                speedBoost = { speedBoost },
                brightness = { hudBrightness },
                volume = { hudVolume },
                zoom = { hudZoom }
            )

            // Seek preview while dragging (its own scope, so it redraws per drag
            // frame without recomposing the rest of the overlay).
            SeekPreviewLayer(
                previewMs = { seekPreviewMs },
                player = exo,
                url = variant.url,
                headers = previewHeaders,
                enabled = SettingsPrefs.previewSeekBar(context),
                controlsVisible = controlsVisible
            )
        }

        // Seek feedback pill (±10s), centered just above the transport so it
        // shares the transient slot with the gesture HUD and the scrub preview.
        AnimatedVisibility(
            visible = seekFlash != null,
            enter = fadeIn(Motion.fade(Motion.Standard)),
            exit = fadeOut(Motion.fade(Motion.Exit)),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-104).dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = seekFlash ?: "",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        AnimatedVisibility(
            visible = showGestureHints,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            enter = Motion.popupEnter(),
            exit = Motion.popupExit()
        ) {
            PlayerGestureHints(
                onDismiss = {
                    showGestureHints = false
                    SettingsPrefs.setGestureHintsSeen(context, true)
                }
            )
        }

        PlayerNotices()

        // An error is its own layer. The normal chrome is hidden while one is up,
        // so the Retry and Try-another-source buttons can neither be covered nor
        // have their taps stolen by the play/pause button that shares their spot.
        if (playbackError == null) {
            // The skip chip is its own layer, outside the controls, so it stays
            // reachable while the chrome is hidden, the way CloudStream shows it.
            if (!sheets.showLayoutEditor) {
                SkipOverlay()
            }

            if (!isTv) {
                if (sheets.showLayoutEditor) {
                    // Keep the real anchored player chrome visible behind the editor
                    // so title, resolution and the seek bar stay exactly in place.
                    if (!customLayout) {
                        if (prefs.showPlayerTitle || prefs.showPlayerResolution) {
                            PlayerTopBand(ghost = true)
                        }
                        PlayerBottomBand(ghost = true)
                    } else {
                        if (prefs.showPlayerTitle || prefs.showPlayerResolution) {
                            PlayerTopBand(freeform = true)
                        }
                        PlayerBottomBand(freeform = true)
                    }
                    val availableActions = PlayerControlAction.values()
                        .filter { actionAvailable(it) }
                        .toSet()
                    PlayerLayoutEditorOverlay(
                        specs = playerControlSpecs(forEditor = true),
                        placements = layoutOverrides,
                        showProgress = prefs.showPlayerProgress,
                        baseline = editorBaseline,
                        availableActions = availableActions,
                        onPlacementChange = { id, placement -> setLayoutControl(id, placement) },
                        onActionChange = { slot, action -> assignControlAction(slot, action) },
                        onVisibilityToggle = { slot -> toggleControlVisibility(slot) },
                        onReset = {
                            layoutOverrides.clear()
                            controlAssignments = defaultAssignments
                            hiddenSlots = emptySet()
                        },
                        onDone = { closeLayoutEditor() }
                    )
                } else {
                    val controlSpecs = playerControlSpecs()
                    PlayerLockHint()

                    // Top bar + title + resolution. In freeform mode only the title and
                    // resolution stay anchored; the buttons are drawn by the custom layer.
                    if (!customLayout) {
                        PlayerTopBand()
                    } else if (prefs.showPlayerTitle || prefs.showPlayerResolution) {
                        PlayerTopBand(freeform = true)
                    }

                    // Live telemetry while a video plays. It sits outside the controls, so
                    // it can be watched with the chrome hidden, and taps through to the
                    // full sheet.
                    if (showStatsOverlay && smoothMotion != null) {
                        TelemetryOverlay(
                            smoothMotion = smoothMotion,
                            screenHz = screenHz,
                            onOpen = {
                                pauseForSheet()
                                sheets.showSmoothSheet = true
                            }
                        )
                    }

                    if (!customLayout) {
                        PlayerTransport()
                    }

                    // Bottom bar: seek plus the action chips, all in one row. Freeform
                    // mode keeps the progress bar anchored and moves the buttons. The
                    // band is drawn before the custom buttons so its gradient stays
                    // behind them instead of dimming the chips below the seek bar.
                    PlayerBottomBand(freeform = customLayout)
                    if (customLayout) {
                        PlayerCustomControls(controlSpecs)
                    }
                }
            } else {
                TvPlayerControls(
                    visible = controlsVisible && !locked && !anySheetOpen,
                    exo = exo,
                    isPlaying = isPlaying,
                    buffering = buffering,
                    title = headerTitle,
                    subtitle = headerSource,
                    resolution = if (prefs.showPlayerResolution) resolutionLabel else null,
                    hasSubtitles = activeSubtitle != null,
                    hasAudio = audioEntries.size > 1,
                    hasEpisodes = episodeList.isNotEmpty(),
                    hasNextEpisode = hasNextEpisode,
                    hasSources = apiName != null && !currentData.isNullOrBlank(),
                    onPlayPause = {
                        runCatching { if (exo.playWhenReady) exo.pause() else exo.play() }
                        bumpControls()
                    },
                    onSeekBy = { delta ->
                        seekBy(delta)
                        controlsEpoch++
                    },
                    onSubtitles = {
                        pauseForSheet()
                        sheets.showSubtitleSheet = true
                        bumpControls()
                    },
                    onAudio = {
                        pauseForSheet()
                        sheets.showAudioSheet = true
                        bumpControls()
                    },
                    onEpisodes = {
                        pauseForSheet()
                        sheets.showEpisodeSheet = true
                        bumpControls()
                    },
                    onNextEpisode = {
                        playNextEpisode()
                        bumpControls()
                    },
                    onSources = {
                        pauseForSheet()
                        loadSources(reload = false)
                        sheets.showSourceSheet = true
                        bumpControls()
                    },
                    onSettings = {
                        pauseForSheet()
                        sheets.showSettingsSheet = true
                        bumpControls()
                    },
                    playRequester = tvPlayFocus
                )
            }
        }

        // The stream that actually failed is variant.url, not the route's original
        // url, which is stale after a source switch. Copy, open and the log line
        // all use the live stream.
        playbackError?.let { message ->
            PlayerError(
                message = message,
                url = variant.url,
                canNextSource = apiName != null && !currentData.isNullOrBlank(),
                onRetry = { retryPlayback() },
                onNextSource = { tryAnotherSource() },
                onCopy = {
                    runCatching {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("link", variant.url))
                    }
                },
                onOpen = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(variant.url)))
                    }
                }
            )
        }
    }

    // Pointer handling is its own composable for the same reason as PlayerChrome:
    // it keeps the gesture tree and its temporary registers out of PlayerScreen.
    @Composable
    fun PlayerGestureLayer() {
        // Gesture layer: tap / double-tap / swipe-seek / swipe volume-brightness /
        // long-press speed boost, mirroring CloudStream's player gestures.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(locked, anySheetOpen, inPip) {
                    // A sheet is open: leave the taps to the sheet, not the video.
                    // In the PiP window the taps belong to the system (drag, expand),
                    // so the player must not consume them.
                    if (anySheetOpen || inPip) return@pointerInput
                    if (locked) {
                        // Locked: a tap only reveals the unlock hint for a moment.
                        detectTapGestures { lockHintEpoch++ }
                        return@pointerInput
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.isConsumed) return@awaitEachGesture
                        val startPos = down.position
                        var lastPos = startPos
                        // A touch that starts in a system edge (top bar pull-down,
                        // bottom home, side back) belongs to the system, not the
                        // player, so it must not become a volume, brightness or
                        // seek gesture.
                        val gestureTop = maxOf(
                            systemGestureInsets.getTop(this),
                            mandatoryGestureInsets.getTop(this),
                            cutoutInsets.getTop(this),
                            topEdgeGuardPx
                        )
                        val gestureBottom = maxOf(
                            systemGestureInsets.getBottom(this),
                            mandatoryGestureInsets.getBottom(this),
                            bottomEdgeGuardPx
                        )
                        val gestureLeft = maxOf(
                            systemGestureInsets.getLeft(this, LayoutDirection.Ltr),
                            mandatoryGestureInsets.getLeft(this, LayoutDirection.Ltr),
                            sideEdgeGuardPx
                        )
                        val gestureRight = maxOf(
                            systemGestureInsets.getRight(this, LayoutDirection.Ltr),
                            mandatoryGestureInsets.getRight(this, LayoutDirection.Ltr),
                            sideEdgeGuardPx
                        )
                        val inSystemGestureEdge = startPos.y <= gestureTop ||
                            startPos.y >= size.height - gestureBottom ||
                            startPos.x <= gestureLeft ||
                            startPos.x >= size.width - gestureRight
                        val startTime = System.currentTimeMillis()
                        var startPositionMs = exo.currentPosition
                        var mode = 0 // 0 none, 1 seek, 2 volume, 3 brightness
                        var longPress = false
                        var aborted = false
                        var pinching = false
                        var moved = false
                        var volumeLevel = 0f
                        val slop = 26f

                        try {
                        while (true) {
                            val event = withTimeoutOrNull(45L) { awaitPointerEvent() }
                            if (event == null) {
                                if (!longPress && !pinching && mode == 0 && !inSystemGestureEdge &&
                                    exo.isPlaying && prefs.longPressEnabled &&
                                    System.currentTimeMillis() - startTime >= 450L
                                ) {
                                    longPress = true
                                    startSpeedBoost()
                                }
                                continue
                            }
                            // Two or more fingers: pinch to zoom. It takes over from
                            // seek, volume, brightness and the long-press boost.
                            if (event.changes.count { it.pressed } >= 2) {
                                if (!pinching) {
                                    pinching = true
                                    if (longPress) {
                                        stopSpeedBoost()
                                        longPress = false
                                    }
                                    mode = 0
                                    seekPreviewMs = null
                                }
                                val step = event.calculateZoom()
                                if (step != 1f) {
                                    videoZoom = (videoZoom * step).coerceIn(1f, 3f)
                                    hudZoom = videoZoom
                                }
                                event.changes.forEach { it.consume() }
                                lastPos = event.changes.first().position
                                continue
                            }
                            if (pinching) break
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            // A child (slider/button) is handling this pointer: back off.
                            if (change.isConsumed) {
                                aborted = true
                                break
                            }
                            if (!change.pressed) break

                            val total = change.position - startPos
                            if (!moved && (abs(total.x) > slop || abs(total.y) > slop)) moved = true
                            if (!longPress && mode == 0 && !inSystemGestureEdge) {
                                if (prefs.gestureSeekEnabled && exo.duration > 0 && abs(total.x) > slop && abs(total.x) >= abs(total.y)) {
                                    mode = 1
                                    startPositionMs = exo.currentPosition
                                    controlsVisible = false
                                } else if (abs(total.y) > slop && abs(total.y) > abs(total.x)) {
                                    val right = startPos.x > size.width / 2f
                                    if ((right && prefs.gestureVolumeEnabled) || (!right && prefs.gestureBrightnessEnabled)) {
                                        mode = if (right) 2 else 3
                                        if (mode == 2) volumeLevel = currentVolumeFraction()
                                        controlsVisible = false
                                    }
                                }
                            }
                            when (mode) {
                                1 -> {
                                    val duration = exo.duration.coerceAtLeast(1L)
                                    val fraction = total.x / size.width.coerceAtLeast(1)
                                    val delta =
                                        (duration * fraction * fraction * 2.5f).toLong() *
                                            (if (fraction < 0f) -1 else 1)
                                    seekPreviewMs = (startPositionMs + delta).coerceIn(0L, duration)
                                }
                                2 -> {
                                    volumeLevel = (
                                        volumeLevel +
                                            (lastPos.y - change.position.y) / size.height * 1.2f
                                        ).coerceIn(0f, 1f)
                                    setVolumeLevel(volumeLevel)
                                }
                                3 -> applyBrightness((lastPos.y - change.position.y) / size.height * 1.5f)
                            }
                            lastPos = change.position
                            if (!inSystemGestureEdge) change.consume()
                        }

                        if (!longPress && mode == 1) {
                            seekPreviewMs?.let { exo.seekTo(it) }
                        } else if (!longPress && mode == 0 && !aborted && !pinching && !moved &&
                            !inSystemGestureEdge
                        ) {
                            val held = System.currentTimeMillis() - startTime
                            if (held < 450L) {
                                handleTap(lastPos.x, size.width)
                            }
                        }
                        // Snap a near-fit pinch back to exactly fit, so it never
                        // stays slightly zoomed after the fingers lift.
                        if (pinching && videoZoom < 1.05f) videoZoom = 1f
                        } finally {
                            // A cancelled gesture (sheet lock, PiP, disposal) must
                            // not leave 2x speed or a drag preview behind.
                            stopSpeedBoost()
                            if (pinching && videoZoom < 1.05f) videoZoom = 1f
                            seekPreviewMs = null
                            hudBrightness = -1f
                            hudVolume = -1f
                            hudZoom = -1f
                        }
                    }
                }
        )
    }

    @Composable
    fun PlayerStage() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(tvRootFocus)
                .onPreviewKeyEvent { event ->
                    if (!isTv || anySheetOpen || playbackError != null) {
                        return@onPreviewKeyEvent false
                    }
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val repeat = event.nativeKeyEvent.repeatCount
                    val step = when {
                        repeat <= 1 -> 10_000L
                        repeat <= 4 -> 20_000L
                        repeat <= 8 -> 30_000L
                        else -> 60_000L
                    }
                    fun togglePlay() {
                        runCatching { if (exo.playWhenReady) exo.pause() else exo.play() }
                    }
                    when (event.key) {
                        Key.MediaPlayPause -> {
                            togglePlay()
                            bumpControls()
                            return@onPreviewKeyEvent true
                        }
                        Key.MediaPlay -> {
                            runCatching { exo.play() }
                            bumpControls()
                            return@onPreviewKeyEvent true
                        }
                        Key.MediaPause -> {
                            runCatching { exo.pause() }
                            bumpControls()
                            return@onPreviewKeyEvent true
                        }
                        Key.MediaNext -> {
                            if (hasNextEpisode) playNextEpisode()
                            return@onPreviewKeyEvent true
                        }
                        Key.MediaPrevious -> {
                            if (episodeIdx > 0) playEpisode(episodeIdx - 1)
                            return@onPreviewKeyEvent true
                        }
                        Key.MediaFastForward -> {
                            seekBy(step)
                            return@onPreviewKeyEvent true
                        }
                        Key.MediaRewind -> {
                            seekBy(-step)
                            return@onPreviewKeyEvent true
                        }
                        Key.Menu -> {
                            pauseForSheet()
                            sheets.showSettingsSheet = true
                            bumpControls()
                            return@onPreviewKeyEvent true
                        }
                    }
                    if (controlsVisible) {
                        // Restart the auto-hide timer while the user navigates the
                        // controls, but let focus traversal handle the D-pad.
                        controlsEpoch++
                        return@onPreviewKeyEvent false
                    }
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                            togglePlay()
                            bumpControls()
                            true
                        }
                        Key.DirectionLeft -> {
                            seekBy(-step)
                            true
                        }
                        Key.DirectionRight -> {
                            seekBy(step)
                            true
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            bumpControls()
                            true
                        }
                        else -> false
                    }
                }
                .focusable()
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = prefs.keepScreenOnPref
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        // Keep the caption view out of the aspect-ratio frame. In Zoom
                        // mode that frame grows past the screen, which pushed the
                        // captions below the bottom edge. As a direct child it always
                        // spans the screen instead.
                        subtitleView?.let { captions ->
                            (captions.parent as? ViewGroup)?.removeView(captions)
                            addView(
                                captions,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                        applySubtitleStyle(this, subStyle, inPip)
                        // Keep the caption clear of the cutout and lift it when the
                        // controls are up, driven by the View insets so it does not
                        // recompose the screen while the system bars animate.
                        ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
                            applySubtitleLayout(v as PlayerView, subtitleLayout)
                            insets
                        }
                        ViewCompat.requestApplyInsets(this)
                        applySubtitleLayout(this, subtitleLayout)
                        playerView = this
                        player = exo
                    }
                },
                update = { view ->
                    // Only touch the view when a value actually changed: assigning the
                    // same resizeMode/keepScreenOn still triggers a requestLayout, and
                    // this block runs on every recompose (for example when the controls
                    // toggle), which showed up as a hitch on each tap.
                    if (view.player !== exo) {
                        view.player = exo
                    }
                    if (view.keepScreenOn != prefs.keepScreenOnPref) view.keepScreenOn = prefs.keepScreenOnPref
                    if (view.resizeMode != ASPECT_MODES[aspectIndex]) {
                        view.resizeMode = ASPECT_MODES[aspectIndex]
                    }
                },
                onRelease = { view -> view.releaseKnownAspectRatio() },
                // Pinch to zoom scales the video surface; side-loaded captions are a
                // separate Compose overlay, so they stay crisp and in place.
                modifier = Modifier
                    .fillMaxSize()
                    .scale(videoZoom)
            )

            // Side-loaded subtitles are drawn here so the delay applies live and the
            // position is independent of the video's zoom mode.
            if (sideSubtitleActive) {
                PlayerSubtitleOverlay(
                    exo = exo,
                    cues = syncCues,
                    offsetMs = overlayOffsetMs,
                    style = subStyle,
                    controlsVisible = controlsVisible,
                    inPip = inPip,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            if (!isTv) PlayerGestureLayer()

            // Fallback spinner while the controls are hidden or locked (the button
            // itself is off screen then); with the controls up the buffering shows on
            // the play/pause button instead, so it never reads as a second element.
            if (buffering && playbackError == null && (!controlsVisible || locked || inPip)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x66000000)),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Everything below is the player chrome. It is hidden while the activity is
            // a PiP window, where only the video (and the buffering spinner) should show.
            if (!inPip) {
                PlayerChrome()
            }

            // Track and playback controls now live in the bottom action bar and the
            // settings gear, so the two side rails are gone and the video stays clear.

        }
    }

    PlayerStage()

    // The sheet bodies live in their own composable. Inline, they pushed
    // PlayerScreen past ART's 16K instruction limit, which left the player
    // method interpreted at runtime (janky UI and repeated compiler warnings).
    @Composable
    fun PlayerSheets() {
        // Deleting a saved download removes the file, so it is confirmed.
        if (sheets.showSyncSheet) {
            SubtitleSyncDialog(
                cues = syncCues,
                loading = syncLoading,
                positionMs = syncPosition,
                offsetMs = syncEditMs,
                onOffsetChange = { syncEditMs = it.coerceIn(-30_000L, 30_000L) },
                onAlignCue = { cue ->
                    val p = exo.currentPosition.coerceAtLeast(0L)
                    syncEditMs = (cue.startMs - p).coerceIn(-30_000L, 30_000L)
                },
                onApply = {
                    updateOffset(syncEditMs)
                    sheets.showSyncSheet = false
                    resumeAfterSheetIfNeeded()
                },
                onReset = {
                    syncEditMs = 0L
                    updateOffset(0L)
                    sheets.showSyncSheet = false
                    resumeAfterSheetIfNeeded()
                },
                onCancel = {
                    sheets.showSyncSheet = false
                    resumeAfterSheetIfNeeded()
                }
            )
        }

        // The split pickers are drawn in the player's own layout, not in a dialog,
        // so their entrance and exit are animated here. An `if` cut them in and
        // out between frames while the dialog pickers slid in.
        AnimatedVisibility(
            visible = sheets.showSubtitleSheet,
            enter = Motion.sheetEnter(),
            exit = Motion.sheetExit()
        ) {
            val resume = { resumeAfterSheetIfNeeded() }
            // Tell tracks that share a language apart by their source and format.
            // A variant number is appended only when even that would be identical.
            val pickerTracks = remember(subtitleEntries, subtitlesOff, selectedSubtitleKey) {
                val base = subtitleEntries.map { entry ->
                    SubtitleTrack(
                        key = entry.key,
                        label = entry.label,
                        lang = entry.lang,
                        kind = subtitleKind(entry.key),
                        badge = flagForLanguage(entry.lang)
                            ?: flagForLanguage(entry.label)
                            ?: languageCodeLabel(entry.lang).ifBlank { entry.label.take(2).uppercase() },
                        detail = subtitleSourceDetail(entry.key),
                        selected = entry.selected || (!subtitlesOff && selectedSubtitleKey == entry.key)
                    )
                }
                val counts = base.groupingBy { Triple(it.label, it.kind, it.detail) }.eachCount()
                val seen = mutableMapOf<Triple<String, String?, String?>, Int>()
                base.map { track ->
                    val signature = Triple(track.label, track.kind, track.detail)
                    if ((counts[signature] ?: 0) > 1) {
                        val n = (seen[signature] ?: 0) + 1
                        seen[signature] = n
                        track.copy(
                            detail = listOfNotNull(track.detail, "#$n").joinToString(" · ")
                        )
                    } else {
                        track
                    }
                }
            }
            SubtitlePickerOverlay(
                activeName = activeSubtitle,
                offSelected = activeSubtitle == null,
                tracks = pickerTracks,
                loading = trackInfo == null || subtitlesResolving,
                canSync = selectedSideSubtitleUrl != null,
                onSelectOff = {
                    disableSubtitles()
                    sheets.showSubtitleSheet = false
                    resume()
                },
                onSelectTrack = { track ->
                    chooseSubtitle(track.key, track.label, track.lang)
                    sheets.showSubtitleSheet = false
                    resume()
                },
                onStyle = {
                    sheets.showSubtitleSheet = false
                    pauseForSheet()
                    sheets.showSubtitleStyleSheet = true
                },
                onSync = {
                    sheets.showSubtitleSheet = false
                    pauseForSheet()
                    syncEditMs = subOffset
                    // Set the position before the sheet composes. The ticker starts
                    // a frame later, so the cue list would otherwise centre on the
                    // first cue instead of the line that is actually showing.
                    syncPosition = exo.currentPosition.coerceAtLeast(0L)
                    sheets.showSyncSheet = true
                },
                onImportLink = {
                    sheets.showSubtitleSheet = false
                    sheets.importLink = ""
                    sheets.showImportLinkSheet = true
                },
                onImportFile = {
                    sheets.showSubtitleSheet = false
                    subtitleImportLauncher.launch(
                        arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*")
                    )
                },
                onDownload = {
                    sheets.showSubtitleSheet = false
                    sheets.showDownloadSheet = true
                },
                onClose = {
                    sheets.showSubtitleSheet = false
                    resume()
                }
            )
        }

        AnimatedVisibility(
            visible = sheets.showDownloadSheet,
            enter = Motion.sheetEnter(),
            exit = Motion.sheetExit()
        ) {
            SubtitleDownloadSheet(
                title = title,
                isTv = episodeList.isNotEmpty(),
                season = currentSubSeason,
                episode = currentSubEpisode,
                year = year,
                onDismiss = {
                    sheets.showDownloadSheet = false
                    resumeAfterSheetIfNeeded()
                },
                onPicked = { file, lang ->
                    // Share the download through the FileProvider: a content:// URI is
                    // reliably readable by the player, unlike a bare file:// path.
                    val url = runCatching {
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        ).toString()
                    }.getOrElse { Uri.fromFile(file).toString() }
                    AppLog.i("Subtitles", "Downloaded subtitle ($lang) -> ${file.name} (${file.length()} bytes)")
                    downloadedSubs = downloadedSubs + subtitleFile(lang, url)
                    // The downloaded track's media id is its URL; select it by key.
                    chooseSubtitle(url, lang.ifBlank { s.subtitles }, lang.ifBlank { null })
                    sheets.showDownloadSheet = false
                    Toast.makeText(context, s.done, Toast.LENGTH_SHORT).show()
                    resumeAfterSheetIfNeeded()
                }
            )
        }

        if (sheets.showImportLinkSheet) {
            PickerDialog(
                title = s.extra.subtitleImportLink,
                windowInsets = rememberSymmetricSafeDrawing(),
                maxWidth = 460.dp,
                onClose = {
                    sheets.showImportLinkSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                DownloadField(sheets.importLink, s.extra.subtitleImportLinkHint) { sheets.importLink = it }
                Spacer(Modifier.height(12.dp))
                GhostPill(s.add) {
                    importSubtitleLink(sheets.importLink)
                    sheets.showImportLinkSheet = false
                }
            }
        }

        if (sheets.showSubtitleStyleSheet) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.subtitleStyle,
                maxWidth = 640.dp,
                onClose = {
                    sheets.showSubtitleStyleSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                SubtitleStyleEditor(
                    style = subStyle,
                    onStyleChange = { updateStyle(it) }
                )
            }
        }

        if (sheets.showSpeedSheet) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.speed,
                maxWidth = 420.dp,
                onClose = {
                    sheets.showSpeedSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SPEEDS.forEach { speed ->
                        ChoicePill(
                            label = speedLabel(speed),
                            selected = SPEEDS[speedIndex] == speed
                        ) {
                            speedIndex = SPEEDS.indexOf(speed)
                            exo.setPlaybackSpeed(speed)
                            SettingsPrefs.setPlaybackSpeed(context, speed)
                            sheets.showSpeedSheet = false
                            resumeAfterSheetIfNeeded()
                        }
                    }
                }
            }
        }

        if (sheets.showAudioSheet) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.audio,
                subtitle = activeAudio,
                maxWidth = 460.dp,
                onClose = {
                    sheets.showAudioSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                audioEntries.forEach { entry ->
                    PickerRow(
                        title = entry.label,
                        selected = entry.selected
                    ) {
                        selectAudio(entry.handle, entry.trackIndex)
                        sheets.showAudioSheet = false
                        resumeAfterSheetIfNeeded()
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = sheets.showEpisodeSheet,
            enter = Motion.sheetEnter(),
            exit = Motion.sheetExit()
        ) {
            val progressRevision = EpisodeProgressStore.revision
            val episodeProgress = remember(watchKeyValue, progressRevision) {
                EpisodeProgressStore.forSeries(context, watchKeyValue)
            }
            EpisodePickerOverlay(
                playingTitle = playingTitle,
                episodes = episodeList,
                currentIndex = episodeIdx,
                progress = episodeProgress,
                onPick = { index ->
                    sheets.showEpisodeSheet = false
                    resumeAfterSheetIfNeeded()
                    if (index != episodeIdx) playEpisode(index)
                },
                onClose = {
                    sheets.showEpisodeSheet = false
                    resumeAfterSheetIfNeeded()
                },
                onToggleWatched = { index ->
                    // Same long-press behaviour as the detail screen, without
                    // leaving the player.
                    val ep = episodeList.getOrNull(index)
                    if (ep != null) {
                        val key = EpisodeProgressStore.key(watchKeyValue, ep.data)
                        if (episodeProgress[ep.data]?.isFinished == true) {
                            EpisodeProgressStore.clearEpisode(context, key)
                        } else {
                            EpisodeProgressStore.markWatched(context, key)
                        }
                    }
                }
            )
        }

        if (sheets.showBoostSheet) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.extra.volumeBoost,
                subtitle = s.extra.volumeBoostDesc,
                maxWidth = 460.dp,
                onClose = {
                    sheets.showBoostSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                Text(
                    text = s.extra.volumeBoostDb(volumeBoostDb),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (volumeBoostDb > 0) BitCyan else Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))
                Slider(
                    value = volumeBoostDb.toFloat(),
                    onValueChange = {
                        val v = it.roundToInt().coerceIn(0, VolumeBoost.MAX_DB.toInt())
                        if (v != volumeBoostDb) {
                            volumeBoostDb = v
                            SettingsPrefs.setVolumeBoostDb(context, v)
                            VolumeBoost.setGainDb(v.toFloat())
                        }
                    },
                    valueRange = 0f..VolumeBoost.MAX_DB,
                    steps = VolumeBoost.MAX_DB.toInt() - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = BitCyan,
                        activeTrackColor = BitCyan
                    )
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 6, 12, 18, 24, 30).forEach { db ->
                        GhostPill(s.extra.volumeBoostDb(db)) {
                            volumeBoostDb = db
                            SettingsPrefs.setVolumeBoostDb(context, db)
                            VolumeBoost.setGainDb(db.toFloat())
                        }
                    }
                }
            }
        }

        if (sheets.showSmoothSheet && smoothMotion != null) {
            val motion = smoothMotion
            SmoothMotionSheet(
                smoothMotion = motion,
                smoothEnabled = smoothEnabled,
                onEnabledChange = {
                    smoothEnabled = it
                    motion.enabled = it
                    SettingsPrefs.setSmoothMotion(context, it)
                },
                smoothCap = smoothCap,
                onCapChange = { cap ->
                    smoothCap = cap
                    motion.maxFps = if (cap == 0) matchTarget else cap
                    SettingsPrefs.setSmoothMotionMaxFps(context, cap)
                },
                showStats = showStatsOverlay,
                onShowStatsChange = {
                    showStatsOverlay = it
                    InterfacePrefs.setPlayerShowStats(context, it)
                },
                screenHz = screenHz,
                matchTarget = matchTarget,
                onClose = {
                    sheets.showSmoothSheet = false
                    resumeAfterSheetIfNeeded()
                }
            )
        }

        if (sheets.showSourceSheet) {
            val currentSourceName = sourceLinks.firstOrNull { it.url == variant.url }
                ?.let { it.name.ifBlank { it.source } }
                ?.takeIf { it.isNotBlank() }
            // Rank and label the sources once per list change instead of on
            // every recomposition; linkHeight and the quality label both run a
            // regex, and the sort calls linkHeight many times.
            val rankedSources = remember(sourceLinks) {
                sourceLinks
                    .map { Triple(it, linkHeight(it), declaredQualityLabel(it)) }
                    .sortedByDescending { it.second }
            }
            // Resolution filter: the list is often long and the user already knows
            // which quality they want.
            val resolutionChoices = remember(sourceLinks) { resolutionOptions(sourceLinks) }
            var sourceResolution by remember { mutableStateOf<Int?>(null) }
            // A reload can drop the resolution the filter points at; fall back to All
            // instead of showing an empty list with no explanation.
            LaunchedEffect(resolutionChoices) {
                if (sourceResolution != null && sourceResolution !in resolutionChoices) {
                    sourceResolution = null
                }
            }
            val shownSources = if (sourceResolution == null) {
                rankedSources
            } else {
                rankedSources.filter { it.second == sourceResolution }
            }
            PickerOverlayLazy(
                    windowInsets = rememberSymmetricSafeDrawing(),
                title = s.source,
                subtitle = currentSourceName?.let { "${s.extra.sourcesNowPlaying}: $it" },
                onClose = {
                    sheets.showSourceSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GhostPill(s.quality) {
                            sheets.showSourceSheet = false
                            pauseForSheet()
                            sheets.showQualitySheet = true
                        }
                        if (sourcesLoading) {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = BitCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                if (resolutionChoices.size > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PickerChoiceChip(s.all, sourceResolution == null) {
                                sourceResolution = null
                            }
                            resolutionChoices.forEach { h ->
                                PickerChoiceChip(heightLabel(h), sourceResolution == h) {
                                    sourceResolution = h
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
                items(shownSources, key = { it.first.url }) { (link, _, quality) ->
                    val isCurrent = link.url == variant.url
                    val name = link.name.ifBlank { link.source.ifBlank { s.source } }
                    // Probe only while the row is on screen, so a long list does not
                    // fire a request for every source at once.
                    var health by remember(link.url) { mutableStateOf(SourceProbe.cached(link.url)) }
                    LaunchedEffect(link.url) {
                        if (health == null) health = SourceProbe.probe(link)
                    }
                    PickerRow(
                        title = name,
                        subtitle = link.source.takeIf { it.isNotBlank() && !name.equals(it, true) },
                        selected = isCurrent,
                        leading = { PickerBadge(quality ?: health?.resolution, accent = isCurrent) },
                        trailing = { SourceHealthBadge(health) }
                    ) { if (!isCurrent) switchVariant(link) }
                    Spacer(Modifier.height(8.dp))
                }
                if (sourceLinks.isEmpty() && !sourcesLoading) {
                    item {
                        Text(
                            text = s.noPlayableLink,
                            color = CloudMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                item {
                    Spacer(Modifier.height(14.dp))
                    GhostPill(s.reloadSources) { loadSources(reload = true) }
                }
            }
        }

        if (sheets.showQualitySheet) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.quality,
                maxWidth = 380.dp,
                onClose = {
                    sheets.showQualitySheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill(label = s.auto, selected = maxHeight == 0) {
                        applyMaxHeight(0)
                    }
                    videoHeights.forEach { height ->
                        ChoicePill(
                            label = if (height >= 2160) "4K" else "${height}p",
                            selected = maxHeight == height
                        ) {
                            applyMaxHeight(height)
                        }
                    }
                }
            }
        }

        if (sheets.showSleepSheet) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.extra.sleepTimer,
                subtitle = playingTitle,
                maxWidth = 480.dp,
                onClose = {
                    sheets.showSleepSheet = false
                    resumeAfterSheetIfNeeded()
                }
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill(
                        label = s.extra.sleepTimerOff,
                        selected = !sleepEndOfEpisode && sleepRemainingMs == 0L
                    ) {
                        sleepRemainingMs = 0L
                        sleepEndOfEpisode = false
                        sleepEpoch++
                        sheets.showSleepSheet = false
                        resumeAfterSheetIfNeeded()
                    }
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        ChoicePill(
                            label = s.extra.sleepTimerMin(minutes),
                            selected = !sleepEndOfEpisode &&
                                sleepRemainingMs in minutes * 60_000L until (minutes + 1) * 60_000L
                        ) {
                            sleepRemainingMs = minutes * 60_000L
                            sleepEndOfEpisode = false
                            sleepEpoch++
                            sheets.showSleepSheet = false
                            resumeAfterSheetIfNeeded()
                        }
                    }
                    ChoicePill(
                        label = s.extra.sleepTimerEnd,
                        selected = sleepEndOfEpisode
                    ) {
                        // Stop when the current episode ends; the listener pauses on
                        // STATE_ENDED instead of guessing a countdown from the duration.
                        sleepRemainingMs = 0L
                        sleepEndOfEpisode = true
                        sleepEpoch++
                        sheets.showSleepSheet = false
                        resumeAfterSheetIfNeeded()
                    }
                }
            }
        }

        if (sheets.showSettingsSheet) {
            // One hub for everything the player can change, like ExoPlayer's
            // settings menu and MX Player's options list. The direct buttons on the
            // action bar are shortcuts into these same sheets, so there is one
            // implementation per concern.
            val closeAndResume = {
                sheets.showSettingsSheet = false
                resumeAfterSheetIfNeeded()
            }
            // Opening a subsection keeps the pause; the sub-sheet resumes on close.
            val into: () -> Unit = { sheets.showSettingsSheet = false }
            val settingsActions = PlayerSettingsActions(
                onClose = closeAndResume,
                onSpeed = {
                    into()
                    sheets.showSpeedSheet = true
                },
                onAspect = {
                    aspectIndex = (aspectIndex + 1) % ASPECT_MODES.size
                    bumpControls()
                },
                onQuality = {
                    into()
                    sheets.showQualitySheet = true
                },
                onSource = {
                    into()
                    loadSources(reload = false)
                    sheets.showSourceSheet = true
                },
                onVolumeBoost = {
                    into()
                    sheets.showBoostSheet = true
                },
                onSubtitles = {
                    into()
                    sheets.showSubtitleSheet = true
                },
                onAudio = {
                    into()
                    sheets.showAudioSheet = true
                },
                onSubtitleStyle = {
                    into()
                    sheets.showSubtitleStyleSheet = true
                },
                onSync = {
                    into()
                    syncEditMs = subOffset
                    // Set before the sheet composes, like the left-rail button.
                    syncPosition = exo.currentPosition.coerceAtLeast(0L)
                    sheets.showSyncSheet = true
                },
                onSmoothMotion = {
                    into()
                    sheets.showSmoothSheet = true
                },
                onEpisodes = {
                    into()
                    sheets.showEpisodeSheet = true
                },
                onDownload = {
                    when (downloadState) {
                        Download.STATE_COMPLETED,
                        Download.STATE_QUEUED,
                        Download.STATE_DOWNLOADING -> {
                            confirmRemoveDownload = true
                        }
                        else -> {
                            OfflineStore.enqueue(
                                context,
                                variant.url,
                                OfflineStore.mimeForType(variant.type),
                                title
                            )
                            downloadState = Download.STATE_QUEUED
                            closeAndResume()
                        }
                    }
                },
                onSleep = {
                    // The sleep sheet resumes playback on its own close.
                    sheets.showSettingsSheet = false
                    sheets.showSleepSheet = true
                },
                onPip = {
                    sheets.showSettingsSheet = false
                    resumeAfterSheetIfNeeded()
                    enterPip()
                },
                onExternal = {
                    // Handing the stream to another app must silence the internal
                    // player; resuming it here left both playing at once.
                    sheets.showSettingsSheet = false
                    resumeAfterSheet = false
                    sheetPauseHeld = false
                    runCatching { exo.pause() }
                    openInExternalPlayer()
                },
                onEditLayout = {
                    into()
                    openLayoutEditor()
                }
            )
            val activeDownload = when (downloadState) {
                Download.STATE_COMPLETED -> s.extra.downloaded
                Download.STATE_QUEUED, Download.STATE_DOWNLOADING ->
                    s.extra.downloading(downloadPercent)
                else -> null
            }
            val downloadLabel = activeDownload ?: s.extra.download
            val sleepValue = when {
                sleepEndOfEpisode -> s.extra.sleepTimerEnd
                sleepRemainingMs > 0 -> sleepLabel(s.extra, sleepRemainingMs)
                else -> null
            }
            val toolsValue = listOfNotNull(sleepValue, activeDownload)
                .joinToString(" · ")
                .ifBlank { null }
            PlayerSettingsSheet(
                playingTitle = playingTitle,
                speedValue = speedLabel(SPEEDS[speedIndex]),
                aspectValue = aspectLabels[aspectIndex],
                qualityValue = if (maxHeight > 0) "${maxHeight}p" else s.auto,
                hasQuality = videoHeights.size > 1,
                sourceAvailable = apiName != null && !currentData.isNullOrBlank(),
                volumeBoostValue = s.extra.volumeBoostDb(volumeBoostDb),
                activeSubtitle = activeSubtitle,
                audioValue = activeAudio,
                hasAudio = audioEntries.size > 1,
                syncValue = if (subOffset == 0L) null else subtitleOffsetText(subOffset),
                hasSync = selectedSideSubtitleUrl != null,
                smoothMotionAvailable = smoothMotion != null,
                hasEpisodes = episodeList.isNotEmpty(),
                downloadLabel = downloadLabel,
                sleepValue = sleepValue,
                toolsValue = toolsValue,
                showPip = pipPossible && prefs.pipEnabled && playbackError == null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
                actions = settingsActions
            )
        }

        if (confirmRemoveDownload) {
            ConfirmDialog(
                title = s.extra.downloadsRemove,
                message = s.extra.removeDownloadConfirm,
                confirmLabel = s.extra.downloadsRemove,
                cancelLabel = s.cancel,
                onConfirm = {
                    confirmRemoveDownload = false
                    OfflineStore.remove(context, variant.url)
                    downloadState = Download.STATE_STOPPED
                    sheets.showSettingsSheet = false
                    resumeAfterSheetIfNeeded()
                },
                onCancel = { confirmRemoveDownload = false }
            )
        }
    }
    PlayerSheets()
}

/**
 * [BackHandler] kept in its own small composable. Calling it directly inside the
 * huge PlayerScreen method made the register allocator reuse a reference
 * register for the default-mask int and emit a primitive move from it, which
 * ART's verifier rejects as a copy-cat1 type error. Here the call has no default
 * arguments, so that mask does not exist.
 */
@Composable
private fun PlayerBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

/** Human readable sleep-timer countdown, e.g. "15m 12s left". */
private fun sleepLabel(extra: BitStringsExtra, ms: Long): String {
    val m = ms / 60_000L
    val s = (ms % 60_000L) / 1_000L
    return extra.sleepTimerActive(m.toInt(), s.toInt())
}

@Composable
private fun GhostPill(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun LangChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "langChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else Color.White,
        animationSpec = tween(Motion.Standard),
        label = "langChipFg"
    )
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .glassSurface(RoundedCornerShape(50), tint = bg)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private data class SubtitleEntry(
    val key: String,
    val label: String,
    val lang: String? = null,
    val selected: Boolean
)

@Composable
private fun SubtitleRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan.copy(alpha = 0.16f) else InkSurfaceVariant.copy(alpha = 0.5f),
        animationSpec = tween(Motion.Standard),
        label = "rowBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) BitCyan else Color.White,
        animationSpec = tween(Motion.Standard),
        label = "rowFg"
    )
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmoothCornerShape(14.dp))
                .background(bg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Text(text = "✓", color = BitCyan, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CircleButton(icon: Int, size: Int = 42, contentDescription: String? = null, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .size(size.dp)
            .glassSurface(RoundedCornerShape(50), tint = Color(0x59000000))
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size((size * 0.52f).dp)
            )
        }
    }
}

/**
 * Transport button that seeks by the configured step on tap, and keeps seeking
 * while it is held (CloudStream-style hold-to-seek).
 */
@Composable
private fun SeekHoldButton(
    icon: Int,
    contentDescription: String?,
    direction: Int,
    stepMs: Long,
    onSeek: (Long) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(Motion.Fast),
        label = "seekHoldScale"
    )
    Box(
        modifier = Modifier
            .size(56.dp)
            .scale(scale)
            .glassSurface(RoundedCornerShape(50), tint = Color(0x59000000))
            .pointerInput(direction, stepMs) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pressed = true
                    onSeek(direction * stepMs)
                    val start = System.currentTimeMillis()
                    var last = start
                    try {
                        while (true) {
                            val event = withTimeoutOrNull(45L) { awaitPointerEvent() }
                            if (event == null) {
                                val now = System.currentTimeMillis()
                                // Hold long enough: keep stepping every 120ms.
                                if (now - start >= 400L && now - last >= 120L) {
                                    onSeek(direction * stepMs)
                                    last = now
                                }
                                continue
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                        }
                    } finally {
                        pressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(29.dp)
        )
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, buffering: Boolean, onClick: () -> Unit) {
    val s = LocalStrings.current
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .size(74.dp)
            .glassSurface(RoundedCornerShape(50), tint = GlassTint)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Buffering shows on the button itself (like CloudStream) so the
            // control reads as one element instead of a separate floating spinner.
            Crossfade(targetState = buffering, animationSpec = tween(Motion.Standard), label = "bufferState") { busy ->
                if (busy) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp)
                    )
                } else {
                    Crossfade(targetState = isPlaying, animationSpec = tween(Motion.Standard), label = "playPause") { playing ->
                        Icon(
                            painter = painterResource(
                                if (playing) R.drawable.ic_player_pause else R.drawable.ic_player_play
                            ),
                            contentDescription = if (playing) s.extra.playerPause else s.extra.playerPlay,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Box(
        modifier = Modifier
            .glassSurface(RoundedCornerShape(50), tint = Color(0x59000000))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Resolution pill placeholder while the player reports the video size. */
@Composable
private fun InfoPillLoading() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x59000000))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.dp,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun OptionChip(
    icon: Int,
    label: String?,
    active: Boolean,
    contentDescription: String? = null,
    onClick: () -> Unit
) {
    val iconOnly = label == null
    val bg by animateColorAsState(
        targetValue = when {
            active -> BitCyan.copy(alpha = if (iconOnly) 0.34f else 0.22f)
            iconOnly -> Color(0x73000000)
            else -> Color(0x40000000)
        },
        animationSpec = tween(Motion.Standard),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) BitCyan else Color.White,
        animationSpec = tween(Motion.Standard),
        label = "chipFg"
    )
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .glassSurface(RoundedCornerShape(50), tint = bg)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (iconOnly) 13.dp else 15.dp,
                vertical = if (iconOnly) 11.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(icon),
                // The icon carries the name only in icon-only mode; beside a
                // text label the two would be announced twice.
                contentDescription = if (iconOnly) contentDescription else null,
                tint = fg,
                modifier = Modifier.size(if (iconOnly) 22.dp else 20.dp)
            )
            if (!iconOnly) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label.orEmpty(),
                    color = fg,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PlayerSettingsSheet(
    playingTitle: String,
    speedValue: String,
    aspectValue: String,
    qualityValue: String,
    hasQuality: Boolean,
    sourceAvailable: Boolean,
    volumeBoostValue: String,
    activeSubtitle: String?,
    audioValue: String?,
    hasAudio: Boolean,
    syncValue: String?,
    hasSync: Boolean,
    smoothMotionAvailable: Boolean,
    hasEpisodes: Boolean,
    downloadLabel: String,
    sleepValue: String?,
    toolsValue: String?,
    showPip: Boolean,
    actions: PlayerSettingsActions
) {
    val s = LocalStrings.current
    var section by remember { mutableStateOf<PlayerSettingsSection?>(null) }
    when (section) {
        null -> PickerDialog(
            windowInsets = rememberSymmetricSafeDrawing(),
            title = s.extra4.playerSettings,
            subtitle = playingTitle,
            maxWidth = 420.dp,
            onClose = actions.onClose
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PlayerSettingsRow(
                    R.drawable.ic_player_speed,
                    s.extra2.playbackSection,
                    "$speedValue · $aspectValue",
                    onClick = { section = PlayerSettingsSection.Playback }
                )
                PlayerSettingsRow(
                    R.drawable.ic_player_cc,
                    s.extra2.tracksSection,
                    activeSubtitle ?: s.subtitlesOff,
                    onClick = { section = PlayerSettingsSection.Tracks }
                )
                PlayerSettingsRow(
                    R.drawable.ic_player_settings,
                    s.extra2.toolsSection,
                    toolsValue,
                    onClick = { section = PlayerSettingsSection.Tools }
                )
                PlayerSettingsRow(
                    R.drawable.ic_set_layout,
                    s.extra4.playerLayoutEditRow,
                    s.extra4.playerLayoutEditDesc,
                    onClick = actions.onEditLayout
                )
                if (smoothMotionAvailable) {
                    PlayerSettingsRow(
                        R.drawable.ic_player_smooth,
                        s.extra4.smTitleShort,
                        s.extra4.smExperimentalTag,
                        valueColor = Color(0xFFFFB74D),
                        onClick = actions.onSmoothMotion
                    )
                }
            }
        }
        PlayerSettingsSection.Playback -> PickerDialog(
            windowInsets = rememberSymmetricSafeDrawing(),
            title = s.extra2.playbackSection,
            maxWidth = 420.dp,
            onClose = { section = null }
        ) {
            PlayerSettingsPlayback(
                speedValue = speedValue,
                aspectValue = aspectValue,
                qualityValue = qualityValue,
                hasQuality = hasQuality,
                sourceAvailable = sourceAvailable,
                volumeBoostValue = volumeBoostValue,
                actions = actions
            )
        }
        PlayerSettingsSection.Tracks -> PickerDialog(
            windowInsets = rememberSymmetricSafeDrawing(),
            title = s.extra2.tracksSection,
            maxWidth = 420.dp,
            onClose = { section = null }
        ) {
            PlayerSettingsTracks(
                activeSubtitle = activeSubtitle,
                audioValue = audioValue,
                hasAudio = hasAudio,
                syncValue = syncValue,
                hasSync = hasSync,
                actions = actions
            )
        }
        PlayerSettingsSection.Tools -> PickerDialog(
            windowInsets = rememberSymmetricSafeDrawing(),
            title = s.extra2.toolsSection,
            maxWidth = 420.dp,
            onClose = { section = null }
        ) {
            PlayerSettingsTools(
                hasEpisodes = hasEpisodes,
                downloadLabel = downloadLabel,
                sleepValue = sleepValue,
                showPip = showPip,
                actions = actions
            )
        }
    }
}

@Composable
private fun PlayerSettingsPlayback(
    speedValue: String,
    aspectValue: String,
    qualityValue: String,
    hasQuality: Boolean,
    sourceAvailable: Boolean,
    volumeBoostValue: String,
    actions: PlayerSettingsActions
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        PlayerSettingsRow(
            R.drawable.ic_player_speed,
            s.speed,
            speedValue,
            onClick = actions.onSpeed
        )
        PlayerSettingsRow(
            R.drawable.ic_player_aspect,
            s.extra2.aspectLabel,
            aspectValue,
            onClick = actions.onAspect
        )
        if (hasQuality) {
            PlayerSettingsRow(
                R.drawable.ic_player_quality,
                s.quality,
                qualityValue,
                onClick = actions.onQuality
            )
        }
        if (sourceAvailable) {
            PlayerSettingsRow(
                R.drawable.ic_player_sources,
                s.source,
                onClick = actions.onSource
            )
        }
        PlayerSettingsRow(
            R.drawable.ic_player_volume,
            s.extra.volumeBoost,
            volumeBoostValue,
            onClick = actions.onVolumeBoost
        )
    }
}

@Composable
private fun PlayerSettingsTracks(
    activeSubtitle: String?,
    audioValue: String?,
    hasAudio: Boolean,
    syncValue: String?,
    hasSync: Boolean,
    actions: PlayerSettingsActions
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        PlayerSettingsRow(
            R.drawable.ic_player_cc,
            s.subtitles,
            activeSubtitle,
            onClick = actions.onSubtitles
        )
        if (hasAudio) {
            PlayerSettingsRow(
                R.drawable.ic_player_audio,
                s.audio,
                audioValue,
                onClick = actions.onAudio
            )
        }
        PlayerSettingsRow(
            R.drawable.ic_player_subtitle_style,
            s.subtitleStyle,
            onClick = actions.onSubtitleStyle
        )
        if (hasSync) {
            PlayerSettingsRow(
                R.drawable.ic_player_sync,
                s.subtitleSync,
                syncValue,
                onClick = actions.onSync
            )
        }
    }
}

@Composable
private fun PlayerSettingsTools(
    hasEpisodes: Boolean,
    downloadLabel: String,
    sleepValue: String?,
    showPip: Boolean,
    actions: PlayerSettingsActions
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (hasEpisodes) {
            PlayerSettingsRow(
                R.drawable.ic_player_episodes,
                s.episodes,
                onClick = actions.onEpisodes
            )
        }
        PlayerSettingsRow(
            R.drawable.ic_player_download,
            downloadLabel,
            onClick = actions.onDownload
        )
        PlayerSettingsRow(
            R.drawable.ic_player_sleep,
            s.extra.sleepTimer,
            sleepValue,
            onClick = actions.onSleep
        )
        if (showPip) {
            PlayerSettingsRow(
                R.drawable.ic_player_pip,
                s.extra.pictureInPicture,
                onClick = actions.onPip
            )
        }
        PlayerSettingsRow(
            R.drawable.ic_player_external,
            s.extra.externalPlayer,
            onClick = actions.onExternal
        )
    }
}

@Composable
private fun PlayerSettingsRow(
    icon: Int,
    title: String,
    value: String? = null,
    valueColor: Color = CloudMuted,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color(0xFFD7DCE5),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!value.isNullOrBlank()) {
                    Text(
                        text = value,
                        color = valueColor,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "›",
                color = Color(0xFF7C879B),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.clearAndSetSemantics { }
            )
        }
    }
}

/** Turns an ExoPlayer error code into a message a person can act on. */
private fun friendlyPlaybackError(error: PlaybackException, s: BitStrings): String =
    when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> s.extra3.errorNetwork
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> s.extra3.errorHttp
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> s.extra3.errorNotFound
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> s.extra3.errorDecode
        else -> s.extra3.errorGeneric
    }

@Composable
private fun PlayerError(
    message: String,
    url: String,
    canNextSource: Boolean,
    onRetry: () -> Unit,
    onNextSource: () -> Unit,
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    val s = LocalStrings.current
    val isTv = LocalIsTv.current
    val retryFocus = remember { FocusRequester() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6000000))
            .windowInsetsPadding(rememberSymmetricSafeDrawing())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = s.playbackErrorTitle,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(text = message, color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            text = url,
            color = CloudFaint,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ErrorButton(
                label = s.retry,
                modifier = Modifier.tvInitialFocus(retryFocus, enabled = isTv),
                onClick = { onRetry() }
            )
            if (canNextSource) ErrorButton(s.tryAnotherSource) { onNextSource() }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ErrorButton(s.copyLink) { onCopy() }
            ErrorButton(s.openInBrowser) { onOpen() }
        }
    }
}

@Composable
private fun ErrorButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x33FFFFFF))
    ) {
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}


/**
 * The gesture HUD (speed boost / brightness / volume). The three values are read
 * through lambdas inside this layer, so during a slide only this layer recomposes
 * instead of the whole player overlay.
 */
@Composable
private fun BoxScope.GestureHudLayer(
    speedBoost: () -> Boolean,
    brightness: () -> Float,
    volume: () -> Float,
    zoom: () -> Float = { -1f }
) {
    when {
        speedBoost() -> GestureHud(
            icon = R.drawable.ic_player_speed,
            label = "2× ▶▶",
            level = null,
            modifier = Modifier.align(Alignment.Center).offset(y = (-104).dp)
        )
        zoom() >= 0f -> {
            val value = zoom()
            GestureHud(
                icon = R.drawable.ic_player_aspect,
                label = String.format(Locale.US, "%.2f×", value),
                level = null,
                modifier = Modifier.align(Alignment.Center).offset(y = (-104).dp)
            )
        }
        brightness() >= 0f -> {
            val level = brightness()
            GestureHud(
                icon = R.drawable.ic_player_brightness,
                label = "${(level * 100).roundToInt()}%",
                level = level,
                modifier = Modifier.align(Alignment.Center).offset(y = (-104).dp)
            )
        }
        volume() >= 0f -> {
            val level = volume()
            GestureHud(
                icon = R.drawable.ic_player_volume,
                label = "${(level * 100).roundToInt()}%",
                level = level,
                modifier = Modifier.align(Alignment.Center).offset(y = (-104).dp)
            )
        }
    }
}

/** The scrub preview: a frame thumbnail plus the time pill, above the seek bar. */
@Composable
private fun BoxScope.SeekPreviewLayer(
    previewMs: () -> Long?,
    player: Player,
    url: String,
    headers: Map<String, String>,
    enabled: Boolean,
    controlsVisible: Boolean
) {
    val target = previewMs() ?: return
    val density = LocalDensity.current
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }

    // Debounce slightly and always render the latest target, so the final frame
    // is not left behind when the drag ends inside the throttle window. The source
    // itself is warmed by the screen-level prepare effect, not restarted per drag.
    LaunchedEffect(url, enabled) {
        if (!enabled || url.isBlank()) return@LaunchedEffect
        val heightPx = with(density) { 96.dp.roundToPx() }
        snapshotFlow { previewMs() }.filterNotNull().collectLatest { t ->
            delay(90)
            VideoPreview.frame(url, headers, t, heightPx)?.let { frame = it.asImageBitmap() }
        }
    }

    val deltaMs = target - player.currentPosition
    val deltaLabel = if (abs(deltaMs) < 1000L) {
        ""
    } else {
        "  ${if (deltaMs > 0) "+" else "−"}${abs(deltaMs) / 1000}s"
    }
    val previewBottom = if (controlsVisible) {
        (LocalBitWindow.current.height * 0.32f).coerceIn(112.dp, 128.dp)
    } else {
        40.dp
    }
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(rememberSymmetricSafeDrawing())
            .padding(bottom = previewBottom),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        frame?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(168.dp)
                    .height(94.dp)
                    .clip(SmoothCornerShape(12.dp))
            )
            Spacer(Modifier.height(6.dp))
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xCC000000))
                .padding(horizontal = 22.dp, vertical = 12.dp)
        ) {
            Text(
                text = formatTime(target) + deltaLabel,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GestureHud(
    icon: Int,
    label: String,
    level: Float?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(SmoothCornerShape(18.dp))
            .background(Color(0xB3000000))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (level != null) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x55FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(level.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BitCyan)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubtitleDownloadSheet(
    title: String,
    isTv: Boolean,
    season: Int?,
    episode: Int?,
    year: Int?,
    onDismiss: () -> Unit,
    onPicked: (File, String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(title) }
    var language by remember {
        // Default to the user's preferred subtitle language, then the device
        // language, so the first search already targets the right track.
        mutableStateOf(
            SettingsPrefs.preferredSubtitleLang(context)
                ?: Locale.getDefault().language.let { if (it == "in") "id" else it }
        )
    }
    var busy by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var hits by remember { mutableStateOf<List<SubtitleHit>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    // Whether any account/key provider is ready; when none is, the panel nudges
    // the user towards the settings page so OpenSubtitles and SubDL rows can join.
    val anyAccount = remember {
        SubtitleSources.all.any {
            it.authKind != SubtitleAuthKind.FREE && it.isConfigured(context)
        }
    }

    // Quick language filter. The user's preferred subtitle language and the
    // device language lead, then a few common ones; the old fixed list ignored
    // both and always offered English first.
    val languageChips = remember {
        val preferred = SettingsPrefs.preferredSubtitleLang(context)
        listOfNotNull(preferred, Locale.getDefault().language, "en", "es", "fr", "de", "ar", "id")
            .filter { it.isNotBlank() }
            .distinct()
            .take(7)
    }
    val languageHint = languageChips.firstOrNull() ?: "en"

    // Search what is playing, so the sheet opens with results instead of asking
    // for a tap. The button below still re-runs it after the query is edited.
    fun runSearch() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val imdb = catchingCancellation {
                TmdbMeta.imdbId(query.trim(), year, isTv)
            }.getOrNull()
            val imdbId = imdb?.removePrefix("tt")?.toIntOrNull()
            hits = SubtitleSources.searchAll(
                context,
                SubtitleRequest(
                    query = query.trim(),
                    language = language.trim().ifBlank { null },
                    imdbId = imdbId,
                    year = if (isTv) null else year,
                    season = season?.takeIf { it > 0 },
                    episode = episode?.takeIf { it > 0 },
                    isTv = isTv
                )
            ).sortedWith(compareByDescending<SubtitleHit> { it.downloads }.thenBy { it.providerName })
            busy = false
            if (hits.isEmpty()) {
                error = s.noResults(query.trim())
            }
        }
    }

    LaunchedEffect(Unit) {
        if (query.isNotBlank()) runSearch()
    }

    PickerSplitOverlay(
        title = s.downloadSubtitles,
        subtitle = s.extra2.subtitleProvidersHint,
        onClose = onDismiss,
        panel = {
            item { PickerSectionLabel(s.search) }
            item { Spacer(Modifier.height(8.dp)) }
            item { DownloadField(query, s.search) { query = it } }
            item { Spacer(Modifier.height(8.dp)) }
            item { DownloadField(language, languageHint) { language = it } }
            item { Spacer(Modifier.height(6.dp)) }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("") + languageChips).forEach { code ->
                        val label = if (code.isEmpty()) s.all else flagForLanguage(code) ?: code.uppercase()
                        LangChip(label = label, selected = language.trim() == code) { language = code }
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GhostPill(s.search) { runSearch() }
                    if (busy) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = BitCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            error?.let {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = CloudMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (!anyAccount) {
                item {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = s.extra2.subtitleAddAccountHint,
                        color = CloudFaint,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        content = {
            if (isTv && (season ?: 0) > 0) {
                item {
                    Text(
                        text = s.extra.episodeLabel(season ?: 1, episode ?: 1),
                        style = MaterialTheme.typography.bodySmall,
                        color = BitCyan
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            // One merged list; each row shows which provider it came from.
            hits.forEach { hit ->
                item(key = "${hit.providerId}:${hit.token}") {
                    SubtitleResultRow(
                        title = hit.release?.takeIf { it.isNotBlank() }
                            ?: hit.name.ifBlank { s.extra2.subtitleTrack },
                        meta = listOfNotNull(
                            hit.providerName,
                            hit.language.takeIf { it.isNotBlank() }?.let { code ->
                                flagForLanguage(code) ?: code.uppercase()
                            },
                            if (hit.hearingImpaired) s.extra2.subtitleHearingImpaired else null,
                            hit.format?.takeIf { it.isNotBlank() }?.uppercase(),
                            hit.downloads.takeIf { it > 0 }?.let { "⬇ $it" }
                        ).joinToString(" • "),
                        downloading = downloadingId == "${hit.providerId}:${hit.token}",
                        onClick = {
                            if (!busy) {
                                busy = true
                                downloadingId = "${hit.providerId}:${hit.token}"
                                error = null
                                scope.launch {
                                    val file = SubtitleSources.byId(hit.providerId)
                                        ?.download(context, hit)
                                    busy = false
                                    downloadingId = null
                                    if (file == null) {
                                        AppLog.w(
                                            "Subtitles",
                                            "Download failed from ${hit.providerName} (${hit.language})"
                                        )
                                        error = if (hit.providerId == OpenSubtitlesSource.id) {
                                            // Most common cause: not signed in.
                                            s.osHint
                                        } else {
                                            s.extra.subtitleDownloadFailed
                                        }
                                    } else {
                                        onPicked(file, hit.language)
                                    }
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (busy && hits.isEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = BitCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = s.loading,
                            color = CloudMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            if (hits.isEmpty() && !busy && error == null) {
                item {
                    Text(
                        text = s.extra.subtitleSearchHint,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    )
}

/** One downloadable subtitle result: title, meta line, and a download glyph. */
@Composable
private fun SubtitleResultRow(
    title: String,
    meta: String,
    downloading: Boolean,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(14.dp), tint = InkSurfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (downloading) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = BitCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text("⬇", color = BitCyan)
            }
        }
    }
}

@Composable
private fun DownloadField(value: String, placeholder: String, onChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmoothCornerShape(14.dp))
            .background(InkSurfaceVariant)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = CloudFaint, style = MaterialTheme.typography.bodyLarge)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize
            ),
            cursorBrush = SolidColor(BitCyan),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Draws the current side-loaded subtitle line. This is what makes the delay work
 * live: the chosen line is shifted by the offset at render time, instead of being
 * baked into the stream (which media3 never re-parses). The ticker lives here so
 * a moving subtitle does not recompose the whole player.
 */
/**
 * The seek bar plus its position/duration labels. It ticks itself so the
 * frequently changing position never recomposes the player controls.
 */
@Composable
private fun PlayerProgressRow(
    exo: Player,
    onScrub: (Long?) -> Unit,
    onSeek: (Long) -> Unit,
) {
    val s = LocalStrings.current
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    LaunchedEffect(exo) {
        while (true) {
            position = exo.currentPosition.coerceAtLeast(0L)
            duration = exo.duration.coerceAtLeast(0L)
            buffered = exo.bufferedPosition.coerceAtLeast(0L)
            delay(200)
        }
    }
    // A live stream cannot be scrubbed. A VOD still preparing has no duration
    // yet; it must not flash a LIVE badge or look scrubbable while it loads.
    val live = exo.isCurrentMediaItemLive
    val seekable = !live && duration > 0L
    PlayerSeekBar(
        positionMs = if (seekable) position else 0L,
        durationMs = duration,
        bufferedMs = if (seekable) buffered else 0L,
        enabled = seekable,
        contentDescription = s.extra.playbackSeek,
        onScrub = onScrub,
        onSeek = onSeek
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatTime(position),
            color = Color.White,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = if (live) s.extra3.liveBadge else formatTime(duration),
            color = if (live) BitCyan else CloudMuted,
            fontWeight = if (live) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/**
 * How close to the video's end a skip stamp's end must be for the button to read
 * "Next episode" instead of "Skip credits". Matches CloudStream's 20 seconds.
 */
private const val NEXT_EPISODE_TAIL_MS = 20_000L

@Composable
private fun PlayerSubtitleOverlay(
    exo: Player,
    cues: List<SubtitleCue>,
    offsetMs: Long,
    style: SubtitleStyle,
    controlsVisible: Boolean,
    /** True in the PiP window, where captions are sized to the window. */
    inPip: Boolean = false,
    modifier: Modifier = Modifier
) {
    var positionMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(exo, cues) {
        while (true) {
            positionMs = exo.currentPosition.coerceAtLeast(0L)
            delay(100)
        }
    }

    // The line to show right now: the last cue that has started once the delay is
    // added. Cues without a duration stay up until the next one.
    val line = remember(cues, positionMs, offsetMs) {
        subtitleLineAt(cues, positionMs, offsetMs)?.text
    }

    if (line != null) {
        // In the small PiP window the full-screen lift would push captions across
        // the whole window, so it shrinks there.
        val bottomPad by animateDpAsState(
            targetValue = if (inPip) {
                4.dp
            } else {
                style.elevationDp.dp + if (controlsVisible) SUBTITLE_RAISED_LIFT.dp else 0.dp
            },
            label = "subtitleBottomPad"
        )
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
                .padding(horizontal = if (inPip) 8.dp else 24.dp)
                .padding(bottom = bottomPad),
            contentAlignment = Alignment.Center
        ) {
            // A fixed sp is huge in the PiP window, so the size follows the window
            // height there instead of the user's full-screen setting.
            val fontSize = if (inPip) {
                (maxHeight.value * 0.06f).coerceIn(6f, 13f).sp
            } else {
                style.fontSizeSp.sp
            }
            Box(
                modifier = Modifier
                    .clip(SmoothCornerShape(if (inPip) 4.dp else 8.dp))
                    .background(
                        if (style.background) Color.Black.copy(alpha = 0.55f) else Color.Transparent
                    )
                    .padding(
                        horizontal = if (style.background) (if (inPip) 5.dp else 12.dp) else 0.dp,
                        vertical = if (style.background) (if (inPip) 2.dp else 5.dp) else 0.dp
                    )
            ) {
                Text(
                    text = if (style.uppercase) line.uppercase() else line,
                    color = Color(style.textColor),
                    fontSize = fontSize,
                    fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        shadow = if (style.outline) {
                            val radius = if (inPip) 2f else 5f
                            Shadow(Color.Black, Offset(radius * 0.4f, radius * 0.4f), radius)
                        } else {
                            null
                        }
                    )
                )
            }
        }
    }
}

/** One poll of the interpolation engine's counters while the sheet is open. */
private data class SmoothStats(
    val sourceFps: Float,
    val outputFps: Int,
    val targetFps: Int,
    val synthesized: Long,
    val emitted: Long,
    val pairs: Long,
    val unmatchedPercent: Int,
    val engine: String,
    val active: Boolean
)

/** Collects a short history for the live rate graph; 4 Hz is enough to read. */
@Composable
private fun SmoothMotionSheet(
    smoothMotion: MotionController,
    smoothEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    smoothCap: Int,
    onCapChange: (Int) -> Unit,
    showStats: Boolean,
    onShowStatsChange: (Boolean) -> Unit,
    screenHz: Float,
    matchTarget: Int,
    onClose: () -> Unit
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val status by smoothMotion.status.collectAsState()
    val history = rememberSmoothHistory(smoothMotion)
    val stats = history.lastOrNull()
    val statusText = smoothStatusText(status)
    val screenRounded = screenHz.roundToInt()
    val effectiveCap = when {
        screenHz <= 0f -> if (smoothCap == 0) 120 else smoothCap
        smoothCap == 0 -> screenRounded
        else -> minOf(smoothCap, screenRounded)
    }
    val targetFps = if (smoothCap == 0) matchTarget else smoothCap
    val twoPane = window.isLandscape && window.width >= 640.dp
    PickerDialog(
        windowInsets = rememberSymmetricSafeDrawing(),
        title = s.extra2.smoothMotion,
        subtitle = s.extra2.smoothMotionDesc,
        maxWidth = 760.dp,
        maxHeightFraction = 0.9f,
        onClose = onClose
    ) {
        if (twoPane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1.05f)) {
                    SmoothMotionControls(
                        smoothMotionLabel = s.extra2.smoothMotion,
                        smoothEnabled = smoothEnabled,
                        onEnabledChange = onEnabledChange,
                        showStats = showStats,
                        onShowStatsChange = onShowStatsChange,
                        smoothCap = smoothCap,
                        onCapChange = onCapChange,
                        screenRounded = screenRounded,
                        effectiveCap = effectiveCap,
                        status = status,
                        statusText = statusText
                    )
                }
                Column(Modifier.weight(0.95f)) {
                    SmoothMotionLivePanel(
                        smoothEnabled = smoothEnabled,
                        history = history,
                        stats = stats,
                        targetFps = targetFps,
                        screenHz = screenHz
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                SmoothMotionControls(
                    smoothMotionLabel = s.extra2.smoothMotion,
                    smoothEnabled = smoothEnabled,
                    onEnabledChange = onEnabledChange,
                    showStats = showStats,
                    onShowStatsChange = onShowStatsChange,
                    smoothCap = smoothCap,
                    onCapChange = onCapChange,
                    screenRounded = screenRounded,
                    effectiveCap = effectiveCap,
                    status = status,
                    statusText = statusText
                )
                Spacer(Modifier.height(16.dp))
                SmoothMotionLivePanel(
                    smoothEnabled = smoothEnabled,
                    history = history,
                    stats = stats,
                    targetFps = targetFps,
                    screenHz = screenHz
                )
            }
        }
    }
}

@Composable
private fun SmoothMotionControls(
    smoothMotionLabel: String,
    smoothEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    showStats: Boolean,
    onShowStatsChange: (Boolean) -> Unit,
    smoothCap: Int,
    onCapChange: (Int) -> Unit,
    screenRounded: Int,
    effectiveCap: Int,
    status: FrameInterpolationStatus?,
    statusText: String
) {
    val s = LocalStrings.current
    val statusColor = when (status) {
        is FrameInterpolationStatus.Active -> BitCyan
        FrameInterpolationStatus.NeedsRestart -> Color(0xFFFFB74D)
        else -> Color.White
    }
    val caps = remember(smoothCap, screenRounded) {
        val supported = listOf(60, 90, 120).filter {
            screenRounded <= 0 || it <= maxOf(60, screenRounded)
        }
        if (smoothCap != 0 && smoothCap !in supported) {
            (supported + smoothCap).sorted()
        } else {
            supported
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = statusColor,
                fontWeight = FontWeight.Bold
            )
            if (status == FrameInterpolationStatus.NeedsRestart) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = s.extra4.smRestartHint,
                    color = Color(0xFFFFB74D),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.extra4.smExperimentalNote,
                color = Color(0xFFFFB74D),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = smoothMotionLabel,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                BitToggle(checked = smoothEnabled, onCheckedChange = onEnabledChange)
            }
            SmoothDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.extra2.smShowStats,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                BitToggle(checked = showStats, onCheckedChange = onShowStatsChange)
            }
            SmoothDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = s.extra2.smRateCap,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = s.extra2.smCapEffective(effectiveCap),
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill(label = s.extra2.smMatchScreen, selected = smoothCap == 0) {
                        onCapChange(0)
                    }
                    caps.forEach { value ->
                        ChoicePill(label = "$value", selected = smoothCap == value) {
                            onCapChange(value)
                        }
                    }
                }
                if (smoothCap != 0 && screenRounded > smoothCap) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = s.extra2.smCapJudder(smoothCap, screenRounded),
                        color = Color(0xFFFFB74D),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = s.extra2.smAutoNote,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SmoothMotionLivePanel(
    smoothEnabled: Boolean,
    history: List<SmoothStats>,
    stats: SmoothStats?,
    targetFps: Int,
    screenHz: Float
) {
    val s = LocalStrings.current
    var advanced by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
            .padding(14.dp)
    ) {
        Text(
            text = s.extra2.smStats,
            color = CloudMuted,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        if (!smoothEnabled) {
            Text(
                text = s.extra4.smStatsIdle,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            return@Column
        }
        MotionFpsChart(
            history = history,
            targetFps = targetFps,
            chartHeight = 72.dp
        )
        Spacer(Modifier.height(12.dp))
        StatGrid(
            listOf(
                s.extra2.smSource to (
                    stats?.let { s.extra2.smFpsText(fmtFps(it.sourceFps)) } ?: "-"
                    ),
                s.extra2.smOutput to (
                    stats?.let { s.extra2.smFpsText(it.outputFps.toString()) } ?: "-"
                    ),
                s.extra2.smTarget to (
                    stats?.let { s.extra2.smFpsText(it.targetFps.toString()) } ?: "-"
                    ),
                s.extra2.smScreen to if (screenHz > 0f) {
                    s.extra2.smHzText(screenHz.roundToInt().toString())
                } else {
                    "-"
                }
            )
        )
        val unmatched = stats?.unmatchedPercent ?: -1
        if (unmatched >= 8) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = s.extra2.smHardMotion(unmatched),
                color = Color(0xFFFFB74D),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(10.dp))
        Pressable(onClick = { advanced = !advanced }) {
            Text(
                text = if (advanced) {
                    s.extra4.smHideAdvancedStats
                } else {
                    s.extra4.smAdvancedStats
                },
                color = BitCyan,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (advanced) {
            Spacer(Modifier.height(10.dp))
            StatGrid(
                listOf(
                    s.extra2.smSynthesized to (stats?.synthesized?.toString() ?: "-"),
                    s.extra2.smEmitted to (stats?.emitted?.toString() ?: "-"),
                    s.extra2.smPairs to (stats?.pairs?.toString() ?: "-"),
                    s.extra2.smUnmatched to if (unmatched >= 0) "$unmatched%" else "-"
                )
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${s.extra2.smEngine} ${stats?.engine?.takeIf { it.isNotBlank() } ?: "-"}",
                color = CloudMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun rememberSmoothHistory(
    smoothMotion: MotionController,
    maxSamples: Int = 90
): List<SmoothStats> {
    var history by remember(smoothMotion) { mutableStateOf<List<SmoothStats>>(emptyList()) }
    LaunchedEffect(smoothMotion) {
        while (true) {
            val sample = snapshotStats(smoothMotion.control)
            history = (history + sample).takeLast(maxSamples)
            delay(250)
        }
    }
    return history
}

/**
 * Trading-style live rate chart: source as a faint reference, interpolated
 * output as the bright line with a soft area fill, and the target as an amber
 * dashed guide. The latest numbers sit in the header so the graph does not need
 * a legend.
 */
@Composable
private fun MotionFpsChart(
    history: List<SmoothStats>,
    targetFps: Int,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 96.dp,
    compact: Boolean = false,
) {
    val latest = history.lastOrNull()
    val source = latest?.sourceFps ?: 0f
    val output = latest?.outputFps ?: 0
    val target = if (targetFps > 0) targetFps else latest?.targetFps ?: 60
    val sourceColor = Color(0xFF7C879B)
    val outputColor = Color(0xFF34D399)
    val targetColor = Color(0xFFFFB74D)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xE606090D))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        if (!compact) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "LIVE",
                color = outputColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${fmtFps(source)} → $output fps",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "TG $target",
                color = targetColor,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace
            )
        }
        Spacer(Modifier.height(6.dp))
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val maxValue = maxOf(
                target.toFloat() * 1.12f,
                history.maxOfOrNull { maxOf(it.sourceFps, it.outputFps.toFloat()) }?.times(1.12f)
                    ?: 0f,
                65f
            )
            val grid = Color(0xFF1A2230)
            for (i in 1..3) {
                val y = size.height * i / 4f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            for (i in 1..5) {
                val x = size.width * i / 6f
                drawLine(grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            }
            val targetY = size.height -
                (target / maxValue).coerceIn(0.05f, 0.95f) * size.height
            drawLine(
                color = targetColor.copy(alpha = 0.75f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)
            )
            if (history.size >= 2) {
                val stepX = size.width / (history.size - 1)
                fun pathOf(values: List<Float>): Path {
                    val path = Path()
                    values.forEachIndexed { index, value ->
                        val x = index * stepX
                        val y = size.height -
                            (value / maxValue).coerceIn(0.05f, 0.95f) * size.height
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    return path
                }
                val sourcePath = pathOf(history.map { it.sourceFps })
                drawPath(
                    path = sourcePath,
                    color = sourceColor.copy(alpha = 0.55f),
                    style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                )
                val outputValues = history.map { it.outputFps.toFloat() }
                val outputPath = pathOf(outputValues)
                val fillPath = Path().apply {
                    addPath(outputPath)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(outputColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = outputPath,
                    color = outputColor,
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
                val lastY = size.height -
                    (outputValues.last() / maxValue).coerceIn(0.05f, 0.95f) * size.height
                drawCircle(outputColor.copy(alpha = 0.25f), radius = 6f, center = Offset(size.width, lastY))
                drawCircle(outputColor, radius = 2.8f, center = Offset(size.width, lastY))
            } else {
                drawLine(
                    color = outputColor.copy(alpha = 0.55f),
                    start = Offset(0f, size.height * 0.72f),
                    end = Offset(size.width, size.height * 0.72f),
                    strokeWidth = 2f
                )
            }
        }
    }
}

@Composable
private fun smoothStatusText(status: FrameInterpolationStatus?): String {
    val s = LocalStrings.current
    return when (status) {
        null, FrameInterpolationStatus.Disabled -> s.extra2.smOff
        FrameInterpolationStatus.NeedsRestart -> s.extra2.smNeedsRestart
        FrameInterpolationStatus.Measuring -> s.extra2.smMeasuring
        is FrameInterpolationStatus.Active -> {
            val base = s.extra2.smActive(status.sourceFps, status.outputFps)
            when (status.limit) {
                FrameInterpolationStatus.RateLimit.SCREEN ->
                    "$base · ${s.extra2.smHeldByScreen(status.targetFps)}"
                FrameInterpolationStatus.RateLimit.RESOLUTION ->
                    "$base · ${s.extra2.smHeldByResolution(status.targetFps)}"
                FrameInterpolationStatus.RateLimit.NONE -> base
            }
        }
        is FrameInterpolationStatus.NotNeeded -> s.extra2.smNotNeeded(status.playingFps)
        FrameInterpolationStatus.Live -> s.extra2.smLive
        FrameInterpolationStatus.Hdr -> s.extra2.smHdr
        FrameInterpolationStatus.Hot -> s.extra2.smHot
        FrameInterpolationStatus.BatterySaver -> s.extra2.smBattery
        FrameInterpolationStatus.CannotKeepUp -> s.extra2.smCannotKeepUp
        FrameInterpolationStatus.Unsupported -> s.extra2.smGpuUnsupported
    }
}

@Composable
private fun ChoicePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Text(
            text = label,
            color = if (selected) Ink else Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurfaceVariant)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SmoothDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0x1AFFFFFF))
    )
}

/** Label/value tiles in two columns, so the stats read like a panel, not a list. */
@Composable
private fun StatGrid(rows: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, value) ->
                    StatTile(label, value, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(InkSurfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            color = CloudMuted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun fmtFps(value: Float): String = String.format(Locale.US, "%.2f", value)

/**
 * A plain readout of what the interpolation engine is doing. Drag it anywhere on
 * the screen; tap it to expand the counters. It is deliberately not a decorated
 * card: it is meant to be read, and it stays put while the rest of the chrome is
 * hidden.
 */
@Composable
private fun BoxScope.TelemetryOverlay(
    smoothMotion: MotionController,
    screenHz: Float,
    onOpen: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val window = LocalBitWindow.current
    val status by smoothMotion.status.collectAsState()
    val history = rememberSmoothHistory(smoothMotion)
    val stats = history.lastOrNull()
    var expanded by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var offset by remember {
        mutableStateOf(
            with(density) {
                Offset(
                    InterfacePrefs.statsX(context).dp.toPx(),
                    InterfacePrefs.statsY(context).dp.toPx()
                )
            }
        )
    }
    val screenWidth = with(density) { window.width.toPx() }
    val screenHeight = with(density) { window.height.toPx() }
    fun clamp(value: Offset): Offset = Offset(
        value.x.coerceIn(0f, (screenWidth - size.width).coerceAtLeast(0f)),
        value.y.coerceIn(0f, (screenHeight - size.height).coerceAtLeast(0f))
    )
    LaunchedEffect(screenWidth, screenHeight, size) {
        offset = clamp(offset)
    }
    val active = status is FrameInterpolationStatus.Active
    Column(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .onSizeChanged { size = it }
            .pointerInput(screenWidth, screenHeight, size) {
                detectDragGestures(
                    onDragEnd = {
                        with(density) {
                            InterfacePrefs.setStatsX(context, offset.x.toDp().value)
                            InterfacePrefs.setStatsY(context, offset.y.toDp().value)
                        }
                    }
                ) { change, drag ->
                    change.consume()
                    offset = clamp(offset + drag)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { expanded = !expanded }
            }
            .widthIn(max = 300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x99000000))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = smoothStatusText(status),
                color = if (active) BitCyan else Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (expanded) "▾" else "⋯",
                color = Color(0xFF9AA3B2),
                style = MaterialTheme.typography.labelMedium
            )
        }
        if (!expanded) {
            Spacer(Modifier.height(6.dp))
            MotionFpsChart(
                history = history,
                targetFps = stats?.targetFps ?: 60,
                modifier = Modifier.width(236.dp),
                chartHeight = 34.dp,
                compact = true
            )
            telemetryDetail(s.extra2, stats, screenHz)?.let { detail ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = detail,
                    color = Color(0xFF9AA3B2),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
            MotionFpsChart(
                history = history,
                targetFps = stats?.targetFps ?: 60,
                chartHeight = 76.dp
            )
            Spacer(Modifier.height(8.dp))
            TelemetryTable(
                rows = listOf(
                    s.extra2.smShortSource to (stats?.let { fmtFps(it.sourceFps) } ?: "-"),
                    s.extra2.smShortOutput to (stats?.outputFps?.toString() ?: "-"),
                    s.extra2.smShortTarget to (stats?.targetFps?.toString() ?: "-"),
                    s.extra2.smShortScreen to (
                        if (screenHz > 0f) screenHz.roundToInt().toString() else "-"
                        ),
                    s.extra2.smShortDrawn to (stats?.synthesized?.toString() ?: "-"),
                    s.extra2.smShortEmitted to (stats?.emitted?.toString() ?: "-"),
                    s.extra2.smShortPairs to (stats?.pairs?.toString() ?: "-"),
                    s.extra2.smShortUnmatched to (
                        stats?.unmatchedPercent?.takeIf { it >= 0 }?.let { "$it%" } ?: "-"
                        )
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${s.extra2.smEngine} ${stats?.engine?.takeIf { it.isNotBlank() } ?: "-"}",
                color = Color(0xFF9AA3B2),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Pressable(onClick = onOpen) {
                Text(
                    text = s.extra2.smOpenSheet,
                    color = BitCyan,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Screen rate, drawn/emitted frames and the unmatched share, in one tight line. */
private fun telemetryDetail(
    s: BitStringsExtra2,
    stats: SmoothStats?,
    screenHz: Float
): String? {
    if (stats == null) return null
    val hz = if (screenHz > 0f) s.smHzText(screenHz.roundToInt().toString()) else null
    val frames = "${stats.synthesized}/${stats.emitted}"
    val unmatched = if (stats.unmatchedPercent >= 0) "${stats.unmatchedPercent}%" else null
    return listOfNotNull(hz, frames, unmatched).joinToString(" · ")
}

/**
 * The player chip. It collects the status itself, so a status change repaints the
 * chip and not the whole player.
 */
@Composable
private fun SmoothMotionChip(smoothMotion: MotionController, onClick: () -> Unit) {
    val s = LocalStrings.current
    val status by smoothMotion.status.collectAsState()
    OptionChip(
        icon = R.drawable.ic_player_smooth,
        label = null,
        active = status is FrameInterpolationStatus.Active,
        contentDescription = s.extra2.smoothMotion,
        onClick = onClick
    )
}

/** One read of the engine counters, shared by the overlay and the sheet. */
private fun snapshotStats(control: FrameInterpolationControl): SmoothStats = SmoothStats(
    sourceFps = control.sourceFps,
    outputFps = control.outputFps,
    targetFps = control.targetFps,
    synthesized = control.synthesized,
    emitted = control.emitted,
    pairs = control.pairs,
    unmatchedPercent = control.unmatchedPercent,
    engine = control.engine,
    active = control.active
)

/** The highest refresh rate the panel advertises at its current resolution. */
private fun maxDisplayHz(context: Context): Float {
    val display = context.getSystemService(DisplayManager::class.java)
        ?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 120f
    return runCatching {
        val current = display.mode
        display.supportedModes
            .filter {
                it.physicalWidth == current.physicalWidth &&
                    it.physicalHeight == current.physicalHeight
            }
            .maxOf { it.refreshRate }
    }.getOrDefault(120f)
}

/**
 * Sets the window's preferred display mode to the closest rate. The system may
 * ignore it on some phones, but where it works the panel and the interpolated
 * output run at the same rate, which is what removes the periodic hitch.
 */
private fun applyPreferredMode(activity: Activity?, targetHz: Float) {
    val window = activity?.window ?: return
    val display = activity.getSystemService(DisplayManager::class.java)
        ?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
    val modes = runCatching { display.supportedModes }.getOrNull() ?: return
    if (modes.isEmpty()) return
    val attrs = window.attributes
    if (targetHz <= 0f) {
        attrs.preferredDisplayModeId = 0
    } else {
        // Prefer a mode at the current resolution: switching to a rate that only
        // exists at another size would resize the panel and glitch the picture.
        val current = runCatching { display.mode }.getOrNull()
        val sameSize = if (current != null) {
            modes.filter {
                it.physicalWidth == current.physicalWidth &&
                    it.physicalHeight == current.physicalHeight
            }
        } else {
            emptyList()
        }
        val candidates = sameSize.ifEmpty { modes.toList() }
        val best = candidates.minByOrNull { abs(it.refreshRate - targetHz) } ?: return
        attrs.preferredDisplayModeId = best.modeId
    }
    window.attributes = attrs
}

/** The panel's current refresh rate, updated when the system switches modes. */
@Composable
private fun rememberDisplayRefreshRate(context: Context): Float {
    val manager = remember(context) { context.getSystemService(DisplayManager::class.java) }
    var hz by remember {
        mutableFloatStateOf(
            manager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 0f
        )
    }
    DisposableEffect(manager) {
        if (manager == null) return@DisposableEffect onDispose {}
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    hz = manager.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: hz
                }
            }
        }
        manager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose { manager.unregisterDisplayListener(listener) }
    }
    return hz
}

/** A dense two-column label/value table for the expanded readout. */
@Composable
private fun TelemetryTable(rows: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (label, value) ->
                    TelemetryCell(label, value, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = Color(0xFF7A8494),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(34.dp)
        )
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
private fun loadPlayerScreenPrefs(context: Context): PlayerScreenPrefs = PlayerScreenPrefs(
    doubleTapMs = SettingsPrefs.doubleTapSeekMs(context),
    keepScreenOnPref = SettingsPrefs.keepScreenOn(context),
    longPressEnabled = SettingsPrefs.longPressSpeed(context),
    controlsTimeoutSec = SettingsPrefs.controlsTimeoutSec(context),
    gestureSeekEnabled = SettingsPrefs.gestureSeek(context),
    gestureBrightnessEnabled = SettingsPrefs.gestureBrightness(context),
    gestureVolumeEnabled = SettingsPrefs.gestureVolume(context),
    autoNextSource = SettingsPrefs.autoPlayNextSource(context),
    autoNextEpisode = SettingsPrefs.autoNextEpisode(context),
    skipIntroSeconds = SettingsPrefs.skipIntroSeconds(context),
    skipStampsEnabled = SettingsPrefs.skipStamps(context),
    autoSkipEnabled = SettingsPrefs.autoSkip(context),
    autoSkipCountdownSec = SettingsPrefs.autoSkipCountdown(context),
    defaultQuality = SettingsPrefs.defaultQualityHeight(context),
    showPlayerSource = InterfacePrefs.playerShowSource(context),
    showPlayerEpisode = InterfacePrefs.playerShowEpisode(context),
    showPlayerResolution = InterfacePrefs.playerShowResolution(context),
    showPlayerProgress = InterfacePrefs.playerShowProgress(context),
    showPlayerChips = InterfacePrefs.playerShowChips(context),
    playerIconsOnly = InterfacePrefs.playerIconsOnly(context),
    showSmoothChip = InterfacePrefs.playerShowSmooth(context),
    showPlayerTitle = InterfacePrefs.playerShowTitle(context),
    showPlayerLock = InterfacePrefs.playerShowLock(context),
    showPlayerSettings = InterfacePrefs.playerShowMore(context),
    orientationPref = SettingsPrefs.orientation(context),
    autoSubtitle = SettingsPrefs.autoSubtitle(context),
    pipEnabled = SettingsPrefs.pipEnabled(context),
    autoPip = SettingsPrefs.autoPip(context),
)

private fun buildPlayerDataSourceFactory(
    context: Context,
    variant: StreamVariant,
    title: String,
    apiName: String?
): DataSource.Factory {
    val link = runCatching {
        @Suppress("DEPRECATION")
        ExtractorLink(
            source = variant.source ?: "Bitstream",
            name = title,
            url = variant.url,
            referer = variant.referer ?: "",
            quality = 0,
            headers = decodeHeaders(variant.headers),
            type = when (variant.type) {
                "M3U8" -> ExtractorLinkType.M3U8
                "DASH" -> ExtractorLinkType.DASH
                else -> ExtractorLinkType.VIDEO
            }
        )
    }.getOrNull()

    val interceptor = runCatching {
        apiName?.let { APIHolder.getApiFromNameNull(it)?.getVideoInterceptor(link!!) }
    }.getOrNull()

    val client = if (interceptor != null) {
        app.baseClient.newBuilder().addInterceptor(interceptor).build()
    } else {
        app.baseClient
    }

    val userAgent = decodeHeaders(variant.headers).entries
        .firstOrNull { it.key.equals("User-Agent", true) }?.value ?: USER_AGENT

    val props = decodeHeaders(variant.headers).toMutableMap()
    variant.referer?.takeIf { it.isNotBlank() }?.let { ref ->
        if (props.keys.none { it.equals("referer", true) }) props["referer"] = ref
    }

    return OkHttpDataSource.Factory(client).setUserAgent(userAgent).apply {
        if (props.isNotEmpty()) setDefaultRequestProperties(props)
    }.let { DefaultDataSource.Factory(context, it) }
}

private fun createPlayer(
    context: Context,
    liveDataSourceFactory: MutableDataSourceFactory,
    subtitleParserFactory: SubtitleParserFactoryImpl,
    bufferProfile: List<Int>
): ExoPlayer = ExoPlayer.Builder(context)
    .setRenderersFactory(
        BoostRenderersFactory(context, SettingsPrefs.softwareDecoding(context))
    )
    .setMediaSourceFactory(
        DefaultMediaSourceFactory(liveDataSourceFactory)
            .setSubtitleParserFactory(subtitleParserFactory)
    )
    .setLoadControl(
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferProfile[0],
                bufferProfile[1],
                bufferProfile[2],
                bufferProfile[3]
            )
            .build()
    )
    .setHandleAudioBecomingNoisy(true)
    .setWakeMode(C.WAKE_MODE_NETWORK)
    .setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build(),
        true
    )
    .setSeekBackIncrementMs(10_000)
    .setSeekForwardIncrementMs(10_000)
    .build()

private fun createSmoothMotion(
    context: Context,
    exo: ExoPlayer,
    isTv: Boolean,
    smoothEnabled: Boolean,
    initialTarget: Int
): MotionController? = runCatching {
    if (isTv) return@runCatching null
    if (!FrameInterpolationSupport.isSupported(context)) return@runCatching null
    val motion = MotionController(context, exo).apply {
        enabled = smoothEnabled
        maxFps = initialTarget
    }
    try {
        if (smoothEnabled) {
            val effects: List<Effect> = listOf(FrameInterpolationEffect(motion.control))
            exo.setVideoEffects(effects)
            motion.effectInstalled = true
        }
        motion
    } catch (t: Throwable) {
        motion.release()
        throw t
    }
}.getOrNull()

private fun initialDownloadedSubs(
    context: Context,
    saved: SubtitleTitleState?,
    currentData: String?
): List<SubtitleFile> {
    if (saved == null || saved.episode != currentData) return emptyList()
    return saved.files
        .filter { SubtitleFiles.isUsableRef(context, it.url) }
        .map { subtitleFile(it.lang, it.url) }
}

private fun mergeSubtitleTracks(
    providerTracks: List<SubtitleTrack>,
    downloaded: List<SubtitleFile>
): List<SubtitleTrack> {
    return (providerTracks + downloaded.map { SubtitleTrack(it.url, it.lang, it.langTag) })
        .distinctBy { it.url }
}

private fun buildSubtitleMediaItem(
    variant: StreamVariant,
    subtitles: String?,
    downloaded: List<SubtitleFile>,
    uppercase: Boolean,
    tracks: List<SubtitleTrack>
): MediaItem {
    val subs = tracks.mapIndexedNotNull { index, track ->
        runCatching {
            val fixed = fixedSubtitleUrl(track.url)
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(fixed))
                .setId(track.url)
                .setMimeType(mimeForSubtitle(fixed))
                .setLanguage(track.langTag ?: track.lang.takeIf { it.isNotBlank() })
                .setLabel(subtitleDisplayLabel(track, index))
                .build()
        }.getOrNull()
    }
    return MediaItem.Builder()
        .setUri(variant.url)
        .apply { mimeForType(variant.type)?.let { setMimeType(it) } }
        .setMediaId(
            "${variant.url}|${subtitles.orEmpty().hashCode()}|" +
                "${downloaded.hashCode()}|up=$uppercase"
        )
        .setSubtitleConfigurations(subs)
        .build()
}

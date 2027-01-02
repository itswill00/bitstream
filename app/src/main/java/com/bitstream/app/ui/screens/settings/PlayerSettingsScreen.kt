package com.bitstream.app.ui.screens.settings

import android.os.Build
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.annotation.DrawableRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.engine.SkipStamps
import com.bitstream.app.engine.SubtitleLanguages
import com.bitstream.app.ui.components.switchRow
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.PickerDialog
import com.bitstream.app.ui.components.SectionLabel
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerSettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current

    var resume by remember { mutableStateOf(SettingsPrefs.resume(context)) }
    var autoPlay by remember { mutableStateOf(SettingsPrefs.autoPlay(context)) }
    var autoNextSource by remember { mutableStateOf(SettingsPrefs.autoPlayNextSource(context)) }
    var autoNextEpisode by remember { mutableStateOf(SettingsPrefs.autoNextEpisode(context)) }
    var keepScreenOn by remember { mutableStateOf(SettingsPrefs.keepScreenOn(context)) }
    var longPressSpeed by remember { mutableStateOf(SettingsPrefs.longPressSpeed(context)) }
    var seekMs by remember { mutableIntStateOf(SettingsPrefs.doubleTapSeekMs(context)) }
    var quality by remember { mutableIntStateOf(SettingsPrefs.defaultQualityHeight(context)) }
    var timeout by remember { mutableIntStateOf(SettingsPrefs.controlsTimeoutSec(context)) }
    var skipStampsEnabled by remember { mutableStateOf(SettingsPrefs.skipStamps(context)) }
    var autoSkip by remember { mutableStateOf(SettingsPrefs.autoSkip(context)) }
    var autoSkipCountdown by remember { mutableIntStateOf(SettingsPrefs.autoSkipCountdown(context)) }
    var autoSkipTypes by remember { mutableStateOf(SettingsPrefs.autoSkipTypes(context)) }
    var showAutoSkipTypes by remember { mutableStateOf(false) }
    var bufferProfile by remember { mutableIntStateOf(SettingsPrefs.bufferProfile(context)) }
    var softwareDecoding by remember { mutableStateOf(SettingsPrefs.softwareDecoding(context)) }
    var previewSeek by remember { mutableStateOf(SettingsPrefs.previewSeekBar(context)) }
    var pip by remember { mutableStateOf(SettingsPrefs.pipEnabled(context)) }
    var autoPip by remember { mutableStateOf(SettingsPrefs.autoPip(context)) }
    var gestureSeek by remember { mutableStateOf(SettingsPrefs.gestureSeek(context)) }
    var gestureBrightness by remember { mutableStateOf(SettingsPrefs.gestureBrightness(context)) }
    var gestureVolume by remember { mutableStateOf(SettingsPrefs.gestureVolume(context)) }
    var autoSubtitle by remember { mutableStateOf(SettingsPrefs.autoSubtitle(context)) }
    var preferredAudioLang by remember { mutableStateOf(SettingsPrefs.preferredAudioLang(context)) }
    var showAudioLangPicker by remember { mutableStateOf(false) }
    var audioLangQuery by remember { mutableStateOf("") }
    var orientation by remember { mutableIntStateOf(SettingsPrefs.orientation(context)) }
    // Touch and picture-in-picture settings do nothing with a remote.
    val isTv = LocalIsTv.current
    // TVs and Android 7 have no picture in picture.
    val pipSupported = !isTv &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    // Two balanced columns when the landscape window can fit them; every
    // section keeps its own rail of cards so the labels still span the page.
    val settingsColumns = if (window.isLandscape && window.width >= 720.dp) 2 else 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = window.contentPadding)
    ) {
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
        BackPill(label = "‹ ${s.back}", onClick = onBack)
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SettingsPageHeader(R.drawable.ic_set_play_circle, s.playerTitle, s.playerDesc)

        // ---- Playback ----
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SectionLabel(s.sectionPlayback, R.drawable.ic_set_play_circle)
        SettingsMasonry(columns = settingsColumns, gap = 0.dp, columnGap = 12.dp) {
        ToggleCard(R.drawable.ic_set_progress, s.resumePlayback, null, resume) {
            resume = it
            SettingsPrefs.setResume(context, it)
        }
        ToggleCard(R.drawable.ic_set_bolt, s.autoPlayFirst, null, autoPlay) {
            autoPlay = it
            SettingsPrefs.setAutoPlay(context, it)
        }
        ToggleCard(R.drawable.ic_set_swap, s.autoPlayNextSource, null, autoNextSource) {
            autoNextSource = it
            SettingsPrefs.setAutoPlayNextSource(context, it)
        }
        ToggleCard(R.drawable.ic_set_next, s.autoNextEpisode, null, autoNextEpisode) {
            autoNextEpisode = it
            SettingsPrefs.setAutoNextEpisode(context, it)
        }
        SegmentedCard(
            icon = R.drawable.ic_set_quality,
            title = s.defaultQuality,
            kind = SegmentKind.Quality,
            desc = s.defaultQualityDesc,
            options = SettingsPrefs.QUALITY_OPTIONS,
            selected = quality
        ) {
            quality = it
            SettingsPrefs.setDefaultQualityHeight(context, it)
        }

        }
        // ---- Controls ----
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SectionLabel(s.sectionControls, R.drawable.ic_set_tap)
        SettingsMasonry(columns = settingsColumns, gap = 0.dp, columnGap = 12.dp) {
        ToggleCard(R.drawable.ic_set_screen, s.keepScreenOn, s.keepScreenOnDesc, keepScreenOn) {
            keepScreenOn = it
            SettingsPrefs.setKeepScreenOn(context, it)
        }
        if (!isTv) {
            ToggleCard(R.drawable.ic_set_speed, s.longPressSpeed, s.longPressSpeedDesc, longPressSpeed) {
                longPressSpeed = it
                SettingsPrefs.setLongPressSpeed(context, it)
            }
            SegmentedCard(
                icon = R.drawable.ic_set_tap,
                title = s.doubleTapSeek,
                kind = SegmentKind.DoubleTap,
                desc = s.doubleTapSeekDesc,
                options = SettingsPrefs.SEEK_OPTIONS_MS,
                selected = seekMs
            ) {
                seekMs = it
                SettingsPrefs.setDoubleTapSeekMs(context, it)
            }
        }
        SegmentedCard(
            icon = R.drawable.ic_set_timer,
            title = s.controlsTimeout,
            kind = SegmentKind.Timeout,
            desc = s.controlsTimeoutDesc,
            options = SettingsPrefs.TIMEOUT_OPTIONS_S,
            selected = timeout
        ) {
            timeout = it
            SettingsPrefs.setControlsTimeoutSec(context, it)
        }
        if (!isTv) {
            SegmentedCard(
                icon = R.drawable.ic_set_rotate,
                title = s.extra.orientation,
                kind = SegmentKind.Orientation,
                desc = s.extra.orientationDesc,
                options = SettingsPrefs.ORIENTATION_OPTIONS,
                selected = orientation
            ) {
                orientation = it
                SettingsPrefs.setOrientation(context, it)
            }
        }
        if (pipSupported) {
            ToggleCard(R.drawable.ic_set_pip, s.extra.pictureInPicture, s.extra2.pipDesc, pip) {
                pip = it
                SettingsPrefs.setPipEnabled(context, it)
            }
        }
        // Entering by itself on a swipe home needs Android 12.
        if (pipSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ToggleCard(
                icon = R.drawable.ic_set_pip_auto,
                title = s.extra2.autoPipTitle,
                desc = s.extra2.autoPipDesc,
                checked = autoPip,
                enabled = pip
            ) {
                autoPip = it
                SettingsPrefs.setAutoPip(context, it)
            }
        }

        }
        // ---- Skip ----
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SectionLabel(s.extra2.sectionSkip, R.drawable.ic_set_skip)
        SettingsMasonry(columns = settingsColumns, gap = 0.dp, columnGap = 12.dp) {
        ToggleCard(R.drawable.ic_set_scissors, s.extra.skipStamps, s.extra.skipStampsDesc, skipStampsEnabled) {
            skipStampsEnabled = it
            SettingsPrefs.setSkipStamps(context, it)
        }
        ToggleCard(
            R.drawable.ic_set_bolt, s.extra2.autoSkipTitle, s.extra2.autoSkipDesc, autoSkip,
            enabled = skipStampsEnabled
        ) {
            autoSkip = it
            SettingsPrefs.setAutoSkip(context, it)
        }
        SegmentedCard(
            icon = R.drawable.ic_set_hourglass,
            title = s.extra2.autoSkipCountdownTitle,
            kind = SegmentKind.SkipCountdown,
            desc = s.extra3.autoSkipCountdownDesc,
            options = SettingsPrefs.AUTO_SKIP_OPTIONS_S,
            selected = autoSkipCountdown,
            enabled = autoSkip && skipStampsEnabled
        ) {
            autoSkipCountdown = it
            SettingsPrefs.setAutoSkipCountdown(context, it)
        }
        val selectedSkipTypes = SkipStamps.Kind.entries
            .filter { it.prefKey in autoSkipTypes }
            .map { skipKindLabel(s, it) }
        ActionCard(
            icon = R.drawable.ic_set_skip,
            title = s.extra4.autoSkipTypesTitle,
            desc = if (selectedSkipTypes.isEmpty()) {
                s.extra4.autoSkipTypesNone
            } else {
                selectedSkipTypes.joinToString(", ")
            },
            enabled = autoSkip && skipStampsEnabled
        ) {
            showAutoSkipTypes = true
        }

        }
        // ---- Subtitles ----
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SectionLabel(s.subtitles, R.drawable.ic_set_captions)
        SettingsMasonry(columns = 1, gap = 0.dp, columnGap = 12.dp) {
        ToggleCard(R.drawable.ic_set_captions, s.autoSubtitle, s.autoSubtitleDesc, autoSubtitle) {
            autoSubtitle = it
            SettingsPrefs.setAutoSubtitle(context, it)
        }

        }
        // ---- Audio ----
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SectionLabel(s.extra4.audioSection, R.drawable.ic_set_volume)
        SettingsMasonry(columns = 1, gap = 0.dp, columnGap = 12.dp) {
        ActionCard(
            icon = R.drawable.ic_set_volume,
            title = s.extra4.preferredAudioLang,
            desc = "${preferredAudioLang?.let { SubtitleLanguages.nativeName(it) } ?: s.extra.deviceLanguage} · " +
                s.extra4.preferredAudioLangDesc
        ) {
            audioLangQuery = ""
            showAudioLangPicker = true
        }

        }
        // ---- Performance ----
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SectionLabel(s.extra2.sectionPerformance, R.drawable.ic_set_gauge)
        SettingsMasonry(columns = settingsColumns, gap = 0.dp, columnGap = 12.dp) {
        SegmentedCard(
            icon = R.drawable.ic_set_gauge,
            title = s.extra.bufferTitle,
            kind = SegmentKind.Buffer,
            desc = s.extra.bufferDesc,
            options = SettingsPrefs.BUFFER_PROFILES.indices.toList(),
            selected = bufferProfile
        ) {
            bufferProfile = it
            SettingsPrefs.setBufferProfile(context, it)
        }
        ToggleCard(R.drawable.ic_set_chip, s.extra2.softwareDecodingTitle, s.extra2.softwareDecodingDesc, softwareDecoding) {
            softwareDecoding = it
            SettingsPrefs.setSoftwareDecoding(context, it)
        }
        if (!isTv) {
            ToggleCard(R.drawable.ic_set_preview, s.extra2.previewSeekBarTitle, s.extra2.previewSeekBarDesc, previewSeek) {
                previewSeek = it
                SettingsPrefs.setPreviewSeekBar(context, it)
            }
        }

        }
        if (!isTv) {
            // ---- Gestures ----
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
            SectionLabel(s.sectionGestures, R.drawable.ic_set_swipe)
            SettingsMasonry(columns = settingsColumns, gap = 0.dp, columnGap = 12.dp) {
            ToggleCard(R.drawable.ic_set_swipe, s.gestureSeek, null, gestureSeek) {
                gestureSeek = it
                SettingsPrefs.setGestureSeek(context, it)
            }
            ToggleCard(R.drawable.ic_set_sun, s.gestureBrightness, null, gestureBrightness) {
                gestureBrightness = it
                SettingsPrefs.setGestureBrightness(context, it)
            }
            ToggleCard(R.drawable.ic_set_volume, s.gestureVolume, null, gestureVolume) {
                gestureVolume = it
                SettingsPrefs.setGestureVolume(context, it)
            }
            ActionCard(
                icon = R.drawable.ic_set_swipe,
                title = s.extra.gestureHintsTitle,
                desc = s.extra4.gestureHintsReplayDesc
            ) {
                SettingsPrefs.setGestureHintsSeen(context, false)
                NoticeBus.show(s.extra4.gestureHintsReset)
            }

            }
        }
        Spacer(Modifier.height(window.overlayBottomPadding))
    }

    if (showAudioLangPicker) {
        PickerDialog(
            title = s.extra4.preferredAudioLang,
            subtitle = s.extra4.preferredAudioLangDesc,
            maxWidth = 520.dp,
            onClose = { showAudioLangPicker = false }
        ) {
            GlassSearchField(
                value = audioLangQuery,
                placeholder = s.search,
                onChange = { audioLangQuery = it }
            )
            Spacer(Modifier.height(10.dp))
            val codes = remember(audioLangQuery) {
                val q = audioLangQuery.trim().lowercase()
                if (q.isEmpty()) SubtitleLanguages.selectableCodes
                else SubtitleLanguages.selectableCodes.filter { code ->
                    ("${SubtitleLanguages.nativeName(code)} " +
                        "${SubtitleLanguages.displayName(code).orEmpty()} $code")
                        .lowercase()
                        .contains(q)
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (audioLangQuery.isBlank()) {
                    PickerChoiceChip(
                        label = s.extra.deviceLanguage,
                        selected = preferredAudioLang == null
                    ) {
                        preferredAudioLang = null
                        SettingsPrefs.setPreferredAudioLang(context, null)
                        showAudioLangPicker = false
                    }
                }
                if (codes.isEmpty()) {
                    Text(
                        text = s.extra2.noMatches,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                codes.forEach { code ->
                    PickerChoiceChip(
                        label = SubtitleLanguages.nativeName(code),
                        selected = preferredAudioLang == code
                    ) {
                        preferredAudioLang = code
                        SettingsPrefs.setPreferredAudioLang(context, code)
                        showAudioLangPicker = false
                    }
                }
            }
        }
    }

    if (showAutoSkipTypes) {
        PickerDialog(
            title = s.extra4.autoSkipTypesTitle,
            subtitle = s.extra4.autoSkipTypesDesc,
            maxWidth = 520.dp,
            onClose = { showAutoSkipTypes = false }
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkipStamps.Kind.entries.forEach { kind ->
                    val key = kind.prefKey
                    val selected = key in autoSkipTypes
                    PickerChoiceChip(label = skipKindLabel(s, kind), selected = selected) {
                        autoSkipTypes = if (selected) autoSkipTypes - key else autoSkipTypes + key
                        SettingsPrefs.setAutoSkipTypes(context, autoSkipTypes)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickerChoiceChip(
                    label = s.all,
                    selected = autoSkipTypes.containsAll(SettingsPrefs.AUTO_SKIP_TYPE_KEYS)
                ) {
                    autoSkipTypes = SettingsPrefs.AUTO_SKIP_TYPE_KEYS.toSet()
                    SettingsPrefs.setAutoSkipTypes(context, autoSkipTypes)
                }
                PickerChoiceChip(
                    label = s.extra4.autoSkipTypesNone,
                    selected = autoSkipTypes.isEmpty()
                ) {
                    autoSkipTypes = emptySet()
                    SettingsPrefs.setAutoSkipTypes(context, autoSkipTypes)
                }
            }
        }
    }
}

private fun skipKindLabel(
    s: com.bitstream.app.ui.i18n.BitStrings,
    kind: SkipStamps.Kind
): String = when (kind) {
    SkipStamps.Kind.Intro -> s.extra4.skipTypeIntro
    SkipStamps.Kind.Recap -> s.extra4.skipTypeRecap
    SkipStamps.Kind.Credits -> s.extra4.skipTypeCredits
    SkipStamps.Kind.Preview -> s.extra4.skipTypePreview
}

@Composable
private fun ToggleCard(
    @DrawableRes icon: Int,
    title: String,
    desc: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val haptics = rememberHaptics()
    val onToggle: (Boolean) -> Unit = {
        haptics.play(if (it) Haptic.ToggleOn else Haptic.ToggleOff)
        onChange(it)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .padding(vertical = 5.dp)
            .clip(SmoothCornerShape(18.dp))
            .background(InkSurface)
            .switchRow(
                checked = checked,
                enabled = enabled,
                onChange = onToggle
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!desc.isNullOrBlank()) {
                Text(text = desc, style = MaterialTheme.typography.bodySmall, color = CloudMuted)
            }
        }
        Spacer(Modifier.width(12.dp))
        BitToggle(
            checked = checked,
            onCheckedChange = onToggle,
            enabled = enabled,
            visualOnly = true
        )
    }
}

@Composable
private fun ActionCard(
    @DrawableRes icon: Int,
    title: String,
    desc: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Pressable(
        onClick = { if (enabled) onClick() },
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clip(SmoothCornerShape(18.dp))
                .background(InkSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(icon)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = desc, style = MaterialTheme.typography.bodySmall, color = CloudMuted)
            }
            Spacer(Modifier.width(10.dp))
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SegmentedCard(
    @DrawableRes icon: Int,
    title: String,
    desc: String?,
    options: List<Int>,
    selected: Int,
    kind: SegmentKind,
    enabled: Boolean = true,
    onChange: (Int) -> Unit
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .padding(vertical = 5.dp)
            .clip(SmoothCornerShape(18.dp))
            .background(InkSurface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIcon(icon)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!desc.isNullOrBlank()) {
                    Text(text = desc, style = MaterialTheme.typography.bodySmall, color = CloudMuted)
                }
            }
        }
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
        // Wrapped, so a picked value is never scrolled out of sight.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                Segment(
                    label = segmentLabel(s, kind, option),
                    selected = option == selected
                ) { if (enabled) onChange(option) }
            }
        }
    }
}

/** How a group's values read. Chosen by kind, not by comparing translated titles. */
private enum class SegmentKind { Quality, Timeout, Buffer, DoubleTap, SkipCountdown, Orientation }

private fun segmentLabel(
    s: com.bitstream.app.ui.i18n.BitStrings,
    kind: SegmentKind,
    value: Int
): String = when (kind) {
    SegmentKind.Quality -> when {
        value <= 0 -> s.auto
        value >= 2160 -> "4K"
        else -> "${value}p"
    }
    SegmentKind.Timeout -> if (value <= 0) s.never else s.secondsShort(value)
    SegmentKind.Buffer -> when (value) {
        0 -> s.extra.bufferLow
        1 -> s.extra.bufferBalanced
        2 -> s.extra.bufferSmooth
        else -> s.extra.bufferMax
    }
    SegmentKind.DoubleTap -> s.secondsShort(value / 1000)
    SegmentKind.SkipCountdown ->
        if (value <= 0) s.extra4.autoSkipInstant else s.secondsShort(value)
    SegmentKind.Orientation -> when (value) {
        0 -> s.auto
        1 -> s.extra.orientationLandscape
        else -> s.extra.orientationPortrait
    }
}

@Composable
private fun Segment(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = Modifier.semantics { this.selected = selected }) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurfaceVariant)
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Ink else Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

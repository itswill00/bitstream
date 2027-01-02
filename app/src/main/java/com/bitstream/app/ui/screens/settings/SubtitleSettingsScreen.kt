package com.bitstream.app.ui.screens.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.bitstream.app.R
import com.bitstream.app.engine.SubtitleLanguages
import com.bitstream.app.engine.SubtitlePrefs
import com.bitstream.app.engine.SubtitleStyle
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.PickerDialog
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.SubtitleStyleEditor
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleSettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    var style by remember { mutableStateOf(SubtitlePrefs.style(context)) }
    var preferredLang by remember { mutableStateOf(SettingsPrefs.preferredSubtitleLang(context)) }
    var showLangPicker by remember { mutableStateOf(false) }
    var langQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = window.contentPadding)
    ) {
        Spacer(Modifier.height(if (window.isCompactLandscape) 4.dp else 12.dp))
        BackPill(label = "‹ ${s.back}", onClick = onBack)
        Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 20.dp))
        SettingsPageHeader(R.drawable.ic_set_captions, s.subtitleSettings, s.subtitleSettingsDesc)
        Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 16.dp))

        val saveStyle: (SubtitleStyle) -> Unit = {
            style = it
            SubtitlePrefs.saveStyle(context, it)
        }
        val langRow: @Composable () -> Unit = {
            SubtitleLangRow(
                icon = R.drawable.ic_set_language,
                title = s.extra.preferredSubtitleLang,
                desc = s.extra.preferredSubtitleLangDesc,
                value = preferredLang?.let { SubtitleLanguages.nativeName(it) } ?: s.extra.deviceLanguage,
                onClick = {
                    langQuery = ""
                    showLangPicker = true
                }
            )
        }
        if (window.isLandscape) {
            // Landscape pairs the live preview with the controls instead of
            // spending the whole height previewing first and editing below.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(0.42f)) {
                    SubtitlePreview(style, height = if (window.isCompactLandscape) 132.dp else 168.dp)
                    Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 8.dp else 14.dp))
                    langRow()
                }
                Column(Modifier.weight(0.58f)) {
                    SubtitleStyleEditor(style = style, onStyleChange = saveStyle)
                }
            }
        } else {
            SubtitlePreview(style)
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 10.dp else 16.dp))
            SubtitleStyleEditor(style = style, onStyleChange = saveStyle)
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 11.dp else 18.dp))
            langRow()
        }

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 14.dp else 24.dp))
        Text(
            text = buildString {
                append(s.brand)
                append(" • ")
                append(s.subtitleSettings)
            },
            style = MaterialTheme.typography.bodySmall,
            color = BitCyan
        )
        Spacer(Modifier.height(window.overlayBottomPadding))
    }

    if (showLangPicker) {
        PickerDialog(
            title = s.extra.preferredSubtitleLang,
            maxWidth = 520.dp,
            onClose = { showLangPicker = false }
        ) {
            GlassSearchField(
                value = langQuery,
                placeholder = s.search,
                onChange = { langQuery = it }
            )
            Spacer(Modifier.height(10.dp))
            val codes = remember(langQuery) {
                val q = langQuery.trim().lowercase()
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
                if (langQuery.isBlank()) {
                    PickerChoiceChip(
                        label = s.extra.deviceLanguage,
                        selected = preferredLang == null
                    ) {
                        preferredLang = null
                        SettingsPrefs.setPreferredSubtitleLang(context, null)
                        showLangPicker = false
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
                        selected = preferredLang == code
                    ) {
                        preferredLang = code
                        SettingsPrefs.setPreferredSubtitleLang(context, code)
                        // Picking a language is a request to use it, so make sure the
                        // auto-subtitle switch is on rather than silently doing nothing.
                        SettingsPrefs.setAutoSubtitle(context, true)
                        showLangPicker = false
                    }
                }
            }
        }
    }
}

/**
 * A settings row showing a value and opening a picker. Styled like the back
 * pill so it sits on the same glass language as the rest of this screen.
 */
@Composable
private fun SubtitleLangRow(
    @DrawableRes icon: Int,
    title: String,
    desc: String,
    value: String,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(16.dp), tint = InkSurfaceVariant)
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted
                )
                // Under the text: beside it, a long language name squeezed the
                // description into a narrow column.
                Spacer(Modifier.height(4.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = BitCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Live preview of the current subtitle style over a video-ish backdrop, so the
 * size, colour, outline, background and capitalisation are visible while editing.
 */
@Composable
private fun SubtitlePreview(style: SubtitleStyle, height: Dp = 168.dp) {
    val sample = LocalStrings.current.extra.subtitlePreviewSample
    val shown = if (style.uppercase) sample.uppercase() else sample
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(SmoothCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF232A40), Color(0xFF0B0D12))))
            // Raised like on video, so the Position slider visibly moves it.
            .padding(top = 8.dp, bottom = 8.dp + (style.elevationDp / 2).dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = shown,
            textAlign = TextAlign.Center,
            style = TextStyle(
                color = Color(style.textColor),
                fontSize = style.fontSizeSp.sp,
                fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
                shadow = if (style.outline) {
                    Shadow(color = Color.Black, offset = Offset.Zero, blurRadius = 8f)
                } else {
                    null
                }
            ),
            modifier = if (style.background) {
                Modifier
                    .clip(SmoothCornerShape(6.dp))
                    .background(Color(0xB3000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            } else {
                Modifier.padding(horizontal = 12.dp)
            }
        )
    }
}

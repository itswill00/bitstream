package com.bitstream.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.tv.leaveField
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.R
import com.bitstream.app.data.TmdbPrefs
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.TmdbMeta
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.delay

/**
 * Optional TMDB credential override. Cast photos, episode stills, genres and
 * related titles all share this key; leaving it empty keeps the bundled key.
 */
@Composable
fun TmdbSettingsScreen(onBack: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    var apiKey by remember { mutableStateOf(TmdbPrefs.apiKey(context)) }
    var savedKey by remember { mutableStateOf(apiKey) }
    val latestKey by rememberUpdatedState(apiKey)

    fun persist(value: String) {
        if (value == savedKey) return
        savedKey = value
        TmdbPrefs.setApiKey(context, value)
        TmdbMeta.clearCache()
        TmdbGenres.clearCache()
    }

    LaunchedEffect(apiKey) {
        delay(350)
        persist(apiKey)
    }
    DisposableEffect(Unit) {
        onDispose { persist(latestKey) }
    }

    fun openKeyPage() {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.themoviedb.org/settings/api"))
            )
        }
    }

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
        SettingsPageHeader(R.drawable.ic_set_film, s.extra4.tmdbTitle, s.extra4.tmdbDesc)
        Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                .padding(16.dp)
        ) {
            Text(
                text = if (apiKey.isNotBlank()) s.extra4.tmdbUsingCustom else s.extra4.tmdbUsingBuiltin,
                color = if (apiKey.isNotBlank()) BitCyan else CloudMuted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            TmdbKeyField(
                label = s.extra4.tmdbApiKey,
                value = apiKey,
                placeholder = s.extra4.tmdbApiKey,
                hint = s.extra4.tmdbKeyHint
            ) { apiKey = it }
            Spacer(Modifier.height(8.dp))
            Pressable(onClick = ::openKeyPage) {
                Text(
                    text = "${s.extra4.tmdbGetKey} ›",
                    color = BitCyan,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (apiKey.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                GhostButton(text = s.extra4.tmdbClear, modifier = Modifier.fillMaxWidth()) {
                    confirmClear = true
                }
            }
        }
        Spacer(Modifier.height(window.overlayBottomPadding))
    }
    if (confirmClear) {
        ConfirmDialog(
            title = s.extra4.tmdbClear,
            message = s.extra4.tmdbClearConfirm,
            confirmLabel = s.extra4.tmdbClear,
            cancelLabel = s.cancel,
            onConfirm = {
                confirmClear = false
                apiKey = ""
                persist("")
            },
            onCancel = { confirmClear = false }
        )
    }
}

@Composable
private fun TmdbKeyField(
    label: String,
    value: String,
    placeholder: String,
    hint: String,
    onValueChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isTv = LocalIsTv.current
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = CloudMuted)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(14.dp), tint = InkSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = CloudFaint, style = MaterialTheme.typography.bodyLarge)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    showKeyboardOnFocus = !isTv,
                    keyboardType = KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.leaveField(isTv, keyboard) }
                ),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize
                ),
                cursorBrush = SolidColor(BitCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    // The label only while empty, or it hides the typed text from TalkBack.
                    .then(if (value.isEmpty()) Modifier.semantics { contentDescription = label } else Modifier)
            )
        }
        if (hint.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(hint, style = MaterialTheme.typography.bodySmall, color = CloudMuted)
        }
    }
}

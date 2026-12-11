package com.bitstream.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.SubtitleAccountPrefs
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.OpenSubtitles
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import kotlinx.coroutines.launch

@Composable
fun OnlineSubtitlesScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf(SubtitleAccountPrefs.username(context)) }
    var password by remember { mutableStateOf(SubtitleAccountPrefs.password(context)) }
    var apiKey by remember { mutableStateOf(SubtitleAccountPrefs.apiKey(context)) }
    var signedIn by remember { mutableStateOf(SubtitleAccountPrefs.token(context) != null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Pressable(onClick = onBack) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "‹ ${s.back}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = s.onlineSubtitles,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(s.osHint, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)

        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkSurface)
                .padding(16.dp)
        ) {
            Text(
                text = if (signedIn) s.osSignedIn else s.osNotSignedIn,
                style = MaterialTheme.typography.titleMedium,
                color = if (signedIn) BitCyan else CloudMuted,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(14.dp))
            AccountField(apiKey, s.osApiKey) {
                apiKey = it
                SubtitleAccountPrefs.saveApiKey(context, it)
            }
            Spacer(Modifier.height(4.dp))
            Text(s.osApiKeyHint, style = MaterialTheme.typography.bodySmall, color = CloudMuted)
            Spacer(Modifier.height(12.dp))
            AccountField(username, s.osUsername) { username = it }
            Spacer(Modifier.height(10.dp))
            AccountField(password, s.osPassword) { password = it }
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (signedIn) {
                    AccountButton(s.osSignOut) {
                        SubtitleAccountPrefs.saveToken(context, null)
                        signedIn = false
                    }
                } else {
                    AccountButton(s.osSignIn, busy) {
                        busy = true
                        error = null
                        scope.launch {
                            val result = OpenSubtitles.login(apiKey.trim(), username.trim(), password)
                            busy = false
                            if (result.token == null) {
                                AppLog.w("OpenSubtitles", "sign-in rejected: ${result.error}")
                                error = result.error?.takeIf { it.isNotBlank() } ?: s.osLoginFailed
                            } else {
                                SubtitleAccountPrefs.saveCredentials(context, username.trim(), password)
                                SubtitleAccountPrefs.saveToken(context, result.token)
                                signedIn = true
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun AccountField(value: String, placeholder: String, onChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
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

@Composable
private fun AccountButton(label: String, busy: Boolean = false, onClick: () -> Unit) {
    Pressable(onClick = { if (!busy) onClick() }) {
        Box(
            modifier = Modifier
                .widthIn(min = 120.dp)
                .clip(RoundedCornerShape(50))
                .background(BitCyan)
                .padding(horizontal = 20.dp, vertical = 10.dp),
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
                    text = label,
                    color = Ink,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

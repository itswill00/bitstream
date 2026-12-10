package com.bitstream.app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.bitstream.app.BuildConfig
import com.bitstream.app.data.AppInfo
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

@Composable
fun SettingsScreen(
    language: String,
    onLanguageChange: (String) -> Unit,
    onOpenProviders: () -> Unit,
    onOpenPlayerSettings: () -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val state by Engine.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = s.settingsTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(16.dp))
        EngineCard(
            syncing = state.syncing,
            message = state.message,
            providers = state.providers,
            plugins = state.plugins,
            logs = state.logs,
            onResync = {
                if (!state.syncing) {
                    HomeFeedCache.clear(context)
                    Engine.resync(context)
                }
            },
            onShareLog = {
                val log = state.logs.joinToString("\n").ifBlank { "(empty)" }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, log)
                }
                context.startActivity(Intent.createChooser(intent, "Engine log"))
            }
        )

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.sectionPlayback)
        SettingItem(s.sourceProvider, s.sourceProviderDesc, onClick = onOpenProviders)
        SettingItem(s.player, s.playerDesc, onClick = onOpenPlayerSettings)
        SettingItem(s.subtitleSettings, s.subtitleSettingsDesc, onClick = onOpenSubtitleSettings)

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.sectionApp)
        LanguageSelector(language = language, onChange = onLanguageChange)
        Spacer(Modifier.height(10.dp))
        SettingItem(s.replayOnboarding, s.replayOnboardingDesc, onClick = onReplayOnboarding)

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.aboutApp)
        AboutCard()
        Spacer(Modifier.height(10.dp))
        DeveloperCard(
            onOpenProfile = { openUrl(context, AppInfo.GITHUB_USER_URL) }
        )
        Spacer(Modifier.height(10.dp))
        CreditsCard()

        Spacer(Modifier.height(120.dp))
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = BitCyan,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun EngineCard(
    syncing: Boolean,
    message: String,
    providers: Int,
    plugins: Int,
    logs: List<String>,
    onResync: () -> Unit,
    onShareLog: () -> Unit
) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurface)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = s.engine,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (syncing) {
                CircularProgressIndicator(
                    color = BitCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = s.providersPlugins(providers, plugins),
            style = MaterialTheme.typography.bodyLarge,
            color = BitCyan,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(text = message, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)

        if (logs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = logs.takeLast(6).joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium,
                color = CloudMuted,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(text = if (syncing) s.syncing else s.syncNow) { onResync() }
            PillButton(text = "Share log") { onShareLog() }
        }
    }
}

@Composable
private fun AboutCard() {
    val s = LocalStrings.current
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurface)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BitstreamMark(size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.appName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BitCyan
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = s.tagline,
            style = MaterialTheme.typography.bodyMedium,
            color = CloudMuted
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(text = s.openRepository) { openUrl(context, AppInfo.GITHUB_REPO_URL) }
            PillButton(text = s.shareApp) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Bitstream — ${AppInfo.GITHUB_REPO_URL}"
                    )
                }
                context.startActivity(Intent.createChooser(intent, s.shareApp))
            }
        }
    }
}

@Composable
private fun DeveloperCard(onOpenProfile: () -> Unit) {
    val s = LocalStrings.current
    Pressable(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkSurface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(BitBlue, BitViolet, BitCyan))
                    )
            ) {
                AsyncImage(
                    model = AppInfo.AVATAR_URL,
                    contentDescription = AppInfo.DEVELOPER,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.developedBy,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted
                )
                Text(
                    text = AppInfo.DEVELOPER,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = s.viewProfile,
                    style = MaterialTheme.typography.bodySmall,
                    color = BitCyan
                )
            }
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun CreditsCard() {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurface)
            .padding(16.dp)
    ) {
        Text(
            text = s.credits,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(10.dp))
        CreditLine(s.creditCloudstream)
        CreditLine(s.creditBackdrop)
        CreditLine(s.creditProviders)
        Spacer(Modifier.height(12.dp))
        Text(
            text = s.disclaimer,
            style = MaterialTheme.typography.bodySmall,
            color = CloudFaint
        )
    }
}

@Composable
private fun CreditLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(BitCyan)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = CloudMuted
        )
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun LanguageSelector(language: String, onChange: (String) -> Unit) {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurface)
            .padding(16.dp)
    ) {
        Text(
            text = s.language,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(text = s.languageDesc, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LangOption(s.english, language !in listOf("in", "id")) { onChange("en") }
            LangOption(s.indonesian, language in listOf("in", "id")) { onChange("in") }
        }
    }
}

@Composable
private fun LangOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        label = "langBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else CloudMuted,
        label = "langFg"
    )
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SettingItem(title: String, subtitle: String, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkSurface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
            }
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
}

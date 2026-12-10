package com.bitstream.app.ui.screens.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.GradientButton
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface

@Composable
fun OnboardingScreen(
    onStart: () -> Unit,
    onSecondary: () -> Unit = {}
) {
    val s = LocalStrings.current

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val rise by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(600),
        label = "onboardingRise"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B0D12), Color(0xFF101A2E), Color(0xFF0B0D12))
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(BitBlue.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(540f, 260f),
                        radius = 720f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp)
                .scale(0.96f + 0.04f * rise),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.5f))

            BitstreamMark(size = 92.dp)

            Spacer(Modifier.height(28.dp))

            Text(
                text = s.appName,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = s.tagline,
                style = MaterialTheme.typography.titleMedium,
                color = BitCyan
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = s.onboardingSub,
                style = MaterialTheme.typography.bodyLarge,
                color = CloudMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(36.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureRow("⚡", s.featReadyTitle, s.featReadyDesc)
                FeatureRow("🎬", s.featWatchTitle, s.featWatchDesc)
                FeatureRow("🧩", s.featExtTitle, s.featExtDesc)
            }

            Spacer(Modifier.weight(1f))

            GradientButton(text = s.startWatching, modifier = Modifier.fillMaxWidth()) { onStart() }

            Spacer(Modifier.height(10.dp))

            GhostButton(text = s.learnMore, modifier = Modifier.fillMaxWidth()) { onSecondary() }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun FeatureRow(emoji: String, title: String, desc: String) {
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
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Ink),
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodyMedium,
                color = CloudMuted
            )
        }
    }
}
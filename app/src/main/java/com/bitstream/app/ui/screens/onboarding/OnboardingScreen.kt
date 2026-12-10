package com.bitstream.app.ui.screens.onboarding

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.GradientButton
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface

@Composable
fun OnboardingScreen(
    onStart: () -> Unit,
    onSecondary: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B0D12), Color(0xFF101A2E), Color(0xFF0B0D12))
                )
            )
    ) {
        // Ambient glow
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
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.5f))

            BitstreamMark(size = 92.dp)

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Bitstream",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Install. Watch. Done.",
                style = MaterialTheme.typography.titleMedium,
                color = BitCyan
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Nggak perlu setting repo, nggak perlu login. " +
                    "Buka aplikasi dan langsung tonton.",
                style = MaterialTheme.typography.bodyLarge,
                color = CloudMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(36.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureRow(
                    emoji = "⚡",
                    title = "Siap pakai",
                    desc = "Repo bawaan sudah terpasang."
                )
                FeatureRow(
                    emoji = "🎬",
                    title = "Langsung tonton",
                    desc = "Provider aktif sejak pertama buka."
                )
                FeatureRow(
                    emoji = "🧩",
                    title = "Bebas dikembangkan",
                    desc = "Dukungan extension CloudStream."
                )
            }

            Spacer(Modifier.weight(1f))

            GradientButton(
                text = "Mulai Nonton",
                modifier = Modifier.fillMaxWidth()
            ) { onStart() }

            Spacer(Modifier.height(10.dp))

            GhostButton(
                text = "Pelajari dulu",
                modifier = Modifier.fillMaxWidth()
            ) { onSecondary() }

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
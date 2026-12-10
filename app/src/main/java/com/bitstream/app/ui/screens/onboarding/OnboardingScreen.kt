package com.bitstream.app.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.GradientButton
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant

private data class OnboardPage(
    val emoji: String,
    val title: String,
    val desc: String,
    val accent: Color
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val s = LocalStrings.current
    var page by remember { mutableIntStateOf(0) }

    val pages = listOf(
        OnboardPage("🎬", s.ob1Title, s.ob1Desc, BitBlue),
        OnboardPage("🧩", s.ob2Title, s.ob2Desc, BitViolet),
        OnboardPage("⚡", s.ob3Title, s.ob3Desc, BitCyan)
    )
    val isLast = page == pages.lastIndex

    val transition = rememberInfiniteTransition(label = "onboard")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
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
        // Ambient glows.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(BitBlue.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(560f + drift * 60f, 240f),
                        radius = 760f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(BitViolet.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(120f - drift * 40f, 1400f),
                        radius = 640f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 26.dp)
        ) {
            // Header.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitstreamMark(size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = s.appName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Pressable(onClick = onFinish) {
                    Text(
                        text = s.onboardSkip,
                        color = CloudMuted,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.weight(0.35f))

            // Paged content.
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn(tween(280))
                    val exit = slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180))
                    enter togetherWith exit
                },
                label = "onboardPage"
            ) { index ->
                val current = pages[index]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(128.dp)
                            .clip(RoundedCornerShape(34.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(current.accent.copy(alpha = 0.35f), InkSurfaceVariant)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = current.emoji, style = MaterialTheme.typography.displayMedium)
                    }
                    Spacer(Modifier.height(30.dp))
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = current.desc,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CloudMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            Spacer(Modifier.weight(0.7f))

            // Dots.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.indices.forEach { i ->
                    val selected = i == page
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(if (selected) 26.dp else 8.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) BitCyan else InkSurfaceVariant)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            GradientButton(
                text = if (isLast) s.startWatching else s.onboardNext,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLast) onFinish() else page++
            }

            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = page > 0,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "onboardBack"
            ) { showBack ->
                if (showBack) {
                    GhostButton(text = s.back, modifier = Modifier.fillMaxWidth()) { page-- }
                } else {
                    Box(Modifier.height(48.dp))
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

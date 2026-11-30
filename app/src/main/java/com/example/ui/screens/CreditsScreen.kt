package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferences
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.FraoleStudioPlaque
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun CreditsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onTriggerEasterEgg: () -> Unit
) {
    var tapCount by remember { mutableIntStateOf(0) }
    val infinite = rememberInfiniteTransition(label = "credits_scroll")
    val scrollOffset by infinite.animateFloat(
        initialValue = 160f,
        targetValue = -220f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "credits_y"
    )

    ArcadeBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("credits_screen"),
        style = preferences.cosmetics.backgroundStyle,
        animationIntensity = preferences.animationIntensity
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 640.dp)) {
                ScreenTopBar(
                    title = "Credits",
                    subtitle = "Fraole Studio Production",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val yOffset = if (preferences.animationIntensity.speedMultiplier < 0.2f) 0f else scrollOffset
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, yOffset.roundToInt()) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stars,
                            contentDescription = "Fraole Star",
                            tint = GoldCoin,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "LUDO CHAOS",
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "FRAOLE EDITION",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonPink
                        )

                        CreditBlock(role = "CREATED BY", name = "FRAOLE")
                        CreditBlock(role = "GAME DESIGN", name = "FRAOLE")
                        CreditBlock(role = "DEVELOPMENT", name = "FRAOLE")
                        CreditBlock(role = "ENGINE & AI", name = "FRAOLE")
                        CreditBlock(role = "VISUALS & AUDIO", name = "FRAOLE")

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Built offline-first with Kotlin & Jetpack Compose.\nThank you for playing!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FraoleStudioPlaque(
                        onTap = {
                            tapCount++
                            if (tapCount >= 5) {
                                tapCount = 0
                                onTriggerEasterEgg()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditBlock(role: String, name: String) {
    ArcadeCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = role,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricBlue
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.headlineMedium,
                color = LimeGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

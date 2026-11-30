package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferences
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EasterEggScreen(
    preferences: UserPreferences,
    newlyUnlockedSecret: Boolean,
    onBack: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "egg_pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "egg_scale"
    )

    ArcadeBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("easter_egg_screen"),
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
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                ScreenTopBar(
                    title = "Secret Vault",
                    subtitle = "Fraole Developer Terminal",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stars,
                        contentDescription = "Fraole Emblem",
                        tint = GoldCoin,
                        modifier = Modifier
                            .size(72.dp)
                            .scale(scale)
                    )
                    Spacer(Modifier.height(18.dp))
                    ArcadePillBadge(text = "DEVELOPER EASTER EGG", color = NeonPink)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "You found the creator.",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    ArcadeCard(borderColor = GoldCoin) {
                        Text(
                            text = "\"Yes, I made this. Yes, I expect you to lose.\"",
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldCoin,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "— FRAOLE, Creator of Ludo Chaos",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    ArcadeCard(borderColor = LimeGreen.copy(alpha = 0.6f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = LimeGreen)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (newlyUnlockedSecret) {
                                    "Unlocked: Creator's Secret (+150 XP) & Fraole Seal Avatar!"
                                } else {
                                    "Creator's Secret Achievement & Fraole Seal Avatar Unlocked!"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = LimeGreen,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    NeonGradientButton(
                        text = "BACK TO ARENA",
                        colors = listOf(NeonPink, ArcadeOrange, NeonPurple),
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

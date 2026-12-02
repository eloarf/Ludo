package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.PlayerProfileEntity
import com.example.game.engine.GameState
import com.example.progression.XPManager
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ArcadeCardBorder
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.ChocolateMilk
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StrawberryFrost
import com.example.ui.theme.TextOnChocolate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    profile: PlayerProfileEntity,
    savedMatch: GameState?,
    onQuickPlay: () -> Unit,
    onContinueMatch: () -> Unit,
    onDiscardSavedMatch: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenSpecialModes: () -> Unit = {},
    onOpenChaosLab: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val logoPulse = rememberInfiniteTransition(label = "logo_pulse")
    val logoScale by logoPulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    val currentLevelFloor = XPManager.xpForLevel(profile.level)
    val nextLevelXp = XPManager.xpForXpNext(profile.level)
    val levelProgress = ((profile.xp - currentLevelFloor).toFloat() / (nextLevelXp - currentLevelFloor).coerceAtLeast(1))
        .coerceIn(0f, 1f)

    ArcadeBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Player Profile Strip
                ArcadeCard(borderColor = ElectricBlue.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(NeonPink, ChocolateDark))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "L${profile.level}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextOnChocolate,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                ArcadePillBadge(text = "${profile.xp} XP", color = ElectricBlue)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { levelProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = NeonPink,
                                trackColor = ArcadeSurfaceElevated
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSettings)
                                .testTag("home_settings_button"),
                            shape = CircleShape,
                            color = ArcadeSurfaceElevated,
                            border = BorderStroke(1.2.dp, ArcadeCardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Settings",
                                    tint = ChocolateDark
                                )
                            }
                        }
                    }
                }

                // Hero Banner with Animated LUDO CHAOS Logo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ludo_hero),
                        contentDescription = "Ludo Chaos Tabletop Arena",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ChocolateDark.copy(alpha = 0.22f),
                                        ChocolateDark.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.scale(logoScale)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = null,
                                tint = StrawberryFrost,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "LUDO CHAOS",
                                style = MaterialTheme.typography.displayMedium,
                                color = TextOnChocolate,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "13 Worlds • 2–6 Players • Offline AI",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StrawberryFrost
                        )
                    }
                }

                // Return to Active / Saved Match Banner
                if (savedMatch != null) {
                    ArcadeCard(
                        borderColor = LimeGreen,
                        containerColor = Color(0xFFE7FAEE)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = null,
                                tint = ChocolateDark,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Match In Progress",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ChocolateDark
                                )
                                Text(
                                    text = "${savedMatch.mode.displayName} • ${savedMatch.players.size}P • Turn ${savedMatch.turnNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onContinueMatch)
                                    .testTag("continue_match_button"),
                                color = LimeGreen,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ChocolateDark)
                            ) {
                                Text(
                                    text = "RETURN TO GAME",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextOnChocolate,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                            IconButton(
                                onClick = onDiscardSavedMatch,
                                modifier = Modifier.testTag("discard_saved_match_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Discard Saved Match",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Primary Play & Game Modes CTAs
                NeonGradientButton(
                    text = "QUICK PLAY",
                    icon = Icons.Filled.PlayArrow,
                    onClick = onQuickPlay,
                    colors = listOf(NeonPink, ArcadeOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_play_button")
                )

                NeonGradientButton(
                    text = "CORE MODES (5 MODES)",
                    icon = Icons.Filled.SportsEsports,
                    onClick = onOpenModes,
                    colors = listOf(ElectricBlue, NeonPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_modes_button")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeonGradientButton(
                        text = "SPECIAL MODES (8)",
                        icon = Icons.Filled.AutoAwesome,
                        onClick = onOpenSpecialModes,
                        colors = listOf(NeonPurple, ElectricBlue),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_special_modes_button")
                    )
                    NeonGradientButton(
                        text = "CHAOS LAB",
                        icon = Icons.Filled.Science,
                        onClick = onOpenChaosLab,
                        colors = listOf(NeonPink, NeonPurple),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_chaos_lab_button")
                    )
                }

                // Navigation Feature Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeTileButton(
                        title = "Statistics",
                        subtitle = "${profile.totalWins}/${profile.totalMatches} Wins",
                        icon = Icons.Filled.BarChart,
                        accent = ElectricBlue,
                        onClick = onOpenStats,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_stats_button")
                    )
                    HomeTileButton(
                        title = "Achievements",
                        subtitle = "${profile.bestWinStreak} Best Streak",
                        icon = Icons.Filled.EmojiEvents,
                        accent = GoldCoin,
                        onClick = onOpenAchievements,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_achievements_button")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeTileButton(
                        title = "Customize",
                        subtitle = "Themes & Skins",
                        icon = Icons.Filled.Brush,
                        accent = NeonPink,
                        onClick = onOpenCustomization,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_customize_button")
                    )
                    HomeTileButton(
                        title = "Settings",
                        subtitle = "Audio & Rules",
                        icon = Icons.Filled.Settings,
                        accent = ChocolateMilk,
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_settings_tile")
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ArcadeCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.55f),
        containerColor = ArcadeSurface,
        onClick = onClick
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

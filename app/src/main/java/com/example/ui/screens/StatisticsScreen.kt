package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.MatchHistoryEntity
import com.example.data.database.ModeStatsEntity
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.game.model.GameMode
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StatisticsScreen(
    profile: PlayerProfileEntity,
    preferences: UserPreferences,
    modeStats: List<ModeStatsEntity>,
    matchHistory: List<MatchHistoryEntity>,
    onBack: () -> Unit
) {
    val losses = (profile.totalMatches - profile.totalWins).coerceAtLeast(0)
    val winRate = if (profile.totalMatches > 0) (profile.totalWins * 100) / profile.totalMatches else 0
    val avgDuration = if (profile.totalMatches > 0) profile.totalDurationSeconds / profile.totalMatches else 0
    val mostPlayedMode = modeStats
        .filter { it.matchesPlayed > 0 }
        .maxByOrNull { it.matchesPlayed }
        ?.let { runCatching { GameMode.valueOf(it.modeName).displayName }.getOrDefault(it.modeName) }
        ?: "None yet"

    ArcadeBackground(
        modifier = Modifier.fillMaxSize(),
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
                    title = "Statistics",
                    subtitle = "Verified career telemetry",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Win/Loss Donut Chart + Primary Record
                    item {
                        ArcadeCard(borderColor = ElectricBlue.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WinRateDonutChart(
                                    wins = profile.totalWins,
                                    losses = losses,
                                    winRatePercent = winRate,
                                    modifier = Modifier.size(98.dp)
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${profile.totalMatches} Total Matches",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ArcadePillBadge(text = "${profile.totalWins} Wins", color = LimeGreen)
                                        ArcadePillBadge(text = "$losses Losses", color = CrimsonAlert)
                                    }
                                    Text(
                                        text = "Favorite Mode: $mostPlayedMode",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ElectricBlue
                                    )
                                }
                            }
                        }
                    }

                    // Detailed Metric Grid
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile("Captures", "${profile.totalCaptures}", ArcadeOrange, Modifier.weight(1f))
                            StatTile("Tokens Home", "${profile.totalTokensHome}", LimeGreen, Modifier.weight(1f))
                            StatTile("Best Streak", "${profile.bestWinStreak}", NeonPink, Modifier.weight(1f))
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile("Avg Time", if (avgDuration > 0) "${avgDuration}s" else "--", ElectricBlue, Modifier.weight(1f))
                            StatTile("Coins Looted", "${profile.totalCoinsCollected}", GoldCoin, Modifier.weight(1f))
                            StatTile("Level", "${profile.level}", NeonPurple, Modifier.weight(1f))
                        }
                    }

                    // AI Difficulty Performance
                    item {
                        ArcadeCard(borderColor = NeonPink.copy(alpha = 0.45f)) {
                            Text(
                                text = "AI Difficulty Performance",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(10.dp))
                            AiPerformanceBar("Easy AI", profile.aiEasyWins, profile.aiEasyPlayed, LimeGreen)
                            Spacer(Modifier.height(8.dp))
                            AiPerformanceBar("Medium AI", profile.aiMediumWins, profile.aiMediumPlayed, ElectricBlue)
                            Spacer(Modifier.height(8.dp))
                            AiPerformanceBar("Hard AI", profile.aiHardWins, profile.aiHardPlayed, NeonPink)
                        }
                    }

                    // Mode Breakdown with Visual Bars
                    item {
                        Text(
                            text = "Mode Breakdown",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    val maxModePlays = modeStats.maxOfOrNull { it.matchesPlayed }?.coerceAtLeast(1) ?: 1
                    items(GameMode.entries) { mode ->
                        val stats = modeStats.firstOrNull { it.modeName == mode.name }
                        val played = stats?.matchesPlayed ?: 0
                        val won = stats?.matchesWon ?: 0
                        ArcadeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "Played: $played • Won: $won",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                ArcadePillBadge(
                                    text = stats?.fastestWinSeconds?.let { "Best ${it}s" } ?: "No Win Yet",
                                    color = if (stats?.fastestWinSeconds != null) LimeGreen else TextMuted
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { played.toFloat() / maxModePlays.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = ElectricBlue,
                                trackColor = ArcadeNavyDeep
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Recent Match History",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (matchHistory.isEmpty()) {
                        item {
                            ArcadeCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.BarChart, contentDescription = null, tint = TextMuted)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "No completed matches recorded yet. Finish a match to see live telemetry!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(matchHistory) { item ->
                            val badgeColor = if (item.humanWon) LimeGreen else NeonPink
                            ArcadeCard(borderColor = badgeColor.copy(alpha = 0.45f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.modeName.replace('_', ' ')} (${item.playerCount}P)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Winner: ${item.winnerName} • ${item.totalMoves} moves • ${item.durationSeconds}s",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    ArcadePillBadge(
                                        text = "+${item.xpEarned} XP",
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun WinRateDonutChart(
    wins: Int,
    losses: Int,
    winRatePercent: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = size.minDimension * 0.14f, cap = StrokeCap.Round)
            val total = (wins + losses).coerceAtLeast(1)
            if (wins + losses == 0) {
                drawArc(
                    color = ArcadeNavyDeep,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
            } else {
                val winSweep = (wins.toFloat() / total.toFloat()) * 360f
                drawArc(
                    color = CrimsonAlert.copy(alpha = 0.55f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = LimeGreen,
                    startAngle = -90f,
                    sweepAngle = winSweep,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$winRatePercent%",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "WIN RATE",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun AiPerformanceBar(
    label: String,
    wins: Int,
    played: Int,
    accent: Color
) {
    val pct = if (played > 0) (wins * 100) / played else 0
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                text = if (played > 0) "$wins/$played wins ($pct%)" else "Not played",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { if (played > 0) wins.toFloat() / played.toFloat() else 0f },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
            color = accent,
            trackColor = ArcadeNavyDeep
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ArcadeCard(modifier = modifier, borderColor = accent.copy(alpha = 0.5f)) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
        Spacer(Modifier.height(2.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

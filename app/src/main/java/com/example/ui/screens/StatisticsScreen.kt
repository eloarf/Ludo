package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.database.MatchHistoryEntity
import com.example.data.database.ModeStatsEntity
import com.example.data.database.PlayerProfileEntity
import com.example.game.model.GameMode
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StatisticsScreen(
    profile: PlayerProfileEntity,
    modeStats: List<ModeStatsEntity>,
    matchHistory: List<MatchHistoryEntity>,
    onBack: () -> Unit
) {
    val winRate = if (profile.totalMatches > 0) {
        (profile.totalWins * 100) / profile.totalMatches
    } else 0

    ArcadeBackground(modifier = Modifier.fillMaxSize()) {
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
                    subtitle = "Lifetime arena performance",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile("Matches", "${profile.totalMatches}", ElectricBlue, Modifier.weight(1f))
                            StatTile("Win Rate", "$winRate%", LimeGreen, Modifier.weight(1f))
                            StatTile("Best Streak", "${profile.bestWinStreak}", NeonPink, Modifier.weight(1f))
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile("Captures", "${profile.totalCaptures}", ArcadeOrange, Modifier.weight(1f))
                            StatTile("Coins", "${profile.totalCoinsCollected}", GoldCoin, Modifier.weight(1f))
                            StatTile("Level", "${profile.level}", ElectricBlue, Modifier.weight(1f))
                        }
                    }

                    item {
                        Text(
                            text = "Mode Breakdown",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    items(GameMode.entries) { mode ->
                        val stats = modeStats.firstOrNull { it.modeName == mode.name }
                        ArcadeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(mode.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "Played: ${stats?.matchesPlayed ?: 0} • Won: ${stats?.matchesWon ?: 0}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                ArcadePillBadge(
                                    text = stats?.fastestWinSeconds?.let { "Best ${it}s" } ?: "No Win Yet",
                                    color = if (stats?.fastestWinSeconds != null) LimeGreen else TextMuted
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Recent Match History",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    if (matchHistory.isEmpty()) {
                        item {
                            ArcadeCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.BarChart, contentDescription = null, tint = TextMuted)
                                    Spacer(Modifier.widthIn(min = 10.dp))
                                    Text(
                                        text = "Complete your first match to populate your match log!",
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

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.database.AchievementRecordEntity
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.progression.AchievementId
import com.example.progression.AchievementRarity
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AchievementsScreen(
    profile: PlayerProfileEntity,
    preferences: UserPreferences,
    unlockedRecords: List<AchievementRecordEntity>,
    onBack: () -> Unit
) {
    val unlockedSet = unlockedRecords.map { it.achievementId }.toSet()
    val total = AchievementId.entries.size
    val unlockedCount = unlockedSet.size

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
                    title = "Achievements",
                    subtitle = "$unlockedCount of $total trophies earned",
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
                        ArcadeCard(borderColor = GoldCoin.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Trophy Gallery Progress", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${(unlockedCount * 100) / total}%", style = MaterialTheme.typography.titleMedium, color = GoldCoin)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { unlockedCount.toFloat() / total.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = GoldCoin,
                                trackColor = ArcadeNavyDeep
                            )
                        }
                    }

                    items(AchievementId.entries) { ach ->
                        val isUnlocked = ach.id in unlockedSet
                        val (curProg, targetProg) = ach.progressAgainst(profile, isUnlocked)
                        val rarityColor = when (ach.rarity) {
                            AchievementRarity.COMMON -> ElectricBlue
                            AchievementRarity.RARE -> NeonPink
                            AchievementRarity.EPIC -> NeonPurple
                            AchievementRarity.SECRET -> GoldCoin
                        }
                        val accent = if (isUnlocked) GoldCoin else TextMuted

                        ArcadeCard(borderColor = if (isUnlocked) GoldCoin.copy(alpha = 0.75f) else rarityColor.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isUnlocked) iconForAchievement(ach) else Icons.Filled.Lock,
                                    contentDescription = ach.title,
                                    tint = if (isUnlocked) rarityColor else TextMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ach.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isUnlocked) TextPrimary else TextSecondary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        ArcadePillBadge(text = ach.rarity.label, color = rarityColor)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (ach.rarity == AchievementRarity.SECRET && !isUnlocked) {
                                            "Secret challenge — explore the app carefully."
                                        } else ach.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Condition: ${ach.conditionLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                ArcadePillBadge(
                                    text = if (isUnlocked) "UNLOCKED" else "+${ach.xpReward} XP",
                                    color = if (isUnlocked) LimeGreen else GoldCoin
                                )
                            }

                            if (targetProg > 1) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Progress", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text("$curProg / $targetProg", style = MaterialTheme.typography.labelSmall, color = rarityColor)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { curProg.toFloat() / targetProg.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = if (isUnlocked) LimeGreen else rarityColor,
                                    trackColor = ArcadeNavyDeep
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

private fun iconForAchievement(ach: AchievementId): ImageVector = when (ach) {
    AchievementId.FIRST_VICTORY -> Icons.Filled.EmojiEvents
    AchievementId.UNTOUCHABLE -> Icons.Filled.Shield
    AchievementId.DESTROYER, AchievementId.CAPTURE_HUNTER, AchievementId.CAPTURE_LEGEND -> Icons.Filled.Whatshot
    AchievementId.CHAOS_SURVIVOR, AchievementId.LUCKY_SEVEN -> Icons.Filled.Bolt
    AchievementId.SPEED_DEMON -> Icons.Filled.FlashOn
    AchievementId.TREASURE_TYCOON -> Icons.Filled.Paid
    AchievementId.TEAM_CAPTAIN -> Icons.Filled.Groups
    AchievementId.FRAOLE_HUNTER -> Icons.Filled.Stars
    else -> Icons.Filled.EmojiEvents
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.database.AchievementRecordEntity
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.game.model.AppBackgroundStyle
import com.example.game.model.BoardTheme
import com.example.game.model.CosmeticCollection
import com.example.game.model.DiceStyle
import com.example.game.model.PlayerAvatar
import com.example.game.model.ProfileFrame
import com.example.game.model.TokenSkin
import com.example.game.model.VictoryEffectStyle
import com.example.progression.AchievementId
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SingleDieCanvas
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationScreen(
    profile: PlayerProfileEntity,
    preferences: UserPreferences,
    unlockedAchievements: List<AchievementRecordEntity>,
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onSelectTokenSkin: (TokenSkin) -> Unit,
    onSelectDiceStyle: (DiceStyle) -> Unit,
    onSelectBackgroundStyle: (AppBackgroundStyle) -> Unit,
    onSelectVictoryEffect: (VictoryEffectStyle) -> Unit,
    onSelectAvatar: (PlayerAvatar) -> Unit,
    onSelectProfileFrame: (ProfileFrame) -> Unit,
    onBack: () -> Unit
) {
    val level = profile.level
    val unlockedAchIds = unlockedAchievements.map { it.achievementId }.toSet()
    var selectedCollection by remember { mutableStateOf<CosmeticCollection?>(null) }

    fun isUnlocked(reqLevel: Int, reqAch: String?): Boolean {
        val levelOk = level >= reqLevel
        val achOk = reqAch == null || reqAch in unlockedAchIds
        return levelOk && achOk
    }

    fun unlockHint(reqLevel: Int, reqAch: String?): String {
        if (reqAch != null && reqAch !in unlockedAchIds) {
            val title = AchievementId.entries.firstOrNull { it.id == reqAch }?.title ?: reqAch
            return "Unlock: $title"
        }
        return "LVL $reqLevel"
    }

    fun matchesCollection(col: CosmeticCollection): Boolean =
        selectedCollection == null || selectedCollection == col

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
                    title = "Customize",
                    subtitle = "Collections, Skins, Avatars & Effects",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Avatar Preview + Collection Filters
                    item {
                        ArcadeCard(borderColor = ElectricBlue.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerAvatarBadge(
                                    avatar = preferences.cosmetics.avatar,
                                    frame = preferences.cosmetics.profileFrame,
                                    level = level,
                                    size = 64.dp
                                )
                                Spacer(Modifier.padding(start = 14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(
                                        "${preferences.cosmetics.avatar.title} • ${preferences.cosmetics.profileFrame.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ElectricBlue
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCollection == null,
                                    onClick = { selectedCollection = null },
                                    label = { Text("All Collections") }
                                )
                                CosmeticCollection.entries.forEach { col ->
                                    FilterChip(
                                        selected = selectedCollection == col,
                                        onClick = { selectedCollection = col },
                                        label = { Text(col.title.removeSuffix(" Collection")) }
                                    )
                                }
                            }
                        }
                    }

                    // Board Themes
                    item { SectionHeader("Board Themes", ElectricBlue) }
                    items(BoardTheme.entries.filter { matchesCollection(it.collection) }) { theme ->
                        val unlocked = isUnlocked(theme.unlockLevel, theme.requiredAchievementId)
                        val selected = preferences.cosmetics.boardTheme == theme
                        CosmeticOptionCard(
                            title = theme.title,
                            subtitle = "${theme.subtitle} • ${theme.collection.title}",
                            badgeText = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else unlockHint(theme.unlockLevel, theme.requiredAchievementId),
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectBoardTheme(theme) }
                        )
                    }

                    // Token Skins
                    item { SectionHeader("Token Skins", NeonPink) }
                    items(TokenSkin.entries.filter { matchesCollection(it.collection) }) { skin ->
                        val unlocked = isUnlocked(skin.unlockLevel, skin.requiredAchievementId)
                        val selected = preferences.cosmetics.tokenSkin == skin
                        CosmeticOptionCard(
                            title = skin.title,
                            subtitle = "${skin.subtitle} • ${skin.collection.title}",
                            badgeText = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else unlockHint(skin.unlockLevel, skin.requiredAchievementId),
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectTokenSkin(skin) }
                        )
                    }

                    // Dice Styles
                    item { SectionHeader("Dice Styles", GoldCoin) }
                    items(DiceStyle.entries.filter { matchesCollection(it.collection) }) { style ->
                        val unlocked = isUnlocked(style.unlockLevel, style.requiredAchievementId)
                        val selected = preferences.cosmetics.diceStyle == style
                        ArcadeCard(
                            borderColor = when {
                                selected -> LimeGreen
                                unlocked -> GoldCoin.copy(alpha = 0.5f)
                                else -> TextMuted.copy(alpha = 0.3f)
                            },
                            onClick = if (unlocked) ({ onSelectDiceStyle(style) }) else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SingleDieCanvas(
                                    value = 6,
                                    accentColor = GoldCoin,
                                    style = style,
                                    canRoll = selected,
                                    modifier = Modifier.height(46.dp).widthIn(min = 46.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${style.subtitle} • ${style.collection.title}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                ArcadePillBadge(
                                    text = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else unlockHint(style.unlockLevel, style.requiredAchievementId),
                                    color = when {
                                        selected -> LimeGreen
                                        unlocked -> ElectricBlue
                                        else -> TextMuted
                                    }
                                )
                            }
                        }
                    }

                    // Backgrounds
                    item { SectionHeader("Arena Backgrounds", NeonPurple) }
                    items(AppBackgroundStyle.entries.filter { matchesCollection(it.collection) }) { bg ->
                        val unlocked = isUnlocked(bg.unlockLevel, null)
                        val selected = preferences.cosmetics.backgroundStyle == bg
                        CosmeticOptionCard(
                            title = bg.title,
                            subtitle = "${bg.subtitle} • ${bg.collection.title}",
                            badgeText = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else "LVL ${bg.unlockLevel}",
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectBackgroundStyle(bg) }
                        )
                    }

                    // Victory Effects
                    item { SectionHeader("Victory Effects", LimeGreen) }
                    items(VictoryEffectStyle.entries.filter { matchesCollection(it.collection) }) { fx ->
                        val unlocked = isUnlocked(fx.unlockLevel, fx.requiredAchievementId)
                        val selected = preferences.cosmetics.victoryEffect == fx
                        CosmeticOptionCard(
                            title = fx.title,
                            subtitle = "${fx.subtitle} • ${fx.collection.title}",
                            badgeText = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else unlockHint(fx.unlockLevel, fx.requiredAchievementId),
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectVictoryEffect(fx) }
                        )
                    }

                    // Avatars
                    item { SectionHeader("Player Avatars", ElectricBlue) }
                    items(PlayerAvatar.entries.filter { matchesCollection(it.collection) }) { avatar ->
                        val unlocked = isUnlocked(avatar.unlockLevel, avatar.requiredAchievementId)
                        val selected = preferences.cosmetics.avatar == avatar
                        CosmeticOptionCard(
                            title = avatar.title,
                            subtitle = "${avatar.collection.title} Emblem",
                            badgeText = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else unlockHint(avatar.unlockLevel, avatar.requiredAchievementId),
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectAvatar(avatar) }
                        )
                    }

                    // Animated Profile Frames
                    item { SectionHeader("Animated Profile Frames", GoldCoin) }
                    items(ProfileFrame.entries.filter { matchesCollection(it.collection) }) { frame ->
                        val unlocked = isUnlocked(frame.unlockLevel, frame.requiredAchievementId)
                        val selected = preferences.cosmetics.profileFrame == frame
                        CosmeticOptionCard(
                            title = frame.title,
                            subtitle = "${frame.subtitle} • ${frame.collection.title}",
                            badgeText = if (selected) "EQUIPPED" else if (unlocked) "EQUIP" else unlockHint(frame.unlockLevel, frame.requiredAchievementId),
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectProfileFrame(frame) }
                        )
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = color,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun CosmeticOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    ArcadeCard(
        borderColor = when {
            selected -> LimeGreen
            unlocked -> ElectricBlue.copy(alpha = 0.45f)
            else -> TextMuted.copy(alpha = 0.3f)
        },
        onClick = if (unlocked) onClick else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            ArcadePillBadge(
                text = badgeText,
                color = when {
                    selected -> LimeGreen
                    unlocked -> ElectricBlue
                    else -> TextMuted
                }
            )
        }
    }
}

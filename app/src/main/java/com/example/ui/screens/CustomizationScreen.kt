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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.game.model.BoardTheme
import com.example.game.model.DiceStyle
import com.example.game.model.TokenSkin
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SingleDieCanvas
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CustomizationScreen(
    profile: PlayerProfileEntity,
    preferences: UserPreferences,
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onSelectTokenSkin: (TokenSkin) -> Unit,
    onSelectDiceStyle: (DiceStyle) -> Unit,
    onBack: () -> Unit
) {
    val level = profile.level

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
                    title = "Customize",
                    subtitle = "Level $level unlocks • Tap to equip",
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
                        Text("Board Themes", style = MaterialTheme.typography.titleLarge, color = ElectricBlue)
                    }
                    items(BoardTheme.entries) { theme ->
                        val unlocked = level >= theme.unlockLevel
                        val selected = preferences.cosmetics.boardTheme == theme
                        CosmeticOptionCard(
                            title = theme.title,
                            subtitle = theme.subtitle,
                            unlockLevel = theme.unlockLevel,
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectBoardTheme(theme) }
                        )
                    }

                    item {
                        Text("Token Skins", style = MaterialTheme.typography.titleLarge, color = NeonPink, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(TokenSkin.entries) { skin ->
                        val unlocked = level >= skin.unlockLevel
                        val selected = preferences.cosmetics.tokenSkin == skin
                        CosmeticOptionCard(
                            title = skin.title,
                            subtitle = skin.subtitle,
                            unlockLevel = skin.unlockLevel,
                            unlocked = unlocked,
                            selected = selected,
                            onClick = { if (unlocked) onSelectTokenSkin(skin) }
                        )
                    }

                    item {
                        Text("Dice Styles", style = MaterialTheme.typography.titleLarge, color = GoldCoin, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(DiceStyle.entries) { style ->
                        val unlocked = level >= style.unlockLevel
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
                                    Text(style.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                ArcadePillBadge(
                                    text = when {
                                        selected -> "EQUIPPED"
                                        unlocked -> "EQUIP"
                                        else -> "LVL ${style.unlockLevel}"
                                    },
                                    color = when {
                                        selected -> LimeGreen
                                        unlocked -> ElectricBlue
                                        else -> TextMuted
                                    }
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

@Composable
private fun CosmeticOptionCard(
    title: String,
    subtitle: String,
    unlockLevel: Int,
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
                text = when {
                    selected -> "EQUIPPED"
                    unlocked -> "EQUIP"
                    else -> "LVL $unlockLevel"
                },
                color = when {
                    selected -> LimeGreen
                    unlocked -> ElectricBlue
                    else -> TextMuted
                }
            )
        }
    }
}

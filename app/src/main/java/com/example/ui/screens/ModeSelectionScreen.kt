package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GameMode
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
fun ModeSelectionScreen(
    onBack: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onOpenSpecialModes: () -> Unit = {},
    onOpenChaosLab: () -> Unit = {}
) {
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
                    title = "Game Modes",
                    subtitle = "Core Arcade Modes • Special Worlds • Chaos Lab",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .testTag("mode_list"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonGradientButton(
                                text = "SPECIAL WORLDS (8)",
                                icon = Icons.Filled.Bolt,
                                colors = listOf(NeonPurple, ElectricBlue),
                                onClick = onOpenSpecialModes,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("modes_special_worlds_button")
                            )
                            NeonGradientButton(
                                text = "CHAOS LAB",
                                icon = Icons.Filled.Casino,
                                colors = listOf(NeonPink, ArcadeOrange),
                                onClick = onOpenChaosLab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("modes_chaos_lab_button")
                            )
                        }
                    }

                    items(GameMode.coreModes) { mode ->
                        ModeCard(
                            mode = mode,
                            onPlay = { onSelectMode(mode) }
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: GameMode,
    onPlay: () -> Unit
) {
    val (accent, secondary, icon) = modeVisuals(mode)
    val playerLabel = if (mode.minPlayers == mode.maxPlayers) {
        "${mode.maxPlayers} Players (2v2)"
    } else {
        "${mode.minPlayers}–${mode.maxPlayers} Players"
    }

    ArcadeCard(
        borderColor = accent.copy(alpha = 0.6f),
        onClick = onPlay,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mode_card_${mode.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(accent, secondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.displayName,
                    tint = TextPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    ArcadePillBadge(text = playerLabel, color = accent)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = mode.tagline.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = mode.description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(Modifier.height(12.dp))
        NeonGradientButton(
            text = "CONFIGURE & PLAY",
            icon = Icons.Filled.PlayArrow,
            colors = listOf(accent, secondary),
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("play_mode_${mode.name.lowercase()}")
        )
    }
}

private fun modeVisuals(mode: GameMode): Triple<Color, Color, ImageVector> = when (mode) {
    GameMode.CLASSIC -> Triple(ElectricBlue, Color(0xFF0077B6), Icons.Filled.Casino)
    GameMode.CHAOS -> Triple(NeonPink, NeonPurple, Icons.Filled.Bolt)
    GameMode.SPEED -> Triple(LimeGreen, Color(0xFF00B46E), Icons.Filled.FlashOn)
    GameMode.TREASURE_HUNT -> Triple(GoldCoin, ArcadeOrange, Icons.Filled.Paid)
    GameMode.TEAM_BATTLE -> Triple(NeonPurple, ElectricBlue, Icons.Filled.Groups)
    else -> Triple(ElectricBlue, NeonPurple, Icons.Filled.Bolt)
}

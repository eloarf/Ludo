package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.model.GameMode
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextOnChocolate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ModeSelectionScreen(
    onBack: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onOpenSpecialModes: () -> Unit = {},
    onOpenChaosLab: () -> Unit = {}
) {
    var previewGuideMode by remember { mutableStateOf<GameMode?>(null) }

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
                    subtitle = "Core Modes (2–6P) • Special Worlds • Chaos Lab",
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
                            onPreviewGuide = { previewGuideMode = mode },
                            onPlay = { onSelectMode(mode) }
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    previewGuideMode?.let { mode ->
        val (accent, secondary, icon) = modeVisuals(mode)
        ModeGuideModal(
            mode = mode,
            accent = accent,
            secondary = secondary,
            icon = icon,
            onDismiss = { previewGuideMode = null },
            onConfigureAndPlay = {
                previewGuideMode = null
                onSelectMode(mode)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeCard(
    mode: GameMode,
    onPreviewGuide: () -> Unit,
    onPlay: () -> Unit
) {
    val (accent, secondary, icon) = modeVisuals(mode)
    val playerLabel = if (mode == GameMode.TEAM_BATTLE) {
        "4P (2v2) / 6P (3v3)"
    } else {
        "${mode.minPlayers}–${mode.maxPlayers} Players"
    }

    ArcadeCard(
        borderColor = accent.copy(alpha = 0.65f),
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
                    tint = TextOnChocolate,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ArcadePillBadge(text = playerLabel, color = accent)
                    ArcadePillBadge(text = mode.intensityBadge, color = ChocolateDark)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = mode.description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPreviewGuide,
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("guide_mode_${mode.name.lowercase()}")
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = ChocolateDark, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("GUIDE", color = ChocolateDark, fontWeight = FontWeight.SemiBold)
            }
            NeonGradientButton(
                text = "CONFIGURE & PLAY",
                icon = Icons.Filled.PlayArrow,
                colors = listOf(accent, secondary),
                onClick = onPlay,
                modifier = Modifier
                    .weight(1.35f)
                    .testTag("play_mode_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
fun ModeGuideModal(
    mode: GameMode,
    accent: Color,
    secondary: Color,
    icon: ImageVector,
    extraCompatibilityNote: String? = null,
    onDismiss: () -> Unit,
    onConfigureAndPlay: () -> Unit
) {
    val guide = mode.guideSpec
    Dialog(onDismissRequest = onDismiss) {
        ArcadeCard(borderColor = accent, containerColor = ArcadeSurface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(accent, secondary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = TextOnChocolate, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mode.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        ArcadePillBadge(text = mode.intensityBadge, color = accent)
                    }
                }

                GuideSectionBlock("Goal & Objective", guide.objective, accent)
                GuideSectionBlock("Unique Rules", guide.uniqueRules.joinToString("\n• ", prefix = "• "), ElectricBlue)
                GuideSectionBlock("Special Events & Tiles", guide.specialEvents, NeonPurple)
                GuideSectionBlock("Token Abilities", guide.tokenAbilities, NeonPink)
                GuideSectionBlock("Victory & Elimination", guide.victoryAndElimination, GoldCoin)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text("Concrete Example", style = MaterialTheme.typography.labelLarge, color = ChocolateDark, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(guide.concreteExample, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }

                if (extraCompatibilityNote != null) {
                    Text(extraCompatibilityNote, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(0.9f)) {
                        Text("CLOSE", color = ChocolateDark)
                    }
                    NeonGradientButton(
                        text = "SETUP MATCH",
                        colors = listOf(accent, secondary),
                        onClick = onConfigureAndPlay,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideSectionBlock(title: String, body: String, accent: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = ChocolateDark
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

private fun modeVisuals(mode: GameMode): Triple<Color, Color, ImageVector> = when (mode) {
    GameMode.CLASSIC -> Triple(ElectricBlue, Color(0xFF0E74A6), Icons.Filled.Casino)
    GameMode.CHAOS -> Triple(NeonPink, NeonPurple, Icons.Filled.Bolt)
    GameMode.SPEED -> Triple(LimeGreen, Color(0xFF149154), Icons.Filled.FlashOn)
    GameMode.TREASURE_HUNT -> Triple(GoldCoin, ArcadeOrange, Icons.Filled.Paid)
    GameMode.TEAM_BATTLE -> Triple(NeonPurple, ElectricBlue, Icons.Filled.Groups)
    else -> Triple(ElectricBlue, NeonPurple, Icons.Filled.Bolt)
}

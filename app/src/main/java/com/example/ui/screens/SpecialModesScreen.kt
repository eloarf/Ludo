package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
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
import com.example.game.model.SpecialModeCompatibility
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SpecialModesScreen(
    onBack: () -> Unit,
    onSelectSpecialMode: (GameMode) -> Unit
) {
    var previewMode by remember { mutableStateOf<GameMode?>(null) }

    ArcadeBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 660.dp)) {
                ScreenTopBar(
                    title = "Special Worlds",
                    subtitle = "Eight worlds • One board • Zero boring matches",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .testTag("special_modes_list"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(GameMode.specialModes) { mode ->
                        SpecialModeCard(
                            mode = mode,
                            onPreviewRules = { previewMode = mode },
                            onEnterWorld = { onSelectSpecialMode(mode) }
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    previewMode?.let { mode ->
        val visuals = specialModeVisuals(mode)
        val compat = SpecialModeCompatibility.inspect(mode)
        Dialog(onDismissRequest = { previewMode = null }) {
            ArcadeCard(borderColor = visuals.accent, containerColor = ArcadeSurface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(visuals.icon, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(mode.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(mode.tagline.uppercase(), style = MaterialTheme.typography.labelSmall, color = visuals.accent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Rules & Mechanics", style = MaterialTheme.typography.titleSmall, color = GoldCoin)
                Spacer(Modifier.height(4.dp))
                mode.rulesBullets.forEach { bullet ->
                    Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeNavyDeep,
                    border = BorderStroke(1.dp, visuals.accent.copy(alpha = 0.4f))
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text("Chaos Lab Compatibility", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                        Text(compat.precedenceSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (compat.lockedOptions.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Locked: ${compat.lockedOptions.joinToString()}", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { previewMode = null },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("CLOSE")
                    }
                    NeonGradientButton(
                        text = "SETUP MATCH",
                        colors = listOf(visuals.accent, visuals.secondary),
                        onClick = {
                            previewMode = null
                            onSelectSpecialMode(mode)
                        },
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecialModeCard(
    mode: GameMode,
    onPreviewRules: () -> Unit,
    onEnterWorld: () -> Unit
) {
    val v = specialModeVisuals(mode)

    ArcadeCard(
        borderColor = v.accent.copy(alpha = 0.7f),
        containerColor = v.cardTint,
        onClick = onEnterWorld,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("special_mode_card_${mode.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(v.accent, v.secondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(v.icon, contentDescription = mode.displayName, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(mode.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ArcadePillBadge(text = mode.intensityBadge, color = v.accent)
                    Text(mode.tagline.uppercase(), style = MaterialTheme.typography.labelSmall, color = v.accent)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(mode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPreviewRules,
                border = BorderStroke(1.dp, v.accent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("rules_preview_${mode.name.lowercase()}")
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = v.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("RULES", color = v.accent)
            }
            NeonGradientButton(
                text = "PLAY WORLD",
                icon = Icons.Filled.PlayArrow,
                colors = listOf(v.accent, v.secondary),
                onClick = onEnterWorld,
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("play_special_${mode.name.lowercase()}")
            )
        }
    }
}

private data class SpecialVisuals(
    val accent: Color,
    val secondary: Color,
    val cardTint: Color,
    val icon: ImageVector
)

private fun specialModeVisuals(mode: GameMode): SpecialVisuals = when (mode) {
    GameMode.GLITCH_WORLD -> SpecialVisuals(Color(0xFF00F0FF), NeonPink, Color(0xFF0D1126), Icons.Filled.BugReport)
    GameMode.ELEMENTAL_WAR -> SpecialVisuals(ArcadeOrange, CrimsonAlert, Color(0xFF1A1215), Icons.Filled.LocalFireDepartment)
    GameMode.COSMIC_CHAOS -> SpecialVisuals(ElectricBlue, NeonPurple, Color(0xFF0B1029), Icons.Filled.Public)
    GameMode.KING_OF_THE_BOARD -> SpecialVisuals(GoldCoin, ArcadeOrange, Color(0xFF1B160C), Icons.Filled.WorkspacePremium)
    GameMode.ABSOLUTE_MADNESS -> SpecialVisuals(NeonPink, Color(0xFFFF006E), Color(0xFF200A29), Icons.Filled.Whatshot)
    GameMode.HAUNTED_LUDO -> SpecialVisuals(Color(0xFFB388FF), Color(0xFF26FFE6), Color(0xFF141026), Icons.Filled.NightsStay)
    GameMode.LUDO_RUSH -> SpecialVisuals(LimeGreen, ElectricBlue, Color(0xFF0A1B24), Icons.Filled.Timer)
    GameMode.DREAM_LOGIC -> SpecialVisuals(Color(0xFFE0B0FF), NeonPurple, Color(0xFF171230), Icons.Filled.AutoAwesome)
    else -> SpecialVisuals(ElectricBlue, NeonPurple, ArcadeSurface, Icons.Filled.Bolt)
}

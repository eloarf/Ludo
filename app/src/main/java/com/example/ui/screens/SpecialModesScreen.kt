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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.game.model.GameMode
import com.example.game.model.SpecialModeCompatibility
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextOnChocolate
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
                    subtitle = "8 distinct modes • 2–6 players • Clear guides & examples",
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
        val compatNote = buildString {
            append(compat.precedenceSummary)
            if (compat.lockedOptions.isNotEmpty()) {
                append(" • Locked: ${compat.lockedOptions.joinToString()}")
            }
        }
        ModeGuideModal(
            mode = mode,
            accent = visuals.accent,
            secondary = visuals.secondary,
            icon = visuals.icon,
            extraCompatibilityNote = compatNote,
            onDismiss = { previewMode = null },
            onConfigureAndPlay = {
                previewMode = null
                onSelectSpecialMode(mode)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecialModeCard(
    mode: GameMode,
    onPreviewRules: () -> Unit,
    onEnterWorld: () -> Unit
) {
    val v = specialModeVisuals(mode)

    ArcadeCard(
        borderColor = v.accent.copy(alpha = 0.75f),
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
                Icon(v.icon, contentDescription = mode.displayName, tint = TextOnChocolate, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(mode.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ArcadePillBadge(text = mode.intensityBadge, color = v.accent)
                    ArcadePillBadge(text = "2–6P", color = ChocolateDark)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(mode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Goal: ${mode.guideSpec.objective}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = ChocolateDark
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPreviewRules,
                border = BorderStroke(1.2.dp, v.accent.copy(alpha = 0.75f)),
                modifier = Modifier
                    .weight(0.95f)
                    .testTag("rules_preview_${mode.name.lowercase()}")
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = ChocolateDark, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("RULES", color = ChocolateDark, fontWeight = FontWeight.SemiBold)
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
    GameMode.GLITCH_WORLD -> SpecialVisuals(ElectricBlue, NeonPink, Color(0xFFE8F7FF), Icons.Filled.BugReport)
    GameMode.ELEMENTAL_WAR -> SpecialVisuals(ArcadeOrange, CrimsonAlert, Color(0xFFFFEDE4), Icons.Filled.LocalFireDepartment)
    GameMode.COSMIC_CHAOS -> SpecialVisuals(ElectricBlue, NeonPurple, Color(0xFFF0EBFF), Icons.Filled.Public)
    GameMode.KING_OF_THE_BOARD -> SpecialVisuals(GoldCoin, ArcadeOrange, Color(0xFFFFF5DC), Icons.Filled.WorkspacePremium)
    GameMode.ABSOLUTE_MADNESS -> SpecialVisuals(NeonPink, CrimsonAlert, Color(0xFFFFE5F1), Icons.Filled.Whatshot)
    GameMode.HAUNTED_LUDO -> SpecialVisuals(NeonPurple, Color(0xFF1BB89A), Color(0xFFF3ECFF), Icons.Filled.NightsStay)
    GameMode.LUDO_RUSH -> SpecialVisuals(LimeGreen, ElectricBlue, Color(0xFFE7FAEE), Icons.Filled.Timer)
    GameMode.DREAM_LOGIC -> SpecialVisuals(NeonPurple, NeonPink, Color(0xFFF8E8FF), Icons.Filled.AutoAwesome)
    else -> SpecialVisuals(ElectricBlue, NeonPurple, ArcadeSurface, Icons.Filled.Bolt)
}

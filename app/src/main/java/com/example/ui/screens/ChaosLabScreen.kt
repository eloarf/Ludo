package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.preferences.UserPreferences
import com.example.game.model.AIDifficulty
import com.example.game.model.ChaosFrequency
import com.example.game.model.ChaosIntensity
import com.example.game.model.ChaosLabConfig
import com.example.game.model.ChaosPresetCodec
import com.example.game.model.ChaosVictoryCondition
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeCardBorder
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChaosLabScreen(
    preferences: UserPreferences,
    playerDisplayName: String,
    onSelectPreset: (String) -> Unit,
    onSavePreset: (name: String, config: ChaosLabConfig, existingId: String?) -> Unit,
    onDeletePreset: (String) -> Unit,
    onImportCode: (code: String, name: String) -> Result<ChaosLabConfig>,
    onBack: () -> Unit,
    onLaunchChaosMatch: (List<PlayerConfig>, RulesConfig) -> Unit
) {
    val activePreset = preferences.chaosPresets.firstOrNull { it.id == preferences.selectedChaosPresetId }
        ?: preferences.chaosPresets.first()

    var draft by remember(activePreset.id) { mutableStateOf(activePreset.config) }
    var playerCount by remember { mutableIntStateOf(preferences.defaultPlayerCount.coerceIn(2, 6)) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activePreset) {
        draft = activePreset.config
    }

    val clipboard = LocalClipboardManager.current
    val shareCode = remember(draft) { ChaosPresetCodec.encode(draft) }

    ArcadeBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 660.dp).fillMaxSize()) {
                ScreenTopBar(
                    title = "Chaos Lab",
                    subtitle = "Design, save & share custom Chaos arenas",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Presets & Share Bar
                    ArcadeCard(borderColor = NeonPink.copy(alpha = 0.65f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Science, contentDescription = null, tint = NeonPink)
                                Spacer(Modifier.width(8.dp))
                                Text("Saved Presets", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { showSaveDialog = true },
                                    modifier = Modifier.testTag("chaos_save_preset_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = "Save Preset", tint = LimeGreen)
                                }
                                IconButton(
                                    onClick = { showShareDialog = true },
                                    modifier = Modifier.testTag("chaos_share_code_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share or Import Code", tint = ElectricBlue)
                                }
                                if (!activePreset.isBuiltIn) {
                                    IconButton(
                                        onClick = { onDeletePreset(activePreset.id) },
                                        modifier = Modifier.testTag("chaos_delete_preset_button")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Preset", tint = CrimsonAlert)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            preferences.chaosPresets.forEach { preset ->
                                val selected = preset.id == activePreset.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onSelectPreset(preset.id)
                                        draft = preset.config
                                    },
                                    label = {
                                        Text(
                                            if (preset.isBuiltIn) "${preset.name} ★" else preset.name,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonPink.copy(alpha = 0.24f),
                                        selectedLabelColor = ChocolateDark
                                    )
                                )
                            }
                        }

                        feedbackMessage?.let { msg ->
                            Spacer(Modifier.height(6.dp))
                            Text(msg, style = MaterialTheme.typography.labelMedium, color = ChocolateDark)
                        }
                    }

                    // Intensity & Event Cadence
                    ArcadeCard(borderColor = ElectricBlue.copy(alpha = 0.55f)) {
                        Text("Chaos Intensity & Cadence", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChaosIntensity.entries.forEach { lvl ->
                                FilterChip(
                                    selected = draft.intensity == lvl,
                                    onClick = { draft = draft.copy(intensity = lvl) },
                                    label = { Text(lvl.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(draft.intensity.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        Text("Trigger Event Frequency", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3, 4).forEach { turns ->
                                FilterChip(
                                    selected = draft.eventFrequencyTurns == turns,
                                    onClick = { draft = draft.copy(eventFrequencyTurns = turns) },
                                    label = { Text(if (turns == 1) "Every turn" else "Every $turns turns") }
                                )
                            }
                        }
                    }

                    // Modifiers with Explanations & Compatibility Notes
                    ArcadeCard(borderColor = NeonPurple.copy(alpha = 0.6f)) {
                        Text("Gameplay Modifiers", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(6.dp))

                        ChaosModifierRow(
                            title = "Teleportation Portals",
                            description = "Enables Neon Portal warp events and grants Portal Warp ability drops.",
                            limitation = "Applies to main-track tokens only; home stretch tokens stay grounded.",
                            checked = draft.teleportationEnabled,
                            onCheckedChange = { draft = draft.copy(teleportationEnabled = it) }
                        )
                        ChaosModifierRow(
                            title = "Board Transformations",
                            description = "Spawns Meteor Hazards, Golden Safe Sanctuaries, and +3 Hyper Boost Pads.",
                            limitation = "Lasts 4 turns per shift; never overlaps permanent star squares.",
                            checked = draft.boardTransformationsEnabled,
                            onCheckedChange = { draft = draft.copy(boardTransformationsEnabled = it) }
                        )
                        ChaosModifierRow(
                            title = "Random Abilities",
                            description = "Players receive active Chaos abilities (max 1 held, 3-turn cooldown).",
                            limitation = if (!draft.cursesAndShieldsEnabled) "Note: Shield & Reverse drops disabled while Curses & Shields is OFF." else "Max 1 ability held at once.",
                            checked = draft.randomAbilitiesEnabled,
                            onCheckedChange = { draft = draft.copy(randomAbilitiesEnabled = it) }
                        )
                        ChaosModifierRow(
                            title = "Curses & Shields",
                            description = "Enables Aegis Shields (${draft.intensity.shieldHits} hit), Stasis Traps, Gravity Curse (-1 roll), and Reverse Hex.",
                            limitation = "Negative events avoid repeating on the exact same player twice in a row.",
                            checked = draft.cursesAndShieldsEnabled,
                            onCheckedChange = { draft = draft.copy(cursesAndShieldsEnabled = it) }
                        )
                        ChaosModifierRow(
                            title = "Token Swapping",
                            description = "Quantum Swap exchanges two exposed main-track tokens.",
                            limitation = "Tokens on Safe Squares or protected by Shields are strictly immune.",
                            checked = draft.tokenSwappingEnabled,
                            onCheckedChange = { draft = draft.copy(tokenSwappingEnabled = it) }
                        )

                        if (!draft.anyEventModifierEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = ArcadeOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "All 5 event pools are OFF — only Double Dice & Lucky 7 events will trigger.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChocolateDark
                                )
                            }
                        }
                    }

                    // Victory Condition, AI Difficulty & Players
                    ArcadeCard(borderColor = GoldCoin.copy(alpha = 0.65f)) {
                        Text("Victory Condition", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChaosVictoryCondition.entries.forEach { vc ->
                                val selected = draft.victoryCondition == vc
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { draft = draft.copy(victoryCondition = vc) },
                                    color = if (selected) GoldCoin.copy(alpha = 0.18f) else ArcadeSurfaceElevated,
                                    border = BorderStroke(1.2.dp, if (selected) GoldCoin else ArcadeCardBorder.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(
                                            vc.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ChocolateDark
                                        )
                                        Text(vc.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Opponent AI Difficulty", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AIDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = draft.aiDifficulty == diff,
                                    onClick = { draft = draft.copy(aiDifficulty = diff) },
                                    label = { Text(diff.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Players (1 Human + AI Rivals • 2–6 Players)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(2, 3, 4, 5, 6).forEach { count ->
                                FilterChip(
                                    selected = playerCount == count,
                                    onClick = { playerCount = count },
                                    label = { Text("${count}P") }
                                )
                            }
                        }
                    }

                    // Live Match Summary Card
                    ArcadeCard(borderColor = LimeGreen.copy(alpha = 0.65f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = LimeGreen)
                            Spacer(Modifier.width(8.dp))
                            Text("Live Match Summary", style = MaterialTheme.typography.titleMedium, color = ChocolateDark)
                        }
                        Spacer(Modifier.height(6.dp))
                        val enabledList = listOfNotNull(
                            if (draft.teleportationEnabled) "Teleportation" else null,
                            if (draft.boardTransformationsEnabled) "Board Shifts" else null,
                            if (draft.randomAbilitiesEnabled) "Abilities" else null,
                            if (draft.cursesAndShieldsEnabled) "Curses & Shields" else null,
                            if (draft.tokenSwappingEnabled) "Swapping" else null
                        ).ifEmpty { listOf("Core Chaos Only") }.joinToString(" • ")

                        Text(
                            text = "${draft.presetName} (${draft.intensity.label}) • Events every ${draft.eventFrequencyTurns} turn(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Pools: $enabledList",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Win: ${draft.victoryCondition.label} • AI: ${draft.aiDifficulty.label} • Code: $shareCode",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChocolateDark
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    NeonGradientButton(
                        text = "LAUNCH CHAOS MATCH",
                        icon = Icons.Filled.PlayArrow,
                        colors = listOf(NeonPink, ArcadeOrange),
                        onClick = {
                            val seats = SeatColor.forPlayerCount(playerCount)
                            val configs = seats.mapIndexed { idx, seat ->
                                PlayerConfig(
                                    seat = seat,
                                    name = if (idx == 0) playerDisplayName.ifBlank { "Player 1" } else "${seat.defaultName} Bot",
                                    type = if (idx == 0) PlayerType.HUMAN else PlayerType.AI,
                                    aiDifficulty = draft.aiDifficulty
                                )
                            }
                            val freqEnum = when {
                                draft.eventFrequencyTurns >= 4 -> ChaosFrequency.LOW
                                draft.eventFrequencyTurns == 3 -> ChaosFrequency.MEDIUM
                                else -> ChaosFrequency.HIGH
                            }
                            onLaunchChaosMatch(
                                configs,
                                RulesConfig(
                                    chaosFrequency = freqEnum,
                                    chaosLab = draft
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("launch_chaos_lab_match_button")
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf(if (activePreset.isBuiltIn) "My Chaos Mix" else activePreset.name) }
        Dialog(onDismissRequest = { showSaveDialog = false }) {
            ArcadeCard(borderColor = LimeGreen, containerColor = ArcadeSurface) {
                Text("Save Chaos Preset", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(26) },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!activePreset.isBuiltIn) {
                        NeonGradientButton(
                            text = "UPDATE",
                            colors = listOf(ElectricBlue, NeonPurple),
                            onClick = {
                                onSavePreset(presetName, draft, activePreset.id)
                                feedbackMessage = "Updated '$presetName'"
                                showSaveDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    NeonGradientButton(
                        text = "SAVE NEW",
                        colors = listOf(LimeGreen, ElectricBlue),
                        onClick = {
                            onSavePreset(presetName, draft, null)
                            feedbackMessage = "Saved '$presetName'"
                            showSaveDialog = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showShareDialog) {
        var importInput by remember { mutableStateOf("") }
        var importName by remember { mutableStateOf("Imported Chaos") }
        var importError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showShareDialog = false }) {
            ArcadeCard(borderColor = ElectricBlue, containerColor = ArcadeSurface) {
                Text("Share or Import Code", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text("Current Config Code:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(shareCode, style = MaterialTheme.typography.titleSmall, color = ChocolateDark)
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(shareCode))
                            feedbackMessage = "Copied code $shareCode!"
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Code", tint = ChocolateDark)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = importInput,
                    onValueChange = {
                        importInput = it
                        importError = null
                    },
                    label = { Text("Paste Code (e.g. LC1-...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = importName,
                    onValueChange = { importName = it.take(24) },
                    label = { Text("Imported Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                importError?.let { err ->
                    Spacer(Modifier.height(6.dp))
                    Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                }
                Spacer(Modifier.height(12.dp))
                NeonGradientButton(
                    text = "IMPORT CODE",
                    icon = Icons.Filled.Download,
                    colors = listOf(ElectricBlue, NeonPurple),
                    onClick = {
                        val res = onImportCode(importInput, importName)
                        res.onSuccess { cfg ->
                            draft = cfg
                            feedbackMessage = "Imported '${cfg.presetName}'"
                            showShareDialog = false
                        }.onFailure { err ->
                            importError = err.message ?: "Invalid configuration code"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ChaosModifierRow(
    title: String,
    description: String,
    limitation: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(limitation, style = MaterialTheme.typography.labelSmall, color = ArcadeOrange)
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

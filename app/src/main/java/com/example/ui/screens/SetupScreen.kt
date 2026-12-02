package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferences
import com.example.game.model.AIDifficulty
import com.example.game.model.ChaosFrequency
import com.example.game.model.ChaosIntensity
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.SpecialModeCompatibility
import com.example.game.model.TeamWinCondition
import com.example.game.model.TreasureWinCondition
import com.example.game.rendering.seatAccentColor
import com.example.game.rendering.seatDarkColor
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeCardBorder
import com.example.ui.theme.ArcadeOrange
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    mode: GameMode,
    preferences: UserPreferences,
    playerDisplayName: String,
    onBack: () -> Unit,
    onStartMatch: (List<PlayerConfig>, RulesConfig) -> Unit
) {
    val isTeamBattle = mode == GameMode.TEAM_BATTLE
    val allowedCounts = if (isTeamBattle) listOf(4, 6) else listOf(2, 3, 4, 5, 6)
    var playerCount by remember {
        mutableIntStateOf(
            if (isTeamBattle) {
                if (preferences.defaultPlayerCount >= 5) 6 else 4
            } else {
                preferences.defaultPlayerCount.coerceIn(mode.minPlayers, mode.maxPlayers)
            }
        )
    }

    val seatStates = remember {
        mutableStateListOf(
            PlayerConfig(SeatColor.PINK, playerDisplayName.ifBlank { "Player 1" }, PlayerType.HUMAN, preferences.defaultAiDifficulty, 0),
            PlayerConfig(SeatColor.BLUE, "Blue Bot", PlayerType.AI, preferences.defaultAiDifficulty, 1),
            PlayerConfig(SeatColor.GREEN, "Mint Bot", PlayerType.AI, preferences.defaultAiDifficulty, 0),
            PlayerConfig(SeatColor.ORANGE, "Caramel Bot", PlayerType.AI, preferences.defaultAiDifficulty, 1),
            PlayerConfig(SeatColor.PURPLE, "Plum Bot", PlayerType.AI, preferences.defaultAiDifficulty, 0),
            PlayerConfig(SeatColor.YELLOW, "Butter Bot", PlayerType.AI, preferences.defaultAiDifficulty, 1)
        )
    }

    val seatElements = remember {
        mutableStateListOf(
            ElementType.FIRE,
            ElementType.WATER,
            ElementType.EARTH,
            ElementType.LIGHTNING,
            ElementType.FIRE,
            ElementType.WATER
        )
    }

    var threeSixesRule by remember { mutableStateOf(true) }
    var exactRollToFinish by remember { mutableStateOf(true) }
    var safeSquaresEnabled by remember { mutableStateOf(true) }
    var allowUndoInClassic by remember { mutableStateOf(false) }
    var chaosFrequency by remember { mutableStateOf(preferences.defaultChaosFrequency) }
    var speedBonusMovement by remember { mutableStateOf(true) }
    var speedFastRelease by remember { mutableStateOf(true) }
    var treasureTargetCoins by remember { mutableIntStateOf(150) }
    var treasureCaptureBounty by remember { mutableStateOf(true) }
    var treasureWinCondition by remember { mutableStateOf(TreasureWinCondition.COINS_OR_HOME) }
    var teamWinCondition by remember { mutableStateOf(TeamWinCondition.BOTH_FINISH) }
    var territoryTargetScore by remember { mutableIntStateOf(25) }
    var rushTurnSeconds by remember { mutableIntStateOf(12) }
    var rushSuddenDeath by remember { mutableStateOf(true) }
    var madnessIntensity by remember { mutableStateOf(preferences.activeChaosConfig.intensity) }
    var madnessCadence by remember { mutableIntStateOf(1) }

    val activeSeats = SeatColor.forPlayerCount(playerCount)
    val compatSpec = remember(mode) { SpecialModeCompatibility.inspect(mode) }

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
                    title = mode.displayName,
                    subtitle = "Configure 2–6 players, AI & rules",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (mode.isSpecialMode) {
                        ArcadeCard(borderColor = NeonPurple.copy(alpha = 0.65f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "World Rules & Compatibility",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChocolateDark
                                )
                                ArcadePillBadge(text = mode.intensityBadge, color = NeonPurple)
                            }
                            Spacer(Modifier.height(4.dp))
                            mode.rulesBullets.forEach { bullet ->
                                Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(2.dp))
                            }
                            if (compatSpec.lockedOptions.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = ArcadeOrange, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = compatSpec.lockedOptions.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChocolateDark
                                    )
                                }
                            }
                        }
                    }

                    ArcadeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isTeamBattle) "Team Alliance Size" else "Player Count",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            val boardShapeLabel = when (playerCount) {
                                3 -> "Triangle Board"
                                5 -> "Pentagon Board"
                                6 -> "Hexagon Board"
                                else -> "Classic Cross"
                            }
                            ArcadePillBadge(text = boardShapeLabel, color = ElectricBlue)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allowedCounts.forEach { count ->
                                val label = if (isTeamBattle) {
                                    if (count == 4) "4P (2v2)" else "6P (3v3)"
                                } else {
                                    "$count Players"
                                }
                                FilterChip(
                                    selected = playerCount == count,
                                    onClick = { playerCount = count },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
                                        selectedLabelColor = ChocolateDark
                                    ),
                                    modifier = Modifier.testTag("player_count_chip_$count")
                                )
                            }
                        }
                        if (isTeamBattle) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (playerCount == 4) {
                                    "Team Bubblegum (Pink & Green) vs Team Cocoa (Blue & Orange)"
                                } else {
                                    "Team Bubblegum (Pink, Green, Purple) vs Team Cocoa (Blue, Orange, Yellow)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    activeSeats.forEach { seat ->
                        val idx = seat.seatNumber
                        val cfg = seatStates[idx]
                        val accent = seatAccentColor(seat)
                        val darkAccent = seatDarkColor(seat)

                        ArcadeCard(borderColor = accent.copy(alpha = 0.65f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = accent,
                                    border = BorderStroke(1.5.dp, darkAccent)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (cfg.type == PlayerType.HUMAN) Icons.Filled.Person else Icons.Filled.SmartToy,
                                            contentDescription = null,
                                            tint = TextOnChocolate,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                OutlinedTextField(
                                    value = cfg.name,
                                    onValueChange = { newName ->
                                        seatStates[idx] = cfg.copy(name = newName.take(14))
                                    },
                                    singleLine = true,
                                    label = {
                                        Text(
                                            if (isTeamBattle) {
                                                val team = if (idx % 2 == 0) "Team Bubblegum" else "Team Cocoa"
                                                "${seat.defaultName} ($team)"
                                            } else seat.defaultName
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = darkAccent,
                                        unfocusedBorderColor = ArcadeCardBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = cfg.type == PlayerType.HUMAN,
                                    onClick = {
                                        val nextName = if (cfg.name.endsWith("Bot")) "Player ${idx + 1}" else cfg.name
                                        seatStates[idx] = cfg.copy(type = PlayerType.HUMAN, name = nextName)
                                    },
                                    label = { Text("Human") },
                                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = cfg.type == PlayerType.AI,
                                    onClick = {
                                        val nextName = if (cfg.name.startsWith("Player")) "${seat.defaultName} Bot" else cfg.name
                                        seatStates[idx] = cfg.copy(type = PlayerType.AI, name = nextName)
                                    },
                                    label = { Text("AI") },
                                    leadingIcon = { Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                if (cfg.type == PlayerType.AI) {
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val nextDiff = when (cfg.aiDifficulty) {
                                                    AIDifficulty.EASY -> AIDifficulty.MEDIUM
                                                    AIDifficulty.MEDIUM -> AIDifficulty.HARD
                                                    AIDifficulty.HARD -> AIDifficulty.EASY
                                                }
                                                seatStates[idx] = cfg.copy(aiDifficulty = nextDiff)
                                            },
                                        color = ArcadeSurfaceElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, darkAccent.copy(alpha = 0.65f))
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "AI: ${cfg.aiDifficulty.label}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = darkAccent
                                            )
                                        }
                                    }
                                }
                            }

                            if (mode == GameMode.ELEMENTAL_WAR) {
                                Spacer(Modifier.height(8.dp))
                                val el = seatElements[idx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Affinity: ${el.title} (${el.abilityName})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChocolateDark
                                    )
                                    FilterChip(
                                        selected = true,
                                        onClick = {
                                            val vals = ElementType.entries
                                            seatElements[idx] = vals[(vals.indexOf(el) + 1) % vals.size]
                                        },
                                        label = { Text("Switch Element") }
                                    )
                                }
                            }
                        }
                    }

                    // Mode-Specific Rules Card
                    ArcadeCard {
                        Text(
                            text = "Match Rules",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))

                        RuleToggleRow(
                            label = "Three Consecutive 6s Forfeit",
                            checked = threeSixesRule,
                            onCheckedChange = { threeSixesRule = it }
                        )
                        RuleToggleRow(
                            label = "Exact Roll Required to Finish",
                            checked = exactRollToFinish,
                            onCheckedChange = { exactRollToFinish = it }
                        )
                        if (mode != GameMode.KING_OF_THE_BOARD) {
                            RuleToggleRow(
                                label = "Safe Star Squares",
                                checked = safeSquaresEnabled,
                                onCheckedChange = { safeSquaresEnabled = it }
                            )
                        }

                        if (mode == GameMode.CLASSIC) {
                            RuleToggleRow(
                                label = "Allow Move Undo",
                                checked = allowUndoInClassic,
                                onCheckedChange = { allowUndoInClassic = it }
                            )
                        }

                        if (mode == GameMode.CHAOS) {
                            Spacer(Modifier.height(8.dp))
                            Text("Chaos Event Frequency", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChaosFrequency.entries.forEach { freq ->
                                    FilterChip(
                                        selected = chaosFrequency == freq,
                                        onClick = { chaosFrequency = freq },
                                        label = { Text(freq.label) }
                                    )
                                }
                            }
                        }

                        if (mode == GameMode.SPEED) {
                            RuleToggleRow(
                                label = "Boost Pads (+2 Bonus Steps)",
                                checked = speedBonusMovement,
                                onCheckedChange = { speedBonusMovement = it }
                            )
                            RuleToggleRow(
                                label = "Fast Release (1 or 6)",
                                checked = speedFastRelease,
                                onCheckedChange = { speedFastRelease = it }
                            )
                        }

                        if (mode == GameMode.TREASURE_HUNT) {
                            Spacer(Modifier.height(8.dp))
                            Text("Coin Victory Target", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(100, 150, 250).forEach { target ->
                                    FilterChip(
                                        selected = treasureTargetCoins == target,
                                        onClick = { treasureTargetCoins = target },
                                        label = { Text("$target Coins") }
                                    )
                                }
                            }
                            RuleToggleRow(
                                label = "Capture Bounty (+40 Coins)",
                                checked = treasureCaptureBounty,
                                onCheckedChange = { treasureCaptureBounty = it }
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TreasureWinCondition.entries.forEach { cond ->
                                    FilterChip(
                                        selected = treasureWinCondition == cond,
                                        onClick = { treasureWinCondition = cond },
                                        label = { Text(cond.label) }
                                    )
                                }
                            }
                        }

                        if (mode == GameMode.TEAM_BATTLE) {
                            Spacer(Modifier.height(8.dp))
                            Text("Team Victory Condition", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TeamWinCondition.entries.forEach { cond ->
                                    FilterChip(
                                        selected = teamWinCondition == cond,
                                        onClick = { teamWinCondition = cond },
                                        label = { Text(cond.label) }
                                    )
                                }
                            }
                        }

                        if (mode == GameMode.KING_OF_THE_BOARD) {
                            Spacer(Modifier.height(8.dp))
                            Text("Territory Score Goal", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(20, 25, 35).forEach { pts ->
                                    FilterChip(
                                        selected = territoryTargetScore == pts,
                                        onClick = { territoryTargetScore = pts },
                                        label = { Text("$pts Pts") }
                                    )
                                }
                            }
                        }

                        if (mode == GameMode.LUDO_RUSH) {
                            Spacer(Modifier.height(8.dp))
                            Text("Turn Timer", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(8, 12, 18).forEach { sec ->
                                    FilterChip(
                                        selected = rushTurnSeconds == sec,
                                        onClick = { rushTurnSeconds = sec },
                                        label = { Text("${sec}s Clock") }
                                    )
                                }
                            }
                            RuleToggleRow(
                                label = "Sudden Death (+1 Step at Turn 20+)",
                                checked = rushSuddenDeath,
                                onCheckedChange = { rushSuddenDeath = it }
                            )
                        }

                        if (mode == GameMode.ABSOLUTE_MADNESS) {
                            Spacer(Modifier.height(8.dp))
                            Text("Madness Intensity", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChaosIntensity.entries.forEach { lvl ->
                                    FilterChip(
                                        selected = madnessIntensity == lvl,
                                        onClick = { madnessIntensity = lvl },
                                        label = { Text(lvl.label) }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2).forEach { turns ->
                                    FilterChip(
                                        selected = madnessCadence == turns,
                                        onClick = { madnessCadence = turns },
                                        label = { Text(if (turns == 1) "Every Turn" else "Every 2 Turns") }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    NeonGradientButton(
                        text = "START MATCH",
                        icon = Icons.Filled.PlayArrow,
                        colors = listOf(NeonPink, ArcadeOrange),
                        onClick = {
                            val selectedConfigs = activeSeats.map { seat ->
                                val raw = seatStates[seat.seatNumber]
                                raw.copy(
                                    name = raw.name.ifBlank { seat.defaultName },
                                    teamId = if (isTeamBattle) (seat.seatNumber % 2) else seat.seatNumber
                                )
                            }
                            val baseChaos = preferences.activeChaosConfig
                            val resolvedChaos = if (mode == GameMode.ABSOLUTE_MADNESS) {
                                baseChaos.copy(
                                    intensity = madnessIntensity,
                                    eventFrequencyTurns = madnessCadence
                                )
                            } else if (mode == GameMode.CHAOS) {
                                baseChaos.copy(eventFrequencyTurns = chaosFrequency.turnsBetweenEvents)
                            } else baseChaos

                            val rawRules = RulesConfig(
                                threeSixesRule = threeSixesRule,
                                exactRollToFinish = exactRollToFinish,
                                safeSquaresEnabled = safeSquaresEnabled,
                                allowUndoInClassic = allowUndoInClassic,
                                chaosFrequency = chaosFrequency,
                                chaosLab = resolvedChaos,
                                speedBonusMovement = speedBonusMovement,
                                speedFastRelease = speedFastRelease,
                                treasureTargetCoins = treasureTargetCoins,
                                treasureCaptureBounty = treasureCaptureBounty,
                                treasureWinCondition = treasureWinCondition,
                                teamWinCondition = teamWinCondition,
                                territoryTargetScore = territoryTargetScore,
                                rushTurnSeconds = rushTurnSeconds,
                                rushSuddenDeathEnabled = rushSuddenDeath,
                                seatElements = seatElements.toList()
                            )
                            val sanitized = SpecialModeCompatibility.sanitizeConfig(mode, rawRules)
                            onStartMatch(selectedConfigs, sanitized)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_match_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

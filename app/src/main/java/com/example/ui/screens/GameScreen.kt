package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.preferences.UserPreferences
import com.example.data.repository.MatchRewardSummary
import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import com.example.game.engine.TurnPhase
import com.example.game.model.ChaosAbilityType
import com.example.game.model.DiceRollResult
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.PlayerState
import com.example.game.model.SeatColor
import com.example.game.rendering.BoardRenderer
import com.example.game.rendering.seatAccentColor
import com.example.game.rules.RulesFactory
import com.example.ui.components.AnimatedDiceControl
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ArcadeCardBorder
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    state: GameState?,
    preferences: UserPreferences,
    isDiceRolling: Boolean,
    isPaused: Boolean,
    elapsedSeconds: Int,
    bannerToast: String?,
    rewardSummary: MatchRewardSummary?,
    rollingTarget: DiceRollResult? = null,
    diceRollNonce: Int = 0,
    diceLandNonce: Int = 0,
    rushSecondsRemaining: Int? = null,
    onRollDice: () -> Unit,
    onTokenTap: (SeatColor, Int, LegalMove?) -> Unit,
    onUseAbility: (Int?, SeatColor?, Int?) -> Unit = { _, _, _ -> },
    onUseSpecialAbility: (Int?) -> Unit = {},
    onConfirmChaosEvent: () -> Unit,
    onUndoMove: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onRestartMatch: () -> Unit,
    onExitToMenu: () -> Unit,
    onDismissToast: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showChaosAbilityDialog by remember { mutableStateOf(false) }
    var showSpecialAbilityDialog by remember { mutableStateOf(false) }

    // Automatically pause timers and rolling animation safely when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onTogglePause(true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(bannerToast) {
        if (bannerToast != null) {
            delay(2200L)
            onDismissToast()
        }
    }

    if (state == null) {
        ArcadeBackground(
            modifier = Modifier.fillMaxSize(),
            style = preferences.cosmetics.backgroundStyle,
            animationIntensity = preferences.animationIntensity
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading Arena...", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        }
        return
    }

    val currentAccent = seatAccentColor(state.currentPlayer.seat)
    val canHumanRoll = !isPaused &&
        !isDiceRolling &&
        state.phase == TurnPhase.WAITING_FOR_ROLL &&
        !state.currentPlayer.isAI &&
        !state.currentPlayer.isEliminated

    val supportsUndo = RulesFactory.forMode(state.mode).supportsUndo(state.rulesConfig) &&
        state.undoStack.isNotEmpty() && !state.currentPlayer.isAI

    ArcadeBackground(
        modifier = Modifier.fillMaxSize(),
        style = preferences.cosmetics.backgroundStyle,
        animationIntensity = preferences.animationIntensity
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                val isWide = maxWidth > maxHeight && maxWidth > 620.dp

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            BoardRenderer(
                                state = state,
                                boardTheme = preferences.cosmetics.boardTheme,
                                tokenSkin = preferences.cosmetics.tokenSkin,
                                animationIntensity = preferences.animationIntensity,
                                onTokenTap = { owner, tid ->
                                    if (preferences.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onTokenTap(owner, tid, null)
                                },
                                modifier = Modifier.fillMaxHeight(0.95f)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            GameTopHeader(
                                state = state,
                                elapsedSeconds = elapsedSeconds,
                                rushSecondsRemaining = rushSecondsRemaining,
                                supportsUndo = supportsUndo,
                                onUndo = onUndoMove,
                                onPause = { onTogglePause(true) }
                            )
                            PlayerRosterRow(state = state)
                            StatusBannerStrip(state = state, accent = currentAccent)
                            DiceControlDock(
                                state = state,
                                preferences = preferences,
                                isDiceRolling = isDiceRolling,
                                canHumanRoll = canHumanRoll,
                                rollingTarget = rollingTarget,
                                rollNonce = diceRollNonce,
                                landNonce = diceLandNonce,
                                accent = currentAccent,
                                onRoll = onRollDice,
                                onTokenTap = onTokenTap,
                                onOpenChaosAbility = { showChaosAbilityDialog = true },
                                onOpenSpecialAbility = { showSpecialAbilityDialog = true }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GameTopHeader(
                            state = state,
                            elapsedSeconds = elapsedSeconds,
                            rushSecondsRemaining = rushSecondsRemaining,
                            supportsUndo = supportsUndo,
                            onUndo = onUndoMove,
                            onPause = { onTogglePause(true) }
                        )

                        PlayerRosterRow(state = state)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BoardRenderer(
                                state = state,
                                boardTheme = preferences.cosmetics.boardTheme,
                                tokenSkin = preferences.cosmetics.tokenSkin,
                                animationIntensity = preferences.animationIntensity,
                                onTokenTap = { owner, tid ->
                                    if (preferences.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onTokenTap(owner, tid, null)
                                }
                            )
                        }

                        StatusBannerStrip(state = state, accent = currentAccent)

                        Spacer(Modifier.height(6.dp))

                        DiceControlDock(
                            state = state,
                            preferences = preferences,
                            isDiceRolling = isDiceRolling,
                            canHumanRoll = canHumanRoll,
                            rollingTarget = rollingTarget,
                            rollNonce = diceRollNonce,
                            landNonce = diceLandNonce,
                            accent = currentAccent,
                            onRoll = onRollDice,
                            onTokenTap = onTokenTap,
                            onOpenChaosAbility = { showChaosAbilityDialog = true },
                            onOpenSpecialAbility = { showSpecialAbilityDialog = true }
                        )
                    }
                }
            }

            // Floating Event / Capture Toast
            AnimatedVisibility(
                visible = bannerToast != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ArcadeSurfaceElevated.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, GoldCoin),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = bannerToast.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldCoin,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Chaos Ability Activation Dialog
            if (showChaosAbilityDialog && state.currentPlayer.heldAbility != null) {
                ChaosAbilityActivationDialog(
                    state = state,
                    ability = state.currentPlayer.heldAbility!!,
                    onDismiss = { showChaosAbilityDialog = false },
                    onConfirm = { ownTokenId, oppSeat, oppTokenId ->
                        showChaosAbilityDialog = false
                        onUseAbility(ownTokenId, oppSeat, oppTokenId)
                    }
                )
            }

            // Special Mode Ability Activation Dialog
            if (showSpecialAbilityDialog) {
                SpecialAbilityActivationDialog(
                    state = state,
                    onDismiss = { showSpecialAbilityDialog = false },
                    onConfirm = { tokenId ->
                        showSpecialAbilityDialog = false
                        onUseSpecialAbility(tokenId)
                    }
                )
            }

            // Chaos Event Confirmation Modal
            val pendingChaos = state.pendingChaosEvent
            if (state.phase == TurnPhase.PENDING_CHAOS_EVENT && pendingChaos != null) {
                Dialog(onDismissRequest = {}) {
                    ArcadeCard(
                        borderColor = NeonPink,
                        containerColor = ArcadeSurface
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = NeonPink,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            ArcadePillBadge(text = pendingChaos.type.badge, color = NeonPink)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = pendingChaos.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pendingChaos.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        if (!state.currentPlayer.isAI) {
                            NeonGradientButton(
                                text = "ACTIVATE EVENT",
                                colors = listOf(NeonPink, NeonPurple),
                                onClick = onConfirmChaosEvent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_chaos_event_button")
                            )
                        } else {
                            Text(
                                text = "${state.currentPlayer.name} is activating event...",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricBlue
                            )
                        }
                    }
                }
            }

            // Pause Dialog
            if (isPaused) {
                Dialog(onDismissRequest = { onTogglePause(false) }) {
                    ArcadeCard(borderColor = ElectricBlue) {
                        Text(
                            text = "Match Paused",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${state.mode.displayName} • Turn ${state.turnNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        NeonGradientButton(
                            text = "RESUME MATCH",
                            icon = Icons.Filled.PlayArrow,
                            colors = listOf(LimeGreen, ElectricBlue),
                            onClick = { onTogglePause(false) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonGradientButton(
                            text = "RESTART MATCH",
                            icon = Icons.Filled.Refresh,
                            colors = listOf(ArcadeOrange, NeonPink),
                            onClick = onRestartMatch,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonGradientButton(
                            text = "RETURN TO MENU",
                            icon = Icons.Filled.Home,
                            colors = listOf(ArcadeSurfaceElevated, ArcadeCardBorder),
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Victory Celebration Dialog
            if (state.phase == TurnPhase.GAME_OVER) {
                com.example.ui.components.VictoryFireworksOverlay(
                    style = preferences.cosmetics.victoryEffect,
                    animationIntensity = preferences.animationIntensity
                )
                val winner = state.winnerSeat?.let { state.playerFor(it) } ?: state.currentPlayer
                val winAccent = seatAccentColor(winner.seat)
                Dialog(onDismissRequest = {}) {
                    ArcadeCard(borderColor = GoldCoin) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Victory Trophy",
                                tint = GoldCoin,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "VICTORY!",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = GoldCoin
                                )
                                Text(
                                    text = state.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = winAccent
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ArcadeNavyDeep,
                            border = BorderStroke(1.dp, ArcadeCardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Turns: ${state.turnNumber} • Moves: ${state.moveCount}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                Text("Time: ${formatClock(elapsedSeconds)}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                if (state.mode == GameMode.KING_OF_THE_BOARD) {
                                    Text(
                                        text = "Winning Territory Score: ${state.specialState.scoreFor(winner.seat)} Pts",
                                        color = GoldCoin,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (rewardSummary != null) {
                                    Text(
                                        text = "+${rewardSummary.xpEarned} XP Earned (Level ${rewardSummary.newLevel})",
                                        color = ElectricBlue,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (rewardSummary.newlyUnlockedAchievements.isNotEmpty()) {
                                        Text(
                                            text = "Unlocked: ${rewardSummary.newlyUnlockedAchievements.joinToString { it.title }}",
                                            color = LimeGreen,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        NeonGradientButton(
                            text = "PLAY AGAIN",
                            icon = Icons.Filled.Refresh,
                            colors = listOf(NeonPink, ArcadeOrange),
                            onClick = onRestartMatch,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonGradientButton(
                            text = "MAIN MENU",
                            icon = Icons.Filled.Home,
                            colors = listOf(ElectricBlue, NeonPurple),
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameTopHeader(
    state: GameState,
    elapsedSeconds: Int,
    rushSecondsRemaining: Int?,
    supportsUndo: Boolean,
    onUndo: () -> Unit,
    onPause: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.mode.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    ArcadePillBadge(
                        text = "T${state.turnNumber} • ${formatClock(elapsedSeconds)}",
                        color = ElectricBlue
                    )
                }

                when (state.mode) {
                    GameMode.TREASURE_HUNT -> {
                        Text(
                            text = "Goal: ${state.rulesConfig.treasureTargetCoins} Coins",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin
                        )
                    }
                    GameMode.CHAOS, GameMode.ABSOLUTE_MADNESS -> {
                        val freq = if (state.mode == GameMode.CHAOS) {
                            state.rulesConfig.chaosLab.eventFrequencyTurns.coerceAtLeast(1)
                        } else {
                            state.rulesConfig.chaosLab.eventFrequencyTurns.coerceIn(1, 2)
                        }
                        val nextIn = (freq - state.turnCountSinceChaos).coerceAtLeast(1)
                        Text(
                            text = "${state.rulesConfig.chaosLab.presetName} • Event in $nextIn turn(s) • Hazards: ${state.meteors.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GameMode.KING_OF_THE_BOARD -> {
                        val crownIdx = state.specialState.controlZones.firstOrNull { it.isCrown }?.trackIndex ?: 10
                        Text(
                            text = "Goal: ${state.specialState.targetTerritoryScore} Pts • Crown Tile #$crownIdx",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin
                        )
                    }
                    GameMode.DREAM_LOGIC -> {
                        val rule = state.specialState.activeDreamRule
                        Text(
                            text = "${rule.title} (${state.specialState.dreamCyclesRemaining}t): ${rule.shortRule}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GameMode.COSMIC_CHAOS -> {
                        val extra = when {
                            state.specialState.cosmicTimeRiftTurns > 0 -> "Time Rift (${state.specialState.cosmicTimeRiftTurns}t)"
                            state.specialState.cosmicSolarSurgeTurns > 0 -> "Solar Surge +2 (${state.specialState.cosmicSolarSurgeTurns}t)"
                            else -> "Wormholes 6↔32 • 19↔45"
                        }
                        Text(text = extra, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    }
                    GameMode.GLITCH_WORLD -> {
                        val warn = state.specialState.activeWarning
                            ?: "Voids: ${state.specialState.specialTiles.count { it.kind.isHazard }}"
                        Text(
                            text = warn,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.specialState.activeWarning != null) CrimsonAlert else LimeGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GameMode.HAUNTED_LUDO -> {
                        Text(
                            text = "Spirit Gates 11↔37 • Holy Ground cleanses curses",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonPurple
                        )
                    }
                    GameMode.LUDO_RUSH -> {
                        val sd = if (state.specialState.suddenDeathActive) "SUDDEN DEATH +1 • " else ""
                        Text(
                            text = "${sd}Rush Clock: ${rushSecondsRemaining ?: state.rulesConfig.rushTurnSeconds}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = if ((rushSecondsRemaining ?: 10) <= 3) CrimsonAlert else ArcadeOrange
                        )
                    }
                    else -> Unit
                }
            }

            if (supportsUndo) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onUndo)
                        .testTag("game_undo_button"),
                    shape = CircleShape,
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, ArcadeCardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Move", tint = TextPrimary)
                    }
                }
                Spacer(Modifier.width(8.dp))
            }

            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPause)
                    .testTag("game_pause_button"),
                shape = CircleShape,
                color = ArcadeSurfaceElevated,
                border = BorderStroke(1.dp, ArcadeCardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause Game", tint = TextPrimary)
                }
            }
        }

        if (state.mode == GameMode.LUDO_RUSH && rushSecondsRemaining != null && state.phase != TurnPhase.GAME_OVER) {
            val maxSec = state.rulesConfig.rushTurnSeconds.coerceAtLeast(1)
            val progress = (rushSecondsRemaining.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .testTag("rush_countdown_bar"),
                color = if (rushSecondsRemaining <= 3) CrimsonAlert else ArcadeOrange,
                trackColor = ArcadeNavyDeep
            )
        }
    }
}

@Composable
private fun PlayerRosterRow(state: GameState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        state.players.forEachIndexed { idx, player ->
            val isTurn = idx == state.currentSeatIndex && state.phase != TurnPhase.GAME_OVER
            PlayerChipCard(
                state = state,
                player = player,
                isCurrentTurn = isTurn,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PlayerChipCard(
    state: GameState,
    player: PlayerState,
    isCurrentTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = seatAccentColor(player.seat)
    val showLives = (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
        state.rulesConfig.chaosLab.isEliminationEnabled
    val showCoins = state.mode == GameMode.TREASURE_HUNT
    val showTeam = state.mode == GameMode.TEAM_BATTLE
    val showTerritory = state.mode == GameMode.KING_OF_THE_BOARD
    val elementState = if (state.mode == GameMode.ELEMENTAL_WAR) state.specialState.elementFor(player.seat) else null
    val rushStreak = if (state.mode == GameMode.LUDO_RUSH) state.specialState.rushFor(player.seat)?.streak ?: 0 else 0

    Surface(
        modifier = modifier.alpha(if (player.isEliminated) 0.45f else 1f),
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrentTurn) accent.copy(alpha = 0.22f) else ArcadeSurface,
        border = BorderStroke(if (isCurrentTurn) 2.dp else 1.dp, if (isCurrentTurn) accent else ArcadeCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            if (player.isEliminated) {
                ArcadePillBadge(text = "OUT", color = CrimsonAlert)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(state.boardSpec.tokensPerPlayer) { idx ->
                        val done = idx < player.tokensFinished
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (done) accent else ArcadeNavyDeep)
                        )
                    }
                }
            }

            if (showLives && !player.isEliminated) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Favorite, contentDescription = "Lives", tint = CrimsonAlert, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("${player.livesRemaining}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            } else if (showCoins) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Paid, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("${player.coins}", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                }
            } else if (showTerritory) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("${state.specialState.scoreFor(player.seat)}", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                }
            } else if (elementState != null) {
                Text(
                    text = "${elementState.element.title.take(4)} ⚡${elementState.charges}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            } else if (showTeam) {
                Text(
                    text = if (player.teamId == 0) "NEON" else "CYBER",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            val badgeText = when {
                player.isEliminated -> null
                player.heldAbility != null -> player.heldAbility.shortBadge
                player.doubleDiceNextTurn -> "2X DICE"
                player.reverseNextTurn -> "REV"
                player.slowCurseTurns > 0 -> "SLOW"
                player.bonusDashSteps > 0 -> "+${player.bonusDashSteps}"
                rushStreak > 0 -> "🔥x$rushStreak"
                else -> null
            }
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldCoin,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StatusBannerStrip(state: GameState, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ArcadeSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DiceControlDock(
    state: GameState,
    preferences: UserPreferences,
    isDiceRolling: Boolean,
    canHumanRoll: Boolean,
    rollingTarget: DiceRollResult?,
    rollNonce: Int,
    landNonce: Int,
    accent: Color,
    onRoll: () -> Unit,
    onTokenTap: (SeatColor, Int, LegalMove?) -> Unit,
    onOpenChaosAbility: () -> Unit,
    onOpenSpecialAbility: () -> Unit
) {
    val current = state.currentPlayer
    val canActivatePreRoll = canHumanRoll && state.phase == TurnPhase.WAITING_FOR_ROLL
    val hasChaosAbility = canActivatePreRoll && current.heldAbility != null && current.abilityCooldownTurns == 0

    val specialSkillLabel: String? = if (canActivatePreRoll) {
        when (state.mode) {
            GameMode.ELEMENTAL_WAR -> {
                val es = state.specialState.elementFor(current.seat)
                if (es != null && es.charges > 0 && es.cooldownTurns == 0) es.element.abilityName else null
            }
            GameMode.HAUNTED_LUDO -> {
                val ward = state.specialState.hauntedWardCooldowns.firstOrNull { it.seat == current.seat }
                if (ward != null && ward.streak == 0) "Spirit Ward" else null
            }
            GameMode.DREAM_LOGIC -> {
                val lucid = state.specialState.lucidFor(current.seat)
                if (lucid != null && lucid.charges > 0 && !lucid.lucidActiveThisTurn) "Lucid Moment" else null
            }
            else -> null
        }
    } else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSurface,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${current.name} (${if (current.isAI) "AI" else "YOU"})",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                when {
                    state.phase == TurnPhase.WAITING_FOR_ROLL && !current.isAI -> {
                        Text(
                            text = if (current.doubleDiceNextTurn) "Tap dice for DOUBLE ROLL!" else "Tap dice to roll",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (hasChaosAbility || specialSkillLabel != null) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val held = current.heldAbility
                                if (hasChaosAbility && held != null) {
                                    Surface(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = onOpenChaosAbility)
                                            .testTag("use_chaos_ability_button"),
                                        color = NeonPink.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, NeonPink)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = NeonPink, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(held.shortBadge, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        }
                                    }
                                }
                                if (specialSkillLabel != null) {
                                    Surface(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = onOpenSpecialAbility)
                                            .testTag("use_special_ability_button"),
                                        color = ElectricBlue.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ElectricBlue)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(specialSkillLabel, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    state.phase == TurnPhase.CHOOSING_MOVE && !current.isAI -> {
                        Text(
                            text = "Tap a glowing token or quick-pick:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LimeGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val seenPrimaryTags = mutableSetOf<Int>()
                            state.legalMoves.forEachIndexed { idx, move ->
                                val tag = if (seenPrimaryTags.add(move.tokenId)) {
                                    "quick_move_token_${move.tokenId}"
                                } else {
                                    "quick_move_alt_${idx}_token_${move.tokenId}"
                                }
                                val chipLabel = move.moveLabel ?: ("#${move.tokenId + 1}" + if (move.willCapture) "!" else "")
                                Surface(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onTokenTap(move.tokenOwner, move.tokenId, move) }
                                        .testTag(tag),
                                    color = seatAccentColor(move.tokenOwner).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, seatAccentColor(move.tokenOwner))
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    state.phase == TurnPhase.DISTRIBUTING_LUCKY_SEVEN && !current.isAI -> {
                        Text(
                            text = "Lucky 7: ${state.luckySevenRemaining} steps left — tap token",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldCoin
                        )
                    }
                    else -> {
                        Text(
                            text = if (isDiceRolling) "Rolling dice..." else "AI thinking...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            AnimatedDiceControl(
                die1 = state.lastRoll?.die1 ?: 6,
                die2 = state.lastRoll?.die2,
                isRolling = isDiceRolling,
                canRoll = canHumanRoll,
                accentColor = accent,
                diceStyle = preferences.cosmetics.diceStyle,
                onRollClick = onRoll,
                dieSize = 58.dp,
                rollingTarget = rollingTarget,
                rollNonce = rollNonce,
                landNonce = landNonce,
                consecutiveSixes = current.consecutiveSixes,
                hapticsEnabled = preferences.hapticsEnabled,
                animationIntensity = preferences.animationIntensity,
                lastRollResult = state.lastRoll,
                gameMode = state.mode
            )
        }
    }
}

@Composable
private fun ChaosAbilityActivationDialog(
    state: GameState,
    ability: ChaosAbilityType,
    onDismiss: () -> Unit,
    onConfirm: (Int?, SeatColor?, Int?) -> Unit
) {
    val current = state.currentPlayer
    val ownTrack = remember(state) {
        state.tokensFor(current.seat).filter { it.isOnMainTrack(state.boardSpec) }
    }
    val rivals = remember(state) {
        state.activePlayers().filter { it.seat != current.seat }
    }
    var selectedOwnId by remember(ownTrack) { mutableStateOf(ownTrack.firstOrNull()?.id) }
    var selectedOppSeat by remember(rivals) { mutableStateOf(rivals.firstOrNull()?.seat) }

    Dialog(onDismissRequest = onDismiss) {
        ArcadeCard(borderColor = NeonPink, containerColor = ArcadeSurface) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = NeonPink, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text(ability.title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            Spacer(Modifier.height(8.dp))
            Text(ability.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Text(ability.limitation, style = MaterialTheme.typography.labelSmall, color = GoldCoin)

            if (ability in listOf(ChaosAbilityType.SHIELD, ChaosAbilityType.TELEPORT, ChaosAbilityType.SWAP) && ownTrack.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Select your token:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ownTrack.forEach { tok ->
                        FilterChip(
                            selected = selectedOwnId == tok.id,
                            onClick = { selectedOwnId = tok.id },
                            label = { Text("#${tok.id + 1}") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonPink.copy(alpha = 0.25f))
                        )
                    }
                }
            }

            if (ability == ChaosAbilityType.REVERSE && rivals.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Select target rival:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rivals.forEach { rival ->
                        FilterChip(
                            selected = selectedOppSeat == rival.seat,
                            onClick = { selectedOppSeat = rival.seat },
                            label = { Text(rival.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ArcadeOrange.copy(alpha = 0.25f))
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("CANCEL", color = TextSecondary)
                }
                NeonGradientButton(
                    text = "ACTIVATE",
                    colors = listOf(NeonPink, NeonPurple),
                    onClick = { onConfirm(selectedOwnId, selectedOppSeat, null) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SpecialAbilityActivationDialog(
    state: GameState,
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit
) {
    val current = state.currentPlayer
    val ownTrack = remember(state) {
        state.tokensFor(current.seat).filter { it.isOnMainTrack(state.boardSpec) }
    }
    var selectedTokenId by remember(ownTrack) { mutableStateOf(ownTrack.firstOrNull()?.id) }

    val (title, desc, limit, needsToken) = when (state.mode) {
        GameMode.ELEMENTAL_WAR -> {
            val el = state.specialState.elementFor(current.seat)?.element ?: ElementType.FIRE
            Quadruple(el.abilityName, el.abilityDescription, el.limitation, el != ElementType.FIRE)
        }
        GameMode.HAUNTED_LUDO -> Quadruple(
            "Spirit Ward",
            "Cleanses Slow/Possession curses and shields a track token against Ghosts and attacks.",
            "3-turn cooldown • Protects 1 token",
            true
        )
        GameMode.DREAM_LOGIC -> Quadruple(
            "Lucid Moment",
            "Bends the dream back to normal forward rules & standard Safe Stars for this turn.",
            "Consumes 1 Lucid charge • Recharges every 4 turns",
            false
        )
        else -> Quadruple("Skill", "", "", false)
    }

    Dialog(onDismissRequest = onDismiss) {
        ArcadeCard(borderColor = ElectricBlue, containerColor = ArcadeSurface) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            Spacer(Modifier.height(8.dp))
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Text(limit, style = MaterialTheme.typography.labelSmall, color = GoldCoin)

            if (needsToken && ownTrack.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Select your token:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ownTrack.forEach { tok ->
                        FilterChip(
                            selected = selectedTokenId == tok.id,
                            onClick = { selectedTokenId = tok.id },
                            label = { Text("#${tok.id + 1}") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue.copy(alpha = 0.25f))
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("CANCEL", color = TextSecondary)
                }
                NeonGradientButton(
                    text = "USE SKILL",
                    colors = listOf(ElectricBlue, NeonPurple),
                    onClick = { onConfirm(selectedTokenId) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private fun formatClock(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

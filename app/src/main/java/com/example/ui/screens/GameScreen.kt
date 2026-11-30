package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.preferences.UserPreferences
import com.example.data.repository.MatchRewardSummary
import com.example.game.engine.GameState
import com.example.game.engine.TurnPhase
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
    onRollDice: () -> Unit,
    onTokenTap: (SeatColor, Int) -> Unit,
    onConfirmChaosEvent: () -> Unit,
    onUndoMove: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onRestartMatch: () -> Unit,
    onExitToMenu: () -> Unit,
    onDismissToast: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(bannerToast) {
        if (bannerToast != null) {
            delay(2200L)
            onDismissToast()
        }
    }

    if (state == null) {
        ArcadeBackground(modifier = Modifier.fillMaxSize()) {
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
        !state.currentPlayer.isAI

    val supportsUndo = RulesFactory.forMode(state.mode).supportsUndo(state.rulesConfig) &&
        state.undoStack.isNotEmpty() && !state.currentPlayer.isAI

    ArcadeBackground(modifier = Modifier.fillMaxSize()) {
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
                                    onTokenTap(owner, tid)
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
                                accent = currentAccent,
                                onRoll = {
                                    if (preferences.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onRollDice()
                                },
                                onTokenTap = onTokenTap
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
                                    onTokenTap(owner, tid)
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
                            accent = currentAccent,
                            onRoll = {
                                if (preferences.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onRollDice()
                            },
                            onTokenTap = onTokenTap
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

            // Chaos Event Confirmation Modal (displays event BEFORE applying!)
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
    supportsUndo: Boolean,
    onUndo: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.mode.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.width(8.dp))
                ArcadePillBadge(
                    text = "T${state.turnNumber} • ${formatClock(elapsedSeconds)}",
                    color = ElectricBlue
                )
            }
            if (state.mode == GameMode.TREASURE_HUNT) {
                Text(
                    text = "Goal: ${state.rulesConfig.treasureTargetCoins} Coins",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldCoin
                )
            } else if (state.mode == GameMode.CHAOS) {
                val nextIn = (state.rulesConfig.chaosFrequency.turnsBetweenEvents - state.turnCountSinceChaos).coerceAtLeast(1)
                Text(
                    text = "Next Chaos Event in $nextIn turn(s) • Meteors: ${state.meteors.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPink
                )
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
                player = player,
                totalTokens = state.boardSpec.tokensPerPlayer,
                showCoins = state.mode == GameMode.TREASURE_HUNT,
                showTeam = state.mode == GameMode.TEAM_BATTLE,
                isCurrentTurn = isTurn,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PlayerChipCard(
    player: PlayerState,
    totalTokens: Int,
    showCoins: Boolean,
    showTeam: Boolean,
    isCurrentTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = seatAccentColor(player.seat)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrentTurn) accent.copy(alpha = 0.22f) else ArcadeSurface,
        border = BorderStroke(if (isCurrentTurn) 2.dp else 1.dp, if (isCurrentTurn) accent else ArcadeCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(totalTokens) { idx ->
                    val done = idx < player.tokensFinished
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (done) accent else ArcadeNavyDeep)
                    )
                }
            }
            if (showCoins) {
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Paid, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("${player.coins}", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                }
            } else if (showTeam) {
                Text(
                    text = if (player.teamId == 0) "NEON" else "CYBER",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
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
    accent: Color,
    onRoll: () -> Unit,
    onTokenTap: (SeatColor, Int) -> Unit
) {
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
                    text = "${state.currentPlayer.name} (${if (state.currentPlayer.isAI) "AI" else "YOU"})",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                when {
                    state.phase == TurnPhase.WAITING_FOR_ROLL && !state.currentPlayer.isAI -> {
                        Text(
                            text = if (state.currentPlayer.doubleDiceNextTurn) "Tap dice for DOUBLE ROLL!" else "Tap dice to roll",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    state.phase == TurnPhase.CHOOSING_MOVE && !state.currentPlayer.isAI -> {
                        Text(
                            text = "Tap a glowing token or quick-pick:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LimeGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.legalMoves.forEach { move ->
                                Surface(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onTokenTap(move.tokenOwner, move.tokenId) }
                                        .testTag("quick_move_token_${move.tokenId}"),
                                    color = seatAccentColor(move.tokenOwner).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, seatAccentColor(move.tokenOwner))
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = "#${move.tokenId + 1}" + if (move.willCapture) "!" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    state.phase == TurnPhase.DISTRIBUTING_LUCKY_SEVEN && !state.currentPlayer.isAI -> {
                        Text(
                            text = "Lucky 7: ${state.luckySevenRemaining} steps left — tap token",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldCoin
                        )
                    }
                    else -> {
                        Text(
                            text = "AI thinking...",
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
                dieSize = 58.dp
            )
        }
    }
}

private fun formatClock(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

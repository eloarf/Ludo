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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.game.engine.GameEngine
import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import com.example.game.engine.TurnPhase
import com.example.game.model.ChaosAbilityType
import com.example.game.model.DiceRollResult
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.PlayerState
import com.example.game.model.PlayerType
import com.example.game.model.SeatColor
import com.example.game.rendering.BoardRenderer
import com.example.game.rendering.TokenHopVisualState
import com.example.game.rendering.seatAccentColor
import com.example.game.rules.RulesFactory
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PlayerCornerDicePod
import com.example.ui.theme.ArcadeCardBorder
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.ChocolateMilk
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StrawberryFrost
import com.example.ui.theme.TextOnChocolate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.EventSequenceStage
import com.example.viewmodel.FinishedPlaceBanner
import com.example.viewmodel.SequencedEventUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
    hopVisualState: TokenHopVisualState? = null,
    isAnimatingBoard: Boolean = false,
    highlightedTrackIndex: Int? = null,
    sequencedEvent: SequencedEventUiState? = null,
    finishedPlaceBanner: FinishedPlaceBanner? = null,
    onRollDice: () -> Unit,
    onTokenTap: (SeatColor, Int, LegalMove?) -> Unit,
    onUseAbility: (Int?, SeatColor?, Int?) -> Unit = { _, _, _ -> },
    onUseSpecialAbility: (Int?) -> Unit = {},
    onConfirmChaosEvent: () -> Unit,
    onSkipEventAnimation: () -> Unit = {},
    onDismissFinishedPlaceBanner: () -> Unit = {},
    onMarkModeTutorialSeen: (GameMode) -> Unit = {},
    onOpenSettings: () -> Unit = {},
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
    var showEventLogDialog by remember { mutableStateOf(false) }
    var showHelpRulesDialog by remember { mutableStateOf(false) }
    var tutorialDismissedForSession by remember(state?.matchId) { mutableStateOf(false) }

    // Remember the last rolled dice face per seat so each corner pod displays its owner's latest die
    val lastRollBySeat = remember(state?.matchId) { mutableStateMapOf<SeatColor, DiceRollResult>() }
    val trackedRoll = state?.lastRoll
    val trackedSeat = state?.currentPlayer?.seat
    LaunchedEffect(state?.moveCount, state?.turnNumber, trackedRoll, trackedSeat) {
        if (trackedSeat != null && trackedRoll != null) {
            lastRollBySeat[trackedSeat] = trackedRoll
        }
    }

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

    LaunchedEffect(finishedPlaceBanner) {
        if (finishedPlaceBanner != null) {
            delay(3200L)
            onDismissFinishedPlaceBanner()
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
        !isAnimatingBoard &&
        sequencedEvent == null &&
        state.phase == TurnPhase.WAITING_FOR_ROLL &&
        !state.currentPlayer.isAI &&
        state.currentPlayer.isMatchActive

    val supportsUndo = RulesFactory.forMode(state.mode).supportsUndo(state.rulesConfig) &&
        state.undoStack.isNotEmpty() &&
        !state.currentPlayer.isAI &&
        !isAnimatingBoard &&
        sequencedEvent == null

    val shouldShowFirstTimeTutorial = !tutorialDismissedForSession &&
        state.turnNumber <= 1 &&
        state.moveCount == 0 &&
        state.phase == TurnPhase.WAITING_FOR_ROLL &&
        !preferences.seenModeTutorials.contains(state.mode.name)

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
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val isWide = maxWidth > maxHeight && maxWidth > 640.dp

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CornerDiceClusterRow(
                                state = state,
                                isTopRow = true,
                                preferences = preferences,
                                isDiceRolling = isDiceRolling,
                                canHumanRoll = canHumanRoll,
                                rollingTarget = rollingTarget,
                                rollNonce = diceRollNonce,
                                landNonce = diceLandNonce,
                                lastRollBySeat = lastRollBySeat,
                                onRoll = onRollDice
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BoardRenderer(
                                    state = state,
                                    boardTheme = preferences.cosmetics.boardTheme,
                                    tokenSkin = preferences.cosmetics.tokenSkin,
                                    animationIntensity = preferences.animationIntensity,
                                    hopVisualState = hopVisualState,
                                    highlightedTrackIndex = highlightedTrackIndex,
                                    onTokenTap = { owner, tid ->
                                        if (preferences.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onTokenTap(owner, tid, null)
                                    }
                                )
                            }
                            CornerDiceClusterRow(
                                state = state,
                                isTopRow = false,
                                preferences = preferences,
                                isDiceRolling = isDiceRolling,
                                canHumanRoll = canHumanRoll,
                                rollingTarget = rollingTarget,
                                rollNonce = diceRollNonce,
                                landNonce = diceLandNonce,
                                lastRollBySeat = lastRollBySeat,
                                onRoll = onRollDice
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            GameTopHeader(
                                state = state,
                                elapsedSeconds = elapsedSeconds,
                                rushSecondsRemaining = rushSecondsRemaining,
                                supportsUndo = supportsUndo,
                                onOpenEventLog = { showEventLogDialog = true },
                                onOpenHelp = { showHelpRulesDialog = true },
                                onUndo = onUndoMove,
                                onPause = { onTogglePause(true) }
                            )
                            TurnActionStrip(
                                state = state,
                                accent = currentAccent,
                                isDiceRolling = isDiceRolling,
                                isAnimatingBoard = isAnimatingBoard,
                                canHumanRoll = canHumanRoll,
                                onTokenTap = onTokenTap,
                                onOpenChaosAbility = { showChaosAbilityDialog = true },
                                onOpenSpecialAbility = { showSpecialAbilityDialog = true },
                                onOpenHelp = { showHelpRulesDialog = true },
                                onOpenEventLog = { showEventLogDialog = true }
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
                            onOpenEventLog = { showEventLogDialog = true },
                            onOpenHelp = { showHelpRulesDialog = true },
                            onUndo = onUndoMove,
                            onPause = { onTogglePause(true) }
                        )

                        Spacer(Modifier.height(4.dp))

                        CornerDiceClusterRow(
                            state = state,
                            isTopRow = true,
                            preferences = preferences,
                            isDiceRolling = isDiceRolling,
                            canHumanRoll = canHumanRoll,
                            rollingTarget = rollingTarget,
                            rollNonce = diceRollNonce,
                            landNonce = diceLandNonce,
                            lastRollBySeat = lastRollBySeat,
                            onRoll = onRollDice
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BoardRenderer(
                                state = state,
                                boardTheme = preferences.cosmetics.boardTheme,
                                tokenSkin = preferences.cosmetics.tokenSkin,
                                animationIntensity = preferences.animationIntensity,
                                hopVisualState = hopVisualState,
                                highlightedTrackIndex = highlightedTrackIndex,
                                onTokenTap = { owner, tid ->
                                    if (preferences.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onTokenTap(owner, tid, null)
                                }
                            )
                        }

                        CornerDiceClusterRow(
                            state = state,
                            isTopRow = false,
                            preferences = preferences,
                            isDiceRolling = isDiceRolling,
                            canHumanRoll = canHumanRoll,
                            rollingTarget = rollingTarget,
                            rollNonce = diceRollNonce,
                            landNonce = diceLandNonce,
                            lastRollBySeat = lastRollBySeat,
                            onRoll = onRollDice
                        )

                        Spacer(Modifier.height(4.dp))

                        TurnActionStrip(
                            state = state,
                            accent = currentAccent,
                            isDiceRolling = isDiceRolling,
                            isAnimatingBoard = isAnimatingBoard,
                            canHumanRoll = canHumanRoll,
                            onTokenTap = onTokenTap,
                            onOpenChaosAbility = { showChaosAbilityDialog = true },
                            onOpenSpecialAbility = { showSpecialAbilityDialog = true },
                            onOpenHelp = { showHelpRulesDialog = true },
                            onOpenEventLog = { showEventLogDialog = true }
                        )
                    }
                }
            }

            // Floating Event / Capture Toast
            AnimatedVisibility(
                visible = bannerToast != null && finishedPlaceBanner == null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp, start = 18.dp, end = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ChocolateDark.copy(alpha = 0.95f),
                    border = BorderStroke(1.5.dp, GoldCoin),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = bannerToast.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = StrawberryFrost,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            // Multi-Winner Celebration Banner ("PLAYER X WON!")
            AnimatedVisibility(
                visible = finishedPlaceBanner != null && state.phase != TurnPhase.GAME_OVER,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 58.dp, start = 16.dp, end = 16.dp)
            ) {
                finishedPlaceBanner?.let { banner ->
                    val seatColor = seatAccentColor(banner.seat)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ArcadeSurface,
                        border = BorderStroke(2.dp, GoldCoin),
                        shadowElevation = 10.dp,
                        modifier = Modifier.testTag("finished_place_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = "PLAYER ${banner.seat.defaultName.uppercase()} WON!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = seatColor
                                )
                                Text(
                                    text = "${banner.playerName} locked in #${banner.rank} Place — match continues!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                            IconButton(
                                onClick = onDismissFinishedPlaceBanner,
                                modifier = Modifier.testTag("dismiss_finished_banner_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss celebration", tint = ChocolateDark, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Interactive Stepped Event Sequencer Overlay (Chaos & Special Modes)
            if (sequencedEvent != null && !isPaused) {
                EventSequencerOverlayCard(
                    event = sequencedEvent,
                    isHumanTurn = !state.currentPlayer.isAI,
                    currentPlayerName = state.currentPlayer.name,
                    onConfirmChaos = onConfirmChaosEvent,
                    onSkipAnimation = onSkipEventAnimation,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 18.dp)
                )
            }

            // First-Time Mode Tutorial Overlay
            if (shouldShowFirstTimeTutorial && !isPaused) {
                ModeTutorialDialog(
                    mode = state.mode,
                    onDismiss = {
                        tutorialDismissedForSession = true
                        onMarkModeTutorialSeen(state.mode)
                    }
                )
            }

            // Help, Rules & Adaptive Dice Modal
            if (showHelpRulesDialog) {
                HelpAndAdaptiveDiceDialog(
                    state = state,
                    onDismiss = { showHelpRulesDialog = false }
                )
            }

            // Event Log Modal
            if (showEventLogDialog) {
                EventLogModalDialog(
                    state = state,
                    onDismiss = { showEventLogDialog = false }
                )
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

            // Pause Dialog
            if (isPaused) {
                Dialog(onDismissRequest = { onTogglePause(false) }) {
                    ArcadeCard(borderColor = ElectricBlue, containerColor = ArcadeSurface) {
                        Text(
                            text = "Match Paused",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${state.mode.displayName} • ${state.players.size}P • Turn ${state.turnNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        NeonGradientButton(
                            text = "RESUME MATCH",
                            icon = Icons.Filled.PlayArrow,
                            colors = listOf(LimeGreen, ElectricBlue),
                            onClick = { onTogglePause(false) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonGradientButton(
                            text = "GAME SETTINGS",
                            icon = Icons.Filled.Settings,
                            colors = listOf(ElectricBlue, NeonPurple),
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pause_settings_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonGradientButton(
                            text = "RESTART MATCH",
                            icon = Icons.Filled.Refresh,
                            colors = listOf(ArcadeOrange, NeonPink),
                            onClick = onRestartMatch,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonGradientButton(
                            text = "RETURN TO MENU",
                            icon = Icons.Filled.Home,
                            colors = listOf(ChocolateMilk, ChocolateDark),
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Endgame Podium & Defeat Dialog
            if (state.phase == TurnPhase.GAME_OVER) {
                com.example.ui.components.VictoryFireworksOverlay(
                    style = preferences.cosmetics.victoryEffect,
                    animationIntensity = preferences.animationIntensity
                )
                EndgameResultsDialog(
                    state = state,
                    elapsedSeconds = elapsedSeconds,
                    rewardSummary = rewardSummary,
                    onRestartMatch = onRestartMatch,
                    onExitToMenu = onExitToMenu
                )
            }
        }
    }
}

@Composable
private fun CornerDiceClusterRow(
    state: GameState,
    isTopRow: Boolean,
    preferences: UserPreferences,
    isDiceRolling: Boolean,
    canHumanRoll: Boolean,
    rollingTarget: DiceRollResult?,
    rollNonce: Int,
    landNonce: Int,
    lastRollBySeat: Map<SeatColor, DiceRollResult>,
    onRoll: () -> Unit
) {
    val seatOrder = cornerRowSeatOrder(state.players.size, isTopRow)
    val rowPlayers = seatOrder.mapNotNull { seat -> state.players.firstOrNull { it.seat == seat } }
    if (rowPlayers.isEmpty()) return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.players.size == 2 && isTopRow) {
            Spacer(Modifier.weight(1f))
        }
        rowPlayers.forEach { player ->
            val isActive = state.phase != TurnPhase.GAME_OVER &&
                player.seat == state.currentPlayer.seat
            val lastSeatRoll = if (isActive && state.lastRoll != null) {
                state.lastRoll
            } else {
                lastRollBySeat[player.seat]
            }
            val podStatusTag = cornerStatusBadge(state, player)

            PlayerCornerDicePod(
                player = player,
                isActiveSeat = isActive,
                canInteract = isActive && canHumanRoll,
                die1 = lastSeatRoll?.die1 ?: 6,
                die2 = lastSeatRoll?.die2,
                isRollingThisSeat = isActive && isDiceRolling,
                diceStyle = preferences.cosmetics.diceStyle,
                rollingTarget = if (isActive) rollingTarget else null,
                rollNonce = rollNonce,
                landNonce = landNonce,
                hapticsEnabled = preferences.hapticsEnabled,
                animationIntensity = preferences.animationIntensity,
                lastRollForSeat = lastSeatRoll,
                gameMode = state.mode,
                totalTokensPerPlayer = state.boardSpec.tokensPerPlayer,
                isTreasuryOrKing = podStatusTag,
                onRollClick = onRoll,
                modifier = if (state.players.size == 2) Modifier.weight(1f) else Modifier.weight(1f)
            )
        }
        if (state.players.size == 2 && !isTopRow) {
            Spacer(Modifier.weight(1f))
        }
    }
}

private fun cornerRowSeatOrder(playerCount: Int, isTopRow: Boolean): List<SeatColor> = when (playerCount) {
    2 -> if (isTopRow) listOf(SeatColor.GREEN) else listOf(SeatColor.PINK)
    3 -> if (isTopRow) listOf(SeatColor.PINK, SeatColor.BLUE) else listOf(SeatColor.GREEN)
    4 -> if (isTopRow) listOf(SeatColor.BLUE, SeatColor.GREEN) else listOf(SeatColor.PINK, SeatColor.ORANGE)
    5 -> if (isTopRow) listOf(SeatColor.BLUE, SeatColor.GREEN, SeatColor.ORANGE) else listOf(SeatColor.PINK, SeatColor.PURPLE)
    else -> if (isTopRow) listOf(SeatColor.BLUE, SeatColor.GREEN, SeatColor.ORANGE) else listOf(SeatColor.PINK, SeatColor.YELLOW, SeatColor.PURPLE)
}

private fun cornerStatusBadge(state: GameState, player: PlayerState): String? {
    return when {
        state.mode == GameMode.TREASURE_HUNT -> "${player.coins} Coins"
        state.mode == GameMode.KING_OF_THE_BOARD -> "${state.specialState.scoreFor(player.seat)} Pts"
        (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
            state.rulesConfig.chaosLab.isEliminationEnabled -> "♥${player.livesRemaining} • ${player.tokensFinished}/${state.boardSpec.tokensPerPlayer}"
        state.mode == GameMode.TEAM_BATTLE -> "Team ${if (player.teamId == 0) "A" else "B"} • ${player.tokensFinished}/${state.boardSpec.tokensPerPlayer}"
        state.mode == GameMode.ELEMENTAL_WAR -> {
            val el = state.specialState.elementFor(player.seat)
            if (el != null) "${el.element.title.take(5)} ⚡${el.charges}" else null
        }
        player.heldAbility != null -> player.heldAbility.shortBadge
        else -> null
    }
}

@Composable
private fun TurnActionStrip(
    state: GameState,
    accent: Color,
    isDiceRolling: Boolean,
    isAnimatingBoard: Boolean,
    canHumanRoll: Boolean,
    onTokenTap: (SeatColor, Int, LegalMove?) -> Unit,
    onOpenChaosAbility: () -> Unit,
    onOpenSpecialAbility: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenEventLog: () -> Unit
) {
    val current = state.currentPlayer
    val canActivatePreRoll = canHumanRoll && state.phase == TurnPhase.WAITING_FOR_ROLL
    val readyChaosAbility = if (canActivatePreRoll && current.abilityCooldownTurns == 0) current.heldAbility else null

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

    val adaptiveSixPct = if (GameEngine.isEligibleForAdaptiveStart(current, state)) {
        (GameEngine.adaptiveSixProbability(current.failedStartRolls) * 100f).roundToInt()
    } else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ArcadeSurface,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = when {
                        isAnimatingBoard -> "${current.name} hopping..."
                        isDiceRolling -> "${current.name} rolling dice..."
                        else -> state.statusMessage
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (adaptiveSixPct != null && state.mode != GameMode.SPEED) {
                    ArcadePillBadge(
                        text = "6-Odds $adaptiveSixPct%",
                        color = GoldCoin,
                        modifier = Modifier.testTag("adaptive_dice_badge")
                    )
                }
            }

            when {
                state.phase == TurnPhase.CHOOSING_MOVE && !current.isAI && !isAnimatingBoard -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val seenPrimaryTags = mutableSetOf<Int>()
                        state.legalMoves.forEachIndexed { idx, move ->
                            val tag = if (seenPrimaryTags.add(move.tokenId)) {
                                "quick_move_token_${move.tokenId}"
                            } else {
                                "quick_move_alt_${idx}_token_${move.tokenId}"
                            }
                            val chipLabel = move.moveLabel ?: ("Token #${move.tokenId + 1}" + if (move.willCapture) " !" else "")
                            Surface(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onTokenTap(move.tokenOwner, move.tokenId, move) }
                                    .testTag(tag),
                                color = seatAccentColor(move.tokenOwner).copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, seatAccentColor(move.tokenOwner))
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(chipLabel, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                state.phase == TurnPhase.DISTRIBUTING_LUCKY_SEVEN && !current.isAI && !isAnimatingBoard -> {
                    Text(
                        text = "Lucky 7: ${state.luckySevenRemaining} steps left — tap your token!",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldCoin,
                        fontWeight = FontWeight.Bold
                    )
                }
                readyChaosAbility != null || specialSkillLabel != null -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (readyChaosAbility != null) {
                            Surface(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenChaosAbility)
                                    .testTag("use_chaos_ability_button"),
                                color = NeonPink.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, NeonPink)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = NeonPink, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Use ${readyChaosAbility.shortBadge}", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (specialSkillLabel != null) {
                            Surface(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenSpecialAbility)
                                    .testTag("use_special_ability_button"),
                                color = ElectricBlue.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, ElectricBlue)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Use $specialSkillLabel", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (canHumanRoll) "Tap ${current.name}'s glowing dice corner to roll!" else "Active turn: ${current.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenEventLog),
                                color = ArcadeSurfaceElevated,
                                border = BorderStroke(1.dp, ArcadeCardBorder.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Events (${state.eventHistory.size})", style = MaterialTheme.typography.labelSmall, color = ChocolateDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenHelp),
                                color = ArcadeSurfaceElevated,
                                border = BorderStroke(1.dp, ArcadeCardBorder.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Rules", style = MaterialTheme.typography.labelSmall, color = ChocolateDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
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
    onOpenEventLog: () -> Unit,
    onOpenHelp: () -> Unit,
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
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    ArcadePillBadge(
                        text = "T${state.turnNumber} • ${formatClock(elapsedSeconds)}",
                        color = ElectricBlue
                    )
                }

                val subtitle = when (state.mode) {
                    GameMode.TREASURE_HUNT -> "Goal: ${state.rulesConfig.treasureTargetCoins} Coins" to GoldCoin
                    GameMode.CHAOS, GameMode.ABSOLUTE_MADNESS -> {
                        val freq = if (state.mode == GameMode.CHAOS) state.rulesConfig.chaosLab.eventFrequencyTurns.coerceAtLeast(1)
                        else state.rulesConfig.chaosLab.eventFrequencyTurns.coerceIn(1, 2)
                        val nextIn = (freq - state.turnCountSinceChaos).coerceAtLeast(1)
                        "Event in ${nextIn}t • Hazards: ${state.meteors.size}" to NeonPink
                    }
                    GameMode.KING_OF_THE_BOARD -> {
                        val crownIdx = state.specialState.controlZones.firstOrNull { it.isCrown }?.trackIndex ?: 10
                        "Goal: ${state.specialState.targetTerritoryScore} Pts • Crown #$crownIdx" to GoldCoin
                    }
                    GameMode.DREAM_LOGIC -> {
                        val rule = state.specialState.activeDreamRule
                        "${rule.title} (${state.specialState.dreamCyclesRemaining}t): ${rule.shortRule}" to NeonPurple
                    }
                    GameMode.COSMIC_CHAOS -> {
                        val txt = when {
                            state.specialState.cosmicTimeRiftTurns > 0 -> "Time Rift (${state.specialState.cosmicTimeRiftTurns}t)"
                            state.specialState.cosmicSolarSurgeTurns > 0 -> "Solar Surge +2 (${state.specialState.cosmicSolarSurgeTurns}t)"
                            else -> "Twin Wormholes active"
                        }
                        txt to ElectricBlue
                    }
                    GameMode.GLITCH_WORLD -> {
                        val warn = state.specialState.activeWarning
                            ?: "Voids: ${state.specialState.specialTiles.count { it.kind.isHazard }}"
                        warn to if (state.specialState.activeWarning != null) CrimsonAlert else LimeGreen
                    }
                    GameMode.HAUNTED_LUDO -> "Spirit Gates & Holy Ground active" to NeonPurple
                    GameMode.LUDO_RUSH -> {
                        val sd = if (state.specialState.suddenDeathActive) "SUDDEN DEATH +1 • " else ""
                        "${sd}Rush Clock: ${rushSecondsRemaining ?: state.rulesConfig.rushTurnSeconds}s" to
                            if ((rushSecondsRemaining ?: 10) <= 3) CrimsonAlert else ArcadeOrange
                    }
                    else -> "${state.players.size} Players • Offline Arena" to TextSecondary
                }
                Text(
                    text = subtitle.first,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitle.second,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HeaderIconButton(
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    contentDescription = "Event Log",
                    tag = "event_log_button",
                    onClick = onOpenEventLog
                )
                HeaderIconButton(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = "Mode Rules & Dice Info",
                    tag = "help_rules_button",
                    onClick = onOpenHelp
                )
                if (supportsUndo) {
                    HeaderIconButton(
                        icon = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo Move",
                        tag = "game_undo_button",
                        onClick = onUndo
                    )
                }
                HeaderIconButton(
                    icon = Icons.Filled.Pause,
                    contentDescription = "Pause Game",
                    tag = "game_pause_button",
                    onClick = onPause
                )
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
                trackColor = ArcadeSurfaceElevated
            )
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = CircleShape,
        color = ArcadeSurfaceElevated,
        border = BorderStroke(1.2.dp, ArcadeCardBorder.copy(alpha = 0.65f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = ChocolateDark, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EventSequencerOverlayCard(
    event: SequencedEventUiState,
    isHumanTurn: Boolean,
    currentPlayerName: String,
    onConfirmChaos: () -> Unit,
    onSkipAnimation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (event.stage) {
        EventSequenceStage.ANNOUNCING -> NeonPink
        EventSequenceStage.HIGHLIGHTING -> ElectricBlue
        EventSequenceStage.EXPLAINING -> ArcadeOrange
        EventSequenceStage.BOARD_SETTLE -> LimeGreen
    }
    ArcadeCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_sequencer_overlay"),
        borderColor = accent,
        containerColor = ArcadeSurface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                ArcadePillBadge(text = event.badge, color = accent)
                ArcadePillBadge(
                    text = when (event.stage) {
                        EventSequenceStage.ANNOUNCING -> "1/4 Announce"
                        EventSequenceStage.HIGHLIGHTING -> "2/4 Target"
                        EventSequenceStage.EXPLAINING -> "3/4 Rules"
                        EventSequenceStage.BOARD_SETTLE -> "4/4 Applied"
                    },
                    color = ChocolateDark
                )
            }
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSkipAnimation)
                    .testTag("skip_event_animation_button"),
                color = ArcadeSurfaceElevated,
                border = BorderStroke(1.dp, ChocolateDark),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = null, tint = ChocolateDark, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Skip Animation", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ChocolateDark)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(event.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(event.affectedSummary, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(event.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

        if (event.isPendingChaosConfirmation) {
            Spacer(Modifier.height(10.dp))
            if (isHumanTurn) {
                if (event.stage == EventSequenceStage.EXPLAINING) {
                    NeonGradientButton(
                        text = "ACTIVATE EVENT",
                        colors = listOf(NeonPink, NeonPurple),
                        onClick = onConfirmChaos,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_chaos_event_button")
                    )
                } else {
                    Text(
                        text = "Highlighting event impact — tap Skip Animation to jump right in!",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            } else {
                Text(
                    text = "$currentPlayerName is activating event...",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ModeTutorialDialog(
    mode: GameMode,
    onDismiss: () -> Unit
) {
    val guide = mode.guideSpec
    Dialog(onDismissRequest = onDismiss) {
        ArcadeCard(
            borderColor = NeonPink,
            containerColor = ArcadeSurface,
            modifier = Modifier.testTag("mode_tutorial_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonPink, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("First Time in ${mode.displayName}", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                        ArcadePillBadge(text = "Quick Tutorial • Chaos: ${guide.chaosLevel}", color = NeonPink)
                    }
                }
                Text(guide.objective, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                guide.uniqueRules.forEach { bullet ->
                    Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Example Play", style = MaterialTheme.typography.labelLarge, color = ChocolateDark, fontWeight = FontWeight.Bold)
                        Text(guide.concreteExample, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
                NeonGradientButton(
                    text = "GOT IT, PLAY!",
                    colors = listOf(NeonPink, ArcadeOrange),
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dismiss_tutorial_button")
                )
            }
        }
    }
}

@Composable
private fun HelpAndAdaptiveDiceDialog(
    state: GameState,
    onDismiss: () -> Unit
) {
    val guide = state.mode.guideSpec
    Dialog(onDismissRequest = onDismiss) {
        ArcadeCard(
            borderColor = ElectricBlue,
            containerColor = ArcadeSurface,
            modifier = Modifier.testTag("help_rules_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${state.mode.displayName} Guide & Dice Fairness", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(guide.objective, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                guide.uniqueRules.forEach { bullet ->
                    Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text("Events: ${guide.specialEvents}", style = MaterialTheme.typography.bodySmall, color = ChocolateMilk)
                Text("Abilities: ${guide.tokenAbilities}", style = MaterialTheme.typography.bodySmall, color = ChocolateMilk)
                Text("Victory: ${guide.victoryAndElimination}", style = MaterialTheme.typography.bodySmall, color = ChocolateMilk)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, GoldCoin)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Casino, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Adaptive Starting Dice Fairness", style = MaterialTheme.typography.labelLarge, color = ChocolateDark, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "When all tokens are in base, rolling a 6 starts at 30% and grows +8% per miss up to 70%. As soon as 1 token enters the board, dice return to uniform 1/6 (16.7%)!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        state.players.filter { !it.isEliminated }.forEach { player ->
                            val eligible = GameEngine.isEligibleForAdaptiveStart(player, state)
                            val pct = if (eligible) {
                                (GameEngine.adaptiveSixProbability(player.failedStartRolls) * 100f).roundToInt()
                            } else 17
                            Text(
                                text = "${player.name}: ${if (eligible) "$pct% Six Boost (${player.failedStartRolls} misses)" else "Uniform 1/6 Active"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = seatAccentColor(player.seat),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                NeonGradientButton(
                    text = "BACK TO GAME",
                    colors = listOf(ElectricBlue, NeonPurple),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EventLogModalDialog(
    state: GameState,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ArcadeCard(
            borderColor = NeonPurple,
            containerColor = ArcadeSurface,
            modifier = Modifier.testTag("event_log_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Match Event Log", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                if (state.eventHistory.isEmpty()) {
                    Text(
                        text = "No Chaos or Special Events have triggered yet in this match.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    state.eventHistory.asReversed().forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ArcadeSurfaceElevated,
                            border = BorderStroke(1.dp, if (entry.isHazard) CrimsonAlert.copy(alpha = 0.6f) else ElectricBlue.copy(alpha = 0.5f))
                        ) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(entry.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    ArcadePillBadge(text = "T${entry.turnNumber}", color = if (entry.isHazard) CrimsonAlert else ElectricBlue)
                                }
                                if (entry.affectedPlayerName != null) {
                                    Text("Affected: ${entry.affectedPlayerName}", style = MaterialTheme.typography.labelSmall, color = ChocolateMilk)
                                }
                                Text(entry.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
                NeonGradientButton(
                    text = "CLOSE LOG",
                    colors = listOf(NeonPurple, ElectricBlue),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EndgameResultsDialog(
    state: GameState,
    elapsedSeconds: Int,
    rewardSummary: MatchRewardSummary?,
    onRestartMatch: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val winner = state.winnerSeat?.let { state.playerFor(it) } ?: state.currentPlayer
    val winAccent = seatAccentColor(winner.seat)
    val humanLostLast = state.lastPlaceSeat?.let { state.playerFor(it).type == PlayerType.HUMAN } == true ||
        (state.winnerTeamId != null && state.players.any { it.type == PlayerType.HUMAN && it.teamId != state.winnerTeamId })

    val sortedStandings = remember(state) {
        state.players.sortedWith(compareBy<PlayerState> { it.finishRank ?: Int.MAX_VALUE }.thenBy { it.seat.seatNumber })
    }

    Dialog(onDismissRequest = {}) {
        ArcadeCard(borderColor = if (humanLostLast) CrimsonAlert else GoldCoin, containerColor = ArcadeSurface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Match Complete",
                        tint = if (humanLostLast) CrimsonAlert else GoldCoin,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (humanLostLast) "YOU LOST, BUDDY." else "VICTORY!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (humanLostLast) CrimsonAlert else GoldCoin,
                            modifier = Modifier.testTag(if (humanLostLast) "human_lost_headline" else "victory_headline")
                        )
                        Text(
                            text = if (humanLostLast) {
                                "Fraole says: Try next time. Maybe practice rolling a six first."
                            } else {
                                state.statusMessage
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (humanLostLast) TextPrimary else winAccent,
                            fontWeight = if (humanLostLast) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.testTag(if (humanLostLast) "fraole_roast_message" else "victory_status_subline")
                        )
                    }
                }

                // Podium Standings
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.2.dp, ArcadeCardBorder.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("endgame_podium_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Podium Standings", style = MaterialTheme.typography.labelLarge, color = ChocolateDark, fontWeight = FontWeight.Bold)
                        sortedStandings.forEachIndexed { idx, p ->
                            val rankNum = p.finishRank ?: (idx + 1)
                            val rankLabel = when {
                                rankNum == 1 -> "1st"
                                rankNum == 2 -> "2nd"
                                rankNum == 3 -> "3rd"
                                rankNum == state.players.size -> "Last (#$rankNum)"
                                else -> "#$rankNum"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(seatAccentColor(p.seat))
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "$rankLabel • ${p.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = if (rankNum == 1 || p.type == PlayerType.HUMAN) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                Text(
                                    text = "${p.tokensFinished}/${state.boardSpec.tokensPerPlayer} Home • ${p.capturesMade} Cap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, ArcadeCardBorder.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Winner: ${winner.name} • Turns: ${state.turnNumber} • Time: ${formatClock(elapsedSeconds)}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        if (state.mode == GameMode.KING_OF_THE_BOARD) {
                            Text(
                                text = "Winning Territory Score: ${state.specialState.scoreFor(winner.seat)} Pts",
                                color = GoldCoin,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (rewardSummary != null) {
                            Text(
                                text = "+${rewardSummary.xpEarned} XP Earned (Level ${rewardSummary.newLevel})",
                                color = ElectricBlue,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (rewardSummary.newlyUnlockedAchievements.isNotEmpty()) {
                                Text(
                                    text = "Unlocked: ${rewardSummary.newlyUnlockedAchievements.joinToString { it.title }}",
                                    color = LimeGreen,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                NeonGradientButton(
                    text = "PLAY AGAIN",
                    icon = Icons.Filled.Refresh,
                    colors = listOf(NeonPink, ArcadeOrange),
                    onClick = onRestartMatch,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    Text("CANCEL", color = ChocolateDark)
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
                    Text("CANCEL", color = ChocolateDark)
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

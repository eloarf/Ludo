package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffect
import com.example.audio.SoundManager
import com.example.data.preferences.AnimationIntensity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.GameRepository
import com.example.data.repository.MatchRewardSummary
import com.example.game.ai.AIFactory
import com.example.game.engine.EngineEffect
import com.example.game.engine.GameEngine
import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import com.example.game.engine.TurnPhase
import com.example.game.model.ChaosAbilityType
import com.example.game.model.DiceRollResult
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.rendering.TokenHopVisualState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

enum class EventSequenceStage {
    ANNOUNCING,
    HIGHLIGHTING,
    EXPLAINING,
    BOARD_SETTLE
}

data class SequencedEventUiState(
    val title: String,
    val badge: String,
    val description: String,
    val affectedSummary: String,
    val stage: EventSequenceStage,
    val highlightedTrackIndex: Int? = null,
    val isPendingChaosConfirmation: Boolean = false
)

data class FinishedPlaceBanner(
    val seat: SeatColor,
    val playerName: String,
    val rank: Int
)

class GameViewModel(
    private val engine: GameEngine,
    private val gameRepository: GameRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val soundManager: SoundManager
) : ViewModel() {

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    private val _isDiceRolling = MutableStateFlow(false)
    val isDiceRolling: StateFlow<Boolean> = _isDiceRolling.asStateFlow()

    private val _rollingTarget = MutableStateFlow<DiceRollResult?>(null)
    val rollingTarget: StateFlow<DiceRollResult?> = _rollingTarget.asStateFlow()

    private val _diceRollNonce = MutableStateFlow(0)
    val diceRollNonce: StateFlow<Int> = _diceRollNonce.asStateFlow()

    private val _diceLandNonce = MutableStateFlow(0)
    val diceLandNonce: StateFlow<Int> = _diceLandNonce.asStateFlow()

    private val _hopVisualState = MutableStateFlow<TokenHopVisualState?>(null)
    val hopVisualState: StateFlow<TokenHopVisualState?> = _hopVisualState.asStateFlow()

    private val _isAnimatingBoard = MutableStateFlow(false)
    val isAnimatingBoard: StateFlow<Boolean> = _isAnimatingBoard.asStateFlow()

    private val _highlightedTrackIndex = MutableStateFlow<Int?>(null)
    val highlightedTrackIndex: StateFlow<Int?> = _highlightedTrackIndex.asStateFlow()

    private val _sequencedEvent = MutableStateFlow<SequencedEventUiState?>(null)
    val sequencedEvent: StateFlow<SequencedEventUiState?> = _sequencedEvent.asStateFlow()

    private val _finishedPlaceBanner = MutableStateFlow<FinishedPlaceBanner?>(null)
    val finishedPlaceBanner: StateFlow<FinishedPlaceBanner?> = _finishedPlaceBanner.asStateFlow()

    private val _bannerToast = MutableStateFlow<String?>(null)
    val bannerToast: StateFlow<String?> = _bannerToast.asStateFlow()

    private val _rewardSummary = MutableStateFlow<MatchRewardSummary?>(null)
    val rewardSummary: StateFlow<MatchRewardSummary?> = _rewardSummary.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _rushSecondsRemaining = MutableStateFlow<Int?>(null)
    val rushSecondsRemaining: StateFlow<Int?> = _rushSecondsRemaining.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private var aiJob: Job? = null
    private var rollJob: Job? = null
    private var hopJob: Job? = null
    private var eventJob: Job? = null
    private var timerJob: Job? = null
    private var rushTurnJob: Job? = null
    private var pendingPostHopCommit: Pair<GameState, List<EngineEffect>>? = null
    private var lastMatchSetup: Triple<GameMode, List<PlayerConfig>, RulesConfig>? = null

    fun hasResumableInMemoryMatch(): Boolean {
        val current = _gameState.value ?: return false
        return current.phase != TurnPhase.GAME_OVER
    }

    fun startNewMatch(
        mode: GameMode,
        playerConfigs: List<PlayerConfig>,
        rulesConfig: RulesConfig
    ) {
        cancelTransientJobs(commitPendingHop = false)
        _rewardSummary.value = null
        _finishedPlaceBanner.value = null
        _sequencedEvent.value = null
        _highlightedTrackIndex.value = null
        _bannerToast.value = null
        _isPaused.value = false
        _elapsedSeconds.value = 0
        lastMatchSetup = Triple(mode, playerConfigs, rulesConfig)

        val initialState = engine.createNewMatch(mode, playerConfigs, rulesConfig)
        _gameState.value = initialState
        persistState(initialState)
        startMatchTimer()
        resetRushClockForState(initialState)
        scheduleAiIfNeeded(initialState)
    }

    /**
     * Resumes the exact active match from memory if still unfinished, or restores
     * from persisted DataStore JSON cleanly without resetting turn/tokens/timer.
     */
    fun resumeActiveOrSavedMatch(): Boolean {
        val active = _gameState.value
        if (active != null && active.phase != TurnPhase.GAME_OVER) {
            _isPaused.value = false
            startMatchTimer()
            resetRushClockForState(active)
            if (active.phase == TurnPhase.PENDING_CHAOS_EVENT && _sequencedEvent.value == null) {
                startChaosEventSequence(active)
            } else {
                scheduleAiIfNeeded(active)
            }
            return true
        }
        return restoreSavedMatch()
    }

    fun restoreSavedMatch(): Boolean {
        cancelTransientJobs(commitPendingHop = false)
        _rewardSummary.value = null
        _finishedPlaceBanner.value = null
        _sequencedEvent.value = null
        _highlightedTrackIndex.value = null
        _isPaused.value = false
        val savedJson = preferences.value.savedMatchJson ?: return false
        val restored = gameRepository.deserializeMatch(savedJson) ?: return false
        if (restored.phase == TurnPhase.GAME_OVER) return false
        applyRestoredState(restored)
        return true
    }

    suspend fun restoreSavedMatchAsync(): Boolean {
        val active = _gameState.value
        if (active != null && active.phase != TurnPhase.GAME_OVER) {
            _isPaused.value = false
            startMatchTimer()
            resetRushClockForState(active)
            scheduleAiIfNeeded(active)
            return true
        }
        val json = prefsRepository.preferencesFlow.first().savedMatchJson ?: return false
        val restored = gameRepository.deserializeMatch(json) ?: return false
        if (restored.phase == TurnPhase.GAME_OVER) return false
        cancelTransientJobs(commitPendingHop = false)
        _rewardSummary.value = null
        _finishedPlaceBanner.value = null
        _sequencedEvent.value = null
        _highlightedTrackIndex.value = null
        _isPaused.value = false
        applyRestoredState(restored)
        return true
    }

    private fun applyRestoredState(restored: GameState) {
        _gameState.value = restored
        _elapsedSeconds.value = restored.elapsedSeconds.coerceAtLeast(0)
        lastMatchSetup = Triple(
            restored.mode,
            restored.players.map { PlayerConfig(it.seat, it.name, it.type, it.aiDifficulty, it.teamId) },
            restored.rulesConfig
        )
        startMatchTimer()
        resetRushClockForState(restored)
        if (restored.phase == TurnPhase.PENDING_CHAOS_EVENT) {
            startChaosEventSequence(restored)
        } else {
            scheduleAiIfNeeded(restored)
        }
    }

    fun restartMatch() {
        val setup = lastMatchSetup
        if (setup != null) {
            startNewMatch(setup.first, setup.second, setup.third)
        } else {
            val current = _gameState.value ?: return
            val configs = current.players.map {
                PlayerConfig(it.seat, it.name, it.type, it.aiDifficulty, it.teamId)
            }
            startNewMatch(current.mode, configs, current.rulesConfig)
        }
    }

    fun saveProgressSnapshotNow() {
        val current = pendingPostHopCommit?.first ?: _gameState.value ?: return
        if (current.phase == TurnPhase.GAME_OVER) return
        persistState(current)
    }

    fun clearActiveMatch() {
        cancelTransientJobs(commitPendingHop = false)
        _gameState.value = null
        _finishedPlaceBanner.value = null
        _sequencedEvent.value = null
        _highlightedTrackIndex.value = null
        _rewardSummary.value = null
        _bannerToast.value = null
        _isPaused.value = false
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
        if (paused) {
            commitPendingHopImmediately()
            aiJob?.cancel()
            rollJob?.cancel()
            eventJob?.cancel()
            _isDiceRolling.value = false
            _rollingTarget.value = null
            saveProgressSnapshotNow()
        } else {
            _gameState.value?.let { current ->
                startMatchTimer()
                startRushClockIfNeeded(current)
                if (current.phase == TurnPhase.PENDING_CHAOS_EVENT && _sequencedEvent.value == null) {
                    startChaosEventSequence(current)
                } else if (_sequencedEvent.value == null) {
                    scheduleAiIfNeeded(current)
                }
            }
        }
    }

    fun onHumanRollDice() {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value || _isAnimatingBoard.value || _sequencedEvent.value != null) return
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || state.currentPlayer.isAI || !state.currentPlayer.isMatchActive) return

        val fastEnough = checkRushFastBonus(state)
        val updated = engine.recordRushActionSpeed(state, fastEnough)
        if (updated != state) _gameState.value = updated

        rollJob?.cancel()
        rollJob = viewModelScope.launch {
            performAuthoritativeDiceRoll(updated)
        }
    }

    fun onHumanTokenTap(owner: SeatColor, tokenId: Int, exactMove: LegalMove? = null) {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value || _isAnimatingBoard.value || _sequencedEvent.value != null) return
        if (state.currentPlayer.isAI) return

        when (state.phase) {
            TurnPhase.CHOOSING_MOVE -> {
                val fastEnough = checkRushFastBonus(state)
                val updated = engine.recordRushActionSpeed(state, fastEnough)
                applyMove(updated, owner, tokenId, exactMove)
            }
            TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
                if (owner == state.currentPlayer.seat) {
                    applyLuckySevenStep(state, tokenId)
                }
            }
            else -> Unit
        }
    }

    fun onHumanUseAbility(
        targetTokenId: Int? = null,
        targetOpponentSeat: SeatColor? = null,
        targetOpponentTokenId: Int? = null
    ) {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value || _isAnimatingBoard.value || _sequencedEvent.value != null || state.currentPlayer.isAI) return
        val result = engine.useAbility(state, targetTokenId, targetOpponentSeat, targetOpponentTokenId)
        if (result.state != state) {
            animateAndHandleEngineResult(state, result.state, result.effects, isWarpHint = true)
        }
    }

    fun onHumanUseSpecialAbility(targetTokenId: Int? = null) {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value || _isAnimatingBoard.value || _sequencedEvent.value != null || state.currentPlayer.isAI) return
        val result = engine.useSpecialModeAbility(state, targetTokenId)
        if (result.state != state) {
            animateAndHandleEngineResult(state, result.state, result.effects, isWarpHint = false)
        }
    }

    fun onConfirmChaosEvent() {
        val state = _gameState.value ?: return
        if (state.phase != TurnPhase.PENDING_CHAOS_EVENT) return
        eventJob?.cancel()
        applyConfirmedChaosEvent(state, skipSettleDelay = false)
    }

    fun onSkipEventAnimation() {
        val state = _gameState.value ?: return
        eventJob?.cancel()
        if (state.phase == TurnPhase.PENDING_CHAOS_EVENT) {
            applyConfirmedChaosEvent(state, skipSettleDelay = true)
        } else {
            _sequencedEvent.value = null
            _highlightedTrackIndex.value = null
            scheduleAiIfNeeded(state)
        }
    }

    private fun applyConfirmedChaosEvent(state: GameState, skipSettleDelay: Boolean) {
        val prevEventTarget = state.pendingChaosEvent?.targetTrackIndex
        val result = engine.confirmChaosEvent(state)
        val after = result.state
        val effects = result.effects

        if (skipSettleDelay || preferences.value.animationIntensity == AnimationIntensity.MINIMAL) {
            _sequencedEvent.value = null
            _highlightedTrackIndex.value = null
            handleEngineResult(after, effects)
            return
        }

        // Apply consequences now, then briefly show the updated board before resuming turns!
        _gameState.value = after
        dispatchEffects(effects)
        persistState(after)
        resetRushClockForState(after)

        if (after.phase == TurnPhase.GAME_OVER) {
            _sequencedEvent.value = null
            _highlightedTrackIndex.value = null
            handleGameOver(after)
            return
        }

        val currentCard = _sequencedEvent.value
        _highlightedTrackIndex.value = prevEventTarget
        _sequencedEvent.value = (currentCard ?: SequencedEventUiState(
            title = state.pendingChaosEvent?.title ?: "Chaos Event",
            badge = state.pendingChaosEvent?.type?.badge ?: "CHAOS",
            description = state.pendingChaosEvent?.description ?: after.statusMessage,
            affectedSummary = after.statusMessage,
            stage = EventSequenceStage.BOARD_SETTLE,
            highlightedTrackIndex = prevEventTarget,
            isPendingChaosConfirmation = false
        )).copy(
            stage = EventSequenceStage.BOARD_SETTLE,
            affectedSummary = after.statusMessage,
            isPendingChaosConfirmation = false
        )

        eventJob = viewModelScope.launch {
            val mult = preferences.value.animationIntensity.speedMultiplier
            delay((850L * mult).toLong().coerceAtLeast(120L))
            _sequencedEvent.value = null
            _highlightedTrackIndex.value = null
            scheduleAiIfNeeded(after)
        }
    }

    fun onUndoMove() {
        val state = _gameState.value ?: return
        if (_isDiceRolling.value || _isAnimatingBoard.value || _sequencedEvent.value != null) return
        val result = engine.undoLastMove(state)
        if (result.state != state) {
            soundManager.play(SoundEffect.BUTTON_TAP)
            _gameState.value = result.state
            persistState(result.state)
        }
    }

    fun dismissFinishedPlaceBanner() {
        _finishedPlaceBanner.value = null
    }

    private suspend fun performAuthoritativeDiceRoll(state: GameState) {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || !state.currentPlayer.isMatchActive) return
        val authoritativeResult = engine.rollDice(state)
        val targetRoll = authoritativeResult.state.lastRoll

        _rollingTarget.value = targetRoll
        _diceRollNonce.value += 1
        _isDiceRolling.value = true

        soundManager.play(SoundEffect.DICE_SHAKE)

        val totalMs = when (preferences.value.animationIntensity) {
            AnimationIntensity.FULL -> 840L
            AnimationIntensity.REDUCED -> 430L
            AnimationIntensity.MINIMAL -> 80L
        }

        if (totalMs > 120L) {
            val tickDelays = listOf(0.14f, 0.16f, 0.20f, 0.24f, 0.26f)
            tickDelays.forEachIndexed { idx, frac ->
                delay((totalMs * frac).toLong())
                if (!_isPaused.value && idx < 4) {
                    soundManager.playDiceTick(idx)
                }
            }
        } else {
            delay(totalMs)
        }

        _isDiceRolling.value = false
        _rollingTarget.value = null
        _diceLandNonce.value += 1

        soundManager.play(SoundEffect.DICE_LAND)
        if (targetRoll != null && (targetRoll.hasSix || targetRoll.isDoubleDice)) {
            soundManager.play(SoundEffect.DICE_SIX)
        }

        handleEngineResult(authoritativeResult.state, authoritativeResult.effects)
    }

    private fun applyMove(state: GameState, owner: SeatColor, tokenId: Int, exactMove: LegalMove? = null) {
        val result = engine.selectMove(state, owner, tokenId, exactMove)
        if (result.state != state) {
            animateAndHandleEngineResult(state, result.state, result.effects, isWarpHint = false)
        }
    }

    private fun applyLuckySevenStep(state: GameState, tokenId: Int) {
        val result = engine.selectLuckySevenToken(state, tokenId)
        if (result.state != state) {
            animateAndHandleEngineResult(state, result.state, result.effects, isWarpHint = false)
        }
    }

    private fun animateAndHandleEngineResult(
        oldState: GameState,
        newState: GameState,
        effects: List<EngineEffect>,
        isWarpHint: Boolean
    ) {
        val moveEffect = effects.filterIsInstance<EngineEffect.TokenMoved>().firstOrNull()
        if (moveEffect == null) {
            handleEngineResult(newState, effects)
            return
        }

        // Detect secondary special-mode teleport/warp after landing (e.g., Wormhole, Spirit Gate, Glitch Portal)
        val afterToken = newState.tokens.firstOrNull {
            it.owner == moveEffect.owner && it.id == moveEffect.tokenId
        }
        val secondaryWarpEnd = afterToken?.progress?.takeIf { endProg ->
            endProg != moveEffect.toProgress &&
                endProg >= 0 &&
                effects.any { eff ->
                    eff is EngineEffect.SpecialMechanicTriggered && (
                        "wormhole" in eff.title.lowercase() ||
                            "gate" in eff.title.lowercase() ||
                            "portal" in eff.title.lowercase() ||
                            "warp" in eff.title.lowercase() ||
                            "rift" in eff.title.lowercase() ||
                            "glitch" in eff.title.lowercase() ||
                            "phase" in eff.title.lowercase() ||
                            "poltergeist" in eff.title.lowercase()
                        )
                }
        }

        val hopSegments = buildHopSegments(
            fromProgress = moveEffect.fromProgress,
            toProgress = moveEffect.toProgress,
            isWarp = isWarpHint || effects.any {
                it is EngineEffect.AbilityUsed &&
                    (it.ability == ChaosAbilityType.TELEPORT || it.ability == ChaosAbilityType.SWAP)
            }
        )

        val warpSegment = if (secondaryWarpEnd != null) {
            HopSegment(moveEffect.toProgress, secondaryWarpEnd, isWarp = true)
        } else null

        if (hopSegments.isEmpty() && warpSegment == null) {
            handleEngineResult(newState, effects)
            return
        }

        hopJob?.cancel()
        pendingPostHopCommit = newState to effects
        _isAnimatingBoard.value = true

        hopJob = viewModelScope.launch {
            val intensity = preferences.value.animationIntensity
            val allSegments = hopSegments + listOfNotNull(warpSegment)
            val totalNormalSteps = hopSegments.size.coerceAtLeast(1)

            val stepDurationMs = when (intensity) {
                AnimationIntensity.MINIMAL -> 14L
                AnimationIntensity.REDUCED -> if (totalNormalSteps > 6) 34L else 58L
                AnimationIntensity.FULL -> if (totalNormalSteps > 6) 62L else 104L
            }

            allSegments.forEachIndexed { idx, seg ->
                if (_isPaused.value) {
                    commitPendingHopImmediately()
                    return@launch
                }
                val segDuration = if (seg.isWarp) {
                    when (intensity) {
                        AnimationIntensity.MINIMAL -> 45L
                        AnimationIntensity.REDUCED -> 170L
                        AnimationIntensity.FULL -> 320L
                    }
                } else stepDurationMs

                val subFrames = if (intensity == AnimationIntensity.MINIMAL) 2 else if (seg.isWarp) 6 else 5
                val frameDelay = (segDuration / subFrames).coerceAtLeast(8L)
                for (frame in 1..subFrames) {
                    val frac = frame.toFloat() / subFrames.toFloat()
                    _hopVisualState.value = TokenHopVisualState(
                        owner = moveEffect.owner,
                        tokenId = moveEffect.tokenId,
                        fromProgress = seg.fromProgress,
                        toProgress = seg.toProgress,
                        hopFraction = frac,
                        isWarpOrTeleport = seg.isWarp
                    )
                    delay(frameDelay)
                }
                if (seg.isWarp) {
                    soundManager.playPortal()
                } else {
                    val rate = (0.94f + (idx.coerceAtMost(8) * 0.04f))
                    soundManager.play(SoundEffect.TOKEN_MOVE, rate = rate, volume = 0.72f)
                }
            }

            _hopVisualState.value = null
            _isAnimatingBoard.value = false
            pendingPostHopCommit = null
            handleEngineResult(newState, effects)
        }
    }

    private data class HopSegment(
        val fromProgress: Int,
        val toProgress: Int,
        val isWarp: Boolean
    )

    private fun buildHopSegments(
        fromProgress: Int,
        toProgress: Int,
        isWarp: Boolean
    ): List<HopSegment> {
        if (fromProgress == toProgress) return emptyList()
        if (isWarp || abs(toProgress - fromProgress) > 16) {
            return listOf(HopSegment(fromProgress, toProgress, isWarp = true))
        }
        val steps = mutableListOf<HopSegment>()
        if (fromProgress < 0 && toProgress >= 0) {
            steps += HopSegment(-1, 0, isWarp = false)
            for (p in 0 until toProgress) {
                steps += HopSegment(p, p + 1, isWarp = false)
            }
        } else if (toProgress > fromProgress) {
            for (p in fromProgress until toProgress) {
                steps += HopSegment(p, p + 1, isWarp = false)
            }
        } else if (toProgress >= 0) {
            for (p in fromProgress downTo (toProgress + 1)) {
                steps += HopSegment(p, p - 1, isWarp = false)
            }
        } else {
            steps += HopSegment(fromProgress, toProgress, isWarp = true)
        }
        return steps
    }

    private fun commitPendingHopImmediately() {
        hopJob?.cancel()
        hopJob = null
        _hopVisualState.value = null
        _isAnimatingBoard.value = false
        val pending = pendingPostHopCommit ?: return
        pendingPostHopCommit = null
        handleEngineResult(pending.first, pending.second)
    }

    private fun handleEngineResult(newState: GameState, effects: List<EngineEffect>) {
        _gameState.value = newState
        dispatchEffects(effects)
        persistState(newState)
        resetRushClockForState(newState)

        if (newState.phase == TurnPhase.GAME_OVER) {
            handleGameOver(newState)
            return
        }

        if (newState.phase == TurnPhase.PENDING_CHAOS_EVENT && newState.pendingChaosEvent != null) {
            startChaosEventSequence(newState)
            return
        }

        val specialEvent = effects.filterIsInstance<EngineEffect.SpecialMechanicTriggered>().lastOrNull()
        if (specialEvent != null && preferences.value.animationIntensity != AnimationIntensity.MINIMAL) {
            startSpecialEventSequence(newState, specialEvent)
            return
        }

        scheduleAiIfNeeded(newState)
    }

    private fun handleGameOver(finalState: GameState) {
        timerJob?.cancel()
        rushTurnJob?.cancel()
        aiJob?.cancel()
        eventJob?.cancel()
        _sequencedEvent.value = null
        _highlightedTrackIndex.value = null
        _rushSecondsRemaining.value = null
        viewModelScope.launch {
            prefsRepository.saveActiveMatchJson(null)
            val summary = gameRepository.recordCompletedMatch(finalState, _elapsedSeconds.value)
            _rewardSummary.value = summary
        }
    }

    private fun startChaosEventSequence(state: GameState) {
        val pending = state.pendingChaosEvent ?: return
        eventJob?.cancel()
        aiJob?.cancel()
        rushTurnJob?.cancel()

        val mult = preferences.value.animationIntensity.speedMultiplier
        val targetTile = pending.targetTrackIndex
            ?: state.tokens.firstOrNull { it.owner == state.currentPlayer.seat && it.isOnMainTrack(state.boardSpec) }
                ?.globalTrackIndex(state.boardSpec)

        val affected = "${state.currentPlayer.name} (${state.currentPlayer.seat.defaultName})"

        if (preferences.value.animationIntensity == AnimationIntensity.MINIMAL) {
            _highlightedTrackIndex.value = targetTile
            _sequencedEvent.value = SequencedEventUiState(
                title = pending.title,
                badge = pending.type.badge,
                description = pending.description,
                affectedSummary = affected,
                stage = EventSequenceStage.EXPLAINING,
                highlightedTrackIndex = targetTile,
                isPendingChaosConfirmation = true
            )
            if (state.currentPlayer.isAI) {
                eventJob = viewModelScope.launch {
                    delay(120L)
                    onConfirmChaosEvent()
                }
            }
            return
        }

        eventJob = viewModelScope.launch {
            _highlightedTrackIndex.value = null
            _sequencedEvent.value = SequencedEventUiState(
                title = pending.title,
                badge = pending.type.badge,
                description = "A Chaos Event has triggered! Gameplay paused.",
                affectedSummary = "Triggered for $affected",
                stage = EventSequenceStage.ANNOUNCING,
                highlightedTrackIndex = targetTile,
                isPendingChaosConfirmation = true
            )
            delay((780L * mult).toLong().coerceAtLeast(180L))

            _highlightedTrackIndex.value = targetTile
            _sequencedEvent.value = SequencedEventUiState(
                title = pending.title,
                badge = pending.type.badge,
                description = if (targetTile != null) {
                    "Highlighting board space #$targetTile and affected pieces..."
                } else {
                    "Targeting $affected..."
                },
                affectedSummary = "Affected: $affected",
                stage = EventSequenceStage.HIGHLIGHTING,
                highlightedTrackIndex = targetTile,
                isPendingChaosConfirmation = true
            )
            delay((850L * mult).toLong().coerceAtLeast(180L))

            _sequencedEvent.value = SequencedEventUiState(
                title = pending.title,
                badge = pending.type.badge,
                description = pending.description,
                affectedSummary = "Affected: $affected",
                stage = EventSequenceStage.EXPLAINING,
                highlightedTrackIndex = targetTile,
                isPendingChaosConfirmation = true
            )

            if (state.currentPlayer.isAI) {
                delay((950L * mult).toLong().coerceAtLeast(220L))
                onConfirmChaosEvent()
            }
        }
    }

    private fun startSpecialEventSequence(state: GameState, special: EngineEffect.SpecialMechanicTriggered) {
        eventJob?.cancel()
        aiJob?.cancel()
        val mult = preferences.value.animationIntensity.speedMultiplier
        val targetTile = state.specialState.specialTiles.firstOrNull()?.trackIndex
            ?: state.specialState.controlZones.firstOrNull { it.isCrown }?.trackIndex

        eventJob = viewModelScope.launch {
            _highlightedTrackIndex.value = targetTile
            _sequencedEvent.value = SequencedEventUiState(
                title = special.title,
                badge = state.mode.displayName.uppercase(),
                description = special.detail,
                affectedSummary = "World Mechanic • Turn ${state.turnNumber}",
                stage = EventSequenceStage.HIGHLIGHTING,
                highlightedTrackIndex = targetTile,
                isPendingChaosConfirmation = false
            )
            delay((1350L * mult).toLong().coerceAtLeast(260L))
            _sequencedEvent.value = null
            _highlightedTrackIndex.value = null
            scheduleAiIfNeeded(state)
        }
    }

    private fun dispatchEffects(effects: List<EngineEffect>) {
        for (effect in effects) {
            when (effect) {
                is EngineEffect.TokenMoved -> Unit // Sound played per hop step (or immediately when skipped)
                is EngineEffect.TokenCaptured -> {
                    soundManager.play(SoundEffect.CAPTURE)
                    showToast("CAPTURE! ${effect.attacker.defaultName} sent ${effect.defender.defaultName} back to base!")
                }
                is EngineEffect.PlayerEliminated -> {
                    soundManager.play(SoundEffect.ELIMINATION)
                    showToast("ELIMINATED! ${effect.seat.defaultName} lost all lives!")
                }
                is EngineEffect.PlayerFinishedPlace -> {
                    soundManager.play(SoundEffect.VICTORY)
                    val playerName = _gameState.value?.playerFor(effect.seat)?.name ?: effect.seat.defaultName
                    _finishedPlaceBanner.value = FinishedPlaceBanner(effect.seat, playerName, effect.rank)
                    showToast("PLAYER ${effect.seat.defaultName} WON! (#${effect.rank} Place)")
                }
                is EngineEffect.ShieldBlockedCapture -> {
                    soundManager.play(SoundEffect.POWERUP)
                    showToast("SHIELD BLOCKED the attack! (${effect.remainingHits} hit left)")
                }
                is EngineEffect.TokenEnteredHome -> {
                    soundManager.play(SoundEffect.HOME_ENTER)
                    showToast("HOME! Token reached the center!")
                }
                is EngineEffect.TreasureCollected -> {
                    soundManager.play(SoundEffect.TREASURE)
                    val sign = if (effect.coinDelta >= 0) "+" else ""
                    showToast("${effect.kind.title}: $sign${effect.coinDelta} coins!")
                }
                is EngineEffect.ChaosEventTriggered -> {
                    soundManager.play(SoundEffect.POWERUP)
                }
                is EngineEffect.AbilityGranted -> {
                    soundManager.play(SoundEffect.POWERUP)
                    showToast("${effect.seat.defaultName} received ${effect.ability.title}!")
                }
                is EngineEffect.AbilityUsed -> {
                    if (effect.ability == ChaosAbilityType.TELEPORT ||
                        effect.ability == ChaosAbilityType.SWAP
                    ) {
                        soundManager.playPortal()
                    } else {
                        soundManager.playSpecialAbility()
                    }
                    showToast("${effect.seat.defaultName} used ${effect.ability.title}!")
                }
                is EngineEffect.BoardTransformed -> {
                    soundManager.play(SoundEffect.POWERUP)
                    showToast("${effect.type.title} shifted ${effect.count} tiles!")
                }
                is EngineEffect.SpecialMechanicTriggered -> {
                    val lower = effect.title.lowercase()
                    when {
                        effect.isHazard -> soundManager.play(SoundEffect.CAPTURE)
                        "wormhole" in lower || "warp" in lower || "gate" in lower || "rift" in lower ->
                            soundManager.playPortal()
                        "strike" in lower || "shield" in lower || "guard" in lower ||
                            "quickstep" in lower || "ward" in lower || "lucid" in lower || "counter" in lower ->
                            soundManager.playSpecialAbility()
                        else -> soundManager.play(SoundEffect.POWERUP)
                    }
                    showToast("${effect.title}: ${effect.detail}")
                }
                is EngineEffect.MeteorHit -> {
                    soundManager.play(SoundEffect.CAPTURE)
                    showToast("METEOR STRIKE! Token blasted back to base!")
                }
                is EngineEffect.ThreeSixesForfeit -> {
                    soundManager.play(SoundEffect.BUTTON_TAP, rate = 0.72f)
                    showToast("Three 6s in a row — Turn forfeited!")
                }
                is EngineEffect.TurnSkipped -> {
                    soundManager.play(SoundEffect.BUTTON_TAP, rate = 0.75f)
                    showToast("${effect.seat.defaultName}'s turn skipped by Stasis Trap!")
                }
                is EngineEffect.MatchWon -> {
                    soundManager.play(SoundEffect.VICTORY)
                }
                else -> Unit
            }
        }
    }

    private fun showToast(message: String) {
        _bannerToast.value = message
    }

    fun clearBannerToast() {
        _bannerToast.value = null
    }

    private fun checkRushFastBonus(state: GameState): Boolean {
        if (state.mode != GameMode.LUDO_RUSH) return false
        val total = state.rulesConfig.rushTurnSeconds.coerceAtLeast(1)
        val rem = _rushSecondsRemaining.value ?: total
        return rem.toFloat() / total.toFloat() >= 0.4f
    }

    private fun resetRushClockForState(state: GameState) {
        if (state.mode != GameMode.LUDO_RUSH || state.phase == TurnPhase.GAME_OVER) {
            rushTurnJob?.cancel()
            _rushSecondsRemaining.value = null
            return
        }
        if (state.phase == TurnPhase.WAITING_FOR_ROLL || state.phase == TurnPhase.CHOOSING_MOVE) {
            _rushSecondsRemaining.value = state.rulesConfig.rushTurnSeconds.coerceIn(8, 25)
            startRushClockIfNeeded(state)
        }
    }

    private fun startRushClockIfNeeded(state: GameState) {
        if (state.mode != GameMode.LUDO_RUSH || state.phase == TurnPhase.GAME_OVER) return
        rushTurnJob?.cancel()
        rushTurnJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _gameState.value ?: break
                if (cur.mode != GameMode.LUDO_RUSH || cur.phase == TurnPhase.GAME_OVER) break
                if (_isPaused.value || _isDiceRolling.value || _isAnimatingBoard.value || _sequencedEvent.value != null || cur.currentPlayer.isAI) continue
                val rem = (_rushSecondsRemaining.value ?: cur.rulesConfig.rushTurnSeconds) - 1
                if (rem <= 0) {
                    _rushSecondsRemaining.value = 0
                    val timedOut = engine.handleRushTimeout(cur)
                    handleEngineResult(timedOut.state, timedOut.effects)
                    break
                } else {
                    _rushSecondsRemaining.value = rem
                }
            }
        }
    }

    private fun scheduleAiIfNeeded(state: GameState) {
        aiJob?.cancel()
        if (_isPaused.value || _isAnimatingBoard.value || _sequencedEvent.value != null || state.phase == TurnPhase.GAME_OVER) return

        val mult = preferences.value.animationIntensity.speedMultiplier
        val stepDelay = (380L * mult).toLong().coerceAtLeast(70L)

        if (state.phase == TurnPhase.PENDING_CHAOS_EVENT && state.currentPlayer.isAI) {
            startChaosEventSequence(state)
            return
        }

        if (!state.currentPlayer.isAI || !state.currentPlayer.isMatchActive) return

        aiJob = viewModelScope.launch {
            delay(stepDelay)
            var workingState = state
            when (workingState.phase) {
                TurnPhase.WAITING_FOR_ROLL -> {
                    val ai = AIFactory.forDifficulty(workingState.currentPlayer.aiDifficulty)
                    val abilityDecision = withContext(Dispatchers.Default) { ai.chooseAbilityUse(workingState) }
                    if (abilityDecision != null) {
                        val abRes = engine.useAbility(
                            workingState,
                            abilityDecision.targetTokenId,
                            abilityDecision.targetOpponentSeat,
                            abilityDecision.targetOpponentTokenId
                        )
                        if (abRes.state != workingState) {
                            _gameState.value = abRes.state
                            dispatchEffects(abRes.effects)
                            persistState(abRes.state)
                            workingState = abRes.state
                            if (workingState.phase == TurnPhase.GAME_OVER) {
                                handleGameOver(workingState)
                                return@launch
                            }
                            delay(stepDelay)
                        }
                    }

                    val specialDecision = withContext(Dispatchers.Default) { ai.chooseSpecialAbilityUse(workingState) }
                    if (specialDecision != null) {
                        val spRes = engine.useSpecialModeAbility(workingState, specialDecision.targetTokenId)
                        if (spRes.state != workingState) {
                            _gameState.value = spRes.state
                            dispatchEffects(spRes.effects)
                            persistState(spRes.state)
                            workingState = spRes.state
                            if (workingState.phase == TurnPhase.GAME_OVER) {
                                handleGameOver(workingState)
                                return@launch
                            }
                            delay(stepDelay)
                        }
                    }

                    performAuthoritativeDiceRoll(workingState)
                }
                TurnPhase.CHOOSING_MOVE -> {
                    val chosen = withContext(Dispatchers.Default) {
                        AIFactory.forDifficulty(workingState.currentPlayer.aiDifficulty).chooseMove(workingState)
                    }
                    if (chosen != null) {
                        applyMove(workingState, chosen.tokenOwner, chosen.tokenId, chosen)
                    }
                }
                TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
                    val tokenId = withContext(Dispatchers.Default) {
                        AIFactory.forDifficulty(workingState.currentPlayer.aiDifficulty).chooseLuckySevenToken(workingState)
                    }
                    if (tokenId != null) {
                        applyLuckySevenStep(workingState, tokenId)
                    }
                }
                else -> Unit
            }
        }
    }

    private fun persistState(state: GameState) {
        if (state.phase == TurnPhase.GAME_OVER) return
        val snapshot = state.copy(elapsedSeconds = _elapsedSeconds.value)
        viewModelScope.launch(Dispatchers.IO) {
            val json = gameRepository.serializeMatch(snapshot)
            prefsRepository.saveActiveMatchJson(json)
        }
    }

    private fun startMatchTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (!_isPaused.value && _gameState.value?.phase != TurnPhase.GAME_OVER) {
                    _elapsedSeconds.value += 1
                }
            }
        }
    }

    private fun cancelTransientJobs(commitPendingHop: Boolean = false) {
        if (commitPendingHop) {
            commitPendingHopImmediately()
        } else {
            hopJob?.cancel()
            hopJob = null
            pendingPostHopCommit = null
            _hopVisualState.value = null
            _isAnimatingBoard.value = false
        }
        aiJob?.cancel()
        rollJob?.cancel()
        eventJob?.cancel()
        timerJob?.cancel()
        rushTurnJob?.cancel()
        _isDiceRolling.value = false
        _rollingTarget.value = null
        _rushSecondsRemaining.value = null
    }

    override fun onCleared() {
        super.onCleared()
        saveProgressSnapshotNow()
        cancelTransientJobs(commitPendingHop = false)
    }

    class Factory(
        private val engine: GameEngine,
        private val gameRepository: GameRepository,
        private val prefsRepository: UserPreferencesRepository,
        private val soundManager: SoundManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(engine, gameRepository, prefsRepository, soundManager) as T
        }
    }
}

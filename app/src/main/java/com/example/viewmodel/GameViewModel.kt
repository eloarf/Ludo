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
import com.example.game.model.DiceRollResult
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private var aiJob: Job? = null
    private var rollJob: Job? = null
    private var timerJob: Job? = null
    private var rushTurnJob: Job? = null
    private var lastMatchSetup: Triple<GameMode, List<PlayerConfig>, RulesConfig>? = null

    fun startNewMatch(
        mode: GameMode,
        playerConfigs: List<PlayerConfig>,
        rulesConfig: RulesConfig
    ) {
        cancelTransientJobs()
        _rewardSummary.value = null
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

    fun restoreSavedMatch(): Boolean {
        cancelTransientJobs()
        _rewardSummary.value = null
        _isPaused.value = false
        val savedJson = preferences.value.savedMatchJson ?: return false
        val restored = gameRepository.deserializeMatch(savedJson) ?: return false
        _gameState.value = restored
        startMatchTimer()
        resetRushClockForState(restored)
        scheduleAiIfNeeded(restored)
        return true
    }

    suspend fun restoreSavedMatchAsync(): Boolean {
        val json = prefsRepository.preferencesFlow.first().savedMatchJson ?: return false
        val restored = gameRepository.deserializeMatch(json) ?: return false
        cancelTransientJobs()
        _rewardSummary.value = null
        _isPaused.value = false
        _gameState.value = restored
        startMatchTimer()
        resetRushClockForState(restored)
        scheduleAiIfNeeded(restored)
        return true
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

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
        if (paused) {
            aiJob?.cancel()
            rollJob?.cancel()
            _isDiceRolling.value = false
            _rollingTarget.value = null
        } else {
            _gameState.value?.let {
                startRushClockIfNeeded(it)
                scheduleAiIfNeeded(it)
            }
        }
    }

    fun onHumanRollDice() {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value) return
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || state.currentPlayer.isAI || state.currentPlayer.isEliminated) return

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
        if (_isPaused.value || _isDiceRolling.value) return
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
        if (_isPaused.value || _isDiceRolling.value || state.currentPlayer.isAI) return
        val result = engine.useAbility(state, targetTokenId, targetOpponentSeat, targetOpponentTokenId)
        if (result.state != state) {
            handleEngineResult(result.state, result.effects)
        }
    }

    fun onHumanUseSpecialAbility(targetTokenId: Int? = null) {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value || state.currentPlayer.isAI) return
        val result = engine.useSpecialModeAbility(state, targetTokenId)
        if (result.state != state) {
            handleEngineResult(result.state, result.effects)
        }
    }

    fun onConfirmChaosEvent() {
        val state = _gameState.value ?: return
        if (state.phase != TurnPhase.PENDING_CHAOS_EVENT) return
        val result = engine.confirmChaosEvent(state)
        handleEngineResult(result.state, result.effects)
    }

    fun onUndoMove() {
        val state = _gameState.value ?: return
        if (_isDiceRolling.value) return
        val result = engine.undoLastMove(state)
        if (result.state != state) {
            soundManager.play(SoundEffect.BUTTON_TAP)
            _gameState.value = result.state
            persistState(result.state)
        }
    }

    private suspend fun performAuthoritativeDiceRoll(state: GameState) {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || state.currentPlayer.isEliminated) return
        // Compute authoritative engine result FIRST — animation only reveals this result!
        val authoritativeResult = engine.rollDice(state)
        val targetRoll = authoritativeResult.state.lastRoll

        _rollingTarget.value = targetRoll
        _diceRollNonce.value += 1
        _isDiceRolling.value = true

        soundManager.play(SoundEffect.DICE_SHAKE)

        val totalMs = when (preferences.value.animationIntensity) {
            AnimationIntensity.FULL -> 860L
            AnimationIntensity.REDUCED -> 440L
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
        handleEngineResult(result.state, result.effects)
    }

    private fun applyLuckySevenStep(state: GameState, tokenId: Int) {
        val result = engine.selectLuckySevenToken(state, tokenId)
        handleEngineResult(result.state, result.effects)
    }

    private fun handleEngineResult(newState: GameState, effects: List<EngineEffect>) {
        _gameState.value = newState
        dispatchEffects(effects)
        persistState(newState)
        resetRushClockForState(newState)

        if (newState.phase == TurnPhase.GAME_OVER) {
            timerJob?.cancel()
            rushTurnJob?.cancel()
            aiJob?.cancel()
            _rushSecondsRemaining.value = null
            viewModelScope.launch {
                prefsRepository.saveActiveMatchJson(null)
                val summary = gameRepository.recordCompletedMatch(newState, _elapsedSeconds.value)
                _rewardSummary.value = summary
            }
        } else {
            scheduleAiIfNeeded(newState)
        }
    }

    private fun dispatchEffects(effects: List<EngineEffect>) {
        for (effect in effects) {
            when (effect) {
                is EngineEffect.TokenMoved -> soundManager.play(SoundEffect.TOKEN_MOVE)
                is EngineEffect.TokenCaptured -> {
                    soundManager.play(SoundEffect.CAPTURE)
                    showToast("CAPTURE! ${effect.attacker.defaultName} sent ${effect.defender.defaultName} back to base!")
                }
                is EngineEffect.PlayerEliminated -> {
                    soundManager.play(SoundEffect.ELIMINATION)
                    showToast("ELIMINATED! ${effect.seat.defaultName} lost all lives!")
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
                    if (effect.ability == com.example.game.model.ChaosAbilityType.TELEPORT ||
                        effect.ability == com.example.game.model.ChaosAbilityType.SWAP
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
                if (_isPaused.value || _isDiceRolling.value || cur.currentPlayer.isAI) continue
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
        if (_isPaused.value || state.phase == TurnPhase.GAME_OVER) return

        val mult = preferences.value.animationIntensity.speedMultiplier
        val stepDelay = (380L * mult).toLong().coerceAtLeast(70L)

        if (state.phase == TurnPhase.PENDING_CHAOS_EVENT && state.currentPlayer.isAI) {
            aiJob = viewModelScope.launch {
                delay((950L * mult).toLong().coerceAtLeast(220L))
                onConfirmChaosEvent()
            }
            return
        }

        if (!state.currentPlayer.isAI || state.currentPlayer.isEliminated) return

        aiJob = viewModelScope.launch {
            delay(stepDelay)
            var workingState = state
            when (workingState.phase) {
                TurnPhase.WAITING_FOR_ROLL -> {
                    val ai = AIFactory.forDifficulty(workingState.currentPlayer.aiDifficulty)
                    // Check Chaos Lab ability first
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
                                handleEngineResult(workingState, emptyList())
                                return@launch
                            }
                            delay(stepDelay)
                        }
                    }

                    // Check Special Mode ability next
                    val specialDecision = withContext(Dispatchers.Default) { ai.chooseSpecialAbilityUse(workingState) }
                    if (specialDecision != null) {
                        val spRes = engine.useSpecialModeAbility(workingState, specialDecision.targetTokenId)
                        if (spRes.state != workingState) {
                            _gameState.value = spRes.state
                            dispatchEffects(spRes.effects)
                            persistState(spRes.state)
                            workingState = spRes.state
                            if (workingState.phase == TurnPhase.GAME_OVER) {
                                handleEngineResult(workingState, emptyList())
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
        viewModelScope.launch(Dispatchers.IO) {
            val json = gameRepository.serializeMatch(state)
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

    private fun cancelTransientJobs() {
        aiJob?.cancel()
        rollJob?.cancel()
        timerJob?.cancel()
        rushTurnJob?.cancel()
        _isDiceRolling.value = false
        _rollingTarget.value = null
        _rushSecondsRemaining.value = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelTransientJobs()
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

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
import com.example.game.engine.TurnPhase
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

    private val _bannerToast = MutableStateFlow<String?>(null)
    val bannerToast: StateFlow<String?> = _bannerToast.asStateFlow()

    private val _rewardSummary = MutableStateFlow<MatchRewardSummary?>(null)
    val rewardSummary: StateFlow<MatchRewardSummary?> = _rewardSummary.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private var aiJob: Job? = null
    private var timerJob: Job? = null
    private var lastMatchSetup: Triple<GameMode, List<PlayerConfig>, RulesConfig>? = null

    fun startNewMatch(
        mode: GameMode,
        playerConfigs: List<PlayerConfig>,
        rulesConfig: RulesConfig
    ) {
        aiJob?.cancel()
        timerJob?.cancel()
        _rewardSummary.value = null
        _isPaused.value = false
        _elapsedSeconds.value = 0
        lastMatchSetup = Triple(mode, playerConfigs, rulesConfig)

        val initialState = engine.createNewMatch(mode, playerConfigs, rulesConfig)
        _gameState.value = initialState
        persistState(initialState)
        startMatchTimer()
        scheduleAiIfNeeded(initialState)
    }

    fun restoreSavedMatch(): Boolean {
        aiJob?.cancel()
        timerJob?.cancel()
        _rewardSummary.value = null
        _isPaused.value = false
        val savedJson = preferences.value.savedMatchJson ?: return false
        val restored = gameRepository.deserializeMatch(savedJson) ?: return false
        _gameState.value = restored
        startMatchTimer()
        scheduleAiIfNeeded(restored)
        return true
    }

    suspend fun restoreSavedMatchAsync(): Boolean {
        val json = prefsRepository.preferencesFlow.first().savedMatchJson ?: return false
        val restored = gameRepository.deserializeMatch(json) ?: return false
        aiJob?.cancel()
        timerJob?.cancel()
        _rewardSummary.value = null
        _isPaused.value = false
        _gameState.value = restored
        startMatchTimer()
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
        if (!paused) {
            _gameState.value?.let { scheduleAiIfNeeded(it) }
        } else {
            aiJob?.cancel()
        }
    }

    fun onHumanRollDice() {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value) return
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || state.currentPlayer.isAI) return

        viewModelScope.launch {
            performDiceRoll(state)
        }
    }

    fun onHumanTokenTap(owner: SeatColor, tokenId: Int) {
        val state = _gameState.value ?: return
        if (_isPaused.value || _isDiceRolling.value) return
        if (state.currentPlayer.isAI) return

        when (state.phase) {
            TurnPhase.CHOOSING_MOVE -> applyMove(state, owner, tokenId)
            TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
                if (owner == state.currentPlayer.seat) {
                    applyLuckySevenStep(state, tokenId)
                }
            }
            else -> Unit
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
        val result = engine.undoLastMove(state)
        if (result.state != state) {
            soundManager.play(SoundEffect.BUTTON_TAP)
            _gameState.value = result.state
            persistState(result.state)
        }
    }

    private suspend fun performDiceRoll(state: GameState) {
        _isDiceRolling.value = true
        soundManager.play(SoundEffect.DICE_ROLL)
        val rollDelay = when (preferences.value.animationIntensity) {
            AnimationIntensity.FULL -> 420L
            AnimationIntensity.REDUCED -> 220L
            AnimationIntensity.MINIMAL -> 40L
        }
        delay(rollDelay)
        _isDiceRolling.value = false

        val result = engine.rollDice(state)
        handleEngineResult(result.state, result.effects)
    }

    private fun applyMove(state: GameState, owner: SeatColor, tokenId: Int) {
        val result = engine.selectMove(state, owner, tokenId)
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

        if (newState.phase == TurnPhase.GAME_OVER) {
            timerJob?.cancel()
            aiJob?.cancel()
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
                is EngineEffect.ShieldBlockedCapture -> {
                    soundManager.play(SoundEffect.POWERUP)
                    showToast("SHIELD BLOCKED the attack!")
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
                is EngineEffect.MeteorHit -> {
                    soundManager.play(SoundEffect.CAPTURE)
                    showToast("METEOR STRIKE! Token blasted back to base!")
                }
                is EngineEffect.ThreeSixesForfeit -> {
                    showToast("Three 6s in a row — Turn forfeited!")
                }
                is EngineEffect.TurnSkipped -> {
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

    private fun scheduleAiIfNeeded(state: GameState) {
        aiJob?.cancel()
        if (_isPaused.value || state.phase == TurnPhase.GAME_OVER) return

        val mult = preferences.value.animationIntensity.speedMultiplier
        val stepDelay = (420L * mult).toLong().coerceAtLeast(80L)

        if (state.phase == TurnPhase.PENDING_CHAOS_EVENT && state.currentPlayer.isAI) {
            aiJob = viewModelScope.launch {
                delay((1100L * mult).toLong().coerceAtLeast(250L))
                onConfirmChaosEvent()
            }
            return
        }

        if (!state.currentPlayer.isAI) return

        aiJob = viewModelScope.launch {
            delay(stepDelay)
            when (state.phase) {
                TurnPhase.WAITING_FOR_ROLL -> {
                    performDiceRoll(state)
                }
                TurnPhase.CHOOSING_MOVE -> {
                    val chosen = withContext(Dispatchers.Default) {
                        AIFactory.forDifficulty(state.currentPlayer.aiDifficulty).chooseMove(state)
                    }
                    if (chosen != null) {
                        applyMove(state, chosen.tokenOwner, chosen.tokenId)
                    }
                }
                TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
                    val tokenId = withContext(Dispatchers.Default) {
                        AIFactory.forDifficulty(state.currentPlayer.aiDifficulty).chooseLuckySevenToken(state)
                    }
                    if (tokenId != null) {
                        applyLuckySevenStep(state, tokenId)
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

    override fun onCleared() {
        super.onCleared()
        aiJob?.cancel()
        timerJob?.cancel()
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

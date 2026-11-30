package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.AnimationIntensity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.GameRepository
import com.example.game.engine.GameState
import com.example.game.model.AIDifficulty
import com.example.game.model.BoardTheme
import com.example.game.model.ChaosFrequency
import com.example.game.model.DiceStyle
import com.example.game.model.TokenSkin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val gameRepository: GameRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    val profile: StateFlow<PlayerProfileEntity> = gameRepository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val savedMatchPreview: StateFlow<GameState?> = prefsRepository.preferencesFlow
        .map { prefs -> prefs.savedMatchJson?.let { gameRepository.deserializeMatch(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            gameRepository.ensureProfileInitialized()
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch { gameRepository.updateDisplayName(name) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setSoundEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setMusicEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticsEnabled(enabled) }
    }

    fun setAnimationIntensity(intensity: AnimationIntensity) {
        viewModelScope.launch { prefsRepository.setAnimationIntensity(intensity) }
    }

    fun setDefaultAiDifficulty(difficulty: AIDifficulty) {
        viewModelScope.launch { prefsRepository.setDefaultAiDifficulty(difficulty) }
    }

    fun setDefaultPlayerCount(count: Int) {
        viewModelScope.launch { prefsRepository.setDefaultPlayerCount(count) }
    }

    fun setDefaultChaosFrequency(freq: ChaosFrequency) {
        viewModelScope.launch { prefsRepository.setDefaultChaosFrequency(freq) }
    }

    fun setBoardTheme(theme: BoardTheme) {
        viewModelScope.launch { prefsRepository.setBoardTheme(theme) }
    }

    fun setTokenSkin(skin: TokenSkin) {
        viewModelScope.launch { prefsRepository.setTokenSkin(skin) }
    }

    fun setDiceStyle(style: DiceStyle) {
        viewModelScope.launch { prefsRepository.setDiceStyle(style) }
    }

    fun discardSavedMatch() {
        viewModelScope.launch { prefsRepository.saveActiveMatchJson(null) }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            prefsRepository.saveActiveMatchJson(null)
            gameRepository.resetAllProgress()
        }
    }

    class Factory(
        private val gameRepository: GameRepository,
        private val prefsRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(gameRepository, prefsRepository) as T
        }
    }
}

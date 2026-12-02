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
import com.example.game.model.AppBackgroundStyle
import com.example.game.model.BoardTheme
import com.example.game.model.ChaosFrequency
import com.example.game.model.ChaosLabConfig
import com.example.game.model.ChaosLabPreset
import com.example.game.model.ChaosPresetCodec
import com.example.game.model.DiceStyle
import com.example.game.model.PlayerAvatar
import com.example.game.model.ProfileFrame
import com.example.game.model.TokenSkin
import com.example.game.model.VictoryEffectStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class HomeViewModel(
    private val gameRepository: GameRepository,
    private val prefsRepository: UserPreferencesRepository
) : ViewModel() {

    val profile: StateFlow<PlayerProfileEntity> = gameRepository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val savedMatchPreview: StateFlow<GameState?> = prefsRepository.preferencesFlow
        .map { prefs -> prefs.savedMatchJson?.let { gameRepository.deserializeMatch(it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch { prefsRepository.setSfxVolume(volume) }
    }

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch { prefsRepository.setMusicVolume(volume) }
    }

    fun setCustomMusic(uri: String, displayName: String) {
        viewModelScope.launch {
            prefsRepository.setCustomMusic(uri, displayName)
        }
    }

    fun addCustomMusicTrack(uri: String, displayName: String) {
        viewModelScope.launch {
            prefsRepository.addCustomMusicTrack(uri, displayName, replaceLastIfFull = false)
        }
    }

    fun removeCustomMusicTrack(index: Int) {
        viewModelScope.launch {
            prefsRepository.removeCustomMusicTrack(index)
        }
    }

    fun selectCustomMusicTrack(index: Int) {
        viewModelScope.launch {
            prefsRepository.selectCustomMusicTrack(index)
        }
    }

    fun stepCustomMusicTrack(delta: Int) {
        viewModelScope.launch {
            prefsRepository.stepMusicTrack(delta)
        }
    }

    fun clearCustomMusic() {
        viewModelScope.launch {
            prefsRepository.clearCustomMusic()
        }
    }

    fun markModeTutorialSeen(modeName: String) {
        viewModelScope.launch {
            prefsRepository.markModeTutorialSeen(modeName)
        }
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

    fun setBackgroundStyle(style: AppBackgroundStyle) {
        viewModelScope.launch { prefsRepository.setBackgroundStyle(style) }
    }

    fun setVictoryEffect(style: VictoryEffectStyle) {
        viewModelScope.launch { prefsRepository.setVictoryEffect(style) }
    }

    fun setAvatar(avatar: PlayerAvatar) {
        viewModelScope.launch { prefsRepository.setAvatar(avatar) }
    }

    fun setProfileFrame(frame: ProfileFrame) {
        viewModelScope.launch { prefsRepository.setProfileFrame(frame) }
    }

    fun selectChaosPreset(presetId: String) {
        viewModelScope.launch { prefsRepository.selectChaosPreset(presetId) }
    }

    fun saveChaosPreset(name: String, config: ChaosLabConfig, existingId: String? = null) {
        val id = if (existingId != null && existingId != ChaosLabConfig.DEFAULT_PRESET_ID) {
            existingId
        } else {
            "preset_${UUID.randomUUID().toString().take(8)}"
        }
        val cleanName = name.trim().ifBlank { "Custom Chaos" }
        viewModelScope.launch {
            prefsRepository.saveChaosPreset(
                ChaosLabPreset(
                    id = id,
                    name = cleanName,
                    config = config.copy(presetId = id, presetName = cleanName),
                    isBuiltIn = false
                )
            )
        }
    }

    fun deleteChaosPreset(presetId: String) {
        viewModelScope.launch { prefsRepository.deleteChaosPreset(presetId) }
    }

    fun importChaosCode(code: String, customName: String): Result<ChaosLabConfig> {
        val decoded = ChaosPresetCodec.decode(code, customName.ifBlank { "Imported Chaos" })
        decoded.onSuccess { cfg ->
            saveChaosPreset(cfg.presetName, cfg)
        }
        return decoded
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

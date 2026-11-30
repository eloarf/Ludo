package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.AIDifficulty
import com.example.game.model.BoardTheme
import com.example.game.model.ChaosFrequency
import com.example.game.model.CosmeticSelection
import com.example.game.model.DiceStyle
import com.example.game.model.TokenSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_chaos_prefs")

enum class AnimationIntensity(val label: String, val speedMultiplier: Float) {
    FULL("Full Arcade", 1.0f),
    REDUCED("Reduced", 0.5f),
    MINIMAL("Instant", 0.1f)
}

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val defaultAiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val defaultPlayerCount: Int = 4,
    val defaultChaosFrequency: ChaosFrequency = ChaosFrequency.MEDIUM,
    val cosmetics: CosmeticSelection = CosmeticSelection(),
    val savedMatchJson: String? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val DEFAULT_AI_DIFFICULTY = stringPreferencesKey("default_ai_difficulty")
        val DEFAULT_PLAYER_COUNT = intPreferencesKey("default_player_count")
        val DEFAULT_CHAOS_FREQ = stringPreferencesKey("default_chaos_freq")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val TOKEN_SKIN = stringPreferencesKey("token_skin")
        val DICE_STYLE = stringPreferencesKey("dice_style")
        val SAVED_MATCH_JSON = stringPreferencesKey("saved_match_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            animationIntensity = prefs[Keys.ANIMATION_INTENSITY]?.let { runCatching { AnimationIntensity.valueOf(it) }.getOrNull() }
                ?: AnimationIntensity.FULL,
            defaultAiDifficulty = prefs[Keys.DEFAULT_AI_DIFFICULTY]?.let { runCatching { AIDifficulty.valueOf(it) }.getOrNull() }
                ?: AIDifficulty.MEDIUM,
            defaultPlayerCount = prefs[Keys.DEFAULT_PLAYER_COUNT] ?: 4,
            defaultChaosFrequency = prefs[Keys.DEFAULT_CHAOS_FREQ]?.let { runCatching { ChaosFrequency.valueOf(it) }.getOrNull() }
                ?: ChaosFrequency.MEDIUM,
            cosmetics = CosmeticSelection(
                boardTheme = prefs[Keys.BOARD_THEME]?.let { runCatching { BoardTheme.valueOf(it) }.getOrNull() }
                    ?: BoardTheme.NEON_ARCADE,
                tokenSkin = prefs[Keys.TOKEN_SKIN]?.let { runCatching { TokenSkin.valueOf(it) }.getOrNull() }
                    ?: TokenSkin.NEON_DISC,
                diceStyle = prefs[Keys.DICE_STYLE]?.let { runCatching { DiceStyle.valueOf(it) }.getOrNull() }
                    ?: DiceStyle.ARCADE_GLOW
            ),
            savedMatchJson = prefs[Keys.SAVED_MATCH_JSON]
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAnimationIntensity(intensity: AnimationIntensity) {
        context.dataStore.edit { it[Keys.ANIMATION_INTENSITY] = intensity.name }
    }

    suspend fun setDefaultAiDifficulty(difficulty: AIDifficulty) {
        context.dataStore.edit { it[Keys.DEFAULT_AI_DIFFICULTY] = difficulty.name }
    }

    suspend fun setDefaultPlayerCount(count: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_PLAYER_COUNT] = count.coerceIn(2, 4) }
    }

    suspend fun setDefaultChaosFrequency(freq: ChaosFrequency) {
        context.dataStore.edit { it[Keys.DEFAULT_CHAOS_FREQ] = freq.name }
    }

    suspend fun setBoardTheme(theme: BoardTheme) {
        context.dataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun setTokenSkin(skin: TokenSkin) {
        context.dataStore.edit { it[Keys.TOKEN_SKIN] = skin.name }
    }

    suspend fun setDiceStyle(style: DiceStyle) {
        context.dataStore.edit { it[Keys.DICE_STYLE] = style.name }
    }

    suspend fun saveActiveMatchJson(json: String?) {
        context.dataStore.edit { prefs ->
            if (json == null) prefs.remove(Keys.SAVED_MATCH_JSON)
            else prefs[Keys.SAVED_MATCH_JSON] = json
        }
    }
}

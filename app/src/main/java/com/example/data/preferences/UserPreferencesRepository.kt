package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.AIDifficulty
import com.example.game.model.AppBackgroundStyle
import com.example.game.model.BoardTheme
import com.example.game.model.ChaosFrequency
import com.example.game.model.ChaosLabConfig
import com.example.game.model.ChaosLabPreset
import com.example.game.model.CosmeticSelection
import com.example.game.model.DiceStyle
import com.example.game.model.PlayerAvatar
import com.example.game.model.ProfileFrame
import com.example.game.model.TokenSkin
import com.example.game.model.VictoryEffectStyle
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_chaos_prefs")

enum class AnimationIntensity(val label: String, val speedMultiplier: Float) {
    FULL("Full Arcade", 1.0f),
    REDUCED("Reduced", 0.5f),
    MINIMAL("Instant", 0.1f)
}

@JsonClass(generateAdapter = true)
data class ChaosPresetStore(
    val presets: List<ChaosLabPreset> = emptyList()
)

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.40f,
    val customMusicUri: String? = null,
    val customMusicName: String? = null,
    val hapticsEnabled: Boolean = true,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val defaultAiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val defaultPlayerCount: Int = 4,
    val defaultChaosFrequency: ChaosFrequency = ChaosFrequency.MEDIUM,
    val cosmetics: CosmeticSelection = CosmeticSelection(),
    val savedMatchJson: String? = null,
    val chaosPresets: List<ChaosLabPreset> = listOf(defaultFraolePreset()),
    val selectedChaosPresetId: String = ChaosLabConfig.DEFAULT_PRESET_ID
) {
    val activeChaosConfig: ChaosLabConfig
        get() = chaosPresets.firstOrNull { it.id == selectedChaosPresetId }?.config
            ?: chaosPresets.firstOrNull()?.config
            ?: ChaosLabConfig.fraolesDefault()

    companion object {
        fun defaultFraolePreset(): ChaosLabPreset = ChaosLabPreset(
            id = ChaosLabConfig.DEFAULT_PRESET_ID,
            name = ChaosLabConfig.DEFAULT_PRESET_NAME,
            config = ChaosLabConfig.fraolesDefault(),
            isBuiltIn = true
        )
    }
}

class UserPreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder().build()
    private val presetStoreAdapter = moshi.adapter(ChaosPresetStore::class.java)

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val CUSTOM_MUSIC_URI = stringPreferencesKey("custom_music_uri")
        val CUSTOM_MUSIC_NAME = stringPreferencesKey("custom_music_name")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val DEFAULT_AI_DIFFICULTY = stringPreferencesKey("default_ai_difficulty")
        val DEFAULT_PLAYER_COUNT = intPreferencesKey("default_player_count")
        val DEFAULT_CHAOS_FREQ = stringPreferencesKey("default_chaos_freq")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val TOKEN_SKIN = stringPreferencesKey("token_skin")
        val DICE_STYLE = stringPreferencesKey("dice_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val VICTORY_EFFECT = stringPreferencesKey("victory_effect")
        val PLAYER_AVATAR = stringPreferencesKey("player_avatar")
        val PROFILE_FRAME = stringPreferencesKey("profile_frame")
        val SAVED_MATCH_JSON = stringPreferencesKey("saved_match_json")
        val CHAOS_PRESETS_JSON = stringPreferencesKey("chaos_presets_json")
        val SELECTED_CHAOS_PRESET_ID = stringPreferencesKey("selected_chaos_preset_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val rawPresets = prefs[Keys.CHAOS_PRESETS_JSON]?.let { json ->
            runCatching { presetStoreAdapter.fromJson(json)?.presets }.getOrNull()
        }.orEmpty()
        val normalizedPresets = normalizePresets(rawPresets)
        val selectedId = prefs[Keys.SELECTED_CHAOS_PRESET_ID]
            ?.takeIf { id -> normalizedPresets.any { it.id == id } }
            ?: ChaosLabConfig.DEFAULT_PRESET_ID

        UserPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: false,
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.40f).coerceIn(0f, 1f),
            customMusicUri = prefs[Keys.CUSTOM_MUSIC_URI]?.takeIf { it.isNotBlank() },
            customMusicName = prefs[Keys.CUSTOM_MUSIC_NAME]?.takeIf { it.isNotBlank() },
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
                    ?: DiceStyle.ARCADE_GLOW,
                backgroundStyle = prefs[Keys.BACKGROUND_STYLE]?.let { runCatching { AppBackgroundStyle.valueOf(it) }.getOrNull() }
                    ?: AppBackgroundStyle.MIDNIGHT_NEON,
                victoryEffect = prefs[Keys.VICTORY_EFFECT]?.let { runCatching { VictoryEffectStyle.valueOf(it) }.getOrNull() }
                    ?: VictoryEffectStyle.NEON_FIREWORKS,
                avatar = prefs[Keys.PLAYER_AVATAR]?.let { runCatching { PlayerAvatar.valueOf(it) }.getOrNull() }
                    ?: PlayerAvatar.CYBER_ACE,
                profileFrame = prefs[Keys.PROFILE_FRAME]?.let { runCatching { ProfileFrame.valueOf(it) }.getOrNull() }
                    ?: ProfileFrame.NONE
            ),
            savedMatchJson = prefs[Keys.SAVED_MATCH_JSON],
            chaosPresets = normalizedPresets,
            selectedChaosPresetId = selectedId
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.dataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.dataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setCustomMusic(uri: String, displayName: String) {
        val cleanName = displayName.trim().ifBlank { "Custom MP3 Track" }.take(80)
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_MUSIC_URI] = uri
            prefs[Keys.CUSTOM_MUSIC_NAME] = cleanName
        }
    }

    suspend fun clearCustomMusic() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_MUSIC_URI)
            prefs.remove(Keys.CUSTOM_MUSIC_NAME)
        }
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

    suspend fun setBackgroundStyle(style: AppBackgroundStyle) {
        context.dataStore.edit { it[Keys.BACKGROUND_STYLE] = style.name }
    }

    suspend fun setVictoryEffect(style: VictoryEffectStyle) {
        context.dataStore.edit { it[Keys.VICTORY_EFFECT] = style.name }
    }

    suspend fun setAvatar(avatar: PlayerAvatar) {
        context.dataStore.edit { it[Keys.PLAYER_AVATAR] = avatar.name }
    }

    suspend fun setProfileFrame(frame: ProfileFrame) {
        context.dataStore.edit { it[Keys.PROFILE_FRAME] = frame.name }
    }

    suspend fun saveActiveMatchJson(json: String?) {
        context.dataStore.edit { prefs ->
            if (json == null) prefs.remove(Keys.SAVED_MATCH_JSON)
            else prefs[Keys.SAVED_MATCH_JSON] = json
        }
    }

    suspend fun selectChaosPreset(presetId: String) {
        context.dataStore.edit { it[Keys.SELECTED_CHAOS_PRESET_ID] = presetId }
    }

    suspend fun saveChaosPreset(preset: ChaosLabPreset) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CHAOS_PRESETS_JSON]?.let { json ->
                runCatching { presetStoreAdapter.fromJson(json)?.presets }.getOrNull()
            }.orEmpty()
            val cleaned = preset.copy(
                name = preset.name.trim().ifBlank { "Custom Chaos" }.take(28),
                config = preset.config.copy(
                    presetId = preset.id,
                    presetName = preset.name.trim().ifBlank { "Custom Chaos" }.take(28)
                )
            )
            val replaced = current.filterNot { it.id == cleaned.id } + cleaned
            val normalized = normalizePresets(replaced)
            prefs[Keys.CHAOS_PRESETS_JSON] = presetStoreAdapter.toJson(ChaosPresetStore(normalized))
            prefs[Keys.SELECTED_CHAOS_PRESET_ID] = cleaned.id
        }
    }

    suspend fun deleteChaosPreset(presetId: String) {
        if (presetId == ChaosLabConfig.DEFAULT_PRESET_ID) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CHAOS_PRESETS_JSON]?.let { json ->
                runCatching { presetStoreAdapter.fromJson(json)?.presets }.getOrNull()
            }.orEmpty()
            val filtered = normalizePresets(current.filterNot { it.id == presetId })
            prefs[Keys.CHAOS_PRESETS_JSON] = presetStoreAdapter.toJson(ChaosPresetStore(filtered))
            if (prefs[Keys.SELECTED_CHAOS_PRESET_ID] == presetId) {
                prefs[Keys.SELECTED_CHAOS_PRESET_ID] = ChaosLabConfig.DEFAULT_PRESET_ID
            }
        }
    }

    private fun normalizePresets(existing: List<ChaosLabPreset>): List<ChaosLabPreset> {
        val defaultPreset = UserPreferences.defaultFraolePreset()
        val customs = existing.filter { it.id != ChaosLabConfig.DEFAULT_PRESET_ID }
        return listOf(defaultPreset) + customs
    }
}

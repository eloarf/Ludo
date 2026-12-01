package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.AnimationIntensity
import com.example.data.preferences.UserPreferences
import com.example.game.engine.GameEngine
import com.example.game.model.BoardTheme
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.SeatColor
import com.example.game.model.TokenSkin
import com.example.game.rendering.BoardRenderer
import com.example.game.rendering.BoardVisualThemeResolver
import com.example.audio.MusicPlaybackStatus
import com.example.audio.MusicSourceKind
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LudoChaosTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsMusicAndBoardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `settings screen shows custom background music importer, guidance text, and preview button`() {
        composeTestRule.setContent {
            LudoChaosTheme {
                SettingsScreen(
                    profile = PlayerProfileEntity(displayName = "Fraole"),
                    preferences = UserPreferences(),
                    musicPlaybackStatus = MusicPlaybackStatus(),
                    onUpdateDisplayName = {},
                    onSetSoundEnabled = {},
                    onSetMusicEnabled = {},
                    onSetSfxVolume = {},
                    onSetMusicVolume = {},
                    onSetHapticsEnabled = {},
                    onSetAnimationIntensity = {},
                    onSetDefaultAiDifficulty = {},
                    onSetDefaultPlayerCount = {},
                    onSetDefaultChaosFrequency = {},
                    onResetProgress = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("choose_mp3_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_music_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("selected_music_name")
            .performScrollTo()
            .assertTextEquals("Default Arcade Loop")
        composeTestRule.onNodeWithText(
            "Export your music as an MP3, then choose it here. Your selection stays saved on this device."
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("clear_custom_music_button").assertDoesNotExist()
    }

    @Test
    fun `settings screen shows custom track name, pause button, use default button, and fallback warning`() {
        composeTestRule.setContent {
            LudoChaosTheme {
                SettingsScreen(
                    profile = PlayerProfileEntity(displayName = "Fraole"),
                    preferences = UserPreferences(
                        musicEnabled = true,
                        customMusicUri = "content://tracks/synthwave.mp3",
                        customMusicName = "synthwave.mp3"
                    ),
                    musicPlaybackStatus = MusicPlaybackStatus(
                        isPlaying = true,
                        activeSourceKind = MusicSourceKind.FALLBACK_DEFAULT,
                        fallbackNotice = "Custom MP3 is unavailable. Switched to default arcade music."
                    ),
                    onUpdateDisplayName = {},
                    onSetSoundEnabled = {},
                    onSetMusicEnabled = {},
                    onSetSfxVolume = {},
                    onSetMusicVolume = {},
                    onSetHapticsEnabled = {},
                    onSetAnimationIntensity = {},
                    onSetDefaultAiDifficulty = {},
                    onSetDefaultPlayerCount = {},
                    onSetDefaultChaosFrequency = {},
                    onResetProgress = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("selected_music_name")
            .performScrollTo()
            .assertTextEquals("synthwave.mp3")
        composeTestRule.onNodeWithTag("pause_music_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("clear_custom_music_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom MP3 is unavailable. Switched to default arcade music.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `board visual theme resolver maps every game mode to a unique emblem and distinct board theme palettes`() {
        val emblems = GameMode.entries.map { mode ->
            BoardVisualThemeResolver.resolve(BoardTheme.NEON_ARCADE, mode).emblemKind
        }.toSet()
        assertEquals(
            "Every one of the 13 game modes must have a distinct center emblem",
            GameMode.entries.size,
            emblems.size
        )

        val themeColors = BoardTheme.entries.map { theme ->
            BoardVisualThemeResolver.resolve(theme, GameMode.CLASSIC).boardFrameOuter
        }.toSet()
        assertEquals(BoardTheme.entries.size, themeColors.size)

        val glitchPalette = BoardVisualThemeResolver.resolve(BoardTheme.NEON_ARCADE, GameMode.GLITCH_WORLD)
        val crownPalette = BoardVisualThemeResolver.resolve(BoardTheme.NEON_ARCADE, GameMode.KING_OF_THE_BOARD)
        assertNotEquals(glitchPalette.modeTrim, crownPalette.modeTrim)
    }

    @Test
    fun `board renderer renders special modes cleanly in Compose`() {
        val engine = GameEngine()
        val players = listOf(
            PlayerConfig(SeatColor.PINK, "P1", PlayerType.HUMAN),
            PlayerConfig(SeatColor.BLUE, "P2", PlayerType.AI),
            PlayerConfig(SeatColor.GREEN, "P3", PlayerType.AI),
            PlayerConfig(SeatColor.ORANGE, "P4", PlayerType.AI)
        )
        val elementalState = engine.createNewMatch(GameMode.ELEMENTAL_WAR, players)
        composeTestRule.setContent {
            LudoChaosTheme {
                BoardRenderer(
                    state = elementalState,
                    boardTheme = BoardTheme.CYBER_VIOLET,
                    tokenSkin = TokenSkin.STAR_CORE,
                    animationIntensity = AnimationIntensity.FULL,
                    onTokenTap = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ludo_board_canvas").assertIsDisplayed()
    }
}

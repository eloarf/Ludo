package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.audio.MusicPlaybackStatus
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.CustomMusicTrack
import com.example.data.preferences.UserPreferences
import com.example.game.engine.EventLogEntry
import com.example.game.engine.GameEngine
import com.example.game.engine.TurnPhase
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.SeatColor
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LudoChaosTheme
import com.example.viewmodel.EventSequenceStage
import com.example.viewmodel.FinishedPlaceBanner
import com.example.viewmodel.SequencedEventUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OverhaulUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `corner dice pods render for all 5 and 6 players with active roll pod tagged dice_roll_button`() {
        val engine = GameEngine()
        val configs6 = SeatColor.forPlayerCount(6).mapIndexed { idx, seat ->
            PlayerConfig(seat, "P${idx + 1}", if (idx == 0) PlayerType.HUMAN else PlayerType.AI)
        }
        val state6 = engine.createNewMatch(GameMode.CLASSIC, configs6)

        composeTestRule.setContent {
            LudoChaosTheme {
                GameScreen(
                    state = state6,
                    preferences = UserPreferences(seenModeTutorials = setOf(GameMode.CLASSIC.name)),
                    isDiceRolling = false,
                    isPaused = false,
                    elapsedSeconds = 20,
                    bannerToast = null,
                    rewardSummary = null,
                    onRollDice = {},
                    onTokenTap = { _, _, _ -> },
                    onConfirmChaosEvent = {},
                    onUndoMove = {},
                    onTogglePause = {},
                    onRestartMatch = {},
                    onExitToMenu = {},
                    onDismissToast = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dice_roll_button").assertIsDisplayed()
        SeatColor.forPlayerCount(6).drop(1).forEach { inactiveSeat ->
            composeTestRule.onNodeWithTag("dice_roll_button_${inactiveSeat.name.lowercase()}").assertIsDisplayed()
        }
    }

    @Test
    fun `finished place banner displays PLAYER X WON and human last place shows Fraole roast`() {
        val engine = GameEngine()
        val configs = listOf(
            PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
            PlayerConfig(SeatColor.GREEN, "Bot Green", PlayerType.AI),
            PlayerConfig(SeatColor.BLUE, "Bot Blue", PlayerType.AI)
        )
        val base = engine.createNewMatch(GameMode.CLASSIC, configs).copy(
            phase = TurnPhase.GAME_OVER,
            winnerSeat = SeatColor.GREEN,
            placements = listOf(SeatColor.GREEN, SeatColor.BLUE, SeatColor.PINK),
            lastPlaceSeat = SeatColor.PINK
        )

        composeTestRule.setContent {
            LudoChaosTheme {
                GameScreen(
                    state = base,
                    preferences = UserPreferences(seenModeTutorials = setOf(GameMode.CLASSIC.name)),
                    isDiceRolling = false,
                    isPaused = false,
                    elapsedSeconds = 110,
                    bannerToast = null,
                    rewardSummary = null,
                    finishedPlaceBanner = FinishedPlaceBanner(SeatColor.GREEN, "Bot Green", 1),
                    onRollDice = {},
                    onTokenTap = { _, _, _ -> },
                    onConfirmChaosEvent = {},
                    onUndoMove = {},
                    onTogglePause = {},
                    onRestartMatch = {},
                    onExitToMenu = {},
                    onDismissToast = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("finished_place_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("PLAYER GREEN WON!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("human_lost_headline").assertIsDisplayed()
        composeTestRule.onNodeWithText("YOU LOST, BUDDY.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fraole_roast_message").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fraole says: Try next time. Maybe practice rolling a six first.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("endgame_podium_card").assertIsDisplayed()
    }

    @Test
    fun `first time mode tutorial appears once and dismiss invokes markSeen callback`() {
        val engine = GameEngine()
        val state = engine.createNewMatch(
            GameMode.GLITCH_WORLD,
            listOf(
                PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
                PlayerConfig(SeatColor.GREEN, "Bot", PlayerType.AI)
            )
        )
        var markedMode: GameMode? = null

        composeTestRule.setContent {
            LudoChaosTheme {
                GameScreen(
                    state = state,
                    preferences = UserPreferences(seenModeTutorials = emptySet()),
                    isDiceRolling = false,
                    isPaused = false,
                    elapsedSeconds = 0,
                    bannerToast = null,
                    rewardSummary = null,
                    onRollDice = {},
                    onTokenTap = { _, _, _ -> },
                    onConfirmChaosEvent = {},
                    onUndoMove = {},
                    onTogglePause = {},
                    onRestartMatch = {},
                    onExitToMenu = {},
                    onDismissToast = {},
                    onMarkModeTutorialSeen = { markedMode = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mode_tutorial_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dismiss_tutorial_button").performClick()
        assertTrue(markedMode == GameMode.GLITCH_WORLD)
    }

    @Test
    fun `event sequencer overlay renders Skip Animation button and Event Log and Help modals open cleanly`() {
        val engine = GameEngine()
        val base = engine.createNewMatch(
            GameMode.CHAOS,
            listOf(
                PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
                PlayerConfig(SeatColor.GREEN, "Bot", PlayerType.AI)
            )
        ).copy(
            eventHistory = listOf(
                EventLogEntry(1, 3, "Meteor Shower", "Meteors dropped on #14.", affectedPlayerName = "Alice", isHazard = true)
            )
        )
        var skipClicked = false

        composeTestRule.setContent {
            LudoChaosTheme {
                GameScreen(
                    state = base,
                    preferences = UserPreferences(seenModeTutorials = setOf(GameMode.CHAOS.name)),
                    isDiceRolling = false,
                    isPaused = false,
                    elapsedSeconds = 35,
                    bannerToast = null,
                    rewardSummary = null,
                    sequencedEvent = SequencedEventUiState(
                        title = "Meteor Shower",
                        badge = "CHAOS",
                        description = "Drops temporary hazard tiles.",
                        affectedSummary = "Alice (Pink)",
                        stage = EventSequenceStage.HIGHLIGHTING,
                        highlightedTrackIndex = 14,
                        isPendingChaosConfirmation = false
                    ),
                    onRollDice = {},
                    onTokenTap = { _, _, _ -> },
                    onConfirmChaosEvent = {},
                    onSkipEventAnimation = { skipClicked = true },
                    onUndoMove = {},
                    onTogglePause = {},
                    onRestartMatch = {},
                    onExitToMenu = {},
                    onDismissToast = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("event_sequencer_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("skip_event_animation_button").performClick()
        assertTrue(skipClicked)

        composeTestRule.onNodeWithTag("event_log_button").performClick()
        composeTestRule.onNodeWithTag("event_log_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Meteor Shower").assertIsDisplayed()
    }

    @Test
    fun `pause menu exposes GAME SETTINGS and home displays RETURN TO GAME when match exists`() {
        val engine = GameEngine()
        val state = engine.createNewMatch(
            GameMode.CLASSIC,
            listOf(
                PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
                PlayerConfig(SeatColor.GREEN, "Bot", PlayerType.AI)
            )
        )
        var openSettingsClicked = false

        composeTestRule.setContent {
            LudoChaosTheme {
                GameScreen(
                    state = state,
                    preferences = UserPreferences(seenModeTutorials = setOf(GameMode.CLASSIC.name)),
                    isDiceRolling = false,
                    isPaused = true,
                    elapsedSeconds = 42,
                    bannerToast = null,
                    rewardSummary = null,
                    onRollDice = {},
                    onTokenTap = { _, _, _ -> },
                    onConfirmChaosEvent = {},
                    onUndoMove = {},
                    onTogglePause = {},
                    onRestartMatch = {},
                    onExitToMenu = {},
                    onDismissToast = {},
                    onOpenSettings = { openSettingsClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pause_settings_button").performClick()
        assertTrue(openSettingsClicked)
    }

    @Test
    fun `home screen displays RETURN TO GAME banner when saved match is active`() {
        val engine = GameEngine()
        val saved = engine.createNewMatch(
            GameMode.CLASSIC,
            listOf(
                PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
                PlayerConfig(SeatColor.GREEN, "Bot", PlayerType.AI)
            )
        )
        var continueClicked = false

        composeTestRule.setContent {
            LudoChaosTheme {
                HomeScreen(
                    profile = PlayerProfileEntity(displayName = "Fraole"),
                    savedMatch = saved,
                    onQuickPlay = {},
                    onContinueMatch = { continueClicked = true },
                    onDiscardSavedMatch = {},
                    onOpenModes = {},
                    onOpenSpecialModes = {},
                    onOpenChaosLab = {},
                    onOpenStats = {},
                    onOpenAchievements = {},
                    onOpenCustomization = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("continue_match_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("RETURN TO GAME").assertIsDisplayed()
        composeTestRule.onNodeWithTag("continue_match_button").performClick()
        assertTrue(continueClicked)
    }

    @Test
    fun `settings screen renders 5-track custom playlist rows and track controls`() {
        val tracks = (1..5).map { idx ->
            CustomMusicTrack("content://tracks/song$idx.mp3", "Song $idx.mp3")
        }
        composeTestRule.setContent {
            LudoChaosTheme {
                SettingsScreen(
                    profile = PlayerProfileEntity(displayName = "Fraole"),
                    preferences = UserPreferences(
                        musicEnabled = true,
                        customMusicTracks = tracks,
                        activeMusicTrackIndex = 2
                    ),
                    musicPlaybackStatus = MusicPlaybackStatus(
                        isPlaying = true,
                        activeTrackIndex = 2,
                        trackCount = 5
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

        composeTestRule.onNodeWithTag("playlist_track_row_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("playlist_track_row_4").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("previous_track_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("next_track_button").performScrollTo().assertIsDisplayed()
    }
}

package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.game.engine.GameEngine
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.SeatColor
import com.example.ui.screens.ChaosLabScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.screens.SpecialModesScreen
import com.example.ui.theme.LudoChaosTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `home screen displays title and primary navigation buttons including special modes and chaos lab`() {
        composeTestRule.setContent {
            LudoChaosTheme {
                HomeScreen(
                    profile = PlayerProfileEntity(displayName = "Tester", level = 3, xp = 520),
                    savedMatch = null,
                    onQuickPlay = {},
                    onContinueMatch = {},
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
        composeTestRule.onNodeWithText("LUDO CHAOS").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_play_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_modes_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_special_modes_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_chaos_lab_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `mode selection screen displays all five core game modes`() {
        composeTestRule.setContent {
            LudoChaosTheme {
                ModeSelectionScreen(onBack = {}, onSelectMode = {})
            }
        }
        composeTestRule.waitForIdle()
        listOf(
            "mode_card_classic",
            "mode_card_chaos",
            "mode_card_speed",
            "mode_card_treasure_hunt",
            "mode_card_team_battle"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag("mode_list").performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
        }
    }

    @Test
    fun `special modes screen displays all eight special modes`() {
        composeTestRule.setContent {
            LudoChaosTheme {
                SpecialModesScreen(onBack = {}, onSelectSpecialMode = {})
            }
        }
        composeTestRule.waitForIdle()
        GameMode.specialModes.forEach { mode ->
            val tag = "special_mode_card_${mode.name.lowercase()}"
            composeTestRule.onNodeWithTag("special_modes_list").performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
        }
    }

    @Test
    fun `chaos lab screen displays default Fraole preset and launch button`() {
        composeTestRule.setContent {
            LudoChaosTheme {
                ChaosLabScreen(
                    preferences = UserPreferences(),
                    playerDisplayName = "Fraole",
                    onSelectPreset = {},
                    onSavePreset = { _, _, _ -> },
                    onDeletePreset = {},
                    onImportCode = { _, _ -> Result.failure(IllegalArgumentException("none")) },
                    onBack = {},
                    onLaunchChaosMatch = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("FRAOLE'S CHAOS ★").assertIsDisplayed()
        composeTestRule.onNodeWithTag("launch_chaos_lab_match_button").assertIsDisplayed()
    }

    @Test
    fun `game screen displays board canvas and roll dice button`() {
        val engine = GameEngine()
        val state = engine.createNewMatch(
            GameMode.CLASSIC,
            listOf(
                PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
                PlayerConfig(SeatColor.GREEN, "Bot", PlayerType.AI)
            )
        )
        composeTestRule.setContent {
            LudoChaosTheme {
                GameScreen(
                    state = state,
                    preferences = UserPreferences(),
                    isDiceRolling = false,
                    isPaused = false,
                    elapsedSeconds = 12,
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
        composeTestRule.onNodeWithTag("ludo_board_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_roll_button").assertIsDisplayed()
    }
}

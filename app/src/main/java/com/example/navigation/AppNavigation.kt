package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.SoundEffect
import com.example.audio.SoundManager
import com.example.game.engine.TurnPhase
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.ChaosLabScreen
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.SpecialModesScreen
import com.example.ui.screens.StatisticsScreen
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.StatisticsViewModel

object Routes {
    const val HOME = "home"
    const val MODES = "modes"
    const val SPECIAL_MODES = "special_modes"
    const val CHAOS_LAB = "chaos_lab"
    const val SETUP = "setup/{mode}"
    const val GAME = "game"
    const val STATS = "stats"
    const val ACHIEVEMENTS = "achievements"
    const val CUSTOMIZATION = "customization"
    const val SETTINGS = "settings"

    fun setupFor(mode: GameMode): String = "setup/${mode.name}"
}

@Composable
fun AppNavigation(
    homeViewModel: HomeViewModel,
    gameViewModel: GameViewModel,
    statisticsViewModel: StatisticsViewModel,
    soundManager: SoundManager
) {
    val navController = rememberNavController()
    val profile by homeViewModel.profile.collectAsStateWithLifecycle()
    val preferences by homeViewModel.preferences.collectAsStateWithLifecycle()
    val savedMatch by homeViewModel.savedMatchPreview.collectAsStateWithLifecycle()
    val activeGameState by gameViewModel.gameState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            val resumableMatch = activeGameState?.takeIf { it.phase != TurnPhase.GAME_OVER } ?: savedMatch
            HomeScreen(
                profile = profile,
                savedMatch = resumableMatch,
                onQuickPlay = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    val count = preferences.defaultPlayerCount.coerceIn(2, 6)
                    val seats = SeatColor.forPlayerCount(count)
                    val configs = seats.mapIndexed { idx, seat ->
                        PlayerConfig(
                            seat = seat,
                            name = if (idx == 0) profile.displayName else "${seat.defaultName} Bot",
                            type = if (idx == 0) PlayerType.HUMAN else PlayerType.AI,
                            aiDifficulty = preferences.defaultAiDifficulty
                        )
                    }
                    gameViewModel.startNewMatch(
                        mode = GameMode.CLASSIC,
                        playerConfigs = configs,
                        rulesConfig = RulesConfig(chaosFrequency = preferences.defaultChaosFrequency)
                    )
                    navController.navigate(Routes.GAME) {
                        launchSingleTop = true
                    }
                },
                onContinueMatch = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    if (gameViewModel.resumeActiveOrSavedMatch()) {
                        navController.navigate(Routes.GAME) {
                            launchSingleTop = true
                        }
                    }
                },
                onDiscardSavedMatch = {
                    gameViewModel.clearActiveMatch()
                    homeViewModel.discardSavedMatch()
                },
                onOpenModes = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.MODES)
                },
                onOpenSpecialModes = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.SPECIAL_MODES)
                },
                onOpenChaosLab = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.CHAOS_LAB)
                },
                onOpenStats = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.STATS)
                },
                onOpenAchievements = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.ACHIEVEMENTS)
                },
                onOpenCustomization = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.CUSTOMIZATION)
                },
                onOpenSettings = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.MODES) {
            ModeSelectionScreen(
                onBack = { navController.popBackStack() },
                onSelectMode = { mode ->
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.setupFor(mode))
                },
                onOpenSpecialModes = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.SPECIAL_MODES)
                },
                onOpenChaosLab = {
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.CHAOS_LAB)
                }
            )
        }

        composable(Routes.SPECIAL_MODES) {
            SpecialModesScreen(
                onBack = { navController.popBackStack() },
                onSelectSpecialMode = { mode ->
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    navController.navigate(Routes.setupFor(mode))
                }
            )
        }

        composable(Routes.CHAOS_LAB) {
            ChaosLabScreen(
                preferences = preferences,
                playerDisplayName = profile.displayName,
                onSelectPreset = { homeViewModel.selectChaosPreset(it) },
                onSavePreset = { name, cfg, existingId -> homeViewModel.saveChaosPreset(name, cfg, existingId) },
                onDeletePreset = { homeViewModel.deleteChaosPreset(it) },
                onImportCode = { code, name -> homeViewModel.importChaosCode(code, name) },
                onBack = { navController.popBackStack() },
                onLaunchChaosMatch = { configs, rules ->
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    gameViewModel.startNewMatch(GameMode.CHAOS, configs, rules)
                    navController.navigate(Routes.GAME) {
                        popUpTo(Routes.HOME)
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Routes.SETUP,
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { backStackEntry ->
            val modeName = backStackEntry.arguments?.getString("mode") ?: GameMode.CLASSIC.name
            val mode = runCatching { GameMode.valueOf(modeName) }.getOrDefault(GameMode.CLASSIC)
            SetupScreen(
                mode = mode,
                preferences = preferences,
                playerDisplayName = profile.displayName,
                onBack = { navController.popBackStack() },
                onStartMatch = { configs, rules ->
                    soundManager.play(SoundEffect.BUTTON_TAP)
                    gameViewModel.startNewMatch(mode, configs, rules)
                    navController.navigate(Routes.GAME) {
                        popUpTo(Routes.HOME)
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.GAME) {
            val state by gameViewModel.gameState.collectAsStateWithLifecycle()
            val isRolling by gameViewModel.isDiceRolling.collectAsStateWithLifecycle()
            val rollingTarget by gameViewModel.rollingTarget.collectAsStateWithLifecycle()
            val diceRollNonce by gameViewModel.diceRollNonce.collectAsStateWithLifecycle()
            val diceLandNonce by gameViewModel.diceLandNonce.collectAsStateWithLifecycle()
            val rushSeconds by gameViewModel.rushSecondsRemaining.collectAsStateWithLifecycle()
            val hopVisualState by gameViewModel.hopVisualState.collectAsStateWithLifecycle()
            val isAnimatingBoard by gameViewModel.isAnimatingBoard.collectAsStateWithLifecycle()
            val highlightedTrackIndex by gameViewModel.highlightedTrackIndex.collectAsStateWithLifecycle()
            val sequencedEvent by gameViewModel.sequencedEvent.collectAsStateWithLifecycle()
            val finishedPlaceBanner by gameViewModel.finishedPlaceBanner.collectAsStateWithLifecycle()
            val isPaused by gameViewModel.isPaused.collectAsStateWithLifecycle()
            val elapsed by gameViewModel.elapsedSeconds.collectAsStateWithLifecycle()
            val toast by gameViewModel.bannerToast.collectAsStateWithLifecycle()
            val rewards by gameViewModel.rewardSummary.collectAsStateWithLifecycle()

            GameScreen(
                state = state,
                preferences = preferences,
                isDiceRolling = isRolling,
                isPaused = isPaused,
                elapsedSeconds = elapsed,
                bannerToast = toast,
                rewardSummary = rewards,
                rollingTarget = rollingTarget,
                diceRollNonce = diceRollNonce,
                diceLandNonce = diceLandNonce,
                rushSecondsRemaining = rushSeconds,
                hopVisualState = hopVisualState,
                isAnimatingBoard = isAnimatingBoard,
                highlightedTrackIndex = highlightedTrackIndex,
                sequencedEvent = sequencedEvent,
                finishedPlaceBanner = finishedPlaceBanner,
                onRollDice = { gameViewModel.onHumanRollDice() },
                onTokenTap = { owner, tid, exactMove ->
                    gameViewModel.onHumanTokenTap(owner, tid, exactMove)
                },
                onUseAbility = { ownTok, oppSeat, oppTok ->
                    gameViewModel.onHumanUseAbility(ownTok, oppSeat, oppTok)
                },
                onUseSpecialAbility = { tokId ->
                    gameViewModel.onHumanUseSpecialAbility(tokId)
                },
                onConfirmChaosEvent = { gameViewModel.onConfirmChaosEvent() },
                onSkipEventAnimation = { gameViewModel.onSkipEventAnimation() },
                onDismissFinishedPlaceBanner = { gameViewModel.dismissFinishedPlaceBanner() },
                onMarkModeTutorialSeen = { mode -> homeViewModel.markModeTutorialSeen(mode.name) },
                onOpenSettings = {
                    gameViewModel.saveProgressSnapshotNow()
                    gameViewModel.setPaused(true)
                    navController.navigate(Routes.SETTINGS) {
                        launchSingleTop = true
                    }
                },
                onUndoMove = { gameViewModel.onUndoMove() },
                onTogglePause = { paused -> gameViewModel.setPaused(paused) },
                onRestartMatch = { gameViewModel.restartMatch() },
                onExitToMenu = {
                    gameViewModel.saveProgressSnapshotNow()
                    gameViewModel.setPaused(false)
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
                onDismissToast = { gameViewModel.clearBannerToast() }
            )
        }

        composable(Routes.STATS) {
            val modeStats by statisticsViewModel.modeStats.collectAsStateWithLifecycle()
            val history by statisticsViewModel.matchHistory.collectAsStateWithLifecycle()
            StatisticsScreen(
                profile = profile,
                preferences = preferences,
                modeStats = modeStats,
                matchHistory = history,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ACHIEVEMENTS) {
            val unlocked by statisticsViewModel.unlockedAchievements.collectAsStateWithLifecycle()
            AchievementsScreen(
                profile = profile,
                preferences = preferences,
                unlockedRecords = unlocked,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CUSTOMIZATION) {
            val unlocked by statisticsViewModel.unlockedAchievements.collectAsStateWithLifecycle()
            CustomizationScreen(
                profile = profile,
                preferences = preferences,
                unlockedAchievements = unlocked,
                onSelectBoardTheme = { homeViewModel.setBoardTheme(it) },
                onSelectTokenSkin = { homeViewModel.setTokenSkin(it) },
                onSelectDiceStyle = { homeViewModel.setDiceStyle(it) },
                onSelectBackgroundStyle = { homeViewModel.setBackgroundStyle(it) },
                onSelectVictoryEffect = { homeViewModel.setVictoryEffect(it) },
                onSelectAvatar = { homeViewModel.setAvatar(it) },
                onSelectProfileFrame = { homeViewModel.setProfileFrame(it) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            val playbackStatus by soundManager.playbackStatus.collectAsStateWithLifecycle()
            SettingsScreen(
                profile = profile,
                preferences = preferences,
                musicPlaybackStatus = playbackStatus,
                onUpdateDisplayName = { homeViewModel.updateDisplayName(it) },
                onSetSoundEnabled = { homeViewModel.setSoundEnabled(it) },
                onSetMusicEnabled = { homeViewModel.setMusicEnabled(it) },
                onSetSfxVolume = { homeViewModel.setSfxVolume(it) },
                onSetMusicVolume = { homeViewModel.setMusicVolume(it) },
                onSetCustomMusic = { uri, name -> homeViewModel.setCustomMusic(uri, name) },
                onAddCustomMusicTrack = { uri, name -> homeViewModel.addCustomMusicTrack(uri, name) },
                onRemoveCustomMusicTrack = { idx -> homeViewModel.removeCustomMusicTrack(idx) },
                onSelectCustomMusicTrack = { idx -> homeViewModel.selectCustomMusicTrack(idx) },
                onPreviousTrack = { soundManager.previousTrack(triggerPreviewIfStopped = false) },
                onNextTrack = { soundManager.nextTrack(triggerPreviewIfStopped = false) },
                onClearCustomMusic = { homeViewModel.clearCustomMusic() },
                onPreviewMusic = { soundManager.previewMusic() },
                onPauseMusic = { soundManager.pausePreviewOrMusic() },
                onStopPreviewIfActive = { soundManager.stopPreviewIfActive() },
                onClearMusicFallbackNotice = { soundManager.clearFallbackNotice() },
                onSetHapticsEnabled = { homeViewModel.setHapticsEnabled(it) },
                onSetAnimationIntensity = { homeViewModel.setAnimationIntensity(it) },
                onSetDefaultAiDifficulty = { homeViewModel.setDefaultAiDifficulty(it) },
                onSetDefaultPlayerCount = { homeViewModel.setDefaultPlayerCount(it) },
                onSetDefaultChaosFrequency = { homeViewModel.setDefaultChaosFrequency(it) },
                onResetProgress = { homeViewModel.resetAllProgress() },
                onBack = { navController.popBackStack() }
            )
        }
    }
}

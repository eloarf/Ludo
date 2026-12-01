package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.navigation.AppNavigation
import com.example.ui.theme.LudoChaosTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.StatisticsViewModel

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer = AppContainer(applicationContext)

        setContent {
            LudoChaosTheme {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        appContainer.gameRepository,
                        appContainer.preferencesRepository
                    )
                )
                val gameViewModel: GameViewModel = viewModel(
                    factory = GameViewModel.Factory(
                        appContainer.gameEngine,
                        appContainer.gameRepository,
                        appContainer.preferencesRepository,
                        appContainer.soundManager
                    )
                )
                val statisticsViewModel: StatisticsViewModel = viewModel(
                    factory = StatisticsViewModel.Factory(appContainer.gameRepository)
                )

                val prefs by homeViewModel.preferences.collectAsStateWithLifecycle()
                LaunchedEffect(
                    prefs.soundEnabled,
                    prefs.musicEnabled,
                    prefs.sfxVolume,
                    prefs.musicVolume,
                    prefs.customMusicUri
                ) {
                    appContainer.soundManager.soundEnabled = prefs.soundEnabled
                    appContainer.soundManager.sfxVolume = prefs.sfxVolume
                    appContainer.soundManager.musicVolume = prefs.musicVolume
                    appContainer.soundManager.customMusicUri = prefs.customMusicUri
                    appContainer.soundManager.musicEnabled = prefs.musicEnabled
                }

                AppNavigation(
                    homeViewModel = homeViewModel,
                    gameViewModel = gameViewModel,
                    statisticsViewModel = statisticsViewModel,
                    soundManager = appContainer.soundManager
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (::appContainer.isInitialized) {
            appContainer.soundManager.pauseAudio()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::appContainer.isInitialized) {
            appContainer.soundManager.resumeAudio()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::appContainer.isInitialized) {
            appContainer.soundManager.release()
        }
    }
}

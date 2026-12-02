package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.MusicTrackEntry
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

                LaunchedEffect(homeViewModel) {
                    appContainer.soundManager.setOnActiveTrackChangedListener { nextIdx ->
                        if (homeViewModel.preferences.value.effectiveActiveTrackIndex != nextIdx) {
                            homeViewModel.selectCustomMusicTrack(nextIdx)
                        }
                    }
                }

                LaunchedEffect(
                    prefs.soundEnabled,
                    prefs.musicEnabled,
                    prefs.sfxVolume,
                    prefs.musicVolume,
                    prefs.effectivePlaylist,
                    prefs.effectiveActiveTrackIndex
                ) {
                    appContainer.soundManager.soundEnabled = prefs.soundEnabled
                    appContainer.soundManager.sfxVolume = prefs.sfxVolume
                    appContainer.soundManager.musicVolume = prefs.musicVolume
                    appContainer.soundManager.setPlaylist(
                        tracks = prefs.effectivePlaylist.map { MusicTrackEntry(it.uri, it.displayName) },
                        selectedIndex = prefs.effectiveActiveTrackIndex
                    )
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

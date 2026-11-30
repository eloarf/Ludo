package com.example

import android.content.Context
import com.example.audio.SoundManager
import com.example.data.database.LudoDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.GameRepository
import com.example.game.engine.GameEngine

class AppContainer(context: Context) {
    private val database: LudoDatabase = LudoDatabase.getInstance(context)
    val gameRepository: GameRepository = GameRepository(database.ludoDao())
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)
    val soundManager: SoundManager = SoundManager(context)
    val gameEngine: GameEngine = GameEngine()
}

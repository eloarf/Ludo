package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove

interface AIPlayer {
    fun chooseMove(state: GameState): LegalMove?
    fun chooseLuckySevenToken(state: GameState): Int?
}

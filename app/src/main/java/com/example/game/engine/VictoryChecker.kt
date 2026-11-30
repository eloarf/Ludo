package com.example.game.engine

import com.example.game.rules.ModeRules
import com.example.game.rules.WinResult

object VictoryChecker {
    fun check(state: GameState, rules: ModeRules): WinResult? = rules.checkVictory(state)
}

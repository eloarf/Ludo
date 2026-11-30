package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.BoardSpec
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor

data class WinResult(
    val winnerSeat: SeatColor,
    val winnerTeamId: Int? = null,
    val reason: String
)

interface ModeRules {
    val boardSpec: BoardSpec
    fun canReleaseFromBase(rollTotal: Int, die1: Int, die2: Int?, config: RulesConfig): Boolean
    fun isSafeSquare(trackIndex: Int, config: RulesConfig): Boolean
    fun isTeammate(a: PlayerState, b: PlayerState): Boolean
    fun canCapture(attacker: PlayerState, defender: PlayerState, trackIndex: Int, config: RulesConfig): Boolean
    fun supportsUndo(config: RulesConfig): Boolean
    fun checkVictory(state: GameState): WinResult?
}

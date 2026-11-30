package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.BoardSpec
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig

data class WinResult(
    val seat: com.example.game.model.SeatColor,
    val winnerTeamId: Int? = null,
    val reason: String
)

interface ModeRules {
    val boardSpec: BoardSpec
    fun canReleaseFromBase(rollTotal: Int, die1: Int, die2: Int?, config: RulesConfig): Boolean
    fun isSafeSquare(trackIndex: Int, config: RulesConfig): Boolean
    fun isSafeSquare(trackIndex: Int, state: GameState): Boolean = isSafeSquare(trackIndex, state.rulesConfig)
    fun isTeammate(a: PlayerState, b: PlayerState): Boolean
    fun canCapture(attacker: PlayerState, defender: PlayerState, trackIndex: Int, config: RulesConfig): Boolean
    fun canCapture(attacker: PlayerState, defender: PlayerState, trackIndex: Int, state: GameState): Boolean =
        canCapture(attacker, defender, trackIndex, state.rulesConfig)
    fun supportsUndo(config: RulesConfig): Boolean
    fun checkVictory(state: GameState): WinResult?
}

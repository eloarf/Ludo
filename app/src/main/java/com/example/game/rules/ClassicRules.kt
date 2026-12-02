package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.BoardSpec
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig

open class ClassicRules : ModeRules {
    override val boardSpec: BoardSpec = BoardSpec.STANDARD

    override fun canReleaseFromBase(rollTotal: Int, die1: Int, die2: Int?, config: RulesConfig): Boolean {
        return die1 == 6 || die2 == 6
    }

    override fun isSafeSquare(trackIndex: Int, config: RulesConfig): Boolean {
        return config.safeSquaresEnabled && trackIndex in boardSpec.safeTrackIndices
    }

    override fun isSafeSquare(trackIndex: Int, state: GameState): Boolean {
        return state.rulesConfig.safeSquaresEnabled && trackIndex in state.boardSpec.safeTrackIndices
    }

    override fun isTeammate(a: PlayerState, b: PlayerState): Boolean = a.seat == b.seat

    override fun canCapture(attacker: PlayerState, defender: PlayerState, trackIndex: Int, config: RulesConfig): Boolean {
        if (defender.isEliminated || attacker.isEliminated) return false
        if (isTeammate(attacker, defender)) return false
        if (isSafeSquare(trackIndex, config)) return false
        return true
    }

    override fun canCapture(attacker: PlayerState, defender: PlayerState, trackIndex: Int, state: GameState): Boolean {
        if (defender.isEliminated || attacker.isEliminated || defender.isFinishedMatch) return false
        if (isTeammate(attacker, defender)) return false
        if (isSafeSquare(trackIndex, state)) return false
        return true
    }

    override fun supportsUndo(config: RulesConfig): Boolean = config.allowUndoInClassic

    override fun checkVictory(state: GameState): WinResult? {
        val spec = state.boardSpec
        val winner = state.activePlayers().firstOrNull { player ->
            state.tokensFor(player.seat).count { it.isFinished(spec) } >= spec.tokensPerPlayer
        } ?: return null
        return WinResult(
            seat = winner.seat,
            winnerTeamId = null,
            reason = "${winner.name} brought all ${spec.tokensPerPlayer} tokens home!"
        )
    }
}

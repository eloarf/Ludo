package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig
import com.example.game.model.TeamWinCondition

class TeamRules : ClassicRules() {
    override fun isTeammate(a: PlayerState, b: PlayerState): Boolean = a.teamId == b.teamId

    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun checkVictory(state: GameState): WinResult? {
        val teams = state.players.groupBy { it.teamId }
        for ((teamId, members) in teams) {
            val finishedFlags = members.map { member ->
                state.tokensFor(member.seat).count { it.isFinished(boardSpec) } >= boardSpec.tokensPerPlayer
            }
            val won = when (state.rulesConfig.teamWinCondition) {
                TeamWinCondition.BOTH_FINISH -> finishedFlags.all { it }
                TeamWinCondition.FIRST_FINISH -> finishedFlags.any { it }
            }
            if (won) {
                val leadSeat = members.firstOrNull { m ->
                    state.tokensFor(m.seat).count { it.isFinished(boardSpec) } >= boardSpec.tokensPerPlayer
                }?.seat ?: members.first().seat
                val teamLabel = if (teamId == 0) "Team Neon (Pink & Green)" else "Team Cyber (Blue & Orange)"
                return WinResult(
                    winnerSeat = leadSeat,
                    winnerTeamId = teamId,
                    reason = "$teamLabel claimed team victory!"
                )
            }
        }
        return null
    }
}

package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.RulesConfig
import com.example.game.model.TreasureWinCondition

class TreasureRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun checkVictory(state: GameState): WinResult? {
        val coinWinner = state.activePlayers().firstOrNull { it.coins >= state.rulesConfig.treasureTargetCoins }
        if (coinWinner != null) {
            return WinResult(
                seat = coinWinner.seat,
                winnerTeamId = null,
                reason = "${coinWinner.name} reached ${coinWinner.coins} coins!"
            )
        }
        if (state.rulesConfig.treasureWinCondition == TreasureWinCondition.COINS_OR_HOME) {
            val homeWinner = super.checkVictory(state)
            if (homeWinner != null) return homeWinner
        }
        return null
    }
}

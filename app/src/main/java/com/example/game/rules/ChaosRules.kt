package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.BoardTransformType
import com.example.game.model.ChaosVictoryCondition
import com.example.game.model.RulesConfig

open class ChaosRules : ClassicRules() {

    override fun isSafeSquare(trackIndex: Int, state: GameState): Boolean {
        val baseSafe = super.isSafeSquare(trackIndex, state.rulesConfig)
        val sanctuarySafe = state.transformedTiles.any {
            it.trackIndex == trackIndex && it.type == BoardTransformType.SAFE_SANCTUARY
        }
        return baseSafe || sanctuarySafe
    }

    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun checkVictory(state: GameState): WinResult? {
        val chaos = state.rulesConfig.chaosLab
        val active = state.activePlayers()

        // Elimination victory check (Last Player Standing or Hybrid)
        if (chaos.isEliminationEnabled && active.size == 1) {
            val survivor = active.first()
            return WinResult(
                seat = survivor.seat,
                winnerTeamId = null,
                reason = "${survivor.name} is the Last Player Standing!"
            )
        }

        // Standard home victory check (only when STANDARD_HOME or HYBRID)
        return when (chaos.victoryCondition) {
            ChaosVictoryCondition.LAST_PLAYER_STANDING -> null
            ChaosVictoryCondition.STANDARD_HOME, ChaosVictoryCondition.HYBRID -> super.checkVictory(state)
        }
    }
}

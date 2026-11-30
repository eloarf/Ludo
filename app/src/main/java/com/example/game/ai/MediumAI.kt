package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import kotlin.random.Random

class MediumAI(private val random: Random = Random.Default) : AIPlayer {
    override fun chooseMove(state: GameState): LegalMove? {
        val legal = state.legalMoves
        if (legal.isEmpty()) return null
        return legal.maxByOrNull { move ->
            MoveEvaluator.scoreMove(state, move, deepLookahead = false) + random.nextDouble(0.0, 6.0)
        }
    }

    override fun chooseLuckySevenToken(state: GameState): Int? {
        val spec = state.boardSpec
        val candidates = state.tokensFor(state.currentPlayer.seat)
            .filter { !it.isInBase() && !it.isFinished(spec) }
        return candidates.maxByOrNull { it.progress }?.id
    }

    override fun chooseAbilityUse(state: GameState): AbilityDecision? {
        return if (random.nextFloat() < 0.6f) MoveEvaluator.chooseStrategicChaosAbility(state) else null
    }

    override fun chooseSpecialAbilityUse(state: GameState): SpecialAbilityDecision? {
        return if (random.nextFloat() < 0.6f) MoveEvaluator.chooseStrategicSpecialAbility(state) else null
    }
}

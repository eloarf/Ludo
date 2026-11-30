package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import kotlin.random.Random

class MediumAI(private val random: Random = Random.Default) : AIPlayer {
    override fun chooseMove(state: GameState): LegalMove? {
        val legal = state.legalMoves
        if (legal.isEmpty()) return null
        // Score moves tactically with slight tie-breaking jitter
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
}

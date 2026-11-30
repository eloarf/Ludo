package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove

class HardAI : AIPlayer {
    override fun chooseMove(state: GameState): LegalMove? {
        val legal = state.legalMoves
        if (legal.isEmpty()) return null
        return legal.maxByOrNull { move ->
            MoveEvaluator.scoreMove(state, move, deepLookahead = true)
        }
    }

    override fun chooseLuckySevenToken(state: GameState): Int? {
        val spec = state.boardSpec
        val current = state.currentPlayer
        val candidates = state.tokensFor(current.seat)
            .filter { !it.isInBase() && !it.isFinished(spec) }
        if (candidates.isEmpty()) return null

        // Prefer a token that can finish within remaining lucky seven steps, otherwise furthest safe token
        val rem = state.luckySevenRemaining
        val canFinish = candidates.filter { spec.finishStep - it.progress <= rem }.maxByOrNull { it.progress }
        return (canFinish ?: candidates.maxByOrNull { it.progress })?.id
    }
}

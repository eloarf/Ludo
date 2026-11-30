package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import kotlin.random.Random

class EasyAI(private val random: Random = Random.Default) : AIPlayer {
    override fun chooseMove(state: GameState): LegalMove? {
        val legal = state.legalMoves
        if (legal.isEmpty()) return null
        val releaseMoves = legal.filter { it.fromProgress < 0 }
        if (releaseMoves.isNotEmpty() && random.nextFloat() < 0.45f) {
            return releaseMoves.random(random)
        }
        return legal.random(random)
    }

    override fun chooseLuckySevenToken(state: GameState): Int? {
        val spec = state.boardSpec
        val candidates = state.tokensFor(state.currentPlayer.seat)
            .filter { !it.isInBase() && !it.isFinished(spec) }
        return candidates.randomOrNull(random)?.id
    }

    override fun chooseAbilityUse(state: GameState): AbilityDecision? = null
    override fun chooseSpecialAbilityUse(state: GameState): SpecialAbilityDecision? = null
}

package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import com.example.game.model.SeatColor

data class AbilityDecision(
    val targetTokenId: Int? = null,
    val targetOpponentSeat: SeatColor? = null,
    val targetOpponentTokenId: Int? = null
)

data class SpecialAbilityDecision(
    val targetTokenId: Int? = null
)

interface AIPlayer {
    fun chooseMove(state: GameState): LegalMove?
    fun chooseLuckySevenToken(state: GameState): Int?
    fun chooseAbilityUse(state: GameState): AbilityDecision? = null
    fun chooseSpecialAbilityUse(state: GameState): SpecialAbilityDecision? = null
}

package com.example.game.engine

import com.example.game.model.MeteorTile
import com.example.game.model.PlayerState

object TurnManager {

    data class TurnAdvanceResult(
        val nextSeatIndex: Int,
        val updatedPlayers: List<PlayerState>,
        val updatedMeteors: List<MeteorTile>,
        val skippedEffects: List<EngineEffect>
    )

    fun advanceTurn(
        state: GameState,
        keepTurnForExtraRoll: Boolean
    ): TurnAdvanceResult {
        val players = state.players.toMutableList()
        val effects = mutableListOf<EngineEffect>()

        if (keepTurnForExtraRoll) {
            return TurnAdvanceResult(
                nextSeatIndex = state.currentSeatIndex,
                updatedPlayers = players,
                updatedMeteors = state.meteors,
                skippedEffects = effects
            )
        }

        // Clear consecutive sixes and reverse flag on the finishing player's turn
        val current = players[state.currentSeatIndex]
        players[state.currentSeatIndex] = current.copy(
            consecutiveSixes = 0,
            reverseNextTurn = false
        )

        var candidateIdx = (state.currentSeatIndex + 1) % players.size
        var attempts = 0
        while (attempts < players.size) {
            val candidate = players[candidateIdx]
            if (candidate.skipNextTurn) {
                players[candidateIdx] = candidate.copy(skipNextTurn = false)
                effects += EngineEffect.TurnSkipped(candidate.seat)
                candidateIdx = (candidateIdx + 1) % players.size
                attempts++
            } else {
                break
            }
        }

        // Tick down meteors when wrapping or every turn
        val nextMeteors = state.meteors
            .map { it.copy(turnsRemaining = it.turnsRemaining - 1) }
            .filter { it.turnsRemaining > 0 }

        return TurnAdvanceResult(
            nextSeatIndex = candidateIdx,
            updatedPlayers = players,
            updatedMeteors = nextMeteors,
            skippedEffects = effects
        )
    }
}

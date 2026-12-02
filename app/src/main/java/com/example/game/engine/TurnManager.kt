package com.example.game.engine

import com.example.game.model.MeteorTile
import com.example.game.model.PlayerState
import com.example.game.model.TransformedTile

object TurnManager {

    data class TurnAdvanceResult(
        val nextSeatIndex: Int,
        val updatedPlayers: List<PlayerState>,
        val updatedMeteors: List<MeteorTile>,
        val updatedTransformedTiles: List<TransformedTile>,
        val skippedEffects: List<EngineEffect>
    )

    fun advanceTurn(
        state: GameState,
        keepTurnForExtraRoll: Boolean
    ): TurnAdvanceResult {
        val players = state.players.toMutableList()
        val effects = mutableListOf<EngineEffect>()
        val current = players[state.currentSeatIndex]

        // Eliminated or match-finished players cannot keep an extra roll
        if (keepTurnForExtraRoll && current.isMatchActive) {
            return TurnAdvanceResult(
                nextSeatIndex = state.currentSeatIndex,
                updatedPlayers = players,
                updatedMeteors = state.meteors,
                updatedTransformedTiles = state.transformedTiles,
                skippedEffects = effects
            )
        }

        // Clear per-turn flags and tick down player cooldown/curse on the finishing player's turn
        players[state.currentSeatIndex] = current.copy(
            consecutiveSixes = 0,
            reverseNextTurn = false,
            abilityCooldownTurns = (current.abilityCooldownTurns - 1).coerceAtLeast(0),
            slowCurseTurns = (current.slowCurseTurns - 1).coerceAtLeast(0)
        )

        var candidateIdx = (state.currentSeatIndex + 1) % players.size
        var attempts = 0
        while (attempts < players.size * 2) {
            val candidate = players[candidateIdx]
            if (!candidate.isMatchActive) {
                candidateIdx = (candidateIdx + 1) % players.size
                attempts++
                continue
            }
            if (candidate.skipNextTurn) {
                players[candidateIdx] = candidate.copy(skipNextTurn = false)
                effects += EngineEffect.TurnSkipped(candidate.seat)
                // Only keep skipping if at least one other active unfinished player exists
                val otherActive = players.count { it.isMatchActive } > 1
                if (otherActive) {
                    candidateIdx = (candidateIdx + 1) % players.size
                    attempts++
                    continue
                }
            }
            break
        }

        // Tick down meteors and board transformations once per completed turn
        val nextMeteors = state.meteors
            .map { it.copy(turnsRemaining = it.turnsRemaining - 1) }
            .filter { it.turnsRemaining > 0 }

        val nextTransforms = state.transformedTiles
            .map { it.copy(turnsRemaining = it.turnsRemaining - 1) }
            .filter { it.turnsRemaining > 0 }

        return TurnAdvanceResult(
            nextSeatIndex = candidateIdx,
            updatedPlayers = players,
            updatedMeteors = nextMeteors,
            updatedTransformedTiles = nextTransforms,
            skippedEffects = effects
        )
    }
}

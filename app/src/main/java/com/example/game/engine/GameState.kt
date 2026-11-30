package com.example.game.engine

import com.example.game.events.PendingChaosEvent
import com.example.game.model.BoardSpec
import com.example.game.model.DiceRollResult
import com.example.game.model.GameMode
import com.example.game.model.MeteorTile
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.TokenState
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureTile
import com.squareup.moshi.JsonClass

enum class TurnPhase {
    WAITING_FOR_ROLL,
    CHOOSING_MOVE,
    PENDING_CHAOS_EVENT,
    DISTRIBUTING_LUCKY_SEVEN,
    GAME_OVER
}

@JsonClass(generateAdapter = true)
data class LegalMove(
    val tokenOwner: SeatColor,
    val tokenId: Int,
    val stepsToMove: Int,
    val fromProgress: Int,
    val toProgress: Int,
    val willCapture: Boolean = false,
    val willFinish: Boolean = false,
    val willCollectTreasure: Boolean = false,
    val isSpeedBoost: Boolean = false,
    val isReverse: Boolean = false
)

@JsonClass(generateAdapter = true)
data class GameSnapshot(
    val players: List<PlayerState>,
    val tokens: List<TokenState>,
    val currentSeatIndex: Int,
    val turnNumber: Int,
    val phase: TurnPhase,
    val lastRoll: DiceRollResult?,
    val consecutiveSixes: Int,
    val legalMoves: List<LegalMove>,
    val treasures: List<TreasureTile>,
    val meteors: List<MeteorTile>,
    val moveCount: Int
)

@JsonClass(generateAdapter = true)
data class GameState(
    val matchId: String,
    val mode: GameMode,
    val boardSpec: BoardSpec,
    val rulesConfig: RulesConfig,
    val players: List<PlayerState>,
    val tokens: List<TokenState>,
    val currentSeatIndex: Int = 0,
    val turnNumber: Int = 1,
    val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val lastRoll: DiceRollResult? = null,
    val consecutiveSixes: Int = 0,
    val legalMoves: List<LegalMove> = emptyList(),
    val pendingChaosEvent: PendingChaosEvent? = null,
    val luckySevenRemaining: Int = 0,
    val treasures: List<TreasureTile> = emptyList(),
    val meteors: List<MeteorTile> = emptyList(),
    val winnerSeat: SeatColor? = null,
    val winnerTeamId: Int? = null,
    val statusMessage: String = "Roll the dice to begin!",
    val turnCountSinceChaos: Int = 0,
    val moveCount: Int = 0,
    val startedAtMillis: Long = 0L,
    val undoStack: List<GameSnapshot> = emptyList()
) {
    val currentPlayer: PlayerState get() = players[currentSeatIndex]

    fun tokensFor(seat: SeatColor): List<TokenState> = tokens.filter { it.owner == seat }

    fun playerFor(seat: SeatColor): PlayerState = players.first { it.seat == seat }
}

sealed class EngineEffect {
    data class DiceRolled(val seat: SeatColor, val roll: DiceRollResult) : EngineEffect()
    data class TokenMoved(val owner: SeatColor, val tokenId: Int, val fromProgress: Int, val toProgress: Int) : EngineEffect()
    data class TokenCaptured(val attacker: SeatColor, val defender: SeatColor, val defenderTokenId: Int) : EngineEffect()
    data class ShieldBlockedCapture(val defender: SeatColor, val tokenId: Int) : EngineEffect()
    data class TokenEnteredHome(val owner: SeatColor, val tokenId: Int) : EngineEffect()
    data class TreasureCollected(val collector: SeatColor, val kind: TreasureKind, val coinDelta: Int) : EngineEffect()
    data class ChaosEventTriggered(val event: PendingChaosEvent) : EngineEffect()
    data class ChaosEventApplied(val event: PendingChaosEvent) : EngineEffect()
    data class MeteorHit(val owner: SeatColor, val tokenId: Int) : EngineEffect()
    data class ThreeSixesForfeit(val seat: SeatColor) : EngineEffect()
    data class TurnSkipped(val seat: SeatColor) : EngineEffect()
    data class MatchWon(val winnerSeat: SeatColor, val winnerTeamId: Int?) : EngineEffect()
}

data class EngineStepResult(
    val state: GameState,
    val effects: List<EngineEffect> = emptyList()
)

package com.example.game.model

import com.squareup.moshi.JsonClass

enum class SeatColor(
    val seatNumber: Int,
    val defaultName: String,
    val standardStartIndex: Int,
    val speedStartIndex: Int
) {
    PINK(seatNumber = 0, defaultName = "Pink", standardStartIndex = 0, speedStartIndex = 0),
    BLUE(seatNumber = 1, defaultName = "Blue", standardStartIndex = 13, speedStartIndex = 7),
    GREEN(seatNumber = 2, defaultName = "Green", standardStartIndex = 26, speedStartIndex = 14),
    ORANGE(seatNumber = 3, defaultName = "Orange", standardStartIndex = 39, speedStartIndex = 21),
    PURPLE(seatNumber = 4, defaultName = "Grape", standardStartIndex = 40, speedStartIndex = 28),
    YELLOW(seatNumber = 5, defaultName = "Lemon", standardStartIndex = 50, speedStartIndex = 35);

    companion object {
        fun forPlayerCount(count: Int): List<SeatColor> = when (count) {
            2 -> listOf(PINK, GREEN) // Opposite corners for balanced 1v1
            3 -> listOf(PINK, BLUE, GREEN) // Even 120° triangular arrangement
            4 -> listOf(PINK, BLUE, GREEN, ORANGE) // Traditional 4-player cross
            5 -> listOf(PINK, BLUE, GREEN, ORANGE, PURPLE) // Pentagonal 72° arrangement
            else -> listOf(PINK, BLUE, GREEN, ORANGE, PURPLE, YELLOW) // Hexagonal 60° arrangement
        }
    }
}

enum class PlayerType {
    HUMAN,
    AI
}

enum class AIDifficulty(val label: String, val description: String) {
    EASY("Easy", "Casual & unpredictable"),
    MEDIUM("Medium", "Tactical & alert"),
    HARD("Strategic", "Calculates risk, threats & modifiers")
}

@JsonClass(generateAdapter = true)
data class PlayerConfig(
    val seat: SeatColor,
    val name: String,
    val type: PlayerType,
    val aiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val teamId: Int = seat.seatNumber
)

@JsonClass(generateAdapter = true)
data class PlayerState(
    val seat: SeatColor,
    val name: String,
    val type: PlayerType,
    val aiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val teamId: Int = seat.seatNumber,
    val coins: Int = 0,
    val capturesMade: Int = 0,
    val tokensFinished: Int = 0,
    val skipNextTurn: Boolean = false,
    val reverseNextTurn: Boolean = false,
    val doubleDiceNextTurn: Boolean = false,
    val consecutiveSixes: Int = 0,
    val failedStartRolls: Int = 0,
    val livesRemaining: Int = 3,
    val isEliminated: Boolean = false,
    val isFinishedMatch: Boolean = false,
    val finishRank: Int? = null,
    val heldAbility: ChaosAbilityType? = null,
    val abilityCooldownTurns: Int = 0,
    val bonusDashSteps: Int = 0,
    val slowCurseTurns: Int = 0
) {
    val isAI: Boolean get() = type == PlayerType.AI
    val isMatchActive: Boolean get() = !isEliminated && !isFinishedMatch
}

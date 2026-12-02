package com.example.game.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BoardSpec(
    val isSpeedBoard: Boolean,
    val trackLength: Int,
    val maxTrackSteps: Int,
    val homeStretchLength: Int,
    val finishStep: Int,
    val tokensPerPlayer: Int,
    val safeTrackIndices: Set<Int>,
    val portalTrackIndices: List<Int> = emptyList(),
    val boostTrackIndices: Set<Int> = emptySet(),
    val playerCount: Int = 4,
    val seatStartIndices: Map<Int, Int> = emptyMap()
) {
    fun startIndexFor(seat: SeatColor): Int =
        seatStartIndices[seat.seatNumber]
            ?: if (isSpeedBoard) seat.speedStartIndex else seat.standardStartIndex

    companion object {
        val STANDARD = BoardSpec(
            isSpeedBoard = false,
            trackLength = 52,
            maxTrackSteps = 50, // 0..50 = 51 main-track squares
            homeStretchLength = 5, // 51..55 = 5 home-stretch squares
            finishStep = 56, // 56 = finished home triangle
            tokensPerPlayer = 4,
            safeTrackIndices = setOf(0, 8, 13, 21, 26, 34, 39, 47),
            portalTrackIndices = listOf(4, 17, 30, 43),
            boostTrackIndices = emptySet(),
            playerCount = 4,
            seatStartIndices = mapOf(0 to 0, 1 to 13, 2 to 26, 3 to 39)
        )

        val SPEED = BoardSpec(
            isSpeedBoard = true,
            trackLength = 28,
            maxTrackSteps = 26, // 0..26 = 27 main-track squares
            homeStretchLength = 3, // 27..29 = 3 home-stretch squares
            finishStep = 30, // 30 = finished home triangle
            tokensPerPlayer = 1,
            safeTrackIndices = setOf(0, 4, 7, 11, 14, 18, 21, 25),
            portalTrackIndices = emptyList(),
            boostTrackIndices = setOf(2, 9, 16, 23),
            playerCount = 4,
            seatStartIndices = mapOf(0 to 0, 1 to 7, 2 to 14, 3 to 21)
        )

        val LUDO_RUSH = STANDARD.copy(
            tokensPerPlayer = 2,
            boostTrackIndices = setOf(5, 18, 31, 44)
        )

        fun forMatch(mode: GameMode, playerCount: Int): BoardSpec {
            val isSpeed = mode == GameMode.SPEED
            val isRush = mode == GameMode.LUDO_RUSH
            val tokens = when {
                isSpeed -> 1
                isRush -> 2
                else -> 4
            }
            val count = playerCount.coerceIn(2, 6)

            // 2-player and 4-player matches use the classic/speed 4-arm cross geometry
            if (count == 2 || count == 4) {
                return when {
                    isSpeed -> SPEED.copy(playerCount = count)
                    isRush -> LUDO_RUSH.copy(playerCount = count)
                    else -> STANDARD.copy(playerCount = count)
                }
            }

            // 3-player (triangular), 5-player (pentagonal), 6-player (hexagonal) symmetric N-gon boards
            val stepsPerSector = when {
                isSpeed -> 7
                count == 3 -> 13
                else -> 10 // 5P -> 50 track tiles, 6P -> 60 track tiles
            }
            val trackLength = count * stepsPerSector
            val maxTrackSteps = trackLength - 2
            val homeStretchLength = if (isSpeed) 3 else 5
            val finishStep = maxTrackSteps + homeStretchLength + 1
            val seats = SeatColor.forPlayerCount(count)
            val startMap = seats.mapIndexed { idx, seat ->
                seat.seatNumber to (idx * stepsPerSector)
            }.toMap()

            val safeOffsets = if (isSpeed) listOf(0, 4) else if (count == 3) listOf(0, 8) else listOf(0, 6)
            val safeSet = seats.flatMap { seat ->
                val base = startMap.getValue(seat.seatNumber)
                safeOffsets.map { offset -> (base + offset) % trackLength }
            }.toSet()

            val portalList = if (isSpeed) {
                emptyList()
            } else {
                val offset = if (count == 3) 4 else 3
                seats.map { seat -> (startMap.getValue(seat.seatNumber) + offset) % trackLength }
            }

            val boostSet = if (isSpeed || isRush) {
                val offset = if (isSpeed) 2 else 4
                seats.map { seat -> (startMap.getValue(seat.seatNumber) + offset) % trackLength }.toSet()
            } else emptySet()

            return BoardSpec(
                isSpeedBoard = isSpeed,
                trackLength = trackLength,
                maxTrackSteps = maxTrackSteps,
                homeStretchLength = homeStretchLength,
                finishStep = finishStep,
                tokensPerPlayer = tokens,
                safeTrackIndices = safeSet,
                portalTrackIndices = portalList,
                boostTrackIndices = boostSet,
                playerCount = count,
                seatStartIndices = startMap
            )
        }
    }
}

enum class TreasureKind(
    val title: String,
    val coinDelta: Int,
    val isPenalty: Boolean
) {
    GOLD_CHEST("Gold Chest", 30, false),
    MYSTERY_GEM("Neon Gem", 50, false),
    JACKPOT_VAULT("Jackpot Vault", 75, false),
    CURSED_TRAP("Cursed Trap", -15, true)
}

@JsonClass(generateAdapter = true)
data class TreasureTile(
    val trackIndex: Int,
    val kind: TreasureKind,
    val collected: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MeteorTile(
    val trackIndex: Int,
    val turnsRemaining: Int
)

@JsonClass(generateAdapter = true)
data class TransformedTile(
    val trackIndex: Int,
    val type: BoardTransformType,
    val turnsRemaining: Int
)

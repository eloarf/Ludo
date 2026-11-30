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
    val boostTrackIndices: Set<Int> = emptySet()
) {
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
            boostTrackIndices = emptySet()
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
            boostTrackIndices = setOf(2, 9, 16, 23)
        )

        val LUDO_RUSH = STANDARD.copy(
            tokensPerPlayer = 2,
            boostTrackIndices = setOf(5, 18, 31, 44)
        )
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

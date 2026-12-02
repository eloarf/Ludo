package com.example.game.model

import com.squareup.moshi.JsonClass

enum class ChaosFrequency(val label: String, val turnsBetweenEvents: Int) {
    LOW("Every 4 turns", 4),
    MEDIUM("Every 3 turns", 3),
    HIGH("Every 2 turns", 2)
}

enum class TreasureWinCondition(val label: String) {
    COINS_OR_HOME("Coins Goal or All Home"),
    COINS_ONLY("Coins Goal Only")
}

enum class TeamWinCondition(val label: String) {
    BOTH_FINISH("Both Teammates Finish"),
    FIRST_FINISH("First Player Finishes")
}

@JsonClass(generateAdapter = true)
data class RulesConfig(
    val threeSixesRule: Boolean = true,
    val exactRollToFinish: Boolean = true,
    val extraRollOnSix: Boolean = true,
    val extraRollOnCapture: Boolean = true,
    val extraRollOnFinish: Boolean = true,
    val safeSquaresEnabled: Boolean = true,
    val allowUndoInClassic: Boolean = false,
    val chaosFrequency: ChaosFrequency = ChaosFrequency.HIGH,
    val chaosLab: ChaosLabConfig = ChaosLabConfig.fraolesDefault(),
    val speedBonusMovement: Boolean = true,
    val speedFastRelease: Boolean = true,
    val treasureTargetCoins: Int = 150,
    val treasureCaptureBounty: Boolean = true,
    val treasureWinCondition: TreasureWinCondition = TreasureWinCondition.COINS_OR_HOME,
    val teamWinCondition: TeamWinCondition = TeamWinCondition.BOTH_FINISH,
    val territoryTargetScore: Int = 25,
    val rushTurnSeconds: Int = 12,
    val rushSuddenDeathEnabled: Boolean = true,
    val seatElements: List<ElementType> = listOf(
        ElementType.FIRE,
        ElementType.WATER,
        ElementType.EARTH,
        ElementType.LIGHTNING,
        ElementType.LIGHTNING,
        ElementType.FIRE
    )
)

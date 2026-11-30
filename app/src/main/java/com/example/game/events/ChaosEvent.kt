package com.example.game.events

import com.example.game.model.BoardTransformType
import com.example.game.model.ChaosAbilityType
import com.example.game.model.SeatColor
import com.squareup.moshi.JsonClass

enum class ChaosEventType(
    val title: String,
    val badge: String
) {
    TELEPORT("Neon Teleport", "WARP"),
    SHIELD("Aegis Shield", "SHIELD"),
    TRAP("Stasis Trap", "TRAP"),
    SWAP("Quantum Swap", "SWAP"),
    DOUBLE_DICE("Double Dice", "2X DICE"),
    REVERSE("Reverse Polarity", "REVERSE"),
    LUCKY_SEVEN("Lucky Seven", "7 STEPS"),
    METEOR_SHOWER("Meteor Shower", "METEOR"),
    BOARD_TRANSFORM("Board Shift", "TRANSFORM"),
    GRANT_ABILITY("Ability Drop", "ABILITY"),
    SLOW_CURSE("Gravity Curse", "CURSE")
}

@JsonClass(generateAdapter = true)
data class PendingChaosEvent(
    val type: ChaosEventType,
    val title: String,
    val description: String,
    val affectedSeat: SeatColor,
    val targetTokenId: Int? = null,
    val secondarySeat: SeatColor? = null,
    val secondaryTokenId: Int? = null,
    val targetTrackIndex: Int? = null,
    val targetProgress: Int? = null,
    val meteorTrackIndices: List<Int> = emptyList(),
    val transformType: BoardTransformType? = null,
    val grantedAbility: ChaosAbilityType? = null
)

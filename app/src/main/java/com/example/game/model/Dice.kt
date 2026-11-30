package com.example.game.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DiceRollResult(
    val die1: Int,
    val die2: Int? = null,
    val isDoubleDice: Boolean = false
) {
    val total: Int get() = die1 + (die2 ?: 0)
    val hasSix: Boolean get() = die1 == 6 || die2 == 6
    val isPureSix: Boolean get() = die1 == 6 && die2 == null
}

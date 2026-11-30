package com.example.game.model

import com.squareup.moshi.JsonClass

enum class TokenZone {
    BASE,
    TRACK,
    HOME_STRETCH,
    FINISHED
}

@JsonClass(generateAdapter = true)
data class TokenState(
    val id: Int,
    val owner: SeatColor,
    val progress: Int = -1, // -1 = BASE, 0..maxTrackSteps = TRACK, maxTrackSteps+1..finishStep-1 = HOME_STRETCH, finishStep = FINISHED
    val shieldHitsRemaining: Int = 0
) {
    val hasShield: Boolean get() = shieldHitsRemaining > 0

    fun withShield(hits: Int = 1): TokenState = copy(shieldHitsRemaining = hits.coerceAtLeast(0))

    fun zone(spec: BoardSpec): TokenZone = when {
        progress < 0 -> TokenZone.BASE
        progress <= spec.maxTrackSteps -> TokenZone.TRACK
        progress < spec.finishStep -> TokenZone.HOME_STRETCH
        else -> TokenZone.FINISHED
    }

    fun isInBase(): Boolean = progress < 0

    fun isFinished(spec: BoardSpec): Boolean = progress >= spec.finishStep

    fun isOnMainTrack(spec: BoardSpec): Boolean = progress in 0..spec.maxTrackSteps

    fun isInHomeStretch(spec: BoardSpec): Boolean = progress in (spec.maxTrackSteps + 1) until spec.finishStep

    fun globalTrackIndex(spec: BoardSpec): Int? {
        if (!isOnMainTrack(spec)) return null
        val start = if (spec.isSpeedBoard) owner.speedStartIndex else owner.standardStartIndex
        return (start + progress) % spec.trackLength
    }
}

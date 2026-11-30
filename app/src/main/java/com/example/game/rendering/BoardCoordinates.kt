package com.example.game.rendering

import androidx.compose.ui.geometry.Offset
import com.example.game.model.BoardSpec
import com.example.game.model.SeatColor
import com.example.game.model.TokenState

object BoardCoordinates {

    // 52-cell clockwise outer loop on a 15x15 grid (col, row)
    val standardTrackCells: List<Pair<Int, Int>> = listOf(
        // 0..4: Pink start going up
        6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
        // 5..10: Left arm bottom going left
        5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        // 11: Blue turn-in
        0 to 7,
        // 12..17: Left arm top going right (13 = Blue start)
        0 to 6, 1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
        // 18..23: Top arm left going up
        6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
        // 24: Green turn-in
        7 to 0,
        // 25..30: Top arm right going down (26 = Green start)
        8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
        // 31..36: Right arm top going right
        9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
        // 37: Orange turn-in
        14 to 7,
        // 38..43: Right arm bottom going left (39 = Orange start)
        14 to 8, 13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
        // 44..49: Bottom arm right going down
        8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
        // 50: Pink turn-in
        7 to 14,
        // 51: Bottom-left corner
        6 to 14
    )

    // 28-cell clockwise outer loop on a 9x9 grid for Speed Mode
    val speedTrackCells: List<Pair<Int, Int>> = listOf(
        // 0..1: Pink start going up
        3 to 7, 3 to 6,
        // 2..4: Left bottom
        2 to 5, 1 to 5, 0 to 5,
        // 5: Blue turn-in
        0 to 4,
        // 6..8: Left top (7 = Blue start)
        0 to 3, 1 to 3, 2 to 3,
        // 9..11: Top left
        3 to 2, 3 to 1, 3 to 0,
        // 12: Green turn-in
        4 to 0,
        // 13..15: Top right (14 = Green start)
        5 to 0, 5 to 1, 5 to 2,
        // 16..18: Right top
        6 to 3, 7 to 3, 8 to 3,
        // 19: Orange turn-in
        8 to 4,
        // 20..22: Right bottom (21 = Orange start)
        8 to 5, 7 to 5, 6 to 5,
        // 23..25: Bottom right
        5 to 6, 5 to 7, 5 to 8,
        // 26: Pink turn-in
        4 to 8,
        // 27: Bottom-left corner
        3 to 8
    )

    fun gridSize(spec: BoardSpec): Int = if (spec.isSpeedBoard) 9 else 15

    fun cellCenterNormalized(col: Float, row: Float, gridSize: Int): Offset {
        return Offset((col + 0.5f) / gridSize.toFloat(), (row + 0.5f) / gridSize.toFloat())
    }

    fun trackTileNormalized(trackIndex: Int, spec: BoardSpec): Offset {
        val cells = if (spec.isSpeedBoard) speedTrackCells else standardTrackCells
        val (c, r) = cells[trackIndex.mod(cells.size)]
        return cellCenterNormalized(c.toFloat(), r.toFloat(), gridSize(spec))
    }

    fun baseSlotNormalized(seat: SeatColor, tokenId: Int, spec: BoardSpec): Offset {
        return if (spec.isSpeedBoard) {
            // 9x9 board: 3x3 corner bases, 1 token centered in corner base
            val (cx, cy) = when (seat) {
                SeatColor.PINK -> 1.0f to 7.0f
                SeatColor.BLUE -> 1.0f to 1.0f
                SeatColor.GREEN -> 7.0f to 1.0f
                SeatColor.ORANGE -> 7.0f to 7.0f
            }
            cellCenterNormalized(cx, cy, 9)
        } else {
            // 15x15 board: 6x6 corner bases with 4 distinct token slots
            val baseOrigin = when (seat) {
                SeatColor.PINK -> 0f to 9f
                SeatColor.BLUE -> 0f to 0f
                SeatColor.GREEN -> 9f to 0f
                SeatColor.ORANGE -> 9f to 9f
            }
            val localOffset = when (tokenId % 4) {
                0 -> 1.65f to 1.65f
                1 -> 3.35f to 1.65f
                2 -> 1.65f to 3.35f
                else -> 3.35f to 3.35f
            }
            cellCenterNormalized(baseOrigin.first + localOffset.first, baseOrigin.second + localOffset.second, 15)
        }
    }

    fun homeStretchNormalized(seat: SeatColor, stepIndex: Int, spec: BoardSpec): Offset {
        // stepIndex is 0..homeStretchLength-1
        return if (spec.isSpeedBoard) {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 4f to (7f - stepIndex)
                SeatColor.BLUE -> (1f + stepIndex) to 4f
                SeatColor.GREEN -> 4f to (1f + stepIndex)
                SeatColor.ORANGE -> (7f - stepIndex) to 4f
            }
            cellCenterNormalized(c, r, 9)
        } else {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 7f to (13f - stepIndex)
                SeatColor.BLUE -> (1f + stepIndex) to 7f
                SeatColor.GREEN -> 7f to (1f + stepIndex)
                SeatColor.ORANGE -> (13f - stepIndex) to 7f
            }
            cellCenterNormalized(c, r, 15)
        }
    }

    fun finishPositionNormalized(seat: SeatColor, spec: BoardSpec): Offset {
        return if (spec.isSpeedBoard) {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 4f to 4.28f
                SeatColor.BLUE -> 3.72f to 4f
                SeatColor.GREEN -> 4f to 3.72f
                SeatColor.ORANGE -> 4.28f to 4f
            }
            cellCenterNormalized(c, r, 9)
        } else {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 7f to 7.85f
                SeatColor.BLUE -> 6.15f to 7f
                SeatColor.GREEN -> 7f to 6.15f
                SeatColor.ORANGE -> 7.85f to 7f
            }
            cellCenterNormalized(c, r, 15)
        }
    }

    fun tokenNormalizedPosition(token: TokenState, spec: BoardSpec): Offset {
        return when {
            token.isInBase() -> baseSlotNormalized(token.owner, token.id, spec)
            token.isOnMainTrack(spec) -> {
                val idx = token.globalTrackIndex(spec) ?: 0
                trackTileNormalized(idx, spec)
            }
            token.isInHomeStretch(spec) -> {
                val homeStep = token.progress - (spec.maxTrackSteps + 1)
                homeStretchNormalized(token.owner, homeStep, spec)
            }
            else -> finishPositionNormalized(token.owner, spec)
        }
    }
}

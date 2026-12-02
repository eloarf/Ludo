package com.example.game.rendering

import androidx.compose.ui.geometry.Offset
import com.example.game.model.BoardSpec
import com.example.game.model.SeatColor
import com.example.game.model.TokenState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

    fun isRadialNGon(spec: BoardSpec): Boolean = spec.playerCount in listOf(3, 5, 6)

    fun gridSize(spec: BoardSpec): Int = when {
        spec.playerCount == 3 -> if (spec.isSpeedBoard) 13 else 17
        spec.playerCount == 5 -> if (spec.isSpeedBoard) 16 else 21
        spec.playerCount >= 6 -> if (spec.isSpeedBoard) 18 else 23
        spec.isSpeedBoard -> 9
        else -> 15
    }

    fun cellSizeNormalized(spec: BoardSpec): Float = 1f / gridSize(spec).toFloat()

    fun armAngleRad(seatIndex: Int, playerCount: Int): Double {
        val step = (2.0 * PI) / playerCount.toDouble()
        val base = when (playerCount) {
            3 -> PI * 5.0 / 6.0 // Bottom-Left (150°), Top (270°), Bottom-Right (30°)
            5 -> PI / 2.0       // Pentagonal upright: Bottom (90°), BL (162°), TL (234°), TR (306°), BR (18°)
            6 -> PI / 2.0       // Hexagonal: Bottom (90°), BL (150°), TL (210°), Top (270°), TR (330°), BR (30°)
            else -> PI / 2.0
        }
        return base + seatIndex * step
    }

    fun sectorIndexForSeat(seat: SeatColor, spec: BoardSpec): Int {
        val activeSeats = SeatColor.forPlayerCount(spec.playerCount)
        return activeSeats.indexOf(seat).coerceAtLeast(0)
    }

    private fun polarOffset(angleRad: Double, radius: Float, lateralOffset: Float = 0f): Offset {
        val ux = cos(angleRad).toFloat()
        val uy = sin(angleRad).toFloat()
        val px = -uy
        val py = ux
        return Offset(
            0.5f + ux * radius + px * lateralOffset,
            0.5f + uy * radius + py * lateralOffset
        )
    }

    private fun buildRadialTrackPositions(spec: BoardSpec): List<Offset> {
        val n = spec.playerCount.coerceIn(3, 6)
        val s = (spec.trackLength / n).coerceAtLeast(7)
        val cell = cellSizeNormalized(spec)
        val dLat = when (n) {
            3 -> cell * 1.02f
            5 -> cell * 0.96f
            else -> cell * 0.94f
        }
        val rTip = 0.452f
        val rOuterIn = 0.404f
        val rInnerArm = when {
            spec.isSpeedBoard -> 0.255f
            n == 3 -> 0.220f
            n == 5 -> 0.275f
            else -> 0.290f
        }
        val rBridge = when {
            spec.isSpeedBoard -> 0.205f
            n == 3 -> 0.178f
            n == 5 -> 0.222f
            else -> 0.236f
        }

        val bridgeCount = if (spec.isSpeedBoard) 1 else 2
        val inCount = (s - 2 - bridgeCount) / 2
        val outCount = (s - 2 - bridgeCount) - inCount

        val points = ArrayList<Offset>(n * s)
        for (k in 0 until n) {
            val thetaK = armAngleRad(k, n)
            val thetaNext = armAngleRad((k + 1) % n, n)
            val sectorSpan = (2.0 * PI) / n.toDouble()

            // 1. Inward along arm k's clockwise (+perp) lane
            for (i in 0 until inCount) {
                val frac = if (inCount <= 1) 0f else i.toFloat() / (inCount - 1).toFloat()
                val r = rOuterIn + (rInnerArm - rOuterIn) * frac
                points += polarOffset(thetaK, r, +dLat)
            }

            // 2. Smooth corner bridge between arm k and arm k+1
            for (b in 0 until bridgeCount) {
                val bAngle = if (bridgeCount == 1) {
                    thetaK + sectorSpan * 0.5
                } else {
                    thetaK + sectorSpan * (0.34 + 0.32 * b)
                }
                points += polarOffset(bAngle, rBridge, 0f)
            }

            // 3. Outward along arm (k+1)'s trailing (-perp) lane
            for (o in 0 until outCount) {
                val frac = if (outCount <= 1) 0f else o.toFloat() / (outCount - 1).toFloat()
                val r = rInnerArm + (rOuterIn - rInnerArm) * frac
                points += polarOffset(thetaNext, r, -dLat)
            }

            // 4. Turn-in tip for arm (k+1) and corner pre-start tip
            points += polarOffset(thetaNext, rTip, 0f)
            points += polarOffset(thetaNext, rTip, +dLat)
        }
        return points
    }

    fun cellCenterNormalized(col: Float, row: Float, gridSize: Int): Offset {
        return Offset((col + 0.5f) / gridSize.toFloat(), (row + 0.5f) / gridSize.toFloat())
    }

    fun trackTileNormalized(trackIndex: Int, spec: BoardSpec): Offset {
        if (isRadialNGon(spec)) {
            val pts = buildRadialTrackPositions(spec)
            return pts[trackIndex.mod(pts.size)]
        }
        val cells = if (spec.isSpeedBoard) speedTrackCells else standardTrackCells
        val (c, r) = cells[trackIndex.mod(cells.size)]
        return cellCenterNormalized(c.toFloat(), r.toFloat(), gridSize(spec))
    }

    fun radialBaseCenterNormalized(seat: SeatColor, spec: BoardSpec): Offset {
        val n = spec.playerCount.coerceIn(3, 6)
        val k = sectorIndexForSeat(seat, spec)
        val midAngle = armAngleRad(k, n) + PI / n.toDouble()
        val rBase = when (n) {
            3 -> 0.345f
            5 -> 0.392f
            else -> 0.398f
        }
        return polarOffset(midAngle, rBase, 0f)
    }

    fun baseSlotNormalized(seat: SeatColor, tokenId: Int, spec: BoardSpec): Offset {
        if (isRadialNGon(spec)) {
            val center = radialBaseCenterNormalized(seat, spec)
            if (spec.isSpeedBoard) return center
            val spread = when (spec.playerCount) {
                3 -> 0.040f
                5 -> 0.025f
                else -> 0.022f
            }
            val dx = if (tokenId % 2 == 0) -spread else spread
            val dy = if ((tokenId / 2) % 2 == 0) -spread else spread
            return Offset(center.x + dx, center.y + dy)
        }

        return if (spec.isSpeedBoard) {
            val (cx, cy) = when (seat) {
                SeatColor.PINK -> 1.0f to 7.0f
                SeatColor.BLUE -> 1.0f to 1.0f
                SeatColor.GREEN -> 7.0f to 1.0f
                SeatColor.ORANGE -> 7.0f to 7.0f
                SeatColor.PURPLE, SeatColor.YELLOW -> 4.0f to 4.0f
            }
            cellCenterNormalized(cx, cy, 9)
        } else {
            val baseOrigin = when (seat) {
                SeatColor.PINK -> 0f to 9f
                SeatColor.BLUE -> 0f to 0f
                SeatColor.GREEN -> 9f to 0f
                SeatColor.ORANGE -> 9f to 9f
                SeatColor.PURPLE, SeatColor.YELLOW -> 0f to 9f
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
        if (isRadialNGon(spec)) {
            val n = spec.playerCount.coerceIn(3, 6)
            val k = sectorIndexForSeat(seat, spec)
            val theta = armAngleRad(k, n)
            val rStart = 0.402f
            val rEnd = if (spec.isSpeedBoard) 0.245f else when (n) {
                3 -> 0.195f
                5 -> 0.215f
                else -> 0.228f
            }
            val count = (spec.homeStretchLength - 1).coerceAtLeast(1)
            val frac = stepIndex.toFloat() / count.toFloat()
            val r = rStart + (rEnd - rStart) * frac
            return polarOffset(theta, r, 0f)
        }

        return if (spec.isSpeedBoard) {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 4f to (7f - stepIndex)
                SeatColor.BLUE -> (1f + stepIndex) to 4f
                SeatColor.GREEN -> 4f to (1f + stepIndex)
                SeatColor.ORANGE -> (7f - stepIndex) to 4f
                SeatColor.PURPLE, SeatColor.YELLOW -> 4f to 4f
            }
            cellCenterNormalized(c, r, 9)
        } else {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 7f to (13f - stepIndex)
                SeatColor.BLUE -> (1f + stepIndex) to 7f
                SeatColor.GREEN -> 7f to (1f + stepIndex)
                SeatColor.ORANGE -> (13f - stepIndex) to 7f
                SeatColor.PURPLE, SeatColor.YELLOW -> 7f to (13f - stepIndex)
            }
            cellCenterNormalized(c, r, 15)
        }
    }

    fun finishPositionNormalized(seat: SeatColor, spec: BoardSpec): Offset {
        if (isRadialNGon(spec)) {
            val n = spec.playerCount.coerceIn(3, 6)
            val k = sectorIndexForSeat(seat, spec)
            val theta = armAngleRad(k, n)
            val rFinish = if (spec.isSpeedBoard) 0.105f else 0.098f
            return polarOffset(theta, rFinish, 0f)
        }

        return if (spec.isSpeedBoard) {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 4f to 4.28f
                SeatColor.BLUE -> 3.72f to 4f
                SeatColor.GREEN -> 4f to 3.72f
                SeatColor.ORANGE -> 4.28f to 4f
                SeatColor.PURPLE, SeatColor.YELLOW -> 4f to 4.28f
            }
            cellCenterNormalized(c, r, 9)
        } else {
            val (c, r) = when (seat) {
                SeatColor.PINK -> 7f to 7.85f
                SeatColor.BLUE -> 6.15f to 7f
                SeatColor.GREEN -> 7f to 6.15f
                SeatColor.ORANGE -> 7.85f to 7f
                SeatColor.PURPLE, SeatColor.YELLOW -> 7f to 7.85f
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

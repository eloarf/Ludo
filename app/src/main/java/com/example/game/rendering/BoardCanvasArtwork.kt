package com.example.game.rendering

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.engine.GameState
import com.example.game.engine.TurnPhase
import com.example.game.model.BoardSpec
import com.example.game.model.BoardTransformType
import com.example.game.model.DreamRuleType
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.SeatColor
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenSkin
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.ChocolateMilk
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.WarmCream
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal class BoardPathCache {
    val scratchPath = Path()
    val secondaryPath = Path()
}

internal fun DrawScope.drawTabletopCornerBases(
    spec: BoardSpec,
    cell: Float,
    palette: BoardVisualPalette,
    state: GameState,
    pulse: Float
) {
    if (BoardCoordinates.isRadialNGon(spec)) {
        drawRadialPocketBases(spec, cell, palette, state, pulse)
        return
    }

    val isSpeed = spec.isSpeedBoard
    val boxCells = if (isSpeed) 3f else 6f
    val cornerMap = listOf(
        SeatColor.BLUE to Offset(0f, 0f),
        SeatColor.GREEN to Offset(if (isSpeed) 6f * cell else 9f * cell, 0f),
        SeatColor.PINK to Offset(0f, if (isSpeed) 6f * cell else 9f * cell),
        SeatColor.ORANGE to Offset(if (isSpeed) 6f * cell else 9f * cell, if (isSpeed) 6f * cell else 9f * cell)
    )
    val boxPx = boxCells * cell
    val activeSeats = state.activePlayers().map { it.seat }.toSet()
    val currentTurnSeat = state.currentPlayer.seat

    for ((seat, origin) in cornerMap) {
        val accent = seatAccentColor(seat)
        val dark = seatDarkColor(seat)
        val isActiveSeat = seat in activeSeats
        val isCurrentTurn = seat == currentTurnSeat && state.phase != TurnPhase.GAME_OVER

        val boxTopLeft = origin + Offset(cell * 0.12f, cell * 0.12f)
        val boxSize = Size(boxPx - cell * 0.24f, boxPx - cell * 0.24f)
        val cornerRad = CornerRadius(cell * 0.65f, cell * 0.65f)

        // Warm chocolate drop shadow
        drawRoundRect(
            color = ChocolateDark.copy(alpha = 0.24f),
            topLeft = boxTopLeft + Offset(0f, cell * 0.08f),
            size = boxSize,
            cornerRadius = cornerRad
        )

        // Bubblegum / Candy corner pad
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = if (isActiveSeat) 0.90f else 0.22f),
                    dark.copy(alpha = if (isActiveSeat) 0.95f else 0.30f)
                ),
                start = boxTopLeft,
                end = boxTopLeft + Offset(boxSize.width, boxSize.height)
            ),
            topLeft = boxTopLeft,
            size = boxSize,
            cornerRadius = cornerRad
        )

        // Inner whipped-cream pocket card
        val inset = cell * 0.44f
        val innerTopLeft = boxTopLeft + Offset(inset, inset)
        val innerSize = Size(boxSize.width - inset * 2f, boxSize.height - inset * 2f)
        val innerRad = CornerRadius(cell * 0.44f, cell * 0.44f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(WarmCream, palette.tileSurfaceBottom)
            ),
            topLeft = innerTopLeft,
            size = innerSize,
            cornerRadius = innerRad
        )
        drawRoundRect(
            color = ChocolateMilk.copy(alpha = if (isActiveSeat) 0.45f else 0.15f),
            topLeft = innerTopLeft,
            size = innerSize,
            cornerRadius = innerRad,
            style = Stroke(width = cell * 0.04f)
        )

        // Candy sprinkle dots in corners
        if (!isSpeed && isActiveSeat) {
            val rivetOff = cell * 0.26f
            val rivets = listOf(
                boxTopLeft + Offset(rivetOff, rivetOff),
                boxTopLeft + Offset(boxSize.width - rivetOff, rivetOff),
                boxTopLeft + Offset(rivetOff, boxSize.height - rivetOff),
                boxTopLeft + Offset(boxSize.width - rivetOff, boxSize.height - rivetOff)
            )
            for (r in rivets) {
                drawCircle(color = Color.White.copy(alpha = 0.80f), radius = cell * 0.065f, center = r)
            }
        }

        // Active turn halo
        if (isCurrentTurn) {
            drawRoundRect(
                color = accent.copy(alpha = 0.38f + 0.35f * pulse),
                topLeft = boxTopLeft - Offset(cell * 0.05f, cell * 0.05f),
                size = Size(boxSize.width + cell * 0.10f, boxSize.height + cell * 0.10f),
                cornerRadius = cornerRad,
                style = Stroke(width = cell * 0.14f)
            )
        }
        drawRoundRect(
            color = if (isCurrentTurn) Color.White else ChocolateDark.copy(alpha = if (isActiveSeat) 0.72f else 0.25f),
            topLeft = boxTopLeft,
            size = boxSize,
            cornerRadius = cornerRad,
            style = Stroke(width = if (isCurrentTurn) cell * 0.09f else cell * 0.055f)
        )

        // Sculpted cream sockets inside the base
        val slotCount = state.boardSpec.tokensPerPlayer
        for (i in 0 until slotCount) {
            val slotNorm = BoardCoordinates.baseSlotNormalized(seat, i, state.boardSpec)
            val c = Offset(slotNorm.x * size.minDimension, slotNorm.y * size.minDimension)
            val sockR = cell * 0.50f
            drawCircle(
                color = ChocolateDark.copy(alpha = 0.22f),
                radius = sockR,
                center = c + Offset(0f, cell * 0.04f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.52f)),
                    center = c,
                    radius = sockR
                ),
                radius = sockR,
                center = c
            )
            drawCircle(
                color = dark.copy(alpha = if (isActiveSeat) 0.75f else 0.28f),
                radius = sockR,
                center = c,
                style = Stroke(width = cell * 0.055f)
            )
        }
    }
}

private fun DrawScope.drawRadialPocketBases(
    spec: BoardSpec,
    cell: Float,
    palette: BoardVisualPalette,
    state: GameState,
    pulse: Float
) {
    val boardSide = size.minDimension
    val activeSeats = state.activePlayers().map { it.seat }.toSet()
    val matchSeats = SeatColor.forPlayerCount(spec.playerCount)
    val currentTurnSeat = state.currentPlayer.seat
    val pocketRadius = when (spec.playerCount) {
        3 -> boardSide * 0.105f
        5 -> boardSide * 0.075f
        else -> boardSide * 0.068f
    }

    for (seat in matchSeats) {
        val accent = seatAccentColor(seat)
        val dark = seatDarkColor(seat)
        val isActiveSeat = seat in activeSeats
        val isCurrentTurn = seat == currentTurnSeat && state.phase != TurnPhase.GAME_OVER
        val centerNorm = BoardCoordinates.radialBaseCenterNormalized(seat, spec)
        val center = Offset(centerNorm.x * boardSide, centerNorm.y * boardSide)

        // Drop shadow
        drawCircle(
            color = ChocolateDark.copy(alpha = 0.24f),
            radius = pocketRadius,
            center = center + Offset(0f, cell * 0.08f)
        )
        // Outer candy ring
        drawCircle(
            brush = Brush.linearGradient(
                listOf(
                    accent.copy(alpha = if (isActiveSeat) 0.92f else 0.25f),
                    dark.copy(alpha = if (isActiveSeat) 0.95f else 0.30f)
                )
            ),
            radius = pocketRadius,
            center = center
        )
        // Inner warm cream pocket
        drawCircle(
            brush = Brush.verticalGradient(listOf(WarmCream, palette.tileSurfaceBottom)),
            radius = pocketRadius * 0.80f,
            center = center
        )
        if (isCurrentTurn) {
            drawCircle(
                color = accent.copy(alpha = 0.40f + 0.35f * pulse),
                radius = pocketRadius * 1.12f,
                center = center,
                style = Stroke(width = cell * 0.14f)
            )
        }
        drawCircle(
            color = if (isCurrentTurn) Color.White else ChocolateDark.copy(alpha = 0.72f),
            radius = pocketRadius,
            center = center,
            style = Stroke(width = if (isCurrentTurn) cell * 0.09f else cell * 0.055f)
        )

        val sockR = if (spec.isSpeedBoard) pocketRadius * 0.45f else pocketRadius * 0.25f
        for (i in 0 until spec.tokensPerPlayer) {
            val slotNorm = BoardCoordinates.baseSlotNormalized(seat, i, spec)
            val c = Offset(slotNorm.x * boardSide, slotNorm.y * boardSide)
            drawCircle(
                color = accent.copy(alpha = 0.28f),
                radius = sockR,
                center = c
            )
            drawCircle(
                color = dark.copy(alpha = 0.70f),
                radius = sockR,
                center = c,
                style = Stroke(width = cell * 0.05f)
            )
        }
    }
}

internal fun DrawScope.drawIllustratedTrackTile(
    center: Offset,
    nextCenter: Offset,
    cell: Float,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    highlightColor: Color,
    isEmphasized: Boolean,
    isSafe: Boolean,
    isBoost: Boolean,
    isPortal: Boolean,
    startOwner: SeatColor?,
    zoneOwner: SeatColor?,
    isCrownZone: Boolean,
    specialKind: SpecialTileKind?,
    transformType: BoardTransformType?,
    dreamRule: DreamRuleType,
    pulse: Float,
    paths: BoardPathCache
) {
    val tileSide = cell * 0.90f
    val topLeft = Offset(center.x - tileSide / 2f, center.y - tileSide / 2f)
    val tileSize = Size(tileSide, tileSide)
    val rad = CornerRadius(cell * 0.22f, cell * 0.22f)

    // 1. Soft cocoa tabletop tile shadow
    drawRoundRect(
        color = ChocolateDark.copy(alpha = 0.22f),
        topLeft = topLeft + Offset(0f, cell * 0.055f),
        size = tileSize,
        cornerRadius = rad
    )

    // 2. Frosted cream / candy gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = topLeft.y,
            endY = topLeft.y + tileSide
        ),
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = rad
    )

    // 3. Soft cream top highlight
    drawRoundRect(
        color = highlightColor,
        topLeft = topLeft + Offset(cell * 0.06f, cell * 0.04f),
        size = Size(tileSide - cell * 0.12f, tileSide * 0.26f),
        cornerRadius = CornerRadius(cell * 0.14f, cell * 0.14f)
    )

    // 4. Crisp chocolate/accent rim
    drawRoundRect(
        color = borderColor,
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = rad,
        style = Stroke(width = if (isEmphasized) cell * 0.065f else cell * 0.045f)
    )

    // 5. Tile artwork / emblem
    if (startOwner != null) {
        val dirAngle = atan2(nextCenter.y - center.y, nextCenter.x - center.x)
        drawDirectionalChevron(
            center = center,
            radius = cell * 0.24f,
            angleRad = dirAngle,
            color = Color.White.copy(alpha = 0.95f),
            strokeWidth = cell * 0.075f,
            path = paths.scratchPath
        )
    } else if (isSafe) {
        drawCircle(
            color = GoldCoin.copy(alpha = 0.22f),
            radius = cell * 0.30f,
            center = center
        )
        drawCircle(
            color = GoldCoin.copy(alpha = 0.85f),
            radius = cell * 0.30f,
            center = center,
            style = Stroke(width = cell * 0.038f)
        )
        drawStarPath(center, cell * 0.21f, GoldCoin, paths.scratchPath)
    }

    if (isBoost || transformType == BoardTransformType.HYPER_BOOST) {
        val dirAngle = atan2(nextCenter.y - center.y, nextCenter.x - center.x)
        val bColor = if (transformType != null) LimeGreen else ElectricBlue
        val dx = cos(dirAngle) * cell * 0.09f
        val dy = sin(dirAngle) * cell * 0.09f
        drawDirectionalChevron(center - Offset(dx, dy), cell * 0.18f, dirAngle, bColor, cell * 0.06f, paths.scratchPath)
        drawDirectionalChevron(center + Offset(dx, dy), cell * 0.18f, dirAngle, ChocolateDark, cell * 0.04f, paths.scratchPath)
    }

    if (isPortal) {
        drawPortalSwirl(center, cell * 0.28f, NeonPink, NeonPurple, pulse)
    }

    if (zoneOwner != null || isCrownZone) {
        val zColor = zoneOwner?.let { seatAccentColor(it) } ?: GoldCoin
        if (isCrownZone) {
            drawCrownGlyph(center, cell * 0.27f, GoldCoin, paths.scratchPath)
            drawCircle(
                color = GoldCoin.copy(alpha = 0.45f + 0.4f * pulse),
                radius = cell * 0.36f,
                center = center,
                style = Stroke(width = cell * 0.045f)
            )
        } else {
            drawDiamondPath(center, cell * 0.23f, zColor.copy(alpha = 0.90f), paths.scratchPath)
        }
    }

    when (specialKind) {
        SpecialTileKind.GLITCH_VOID -> {
            val d = cell * 0.22f
            drawLine(NeonPink, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), strokeWidth = cell * 0.065f, cap = StrokeCap.Round)
            drawLine(NeonPink, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), strokeWidth = cell * 0.065f, cap = StrokeCap.Round)
        }
        SpecialTileKind.WORMHOLE_ALPHA,
        SpecialTileKind.WORMHOLE_BETA,
        SpecialTileKind.GLITCH_PORTAL,
        SpecialTileKind.SPIRIT_GATE -> {
            val inner = if (specialKind == SpecialTileKind.WORMHOLE_BETA) GoldCoin else Color.White
            drawPortalSwirl(center, cell * 0.28f, borderColor, inner, pulse)
        }
        SpecialTileKind.GRAVITY_WELL -> {
            drawCircle(color = ArcadeOrange.copy(alpha = 0.45f + 0.35f * pulse), radius = cell * 0.30f, center = center, style = Stroke(width = cell * 0.05f))
            drawCircle(color = ArcadeOrange, radius = cell * 0.13f, center = center)
        }
        SpecialTileKind.HAUNTED_GHOST -> {
            drawCircle(color = Color(0xFF9C4DFF).copy(alpha = 0.45f + 0.35f * pulse), radius = cell * 0.26f, center = center)
            drawCircle(color = Color.White, radius = cell * 0.12f, center = center - Offset(0f, cell * 0.03f))
            drawCircle(color = ChocolateDark, radius = cell * 0.035f, center = center - Offset(cell * 0.045f, cell * 0.04f))
            drawCircle(color = ChocolateDark, radius = cell * 0.035f, center = center + Offset(cell * 0.045f, -cell * 0.04f))
        }
        SpecialTileKind.GLITCH_UNSTABLE -> {
            val w = cell * 0.22f
            drawLine(NeonPink, Offset(center.x - w, center.y - cell * 0.08f), Offset(center.x + w, center.y - cell * 0.08f), strokeWidth = cell * 0.05f)
            drawLine(ElectricBlue, Offset(center.x - w * 0.7f, center.y + cell * 0.08f), Offset(center.x + w, center.y + cell * 0.08f), strokeWidth = cell * 0.05f)
        }
        SpecialTileKind.HOLY_GROUND -> {
            val arm = cell * 0.20f
            drawLine(LimeGreen, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), strokeWidth = cell * 0.06f, cap = StrokeCap.Round)
            drawLine(LimeGreen, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), strokeWidth = cell * 0.06f, cap = StrokeCap.Round)
        }
        SpecialTileKind.DREAM_NODE -> {
            val activeShift = dreamRule == DreamRuleType.DREAM_SHIFT
            drawDiamondPath(center, cell * 0.22f, borderColor.copy(alpha = if (activeShift) 0.95f else 0.6f), paths.scratchPath)
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = cell * 0.07f, center = center)
        }
        else -> Unit
    }
}

internal fun DrawScope.drawHomeLaneTile(
    center: Offset,
    cell: Float,
    seat: SeatColor,
    angleRad: Float,
    paths: BoardPathCache
) {
    val accent = seatAccentColor(seat)
    val dark = seatDarkColor(seat)
    val tileSide = cell * 0.88f
    val topLeft = Offset(center.x - tileSide / 2f, center.y - tileSide / 2f)
    val rad = CornerRadius(cell * 0.20f, cell * 0.20f)

    drawRoundRect(
        color = ChocolateDark.copy(alpha = 0.22f),
        topLeft = topLeft + Offset(0f, cell * 0.05f),
        size = Size(tileSide, tileSide),
        cornerRadius = rad
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.78f), dark.copy(alpha = 0.88f))
        ),
        topLeft = topLeft,
        size = Size(tileSide, tileSide),
        cornerRadius = rad
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.32f),
        topLeft = topLeft + Offset(cell * 0.06f, cell * 0.04f),
        size = Size(tileSide - cell * 0.12f, tileSide * 0.25f),
        cornerRadius = CornerRadius(cell * 0.1f, cell * 0.1f)
    )
    drawRoundRect(
        color = ChocolateDark.copy(alpha = 0.65f),
        topLeft = topLeft,
        size = Size(tileSide, tileSide),
        cornerRadius = rad,
        style = Stroke(width = cell * 0.045f)
    )
    drawDirectionalChevron(
        center = center,
        radius = cell * 0.18f,
        angleRad = angleRad,
        color = Color.White.copy(alpha = 0.88f),
        strokeWidth = cell * 0.055f,
        path = paths.scratchPath
    )
}

internal fun DrawScope.drawCenterHomeIllustration(
    spec: BoardSpec,
    cell: Float,
    palette: BoardVisualPalette,
    pulse: Float,
    paths: BoardPathCache
) {
    if (BoardCoordinates.isRadialNGon(spec)) {
        drawRadialCenterPolygon(spec, cell, palette, pulse, paths)
        return
    }

    val isSpeed = spec.isSpeedBoard
    val startCell = if (isSpeed) 4f else 6f
    val spanCells = if (isSpeed) 1f else 3f
    val left = startCell * cell
    val top = startCell * cell
    val side = spanCells * cell
    val right = left + side
    val bottom = top + side
    val cx = left + side / 2f
    val cy = top + side / 2f
    val center = Offset(cx, cy)

    val triangles = listOf(
        SeatColor.BLUE to listOf(Offset(left, top), Offset(left, bottom), center),
        SeatColor.GREEN to listOf(Offset(left, top), Offset(right, top), center),
        SeatColor.ORANGE to listOf(Offset(right, top), Offset(right, bottom), center),
        SeatColor.PINK to listOf(Offset(left, bottom), Offset(right, bottom), center)
    )
    for ((seat, pts) in triangles) {
        val accent = seatAccentColor(seat)
        val dark = seatDarkColor(seat)
        paths.scratchPath.reset()
        paths.scratchPath.moveTo(pts[0].x, pts[0].y)
        paths.scratchPath.lineTo(pts[1].x, pts[1].y)
        paths.scratchPath.lineTo(pts[2].x, pts[2].y)
        paths.scratchPath.close()
        drawPath(
            paths.scratchPath,
            brush = Brush.radialGradient(
                colors = listOf(accent, dark),
                center = center,
                radius = side * 0.78f
            )
        )
        drawPath(paths.scratchPath, color = ChocolateDark, style = Stroke(width = cell * 0.045f))
    }

    drawRect(
        color = palette.modeTrim,
        topLeft = Offset(left, top),
        size = Size(side, side),
        style = Stroke(width = cell * 0.06f)
    )

    drawCenterModeMedallion(center, side * 0.30f, cell, palette, pulse, paths)
}

private fun DrawScope.drawRadialCenterPolygon(
    spec: BoardSpec,
    cell: Float,
    palette: BoardVisualPalette,
    pulse: Float,
    paths: BoardPathCache
) {
    val n = spec.playerCount.coerceIn(3, 6)
    val boardSide = size.minDimension
    val center = Offset(boardSide * 0.5f, boardSide * 0.5f)
    val outerR = if (spec.isSpeedBoard) boardSide * 0.145f else boardSide * 0.155f
    val halfStep = PI / n.toDouble()
    val seats = SeatColor.forPlayerCount(n)

    for (k in 0 until n) {
        val seat = seats[k]
        val theta = BoardCoordinates.armAngleRad(k, n)
        val v1Angle = theta - halfStep
        val v2Angle = theta + halfStep
        val p1 = Offset(center.x + (cos(v1Angle) * outerR).toFloat(), center.y + (sin(v1Angle) * outerR).toFloat())
        val p2 = Offset(center.x + (cos(v2Angle) * outerR).toFloat(), center.y + (sin(v2Angle) * outerR).toFloat())

        val accent = seatAccentColor(seat)
        val dark = seatDarkColor(seat)
        paths.scratchPath.reset()
        paths.scratchPath.moveTo(p1.x, p1.y)
        paths.scratchPath.lineTo(p2.x, p2.y)
        paths.scratchPath.lineTo(center.x, center.y)
        paths.scratchPath.close()
        drawPath(
            paths.scratchPath,
            brush = Brush.radialGradient(listOf(accent, dark), center = center, radius = outerR)
        )
        drawPath(paths.scratchPath, color = ChocolateDark, style = Stroke(width = cell * 0.045f))
    }

    drawCenterModeMedallion(center, outerR * 0.48f, cell, palette, pulse, paths)
}

private fun DrawScope.drawCenterModeMedallion(
    center: Offset,
    medR: Float,
    cell: Float,
    palette: BoardVisualPalette,
    pulse: Float,
    paths: BoardPathCache
) {
    drawCircle(
        color = palette.centerGlow.copy(alpha = 0.28f + 0.18f * pulse),
        radius = medR * 1.28f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WarmCream, palette.tileSurfaceBottom),
            center = center,
            radius = medR
        ),
        radius = medR,
        center = center
    )
    drawCircle(
        color = ChocolateDark,
        radius = medR,
        center = center,
        style = Stroke(width = cell * 0.065f)
    )

    when (palette.emblemKind) {
        ModeEmblemKind.KING_CROWN -> drawCrownGlyph(center, medR * 0.62f, GoldCoin, paths.secondaryPath)
        ModeEmblemKind.TREASURE_GEM -> drawDiamondPath(center, medR * 0.62f, GoldCoin, paths.secondaryPath)
        ModeEmblemKind.SPEED_BOLT, ModeEmblemKind.RUSH_TURBO -> {
            drawBoltGlyph(center, medR * 0.65f, LimeGreen, paths.secondaryPath)
        }
        ModeEmblemKind.COSMIC_PLANET -> {
            drawCircle(color = ElectricBlue, radius = medR * 0.36f, center = center)
            drawOval(
                color = GoldCoin.copy(alpha = 0.90f),
                topLeft = Offset(center.x - medR * 0.72f, center.y - medR * 0.22f),
                size = Size(medR * 1.44f, medR * 0.44f),
                style = Stroke(width = cell * 0.045f)
            )
        }
        ModeEmblemKind.ELEMENTAL_WHEEL -> {
            val r = medR * 0.42f
            drawCircle(color = ArcadeOrange, radius = r * 0.52f, center = center + Offset(0f, -r))
            drawCircle(color = ElectricBlue, radius = r * 0.52f, center = center + Offset(r, 0f))
            drawCircle(color = LimeGreen, radius = r * 0.52f, center = center + Offset(0f, r))
            drawCircle(color = GoldCoin, radius = r * 0.52f, center = center + Offset(-r, 0f))
        }
        ModeEmblemKind.GLITCH_MATRIX -> {
            drawPolygonPath(center, medR * 0.62f, 6, paths.secondaryPath)
            drawPath(paths.secondaryPath, color = ElectricBlue, style = Stroke(width = cell * 0.05f))
            drawCircle(color = NeonPink, radius = medR * 0.24f, center = center)
        }
        ModeEmblemKind.HAUNTED_SPIRIT -> {
            drawCircle(color = NeonPurple, radius = medR * 0.52f, center = center)
            drawCircle(color = WarmCream, radius = medR * 0.36f, center = center + Offset(medR * 0.22f, -medR * 0.12f))
        }
        ModeEmblemKind.DREAM_PRISM -> {
            drawDiamondPath(center, medR * 0.62f, NeonPurple, paths.secondaryPath)
            drawStarPath(center, medR * 0.35f, WarmCream, paths.secondaryPath)
        }
        ModeEmblemKind.CHAOS_VORTEX, ModeEmblemKind.MADNESS_NOVA -> {
            drawPortalSwirl(center, medR * 0.65f, NeonPink, ChocolateDark, pulse)
        }
        ModeEmblemKind.TEAM_ALLIANCE -> {
            drawPolygonPath(center, medR * 0.60f, 4, paths.secondaryPath)
            drawPath(paths.secondaryPath, color = ElectricBlue)
            drawStarPath(center, medR * 0.36f, Color.White, paths.secondaryPath)
        }
        ModeEmblemKind.CLASSIC_COMPASS -> {
            drawStarPath(center, medR * 0.62f, NeonPink, paths.secondaryPath)
        }
    }
}

internal fun DrawScope.drawCollectibleToken(
    center: Offset,
    shadowCenter: Offset,
    radiusX: Float,
    radiusY: Float,
    shadowScale: Float,
    seat: SeatColor,
    skin: TokenSkin,
    mode: GameMode,
    elementType: ElementType?,
    isMovable: Boolean,
    stackCount: Int,
    paths: BoardPathCache
) {
    val mainColor = seatAccentColor(seat)
    val darkColor = seatDarkColor(seat)
    val radius = (radiusX + radiusY) * 0.5f

    // 1. Ground shadow underneath moving or resting token
    drawOval(
        color = ChocolateDark.copy(alpha = 0.34f * shadowScale),
        topLeft = Offset(shadowCenter.x - radiusX * 1.04f * shadowScale, shadowCenter.y + radiusY * 0.16f - radiusY * 0.42f * shadowScale),
        size = Size(radiusX * 2.08f * shadowScale, radiusY * 0.90f * shadowScale)
    )

    // 2. Chocolate-rimmed pedestal thickness
    drawOval(
        color = darkColor,
        topLeft = Offset(center.x - radiusX * 1.02f, center.y + radiusY * 0.10f - radiusY * 1.02f),
        size = Size(radiusX * 2.04f, radiusY * 2.04f)
    )

    // 3. Primary silhouette honoring TokenSkin
    when (skin) {
        TokenSkin.NEON_DISC -> {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.94f), mainColor, darkColor),
                    center = center - Offset(radiusX * 0.28f, radiusY * 0.28f),
                    radius = radius * 1.35f
                ),
                topLeft = Offset(center.x - radiusX, center.y - radiusY),
                size = Size(radiusX * 2f, radiusY * 2f)
            )
            drawOval(
                color = if (isMovable) Color.White else ChocolateDark.copy(alpha = 0.72f),
                topLeft = Offset(center.x - radiusX * 0.90f, center.y - radiusY * 0.90f),
                size = Size(radiusX * 1.80f, radiusY * 1.80f),
                style = Stroke(width = radius * 0.14f)
            )
        }
        TokenSkin.CYBER_HEX -> {
            drawPolygonPath(center, radius, 6, paths.scratchPath)
            drawPath(
                paths.scratchPath,
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), mainColor, darkColor))
            )
            drawPath(paths.scratchPath, color = ChocolateDark, style = Stroke(width = radius * 0.14f))
        }
        TokenSkin.STAR_CORE -> {
            drawCircle(color = darkColor, radius = radius, center = center)
            drawCircle(color = mainColor, radius = radius, center = center, style = Stroke(width = radius * 0.22f))
            drawStarPath(center, radius * 0.72f, Color.White, paths.scratchPath)
        }
        TokenSkin.CROWN_GEM -> {
            drawCircle(
                brush = Brush.linearGradient(listOf(mainColor, GoldCoin, darkColor)),
                radius = radius,
                center = center
            )
            drawCircle(color = GoldCoin, radius = radius * 0.94f, center = center, style = Stroke(width = radius * 0.14f))
        }
    }

    // 4. Mode-specific collectible crest / inlay on piece top
    when (mode) {
        GameMode.ELEMENTAL_WAR -> {
            val badgeCol = when (elementType) {
                ElementType.FIRE -> ArcadeOrange
                ElementType.WATER -> ElectricBlue
                ElementType.EARTH -> LimeGreen
                ElementType.LIGHTNING -> GoldCoin
                null -> Color.White
            }
            drawCircle(color = ChocolateDark.copy(alpha = 0.88f), radius = radius * 0.44f, center = center)
            drawDiamondPath(center, radius * 0.30f, badgeCol, paths.scratchPath)
        }
        GameMode.KING_OF_THE_BOARD -> {
            drawCrownGlyph(center, radius * 0.42f, GoldCoin, paths.scratchPath)
        }
        GameMode.GLITCH_WORLD -> {
            drawPolygonPath(center, radius * 0.46f, 6, paths.scratchPath)
            drawPath(paths.scratchPath, color = Color.White, style = Stroke(width = radius * 0.12f))
        }
        GameMode.COSMIC_CHAOS -> {
            drawCircle(color = Color.White, radius = radius * 0.34f, center = center)
            drawCircle(color = ElectricBlue, radius = radius * 0.56f, center = center, style = Stroke(width = radius * 0.09f))
        }
        GameMode.HAUNTED_LUDO -> {
            drawCircle(color = ChocolateDark, radius = radius * 0.42f, center = center)
            drawCircle(color = Color(0xFFE0B0FF), radius = radius * 0.24f, center = center)
        }
        GameMode.LUDO_RUSH, GameMode.SPEED -> {
            drawBoltGlyph(center, radius * 0.44f, Color.White, paths.scratchPath)
        }
        GameMode.DREAM_LOGIC -> {
            drawDiamondPath(center, radius * 0.44f, Color.White.copy(alpha = 0.92f), paths.scratchPath)
        }
        else -> {
            if (skin == TokenSkin.CROWN_GEM) {
                drawDiamondPath(center, radius * 0.50f, Color.White, paths.scratchPath)
            } else if (skin != TokenSkin.STAR_CORE) {
                drawCircle(color = Color.White.copy(alpha = 0.90f), radius = radius * 0.30f, center = center)
            }
        }
    }

    // 5. Crisp top specular highlight dot
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.18f,
        center = center - Offset(radius * 0.32f, radius * 0.32f)
    )

    // 6. Stack clarity indicator
    if (stackCount > 1) {
        val badgeCenter = center + Offset(radius * 0.72f, -radius * 0.72f)
        drawCircle(color = ChocolateDark, radius = radius * 0.38f, center = badgeCenter)
        drawCircle(color = WarmCream, radius = radius * 0.38f, center = badgeCenter, style = Stroke(width = radius * 0.10f))
        val dotCount = stackCount.coerceAtMost(4)
        for (i in 0 until dotCount) {
            val angle = (2.0 * PI * i) / dotCount.toDouble()
            val dotPos = if (dotCount == 1) badgeCenter else badgeCenter + Offset(
                (cos(angle) * radius * 0.16f).toFloat(),
                (sin(angle) * radius * 0.16f).toFloat()
            )
            drawCircle(color = GoldCoin, radius = radius * 0.08f, center = dotPos)
        }
    }
}

internal fun DrawScope.drawPortalSwirl(
    center: Offset,
    radius: Float,
    outerColor: Color,
    innerColor: Color,
    pulse: Float
) {
    drawCircle(
        color = outerColor.copy(alpha = 0.28f + 0.28f * pulse),
        radius = radius * 1.05f,
        center = center
    )
    drawArc(
        color = outerColor,
        startAngle = pulse * 180f,
        sweepAngle = 240f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = radius * 0.22f, cap = StrokeCap.Round)
    )
    drawArc(
        color = innerColor,
        startAngle = pulse * 180f + 160f,
        sweepAngle = 200f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.58f, center.y - radius * 0.58f),
        size = Size(radius * 1.16f, radius * 1.16f),
        style = Stroke(width = radius * 0.18f, cap = StrokeCap.Round)
    )
}

internal fun DrawScope.drawStarPath(center: Offset, radius: Float, color: Color, path: Path) {
    path.reset()
    val points = 5
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val angle = -PI / 2.0 + i * (PI / points)
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

internal fun DrawScope.drawDiamondPath(center: Offset, radius: Float, color: Color, path: Path) {
    path.reset()
    path.moveTo(center.x, center.y - radius)
    path.lineTo(center.x + radius, center.y)
    path.lineTo(center.x, center.y + radius)
    path.lineTo(center.x - radius, center.y)
    path.close()
    drawPath(path, color = color)
}

internal fun DrawScope.drawCrownGlyph(center: Offset, radius: Float, color: Color, path: Path) {
    path.reset()
    path.moveTo(center.x - radius, center.y + radius * 0.6f)
    path.lineTo(center.x - radius, center.y - radius * 0.3f)
    path.lineTo(center.x - radius * 0.42f, center.y + radius * 0.12f)
    path.lineTo(center.x, center.y - radius * 0.65f)
    path.lineTo(center.x + radius * 0.42f, center.y + radius * 0.12f)
    path.lineTo(center.x + radius, center.y - radius * 0.3f)
    path.lineTo(center.x + radius, center.y + radius * 0.6f)
    path.close()
    drawPath(path, color = color)
}

internal fun DrawScope.drawBoltGlyph(center: Offset, radius: Float, color: Color, path: Path) {
    path.reset()
    path.moveTo(center.x + radius * 0.15f, center.y - radius)
    path.lineTo(center.x - radius * 0.55f, center.y + radius * 0.1f)
    path.lineTo(center.x + radius * 0.05f, center.y + radius * 0.1f)
    path.lineTo(center.x - radius * 0.15f, center.y + radius)
    path.lineTo(center.x + radius * 0.55f, center.y - radius * 0.1f)
    path.lineTo(center.x - radius * 0.05f, center.y - radius * 0.1f)
    path.close()
    drawPath(path, color = color)
}

internal fun DrawScope.drawDirectionalChevron(
    center: Offset,
    radius: Float,
    angleRad: Float,
    color: Color,
    strokeWidth: Float,
    path: Path
) {
    val tip = Offset(center.x + cos(angleRad) * radius * 0.7f, center.y + sin(angleRad) * radius * 0.7f)
    val leftAngle = angleRad + (2.35).toFloat()
    val rightAngle = angleRad - (2.35).toFloat()
    val leftWing = Offset(center.x + cos(leftAngle) * radius, center.y + sin(leftAngle) * radius)
    val rightWing = Offset(center.x + cos(rightAngle) * radius, center.y + sin(rightAngle) * radius)
    path.reset()
    path.moveTo(leftWing.x, leftWing.y)
    path.lineTo(tip.x, tip.y)
    path.lineTo(rightWing.x, rightWing.y)
    drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

internal fun drawPolygonPath(center: Offset, radius: Float, sides: Int, path: Path) {
    path.reset()
    for (i in 0 until sides) {
        val angle = -PI / 2.0 + i * (2.0 * PI / sides)
        val x = center.x + (radius * cos(angle)).toFloat()
        val y = center.y + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

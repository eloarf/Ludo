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
import com.example.game.model.BoardTransformType
import com.example.game.model.DreamRuleType
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.SeatColor
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenSkin
import com.example.game.model.TreasureKind
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal class BoardPathCache {
    val scratchPath = Path()
    val secondaryPath = Path()
}

internal fun DrawScope.drawTabletopCornerBases(
    isSpeed: Boolean,
    cell: Float,
    palette: BoardVisualPalette,
    state: GameState,
    pulse: Float
) {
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
        val cornerRad = CornerRadius(cell * 0.56f, cell * 0.56f)

        // Tabletop corner shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = boxTopLeft + Offset(0f, cell * 0.08f),
            size = boxSize,
            cornerRadius = cornerRad
        )

        // Outer painted corner pad
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = if (isActiveSeat) 0.44f else 0.14f),
                    dark.copy(alpha = if (isActiveSeat) 0.85f else 0.25f)
                ),
                start = boxTopLeft,
                end = boxTopLeft + Offset(boxSize.width, boxSize.height)
            ),
            topLeft = boxTopLeft,
            size = boxSize,
            cornerRadius = cornerRad
        )

        // Inner recessed yard card
        val inset = cell * 0.42f
        val innerTopLeft = boxTopLeft + Offset(inset, inset)
        val innerSize = Size(boxSize.width - inset * 2f, boxSize.height - inset * 2f)
        val innerRad = CornerRadius(cell * 0.40f, cell * 0.40f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(palette.tileSurfaceTop, palette.boardBed)
            ),
            topLeft = innerTopLeft,
            size = innerSize,
            cornerRadius = innerRad
        )
        drawRoundRect(
            color = Color.White.copy(alpha = if (isActiveSeat) 0.14f else 0.04f),
            topLeft = innerTopLeft,
            size = innerSize,
            cornerRadius = innerRad,
            style = Stroke(width = cell * 0.03f)
        )

        // Corner rivets for physical board polish
        if (!isSpeed && isActiveSeat) {
            val rivetOff = cell * 0.26f
            val rivets = listOf(
                boxTopLeft + Offset(rivetOff, rivetOff),
                boxTopLeft + Offset(boxSize.width - rivetOff, rivetOff),
                boxTopLeft + Offset(rivetOff, boxSize.height - rivetOff),
                boxTopLeft + Offset(boxSize.width - rivetOff, boxSize.height - rivetOff)
            )
            for (r in rivets) {
                drawCircle(color = palette.modeTrim.copy(alpha = 0.55f), radius = cell * 0.06f, center = r)
            }
        }

        // Turn beacon / frame border
        if (isCurrentTurn) {
            drawRoundRect(
                color = accent.copy(alpha = 0.35f + 0.35f * pulse),
                topLeft = boxTopLeft - Offset(cell * 0.04f, cell * 0.04f),
                size = Size(boxSize.width + cell * 0.08f, boxSize.height + cell * 0.08f),
                cornerRadius = cornerRad,
                style = Stroke(width = cell * 0.14f)
            )
        }
        drawRoundRect(
            color = if (isCurrentTurn) Color.White else accent.copy(alpha = if (isActiveSeat) 0.9f else 0.25f),
            topLeft = boxTopLeft,
            size = boxSize,
            cornerRadius = cornerRad,
            style = Stroke(width = if (isCurrentTurn) cell * 0.09f else cell * 0.05f)
        )

        // Sculpted token sockets inside the base
        val slotCount = state.boardSpec.tokensPerPlayer
        for (i in 0 until slotCount) {
            val slotNorm = BoardCoordinates.baseSlotNormalized(seat, i, state.boardSpec)
            val c = Offset(slotNorm.x * size.minDimension, slotNorm.y * size.minDimension)
            val sockR = cell * 0.50f
            drawCircle(
                color = Color.Black.copy(alpha = 0.5f),
                radius = sockR,
                center = c + Offset(0f, cell * 0.04f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.boardFrameInner, dark.copy(alpha = 0.65f)),
                    center = c,
                    radius = sockR
                ),
                radius = sockR,
                center = c
            )
            drawCircle(
                color = accent.copy(alpha = if (isActiveSeat) 0.85f else 0.28f),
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
    val rad = CornerRadius(cell * 0.19f, cell * 0.19f)

    // 1. Soft tabletop tile shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.36f),
        topLeft = topLeft + Offset(0f, cell * 0.055f),
        size = tileSize,
        cornerRadius = rad
    )

    // 2. Vertical enamel surface gradient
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

    // 3. Top inner bevel specular sheen
    drawRoundRect(
        color = highlightColor,
        topLeft = topLeft + Offset(cell * 0.06f, cell * 0.04f),
        size = Size(tileSide - cell * 0.12f, tileSide * 0.26f),
        cornerRadius = CornerRadius(cell * 0.12f, cell * 0.12f)
    )

    // 4. Crisp tile rim
    drawRoundRect(
        color = borderColor,
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = rad,
        style = Stroke(width = if (isEmphasized) cell * 0.06f else cell * 0.04f)
    )

    // 5. Tile artwork / emblem
    if (startOwner != null) {
        val dirAngle = atan2(nextCenter.y - center.y, nextCenter.x - center.x)
        drawDirectionalChevron(
            center = center,
            radius = cell * 0.24f,
            angleRad = dirAngle,
            color = Color.White.copy(alpha = 0.92f),
            strokeWidth = cell * 0.075f,
            path = paths.scratchPath
        )
    } else if (isSafe) {
        // Raised safe shield medallion + star
        drawCircle(
            color = GoldCoin.copy(alpha = 0.18f),
            radius = cell * 0.30f,
            center = center
        )
        drawCircle(
            color = GoldCoin.copy(alpha = 0.72f),
            radius = cell * 0.30f,
            center = center,
            style = Stroke(width = cell * 0.035f)
        )
        drawStarPath(center, cell * 0.21f, GoldCoin, paths.scratchPath)
    }

    if (isBoost || transformType == BoardTransformType.HYPER_BOOST) {
        val dirAngle = atan2(nextCenter.y - center.y, nextCenter.x - center.x)
        val bColor = if (transformType != null) LimeGreen else ElectricBlue
        val dx = cos(dirAngle) * cell * 0.09f
        val dy = sin(dirAngle) * cell * 0.09f
        drawDirectionalChevron(center - Offset(dx, dy), cell * 0.18f, dirAngle, bColor, cell * 0.06f, paths.scratchPath)
        drawDirectionalChevron(center + Offset(dx, dy), cell * 0.18f, dirAngle, Color.White, cell * 0.05f, paths.scratchPath)
    }

    if (isPortal) {
        drawPortalSwirl(center, cell * 0.28f, NeonPink, ElectricBlue, pulse)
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
            drawDiamondPath(center, cell * 0.23f, zColor.copy(alpha = 0.85f), paths.scratchPath)
        }
    }

    when (specialKind) {
        SpecialTileKind.GLITCH_VOID -> {
            val d = cell * 0.22f
            drawLine(CrimsonAlert, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), strokeWidth = cell * 0.065f, cap = StrokeCap.Round)
            drawLine(CrimsonAlert, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), strokeWidth = cell * 0.065f, cap = StrokeCap.Round)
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
            drawCircle(color = ArcadeNavyDeep, radius = cell * 0.035f, center = center - Offset(cell * 0.045f, cell * 0.04f))
            drawCircle(color = ArcadeNavyDeep, radius = cell * 0.035f, center = center + Offset(cell * 0.045f, -cell * 0.04f))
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
            drawCircle(color = Color.White.copy(alpha = 0.8f), radius = cell * 0.07f, center = center)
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
    val rad = CornerRadius(cell * 0.18f, cell * 0.18f)

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = topLeft + Offset(0f, cell * 0.05f),
        size = Size(tileSide, tileSide),
        cornerRadius = rad
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.50f), dark.copy(alpha = 0.82f))
        ),
        topLeft = topLeft,
        size = Size(tileSide, tileSide),
        cornerRadius = rad
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.22f),
        topLeft = topLeft + Offset(cell * 0.06f, cell * 0.04f),
        size = Size(tileSide - cell * 0.12f, tileSide * 0.25f),
        cornerRadius = CornerRadius(cell * 0.1f, cell * 0.1f)
    )
    drawRoundRect(
        color = accent,
        topLeft = topLeft,
        size = Size(tileSide, tileSide),
        cornerRadius = rad,
        style = Stroke(width = cell * 0.045f)
    )
    drawDirectionalChevron(
        center = center,
        radius = cell * 0.18f,
        angleRad = angleRad,
        color = Color.White.copy(alpha = 0.72f),
        strokeWidth = cell * 0.055f,
        path = paths.scratchPath
    )
}

internal fun DrawScope.drawCenterHomeIllustration(
    isSpeed: Boolean,
    cell: Float,
    palette: BoardVisualPalette,
    pulse: Float,
    paths: BoardPathCache
) {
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
                radius = side * 0.75f
            )
        )
        drawPath(paths.scratchPath, color = ArcadeNavy, style = Stroke(width = cell * 0.045f))
    }

    drawRect(
        color = palette.modeTrim,
        topLeft = Offset(left, top),
        size = Size(side, side),
        style = Stroke(width = cell * 0.06f)
    )

    // Central Medallion + Mode Emblem Illustration
    val medR = side * 0.30f
    drawCircle(
        color = palette.centerGlow.copy(alpha = 0.25f + 0.18f * pulse),
        radius = medR * 1.28f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.tileSurfaceTop, ArcadeNavyDeep),
            center = center,
            radius = medR
        ),
        radius = medR,
        center = center
    )
    drawCircle(
        color = palette.modeTrim,
        radius = medR,
        center = center,
        style = Stroke(width = cell * 0.06f)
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
                color = GoldCoin.copy(alpha = 0.85f),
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
            drawPath(paths.secondaryPath, color = Color(0xFF00F0FF), style = Stroke(width = cell * 0.05f))
            drawCircle(color = NeonPink, radius = medR * 0.24f, center = center)
        }
        ModeEmblemKind.HAUNTED_SPIRIT -> {
            drawCircle(color = Color(0xFFB388FF), radius = medR * 0.52f, center = center)
            drawCircle(color = ArcadeNavyDeep, radius = medR * 0.36f, center = center + Offset(medR * 0.22f, -medR * 0.12f))
        }
        ModeEmblemKind.DREAM_PRISM -> {
            drawDiamondPath(center, medR * 0.62f, Color(0xFFE0B0FF), paths.secondaryPath)
            drawStarPath(center, medR * 0.35f, Color.White, paths.secondaryPath)
        }
        ModeEmblemKind.CHAOS_VORTEX, ModeEmblemKind.MADNESS_NOVA -> {
            drawPortalSwirl(center, medR * 0.65f, NeonPink, ElectricBlue, pulse)
        }
        ModeEmblemKind.TEAM_ALLIANCE -> {
            drawPolygonPath(center, medR * 0.60f, 4, paths.secondaryPath)
            drawPath(paths.secondaryPath, color = ElectricBlue)
            drawStarPath(center, medR * 0.36f, Color.White, paths.secondaryPath)
        }
        ModeEmblemKind.CLASSIC_COMPASS -> {
            drawStarPath(center, medR * 0.62f, GoldCoin, paths.secondaryPath)
        }
    }
}

internal fun DrawScope.drawCollectibleToken(
    center: Offset,
    radius: Float,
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

    // 1. Ground shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.50f),
        radius = radius * 1.06f,
        center = center + Offset(0f, radius * 0.20f)
    )

    // 2. Sculpted pedestal base ring (gives physical tabletop pawn thickness)
    drawCircle(
        color = darkColor,
        radius = radius * 1.02f,
        center = center + Offset(0f, radius * 0.08f)
    )

    // 3. Primary silhouette honoring TokenSkin
    when (skin) {
        TokenSkin.NEON_DISC -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.92f), mainColor, darkColor),
                    center = center - Offset(radius * 0.28f, radius * 0.28f),
                    radius = radius * 1.35f
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isMovable) 0.96f else 0.72f),
                radius = radius * 0.90f,
                center = center,
                style = Stroke(width = radius * 0.14f)
            )
        }
        TokenSkin.CYBER_HEX -> {
            drawPolygonPath(center, radius, 6, paths.scratchPath)
            drawPath(
                paths.scratchPath,
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), mainColor, darkColor))
            )
            drawPath(paths.scratchPath, color = Color.White, style = Stroke(width = radius * 0.14f))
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

    // 4. Mode-specific collectible crest / inlay on piece top (preserves seat color readability)
    when (mode) {
        GameMode.ELEMENTAL_WAR -> {
            val badgeCol = when (elementType) {
                ElementType.FIRE -> ArcadeOrange
                ElementType.WATER -> ElectricBlue
                ElementType.EARTH -> LimeGreen
                ElementType.LIGHTNING -> GoldCoin
                null -> Color.White
            }
            drawCircle(color = ArcadeNavyDeep.copy(alpha = 0.85f), radius = radius * 0.44f, center = center)
            drawDiamondPath(center, radius * 0.30f, badgeCol, paths.scratchPath)
        }
        GameMode.KING_OF_THE_BOARD -> {
            drawCrownGlyph(center, radius * 0.42f, GoldCoin, paths.scratchPath)
        }
        GameMode.GLITCH_WORLD -> {
            drawPolygonPath(center, radius * 0.46f, 6, paths.scratchPath)
            drawPath(paths.scratchPath, color = Color(0xFF00F0FF), style = Stroke(width = radius * 0.12f))
        }
        GameMode.COSMIC_CHAOS -> {
            drawCircle(color = Color.White, radius = radius * 0.34f, center = center)
            drawCircle(color = ElectricBlue, radius = radius * 0.56f, center = center, style = Stroke(width = radius * 0.09f))
        }
        GameMode.HAUNTED_LUDO -> {
            drawCircle(color = ArcadeNavyDeep, radius = radius * 0.42f, center = center)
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
                drawCircle(color = Color.White.copy(alpha = 0.88f), radius = radius * 0.30f, center = center)
            }
        }
    }

    // 5. Crisp top specular highlight dot
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = radius * 0.18f,
        center = center - Offset(radius * 0.34f, radius * 0.34f)
    )

    // 6. Stack clarity indicator (small gold pip ring when stacked 2+)
    if (stackCount > 1) {
        val badgeCenter = center + Offset(radius * 0.72f, -radius * 0.72f)
        drawCircle(color = ArcadeNavyDeep, radius = radius * 0.38f, center = badgeCenter)
        drawCircle(color = GoldCoin, radius = radius * 0.38f, center = badgeCenter, style = Stroke(width = radius * 0.10f))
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
        color = outerColor.copy(alpha = 0.32f + 0.30f * pulse),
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

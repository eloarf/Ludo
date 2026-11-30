package com.example.game.rendering

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.data.preferences.AnimationIntensity
import com.example.game.engine.GameState
import com.example.game.engine.TurnPhase
import com.example.game.model.BoardTheme
import com.example.game.model.BoardTransformType
import com.example.game.model.DreamRuleType
import com.example.game.model.GameMode
import com.example.game.model.SeatColor
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenSkin
import com.example.game.model.TreasureKind
import com.example.game.rules.RulesFactory
import com.example.game.special.SpecialModeEngine
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SeatBlue
import com.example.ui.theme.SeatBlueDark
import com.example.ui.theme.SeatGreen
import com.example.ui.theme.SeatGreenDark
import com.example.ui.theme.SeatOrange
import com.example.ui.theme.SeatOrangeDark
import com.example.ui.theme.SeatPink
import com.example.ui.theme.SeatPinkDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun seatAccentColor(seat: SeatColor): Color = when (seat) {
    SeatColor.PINK -> SeatPink
    SeatColor.BLUE -> SeatBlue
    SeatColor.GREEN -> SeatGreen
    SeatColor.ORANGE -> SeatOrange
}

fun seatDarkColor(seat: SeatColor): Color = when (seat) {
    SeatColor.PINK -> SeatPinkDark
    SeatColor.BLUE -> SeatBlueDark
    SeatColor.GREEN -> SeatGreenDark
    SeatColor.ORANGE -> SeatOrangeDark
}

private data class ThemeColors(
    val boardBg: Color,
    val cellFill: Color,
    val cellStroke: Color,
    val centerGlow: Color
)

private fun boardPalette(theme: BoardTheme, mode: GameMode): ThemeColors = when (mode) {
    GameMode.GLITCH_WORLD -> ThemeColors(
        boardBg = Color(0xFF070514),
        cellFill = Color(0xFF10132C),
        cellStroke = Color(0xFF00F0FF).copy(alpha = 0.45f),
        centerGlow = Color(0xFF00F0FF)
    )
    GameMode.ELEMENTAL_WAR -> ThemeColors(
        boardBg = Color(0xFF0C101B),
        cellFill = Color(0xFF171E33),
        cellStroke = Color(0xFF475680),
        centerGlow = ArcadeOrange
    )
    GameMode.COSMIC_CHAOS -> ThemeColors(
        boardBg = Color(0xFF040715),
        cellFill = Color(0xFF0E1535),
        cellStroke = Color(0xFF4F3DA8),
        centerGlow = ElectricBlue
    )
    GameMode.KING_OF_THE_BOARD -> ThemeColors(
        boardBg = Color(0xFF120E09),
        cellFill = Color(0xFF241C11),
        cellStroke = GoldCoin.copy(alpha = 0.5f),
        centerGlow = GoldCoin
    )
    GameMode.ABSOLUTE_MADNESS -> ThemeColors(
        boardBg = Color(0xFF170622),
        cellFill = Color(0xFF290F3D),
        cellStroke = NeonPink.copy(alpha = 0.55f),
        centerGlow = NeonPink
    )
    GameMode.HAUNTED_LUDO -> ThemeColors(
        boardBg = Color(0xFF090814),
        cellFill = Color(0xFF17132A),
        cellStroke = Color(0xFF5D468A),
        centerGlow = Color(0xFF8A6BFF)
    )
    GameMode.LUDO_RUSH -> ThemeColors(
        boardBg = Color(0xFF07121E),
        cellFill = Color(0xFF0F2236),
        cellStroke = ElectricBlue.copy(alpha = 0.55f),
        centerGlow = LimeGreen
    )
    GameMode.DREAM_LOGIC -> ThemeColors(
        boardBg = Color(0xFF110C22),
        cellFill = Color(0xFF1E173B),
        cellStroke = Color(0xFFB388FF).copy(alpha = 0.5f),
        centerGlow = Color(0xFFE0B0FF)
    )
    else -> when (theme) {
        BoardTheme.NEON_ARCADE -> ThemeColors(
            boardBg = ArcadeNavyDeep,
            cellFill = Color(0xFF151E40),
            cellStroke = Color(0xFF2B3B73),
            centerGlow = NeonPurple
        )
        BoardTheme.CYBER_VIOLET -> ThemeColors(
            boardBg = Color(0xFF120824),
            cellFill = Color(0xFF211240),
            cellStroke = Color(0xFF56289E),
            centerGlow = NeonPink
        )
        BoardTheme.SOLAR_FLARE -> ThemeColors(
            boardBg = Color(0xFF1A0D0A),
            cellFill = Color(0xFF2B1712),
            cellStroke = Color(0xFF6B321C),
            centerGlow = ArcadeOrange
        )
        BoardTheme.EMERALD_MATRIX -> ThemeColors(
            boardBg = Color(0xFF061612),
            cellFill = Color(0xFF0D2620),
            cellStroke = Color(0xFF1B5947),
            centerGlow = LimeGreen
        )
    }
}

@Composable
fun BoardRenderer(
    state: GameState,
    boardTheme: BoardTheme,
    tokenSkin: TokenSkin,
    animationIntensity: AnimationIntensity,
    onTokenTap: (SeatColor, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = state.boardSpec
    val rules = RulesFactory.forMode(state.mode)
    val gridN = BoardCoordinates.gridSize(spec)
    val palette = boardPalette(boardTheme, state.mode)

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulseRaw by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val pulse = if (animationIntensity == AnimationIntensity.MINIMAL) 0.6f else pulseRaw

    val animDuration = (240 * animationIntensity.speedMultiplier).toInt().coerceAtLeast(16)

    // Hide tokens belonging to eliminated players
    val visibleTokens = state.tokens.filter { !state.playerFor(it.owner).isEliminated }

    // Group tokens sharing a logical coordinate for clean visual stacking offsets
    val groupedPositions = visibleTokens.groupBy { token ->
        val p = BoardCoordinates.tokenNormalizedPosition(token, spec)
        "${(p.x * 1000).toInt()}_${(p.y * 1000).toInt()}"
    }

    val animatedOffsets = visibleTokens.associate { token ->
        val basePos = BoardCoordinates.tokenNormalizedPosition(token, spec)
        val groupKey = "${(basePos.x * 1000).toInt()}_${(basePos.y * 1000).toInt()}"
        val peers = groupedPositions[groupKey].orEmpty()
        val stackOffset = if (peers.size > 1 && !token.isInBase()) {
            val idx = peers.indexOfFirst { it.owner == token.owner && it.id == token.id }.coerceAtLeast(0)
            val angle = (2.0 * PI * idx) / peers.size.toDouble()
            val spread = (0.22f / gridN)
            Offset((cos(angle) * spread).toFloat(), (sin(angle) * spread).toFloat())
        } else {
            Offset.Zero
        }
        val target = basePos + stackOffset
        val animPos by animateOffsetAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
            label = "tok_${token.owner}_${token.id}"
        )
        (token.owner to token.id) to animPos
    }

    val movableSet: Set<Pair<SeatColor, Int>> = when (state.phase) {
        TurnPhase.CHOOSING_MOVE -> state.legalMoves.map { it.tokenOwner to it.tokenId }.toSet()
        TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
            val cur = state.currentPlayer.seat
            state.tokensFor(cur)
                .filter { !it.isInBase() && !it.isFinished(spec) }
                .map { it.owner to it.id }
                .toSet()
        }
        else -> emptySet()
    }

    val specialTileByIdx = state.specialState.specialTiles.associateBy { it.trackIndex }
    val transformByIdx = state.transformedTiles.associateBy { it.trackIndex }
    val zoneByIdx = state.specialState.controlZones.associateBy { it.trackIndex }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("ludo_board_canvas")
            .pointerInput(state.phase, state.legalMoves, state.tokens, state.currentSeatIndex) {
                detectTapGestures { tapOffset ->
                    if (state.phase != TurnPhase.CHOOSING_MOVE && state.phase != TurnPhase.DISTRIBUTING_LUCKY_SEVEN) {
                        return@detectTapGestures
                    }
                    val boardSide = size.width.toFloat().coerceAtMost(size.height.toFloat())
                    val cellPx = boardSide / gridN.toFloat()
                    val hitRadius = cellPx * 0.95f

                    val candidate = visibleTokens
                        .filter { (it.owner to it.id) in movableSet }
                        .map { tok ->
                            val norm = animatedOffsets[tok.owner to tok.id] ?: BoardCoordinates.tokenNormalizedPosition(tok, spec)
                            val px = Offset(norm.x * boardSide, norm.y * boardSide)
                            tok to hypot(tapOffset.x - px.x, tapOffset.y - px.y)
                        }
                        .filter { (_, dist) -> dist <= hitRadius }
                        .minByOrNull { (_, dist) -> dist }

                    if (candidate != null) {
                        onTokenTap(candidate.first.owner, candidate.first.id)
                    }
                }
            }
    ) {
        val boardSide = size.minDimension
        val cell = boardSide / gridN.toFloat()

        // 1. Board outer card background
        drawRoundRect(
            color = palette.boardBg,
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = CornerRadius(cell * 0.6f, cell * 0.6f)
        )

        // 2. Draw 4 Corner Bases
        drawCornerBases(spec.isSpeedBoard, cell, palette, state)

        // 3. Draw Main Track Tiles
        val trackCount = spec.trackLength
        val isChaosOrMadness = state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS
        for (idx in 0 until trackCount) {
            val centerNorm = BoardCoordinates.trackTileNormalized(idx, spec)
            val cx = centerNorm.x * boardSide
            val cy = centerNorm.y * boardSide
            val topLeft = Offset(cx - cell * 0.46f, cy - cell * 0.46f)
            val tileSize = Size(cell * 0.92f, cell * 0.92f)

            val startOwner = SeatColor.entries.firstOrNull { seat ->
                (if (spec.isSpeedBoard) seat.speedStartIndex else seat.standardStartIndex) == idx
            }
            val isSafe = rules.isSafeSquare(idx, state)
            val isBoost = (state.mode == GameMode.SPEED || state.mode == GameMode.LUDO_RUSH) && idx in spec.boostTrackIndices
            val isPortal = isChaosOrMadness && state.rulesConfig.chaosLab.teleportationEnabled && idx in spec.portalTrackIndices
            val transform = transformByIdx[idx]
            val specialTile = specialTileByIdx[idx]
            val zone = zoneByIdx[idx]

            val fill = when {
                specialTile?.kind == SpecialTileKind.GLITCH_VOID -> Color(0xFF04040A)
                zone != null -> (zone.ownerSeat?.let { seatAccentColor(it) } ?: GoldCoin).copy(alpha = if (zone.isCrown) 0.36f else 0.24f)
                transform?.type == BoardTransformType.SAFE_SANCTUARY -> GoldCoin.copy(alpha = 0.25f)
                transform?.type == BoardTransformType.HYPER_BOOST -> LimeGreen.copy(alpha = 0.26f)
                specialTile?.kind == SpecialTileKind.HOLY_GROUND -> LimeGreen.copy(alpha = 0.24f)
                specialTile?.kind == SpecialTileKind.HAUNTED_GHOST -> NeonPurple.copy(alpha = 0.28f)
                specialTile?.kind == SpecialTileKind.WORMHOLE_ALPHA -> ElectricBlue.copy(alpha = 0.3f)
                specialTile?.kind == SpecialTileKind.WORMHOLE_BETA -> NeonPink.copy(alpha = 0.3f)
                specialTile?.kind == SpecialTileKind.GRAVITY_WELL -> ArcadeOrange.copy(alpha = 0.28f)
                startOwner != null -> seatAccentColor(startOwner).copy(alpha = 0.35f)
                isBoost -> ElectricBlue.copy(alpha = 0.25f)
                isPortal -> NeonPurple.copy(alpha = 0.28f)
                else -> palette.cellFill
            }
            val border = when {
                specialTile?.kind == SpecialTileKind.GLITCH_VOID -> CrimsonAlert.copy(alpha = 0.7f)
                zone != null -> zone.ownerSeat?.let { seatAccentColor(it) } ?: GoldCoin
                transform?.type == BoardTransformType.SAFE_SANCTUARY -> GoldCoin
                transform?.type == BoardTransformType.HYPER_BOOST -> LimeGreen
                specialTile?.kind == SpecialTileKind.HOLY_GROUND -> LimeGreen
                specialTile?.kind == SpecialTileKind.HAUNTED_GHOST -> Color(0xFF9C4DFF)
                specialTile?.kind == SpecialTileKind.WORMHOLE_ALPHA -> ElectricBlue
                specialTile?.kind == SpecialTileKind.WORMHOLE_BETA -> NeonPink
                specialTile?.kind == SpecialTileKind.GRAVITY_WELL -> ArcadeOrange
                specialTile?.kind == SpecialTileKind.GLITCH_PORTAL -> Color(0xFF00F0FF)
                specialTile?.kind == SpecialTileKind.GLITCH_UNSTABLE -> NeonPink
                specialTile?.kind == SpecialTileKind.SPIRIT_GATE -> Color(0xFF26FFE6)
                specialTile?.kind == SpecialTileKind.DREAM_NODE -> Color(0xFFD5A8FF)
                startOwner != null -> seatAccentColor(startOwner)
                isSafe -> GoldCoin.copy(alpha = 0.75f)
                isBoost -> ElectricBlue
                isPortal -> NeonPurple
                else -> palette.cellStroke
            }

            drawRoundRect(
                color = fill,
                topLeft = topLeft,
                size = tileSize,
                cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f)
            )
            drawRoundRect(
                color = border,
                topLeft = topLeft,
                size = tileSize,
                cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f),
                style = Stroke(width = if (zone != null || specialTile != null) cell * 0.06f else cell * 0.04f)
            )

            if (isSafe) {
                drawStarGlyph(Offset(cx, cy), radius = cell * 0.22f, color = GoldCoin.copy(alpha = 0.85f))
            }
            if (isBoost || transform?.type == BoardTransformType.HYPER_BOOST) {
                drawCircle(
                    color = (if (transform != null) LimeGreen else ElectricBlue).copy(alpha = 0.8f),
                    radius = cell * 0.24f,
                    center = Offset(cx, cy),
                    style = Stroke(width = cell * 0.06f)
                )
            }
            if (isPortal) {
                drawCircle(
                    color = NeonPink.copy(alpha = 0.55f + 0.3f * pulse),
                    radius = cell * 0.26f,
                    center = Offset(cx, cy),
                    style = Stroke(width = cell * 0.05f)
                )
            }
            if (zone != null) {
                drawDiamond(
                    Offset(cx, cy),
                    radius = if (zone.isCrown) cell * 0.28f else cell * 0.2f,
                    color = (zone.ownerSeat?.let { seatAccentColor(it) } ?: GoldCoin).copy(alpha = 0.7f + 0.25f * pulse)
                )
            }
            if (specialTile != null) {
                when (specialTile.kind) {
                    SpecialTileKind.GLITCH_VOID -> {
                        val d = cell * 0.22f
                        drawLine(CrimsonAlert, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = cell * 0.06f)
                        drawLine(CrimsonAlert, Offset(cx + d, cy - d), Offset(cx - d, cy + d), strokeWidth = cell * 0.06f)
                    }
                    SpecialTileKind.WORMHOLE_ALPHA, SpecialTileKind.WORMHOLE_BETA,
                    SpecialTileKind.GLITCH_PORTAL, SpecialTileKind.SPIRIT_GATE -> {
                        drawCircle(
                            color = border.copy(alpha = 0.55f + 0.35f * pulse),
                            radius = cell * 0.27f,
                            center = Offset(cx, cy),
                            style = Stroke(width = cell * 0.055f)
                        )
                    }
                    SpecialTileKind.GRAVITY_WELL, SpecialTileKind.HAUNTED_GHOST, SpecialTileKind.GLITCH_UNSTABLE -> {
                        drawCircle(
                            color = border.copy(alpha = 0.45f + 0.4f * pulse),
                            radius = cell * 0.25f,
                            center = Offset(cx, cy),
                            style = Stroke(width = cell * 0.05f)
                        )
                    }
                    SpecialTileKind.DREAM_NODE -> {
                        val activeShift = state.specialState.activeDreamRule == DreamRuleType.DREAM_SHIFT
                        drawDiamond(Offset(cx, cy), cell * 0.22f, border.copy(alpha = if (activeShift) 0.9f else 0.55f))
                    }
                    else -> Unit
                }
            }
        }

        // 4. Draw Home Stretch Lanes
        for (seat in SeatColor.entries) {
            val accent = seatAccentColor(seat)
            for (step in 0 until spec.homeStretchLength) {
                val norm = BoardCoordinates.homeStretchNormalized(seat, step, spec)
                val cx = norm.x * boardSide
                val cy = norm.y * boardSide
                val topLeft = Offset(cx - cell * 0.45f, cy - cell * 0.45f)
                drawRoundRect(
                    color = accent.copy(alpha = 0.28f),
                    topLeft = topLeft,
                    size = Size(cell * 0.90f, cell * 0.90f),
                    cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f)
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.8f),
                    topLeft = topLeft,
                    size = Size(cell * 0.90f, cell * 0.90f),
                    cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f),
                    style = Stroke(width = cell * 0.04f)
                )
            }
        }

        // 5. Draw Center Home Vortex
        drawCenterHomeTriangles(spec.isSpeedBoard, cell, palette.centerGlow)

        // 6. Draw Treasure Tiles
        if (state.mode == GameMode.TREASURE_HUNT) {
            for (treasure in state.treasures) {
                if (treasure.collected) continue
                val norm = BoardCoordinates.trackTileNormalized(treasure.trackIndex, spec)
                val center = Offset(norm.x * boardSide, norm.y * boardSide)
                val tColor = when (treasure.kind) {
                    TreasureKind.GOLD_CHEST -> GoldCoin
                    TreasureKind.MYSTERY_GEM -> ElectricBlue
                    TreasureKind.JACKPOT_VAULT -> LimeGreen
                    TreasureKind.CURSED_TRAP -> CrimsonAlert
                }
                drawCircle(
                    color = tColor.copy(alpha = 0.28f + 0.22f * pulse),
                    radius = cell * 0.38f,
                    center = center
                )
                drawDiamond(center, radius = cell * 0.24f, color = tColor)
            }
        }

        // 7. Draw Active Meteors
        for (meteor in state.meteors) {
            val norm = BoardCoordinates.trackTileNormalized(meteor.trackIndex, spec)
            val center = Offset(norm.x * boardSide, norm.y * boardSide)
            drawCircle(
                color = CrimsonAlert.copy(alpha = 0.35f + 0.3f * pulse),
                radius = cell * 0.42f,
                center = center
            )
            drawCircle(
                color = ArcadeOrange,
                radius = cell * 0.24f,
                center = center,
                style = Stroke(width = cell * 0.07f)
            )
        }

        // 8. Draw Tokens
        val sortedTokens = visibleTokens.sortedBy { if ((it.owner to it.id) in movableSet) 1 else 0 }
        for (token in sortedTokens) {
            val isMovable = (token.owner to token.id) in movableSet
            val norm = animatedOffsets[token.owner to token.id] ?: BoardCoordinates.tokenNormalizedPosition(token, spec)
            val center = Offset(norm.x * boardSide, norm.y * boardSide)
            val baseRadius = cell * 0.36f

            if (isMovable) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f + 0.55f * pulse),
                    radius = baseRadius * (1.32f + 0.14f * pulse),
                    center = center,
                    style = Stroke(width = cell * 0.075f)
                )
            }

            if (token.hasShield) {
                drawCircle(
                    color = ElectricBlue.copy(alpha = 0.85f),
                    radius = baseRadius * 1.24f,
                    center = center,
                    style = Stroke(width = cell * 0.07f)
                )
                if (token.shieldHitsRemaining > 1) {
                    drawCircle(
                        color = GoldCoin.copy(alpha = 0.85f),
                        radius = baseRadius * 1.38f,
                        center = center,
                        style = Stroke(width = cell * 0.045f)
                    )
                }
            }

            if (SpecialModeEngine.hasStoneGuard(state, token.owner, token.id)) {
                drawPath(
                    polygonPath(center, baseRadius * 1.34f, sides = 6),
                    color = GoldCoin.copy(alpha = 0.9f),
                    style = Stroke(width = cell * 0.065f)
                )
            }

            drawStyledToken(
                center = center,
                radius = baseRadius,
                seat = token.owner,
                skin = tokenSkin,
                isMovable = isMovable
            )
        }

        // 9. Outer Neon Border
        drawRoundRect(
            color = palette.cellStroke,
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = CornerRadius(cell * 0.6f, cell * 0.6f),
            style = Stroke(width = cell * 0.07f)
        )
    }
}

private fun DrawScope.drawCornerBases(
    isSpeed: Boolean,
    cell: Float,
    palette: ThemeColors,
    state: GameState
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

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    dark.copy(alpha = if (isActiveSeat) 0.88f else 0.22f),
                    palette.cellFill
                ),
                start = origin,
                end = origin + Offset(boxPx, boxPx)
            ),
            topLeft = origin + Offset(cell * 0.08f, cell * 0.08f),
            size = Size(boxPx - cell * 0.16f, boxPx - cell * 0.16f),
            cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f)
        )

        drawRoundRect(
            color = if (isCurrentTurn) Color.White else accent.copy(alpha = if (isActiveSeat) 0.9f else 0.25f),
            topLeft = origin + Offset(cell * 0.08f, cell * 0.08f),
            size = Size(boxPx - cell * 0.16f, boxPx - cell * 0.16f),
            cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f),
            style = Stroke(width = if (isCurrentTurn) cell * 0.11f else cell * 0.05f)
        )

        val slotCount = state.boardSpec.tokensPerPlayer
        for (i in 0 until slotCount) {
            val slotNorm = BoardCoordinates.baseSlotNormalized(seat, i, state.boardSpec)
            val c = Offset(slotNorm.x * size.minDimension, slotNorm.y * size.minDimension)
            drawCircle(
                color = palette.boardBg.copy(alpha = 0.78f),
                radius = cell * 0.48f,
                center = c
            )
            drawCircle(
                color = accent.copy(alpha = if (isActiveSeat) 0.7f else 0.25f),
                radius = cell * 0.48f,
                center = c,
                style = Stroke(width = cell * 0.05f)
            )
        }
    }
}

private fun DrawScope.drawCenterHomeTriangles(
    isSpeed: Boolean,
    cell: Float,
    centerGlow: Color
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

    val triangles = listOf(
        SeatColor.BLUE to listOf(Offset(left, top), Offset(left, bottom), Offset(cx, cy)),
        SeatColor.GREEN to listOf(Offset(left, top), Offset(right, top), Offset(cx, cy)),
        SeatColor.ORANGE to listOf(Offset(right, top), Offset(right, bottom), Offset(cx, cy)),
        SeatColor.PINK to listOf(Offset(left, bottom), Offset(right, bottom), Offset(cx, cy))
    )
    for ((seat, pts) in triangles) {
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            lineTo(pts[1].x, pts[1].y)
            lineTo(pts[2].x, pts[2].y)
            close()
        }
        drawPath(path, color = seatAccentColor(seat).copy(alpha = 0.85f))
        drawPath(path, color = ArcadeNavy, style = Stroke(width = cell * 0.04f))
    }

    drawCircle(
        color = centerGlow.copy(alpha = 0.35f),
        radius = side * 0.24f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White,
        radius = side * 0.14f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawStyledToken(
    center: Offset,
    radius: Float,
    seat: SeatColor,
    skin: TokenSkin,
    isMovable: Boolean
) {
    val mainColor = seatAccentColor(seat)
    val darkColor = seatDarkColor(seat)

    drawCircle(
        color = Color.Black.copy(alpha = 0.45f),
        radius = radius * 1.05f,
        center = center + Offset(0f, radius * 0.16f)
    )

    when (skin) {
        TokenSkin.NEON_DISC -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), mainColor, darkColor),
                    center = center - Offset(radius * 0.25f, radius * 0.25f),
                    radius = radius * 1.3f
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isMovable) 0.95f else 0.6f),
                radius = radius * 0.92f,
                center = center,
                style = Stroke(width = radius * 0.14f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = radius * 0.34f,
                center = center
            )
        }
        TokenSkin.CYBER_HEX -> {
            val path = polygonPath(center, radius, sides = 6)
            drawPath(path, color = mainColor)
            drawPath(path, color = Color.White, style = Stroke(width = radius * 0.16f))
            drawPath(polygonPath(center, radius * 0.45f, sides = 6), color = darkColor)
        }
        TokenSkin.STAR_CORE -> {
            drawCircle(color = darkColor, radius = radius, center = center)
            drawCircle(color = mainColor, radius = radius, center = center, style = Stroke(width = radius * 0.2f))
            drawStarGlyph(center, radius * 0.72f, Color.White)
        }
        TokenSkin.CROWN_GEM -> {
            drawCircle(
                brush = Brush.linearGradient(listOf(mainColor, GoldCoin, darkColor)),
                radius = radius,
                center = center
            )
            drawDiamond(center, radius * 0.56f, Color.White)
            drawCircle(color = GoldCoin, radius = radius * 0.94f, center = center, style = Stroke(width = radius * 0.14f))
        }
    }
}

private fun DrawScope.drawStarGlyph(center: Offset, radius: Float, color: Color) {
    val path = Path()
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

private fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color = color)
}

private fun polygonPath(center: Offset, radius: Float, sides: Int): Path {
    return Path().apply {
        for (i in 0 until sides) {
            val angle = -PI / 2.0 + i * (2.0 * PI / sides)
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

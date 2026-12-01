package com.example.game.rendering

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.data.preferences.AnimationIntensity
import com.example.game.engine.GameState
import com.example.game.engine.TurnPhase
import com.example.game.model.BoardTheme
import com.example.game.model.BoardTransformType
import com.example.game.model.GameMode
import com.example.game.model.SeatColor
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenSkin
import com.example.game.model.TokenState
import com.example.game.model.TreasureKind
import com.example.game.rules.RulesFactory
import com.example.game.special.SpecialModeEngine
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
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

private data class BoardBurstEffect(
    val normCenter: Offset,
    val color: Color,
    val maxRadiusCells: Float
)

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
    val rules = remember(state.mode) { RulesFactory.forMode(state.mode) }
    val gridN = BoardCoordinates.gridSize(spec)
    val palette = remember(boardTheme, state.mode) { BoardVisualThemeResolver.resolve(boardTheme, state.mode) }
    val pathCache = remember { BoardPathCache() }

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

    // Presentation-only delta tracking for physical landing bounce, capture burst & home celebration
    val prevProgressMap = remember(state.matchId) { mutableStateMapOf<Pair<SeatColor, Int>, Int>() }
    var bouncedTokenKey by remember(state.matchId) { mutableStateOf<Pair<SeatColor, Int>?>(null) }
    var tappedTokenKey by remember(state.matchId) { mutableStateOf<Pair<SeatColor, Int>?>(null) }
    var activeBurst by remember(state.matchId) { mutableStateOf<BoardBurstEffect?>(null) }

    val bounceAnim = remember { Animatable(1f) }
    val tapHaloAnim = remember { Animatable(0f) }
    val burstAnim = remember { Animatable(0f) }

    LaunchedEffect(state.tokens, state.moveCount, state.turnNumber) {
        val currentMap = state.tokens.associate { (it.owner to it.id) to it.progress }
        if (prevProgressMap.isNotEmpty() && animationIntensity != AnimationIntensity.MINIMAL) {
            var movedKey: Pair<SeatColor, Int>? = null
            var capturedAt: Offset? = null
            var homeAt: Offset? = null

            for (tok in state.tokens) {
                val key = tok.owner to tok.id
                val oldProg = prevProgressMap[key]
                if (oldProg != null && oldProg != tok.progress) {
                    if (tok.progress >= 0) {
                        movedKey = key
                        if (tok.isFinished(spec) && oldProg < spec.finishStep) {
                            homeAt = BoardCoordinates.finishPositionNormalized(tok.owner, spec)
                        }
                    } else if (oldProg >= 0 && tok.progress < 0) {
                        val oldTok = tok.copy(progress = oldProg)
                        capturedAt = BoardCoordinates.tokenNormalizedPosition(oldTok, spec)
                    }
                }
            }

            if (movedKey != null) {
                bouncedTokenKey = movedKey
                launch {
                    bounceAnim.snapTo(1.28f)
                    bounceAnim.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    )
                    if (bouncedTokenKey == movedKey) bouncedTokenKey = null
                }
            }

            val burstEffect = when {
                homeAt != null -> BoardBurstEffect(homeAt, GoldCoin, 1.55f)
                capturedAt != null -> BoardBurstEffect(capturedAt, CrimsonAlert, 1.45f)
                else -> null
            }
            if (burstEffect != null) {
                activeBurst = burstEffect
                launch {
                    burstAnim.snapTo(0f)
                    burstAnim.animateTo(
                        1f,
                        tween((520 * animationIntensity.speedMultiplier).toInt().coerceAtLeast(120), easing = FastOutSlowInEasing)
                    )
                    activeBurst = null
                }
            }
        }
        prevProgressMap.clear()
        prevProgressMap.putAll(currentMap)
    }

    LaunchedEffect(tappedTokenKey) {
        if (tappedTokenKey != null && animationIntensity != AnimationIntensity.MINIMAL) {
            tapHaloAnim.snapTo(1f)
            tapHaloAnim.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
            tappedTokenKey = null
        }
    }

    // Hide tokens belonging to eliminated players
    val visibleTokens = remember(state.tokens, state.players) {
        state.tokens.filter { !state.playerFor(it.owner).isEliminated }
    }

    // Group tokens sharing a logical coordinate for clean visual stacking offsets & count badges
    val groupedPositions = remember(visibleTokens, spec) {
        visibleTokens.groupBy { token ->
            val p = BoardCoordinates.tokenNormalizedPosition(token, spec)
            "${(p.x * 1000).toInt()}_${(p.y * 1000).toInt()}"
        }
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

    val movableSet: Set<Pair<SeatColor, Int>> = remember(state.phase, state.legalMoves, state.tokens, state.currentSeatIndex) {
        when (state.phase) {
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
    }

    // Compute destination tile indicators for human player's legal moves
    val destinationPreviews: List<Pair<Offset, Color>> = remember(state.phase, state.legalMoves, state.currentSeatIndex, spec) {
        if (state.phase == TurnPhase.CHOOSING_MOVE && !state.currentPlayer.isAI) {
            state.legalMoves.map { move ->
                val targetToken = TokenState(move.tokenId, move.tokenOwner, move.toProgress)
                val pos = BoardCoordinates.tokenNormalizedPosition(targetToken, spec)
                val col = when {
                    move.willCapture -> CrimsonAlert
                    move.willFinish -> GoldCoin
                    else -> seatAccentColor(move.tokenOwner)
                }
                pos to col
            }.distinctBy { "${(it.first.x * 100).toInt()}_${(it.first.y * 100).toInt()}" }
        } else emptyList()
    }

    val specialTileByIdx = remember(state.specialState.specialTiles) {
        state.specialState.specialTiles.associateBy { it.trackIndex }
    }
    val transformByIdx = remember(state.transformedTiles) {
        state.transformedTiles.associateBy { it.trackIndex }
    }
    val zoneByIdx = remember(state.specialState.controlZones) {
        state.specialState.controlZones.associateBy { it.trackIndex }
    }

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
                        tappedTokenKey = candidate.first.owner to candidate.first.id
                        onTokenTap(candidate.first.owner, candidate.first.id)
                    }
                }
            }
    ) {
        val boardSide = size.minDimension
        val cell = boardSide / gridN.toFloat()
        val outerRad = CornerRadius(cell * 0.65f, cell * 0.65f)

        // 1. Layered Tabletop Frame & Recessed Track Bed
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(palette.boardFrameOuter, palette.boardFrameInner)),
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = outerRad
        )
        drawRoundRect(
            color = palette.boardBed,
            topLeft = Offset(cell * 0.08f, cell * 0.08f),
            size = Size(boardSide - cell * 0.16f, boardSide - cell * 0.16f),
            cornerRadius = CornerRadius(cell * 0.58f, cell * 0.58f)
        )

        // 2. Sculpted Corner Bases
        drawTabletopCornerBases(spec.isSpeedBoard, cell, palette, state, pulse)

        // 3. Illustrated Track Tiles
        val trackCount = spec.trackLength
        val isChaosOrMadness = state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS
        for (idx in 0 until trackCount) {
            val centerNorm = BoardCoordinates.trackTileNormalized(idx, spec)
            val nextNorm = BoardCoordinates.trackTileNormalized((idx + 1) % trackCount, spec)
            val center = Offset(centerNorm.x * boardSide, centerNorm.y * boardSide)
            val nextCenter = Offset(nextNorm.x * boardSide, nextNorm.y * boardSide)

            val startOwner = SeatColor.entries.firstOrNull { seat ->
                (if (spec.isSpeedBoard) seat.speedStartIndex else seat.standardStartIndex) == idx
            }
            val isSafe = rules.isSafeSquare(idx, state)
            val isBoost = (state.mode == GameMode.SPEED || state.mode == GameMode.LUDO_RUSH) && idx in spec.boostTrackIndices
            val isPortal = isChaosOrMadness && state.rulesConfig.chaosLab.teleportationEnabled && idx in spec.portalTrackIndices
            val transform = transformByIdx[idx]
            val specialTile = specialTileByIdx[idx]
            val zone = zoneByIdx[idx]

            val (topFill, botFill) = when {
                specialTile?.kind == SpecialTileKind.GLITCH_VOID -> Color(0xFF0A0610) to Color(0xFF030206)
                zone != null -> {
                    val zc = zone.ownerSeat?.let { seatAccentColor(it) } ?: GoldCoin
                    zc.copy(alpha = if (zone.isCrown) 0.44f else 0.30f) to palette.tileSurfaceBottom
                }
                transform?.type == BoardTransformType.SAFE_SANCTUARY -> GoldCoin.copy(alpha = 0.34f) to palette.safeTileBottom
                transform?.type == BoardTransformType.HYPER_BOOST -> LimeGreen.copy(alpha = 0.34f) to palette.tileSurfaceBottom
                specialTile?.kind == SpecialTileKind.HOLY_GROUND -> LimeGreen.copy(alpha = 0.30f) to palette.safeTileBottom
                specialTile?.kind == SpecialTileKind.HAUNTED_GHOST -> NeonPurple.copy(alpha = 0.36f) to palette.tileSurfaceBottom
                specialTile?.kind == SpecialTileKind.WORMHOLE_ALPHA -> ElectricBlue.copy(alpha = 0.38f) to palette.tileSurfaceBottom
                specialTile?.kind == SpecialTileKind.WORMHOLE_BETA -> NeonPink.copy(alpha = 0.38f) to palette.tileSurfaceBottom
                specialTile?.kind == SpecialTileKind.GRAVITY_WELL -> ArcadeOrange.copy(alpha = 0.36f) to palette.tileSurfaceBottom
                startOwner != null -> {
                    seatAccentColor(startOwner).copy(alpha = 0.55f) to seatDarkColor(startOwner).copy(alpha = 0.85f)
                }
                isBoost -> ElectricBlue.copy(alpha = 0.34f) to palette.tileSurfaceBottom
                isPortal -> NeonPurple.copy(alpha = 0.36f) to palette.tileSurfaceBottom
                isSafe -> palette.safeTileTop to palette.safeTileBottom
                else -> palette.tileSurfaceTop to palette.tileSurfaceBottom
            }

            val border = when {
                specialTile?.kind == SpecialTileKind.GLITCH_VOID -> CrimsonAlert.copy(alpha = 0.78f)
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
                isSafe -> GoldCoin.copy(alpha = 0.85f)
                isBoost -> ElectricBlue
                isPortal -> NeonPurple
                else -> palette.tileStroke
            }

            drawIllustratedTrackTile(
                center = center,
                nextCenter = nextCenter,
                cell = cell,
                topColor = topFill,
                bottomColor = botFill,
                borderColor = border,
                highlightColor = palette.tileBevelHighlight,
                isEmphasized = zone != null || specialTile != null || startOwner != null,
                isSafe = isSafe,
                isBoost = isBoost,
                isPortal = isPortal,
                startOwner = startOwner,
                zoneOwner = zone?.ownerSeat,
                isCrownZone = zone?.isCrown == true,
                specialKind = specialTile?.kind,
                transformType = transform?.type,
                dreamRule = state.specialState.activeDreamRule,
                pulse = pulse,
                paths = pathCache
            )
        }

        // 4. Illustrated Home Stretch Lanes with Directional Chevrons
        for (seat in SeatColor.entries) {
            val finishNorm = BoardCoordinates.finishPositionNormalized(seat, spec)
            val finishPx = Offset(finishNorm.x * boardSide, finishNorm.y * boardSide)
            for (step in 0 until spec.homeStretchLength) {
                val norm = BoardCoordinates.homeStretchNormalized(seat, step, spec)
                val center = Offset(norm.x * boardSide, norm.y * boardSide)
                val angle = atan2(finishPx.y - center.y, finishPx.x - center.x)
                drawHomeLaneTile(center, cell, seat, angle, pathCache)
            }
        }

        // 5. Center Home Triangles + Mode Emblem Illustration
        drawCenterHomeIllustration(spec.isSpeedBoard, cell, palette, pulse, pathCache)

        // 6. Treasure Tiles (Treasure Hunt)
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
                    color = tColor.copy(alpha = 0.25f + 0.22f * pulse),
                    radius = cell * 0.40f,
                    center = center
                )
                drawDiamondPath(center, cell * 0.25f, tColor, pathCache.scratchPath)
                drawCircle(color = Color.White.copy(alpha = 0.8f), radius = cell * 0.08f, center = center)
            }
        }

        // 7. Active Meteors
        for (meteor in state.meteors) {
            val norm = BoardCoordinates.trackTileNormalized(meteor.trackIndex, spec)
            val center = Offset(norm.x * boardSide, norm.y * boardSide)
            drawCircle(
                color = CrimsonAlert.copy(alpha = 0.32f + 0.30f * pulse),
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

        // 8. Destination Target Preview Rings for Human Choices
        for ((destNorm, destColor) in destinationPreviews) {
            val destPx = Offset(destNorm.x * boardSide, destNorm.y * boardSide)
            drawCircle(
                color = destColor.copy(alpha = 0.28f + 0.45f * pulse),
                radius = cell * 0.40f,
                center = destPx,
                style = Stroke(width = cell * 0.075f)
            )
            drawCircle(
                color = destColor.copy(alpha = 0.16f),
                radius = cell * 0.32f,
                center = destPx
            )
        }

        // 9. Capture / Home-Entry Celebration Burst Effect
        val burst = activeBurst
        if (burst != null) {
            val bCenter = Offset(burst.normCenter.x * boardSide, burst.normCenter.y * boardSide)
            val p = burstAnim.value
            val bAlpha = (1f - p).coerceIn(0f, 1f)
            drawCircle(
                color = burst.color.copy(alpha = bAlpha * 0.72f),
                radius = cell * (0.4f + burst.maxRadiusCells * p),
                center = bCenter,
                style = Stroke(width = cell * 0.11f * (1f - p * 0.5f))
            )
        }

        // 10. Draw Collectible Tokens with Legal-Move Glow, Selection & Landing Bounce
        val sortedTokens = visibleTokens.sortedBy { if ((it.owner to it.id) in movableSet) 1 else 0 }
        for (token in sortedTokens) {
            val key = token.owner to token.id
            val isMovable = key in movableSet
            val isBounced = key == bouncedTokenKey
            val isTapped = key == tappedTokenKey

            val baseNorm = BoardCoordinates.tokenNormalizedPosition(token, spec)
            val groupKey = "${(baseNorm.x * 1000).toInt()}_${(baseNorm.y * 1000).toInt()}"
            val stackCount = if (token.isInBase()) 1 else (groupedPositions[groupKey]?.size ?: 1)

            val norm = animatedOffsets[key] ?: baseNorm
            val center = Offset(norm.x * boardSide, norm.y * boardSide)
            val scaleMul = (if (isBounced) bounceAnim.value else 1f) *
                (if (isMovable) 1.0f + 0.05f * pulse else 1.0f)
            val baseRadius = cell * 0.36f * scaleMul

            if (isMovable) {
                drawCircle(
                    color = seatAccentColor(token.owner).copy(alpha = 0.25f + 0.35f * pulse),
                    radius = baseRadius * (1.42f + 0.14f * pulse),
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.50f + 0.45f * pulse),
                    radius = baseRadius * (1.28f + 0.10f * pulse),
                    center = center,
                    style = Stroke(width = cell * 0.075f)
                )
            }

            if (isTapped && tapHaloAnim.value > 0.02f) {
                drawCircle(
                    color = Color.White.copy(alpha = tapHaloAnim.value * 0.85f),
                    radius = baseRadius * (1.1f + (1f - tapHaloAnim.value) * 0.6f),
                    center = center,
                    style = Stroke(width = cell * 0.08f)
                )
            }

            if (token.hasShield) {
                drawCircle(
                    color = ElectricBlue.copy(alpha = 0.88f),
                    radius = baseRadius * 1.24f,
                    center = center,
                    style = Stroke(width = cell * 0.07f)
                )
                if (token.shieldHitsRemaining > 1) {
                    drawCircle(
                        color = GoldCoin.copy(alpha = 0.88f),
                        radius = baseRadius * 1.38f,
                        center = center,
                        style = Stroke(width = cell * 0.045f)
                    )
                }
            }

            if (SpecialModeEngine.hasStoneGuard(state, token.owner, token.id)) {
                drawPolygonPath(center, baseRadius * 1.34f, sides = 6, pathCache.scratchPath)
                drawPath(
                    pathCache.scratchPath,
                    color = GoldCoin.copy(alpha = 0.92f),
                    style = Stroke(width = cell * 0.065f)
                )
            }

            val elementType = if (state.mode == GameMode.ELEMENTAL_WAR) {
                state.specialState.elementFor(token.owner)?.element
            } else null

            drawCollectibleToken(
                center = center,
                radius = baseRadius,
                seat = token.owner,
                skin = tokenSkin,
                mode = state.mode,
                elementType = elementType,
                isMovable = isMovable,
                stackCount = stackCount,
                paths = pathCache
            )
        }

        // 11. Outer Mode-Tinted Tabletop Rim
        drawRoundRect(
            color = palette.modeTrim.copy(alpha = 0.72f),
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = outerRad,
            style = Stroke(width = cell * 0.075f)
        )
    }
}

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
import com.example.ui.theme.ChocolateDark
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
import com.example.ui.theme.SeatPurple
import com.example.ui.theme.SeatPurpleDark
import com.example.ui.theme.SeatYellow
import com.example.ui.theme.SeatYellowDark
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
    SeatColor.PURPLE -> SeatPurple
    SeatColor.YELLOW -> SeatYellow
}

fun seatDarkColor(seat: SeatColor): Color = when (seat) {
    SeatColor.PINK -> SeatPinkDark
    SeatColor.BLUE -> SeatBlueDark
    SeatColor.GREEN -> SeatGreenDark
    SeatColor.ORANGE -> SeatOrangeDark
    SeatColor.PURPLE -> SeatPurpleDark
    SeatColor.YELLOW -> SeatYellowDark
}

data class TokenHopVisualState(
    val owner: SeatColor,
    val tokenId: Int,
    val fromProgress: Int,
    val toProgress: Int,
    val hopFraction: Float,
    val isWarpOrTeleport: Boolean = false
)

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
    modifier: Modifier = Modifier,
    hopVisualState: TokenHopVisualState? = null,
    highlightedTrackIndex: Int? = null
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
    val animDuration = (150 * animationIntensity.speedMultiplier).toInt().coerceAtLeast(16)

    // Presentation-only delta tracking for landing bounce, dramatic capture burst & home celebration
    val prevProgressMap = remember(state.matchId) { mutableStateMapOf<Pair<SeatColor, Int>, Int>() }
    var bouncedTokenKey by remember(state.matchId) { mutableStateOf<Pair<SeatColor, Int>?>(null) }
    var tappedTokenKey by remember(state.matchId) { mutableStateOf<Pair<SeatColor, Int>?>(null) }
    var activeBurst by remember(state.matchId) { mutableStateOf<BoardBurstEffect?>(null) }

    val bounceAnim = remember { Animatable(1f) }
    val tapHaloAnim = remember { Animatable(0f) }
    val burstAnim = remember { Animatable(0f) }

    LaunchedEffect(state.tokens, state.moveCount, state.turnNumber, hopVisualState) {
        if (hopVisualState != null) return@LaunchedEffect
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
                    bounceAnim.snapTo(1.30f)
                    bounceAnim.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    )
                    if (bouncedTokenKey == movedKey) bouncedTokenKey = null
                }
            }

            val burstEffect = when {
                homeAt != null -> BoardBurstEffect(homeAt, GoldCoin, 1.85f)
                capturedAt != null -> BoardBurstEffect(capturedAt, CrimsonAlert, 2.0f)
                else -> null
            }
            if (burstEffect != null) {
                activeBurst = burstEffect
                launch {
                    burstAnim.snapTo(0f)
                    burstAnim.animateTo(
                        1f,
                        tween((620 * animationIntensity.speedMultiplier).toInt().coerceAtLeast(120), easing = FastOutSlowInEasing)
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

    val visibleTokens = remember(state.tokens, state.players) {
        state.tokens.filter { !state.playerFor(it.owner).isEliminated }
    }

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

    val movableSet: Set<Pair<SeatColor, Int>> = remember(state.phase, state.legalMoves, state.tokens, state.currentSeatIndex, hopVisualState) {
        if (hopVisualState != null) emptySet()
        else when (state.phase) {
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

    val destinationPreviews: List<Pair<Offset, Color>> = remember(state.phase, state.legalMoves, state.currentSeatIndex, spec, hopVisualState) {
        if (hopVisualState == null && state.phase == TurnPhase.CHOOSING_MOVE && !state.currentPlayer.isAI) {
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
            .pointerInput(state.phase, state.legalMoves, state.tokens, state.currentSeatIndex, hopVisualState) {
                detectTapGestures { tapOffset ->
                    if (hopVisualState != null) return@detectTapGestures
                    if (state.phase != TurnPhase.CHOOSING_MOVE && state.phase != TurnPhase.DISTRIBUTING_LUCKY_SEVEN) {
                        return@detectTapGestures
                    }
                    val boardSide = size.width.toFloat().coerceAtMost(size.height.toFloat())
                    val cellPx = boardSide / gridN.toFloat()
                    val hitRadius = cellPx * 1.1f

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
        val outerRad = CornerRadius(cell * 0.72f, cell * 0.72f)

        // 1. Bubblegum & Chocolate Tabletop Tray Frame
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(palette.boardFrameOuter, palette.boardFrameInner)),
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = outerRad
        )
        drawRoundRect(
            color = palette.boardBed,
            topLeft = Offset(cell * 0.10f, cell * 0.10f),
            size = Size(boardSide - cell * 0.20f, boardSide - cell * 0.20f),
            cornerRadius = CornerRadius(cell * 0.60f, cell * 0.60f)
        )

        // 2. Sculpted Bases (Cross corners or N-gon Pockets)
        drawTabletopCornerBases(spec, cell, palette, state, pulse)

        // 3. Illustrated Track Tiles
        val trackCount = spec.trackLength
        val isChaosOrMadness = state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS
        for (idx in 0 until trackCount) {
            val centerNorm = BoardCoordinates.trackTileNormalized(idx, spec)
            val nextNorm = BoardCoordinates.trackTileNormalized((idx + 1) % trackCount, spec)
            val center = Offset(centerNorm.x * boardSide, centerNorm.y * boardSide)
            val nextCenter = Offset(nextNorm.x * boardSide, nextNorm.y * boardSide)

            val startOwner = state.players.firstOrNull { p ->
                spec.startIndexFor(p.seat) == idx
            }?.seat
            val isSafe = rules.isSafeSquare(idx, state)
            val isBoost = (state.mode == GameMode.SPEED || state.mode == GameMode.LUDO_RUSH) && idx in spec.boostTrackIndices
            val isPortal = isChaosOrMadness && state.rulesConfig.chaosLab.teleportationEnabled && idx in spec.portalTrackIndices
            val transform = transformByIdx[idx]
            val specialTile = specialTileByIdx[idx]
            val zone = zoneByIdx[idx]

            val (topFill, botFill) = when {
                specialTile?.kind == SpecialTileKind.GLITCH_VOID -> Color(0xFF421C2B) to Color(0xFF2B111C)
                zone != null -> {
                    val zc = zone.ownerSeat?.let { seatAccentColor(it) } ?: GoldCoin
                    zc.copy(alpha = if (zone.isCrown) 0.48f else 0.34f) to palette.tileSurfaceBottom
                }
                transform?.type == BoardTransformType.SAFE_SANCTUARY -> Color(0xFFFFF3BE) to Color(0xFFF5D47A)
                transform?.type == BoardTransformType.HYPER_BOOST -> Color(0xFFD5FAEA) to Color(0xFFA2E8CA)
                specialTile?.kind == SpecialTileKind.HOLY_GROUND -> Color(0xFFDDFCEB) to Color(0xFFB4EED1)
                specialTile?.kind == SpecialTileKind.HAUNTED_GHOST -> Color(0xFFF0DFFF) to Color(0xFFD4B5FC)
                specialTile?.kind == SpecialTileKind.WORMHOLE_ALPHA -> Color(0xFFD6F3FF) to Color(0xFFA8E2FA)
                specialTile?.kind == SpecialTileKind.WORMHOLE_BETA -> Color(0xFFFFDCEB) to Color(0xFFFFB8D7)
                specialTile?.kind == SpecialTileKind.GRAVITY_WELL -> Color(0xFFFFE5CF) to Color(0xFFFCC89D)
                startOwner != null -> {
                    seatAccentColor(startOwner).copy(alpha = 0.85f) to seatDarkColor(startOwner).copy(alpha = 0.90f)
                }
                isBoost -> Color(0xFFD9F5FF) to Color(0xFFB0E6FC)
                isPortal -> Color(0xFFF2DCFF) to Color(0xFFDAB8FC)
                isSafe -> palette.safeTileTop to palette.safeTileBottom
                else -> palette.tileSurfaceTop to palette.tileSurfaceBottom
            }

            val border = when {
                specialTile?.kind == SpecialTileKind.GLITCH_VOID -> NeonPink
                zone != null -> zone.ownerSeat?.let { seatAccentColor(it) } ?: GoldCoin
                transform?.type == BoardTransformType.SAFE_SANCTUARY -> GoldCoin
                transform?.type == BoardTransformType.HYPER_BOOST -> LimeGreen
                specialTile?.kind == SpecialTileKind.HOLY_GROUND -> LimeGreen
                specialTile?.kind == SpecialTileKind.HAUNTED_GHOST -> Color(0xFF8A4CE0)
                specialTile?.kind == SpecialTileKind.WORMHOLE_ALPHA -> ElectricBlue
                specialTile?.kind == SpecialTileKind.WORMHOLE_BETA -> NeonPink
                specialTile?.kind == SpecialTileKind.GRAVITY_WELL -> ArcadeOrange
                specialTile?.kind == SpecialTileKind.GLITCH_PORTAL -> ElectricBlue
                specialTile?.kind == SpecialTileKind.GLITCH_UNSTABLE -> NeonPink
                specialTile?.kind == SpecialTileKind.SPIRIT_GATE -> Color(0xFF1BB89A)
                specialTile?.kind == SpecialTileKind.DREAM_NODE -> NeonPurple
                startOwner != null -> ChocolateDark
                isSafe -> GoldCoin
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

            if (highlightedTrackIndex == idx) {
                drawCircle(
                    color = NeonPink.copy(alpha = 0.55f + 0.35f * pulse),
                    radius = cell * 0.62f,
                    center = center,
                    style = Stroke(width = cell * 0.09f)
                )
            }
        }

        // 4. Illustrated Home Stretch Lanes (only for active seats on radial N-gon, all 4 on cross)
        val laneSeats = if (BoardCoordinates.isRadialNGon(spec)) {
            SeatColor.forPlayerCount(spec.playerCount)
        } else {
            SeatColor.forPlayerCount(4)
        }
        for (seat in laneSeats) {
            val finishNorm = BoardCoordinates.finishPositionNormalized(seat, spec)
            val finishPx = Offset(finishNorm.x * boardSide, finishNorm.y * boardSide)
            for (step in 0 until spec.homeStretchLength) {
                val norm = BoardCoordinates.homeStretchNormalized(seat, step, spec)
                val center = Offset(norm.x * boardSide, norm.y * boardSide)
                val angle = atan2(finishPx.y - center.y, finishPx.x - center.x)
                drawHomeLaneTile(center, cell, seat, angle, pathCache)
            }
        }

        // 5. Center Home Polygon + Mode Emblem Illustration
        drawCenterHomeIllustration(spec, cell, palette, pulse, pathCache)

        // 6. Treasure Tiles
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
                    radius = cell * 0.42f,
                    center = center
                )
                drawDiamondPath(center, cell * 0.26f, tColor, pathCache.scratchPath)
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = cell * 0.08f, center = center)
            }
        }

        // 7. Active Meteors
        for (meteor in state.meteors) {
            val norm = BoardCoordinates.trackTileNormalized(meteor.trackIndex, spec)
            val center = Offset(norm.x * boardSide, norm.y * boardSide)
            drawCircle(
                color = CrimsonAlert.copy(alpha = 0.34f + 0.28f * pulse),
                radius = cell * 0.42f,
                center = center
            )
            drawCircle(
                color = ArcadeOrange,
                radius = cell * 0.24f,
                center = center,
                style = Stroke(width = cell * 0.075f)
            )
        }

        // 8. Destination Target Preview Rings
        for ((destNorm, destColor) in destinationPreviews) {
            val destPx = Offset(destNorm.x * boardSide, destNorm.y * boardSide)
            drawCircle(
                color = destColor.copy(alpha = 0.32f + 0.45f * pulse),
                radius = cell * 0.42f,
                center = destPx,
                style = Stroke(width = cell * 0.08f)
            )
            drawCircle(
                color = destColor.copy(alpha = 0.16f),
                radius = cell * 0.33f,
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
                color = burst.color.copy(alpha = bAlpha * 0.78f),
                radius = cell * (0.4f + burst.maxRadiusCells * p),
                center = bCenter,
                style = Stroke(width = cell * 0.13f * (1f - p * 0.5f))
            )
            drawCircle(
                color = GoldCoin.copy(alpha = bAlpha * 0.50f),
                radius = cell * (0.2f + burst.maxRadiusCells * 0.65f * p),
                center = bCenter
            )
        }

        // 10. Draw Collectible Tokens (moving hopped token renders on top with arc, squash-stretch, & shadow!)
        val sortedTokens = visibleTokens.sortedBy {
            when {
                hopVisualState != null && it.owner == hopVisualState.owner && it.id == hopVisualState.tokenId -> 2
                (it.owner to it.id) in movableSet -> 1
                else -> 0
            }
        }
        for (token in sortedTokens) {
            val key = token.owner to token.id
            val activeHop = hopVisualState?.takeIf {
                it.owner == token.owner && it.tokenId == token.id
            }
            val isHopping = activeHop != null
            val isMovable = key in movableSet
            val isBounced = key == bouncedTokenKey
            val isTapped = key == tappedTokenKey

            val baseNorm = BoardCoordinates.tokenNormalizedPosition(token, spec)
            val groupKey = "${(baseNorm.x * 1000).toInt()}_${(baseNorm.y * 1000).toInt()}"
            val stackCount = if (token.isInBase() || isHopping) 1 else (groupedPositions[groupKey]?.size ?: 1)

            val groundNorm: Offset
            val liftNormY: Float
            val squashX: Float
            val squashY: Float
            val shadowScale: Float

            if (activeHop != null) {
                val f = activeHop.hopFraction.coerceIn(0f, 1f)
                val p0 = BoardCoordinates.tokenNormalizedPosition(token.copy(progress = activeHop.fromProgress), spec)
                val p1 = BoardCoordinates.tokenNormalizedPosition(token.copy(progress = activeHop.toProgress), spec)
                groundNorm = Offset(p0.x + (p1.x - p0.x) * f, p0.y + (p1.y - p0.y) * f)
                val arcSine = sin(f * PI).toFloat()
                val peakLift = if (activeHop.isWarpOrTeleport) 0.056f else 0.032f
                liftNormY = arcSine * peakLift
                when {
                    f < 0.16f || f > 0.84f -> {
                        squashX = 1.13f
                        squashY = 0.87f
                    }
                    else -> {
                        squashX = 0.93f
                        squashY = 1.10f
                    }
                }
                shadowScale = (1f - 0.28f * arcSine).coerceIn(0.65f, 1f)

                if (activeHop.isWarpOrTeleport) {
                    val startPx = Offset(p0.x * boardSide, p0.y * boardSide)
                    val endPx = Offset(p1.x * boardSide, p1.y * boardSide)
                    drawPortalSwirl(startPx, cell * 0.46f, NeonPink, ElectricBlue, f)
                    drawPortalSwirl(endPx, cell * 0.46f, ElectricBlue, GoldCoin, 1f - f)
                }
            } else {
                groundNorm = animatedOffsets[key] ?: baseNorm
                liftNormY = 0f
                val scaleMul = (if (isBounced) bounceAnim.value else 1f) *
                    (if (isMovable) 1.0f + 0.05f * pulse else 1.0f)
                squashX = scaleMul
                squashY = scaleMul
                shadowScale = 1f
            }

            val shadowCenter = Offset(groundNorm.x * boardSide, groundNorm.y * boardSide)
            val center = Offset(groundNorm.x * boardSide, (groundNorm.y - liftNormY) * boardSide)
            val radiusBase = cell * 0.37f
            val radiusX = radiusBase * squashX
            val radiusY = radiusBase * squashY

            if (isMovable) {
                drawCircle(
                    color = seatAccentColor(token.owner).copy(alpha = 0.25f + 0.35f * pulse),
                    radius = radiusBase * (1.42f + 0.14f * pulse),
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.60f + 0.35f * pulse),
                    radius = radiusBase * (1.28f + 0.10f * pulse),
                    center = center,
                    style = Stroke(width = cell * 0.075f)
                )
            }

            if (isTapped && tapHaloAnim.value > 0.02f) {
                drawCircle(
                    color = Color.White.copy(alpha = tapHaloAnim.value * 0.85f),
                    radius = radiusBase * (1.1f + (1f - tapHaloAnim.value) * 0.6f),
                    center = center,
                    style = Stroke(width = cell * 0.08f)
                )
            }

            if (token.hasShield) {
                drawCircle(
                    color = ElectricBlue.copy(alpha = 0.90f),
                    radius = radiusBase * 1.24f,
                    center = center,
                    style = Stroke(width = cell * 0.07f)
                )
                if (token.shieldHitsRemaining > 1) {
                    drawCircle(
                        color = GoldCoin.copy(alpha = 0.90f),
                        radius = radiusBase * 1.38f,
                        center = center,
                        style = Stroke(width = cell * 0.045f)
                    )
                }
            }

            if (SpecialModeEngine.hasStoneGuard(state, token.owner, token.id)) {
                drawPolygonPath(center, radiusBase * 1.34f, sides = 6, pathCache.scratchPath)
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
                shadowCenter = shadowCenter,
                radiusX = radiusX,
                radiusY = radiusY,
                shadowScale = shadowScale,
                seat = token.owner,
                skin = tokenSkin,
                mode = state.mode,
                elementType = elementType,
                isMovable = isMovable,
                stackCount = stackCount,
                paths = pathCache
            )
        }

        // 11. Outer Chocolate-Candy Rim
        drawRoundRect(
            color = ChocolateDark.copy(alpha = 0.82f),
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = outerRad,
            style = Stroke(width = cell * 0.08f)
        )
    }
}

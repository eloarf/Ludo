package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AnimationIntensity
import com.example.game.model.DiceRollResult
import com.example.game.model.DiceStyle
import com.example.game.model.GameMode
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun AnimatedDiceControl(
    die1: Int,
    die2: Int?,
    isRolling: Boolean,
    canRoll: Boolean,
    accentColor: Color,
    diceStyle: DiceStyle,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    dieSize: Dp = 64.dp,
    rollingTarget: DiceRollResult? = null,
    rollNonce: Int = 0,
    landNonce: Int = 0,
    consecutiveSixes: Int = 0,
    hapticsEnabled: Boolean = true,
    animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    lastRollResult: DiceRollResult? = null,
    gameMode: GameMode = GameMode.CLASSIC
) {
    val haptics = LocalHapticFeedback.current
    // Visual animation randomness is strictly independent from engine gameplay randomness!
    val animRandom = remember { Random.Default }

    var rollingFace1 by remember { mutableIntStateOf(die1) }
    var rollingFace2 by remember { mutableIntStateOf(die2 ?: 1) }
    var isPressed by remember { mutableStateOf(false) }

    val jumpOffsetY = remember { Animatable(0f) }
    val diceScale = remember { Animatable(1f) }
    val diceRotation = remember { Animatable(0f) }
    val impactGlowAlpha = remember { Animatable(0f) }

    // Tumble sequence with progressive deceleration ending cleanly on authoritative result
    LaunchedEffect(isRolling, rollNonce) {
        if (isRolling) {
            val totalMs = when (animationIntensity) {
                AnimationIntensity.FULL -> 840L
                AnimationIntensity.REDUCED -> 420L
                AnimationIntensity.MINIMAL -> 70L
            }
            // Launch lift + spin
            launch {
                diceScale.snapTo(0.86f)
                diceScale.animateTo(1.22f, tween((totalMs * 0.25f).toInt().coerceAtLeast(25), easing = FastOutSlowInEasing))
                diceScale.animateTo(1.06f, tween((totalMs * 0.65f).toInt().coerceAtLeast(35), easing = LinearOutSlowInEasing))
            }
            launch {
                jumpOffsetY.snapTo(0f)
                jumpOffsetY.animateTo(-18f, tween((totalMs * 0.30f).toInt().coerceAtLeast(25), easing = FastOutSlowInEasing))
                jumpOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
            launch {
                diceRotation.snapTo(0f)
                val targetAngle = if (animRandom.nextBoolean()) 540f else -540f
                diceRotation.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(totalMs.toInt().coerceAtLeast(50), easing = FastOutSlowInEasing)
                )
                diceRotation.snapTo(0f)
            }

            // Rapid face-change schedule slowing down smoothly
            val intervals = if (totalMs > 120L) {
                listOf(45L, 55L, 65L, 80L, 95L, 120L, 150L, 180L)
            } else {
                listOf(40L)
            }
            for (stepDelay in intervals) {
                val next1 = ((rollingFace1 + animRandom.nextInt(1, 5)) % 6) + 1
                val next2 = ((rollingFace2 + animRandom.nextInt(1, 5)) % 6) + 1
                rollingFace1 = next1
                rollingFace2 = next2
                delay((stepDelay * animationIntensity.speedMultiplier).toLong().coerceAtLeast(20L))
            }
        } else {
            jumpOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            diceRotation.snapTo(0f)
            diceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    // Impact bounce & celebration ring on authoritative landing
    LaunchedEffect(landNonce) {
        if (landNonce > 0) {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            launch {
                diceScale.snapTo(1.24f)
                diceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                impactGlowAlpha.snapTo(0.9f)
                impactGlowAlpha.animateTo(0f, tween(520))
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "roll_ready_pulse")
    val readyPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (canRoll) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(620),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready_scale"
    )

    val display1 = if (isRolling) rollingFace1 else die1
    val showDie2 = if (isRolling) rollingTarget?.die2 != null else die2 != null
    val display2 = if (showDie2) (if (isRolling) rollingFace2 else die2) else null

    val outcomeBadge = remember(lastRollResult, consecutiveSixes, isRolling) {
        when {
            isRolling -> null
            consecutiveSixes >= 3 -> "3x6 FORFEIT!" to CrimsonAlert
            consecutiveSixes == 2 -> "HOT STREAK x2!" to GoldCoin
            lastRollResult?.isDoubleDice == true -> "2X DICE = ${lastRollResult.total}" to ElectricBlue
            lastRollResult?.hasSix == true -> "6! EXTRA ROLL" to LimeGreen
            else -> null
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedVisibility(
            visible = outcomeBadge != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut()
        ) {
            outcomeBadge?.let { (label, badgeColor) ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.22f),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        val pressScale = if (isPressed) 0.91f else 1f
        val combinedScale = (if (canRoll && !isRolling) readyPulse else diceScale.value) * pressScale

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .offset { IntOffset(0, jumpOffsetY.value.roundToInt()) }
                .clip(RoundedCornerShape(18.dp))
                .pointerInput(canRoll, isRolling) {
                    detectTapGestures(
                        onPress = {
                            if (canRoll && !isRolling) {
                                isPressed = true
                                tryAwaitRelease()
                                isPressed = false
                            }
                        }
                    )
                }
                .clickable(enabled = canRoll && !isRolling) {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onRollClick()
                }
                .scale(combinedScale)
                .testTag("dice_roll_button")
                .semantics {
                    contentDescription = if (canRoll) "Roll dice" else "Dice showing $die1"
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleDieCanvas(
                    value = display1,
                    accentColor = if (lastRollResult?.hasSix == true && !isRolling) GoldCoin else accentColor,
                    style = diceStyle,
                    canRoll = canRoll,
                    impactGlow = impactGlowAlpha.value,
                    isLifted = isRolling,
                    gameMode = gameMode,
                    modifier = Modifier
                        .size(dieSize)
                        .rotate(if (isRolling) diceRotation.value else 0f)
                )
                if (display2 != null) {
                    SingleDieCanvas(
                        value = display2,
                        accentColor = accentColor,
                        style = diceStyle,
                        canRoll = canRoll,
                        impactGlow = impactGlowAlpha.value,
                        isLifted = isRolling,
                        gameMode = gameMode,
                        modifier = Modifier
                            .size(dieSize)
                            .rotate(if (isRolling) -diceRotation.value * 0.85f else 0f)
                    )
                }
            }
        }
    }
}

@Composable
fun SingleDieCanvas(
    value: Int,
    accentColor: Color,
    style: DiceStyle,
    canRoll: Boolean,
    modifier: Modifier = Modifier,
    impactGlow: Float = 0f,
    isLifted: Boolean = false,
    gameMode: GameMode = GameMode.CLASSIC
) {
    val (bgStart, bgEnd, pipColor, borderCol) = when (style) {
        DiceStyle.ARCADE_GLOW -> listOf(Color(0xFF212D63), ArcadeNavyDeep, Color.White, accentColor)
        DiceStyle.PRISM_GLASS -> listOf(Color(0xFF1A5878), Color(0xFF0A1F33), ElectricBlue, ElectricBlue)
        DiceStyle.GOLD_VIP -> listOf(Color(0xFF785511), Color(0xFF2B1C04), GoldCoin, GoldCoin)
        DiceStyle.PLASMA_CUBE -> listOf(NeonPurple, Color(0xFF1B0938), NeonPink, ArcadeOrange)
    }

    val modeRimTint = when (gameMode) {
        GameMode.GLITCH_WORLD -> Color(0xFF00F0FF)
        GameMode.ELEMENTAL_WAR -> ArcadeOrange
        GameMode.COSMIC_CHAOS -> ElectricBlue
        GameMode.KING_OF_THE_BOARD -> GoldCoin
        GameMode.ABSOLUTE_MADNESS -> NeonPink
        GameMode.HAUNTED_LUDO -> Color(0xFFB388FF)
        GameMode.LUDO_RUSH -> LimeGreen
        GameMode.DREAM_LOGIC -> Color(0xFFE0B0FF)
        else -> borderCol
    }

    Canvas(modifier = modifier) {
        val s = size.minDimension
        val corner = s * 0.22f
        val pad = s * 0.06f
        val faceSize = Size(s - pad * 2, s - pad * 2)

        // Dynamic drop shadow when lifted during roll
        drawRoundRect(
            color = Color.Black.copy(alpha = if (isLifted) 0.48f else 0.32f),
            topLeft = Offset(pad, pad + if (isLifted) s * 0.11f else s * 0.05f),
            size = faceSize,
            cornerRadius = CornerRadius(corner, corner)
        )

        if (impactGlow > 0.02f) {
            drawRoundRect(
                color = modeRimTint.copy(alpha = impactGlow * 0.6f),
                topLeft = Offset(0f, 0f),
                size = Size(s, s),
                cornerRadius = CornerRadius(corner * 1.2f, corner * 1.2f),
                style = Stroke(width = s * 0.08f)
            )
        }

        drawRoundRect(
            brush = Brush.linearGradient(listOf(bgStart, bgEnd)),
            topLeft = Offset(pad, pad),
            size = faceSize,
            cornerRadius = CornerRadius(corner, corner)
        )

        // Subtle inner top bevel sheen for physical tabletop feel
        drawRoundRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = Offset(pad + s * 0.05f, pad + s * 0.04f),
            size = Size(faceSize.width - s * 0.10f, faceSize.height * 0.42f),
            cornerRadius = CornerRadius(corner * 0.7f, corner * 0.7f)
        )

        drawRoundRect(
            color = if (canRoll) Color.White else modeRimTint,
            topLeft = Offset(pad, pad),
            size = faceSize,
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = if (canRoll) s * 0.068f else s * 0.05f)
        )

        val pips = when (value.coerceIn(1, 6)) {
            1 -> listOf(0.5f to 0.5f)
            2 -> listOf(0.3f to 0.3f, 0.7f to 0.7f)
            3 -> listOf(0.28f to 0.28f, 0.5f to 0.5f, 0.72f to 0.72f)
            4 -> listOf(0.3f to 0.3f, 0.7f to 0.3f, 0.3f to 0.7f, 0.7f to 0.7f)
            5 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.5f to 0.5f, 0.28f to 0.72f, 0.72f to 0.72f)
            else -> listOf(
                0.3f to 0.26f, 0.7f to 0.26f,
                0.3f to 0.5f, 0.7f to 0.5f,
                0.3f to 0.74f, 0.7f to 0.74f
            )
        }
        val pipRadius = s * 0.09f
        for ((px, py) in pips) {
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = pipRadius * 1.05f,
                center = Offset(px * s, py * s + s * 0.015f)
            )
            drawCircle(
                color = pipColor,
                radius = pipRadius,
                center = Offset(px * s, py * s)
            )
        }
    }
}

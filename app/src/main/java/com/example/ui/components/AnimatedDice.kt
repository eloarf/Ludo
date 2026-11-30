package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.model.DiceStyle
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.delay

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
    dieSize: Dp = 64.dp
) {
    var rollingFace by remember { mutableIntStateOf(die1) }
    LaunchedEffect(isRolling) {
        if (isRolling) {
            var k = 0
            while (isRolling) {
                rollingFace = ((k * 7 + 2) % 6) + 1
                k++
                delay(65L)
            }
        }
    }

    val spin by animateFloatAsState(
        targetValue = if (isRolling) 360f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dice_spin"
    )
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 1.15f else 1.0f,
        animationSpec = tween(durationMillis = 200),
        label = "dice_scale"
    )

    val pulseTransition = rememberInfiniteTransition(label = "roll_ready_pulse")
    val readyPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (canRoll) 1.08f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready_scale"
    )

    val display1 = if (isRolling) rollingFace else die1
    val display2 = if (die2 != null) (if (isRolling) ((rollingFace + 2) % 6) + 1 else die2) else null

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = canRoll && !isRolling, onClick = onRollClick)
            .scale(if (canRoll && !isRolling) readyPulse else scale)
            .testTag("dice_roll_button")
            .semantics {
                contentDescription = if (canRoll) "Roll dice" else "Dice showing $die1"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SingleDieCanvas(
            value = display1,
            accentColor = accentColor,
            style = diceStyle,
            canRoll = canRoll,
            modifier = Modifier
                .size(dieSize)
                .rotate(if (isRolling) spin else 0f)
        )
        if (display2 != null) {
            SingleDieCanvas(
                value = display2,
                accentColor = accentColor,
                style = diceStyle,
                canRoll = canRoll,
                modifier = Modifier
                    .size(dieSize)
                    .rotate(if (isRolling) -spin else 0f)
            )
        }
    }
}

@Composable
fun SingleDieCanvas(
    value: Int,
    accentColor: Color,
    style: DiceStyle,
    canRoll: Boolean,
    modifier: Modifier = Modifier
) {
    val (bgStart, bgEnd, pipColor, borderCol) = when (style) {
        DiceStyle.ARCADE_GLOW -> listOf(Color(0xFF1D2857), ArcadeNavyDeep, Color.White, accentColor)
        DiceStyle.PRISM_GLASS -> listOf(Color(0xFF174A66), Color(0xFF0A1F33), ElectricBlue, ElectricBlue)
        DiceStyle.GOLD_VIP -> listOf(Color(0xFF66480D), Color(0xFF2B1C04), GoldCoin, GoldCoin)
        DiceStyle.PLASMA_CUBE -> listOf(NeonPurple, Color(0xFF1B0938), NeonPink, ArcadeOrange)
    }

    Canvas(modifier = modifier) {
        val s = size.minDimension
        val corner = s * 0.22f
        val pad = s * 0.06f

        drawRoundRect(
            brush = Brush.linearGradient(listOf(bgStart, bgEnd)),
            topLeft = Offset(pad, pad),
            size = Size(s - pad * 2, s - pad * 2),
            cornerRadius = CornerRadius(corner, corner)
        )

        drawRoundRect(
            color = if (canRoll) Color.White else borderCol,
            topLeft = Offset(pad, pad),
            size = Size(s - pad * 2, s - pad * 2),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = if (canRoll) s * 0.065f else s * 0.045f)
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
        val pipRadius = s * 0.088f
        for ((px, py) in pips) {
            drawCircle(
                color = pipColor,
                radius = pipRadius,
                center = Offset(px * s, py * s)
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AnimationIntensity
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    animationIntensity: AnimationIntensity,
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.55f) }
    val contentAlpha = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "splash_geo")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing)),
        label = "splash_orbit"
    )

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(420))
        logoScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 260f))
        val waitMs = when (animationIntensity) {
            AnimationIntensity.FULL -> 1650L
            AnimationIntensity.REDUCED -> 900L
            AnimationIntensity.MINIMAL -> 350L
        }
        delay(waitMs)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1B1F4B), ArcadeNavy, ArcadeNavyDeep)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Animated Geometric Halo & Floating Particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.34f

            drawCircle(
                color = NeonPink.copy(alpha = 0.22f),
                radius = baseR * 1.15f,
                center = Offset(cx, cy),
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = ElectricBlue.copy(alpha = 0.25f),
                radius = baseR * 0.85f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f)
            )

            val colors = listOf(NeonPink, ElectricBlue, LimeGreen, ArcadeOrange)
            for (i in 0 until 8) {
                val rad = (orbitAngle * PI / 180.0) + (i * PI / 4.0)
                val dist = baseR * (if (i % 2 == 0) 1.15f else 0.85f)
                val px = cx + (dist * cos(rad)).toFloat()
                val py = cy + (dist * sin(rad)).toFloat()
                drawCircle(
                    color = colors[i % colors.size].copy(alpha = 0.85f),
                    radius = if (i % 2 == 0) 9f else 6f,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .alpha(contentAlpha.value)
                .scale(logoScale.value)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NeonPink, NeonPurple, ElectricBlue))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Casino,
                    contentDescription = "Ludo Chaos",
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(52.dp)
                        .rotate(if (animationIntensity == AnimationIntensity.MINIMAL) 0f else orbitAngle * 0.12f)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "LUDO CHAOS",
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "A game by FRAOLE",
                style = MaterialTheme.typography.titleLarge,
                color = GoldCoin,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = "FRAOLE STUDIO • INDIE ARCADE",
                style = MaterialTheme.typography.labelSmall,
                color = WarmCream.copy(alpha = 0.72f)
            )
        }
    }
}

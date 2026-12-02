package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AnimationIntensity
import com.example.game.model.AppBackgroundStyle
import com.example.game.model.PlayerAvatar
import com.example.game.model.ProfileFrame
import com.example.game.model.VictoryEffectStyle
import com.example.ui.theme.ArcadeCardBorder
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.CandyLavender
import com.example.ui.theme.CandyMint
import com.example.ui.theme.CandyRose
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.ChocolateMilk
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StrawberryFrost
import com.example.ui.theme.TextOnChocolate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmCream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcadeBackground(
    modifier: Modifier = Modifier,
    style: AppBackgroundStyle = AppBackgroundStyle.MIDNIGHT_NEON,
    animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    content: @Composable () -> Unit
) {
    val (bgColors, orb1, orb2) = when (style) {
        AppBackgroundStyle.MIDNIGHT_NEON -> Triple(
            listOf(Color(0xFFFFEFF5), ArcadeNavy, Color(0xFFFBE2D6)),
            CandyRose,
            Color(0xFFFFCDA8)
        )
        AppBackgroundStyle.CANDY_CREAM -> Triple(
            listOf(Color(0xFFFFEAF3), Color(0xFFFFF6F0), Color(0xFFE8FAF2)),
            CandyRose,
            CandyMint
        )
        AppBackgroundStyle.DEEP_GALAXY -> Triple(
            listOf(Color(0xFFF5ECFF), Color(0xFFFFF2FA), Color(0xFFE7F5FF)),
            CandyLavender,
            ElectricBlue
        )
        AppBackgroundStyle.ROYAL_SLATE -> Triple(
            listOf(Color(0xFFFFF4E3), Color(0xFFFAE6D2), Color(0xFFF5D8C3)),
            GoldCoin,
            ArcadeOrange
        )
    }

    val animateOrbs = animationIntensity != AnimationIntensity.MINIMAL
    val infinite = rememberInfiniteTransition(label = "bg_orbs")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase"
    )

    Box(
        modifier = modifier.background(Brush.verticalGradient(colors = bgColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = if (animateOrbs) phase else 0.7f
            val w = size.width
            val h = size.height

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb1.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(w * (0.2f + 0.08f * cos(t)), h * (0.18f + 0.05f * sin(t))),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * (0.2f + 0.08f * cos(t)), h * (0.18f + 0.05f * sin(t)))
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb2.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * (0.82f - 0.08f * sin(t)), h * (0.76f + 0.06f * cos(t))),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * (0.82f - 0.08f * sin(t)), h * (0.76f + 0.06f * cos(t)))
            )

            // Playful subtle cocoa-sprinkle pattern
            val step = w / 7f
            for (gx in 1..6) {
                for (gy in 1..10) {
                    val px = gx * step
                    val py = gy * step
                    if (py < h) {
                        drawCircle(
                            color = ChocolateMilk.copy(alpha = 0.06f),
                            radius = 2.6f,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
        content()
    }
}

@Composable
fun ArcadeCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ArcadeCardBorder.copy(alpha = 0.38f),
    containerColor: Color = ArcadeSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "card_press"
    )

    val cardModifier = if (onClick != null) {
        modifier
            .scale(scale)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(24.dp),
        color = containerColor.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    colors: List<Color> = listOf(NeonPink, ChocolateMilk),
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 550f),
        label = "btn_press"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 54.dp),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = ArcadeSurfaceElevated
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .background(
                    brush = if (enabled) Brush.horizontalGradient(colors)
                    else Brush.horizontalGradient(listOf(ArcadeSurfaceElevated, ArcadeSurfaceElevated)),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) TextOnChocolate else TextSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) TextOnChocolate else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ArcadePillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.72f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = ChocolateDark,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null && backIcon != null) {
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                shape = CircleShape,
                color = ArcadeSurface,
                border = BorderStroke(1.4.dp, ChocolateMilk.copy(alpha = 0.45f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = backIcon,
                        contentDescription = "Navigate back",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun PlayerAvatarBadge(
    avatar: PlayerAvatar,
    frame: ProfileFrame,
    level: Int,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "frame_spin")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
        label = "frame_rot"
    )

    val (avatarIcon, avatarBg) = when (avatar) {
        PlayerAvatar.CYBER_ACE -> Icons.Filled.Bolt to listOf(NeonPink, NeonPurple)
        PlayerAvatar.CANDY_SPARK -> Icons.Filled.AutoAwesome to listOf(CandyRose, CandyMint)
        PlayerAvatar.ASTRO_NOVA -> Icons.Filled.RocketLaunch to listOf(ElectricBlue, NeonPurple)
        PlayerAvatar.ROYAL_KNIGHT -> Icons.Filled.Castle to listOf(ArcadeOrange, GoldCoin)
        PlayerAvatar.CHAOS_JOKER -> Icons.Filled.TheaterComedy to listOf(NeonPink, LimeGreen)
        PlayerAvatar.FRAOLE_CROWN -> Icons.Filled.Stars to listOf(GoldCoin, NeonPink)
    }

    val frameBrush = when (frame) {
        ProfileFrame.NONE -> Brush.linearGradient(listOf(ChocolateMilk, ChocolateDark))
        ProfileFrame.NEON_PULSE -> Brush.sweepGradient(listOf(NeonPink, ElectricBlue, NeonPurple, NeonPink))
        ProfileFrame.CANDY_SWIRL -> Brush.sweepGradient(listOf(CandyRose, CandyMint, CandyLavender, CandyRose))
        ProfileFrame.GALAXY_ORBIT -> Brush.sweepGradient(listOf(ElectricBlue, NeonPurple, GoldCoin, ElectricBlue))
        ProfileFrame.CHAMPION_GOLD -> Brush.sweepGradient(listOf(GoldCoin, WarmCream, ArcadeOrange, GoldCoin))
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(if (frame == ProfileFrame.NONE) 0f else spin)
                .clip(CircleShape)
                .background(frameBrush)
        )
        Box(
            modifier = Modifier
                .size(size - 6.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(avatarBg)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = avatarIcon,
                contentDescription = avatar.title,
                tint = TextOnChocolate,
                modifier = Modifier.size(size * 0.5f)
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(20.dp),
            shape = CircleShape,
            color = ArcadeNavyDeep,
            border = BorderStroke(1.2.dp, GoldCoin)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$level",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmCream,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun FraoleStudioPlaque(
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onTap),
        shape = RoundedCornerShape(16.dp),
        color = ChocolateDark,
        border = BorderStroke(1.4.dp, StrawberryFrost)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Stars,
                contentDescription = null,
                tint = StrawberryFrost,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "DESIGNED & DEVELOPED BY FRAOLE",
                style = MaterialTheme.typography.labelSmall,
                color = WarmCream,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun VictoryFireworksOverlay(
    style: VictoryEffectStyle,
    animationIntensity: AnimationIntensity,
    modifier: Modifier = Modifier
) {
    if (animationIntensity == AnimationIntensity.MINIMAL) return

    val infinite = rememberInfiniteTransition(label = "victory_fx")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "fx_prog"
    )

    val palette = when (style) {
        VictoryEffectStyle.NEON_FIREWORKS -> listOf(NeonPink, ElectricBlue, LimeGreen, ChocolateMilk)
        VictoryEffectStyle.CANDY_CONFETTI -> listOf(CandyRose, CandyMint, CandyLavender, WarmCream)
        VictoryEffectStyle.GALAXY_SUPERNOVA -> listOf(ElectricBlue, NeonPurple, GoldCoin, Color.White)
        VictoryEffectStyle.GOLD_SHOWER -> listOf(GoldCoin, ArcadeOrange, WarmCream, GoldCoin)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val count = if (animationIntensity == AnimationIntensity.FULL) 34 else 16
        for (i in 0 until count) {
            val seedX = ((i * 73 + 19) % 100) / 100f
            val speed = 0.7f + ((i * 29) % 10) / 15f
            val y = ((progress * speed + (i * 0.13f)) % 1f) * h
            val x = w * seedX + sin(progress * 6.28f + i) * 18f
            val col = palette[i % palette.size]
            drawCircle(
                color = col.copy(alpha = 0.85f),
                radius = 5f + (i % 4) * 1.5f,
                center = Offset(x, y)
            )
        }

        val bursts = listOf(Offset(w * 0.25f, h * 0.22f), Offset(w * 0.75f, h * 0.28f))
        bursts.forEachIndexed { bIdx, center ->
            val phase = (progress + bIdx * 0.5f) % 1f
            val radius = phase * (w * 0.24f)
            val alpha = (1f - phase).coerceIn(0f, 1f)
            val color = palette[bIdx % palette.size]
            for (ray in 0 until 10) {
                val angle = (2.0 * PI * ray) / 10.0
                val pt = Offset(
                    center.x + (radius * cos(angle)).toFloat(),
                    center.y + (radius * sin(angle)).toFloat()
                )
                drawCircle(color = color.copy(alpha = alpha), radius = 4.5f, center = pt)
            }
        }
    }
}

@Composable
fun GameplayParticleBurstOverlay(
    burstTriggerId: Long?,
    accentColor: Color,
    onBurstFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (burstTriggerId == null) return

    val animProgress = remember(burstTriggerId) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(burstTriggerId) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing))
        onBurstFinished()
    }

    val p = animProgress.value
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.36f
        val alpha = (1f - p).coerceIn(0f, 1f)

        drawCircle(
            color = accentColor.copy(alpha = alpha * 0.55f),
            radius = maxR * p,
            center = Offset(cx, cy),
            style = Stroke(width = 6f * (1f - p * 0.6f))
        )

        for (i in 0 until 16) {
            val angle = (2.0 * PI * i) / 16.0
            val dist = maxR * (0.25f + p * 0.9f)
            val pt = Offset(cx + (dist * cos(angle)).toFloat(), cy + (dist * sin(angle)).toFloat())
            val dotColor = if (i % 2 == 0) accentColor else GoldCoin
            drawCircle(
                color = dotColor.copy(alpha = alpha),
                radius = 7f * (1f - p * 0.5f),
                center = pt
            )
        }
    }
}

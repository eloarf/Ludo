package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BubblegumChocolateColorScheme = lightColorScheme(
    primary = NeonPink,
    onPrimary = Color.White,
    primaryContainer = StrawberryFrost,
    onPrimaryContainer = ChocolateDark,
    secondary = ChocolateMilk,
    onSecondary = TextOnChocolate,
    secondaryContainer = ArcadeSurfaceElevated,
    onSecondaryContainer = ChocolateDark,
    tertiary = LimeGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8F7E8),
    onTertiaryContainer = Color(0xFF0F4D2E),
    background = ArcadeNavy,
    onBackground = TextPrimary,
    surface = ArcadeSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ArcadeCardBorder,
    error = CrimsonAlert,
    onError = Color.White
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun LudoChaosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BubblegumChocolateColorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArcadeDarkColorScheme = darkColorScheme(
    primary = NeonPink,
    onPrimary = TextPrimary,
    primaryContainer = NeonPurple,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricBlue,
    onSecondary = ArcadeNavyDeep,
    secondaryContainer = ArcadeSurfaceElevated,
    onSecondaryContainer = ElectricBlue,
    tertiary = LimeGreen,
    onTertiary = ArcadeNavyDeep,
    tertiaryContainer = ArcadeSurfaceElevated,
    onTertiaryContainer = LimeGreen,
    background = ArcadeNavy,
    onBackground = TextPrimary,
    surface = ArcadeSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ArcadeCardBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LudoChaosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArcadeDarkColorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content
    )
}

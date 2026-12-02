package com.example.game.rendering

import androidx.compose.ui.graphics.Color
import com.example.game.model.BoardTheme
import com.example.game.model.GameMode
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.ChocolateDark
import com.example.ui.theme.ChocolateMilk
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple

enum class ModeEmblemKind {
    CLASSIC_COMPASS,
    CHAOS_VORTEX,
    SPEED_BOLT,
    TREASURE_GEM,
    TEAM_ALLIANCE,
    GLITCH_MATRIX,
    ELEMENTAL_WHEEL,
    COSMIC_PLANET,
    KING_CROWN,
    MADNESS_NOVA,
    HAUNTED_SPIRIT,
    RUSH_TURBO,
    DREAM_PRISM
}

data class BoardVisualPalette(
    val boardFrameOuter: Color,
    val boardFrameInner: Color,
    val boardBed: Color,
    val tileSurfaceTop: Color,
    val tileSurfaceBottom: Color,
    val tileBevelHighlight: Color,
    val tileStroke: Color,
    val safeTileTop: Color,
    val safeTileBottom: Color,
    val centerGlow: Color,
    val modeTrim: Color,
    val emblemKind: ModeEmblemKind
)

object BoardVisualThemeResolver {

    fun resolve(theme: BoardTheme, mode: GameMode): BoardVisualPalette = when (mode) {
        GameMode.GLITCH_WORLD -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF532C36),
            boardFrameInner = ChocolateDark,
            boardBed = Color(0xFFF6DFEA),
            tileSurfaceTop = Color(0xFFFFF5FA),
            tileSurfaceBottom = Color(0xFFF5D8E8),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = Color(0xFF8C3B69),
            safeTileTop = Color(0xFFD7F7FA),
            safeTileBottom = Color(0xFFB3E8F2),
            centerGlow = Color(0xFF1BA9E0),
            modeTrim = NeonPink,
            emblemKind = ModeEmblemKind.GLITCH_MATRIX
        )
        GameMode.ELEMENTAL_WAR -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF693B25),
            boardFrameInner = ChocolateDark,
            boardBed = Color(0xFFF9E5D5),
            tileSurfaceTop = Color(0xFFFFFBF4),
            tileSurfaceBottom = Color(0xFFF7DEC8),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = ChocolateMilk,
            safeTileTop = Color(0xFFFFECB8),
            safeTileBottom = Color(0xFFF5D482),
            centerGlow = ArcadeOrange,
            modeTrim = ArcadeOrange,
            emblemKind = ModeEmblemKind.ELEMENTAL_WHEEL
        )
        GameMode.COSMIC_CHAOS -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF4A2B5E),
            boardFrameInner = Color(0xFF2D173D),
            boardBed = Color(0xFFF0E4FB),
            tileSurfaceTop = Color(0xFFFCF7FF),
            tileSurfaceBottom = Color(0xFFE9D8FA),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = Color(0xFF6B4899),
            safeTileTop = Color(0xFFD9F3FF),
            safeTileBottom = Color(0xFFB3E3FA),
            centerGlow = ElectricBlue,
            modeTrim = NeonPurple,
            emblemKind = ModeEmblemKind.COSMIC_PLANET
        )
        GameMode.KING_OF_THE_BOARD -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF6E431E),
            boardFrameInner = ChocolateDark,
            boardBed = Color(0xFFFBF0DA),
            tileSurfaceTop = Color(0xFFFFFCF3),
            tileSurfaceBottom = Color(0xFFF8E6C3),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = Color(0xFF8A5922),
            safeTileTop = Color(0xFFFFEBA8),
            safeTileBottom = Color(0xFFF7D468),
            centerGlow = GoldCoin,
            modeTrim = GoldCoin,
            emblemKind = ModeEmblemKind.KING_CROWN
        )
        GameMode.ABSOLUTE_MADNESS -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF7D234E),
            boardFrameInner = ChocolateDark,
            boardBed = Color(0xFFFFE3EF),
            tileSurfaceTop = Color(0xFFFFF6FA),
            tileSurfaceBottom = Color(0xFFFFD1E5),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = Color(0xFF9C2960),
            safeTileTop = Color(0xFFFFF0C7),
            safeTileBottom = Color(0xFFFCD983),
            centerGlow = NeonPink,
            modeTrim = NeonPink,
            emblemKind = ModeEmblemKind.MADNESS_NOVA
        )
        GameMode.HAUNTED_LUDO -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF4F345C),
            boardFrameInner = Color(0xFF2D1B38),
            boardBed = Color(0xFFF2E7FA),
            tileSurfaceTop = Color(0xFFFCF8FF),
            tileSurfaceBottom = Color(0xFFEAD9F7),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = Color(0xFF6D4B82),
            safeTileTop = Color(0xFFD5F7E6),
            safeTileBottom = Color(0xFFADEAD0),
            centerGlow = Color(0xFF8A54E6),
            modeTrim = Color(0xFF9C5EFF),
            emblemKind = ModeEmblemKind.HAUNTED_SPIRIT
        )
        GameMode.LUDO_RUSH -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF5E3426),
            boardFrameInner = ChocolateDark,
            boardBed = Color(0xFFEFF8F2),
            tileSurfaceTop = Color(0xFFFFFCF7),
            tileSurfaceBottom = Color(0xFFE0F4E8),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = ChocolateMilk,
            safeTileTop = Color(0xFFD8F7EA),
            safeTileBottom = Color(0xFFB4EDD6),
            centerGlow = LimeGreen,
            modeTrim = LimeGreen,
            emblemKind = ModeEmblemKind.RUSH_TURBO
        )
        GameMode.DREAM_LOGIC -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF633669),
            boardFrameInner = Color(0xFF391B3D),
            boardBed = Color(0xFFFAEAF8),
            tileSurfaceTop = Color(0xFFFFF7FE),
            tileSurfaceBottom = Color(0xFFF5DDF3),
            tileBevelHighlight = Color.White.copy(alpha = 0.65f),
            tileStroke = Color(0xFF854D8D),
            safeTileTop = Color(0xFFF0DFFF),
            safeTileBottom = Color(0xFFDFBDFC),
            centerGlow = Color(0xFFB87BFF),
            modeTrim = Color(0xFFB87BFF),
            emblemKind = ModeEmblemKind.DREAM_PRISM
        )
        else -> {
            val emblem = when (mode) {
                GameMode.CHAOS -> ModeEmblemKind.CHAOS_VORTEX
                GameMode.SPEED -> ModeEmblemKind.SPEED_BOLT
                GameMode.TREASURE_HUNT -> ModeEmblemKind.TREASURE_GEM
                GameMode.TEAM_BATTLE -> ModeEmblemKind.TEAM_ALLIANCE
                else -> ModeEmblemKind.CLASSIC_COMPASS
            }
            when (theme) {
                BoardTheme.NEON_ARCADE -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF5D3123), // Rich Chocolate Wood Tray
                    boardFrameInner = ChocolateDark,
                    boardBed = Color(0xFFFFEFE6), // Strawberry Cream Tray Bed
                    tileSurfaceTop = Color(0xFFFFFBF6), // Whipped Cream Tile
                    tileSurfaceBottom = Color(0xFFFBE2D6), // Warm Peach-Cocoa Edge
                    tileBevelHighlight = Color.White.copy(alpha = 0.72f),
                    tileStroke = ChocolateMilk,
                    safeTileTop = Color(0xFFFFF0C4),
                    safeTileBottom = Color(0xFFF7D686),
                    centerGlow = NeonPink,
                    modeTrim = NeonPink,
                    emblemKind = emblem
                )
                BoardTheme.CYBER_VIOLET -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF8A2B5E), // Bubblegum Berry Fudge Tray
                    boardFrameInner = Color(0xFF4F1634),
                    boardBed = Color(0xFFFFE6F2),
                    tileSurfaceTop = Color(0xFFFFF7FB),
                    tileSurfaceBottom = Color(0xFFFFD4E8),
                    tileBevelHighlight = Color.White.copy(alpha = 0.72f),
                    tileStroke = Color(0xFF8C3665),
                    safeTileTop = Color(0xFFF2DEFF),
                    safeTileBottom = Color(0xFFDAB6FC),
                    centerGlow = NeonPurple,
                    modeTrim = NeonPink,
                    emblemKind = emblem
                )
                BoardTheme.SOLAR_FLARE -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF7D451B), // Caramel Toffee Tray
                    boardFrameInner = Color(0xFF47240B),
                    boardBed = Color(0xFFFFF1DF),
                    tileSurfaceTop = Color(0xFFFFFBF3),
                    tileSurfaceBottom = Color(0xFFFDE0BE),
                    tileBevelHighlight = Color.White.copy(alpha = 0.72f),
                    tileStroke = Color(0xFF8A5124),
                    safeTileTop = Color(0xFFFFEAC2),
                    safeTileBottom = Color(0xFFF5CA76),
                    centerGlow = ArcadeOrange,
                    modeTrim = ArcadeOrange,
                    emblemKind = emblem
                )
                BoardTheme.EMERALD_MATRIX -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF285C47), // Mint Chocolate Chip Tray
                    boardFrameInner = Color(0xFF153628),
                    boardBed = Color(0xFFEAF9F2),
                    tileSurfaceTop = Color(0xFFF8FFFC),
                    tileSurfaceBottom = Color(0xFFD3F2E4),
                    tileBevelHighlight = Color.White.copy(alpha = 0.72f),
                    tileStroke = Color(0xFF2E6B51),
                    safeTileTop = Color(0xFFFFF3C7),
                    safeTileBottom = Color(0xFFF2D680),
                    centerGlow = LimeGreen,
                    modeTrim = LimeGreen,
                    emblemKind = emblem
                )
            }
        }
    }
}

package com.example.game.rendering

import androidx.compose.ui.graphics.Color
import com.example.game.model.BoardTheme
import com.example.game.model.GameMode
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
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
            boardFrameOuter = Color(0xFF0A0F24),
            boardFrameInner = Color(0xFF050611),
            boardBed = Color(0xFF070917),
            tileSurfaceTop = Color(0xFF172042),
            tileSurfaceBottom = Color(0xFF0E132B),
            tileBevelHighlight = Color(0xFF00F0FF).copy(alpha = 0.25f),
            tileStroke = Color(0xFF00F0FF).copy(alpha = 0.55f),
            safeTileTop = Color(0xFF19364A),
            safeTileBottom = Color(0xFF0D1D2B),
            centerGlow = Color(0xFF00F0FF),
            modeTrim = Color(0xFF00F0FF),
            emblemKind = ModeEmblemKind.GLITCH_MATRIX
        )
        GameMode.ELEMENTAL_WAR -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF1E2236),
            boardFrameInner = Color(0xFF0D101B),
            boardBed = Color(0xFF111626),
            tileSurfaceTop = Color(0xFF242D4A),
            tileSurfaceBottom = Color(0xFF161D33),
            tileBevelHighlight = Color.White.copy(alpha = 0.14f),
            tileStroke = Color(0xFF56689E),
            safeTileTop = Color(0xFF3E341A),
            safeTileBottom = Color(0xFF241D0E),
            centerGlow = ArcadeOrange,
            modeTrim = ArcadeOrange,
            emblemKind = ModeEmblemKind.ELEMENTAL_WHEEL
        )
        GameMode.COSMIC_CHAOS -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF120E36),
            boardFrameInner = Color(0xFF050717),
            boardBed = Color(0xFF080A21),
            tileSurfaceTop = Color(0xFF1A2252),
            tileSurfaceBottom = Color(0xFF0E1336),
            tileBevelHighlight = ElectricBlue.copy(alpha = 0.2f),
            tileStroke = Color(0xFF5946BD),
            safeTileTop = Color(0xFF28205A),
            safeTileBottom = Color(0xFF151038),
            centerGlow = ElectricBlue,
            modeTrim = ElectricBlue,
            emblemKind = ModeEmblemKind.COSMIC_PLANET
        )
        GameMode.KING_OF_THE_BOARD -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF2E2212),
            boardFrameInner = Color(0xFF140F08),
            boardBed = Color(0xFF19130B),
            tileSurfaceTop = Color(0xFF362A19),
            tileSurfaceBottom = Color(0xFF21190E),
            tileBevelHighlight = GoldCoin.copy(alpha = 0.24f),
            tileStroke = GoldCoin.copy(alpha = 0.55f),
            safeTileTop = Color(0xFF4F3E18),
            safeTileBottom = Color(0xFF2E220B),
            centerGlow = GoldCoin,
            modeTrim = GoldCoin,
            emblemKind = ModeEmblemKind.KING_CROWN
        )
        GameMode.ABSOLUTE_MADNESS -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF2C0B3F),
            boardFrameInner = Color(0xFF14051F),
            boardBed = Color(0xFF1A0729),
            tileSurfaceTop = Color(0xFF3A1654),
            tileSurfaceBottom = Color(0xFF230B36),
            tileBevelHighlight = NeonPink.copy(alpha = 0.24f),
            tileStroke = NeonPink.copy(alpha = 0.6f),
            safeTileTop = Color(0xFF471F48),
            safeTileBottom = Color(0xFF2B112E),
            centerGlow = NeonPink,
            modeTrim = NeonPink,
            emblemKind = ModeEmblemKind.MADNESS_NOVA
        )
        GameMode.HAUNTED_LUDO -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF1B1530),
            boardFrameInner = Color(0xFF090714),
            boardBed = Color(0xFF0D0A1B),
            tileSurfaceTop = Color(0xFF241D40),
            tileSurfaceBottom = Color(0xFF151029),
            tileBevelHighlight = Color(0xFFB388FF).copy(alpha = 0.18f),
            tileStroke = Color(0xFF6B52A3),
            safeTileTop = Color(0xFF1A3832),
            safeTileBottom = Color(0xFF0F211E),
            centerGlow = Color(0xFF8A6BFF),
            modeTrim = Color(0xFFB388FF),
            emblemKind = ModeEmblemKind.HAUNTED_SPIRIT
        )
        GameMode.LUDO_RUSH -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF102A3D),
            boardFrameInner = Color(0xFF07131E),
            boardBed = Color(0xFF0A1929),
            tileSurfaceTop = Color(0xFF183652),
            tileSurfaceBottom = Color(0xFF0E2136),
            tileBevelHighlight = LimeGreen.copy(alpha = 0.22f),
            tileStroke = ElectricBlue.copy(alpha = 0.65f),
            safeTileTop = Color(0xFF1B3F3B),
            safeTileBottom = Color(0xFF0F2625),
            centerGlow = LimeGreen,
            modeTrim = LimeGreen,
            emblemKind = ModeEmblemKind.RUSH_TURBO
        )
        GameMode.DREAM_LOGIC -> BoardVisualPalette(
            boardFrameOuter = Color(0xFF261B47),
            boardFrameInner = Color(0xFF100B22),
            boardBed = Color(0xFF140E2B),
            tileSurfaceTop = Color(0xFF2E2257),
            tileSurfaceBottom = Color(0xFF1B1438),
            tileBevelHighlight = Color(0xFFE0B0FF).copy(alpha = 0.24f),
            tileStroke = Color(0xFFB388FF).copy(alpha = 0.6f),
            safeTileTop = Color(0xFF3E2963),
            safeTileBottom = Color(0xFF251740),
            centerGlow = Color(0xFFE0B0FF),
            modeTrim = Color(0xFFE0B0FF),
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
                    boardFrameOuter = Color(0xFF1C2752),
                    boardFrameInner = ArcadeNavyDeep,
                    boardBed = Color(0xFF0B112B),
                    tileSurfaceTop = Color(0xFF1E2B5C),
                    tileSurfaceBottom = Color(0xFF121B3D),
                    tileBevelHighlight = Color.White.copy(alpha = 0.16f),
                    tileStroke = Color(0xFF3A4E94),
                    safeTileTop = Color(0xFF3A341C),
                    safeTileBottom = Color(0xFF211D0E),
                    centerGlow = NeonPurple,
                    modeTrim = ElectricBlue,
                    emblemKind = emblem
                )
                BoardTheme.CYBER_VIOLET -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF2E1759),
                    boardFrameInner = Color(0xFF110724),
                    boardBed = Color(0xFF160A2E),
                    tileSurfaceTop = Color(0xFF331B61),
                    tileSurfaceBottom = Color(0xFF1E0E3D),
                    tileBevelHighlight = NeonPink.copy(alpha = 0.2f),
                    tileStroke = Color(0xFF6B36BF),
                    safeTileTop = Color(0xFF472357),
                    safeTileBottom = Color(0xFF291233),
                    centerGlow = NeonPink,
                    modeTrim = NeonPink,
                    emblemKind = emblem
                )
                BoardTheme.SOLAR_FLARE -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF381A12),
                    boardFrameInner = Color(0xFF180B08),
                    boardBed = Color(0xFF1F0E0A),
                    tileSurfaceTop = Color(0xFF422118),
                    tileSurfaceBottom = Color(0xFF29130D),
                    tileBevelHighlight = ArcadeOrange.copy(alpha = 0.2f),
                    tileStroke = Color(0xFF874126),
                    safeTileTop = Color(0xFF4F3214),
                    safeTileBottom = Color(0xFF2E1B09),
                    centerGlow = ArcadeOrange,
                    modeTrim = ArcadeOrange,
                    emblemKind = emblem
                )
                BoardTheme.EMERALD_MATRIX -> BoardVisualPalette(
                    boardFrameOuter = Color(0xFF0E3026),
                    boardFrameInner = Color(0xFF051410),
                    boardBed = Color(0xFF071B15),
                    tileSurfaceTop = Color(0xFF153D32),
                    tileSurfaceBottom = Color(0xFF0B241D),
                    tileBevelHighlight = LimeGreen.copy(alpha = 0.2f),
                    tileStroke = Color(0xFF267860),
                    safeTileTop = Color(0xFF1F4A2F),
                    safeTileBottom = Color(0xFF11291B),
                    centerGlow = LimeGreen,
                    modeTrim = LimeGreen,
                    emblemKind = emblem
                )
            }
        }
    }
}

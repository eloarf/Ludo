package com.example.game.rules

import com.example.game.model.GameMode

object RulesFactory {
    fun forMode(mode: GameMode): ModeRules = when (mode) {
        GameMode.CLASSIC -> ClassicRules()
        GameMode.CHAOS -> ChaosRules()
        GameMode.SPEED -> SpeedRules()
        GameMode.TREASURE_HUNT -> TreasureRules()
        GameMode.TEAM_BATTLE -> TeamRules()
        GameMode.GLITCH_WORLD -> GlitchWorldRules()
        GameMode.ELEMENTAL_WAR -> ElementalWarRules()
        GameMode.COSMIC_CHAOS -> CosmicChaosRules()
        GameMode.KING_OF_THE_BOARD -> KingOfTheBoardRules()
        GameMode.ABSOLUTE_MADNESS -> AbsoluteMadnessRules()
        GameMode.HAUNTED_LUDO -> HauntedLudoRules()
        GameMode.LUDO_RUSH -> LudoRushRules()
        GameMode.DREAM_LOGIC -> DreamLogicRules()
    }
}

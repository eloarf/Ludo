package com.example.game.rules

import com.example.game.model.GameMode

object RulesFactory {
    fun forMode(mode: GameMode): ModeRules = when (mode) {
        GameMode.CLASSIC -> ClassicRules()
        GameMode.CHAOS -> ChaosRules()
        GameMode.SPEED -> SpeedRules()
        GameMode.TREASURE_HUNT -> TreasureRules()
        GameMode.TEAM_BATTLE -> TeamRules()
    }
}

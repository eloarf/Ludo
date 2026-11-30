package com.example.progression

import com.example.game.model.AIDifficulty
import com.example.game.model.GameMode

object XPManager {

    fun xpForLevel(level: Int): Int {
        // Level 1 -> 0, Level 2 -> 200, Level 3 -> 500, Level 4 -> 900...
        if (level <= 1) return 0
        var total = 0
        for (l in 2..level) {
            total += (l - 1) * 200
        }
        return total
    }

    fun levelForXp(xp: Int): Int {
        var level = 1
        while (xp >= xpForXpNext(level)) {
            level++
            if (level >= 99) break
        }
        return level
    }

    fun xpForXpNext(currentLevel: Int): Int = xpForLevel(currentLevel + 1)

    fun calculateMatchXp(
        mode: GameMode,
        humanWon: Boolean,
        capturesMade: Int,
        tokensFinished: Int,
        hadHardAi: Boolean
    ): Int {
        val base = 40
        val winBonus = if (humanWon) 100 else 0
        val modeBonus = when (mode) {
            GameMode.CLASSIC -> 20
            GameMode.CHAOS -> 30
            GameMode.SPEED -> 15
            GameMode.TREASURE_HUNT -> 25
            GameMode.TEAM_BATTLE -> 30
            GameMode.GLITCH_WORLD -> 35
            GameMode.ELEMENTAL_WAR -> 35
            GameMode.COSMIC_CHAOS -> 35
            GameMode.KING_OF_THE_BOARD -> 40
            GameMode.ABSOLUTE_MADNESS -> 45
            GameMode.HAUNTED_LUDO -> 35
            GameMode.LUDO_RUSH -> 25
            GameMode.DREAM_LOGIC -> 40
        }
        val captureBonus = capturesMade * 15
        val finishBonus = tokensFinished * 10
        val hardAiBonus = if (humanWon && hadHardAi) 50 else 0
        return base + winBonus + modeBonus + captureBonus + finishBonus + hardAiBonus
    }
}

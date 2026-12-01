package com.example.progression

import com.example.game.engine.GameState
import com.example.game.model.AIDifficulty
import com.example.game.model.GameMode
import com.example.game.model.PlayerType

data class MatchCompletionContext(
    val finalState: GameState,
    val humanWon: Boolean,
    val totalCapturesLifetime: Int,
    val totalMatchesLifetime: Int,
    val currentWinStreak: Int,
    val totalCoinsLifetime: Int,
    val capturesSufferedInMatch: Int = 0,
    val hadLuckySevenInMatch: Boolean = false
)

object AchievementManager {

    fun evaluateUnlockedAchievements(
        context: MatchCompletionContext,
        alreadyUnlockedIds: Set<String>
    ): List<AchievementId> {
        val state = context.finalState
        val winner = state.winnerSeat?.let { seat -> state.players.firstOrNull { it.seat == seat } }
        val hadHardAi = state.players.any { it.type == PlayerType.AI && it.aiDifficulty == AIDifficulty.HARD }
        val humanCapturesInMatch = state.players.filter { it.type == PlayerType.HUMAN }.sumOf { it.capturesMade }
        val luckySevenSeen = context.hadLuckySevenInMatch ||
            state.pendingChaosEvent?.type?.name == "LUCKY_SEVEN" ||
            state.luckySevenRemaining > 0

        val newlyEarned = mutableListOf<AchievementId>()

        fun awardIf(id: AchievementId, condition: Boolean) {
            if (condition && id.id !in alreadyUnlockedIds) {
                newlyEarned += id
            }
        }

        awardIf(AchievementId.FIRST_VICTORY, context.humanWon)
        awardIf(AchievementId.UNTOUCHABLE, context.humanWon && context.capturesSufferedInMatch == 0)
        awardIf(AchievementId.DESTROYER, humanCapturesInMatch >= 3)
        awardIf(AchievementId.HAT_TRICK, context.currentWinStreak >= 3)
        awardIf(AchievementId.CAPTURE_HUNTER, context.totalCapturesLifetime >= 10)
        awardIf(AchievementId.CAPTURE_LEGEND, context.totalCapturesLifetime >= 25)
        awardIf(AchievementId.CHAOS_SURVIVOR, context.humanWon && (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS))
        awardIf(AchievementId.LUCKY_SEVEN, luckySevenSeen)
        awardIf(AchievementId.SPEED_DEMON, context.humanWon && state.mode == GameMode.SPEED && state.moveCount <= 40)
        awardIf(AchievementId.COMEBACK_KING, context.humanWon && context.capturesSufferedInMatch >= 2)
        awardIf(AchievementId.TREASURE_TYCOON, context.humanWon && state.mode == GameMode.TREASURE_HUNT && (winner?.coins ?: 0) >= 150)
        awardIf(AchievementId.TEAM_CAPTAIN, context.humanWon && state.mode == GameMode.TEAM_BATTLE)
        awardIf(AchievementId.HARD_AI_SLAYER, context.humanWon && hadHardAi)
        awardIf(AchievementId.VETERAN_PLAYER, context.totalMatchesLifetime >= 10)

        return newlyEarned
    }
}

package com.example.data.repository

import com.example.data.database.AchievementRecordEntity
import com.example.data.database.LudoDao
import com.example.data.database.MatchHistoryEntity
import com.example.data.database.ModeStatsEntity
import com.example.data.database.PlayerProfileEntity
import com.example.game.engine.GameState
import com.example.game.engine.GameStateSerializer
import com.example.game.model.AIDifficulty
import com.example.game.model.PlayerType
import com.example.progression.AchievementId
import com.example.progression.AchievementManager
import com.example.progression.MatchCompletionContext
import com.example.progression.XPManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class MatchRewardSummary(
    val xpEarned: Int,
    val newlyUnlockedAchievements: List<AchievementId>,
    val newLevel: Int,
    val leveledUp: Boolean
)

class GameRepository(private val dao: LudoDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val matchHistoryFlow: Flow<List<MatchHistoryEntity>> = dao.observeMatchHistory()
    val modeStatsFlow: Flow<List<ModeStatsEntity>> = dao.observeModeStats()
    val unlockedAchievementsFlow: Flow<List<AchievementRecordEntity>> = dao.observeAchievements()

    suspend fun ensureProfileInitialized(): PlayerProfileEntity {
        val existing = dao.getProfileOnce()
        if (existing != null) return existing
        val created = PlayerProfileEntity()
        dao.upsertProfile(created)
        return created
    }

    suspend fun updateDisplayName(name: String) {
        val current = ensureProfileInitialized()
        val trimmed = name.trim().take(18).ifBlank { "ArcadeAce" }
        dao.upsertProfile(current.copy(displayName = trimmed))
    }

    suspend fun unlockFraoleSecretAchievement(): Boolean {
        val profile = ensureProfileInitialized()
        val rowId = dao.insertAchievementIgnore(
            AchievementRecordEntity(
                achievementId = AchievementId.FRAOLE_HUNTER.id,
                unlockedAtMillis = System.currentTimeMillis()
            )
        )
        if (rowId > 0L) {
            val updatedXp = profile.xp + AchievementId.FRAOLE_HUNTER.xpReward
            val updatedLevel = XPManager.levelForXp(updatedXp)
            dao.upsertProfile(profile.copy(xp = updatedXp, level = updatedLevel))
            return true
        }
        return false
    }

    suspend fun recordCompletedMatch(
        finalState: GameState,
        durationSeconds: Int
    ): MatchRewardSummary {
        if (dao.matchExists(finalState.matchId)) {
            val profile = ensureProfileInitialized()
            return MatchRewardSummary(
                xpEarned = 0,
                newlyUnlockedAchievements = emptyList(),
                newLevel = profile.level,
                leveledUp = false
            )
        }

        val profile = ensureProfileInitialized()
        val winnerSeat = finalState.winnerSeat ?: finalState.currentPlayer.seat
        val winner = finalState.players.firstOrNull { it.seat == winnerSeat } ?: finalState.currentPlayer

        val humanPlayers = finalState.players.filter { it.type == PlayerType.HUMAN }
        val aiPlayers = finalState.players.filter { it.type == PlayerType.AI }
        val humanWon = if (finalState.winnerTeamId != null) {
            humanPlayers.any { it.teamId == finalState.winnerTeamId }
        } else {
            humanPlayers.any { it.seat == winnerSeat }
        }

        val humanCaptures = humanPlayers.sumOf { it.capturesMade }
        val humanFinished = humanPlayers.sumOf { it.tokensFinished }
        val humanCoins = humanPlayers.sumOf { it.coins }
        val hadHardAi = aiPlayers.any { it.aiDifficulty == AIDifficulty.HARD }

        val matchXp = XPManager.calculateMatchXp(
            mode = finalState.mode,
            humanWon = humanWon,
            capturesMade = humanCaptures,
            tokensFinished = humanFinished,
            hadHardAi = hadHardAi
        )

        val newStreak = if (humanWon) profile.currentWinStreak + 1 else 0
        val newBestStreak = maxOf(profile.bestWinStreak, newStreak)
        val newTotalMatches = profile.totalMatches + 1
        val newTotalWins = profile.totalWins + if (humanWon) 1 else 0
        val newTotalCaptures = profile.totalCaptures + humanCaptures
        val newTotalCoins = profile.totalCoinsCollected + humanCoins
        val newTotalTokensHome = profile.totalTokensHome + humanFinished
        val newTotalDuration = profile.totalDurationSeconds + durationSeconds.coerceAtLeast(1)

        // Track human performance against AI difficulty levels present in this match
        val hasEasyAi = aiPlayers.any { it.aiDifficulty == AIDifficulty.EASY }
        val hasMedAi = aiPlayers.any { it.aiDifficulty == AIDifficulty.MEDIUM }
        val hasHardAiOnly = aiPlayers.any { it.aiDifficulty == AIDifficulty.HARD }

        val alreadyUnlocked = dao.getUnlockedAchievementIds().toSet()
        val earnedAchievements = AchievementManager.evaluateUnlockedAchievements(
            context = MatchCompletionContext(
                finalState = finalState,
                humanWon = humanWon,
                totalCapturesLifetime = newTotalCaptures,
                totalMatchesLifetime = newTotalMatches,
                currentWinStreak = newStreak,
                totalCoinsLifetime = newTotalCoins
            ),
            alreadyUnlockedIds = alreadyUnlocked
        )

        val now = System.currentTimeMillis()
        var achievementXp = 0
        val confirmedNewAchievements = mutableListOf<AchievementId>()
        for (ach in earnedAchievements) {
            val rowId = dao.insertAchievementIgnore(
                AchievementRecordEntity(achievementId = ach.id, unlockedAtMillis = now)
            )
            if (rowId > 0L) {
                achievementXp += ach.xpReward
                confirmedNewAchievements += ach
            }
        }

        val totalXpEarned = matchXp + achievementXp
        val updatedXp = profile.xp + totalXpEarned
        val updatedLevel = XPManager.levelForXp(updatedXp)

        dao.upsertProfile(
            profile.copy(
                xp = updatedXp,
                level = updatedLevel,
                totalMatches = newTotalMatches,
                totalWins = newTotalWins,
                currentWinStreak = newStreak,
                bestWinStreak = newBestStreak,
                totalCaptures = newTotalCaptures,
                totalCoinsCollected = newTotalCoins,
                totalTokensHome = newTotalTokensHome,
                totalDurationSeconds = newTotalDuration,
                aiEasyPlayed = profile.aiEasyPlayed + if (humanPlayers.isNotEmpty() && hasEasyAi) 1 else 0,
                aiEasyWins = profile.aiEasyWins + if (humanWon && hasEasyAi) 1 else 0,
                aiMediumPlayed = profile.aiMediumPlayed + if (humanPlayers.isNotEmpty() && hasMedAi) 1 else 0,
                aiMediumWins = profile.aiMediumWins + if (humanWon && hasMedAi) 1 else 0,
                aiHardPlayed = profile.aiHardPlayed + if (humanPlayers.isNotEmpty() && hasHardAiOnly) 1 else 0,
                aiHardWins = profile.aiHardWins + if (humanWon && hasHardAiOnly) 1 else 0
            )
        )

        val existingModeStats = dao.getModeStatsOnce(finalState.mode.name) ?: ModeStatsEntity(finalState.mode.name)
        val fastest = if (humanWon) {
            val prev = existingModeStats.fastestWinSeconds
            if (prev == null || durationSeconds < prev) durationSeconds else prev
        } else existingModeStats.fastestWinSeconds

        dao.upsertModeStats(
            existingModeStats.copy(
                matchesPlayed = existingModeStats.matchesPlayed + 1,
                matchesWon = existingModeStats.matchesWon + if (humanWon) 1 else 0,
                totalCaptures = existingModeStats.totalCaptures + humanCaptures,
                totalCoins = existingModeStats.totalCoins + humanCoins,
                fastestWinSeconds = fastest
            )
        )

        dao.insertMatchHistory(
            MatchHistoryEntity(
                matchId = finalState.matchId,
                modeName = finalState.mode.name,
                winnerName = winner.name,
                winnerSeat = winner.seat.name,
                playerCount = finalState.players.size,
                durationSeconds = durationSeconds,
                totalMoves = finalState.moveCount,
                capturesByWinner = winner.capturesMade,
                coinsByWinner = winner.coins,
                humanWon = humanWon,
                xpEarned = totalXpEarned,
                playedAtMillis = now
            )
        )

        return MatchRewardSummary(
            xpEarned = totalXpEarned,
            newlyUnlockedAchievements = confirmedNewAchievements,
            newLevel = updatedLevel,
            leveledUp = updatedLevel > profile.level
        )
    }

    suspend fun resetAllProgress() {
        dao.clearMatchHistory()
        dao.clearModeStats()
        dao.clearAchievements()
        dao.clearProfile()
        dao.upsertProfile(PlayerProfileEntity())
    }

    fun serializeMatch(state: GameState): String = GameStateSerializer.toJson(state)
    fun deserializeMatch(json: String): GameState? = GameStateSerializer.fromJson(json)
}

package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "ArcadeAce",
    val xp: Int = 0,
    val level: Int = 1,
    val totalMatches: Int = 0,
    val totalWins: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val totalCaptures: Int = 0,
    val totalCoinsCollected: Int = 0,
    val totalTokensHome: Int = 0,
    val totalDurationSeconds: Int = 0,
    val aiEasyPlayed: Int = 0,
    val aiEasyWins: Int = 0,
    val aiMediumPlayed: Int = 0,
    val aiMediumWins: Int = 0,
    val aiHardPlayed: Int = 0,
    val aiHardWins: Int = 0
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: String,
    val modeName: String,
    val winnerName: String,
    val winnerSeat: String,
    val playerCount: Int,
    val durationSeconds: Int,
    val totalMoves: Int,
    val capturesByWinner: Int,
    val coinsByWinner: Int,
    val humanWon: Boolean,
    val xpEarned: Int,
    val playedAtMillis: Long
)

@Entity(tableName = "mode_stats")
data class ModeStatsEntity(
    @PrimaryKey val modeName: String,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalCaptures: Int = 0,
    val totalCoins: Int = 0,
    val fastestWinSeconds: Int? = null
)

@Entity(tableName = "achievement_records")
data class AchievementRecordEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAtMillis: Long
)

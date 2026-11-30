package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LudoDao {

    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC LIMIT 50")
    fun observeMatchHistory(): Flow<List<MatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMatchHistory(entry: MatchHistoryEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM match_history WHERE matchId = :matchId)")
    suspend fun matchExists(matchId: String): Boolean

    @Query("SELECT * FROM mode_stats")
    fun observeModeStats(): Flow<List<ModeStatsEntity>>

    @Query("SELECT * FROM mode_stats WHERE modeName = :modeName")
    suspend fun getModeStatsOnce(modeName: String): ModeStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModeStats(stats: ModeStatsEntity)

    @Query("SELECT * FROM achievement_records ORDER BY unlockedAtMillis DESC")
    fun observeAchievements(): Flow<List<AchievementRecordEntity>>

    @Query("SELECT achievementId FROM achievement_records")
    suspend fun getUnlockedAchievementIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementIgnore(record: AchievementRecordEntity): Long

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()

    @Query("DELETE FROM mode_stats")
    suspend fun clearModeStats()

    @Query("DELETE FROM achievement_records")
    suspend fun clearAchievements()

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()
}

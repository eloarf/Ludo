package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.LudoDatabase
import com.example.data.repository.GameRepository
import com.example.game.engine.GameEngine
import com.example.game.engine.TurnPhase
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.SeatColor
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: LudoDatabase
    private lateinit var repo: GameRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LudoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GameRepository(db.ludoDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ludo Chaos", appName)
    }

    @Test
    fun `recording same match twice awards XP and achievements only once`() = runTest {
        val engine = GameEngine()
        val configs = listOf(
            PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
            PlayerConfig(SeatColor.GREEN, "Bot", PlayerType.AI)
        )
        val finalState = engine.createNewMatch(GameMode.CLASSIC, configs, matchId = "match-unique-1").copy(
            phase = TurnPhase.GAME_OVER,
            winnerSeat = SeatColor.PINK
        )

        val firstReward = repo.recordCompletedMatch(finalState, durationSeconds = 95)
        val secondReward = repo.recordCompletedMatch(finalState, durationSeconds = 95)

        assertEquals(true, firstReward.xpEarned > 0)
        assertEquals(0, secondReward.xpEarned)
        assertEquals(0, secondReward.newlyUnlockedAchievements.size)
        assertEquals(1, db.ludoDao().getProfileOnce()?.totalMatches)
    }
}

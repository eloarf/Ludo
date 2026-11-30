package com.example.game

import com.example.game.ai.AIFactory
import com.example.game.engine.GameEngine
import com.example.game.engine.GameStateSerializer
import com.example.game.engine.TurnPhase
import com.example.game.events.ChaosEventType
import com.example.game.events.EventManager
import com.example.game.model.AIDifficulty
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureTile
import com.example.progression.AchievementId
import com.example.progression.AchievementManager
import com.example.progression.MatchCompletionContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private fun twoPlayerConfigs(
        p1Type: PlayerType = PlayerType.HUMAN,
        p2Type: PlayerType = PlayerType.AI,
        p2Diff: AIDifficulty = AIDifficulty.MEDIUM
    ) = listOf(
        PlayerConfig(SeatColor.PINK, "Alice", p1Type, AIDifficulty.EASY),
        PlayerConfig(SeatColor.GREEN, "Bot", p2Type, p2Diff)
    )

    private fun fourPlayerConfigs() = SeatColor.forPlayerCount(4).mapIndexed { idx, seat ->
        PlayerConfig(seat, "P${idx + 1}", PlayerType.HUMAN, teamId = idx % 2)
    }

    @Test
    fun `1 - rolling a six correctly releases a token from base`() {
        val engine = GameEngine(Random(42))
        val initial = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        val rolled = engine.rollDice(initial, forcedDie1 = 6).state

        assertEquals(TurnPhase.CHOOSING_MOVE, rolled.phase)
        assertEquals(4, rolled.legalMoves.size)
        assertTrue(rolled.legalMoves.all { it.fromProgress == -1 && it.toProgress == 0 })

        val moved = engine.selectMove(rolled, SeatColor.PINK, 0).state
        val token0 = moved.tokens.first { it.owner == SeatColor.PINK && it.id == 0 }
        assertEquals(0, token0.progress)
    }

    @Test
    fun `2 - token cannot leave base without required roll`() {
        val engine = GameEngine(Random(42))
        val initial = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        val rolled = engine.rollDice(initial, forcedDie1 = 4).state

        // All tokens are in base and roll is 4, so no legal moves -> advances to next player
        assertTrue(rolled.legalMoves.isEmpty())
        assertEquals(TurnPhase.WAITING_FOR_ROLL, rolled.phase)
        assertEquals(1, rolled.currentSeatIndex)
        assertTrue(rolled.tokensFor(SeatColor.PINK).all { it.isInBase() })
    }

    @Test
    fun `3 - normal movement advances token progress accurately`() {
        val engine = GameEngine(Random(42))
        var state = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        // Release token 0 with a 6
        state = engine.rollDice(state, forcedDie1 = 6).state
        state = engine.selectMove(state, SeatColor.PINK, 0).state
        // Extra roll on 6: same player rolls 5
        assertEquals(0, state.currentSeatIndex)
        state = engine.rollDice(state, forcedDie1 = 5).state
        state = engine.selectMove(state, SeatColor.PINK, 0).state

        val token0 = state.tokens.first { it.owner == SeatColor.PINK && it.id == 0 }
        assertEquals(5, token0.progress)
    }

    @Test
    fun `4 - movement cannot exceed finishing position when exact roll required`() {
        val engine = GameEngine(Random(42))
        val baseState = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        val nearHomeTokens = baseState.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 54) // finishStep is 56 -> needs 2
            else t
        }
        val state = baseState.copy(tokens = nearHomeTokens)

        // Roll 5 -> cannot move token 0 past 56, cannot release others from base
        val rolledTooHigh = engine.rollDice(state, forcedDie1 = 5).state
        assertTrue(rolledTooHigh.legalMoves.isEmpty())

        // Roll 2 on Pink's turn -> exact finish!
        val rolledExact = engine.rollDice(state, forcedDie1 = 2).state
        assertEquals(1, rolledExact.legalMoves.size)
        assertEquals(56, rolledExact.legalMoves.first().toProgress)
        assertTrue(rolledExact.legalMoves.first().willFinish)
    }

    @Test
    fun `5 - captures send opponent token back to base and grant extra roll`() {
        val engine = GameEngine(Random(42))
        val baseState = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        // Pink start is 0, Green start is 26.
        // Put Pink token 0 at progress 10 (trackIdx 10) and Green token 0 at progress 15 -> globalIdx (26+15)%52 = 41?
        // Wait: we want Green at globalIdx 14 (non-safe): Green progress = (14 - 26 + 52) % 52 = 40.
        // Pink at progress 10 rolls 4 -> lands on 14!
        val tokens = baseState.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 10)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 40)
                else -> t
            }
        }
        val state = baseState.copy(tokens = tokens)
        val rolled = engine.rollDice(state, forcedDie1 = 4).state
        assertTrue(rolled.legalMoves.first { it.tokenId == 0 }.willCapture)

        val result = engine.selectMove(rolled, SeatColor.PINK, 0)
        val greenTok = result.state.tokens.first { it.owner == SeatColor.GREEN && it.id == 0 }
        assertEquals(-1, greenTok.progress) // Sent back to base
        assertEquals(0, result.state.currentSeatIndex) // Extra roll on capture!
        assertEquals(1, result.state.playerFor(SeatColor.PINK).capturesMade)
    }

    @Test
    fun `6 - safe squares prevent captures`() {
        val engine = GameEngine(Random(42))
        val baseState = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        // Track index 8 is a safe star square.
        // Pink progress 5 -> +3 = 8. Green at track 8 -> progress = (8 - 26 + 52) % 52 = 34.
        val tokens = baseState.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 5)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 34)
                else -> t
            }
        }
        val state = baseState.copy(tokens = tokens)
        val rolled = engine.rollDice(state, forcedDie1 = 3).state
        assertFalse(rolled.legalMoves.first { it.tokenId == 0 }.willCapture)

        val afterMove = engine.selectMove(rolled, SeatColor.PINK, 0).state
        val greenTok = afterMove.tokens.first { it.owner == SeatColor.GREEN && it.id == 0 }
        assertEquals(34, greenTok.progress) // Safe, not captured
        assertEquals(1, afterMove.currentSeatIndex) // No extra roll
    }

    @Test
    fun `7 - extra roll rule works on six`() {
        val engine = GameEngine(Random(42))
        val initial = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        val rolled = engine.rollDice(initial, forcedDie1 = 6).state
        val after = engine.selectMove(rolled, SeatColor.PINK, 0).state
        assertEquals(0, after.currentSeatIndex)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, after.phase)
    }

    @Test
    fun `8 - three consecutive sixes forfeit turn`() {
        val engine = GameEngine(Random(42))
        var state = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())

        // 1st six
        state = engine.rollDice(state, forcedDie1 = 6).state
        state = engine.selectMove(state, SeatColor.PINK, 0).state
        assertEquals(0, state.currentSeatIndex)
        assertEquals(1, state.consecutiveSixes)

        // 2nd six
        state = engine.rollDice(state, forcedDie1 = 6).state
        state = engine.selectMove(state, SeatColor.PINK, 0).state
        assertEquals(0, state.currentSeatIndex)
        assertEquals(2, state.consecutiveSixes)

        // 3rd six -> forfeits turn immediately!
        val res3 = engine.rollDice(state, forcedDie1 = 6)
        assertEquals(1, res3.state.currentSeatIndex)
        assertEquals(0, res3.state.consecutiveSixes)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, res3.state.phase)
    }

    @Test
    fun `9 - player wins only when all required tokens reach home`() {
        val engine = GameEngine(Random(42))
        val baseState = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        // 3 tokens finished, 4th token at 54 -> rolling 2 finishes 4th and wins
        val tokens = baseState.tokens.map { t ->
            if (t.owner == SeatColor.PINK) {
                if (t.id < 3) t.copy(progress = 56) else t.copy(progress = 54)
            } else t
        }
        var state = baseState.copy(tokens = tokens)
        assertNull(state.winnerSeat)

        // Move 3rd token from 54 -> 55 (not finished yet -> no win)
        val rolled1 = engine.rollDice(state, forcedDie1 = 1).state
        val after1 = engine.selectMove(rolled1, SeatColor.PINK, 3).state
        assertNull(after1.winnerSeat)
        assertFalse(after1.phase == TurnPhase.GAME_OVER)

        // Now from 55 roll 1 -> 56 -> all 4 tokens finished -> VICTORY
        val stateAt55 = state.copy(tokens = tokens.map { if (it.owner == SeatColor.PINK && it.id == 3) it.copy(progress = 55) else it })
        val rolledWin = engine.rollDice(stateAt55, forcedDie1 = 1).state
        val wonState = engine.selectMove(rolledWin, SeatColor.PINK, 3).state
        assertEquals(TurnPhase.GAME_OVER, wonState.phase)
        assertEquals(SeatColor.PINK, wonState.winnerSeat)
    }

    @Test
    fun `10 - every AI difficulty returns legal moves`() {
        val engine = GameEngine(Random(99))
        val baseState = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs())
        val tokens = baseState.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 12)
            else if (t.owner == SeatColor.PINK && t.id == 1) t.copy(progress = 20)
            else t
        }
        val state = engine.rollDice(baseState.copy(tokens = tokens), forcedDie1 = 6).state
        assertTrue(state.legalMoves.isNotEmpty())

        for (diff in AIDifficulty.entries) {
            val ai = AIFactory.forDifficulty(diff)
            val chosen = ai.chooseMove(state)
            assertNotNull("AI $diff should choose a move", chosen)
            assertTrue("AI $diff move must be in legalMoves", chosen in state.legalMoves)
        }
    }

    @Test
    fun `11 - chaos events never corrupt the board state`() {
        val engine = GameEngine(Random(7))
        val baseState = engine.createNewMatch(
            GameMode.CHAOS,
            twoPlayerConfigs(),
            RulesConfig()
        )
        // Put tokens on valid track squares for both players
        val tokens = baseState.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 10)
                t.owner == SeatColor.PINK && t.id == 1 -> t.copy(progress = 22)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 15)
                else -> t
            }
        }
        var state = baseState.copy(tokens = tokens)

        for (eventType in ChaosEventType.entries) {
            val evt = EventManager.buildEvent(eventType, state, Random(123))
            val (afterEvent, _) = EventManager.applyEvent(state, evt)
            // Verify every token has valid progress within [-1, finishStep]
            for (tok in afterEvent.tokens) {
                assertTrue(
                    "Invalid progress ${tok.progress} after $eventType",
                    tok.progress in -1..afterEvent.boardSpec.finishStep
                )
            }
            // Verify Lucky Seven drains cleanly without soft lock
            var cleanState = afterEvent
            while (cleanState.phase == TurnPhase.DISTRIBUTING_LUCKY_SEVEN) {
                val movable = cleanState.tokensFor(cleanState.currentPlayer.seat)
                    .first { !it.isInBase() && !it.isFinished(cleanState.boardSpec) }
                cleanState = engine.selectLuckySevenToken(cleanState, movable.id).state
            }
            assertTrue(cleanState.phase == TurnPhase.WAITING_FOR_ROLL || cleanState.phase == TurnPhase.GAME_OVER)
            state = cleanState
        }
    }

    @Test
    fun `12 - treasure collection updates coins exactly once`() {
        val engine = GameEngine(Random(42))
        val baseState = engine.createNewMatch(GameMode.TREASURE_HUNT, twoPlayerConfigs())
        val treasureTrackIdx = 5
        val customTreasures = listOf(
            TreasureTile(trackIndex = treasureTrackIdx, kind = TreasureKind.MYSTERY_GEM, collected = false)
        )
        val tokens = baseState.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 2) else t
        }
        val state = baseState.copy(tokens = tokens, treasures = customTreasures)

        val rolled = engine.rollDice(state, forcedDie1 = 3).state // lands on trackIdx 5
        val after = engine.selectMove(rolled, SeatColor.PINK, 0).state

        assertEquals(50, after.playerFor(SeatColor.PINK).coins)
        val targetTile = after.treasures.firstOrNull { it.trackIndex == treasureTrackIdx }
        assertTrue(targetTile == null || targetTile.collected)
    }

    @Test
    fun `13 - team members are not incorrectly captured in Team Battle`() {
        val engine = GameEngine(Random(42))
        val baseState = engine.createNewMatch(GameMode.TEAM_BATTLE, fourPlayerConfigs())
        // Seat 0 (PINK, team 0) and Seat 2 (GREEN, team 0) are teammates!
        // Put GREEN at trackIdx 10 -> GREEN progress = (10 - 26 + 52) % 52 = 36
        // Put PINK at progress 6 -> rolls 4 -> lands on trackIdx 10
        val tokens = baseState.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 6)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 36)
                else -> t
            }
        }
        val state = baseState.copy(tokens = tokens)
        val rolled = engine.rollDice(state, forcedDie1 = 4).state
        assertFalse(rolled.legalMoves.first { it.tokenId == 0 }.willCapture)

        val after = engine.selectMove(rolled, SeatColor.PINK, 0).state
        val greenTok = after.tokens.first { it.owner == SeatColor.GREEN && it.id == 0 }
        assertEquals(36, greenTok.progress) // Teammate stays safely stacked
    }

    @Test
    fun `14 - save and restore preserves complete game state`() {
        val engine = GameEngine(Random(42))
        var state = engine.createNewMatch(GameMode.TREASURE_HUNT, twoPlayerConfigs())
        state = engine.rollDice(state, forcedDie1 = 6).state
        state = engine.selectMove(state, SeatColor.PINK, 0).state
        state = engine.rollDice(state, forcedDie1 = 3).state

        val json = GameStateSerializer.toJson(state)
        val restored = GameStateSerializer.fromJson(json)
        assertNotNull(restored)
        assertEquals(state.matchId, restored!!.matchId)
        assertEquals(state.mode, restored.mode)
        assertEquals(state.turnNumber, restored.turnNumber)
        assertEquals(state.phase, restored.phase)
        assertEquals(state.tokens, restored.tokens)
        assertEquals(state.legalMoves, restored.legalMoves)
        assertEquals(state.treasures, restored.treasures)
    }

    @Test
    fun `15 - achievements are not awarded twice`() {
        val engine = GameEngine(Random(42))
        val finishedState = engine.createNewMatch(GameMode.CLASSIC, twoPlayerConfigs()).copy(
            phase = TurnPhase.GAME_OVER,
            winnerSeat = SeatColor.PINK
        )
        val ctx = MatchCompletionContext(
            finalState = finishedState,
            humanWon = true,
            totalCapturesLifetime = 12,
            totalMatchesLifetime = 1,
            currentWinStreak = 1,
            totalCoinsLifetime = 0
        )

        val firstPass = AchievementManager.evaluateUnlockedAchievements(ctx, emptySet())
        assertTrue(AchievementId.FIRST_VICTORY in firstPass)
        assertTrue(AchievementId.CAPTURE_HUNTER in firstPass)

        val unlockedSet = firstPass.map { it.id }.toSet()
        val secondPass = AchievementManager.evaluateUnlockedAchievements(ctx, unlockedSet)
        assertTrue(secondPass.isEmpty())
    }

    @Test
    fun `16 - speed mode uses shortened track and single token per player`() {
        val engine = GameEngine(Random(42))
        val state = engine.createNewMatch(GameMode.SPEED, twoPlayerConfigs())
        assertEquals(28, state.boardSpec.trackLength)
        assertEquals(1, state.boardSpec.tokensPerPlayer)
        assertEquals(30, state.boardSpec.finishStep)

        // Fast release on 1
        val rolled = engine.rollDice(state, forcedDie1 = 1).state
        assertEquals(1, rolled.legalMoves.size)
        val moved = engine.selectMove(rolled, SeatColor.PINK, 0).state
        assertEquals(0, moved.tokensFor(SeatColor.PINK).first().progress)
    }
}

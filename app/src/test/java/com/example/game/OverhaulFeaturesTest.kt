package com.example.game

import com.example.game.ai.AIFactory
import com.example.game.engine.EngineEffect
import com.example.game.engine.GameEngine
import com.example.game.engine.GameState
import com.example.game.engine.GameStateSerializer
import com.example.game.engine.TurnPhase
import com.example.game.events.ChaosEventType
import com.example.game.events.EventManager
import com.example.game.model.AIDifficulty
import com.example.game.model.BoardSpec
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.rendering.BoardCoordinates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class OverhaulFeaturesTest {

    private fun aiConfigs(count: Int, diff: AIDifficulty = AIDifficulty.MEDIUM, teamBattle: Boolean = false) =
        SeatColor.forPlayerCount(count).mapIndexed { idx, seat ->
            PlayerConfig(
                seat = seat,
                name = "${seat.defaultName} Bot",
                type = PlayerType.AI,
                aiDifficulty = diff,
                teamId = if (teamBattle) idx % 2 else seat.seatNumber
            )
        }

    private fun humanConfigs(count: Int, teamBattle: Boolean = false) =
        SeatColor.forPlayerCount(count).mapIndexed { idx, seat ->
            PlayerConfig(
                seat = seat,
                name = "Player ${idx + 1}",
                type = PlayerType.HUMAN,
                teamId = if (teamBattle) idx % 2 else seat.seatNumber
            )
        }

    private fun playAutoMatch(
        mode: GameMode,
        configs: List<PlayerConfig>,
        rules: RulesConfig = RulesConfig(),
        seed: Long = 314L,
        maxSteps: Int = 5500
    ): GameState {
        val engine = GameEngine(Random(seed))
        var state = engine.createNewMatch(mode, configs, rules)
        var steps = 0

        while (state.phase != TurnPhase.GAME_OVER && steps < maxSteps) {
            steps++
            when (state.phase) {
                TurnPhase.PENDING_CHAOS_EVENT -> {
                    state = engine.confirmChaosEvent(state).state
                }
                TurnPhase.WAITING_FOR_ROLL -> {
                    val ai = AIFactory.forDifficulty(state.currentPlayer.aiDifficulty)
                    ai.chooseAbilityUse(state)?.let { dec ->
                        state = engine.useAbility(state, dec.targetTokenId, dec.targetOpponentSeat, dec.targetOpponentTokenId).state
                    }
                    if (state.phase == TurnPhase.WAITING_FOR_ROLL) {
                        ai.chooseSpecialAbilityUse(state)?.let { sp ->
                            state = engine.useSpecialModeAbility(state, sp.targetTokenId).state
                        }
                    }
                    if (state.phase == TurnPhase.WAITING_FOR_ROLL) {
                        state = engine.rollDice(state).state
                    }
                }
                TurnPhase.CHOOSING_MOVE -> {
                    val ai = AIFactory.forDifficulty(state.currentPlayer.aiDifficulty)
                    val move = ai.chooseMove(state)
                    assertNotNull("AI must return a legal move in $mode", move)
                    assertTrue("Chosen move must exist in legalMoves", move!! in state.legalMoves)
                    state = engine.selectMove(state, move.tokenOwner, move.tokenId, move).state
                }
                TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
                    val ai = AIFactory.forDifficulty(state.currentPlayer.aiDifficulty)
                    val tokId = ai.chooseLuckySevenToken(state)
                    assertNotNull("AI must choose lucky seven token", tokId)
                    state = engine.selectLuckySevenToken(state, tokId!!).state
                }
                TurnPhase.GAME_OVER -> break
            }

            for (tok in state.tokens) {
                assertTrue(
                    "Token ${tok.owner}#${tok.id} out of range (${tok.progress}) in $mode",
                    tok.progress in -1..state.boardSpec.finishStep
                )
            }
        }
        return state
    }

    // ==================== ADAPTIVE STARTING DICE PROBABILITY ====================

    @Test
    fun `adaptive starting probability starts at 30 percent, steps by 8 percent, and caps at 70 percent`() {
        assertEquals(0.30f, GameEngine.adaptiveSixProbability(0), 0.0001f)
        assertEquals(0.38f, GameEngine.adaptiveSixProbability(1), 0.0001f)
        assertEquals(0.46f, GameEngine.adaptiveSixProbability(2), 0.0001f)
        assertEquals(0.54f, GameEngine.adaptiveSixProbability(3), 0.0001f)
        assertEquals(0.62f, GameEngine.adaptiveSixProbability(4), 0.0001f)
        assertEquals(0.70f, GameEngine.adaptiveSixProbability(5), 0.0001f)
        assertEquals(0.70f, GameEngine.adaptiveSixProbability(12), 0.0001f)
    }

    @Test
    fun `adaptive pity counter increments on failed start rolls and resets on six or token exit`() {
        val engine = GameEngine(Random(42))
        var state = engine.createNewMatch(GameMode.CLASSIC, humanConfigs(2))
        assertTrue(GameEngine.isEligibleForAdaptiveStart(state.currentPlayer, state))

        // Player 0 misses start with roll 3 -> failedStartRolls becomes 1
        state = engine.rollDice(state, forcedDie1 = 3).state
        assertEquals(1, state.playerFor(SeatColor.PINK).failedStartRolls)
        assertEquals(1, state.currentSeatIndex)

        // Player 1 misses start with roll 2 -> failedStartRolls becomes 1
        state = engine.rollDice(state, forcedDie1 = 2).state
        assertEquals(1, state.playerFor(SeatColor.GREEN).failedStartRolls)
        assertEquals(0, state.currentSeatIndex)

        // Player 0 misses again -> failedStartRolls becomes 2
        state = engine.rollDice(state, forcedDie1 = 4).state
        assertEquals(2, state.playerFor(SeatColor.PINK).failedStartRolls)

        // Back to Player 0, rolls 6 -> failedStartRolls resets to 0
        state = engine.rollDice(state, forcedDie1 = 5).state
        state = engine.rollDice(state, forcedDie1 = 6).state
        assertEquals(0, state.playerFor(SeatColor.PINK).failedStartRolls)

        // Release token 0 out of base -> no longer eligible for adaptive start
        state = engine.selectMove(state, SeatColor.PINK, 0).state
        assertFalse(GameEngine.isEligibleForAdaptiveStart(state.playerFor(SeatColor.PINK), state))
    }

    @Test
    fun `adaptive starting six rate statistically beats uniform 1-in-6 when eligible`() {
        val engine = GameEngine(Random(2026))
        val baseState = engine.createNewMatch(GameMode.CLASSIC, humanConfigs(2))

        var eligibleSixes = 0
        val trials = 2000
        repeat(trials) {
            val res = engine.rollDice(baseState).state
            if (res.lastRoll?.die1 == 6) eligibleSixes++
        }
        val observedStartRate = eligibleSixes.toDouble() / trials.toDouble()
        assertTrue(
            "Expected adaptive start 6-rate near 0.30 (well above uniform 0.167), was $observedStartRate",
            observedStartRate in 0.25..0.35
        )

        // Put one Pink token on board -> reverts to uniform ~1/6
        val activeState = baseState.copy(
            tokens = baseState.tokens.map {
                if (it.owner == SeatColor.PINK && it.id == 0) it.copy(progress = 5) else it
            }
        )
        assertFalse(GameEngine.isEligibleForAdaptiveStart(activeState.currentPlayer, activeState))
        var normalSixes = 0
        repeat(trials) {
            val res = engine.rollDice(activeState).state
            if (res.lastRoll?.die1 == 6) normalSixes++
        }
        val observedUniformRate = normalSixes.toDouble() / trials.toDouble()
        assertTrue(
            "Expected uniform 6-rate near 0.167 once token is out, was $observedUniformRate",
            observedUniformRate in 0.12..0.22
        )
    }

    // ==================== 2-6 PLAYER GEOMETRY & TEAM BATTLE ====================

    @Test
    fun `2 to 6 player board specs and radial N-gon coordinates are valid and non-overlapping`() {
        for (count in 2..6) {
            val seats = SeatColor.forPlayerCount(count)
            assertEquals(count, seats.size)
            assertEquals(count, seats.distinct().size)

            val spec = BoardSpec.forMatch(GameMode.CLASSIC, count)
            assertEquals(count, spec.playerCount)
            assertTrue(spec.trackLength >= count * 7)

            // Every track tile must be inside [0..1] and distinct from immediate neighbors
            val trackPoints = (0 until spec.trackLength).map { idx ->
                BoardCoordinates.trackTileNormalized(idx, spec)
            }
            trackPoints.forEach { pt ->
                assertTrue("X in bounds for $count players: ${pt.x}", pt.x in 0.01f..0.99f)
                assertTrue("Y in bounds for $count players: ${pt.y}", pt.y in 0.01f..0.99f)
            }
            for (i in trackPoints.indices) {
                val curr = trackPoints[i]
                val next = trackPoints[(i + 1) % trackPoints.size]
                val dist = hypot((next.x - curr.x).toDouble(), (next.y - curr.y).toDouble())
                assertTrue("Adjacent tiles must be separated for $count players (dist=$dist)", dist > 0.015)
            }

            // Every player's base, home stretch, and finish center must be distinct across seats
            val baseCenters = seats.map { seat -> BoardCoordinates.baseSlotNormalized(seat, 0, spec) }
            for (a in baseCenters.indices) {
                for (b in (a + 1) until baseCenters.size) {
                    val d = hypot(
                        (baseCenters[a].x - baseCenters[b].x).toDouble(),
                        (baseCenters[a].y - baseCenters[b].y).toDouble()
                    )
                    assertTrue("Seat bases must not overlap for $count players", d > 0.12)
                }
            }

            val finishPoints = seats.map { seat -> BoardCoordinates.finishPositionNormalized(seat, spec) }
            assertEquals(count, finishPoints.map { "${(it.x * 1000).toInt()},${(it.y * 1000).toInt()}" }.distinct().size)
        }
    }

    @Test
    fun `team battle supports both 2v2 (4 players) and 3v3 (6 players)`() {
        val engine = GameEngine(Random(77))
        val match4 = engine.createNewMatch(GameMode.TEAM_BATTLE, humanConfigs(4, teamBattle = true))
        assertEquals(4, match4.players.size)
        assertEquals(listOf(0, 1, 0, 1), match4.players.map { it.teamId })

        val match6 = engine.createNewMatch(GameMode.TEAM_BATTLE, humanConfigs(6, teamBattle = true))
        assertEquals(6, match6.players.size)
        assertEquals(listOf(0, 1, 0, 1, 0, 1), match6.players.map { it.teamId })

        // In 6-player Team Battle (3v3, trackLength=60), PINK (idx 0) and GREEN (idx 2) are both Team 0
        // Seat 2 start index in 6P is 20. Track tile 5 = PINK progress 5, GREEN progress (5 - 20 + 60) % 60 = 45
        val tokens6 = match6.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 2)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 45)
                else -> t
            }
        }
        val rolled = engine.rollDice(match6.copy(tokens = tokens6), forcedDie1 = 3).state
        assertFalse(rolled.legalMoves.first { it.tokenId == 0 }.willCapture)
        val after = engine.selectMove(rolled, SeatColor.PINK, 0).state
        assertEquals(45, after.tokens.first { it.owner == SeatColor.GREEN && it.id == 0 }.progress)

        // Team 0 victory triggers GAME_OVER when all 3 teammates (PINK, GREEN, PURPLE) finish all tokens
        val winning6 = playAutoMatch(GameMode.TEAM_BATTLE, aiConfigs(6, teamBattle = true), seed = 88L, maxSteps = 7500)
        assertEquals(TurnPhase.GAME_OVER, winning6.phase)
        assertNotNull(winning6.winnerTeamId)
        assertNotNull(winning6.lastPlaceSeat)
    }

    // ==================== MULTI-WINNER CONTINUATION & LAST PLACE ====================

    @Test
    fun `multiplayer individual mode announces rank 1 and continues until only 1 player remains`() {
        val engine = GameEngine(Random(99))
        val base = engine.createNewMatch(GameMode.CLASSIC, humanConfigs(4))
        // Pink: 3 tokens done, token 3 at progress 55 (1 step from finish 56)
        // Blue: 3 tokens done, token 3 at progress 55 (1 step from finish 56)
        // Green: 3 tokens done, token 3 at progress 55 (1 step from finish 56)
        // Orange: all tokens at start (will be 4th / last place)
        val stagedTokens = base.tokens.map { t ->
            when {
                t.owner != SeatColor.ORANGE && t.id < 3 -> t.copy(progress = 56)
                t.owner != SeatColor.ORANGE && t.id == 3 -> t.copy(progress = 55)
                else -> t
            }
        }
        var state = base.copy(tokens = stagedTokens)

        // 1st place: Pink finishes
        state = engine.rollDice(state, forcedDie1 = 1).state
        val res1 = engine.selectMove(state, SeatColor.PINK, 3)
        state = res1.state
        assertTrue(res1.effects.any { it is EngineEffect.PlayerFinishedPlace && it.seat == SeatColor.PINK && it.rank == 1 })
        assertTrue(state.playerFor(SeatColor.PINK).isFinishedMatch)
        assertEquals(1, state.playerFor(SeatColor.PINK).finishRank)
        assertEquals("Game must continue after 1st place in 4P", TurnPhase.WAITING_FOR_ROLL, state.phase)
        assertEquals(SeatColor.BLUE, state.currentPlayer.seat)

        // 2nd place: Blue finishes
        state = engine.rollDice(state, forcedDie1 = 1).state
        val res2 = engine.selectMove(state, SeatColor.BLUE, 3)
        state = res2.state
        assertTrue(res2.effects.any { it is EngineEffect.PlayerFinishedPlace && it.seat == SeatColor.BLUE && it.rank == 2 })
        assertEquals(TurnPhase.WAITING_FOR_ROLL, state.phase)
        assertEquals(SeatColor.GREEN, state.currentPlayer.seat)

        // Verify Pink was skipped once TurnManager wrapped back after Green hadn't finished yet:
        // First let Green miss (roll 4 > needed 1) -> goes to Orange -> Orange misses -> must skip finished Pink & Blue and return to Green!
        state = engine.rollDice(state, forcedDie1 = 4).state
        assertEquals(SeatColor.ORANGE, state.currentPlayer.seat)
        state = engine.rollDice(state, forcedDie1 = 2).state
        assertEquals("Finished Pink & Blue must be skipped!", SeatColor.GREEN, state.currentPlayer.seat)

        // 3rd place: Green finishes -> only Orange left -> GAME_OVER!
        state = engine.rollDice(state, forcedDie1 = 1).state
        val res3 = engine.selectMove(state, SeatColor.GREEN, 3)
        state = res3.state
        assertEquals(TurnPhase.GAME_OVER, state.phase)
        assertEquals(SeatColor.PINK, state.winnerSeat)
        assertEquals(SeatColor.ORANGE, state.lastPlaceSeat)
        assertEquals(listOf(SeatColor.PINK, SeatColor.BLUE, SeatColor.GREEN, SeatColor.ORANGE), state.placements)
        assertEquals(4, state.playerFor(SeatColor.ORANGE).finishRank)
        assertTrue(state.eventHistory.any { it.title.contains("#1") })
    }

    @Test
    fun `5-player pentagonal and 6-player hexagonal matches complete cleanly without softlocks`() {
        val fivePlayer = playAutoMatch(GameMode.CLASSIC, aiConfigs(5), seed = 555L, maxSteps = 6000)
        assertEquals(TurnPhase.GAME_OVER, fivePlayer.phase)
        assertEquals(5, fivePlayer.placements.size)
        assertNotNull(fivePlayer.winnerSeat)
        assertNotNull(fivePlayer.lastPlaceSeat)

        val sixPlayer = playAutoMatch(GameMode.CLASSIC, aiConfigs(6), seed = 666L, maxSteps = 7500)
        assertEquals(TurnPhase.GAME_OVER, sixPlayer.phase)
        assertEquals(6, sixPlayer.placements.size)
        assertNotNull(sixPlayer.winnerSeat)
        assertNotNull(sixPlayer.lastPlaceSeat)
    }

    @Test
    fun `all 8 special modes run cleanly on 5-player pentagonal and 3-player triangular boards`() {
        val modes3P = listOf(
            GameMode.GLITCH_WORLD,
            GameMode.ELEMENTAL_WAR,
            GameMode.COSMIC_CHAOS,
            GameMode.KING_OF_THE_BOARD
        )
        modes3P.forEach { mode ->
            val endState = playAutoMatch(mode, aiConfigs(3), seed = 300L + mode.ordinal, maxSteps = 4500)
            assertEquals("Mode $mode in 3P must finish cleanly", TurnPhase.GAME_OVER, endState.phase)
            assertNotNull(endState.winnerSeat)
        }

        val modes5P = listOf(
            GameMode.ABSOLUTE_MADNESS,
            GameMode.HAUNTED_LUDO,
            GameMode.LUDO_RUSH,
            GameMode.DREAM_LOGIC
        )
        modes5P.forEach { mode ->
            val endState = playAutoMatch(mode, aiConfigs(5), seed = 500L + mode.ordinal, maxSteps = 6000)
            assertEquals("Mode $mode in 5P must finish cleanly", TurnPhase.GAME_OVER, endState.phase)
            assertNotNull(endState.winnerSeat)
        }
    }

    // ==================== SERIALIZATION & MODE GUIDES ====================

    @Test
    fun `serializer preserves full overhaul state including placements, eventHistory, failedStartRolls, and chaos events`() {
        val engine = GameEngine(Random(123))
        var state = engine.createNewMatch(GameMode.CHAOS, humanConfigs(5))
        state = engine.rollDice(state, forcedDie1 = 3).state // Pink failedStartRolls -> 1

        val evt = EventManager.buildEvent(ChaosEventType.LUCKY_SEVEN, state, Random(44))
        state = state.copy(
            elapsedSeconds = 247,
            pendingChaosEvent = evt,
            phase = TurnPhase.PENDING_CHAOS_EVENT,
            placements = listOf(SeatColor.GREEN),
            lastPlaceSeat = SeatColor.PURPLE
        )

        val json = GameStateSerializer.toJson(state)
        val restored = GameStateSerializer.fromJson(json)
        assertNotNull(restored)
        assertEquals(5, restored!!.players.size)
        assertEquals(1, restored.playerFor(SeatColor.PINK).failedStartRolls)
        assertEquals(247, restored.elapsedSeconds)
        assertEquals(TurnPhase.PENDING_CHAOS_EVENT, restored.phase)
        assertEquals(evt.title, restored.pendingChaosEvent?.title)
        assertEquals(listOf(SeatColor.GREEN), restored.placements)
        assertEquals(SeatColor.PURPLE, restored.lastPlaceSeat)
    }

    @Test
    fun `every core and special game mode provides rich non-empty guide rules`() {
        GameMode.entries.forEach { mode ->
            val guide = mode.guideSpec
            assertTrue("Mode $mode must have tagline", mode.tagline.isNotBlank())
            assertTrue("Mode $mode must have objective", guide.objective.isNotBlank())
            assertTrue("Mode $mode must have uniqueRules", guide.uniqueRules.isNotEmpty())
            assertTrue("Mode $mode must have victoryAndElimination", guide.victoryAndElimination.isNotBlank())
            assertTrue("Mode $mode must have concreteExample", guide.concreteExample.isNotBlank())
            assertTrue("Adaptive dice rule delta must be valid", abs(GameEngine.START_SIX_STEP_INCREMENT - 0.08f) < 0.001f)
        }
    }
}

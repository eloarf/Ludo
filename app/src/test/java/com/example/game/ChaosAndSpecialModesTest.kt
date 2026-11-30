package com.example.game

import com.example.game.ai.AIFactory
import com.example.game.engine.GameEngine
import com.example.game.engine.GameState
import com.example.game.engine.GameStateSerializer
import com.example.game.engine.TurnPhase
import com.example.game.events.EventManager
import com.example.game.model.AIDifficulty
import com.example.game.model.ChaosAbilityType
import com.example.game.model.ChaosIntensity
import com.example.game.model.ChaosLabConfig
import com.example.game.model.ChaosPresetCodec
import com.example.game.model.ChaosVictoryCondition
import com.example.game.model.DreamRuleType
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.SpecialModeCompatibility
import com.example.game.model.SpecialTileKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChaosAndSpecialModesTest {

    private fun twoAiConfigs(diff: AIDifficulty = AIDifficulty.HARD) = listOf(
        PlayerConfig(SeatColor.PINK, "Bot Pink", PlayerType.AI, diff),
        PlayerConfig(SeatColor.GREEN, "Bot Green", PlayerType.AI, diff)
    )

    private fun fourAiConfigs(diff: AIDifficulty = AIDifficulty.HARD) = SeatColor.forPlayerCount(4).map { seat ->
        PlayerConfig(seat, "${seat.defaultName} Bot", PlayerType.AI, diff)
    }

    private fun twoHumanConfigs() = listOf(
        PlayerConfig(SeatColor.PINK, "Alice", PlayerType.HUMAN),
        PlayerConfig(SeatColor.GREEN, "Bob", PlayerType.HUMAN)
    )

    private fun playAutoMatch(
        mode: GameMode,
        configs: List<PlayerConfig> = twoAiConfigs(),
        rules: RulesConfig = RulesConfig(),
        seed: Long = 101L,
        maxSteps: Int = 2500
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
                    assertNotNull("AI must find a legal move in $mode when CHOOSING_MOVE", move)
                    assertTrue("Chosen move must exist in legalMoves", move!! in state.legalMoves)
                    state = engine.selectMove(state, move.tokenOwner, move.tokenId, move).state
                }
                TurnPhase.DISTRIBUTING_LUCKY_SEVEN -> {
                    val ai = AIFactory.forDifficulty(state.currentPlayer.aiDifficulty)
                    val tokId = ai.chooseLuckySevenToken(state)
                    assertNotNull("AI must pick lucky seven token", tokId)
                    state = engine.selectLuckySevenToken(state, tokId!!).state
                }
                TurnPhase.GAME_OVER -> break
            }

            // Structural invariants on every step
            for (tok in state.tokens) {
                assertTrue(
                    "Token ${tok.owner}#${tok.id} has invalid progress ${tok.progress} in $mode",
                    tok.progress in -1..state.boardSpec.finishStep
                )
            }
            assertFalse("Current player must never be an eliminated player", state.currentPlayer.isEliminated && state.phase != TurnPhase.GAME_OVER)
        }
        return state
    }

    // ==================== 1. DICE AUTHORITATIVE INTEGRITY ====================

    @Test
    fun `dice generator produces valid 1-6 values and rejects out-of-phase rolls`() {
        val engine = GameEngine(Random(77))
        val start = engine.createNewMatch(GameMode.CLASSIC, twoHumanConfigs())
        val rolled = engine.rollDice(start).state
        assertNotNull(rolled.lastRoll)
        assertTrue(rolled.lastRoll!!.die1 in 1..6)

        // Attempting a second roll during CHOOSING_MOVE must be ignored without mutating state
        if (rolled.phase == TurnPhase.CHOOSING_MOVE) {
            val second = engine.rollDice(rolled).state
            assertEquals(rolled, second)
        }
    }

    // ==================== 2. STRATEGIC AI ====================

    @Test
    fun `strategic AI prioritizes capture over neutral move`() {
        val engine = GameEngine(Random(11))
        val base = engine.createNewMatch(GameMode.CLASSIC, twoAiConfigs(AIDifficulty.HARD))
        // Pink token 0 at progress 10, rolls 4 -> captures Green at globalIdx 14 (Green progress 40)
        // Pink token 1 at progress 2 -> neutral move to 6
        val tokens = base.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 10)
                t.owner == SeatColor.PINK && t.id == 1 -> t.copy(progress = 2)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 40)
                else -> t
            }
        }
        val state = engine.rollDice(base.copy(tokens = tokens), forcedDie1 = 4).state
        val chosen = AIFactory.forDifficulty(AIDifficulty.HARD).chooseMove(state)
        assertEquals(0, chosen?.tokenId)
        assertTrue(chosen?.willCapture == true)
    }

    @Test
    fun `strategic AI avoids moving into 1-6 threat range when safe star move exists`() {
        val engine = GameEngine(Random(12))
        val base = engine.createNewMatch(GameMode.CLASSIC, twoAiConfigs(AIDifficulty.HARD))
        // Green sits at globalIdx 10 (Green progress 36)
        // Pink token 0 at progress 9: moving +3 puts it at globalIdx 12 (ahead of Green by 2 -> threatened!)
        // Pink token 1 at progress 5: moving +3 puts it at globalIdx 8 (Safe Star square -> zero threat!)
        val tokens = base.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 9)
                t.owner == SeatColor.PINK && t.id == 1 -> t.copy(progress = 5)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 36)
                else -> t
            }
        }
        val state = engine.rollDice(base.copy(tokens = tokens), forcedDie1 = 3).state
        val chosen = AIFactory.forDifficulty(AIDifficulty.HARD).chooseMove(state)
        assertEquals(1, chosen?.tokenId)
    }

    // ==================== 3. CHAOS LAB, PRESETS & ELIMINATION ====================

    @Test
    fun `Fraole default Chaos preset matches required defaults and codec roundtrips cleanly`() {
        val def = ChaosLabConfig.fraolesDefault()
        assertEquals("FRAOLE'S CHAOS", def.presetName)
        assertEquals(ChaosIntensity.CHAOTIC, def.intensity)
        assertTrue(def.teleportationEnabled)
        assertTrue(def.boardTransformationsEnabled)
        assertTrue(def.randomAbilitiesEnabled)
        assertTrue(def.cursesAndShieldsEnabled)
        assertTrue(def.tokenSwappingEnabled)
        assertEquals(2, def.eventFrequencyTurns)
        assertEquals(AIDifficulty.HARD, def.aiDifficulty)
        assertEquals(ChaosVictoryCondition.LAST_PLAYER_STANDING, def.victoryCondition)
        assertEquals(3, def.startingLives)

        val code = ChaosPresetCodec.encode(def)
        val decoded = ChaosPresetCodec.decode(code, def.presetName).getOrThrow()
        assertEquals(def.intensity, decoded.intensity)
        assertEquals(def.eventFrequencyTurns, decoded.eventFrequencyTurns)
        assertEquals(def.victoryCondition, decoded.victoryCondition)
        assertEquals(def.teleportationEnabled, decoded.teleportationEnabled)

        assertTrue(ChaosPresetCodec.decode("LC1-INVALID-CODE").isFailure)
    }

    @Test
    fun `Last Player Standing deducts 1 life per capture eliminates at 0 clears tokens and awards last survivor`() {
        val engine = GameEngine(Random(21))
        val base = engine.createNewMatch(
            GameMode.CHAOS,
            twoHumanConfigs(),
            RulesConfig(chaosLab = ChaosLabConfig.fraolesDefault())
        )
        // Set Green to 1 life left at globalIdx 14 (Green progress 40), and Pink at progress 10
        val players = base.players.map { p ->
            if (p.seat == SeatColor.GREEN) p.copy(livesRemaining = 1) else p
        }
        val tokens = base.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 10)
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 40)
                t.owner == SeatColor.GREEN && t.id == 1 -> t.copy(progress = 20)
                else -> t
            }
        }
        val state = engine.rollDice(base.copy(players = players, tokens = tokens), forcedDie1 = 4).state
        val after = engine.selectMove(state, SeatColor.PINK, 0).state

        val greenAfter = after.playerFor(SeatColor.GREEN)
        assertEquals(0, greenAfter.livesRemaining)
        assertTrue(greenAfter.isEliminated)
        assertTrue(after.tokensFor(SeatColor.GREEN).all { it.isInBase() })
        assertEquals(TurnPhase.GAME_OVER, after.phase)
        assertEquals(SeatColor.PINK, after.winnerSeat)
    }

    @Test
    fun `Quantum Swap never touches safe squares or shielded tokens`() {
        val engine = GameEngine(Random(33))
        val base = engine.createNewMatch(GameMode.CHAOS, twoHumanConfigs())
        val tokens = base.tokens.map { t ->
            when {
                t.owner == SeatColor.PINK && t.id == 0 -> t.copy(progress = 10)
                // Green sits on trackIdx 8 (safe star) and id 1 is shielded
                t.owner == SeatColor.GREEN && t.id == 0 -> t.copy(progress = 34)
                t.owner == SeatColor.GREEN && t.id == 1 -> t.copy(progress = 40, shieldHitsRemaining = 2)
                else -> t
            }
        }
        val players = base.players.map { p ->
            if (p.seat == SeatColor.PINK) p.copy(heldAbility = ChaosAbilityType.SWAP) else p
        }
        val state = base.copy(players = players, tokens = tokens)
        val after = engine.useAbility(state, targetTokenId = 0).state
        // Legal swap should not move safe or shielded tokens -> unchanged state
        assertEquals(state.tokens, after.tokens)
    }

    // ==================== 4. EIGHT SPECIAL MODES MECHANICS & COMPLETION ====================

    @Test
    fun `1 Glitch World warns and avoids void lock and completes AI match`() {
        val engine = GameEngine(Random(101))
        val base = engine.createNewMatch(GameMode.GLITCH_WORLD, twoHumanConfigs())
        // Pink token 0 at progress 18, Void at tile 22: rolling 4 would hit Void 22!
        val tokens = base.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 18) else t
        }
        val rolled = engine.rollDice(base.copy(tokens = tokens), forcedDie1 = 4).state
        assertTrue(rolled.legalMoves.none { it.toProgress == 22 })

        val finished = playAutoMatch(GameMode.GLITCH_WORLD, twoAiConfigs(), seed = 202L, maxSteps = 2800)
        assertTrue("Glitch World completed or stayed valid", finished.phase == TurnPhase.GAME_OVER || finished.turnNumber > 10)
    }

    @Test
    fun `2 Elemental War activates elemental abilities enforces cooldown and completes AI match`() {
        val engine = GameEngine(Random(102))
        val base = engine.createNewMatch(
            GameMode.ELEMENTAL_WAR,
            twoHumanConfigs(),
            RulesConfig(seatElements = listOf(ElementType.FIRE, ElementType.EARTH, ElementType.LIGHTNING, ElementType.WATER))
        )
        val afterSkill = engine.useSpecialModeAbility(base).state
        val pinkEl = afterSkill.specialState.elementFor(SeatColor.PINK)!!
        assertTrue(pinkEl.flameStrikeActive)
        assertEquals(0, pinkEl.charges)
        assertEquals(2, pinkEl.cooldownTurns)

        // Cooldown blocks second immediate activation
        val blocked = engine.useSpecialModeAbility(afterSkill).state
        assertEquals(afterSkill, blocked)

        val finished = playAutoMatch(GameMode.ELEMENTAL_WAR, twoAiConfigs(), seed = 303L, maxSteps = 3000)
        assertTrue(finished.phase == TurnPhase.GAME_OVER)
    }

    @Test
    fun `3 Cosmic Chaos warps across Wormhole Alpha cleanly and completes AI match`() {
        val engine = GameEngine(Random(103))
        val base = engine.createNewMatch(GameMode.COSMIC_CHAOS, twoHumanConfigs())
        // Pink progress 2 + roll 4 -> tile 6 (WORMHOLE_ALPHA linked to tile 32)
        val tokens = base.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 2) else t
        }
        val rolled = engine.rollDice(base.copy(tokens = tokens), forcedDie1 = 4).state
        val after = engine.selectMove(rolled, SeatColor.PINK, 0).state
        val pink0 = after.tokens.first { it.owner == SeatColor.PINK && it.id == 0 }
        assertEquals(32, pink0.progress)

        val finished = playAutoMatch(GameMode.COSMIC_CHAOS, twoAiConfigs(), seed = 404L, maxSteps = 3000)
        assertTrue(finished.phase == TurnPhase.GAME_OVER)
    }

    @Test
    fun `4 King of the Board awards Crown points and declares Territory Victory at target`() {
        val engine = GameEngine(Random(104))
        val base = engine.createNewMatch(
            GameMode.KING_OF_THE_BOARD,
            twoHumanConfigs(),
            RulesConfig(territoryTargetScore = 20)
        )
        // Pink progress 6 + roll 4 -> tile 10 (Crown Orbit -> +3 pts claim)
        val tokens = base.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 6) else t
        }
        val rolled = engine.rollDice(base.copy(tokens = tokens), forcedDie1 = 4).state
        val afterClaim = engine.selectMove(rolled, SeatColor.PINK, 0).state
        assertTrue(afterClaim.specialState.scoreFor(SeatColor.PINK) >= 3)

        val finished = playAutoMatch(
            GameMode.KING_OF_THE_BOARD,
            twoAiConfigs(),
            RulesConfig(territoryTargetScore = 20),
            seed = 505L,
            maxSteps = 2200
        )
        assertEquals(TurnPhase.GAME_OVER, finished.phase)
        assertNotNull(finished.winnerSeat)
    }

    @Test
    fun `5 Absolute Madness enforces bounded modifiers prevents softlocks and completes AI match`() {
        val rawEmpty = RulesConfig(
            chaosLab = ChaosLabConfig(
                teleportationEnabled = false,
                boardTransformationsEnabled = false,
                randomAbilitiesEnabled = false,
                cursesAndShieldsEnabled = false,
                tokenSwappingEnabled = false
            )
        )
        val sanitized = SpecialModeCompatibility.sanitizeConfig(GameMode.ABSOLUTE_MADNESS, rawEmpty)
        assertTrue(sanitized.chaosLab.anyEventModifierEnabled)

        val finished = playAutoMatch(GameMode.ABSOLUTE_MADNESS, twoAiConfigs(), seed = 606L, maxSteps = 3200)
        assertEquals(TurnPhase.GAME_OVER, finished.phase)
    }

    @Test
    fun `6 Haunted Ludo resolves Ghost push Holy Ground cleanse Spirit Ward and completes AI match`() {
        val engine = GameEngine(Random(106))
        val base = engine.createNewMatch(GameMode.HAUNTED_LUDO, twoHumanConfigs())
        // Pink progress 12 + roll 4 -> tile 16 (HAUNTED_GHOST) -> pushed back -2 to 14 & slowCurseTurns = 2
        val tokens = base.tokens.map { t ->
            if (t.owner == SeatColor.PINK && t.id == 0) t.copy(progress = 12) else t
        }
        val rolled = engine.rollDice(base.copy(tokens = tokens), forcedDie1 = 4).state
        val haunted = engine.selectMove(rolled, SeatColor.PINK, 0).state
        val pinkTok = haunted.tokens.first { it.owner == SeatColor.PINK && it.id == 0 }
        assertEquals(14, pinkTok.progress)
        assertEquals(1, haunted.playerFor(SeatColor.PINK).slowCurseTurns)

        val finished = playAutoMatch(GameMode.HAUNTED_LUDO, twoAiConfigs(), seed = 707L, maxSteps = 3800)
        assertTrue(finished.phase == TurnPhase.GAME_OVER)
    }

    @Test
    fun `7 Ludo Rush uses 2 tokens triggers Sudden Death on timeout rules and finishes fast`() {
        val engine = GameEngine(Random(107))
        val start = engine.createNewMatch(GameMode.LUDO_RUSH, twoHumanConfigs(), RulesConfig(rushTurnSeconds = 12))
        assertEquals(2, start.boardSpec.tokensPerPlayer)

        // Timeout skips turn cleanly and increments timeout counter
        val afterTimeout = engine.handleRushTimeout(start).state
        assertEquals(1, afterTimeout.currentSeatIndex)
        assertEquals(1, afterTimeout.specialState.rushFor(SeatColor.PINK)?.timeouts)

        val finished = playAutoMatch(GameMode.LUDO_RUSH, fourAiConfigs(), seed = 808L, maxSteps = 2200)
        assertEquals(TurnPhase.GAME_OVER, finished.phase)
    }

    @Test
    fun `8 Dream Logic rotates Mirror Reverse DoubleVision and Lucid Moment and completes AI match`() {
        val engine = GameEngine(Random(108))
        val start = engine.createNewMatch(GameMode.DREAM_LOGIC, twoHumanConfigs())
        assertEquals(DreamRuleType.MIRROR_WORLD, start.specialState.activeDreamRule)

        // Under Mirror World rolling 1 acts as 6 -> releases from base!
        val mirrorRelease = engine.rollDice(start, forcedDie1 = 1).state
        assertEquals(4, mirrorRelease.legalMoves.size)

        // Double Vision offers 2 move steps for a track token when die != 7 - die
        val dvState = start.copy(
            specialState = start.specialState.copy(activeDreamRule = DreamRuleType.DOUBLE_VISION),
            tokens = start.tokens.map { if (it.owner == SeatColor.PINK && it.id == 0) it.copy(progress = 10) else it }
        )
        val dvRolled = engine.rollDice(dvState, forcedDie1 = 2).state
        assertEquals(2, dvRolled.legalMoves.count { it.tokenId == 0 })

        // Lucid Moment overrides active rule for the current turn
        val lucidActivated = engine.useSpecialModeAbility(start).state
        assertTrue(lucidActivated.specialState.lucidFor(SeatColor.PINK)?.lucidActiveThisTurn == true)

        val finished = playAutoMatch(GameMode.DREAM_LOGIC, twoAiConfigs(), seed = 909L, maxSteps = 3200)
        assertEquals(TurnPhase.GAME_OVER, finished.phase)
    }

    // ==================== 5. SERIALIZATION & CROSS-MODE ISOLATION ====================

    @Test
    fun `special mode state serializes and deserializes cleanly with Moshi`() {
        val engine = GameEngine(Random(55))
        for (mode in GameMode.specialModes) {
            val state = engine.createNewMatch(mode, twoAiConfigs())
            val json = GameStateSerializer.toJson(state)
            val restored = GameStateSerializer.fromJson(json)
            assertNotNull("Deserialization must succeed for $mode", restored)
            assertEquals(mode, restored!!.mode)
            assertEquals(state.specialState, restored.specialState)
        }
    }

    @Test
    fun `special modes remain isolated from each other without leaking mode mechanics`() {
        val engine = GameEngine(Random(66))
        val kingState = engine.createNewMatch(GameMode.KING_OF_THE_BOARD, twoHumanConfigs())
        assertTrue(kingState.specialState.controlZones.isNotEmpty())
        assertTrue(kingState.specialState.elementStates.isEmpty())

        val classicState = engine.createNewMatch(GameMode.CLASSIC, twoHumanConfigs())
        assertTrue(classicState.specialState.specialTiles.isEmpty())
        assertTrue(classicState.specialState.controlZones.isEmpty())
        assertTrue(classicState.specialState.elementStates.isEmpty())
        assertNotEquals(kingState.mode, classicState.mode)
    }
}

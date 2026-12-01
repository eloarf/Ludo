package com.example.game

import com.example.game.ai.EasyAI
import com.example.game.ai.HardAI
import com.example.game.ai.MediumAI
import com.example.game.ai.MoveEvaluator
import com.example.game.engine.GameEngine
import com.example.game.engine.LegalMove
import com.example.game.engine.TurnPhase
import com.example.game.model.AIDifficulty
import com.example.game.model.ControlZoneState
import com.example.game.model.GameMode
import com.example.game.model.MeteorTile
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerType
import com.example.game.model.SeatColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AIDifficultyBehaviorTest {

    @Test
    fun `hard AI prioritizes capture over uncontested advance and avoids meteor hazard`() {
        val engine = GameEngine(Random(7))
        val players = listOf(
            PlayerConfig(SeatColor.PINK, "HardBot", PlayerType.AI, AIDifficulty.HARD),
            PlayerConfig(SeatColor.GREEN, "Rival", PlayerType.HUMAN)
        )
        val baseState = engine.createNewMatch(GameMode.CLASSIC, players)

        val captureMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 0,
            stepsToMove = 4,
            fromProgress = 6,
            toProgress = 10,
            willCapture = true
        )
        val meteorMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 1,
            stepsToMove = 4,
            fromProgress = 15,
            toProgress = 19,
            willCapture = false
        )
        val idleMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 2,
            stepsToMove = 4,
            fromProgress = 2,
            toProgress = 6
        )

        val updatedTokens = baseState.tokens.map { tok ->
            when {
                tok.owner == SeatColor.PINK && tok.id == 0 -> tok.copy(progress = 6)
                tok.owner == SeatColor.PINK && tok.id == 1 -> tok.copy(progress = 15)
                tok.owner == SeatColor.PINK && tok.id == 2 -> tok.copy(progress = 2)
                else -> tok
            }
        }
        val state = baseState.copy(
            phase = TurnPhase.CHOOSING_MOVE,
            tokens = updatedTokens,
            meteors = listOf(MeteorTile(trackIndex = 19, turnsRemaining = 2)),
            legalMoves = listOf(meteorMove, idleMove, captureMove)
        )

        val hardChoice = HardAI().chooseMove(state)
        val mediumChoice = MediumAI().chooseMove(state)
        assertEquals(captureMove, hardChoice)
        assertEquals(captureMove, mediumChoice)

        val meteorScore = MoveEvaluator.scoreMove(state, meteorMove, deepLookahead = true)
        val idleScore = MoveEvaluator.scoreMove(state, idleMove, deepLookahead = true)
        assertTrue("Hard AI evaluator must strongly penalize meteor hazard", meteorScore < idleScore)
    }

    @Test
    fun `hard AI prioritizes capturing roving Crown zone in King of the Board`() {
        val engine = GameEngine(Random(11))
        val players = listOf(
            PlayerConfig(SeatColor.PINK, "HardBot", PlayerType.AI, AIDifficulty.HARD),
            PlayerConfig(SeatColor.GREEN, "Rival", PlayerType.HUMAN)
        )
        val baseState = engine.createNewMatch(GameMode.KING_OF_THE_BOARD, players)

        val crownIndex = 12
        val crownZone = ControlZoneState(trackIndex = crownIndex, name = "Crown", isCrown = true, ownerSeat = SeatColor.GREEN)
        val crownClaimMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 0,
            stepsToMove = 4,
            fromProgress = 8,
            toProgress = 12
        )
        val wanderingMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 1,
            stepsToMove = 4,
            fromProgress = 20,
            toProgress = 24
        )
        val updatedTokens = baseState.tokens.map { tok ->
            when {
                tok.owner == SeatColor.PINK && tok.id == 0 -> tok.copy(progress = 8)
                tok.owner == SeatColor.PINK && tok.id == 1 -> tok.copy(progress = 20)
                else -> tok
            }
        }
        val state = baseState.copy(
            phase = TurnPhase.CHOOSING_MOVE,
            tokens = updatedTokens,
            specialState = baseState.specialState.copy(
                controlZones = listOf(crownZone)
            ),
            legalMoves = listOf(wanderingMove, crownClaimMove)
        )

        val hardChoice = HardAI().chooseMove(state)
        assertEquals(crownClaimMove, hardChoice)
        assertTrue(
            MoveEvaluator.scoreMove(state, crownClaimMove, deepLookahead = true) >
                MoveEvaluator.scoreMove(state, wanderingMove, deepLookahead = true)
        )
    }

    @Test
    fun `easy AI makes randomized suboptimal selections while hard AI consistently chooses optimal move`() {
        val engine = GameEngine(Random(19))
        val players = listOf(
            PlayerConfig(SeatColor.PINK, "Bot", PlayerType.AI, AIDifficulty.EASY),
            PlayerConfig(SeatColor.GREEN, "Rival", PlayerType.HUMAN)
        )
        val baseState = engine.createNewMatch(GameMode.CLASSIC, players)

        val finishMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 0,
            stepsToMove = 3,
            fromProgress = baseState.boardSpec.finishStep - 3,
            toProgress = baseState.boardSpec.finishStep,
            willFinish = true
        )
        val idleMove = LegalMove(
            tokenOwner = SeatColor.PINK,
            tokenId = 1,
            stepsToMove = 3,
            fromProgress = 1,
            toProgress = 4
        )
        val updatedTokens = baseState.tokens.map { tok ->
            when {
                tok.owner == SeatColor.PINK && tok.id == 0 -> tok.copy(progress = baseState.boardSpec.finishStep - 3)
                tok.owner == SeatColor.PINK && tok.id == 1 -> tok.copy(progress = 1)
                else -> tok
            }
        }
        val state = baseState.copy(
            phase = TurnPhase.CHOOSING_MOVE,
            tokens = updatedTokens,
            legalMoves = listOf(idleMove, finishMove)
        )

        val hardChoice = HardAI().chooseMove(state)
        assertEquals(finishMove, hardChoice)

        val easy = EasyAI(Random(123))
        val easyChoices = (1..25).mapNotNull { easy.chooseMove(state) }.toSet()
        assertNotNull(hardChoice)
        assertTrue("Easy AI should sometimes pick non-optimal moves", easyChoices.size > 1)
        assertNotEquals(emptySet<LegalMove>(), easyChoices)
    }
}

package com.example.game.engine

import com.example.game.events.EventManager
import com.example.game.model.DiceRollResult
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.TokenState
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureTile
import com.example.game.rules.RulesFactory
import java.util.UUID
import kotlin.random.Random

class GameEngine(
    private val random: Random = Random.Default
) {

    fun createNewMatch(
        mode: GameMode,
        playerConfigs: List<PlayerConfig>,
        rulesConfig: RulesConfig = RulesConfig(),
        matchId: String = UUID.randomUUID().toString(),
        startedAtMillis: Long = System.currentTimeMillis()
    ): GameState {
        val rules = RulesFactory.forMode(mode)
        val spec = rules.boardSpec

        val normalizedConfigs = if (mode == GameMode.TEAM_BATTLE) {
            val seats = SeatColor.forPlayerCount(4)
            seats.mapIndexed { idx, seat ->
                val cfg = playerConfigs.getOrNull(idx)
                PlayerConfig(
                    seat = seat,
                    name = cfg?.name ?: seat.defaultName,
                    type = cfg?.type ?: if (idx == 0) com.example.game.model.PlayerType.HUMAN else com.example.game.model.PlayerType.AI,
                    aiDifficulty = cfg?.aiDifficulty ?: com.example.game.model.AIDifficulty.MEDIUM,
                    teamId = if (idx % 2 == 0) 0 else 1 // Pink+Green (Team 0) vs Blue+Orange (Team 1)
                )
            }
        } else {
            playerConfigs
        }

        val players = normalizedConfigs.map { cfg ->
            PlayerState(
                seat = cfg.seat,
                name = cfg.name,
                type = cfg.type,
                aiDifficulty = cfg.aiDifficulty,
                teamId = cfg.teamId
            )
        }

        val tokens = players.flatMap { player ->
            (0 until spec.tokensPerPlayer).map { tokenId ->
                TokenState(id = tokenId, owner = player.seat, progress = -1)
            }
        }

        val treasures = if (mode == GameMode.TREASURE_HUNT) {
            generateTreasures(spec.trackLength, spec.safeTrackIndices)
        } else {
            emptyList()
        }

        return GameState(
            matchId = matchId,
            mode = mode,
            boardSpec = spec,
            rulesConfig = rulesConfig,
            players = players,
            tokens = tokens,
            currentSeatIndex = 0,
            turnNumber = 1,
            phase = TurnPhase.WAITING_FOR_ROLL,
            treasures = treasures,
            statusMessage = "${players.first().name}'s turn — Roll the dice!",
            startedAtMillis = startedAtMillis
        )
    }

    fun rollDice(
        state: GameState,
        forcedDie1: Int? = null,
        forcedDie2: Int? = null
    ): EngineStepResult {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL) {
            return EngineStepResult(state)
        }

        val rules = RulesFactory.forMode(state.mode)
        val current = state.currentPlayer
        val useDouble = current.doubleDiceNextTurn

        val d1 = (forcedDie1 ?: random.nextInt(1, 7)).coerceIn(1, 6)
        val d2 = if (useDouble) (forcedDie2 ?: random.nextInt(1, 7)).coerceIn(1, 6) else null
        val roll = DiceRollResult(die1 = d1, die2 = d2, isDoubleDice = useDouble)

        val effects = mutableListOf<EngineEffect>(EngineEffect.DiceRolled(current.seat, roll))

        // Consume doubleDiceNextTurn flag once rolled
        var updatedPlayers = state.players.map { p ->
            if (p.seat == current.seat) p.copy(doubleDiceNextTurn = false) else p
        }

        // Check 3 consecutive sixes rule (only on single pure sixes)
        val rolledSix = roll.isPureSix
        val newSixCount = if (rolledSix) current.consecutiveSixes + 1 else 0
        if (state.rulesConfig.threeSixesRule && newSixCount >= 3) {
            effects += EngineEffect.ThreeSixesForfeit(current.seat)
            val preTurnState = state.copy(players = updatedPlayers, lastRoll = roll, consecutiveSixes = 0)
            val turnAdvance = TurnManager.advanceTurn(preTurnState, keepTurnForExtraRoll = false)
            val nextState = preTurnState.copy(
                players = turnAdvance.updatedPlayers,
                currentSeatIndex = turnAdvance.nextSeatIndex,
                turnNumber = state.turnNumber + 1,
                phase = TurnPhase.WAITING_FOR_ROLL,
                legalMoves = emptyList(),
                meteors = turnAdvance.updatedMeteors,
                turnCountSinceChaos = state.turnCountSinceChaos + 1,
                statusMessage = "${current.name} rolled three 6s! Turn forfeited."
            )
            return maybeTriggerChaosOnNewTurn(nextState, effects + turnAdvance.skippedEffects)
        }

        updatedPlayers = updatedPlayers.map { p ->
            if (p.seat == current.seat) p.copy(consecutiveSixes = newSixCount) else p
        }

        val rolledState = state.copy(
            players = updatedPlayers,
            lastRoll = roll,
            consecutiveSixes = newSixCount
        )

        val legalMoves = MoveValidator.computeLegalMoves(rolledState, roll, rules)
        if (legalMoves.isEmpty()) {
            val turnAdvance = TurnManager.advanceTurn(rolledState, keepTurnForExtraRoll = false)
            val nextPlayer = turnAdvance.updatedPlayers[turnAdvance.nextSeatIndex]
            val noMoveState = rolledState.copy(
                players = turnAdvance.updatedPlayers,
                currentSeatIndex = turnAdvance.nextSeatIndex,
                turnNumber = state.turnNumber + 1,
                phase = TurnPhase.WAITING_FOR_ROLL,
                legalMoves = emptyList(),
                meteors = turnAdvance.updatedMeteors,
                turnCountSinceChaos = state.turnCountSinceChaos + 1,
                statusMessage = "No legal moves for ${current.name}. ${nextPlayer.name}'s turn!"
            )
            return maybeTriggerChaosOnNewTurn(noMoveState, effects + turnAdvance.skippedEffects)
        }

        val choosingState = rolledState.copy(
            phase = TurnPhase.CHOOSING_MOVE,
            legalMoves = legalMoves,
            statusMessage = "${current.name} rolled ${roll.total}! Choose a token."
        )
        return EngineStepResult(choosingState, effects)
    }

    fun selectMove(
        state: GameState,
        tokenOwner: SeatColor,
        tokenId: Int
    ): EngineStepResult {
        if (state.phase != TurnPhase.CHOOSING_MOVE) {
            return EngineStepResult(state)
        }
        val move = state.legalMoves.firstOrNull { it.tokenOwner == tokenOwner && it.tokenId == tokenId }
            ?: return EngineStepResult(state)

        val rules = RulesFactory.forMode(state.mode)
        val spec = state.boardSpec
        val effects = mutableListOf<EngineEffect>()

        // Push undo snapshot if mode supports undo
        val updatedUndo = if (rules.supportsUndo(state.rulesConfig)) {
            (state.undoStack + state.toSnapshot()).takeLast(12)
        } else {
            emptyList()
        }

        var tokens = state.tokens.map { t ->
            if (t.owner == move.tokenOwner && t.id == move.tokenId) {
                t.copy(progress = move.toProgress)
            } else t
        }
        effects += EngineEffect.TokenMoved(move.tokenOwner, move.tokenId, move.fromProgress, move.toProgress)

        var players = state.players
        var treasures = state.treasures
        val movingPlayer = state.currentPlayer
        var capturedEnemy = false
        var enteredHome = move.willFinish

        val movedToken = tokens.first { it.owner == move.tokenOwner && it.id == move.tokenId }
        val landedTrackIdx = movedToken.globalTrackIndex(spec)

        // 1. Check Meteor hazard in Chaos mode
        var destroyedByMeteor = false
        if (landedTrackIdx != null && state.meteors.any { it.trackIndex == landedTrackIdx }) {
            if (movedToken.hasShield) {
                tokens = tokens.map { t ->
                    if (t.owner == movedToken.owner && t.id == movedToken.id) t.copy(hasShield = false) else t
                }
                effects += EngineEffect.ShieldBlockedCapture(movedToken.owner, movedToken.id)
            } else {
                tokens = tokens.map { t ->
                    if (t.owner == movedToken.owner && t.id == movedToken.id) t.copy(progress = -1) else t
                }
                effects += EngineEffect.MeteorHit(movedToken.owner, movedToken.id)
                destroyedByMeteor = true
            }
        }

        // 2. Check Captures (only if not destroyed by meteor and on main track)
        if (!destroyedByMeteor && landedTrackIdx != null) {
            val enemies = tokens.filter { t ->
                t.globalTrackIndex(spec) == landedTrackIdx &&
                    !rules.isTeammate(movingPlayer, players.first { it.seat == t.owner })
            }
            for (enemy in enemies) {
                val defender = players.first { it.seat == enemy.owner }
                if (rules.canCapture(movingPlayer, defender, landedTrackIdx, state.rulesConfig)) {
                    if (enemy.hasShield) {
                        tokens = tokens.map { t ->
                            if (t.owner == enemy.owner && t.id == enemy.id) t.copy(hasShield = false) else t
                        }
                        effects += EngineEffect.ShieldBlockedCapture(enemy.owner, enemy.id)
                    } else {
                        tokens = tokens.map { t ->
                            if (t.owner == enemy.owner && t.id == enemy.id) t.copy(progress = -1, hasShield = false) else t
                        }
                        capturedEnemy = true
                        effects += EngineEffect.TokenCaptured(movingPlayer.seat, enemy.owner, enemy.id)
                    }
                }
            }

            if (capturedEnemy) {
                val bounty = if (state.mode == GameMode.TREASURE_HUNT && state.rulesConfig.treasureCaptureBounty) 40 else 0
                players = players.map { p ->
                    if (p.seat == movingPlayer.seat) {
                        p.copy(
                            capturesMade = p.capturesMade + 1,
                            coins = p.coins + bounty
                        )
                    } else p
                }
                if (bounty > 0) {
                    effects += EngineEffect.TreasureCollected(movingPlayer.seat, TreasureKind.GOLD_CHEST, bounty)
                }
            }
        }

        // 3. Check Treasure collection (updates coins exactly once!)
        if (!destroyedByMeteor && landedTrackIdx != null && state.mode == GameMode.TREASURE_HUNT) {
            val tile = treasures.firstOrNull { !it.collected && it.trackIndex == landedTrackIdx }
            if (tile != null) {
                treasures = treasures.map { tr ->
                    if (tr.trackIndex == tile.trackIndex) tr.copy(collected = true) else tr
                }
                players = players.map { p ->
                    if (p.seat == movingPlayer.seat) {
                        p.copy(coins = (p.coins + tile.kind.coinDelta).coerceAtLeast(0))
                    } else p
                }
                effects += EngineEffect.TreasureCollected(movingPlayer.seat, tile.kind, tile.kind.coinDelta)

                // Respawn a fresh treasure elsewhere if fewer than 3 uncollected remain
                if (treasures.count { !it.collected } < 3) {
                    treasures = replenishTreasure(treasures, spec.trackLength, spec.safeTrackIndices)
                }
            }
        }

        // 4. Update finished token count
        if (enteredHome) {
            effects += EngineEffect.TokenEnteredHome(move.tokenOwner, move.tokenId)
        }
        players = players.map { p ->
            val finishedCount = tokens.count { it.owner == p.seat && it.isFinished(spec) }
            p.copy(tokensFinished = finishedCount)
        }

        val postMoveState = state.copy(
            players = players,
            tokens = tokens,
            treasures = treasures,
            legalMoves = emptyList(),
            moveCount = state.moveCount + 1,
            undoStack = updatedUndo
        )

        // 5. Victory check
        val win = VictoryChecker.check(postMoveState, rules)
        if (win != null) {
            effects += EngineEffect.MatchWon(win.winnerSeat, win.winnerTeamId)
            val wonState = postMoveState.copy(
                phase = TurnPhase.GAME_OVER,
                winnerSeat = win.winnerSeat,
                winnerTeamId = win.winnerTeamId,
                statusMessage = win.reason
            )
            return EngineStepResult(wonState, effects)
        }

        // 6. Extra roll check
        val roll = state.lastRoll
        val extraRoll = (state.rulesConfig.extraRollOnSix && roll?.hasSix == true) ||
            (state.rulesConfig.extraRollOnCapture && capturedEnemy) ||
            (state.rulesConfig.extraRollOnFinish && enteredHome)

        val turnAdvance = TurnManager.advanceTurn(postMoveState, keepTurnForExtraRoll = extraRoll)
        val nextPlayer = turnAdvance.updatedPlayers[turnAdvance.nextSeatIndex]
        val nextTurnNumber = if (extraRoll) state.turnNumber else state.turnNumber + 1
        val nextChaosCounter = if (extraRoll) state.turnCountSinceChaos else state.turnCountSinceChaos + 1

        val banner = when {
            destroyedByMeteor -> "Meteor strike! Token sent back to base!"
            extraRoll -> "${movingPlayer.name} earned a BONUS ROLL!"
            else -> "${nextPlayer.name}'s turn — Roll the dice!"
        }

        val nextState = postMoveState.copy(
            players = turnAdvance.updatedPlayers,
            currentSeatIndex = turnAdvance.nextSeatIndex,
            turnNumber = nextTurnNumber,
            phase = TurnPhase.WAITING_FOR_ROLL,
            meteors = turnAdvance.updatedMeteors,
            turnCountSinceChaos = nextChaosCounter,
            statusMessage = banner
        )

        return if (extraRoll) {
            EngineStepResult(nextState, effects + turnAdvance.skippedEffects)
        } else {
            maybeTriggerChaosOnNewTurn(nextState, effects + turnAdvance.skippedEffects)
        }
    }

    fun confirmChaosEvent(state: GameState): EngineStepResult {
        val pending = state.pendingChaosEvent ?: return EngineStepResult(state)
        if (state.phase != TurnPhase.PENDING_CHAOS_EVENT) return EngineStepResult(state)
        val (updatedState, effects) = EventManager.applyEvent(state, pending)
        return EngineStepResult(updatedState, effects)
    }

    fun selectLuckySevenToken(state: GameState, tokenId: Int): EngineStepResult {
        if (state.phase != TurnPhase.DISTRIBUTING_LUCKY_SEVEN || state.luckySevenRemaining <= 0) {
            return EngineStepResult(state)
        }
        val spec = state.boardSpec
        val current = state.currentPlayer
        val token = state.tokens.firstOrNull { it.owner == current.seat && it.id == tokenId }
            ?: return EngineStepResult(state)

        // Must be on track or home stretch and strictly below finishStep
        if (token.isInBase() || token.isFinished(spec)) {
            return EngineStepResult(state)
        }

        val newProg = (token.progress + 1).coerceAtMost(spec.finishStep)
        var tokens = state.tokens.map { t ->
            if (t.owner == current.seat && t.id == tokenId) t.copy(progress = newProg) else t
        }
        val effects = mutableListOf<EngineEffect>(
            EngineEffect.TokenMoved(current.seat, tokenId, token.progress, newProg)
        )
        if (newProg == spec.finishStep) {
            effects += EngineEffect.TokenEnteredHome(current.seat, tokenId)
        }

        val players = state.players.map { p ->
            val fin = tokens.count { it.owner == p.seat && it.isFinished(spec) }
            p.copy(tokensFinished = fin)
        }

        val remaining = state.luckySevenRemaining - 1
        val anyEligibleLeft = tokens.any { it.owner == current.seat && !it.isInBase() && !it.isFinished(spec) }

        val midState = state.copy(
            players = players,
            tokens = tokens,
            luckySevenRemaining = if (anyEligibleLeft) remaining else 0,
            moveCount = state.moveCount + 1
        )

        val win = VictoryChecker.check(midState, RulesFactory.forMode(state.mode))
        if (win != null) {
            effects += EngineEffect.MatchWon(win.winnerSeat, win.winnerTeamId)
            return EngineStepResult(
                midState.copy(
                    phase = TurnPhase.GAME_OVER,
                    winnerSeat = win.winnerSeat,
                    winnerTeamId = win.winnerTeamId,
                    luckySevenRemaining = 0,
                    statusMessage = win.reason
                ),
                effects
            )
        }

        return if (remaining <= 0 || !anyEligibleLeft) {
            EngineStepResult(
                midState.copy(
                    phase = TurnPhase.WAITING_FOR_ROLL,
                    luckySevenRemaining = 0,
                    statusMessage = "${current.name}'s turn — Roll the dice!"
                ),
                effects
            )
        } else {
            EngineStepResult(
                midState.copy(
                    statusMessage = "Lucky Seven: $remaining steps remaining!"
                ),
                effects
            )
        }
    }

    fun undoLastMove(state: GameState): EngineStepResult {
        val rules = RulesFactory.forMode(state.mode)
        if (!rules.supportsUndo(state.rulesConfig) || state.undoStack.isEmpty()) {
            return EngineStepResult(state)
        }
        val snap = state.undoStack.last()
        val restored = state.copy(
            players = snap.players,
            tokens = snap.tokens,
            currentSeatIndex = snap.currentSeatIndex,
            turnNumber = snap.turnNumber,
            phase = snap.phase,
            lastRoll = snap.lastRoll,
            consecutiveSixes = snap.consecutiveSixes,
            legalMoves = snap.legalMoves,
            treasures = snap.treasures,
            meteors = snap.meteors,
            moveCount = snap.moveCount,
            undoStack = state.undoStack.dropLast(1),
            statusMessage = "Move undone! ${snap.players[snap.currentSeatIndex].name}'s move."
        )
        return EngineStepResult(restored)
    }

    private fun maybeTriggerChaosOnNewTurn(
        state: GameState,
        effects: List<EngineEffect>
    ): EngineStepResult {
        if (state.mode == GameMode.CHAOS && EventManager.shouldTriggerChaosEvent(state)) {
            val event = EventManager.generateEvent(state, random)
            val chaosState = state.copy(
                phase = TurnPhase.PENDING_CHAOS_EVENT,
                pendingChaosEvent = event,
                statusMessage = "CHAOS EVENT: ${event.title}!"
            )
            return EngineStepResult(chaosState, effects + EngineEffect.ChaosEventTriggered(event))
        }
        return EngineStepResult(state, effects)
    }

    private fun generateTreasures(trackLength: Int, safeIndices: Set<Int>): List<TreasureTile> {
        val candidates = (0 until trackLength).filter { it !in safeIndices }.shuffled(random)
        val kinds = listOf(
            TreasureKind.GOLD_CHEST,
            TreasureKind.GOLD_CHEST,
            TreasureKind.MYSTERY_GEM,
            TreasureKind.MYSTERY_GEM,
            TreasureKind.JACKPOT_VAULT,
            TreasureKind.CURSED_TRAP,
            TreasureKind.CURSED_TRAP
        )
        return candidates.take(kinds.size).mapIndexed { index, trackIdx ->
            TreasureTile(trackIndex = trackIdx, kind = kinds[index], collected = false)
        }
    }

    private fun replenishTreasure(
        current: List<TreasureTile>,
        trackLength: Int,
        safeIndices: Set<Int>
    ): List<TreasureTile> {
        val activeIndices = current.filter { !it.collected }.map { it.trackIndex }.toSet()
        val candidates = (0 until trackLength).filter { it !in safeIndices && it !in activeIndices }
        if (candidates.isEmpty()) return current
        val chosenIdx = candidates[random.nextInt(candidates.size)]
        val pool = listOf(TreasureKind.GOLD_CHEST, TreasureKind.MYSTERY_GEM, TreasureKind.CURSED_TRAP, TreasureKind.JACKPOT_VAULT)
        val kind = pool[random.nextInt(pool.size)]
        return current.filter { !it.collected } + TreasureTile(chosenIdx, kind, collected = false)
    }

    private fun GameState.toSnapshot(): GameSnapshot = GameSnapshot(
        players = players,
        tokens = tokens,
        currentSeatIndex = currentSeatIndex,
        turnNumber = turnNumber,
        phase = phase,
        lastRoll = lastRoll,
        consecutiveSixes = consecutiveSixes,
        legalMoves = legalMoves,
        treasures = treasures,
        meteors = meteors,
        moveCount = moveCount
    )
}

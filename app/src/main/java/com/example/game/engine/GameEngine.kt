package com.example.game.engine

import com.example.game.events.EventManager
import com.example.game.model.AIDifficulty
import com.example.game.model.BoardSpec
import com.example.game.model.ChaosAbilityType
import com.example.game.model.DiceRollResult
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.PlayerConfig
import com.example.game.model.PlayerState
import com.example.game.model.PlayerType
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.SpecialModeCompatibility
import com.example.game.model.TokenState
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureTile
import com.example.game.model.TreasureWinCondition
import com.example.game.rules.ModeRules
import com.example.game.rules.RulesFactory
import com.example.game.special.SpecialModeEngine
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
        val sanitizedConfig = SpecialModeCompatibility.sanitizeConfig(mode, rulesConfig)

        val normalizedConfigs = if (mode == GameMode.TEAM_BATTLE) {
            val teamCount = if (playerConfigs.size >= 6) 6 else 4
            val seats = SeatColor.forPlayerCount(teamCount)
            seats.mapIndexed { idx, seat ->
                val cfg = playerConfigs.getOrNull(idx)
                PlayerConfig(
                    seat = seat,
                    name = cfg?.name ?: seat.defaultName,
                    type = cfg?.type ?: if (idx == 0) PlayerType.HUMAN else PlayerType.AI,
                    aiDifficulty = cfg?.aiDifficulty ?: AIDifficulty.MEDIUM,
                    teamId = idx % 2
                )
            }
        } else {
            playerConfigs
        }

        val spec = BoardSpec.forMatch(mode, normalizedConfigs.size)
        val isChaosLike = mode == GameMode.CHAOS || mode == GameMode.ABSOLUTE_MADNESS
        val startingLives = if (isChaosLike) sanitizedConfig.chaosLab.startingLives else 3
        val initialAbility = if (isChaosLike && sanitizedConfig.chaosLab.randomAbilitiesEnabled) {
            ChaosAbilityType.DASH
        } else null

        val players = normalizedConfigs.map { cfg ->
            PlayerState(
                seat = cfg.seat,
                name = cfg.name,
                type = cfg.type,
                aiDifficulty = cfg.aiDifficulty,
                teamId = cfg.teamId,
                livesRemaining = startingLives,
                heldAbility = initialAbility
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

        val specialState = SpecialModeEngine.createInitialSpecialState(mode, players, sanitizedConfig, spec)

        return GameState(
            matchId = matchId,
            mode = mode,
            boardSpec = spec,
            rulesConfig = sanitizedConfig,
            players = players,
            tokens = tokens,
            currentSeatIndex = 0,
            turnNumber = 1,
            phase = TurnPhase.WAITING_FOR_ROLL,
            treasures = treasures,
            specialState = specialState,
            statusMessage = specialState.activeModeBanner ?: "${players.first().name}'s turn — Roll the dice!",
            startedAtMillis = startedAtMillis
        )
    }

    fun rollDice(
        state: GameState,
        forcedDie1: Int? = null,
        forcedDie2: Int? = null
    ): EngineStepResult {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL || !state.currentPlayer.isMatchActive) {
            return EngineStepResult(state)
        }

        val rules = RulesFactory.forMode(state.mode)
        val current = state.currentPlayer
        val useDouble = current.doubleDiceNextTurn
        val adaptiveEligible = isEligibleForAdaptiveStart(current, state)

        val d1 = (forcedDie1 ?: rollDieWithAdaptiveStart(current, adaptiveEligible)).coerceIn(1, 6)
        val d2 = if (useDouble) (forcedDie2 ?: random.nextInt(1, 7)).coerceIn(1, 6) else null
        val roll = DiceRollResult(die1 = d1, die2 = d2, isDoubleDice = useDouble)

        val effects = mutableListOf<EngineEffect>(EngineEffect.DiceRolled(current.seat, roll))

        val rolledAnySix = roll.hasSix
        val nextFailedStart = if (!adaptiveEligible || rolledAnySix) 0 else current.failedStartRolls + 1

        var updatedPlayers = state.players.map { p ->
            if (p.seat == current.seat) {
                p.copy(
                    doubleDiceNextTurn = false,
                    failedStartRolls = nextFailedStart
                )
            } else p
        }

        val rolledSix = roll.isPureSix
        val newSixCount = if (rolledSix) current.consecutiveSixes + 1 else 0
        if (state.rulesConfig.threeSixesRule && newSixCount >= 3) {
            effects += EngineEffect.ThreeSixesForfeit(current.seat)
            val preTurnState = appendLogFromEffects(
                state.copy(
                    players = updatedPlayers.map { p ->
                        if (p.seat == current.seat) p.copy(bonusDashSteps = 0, failedStartRolls = 0) else p
                    },
                    lastRoll = roll,
                    consecutiveSixes = 0
                ),
                effects
            )
            return finishNonMovingTurn(
                preTurnState,
                current,
                effects,
                "${current.name} rolled three 6s! Turn forfeited."
            )
        }

        updatedPlayers = updatedPlayers.map { p ->
            if (p.seat == current.seat) p.copy(consecutiveSixes = newSixCount) else p
        }

        val rolledState = state.copy(
            players = updatedPlayers,
            lastRoll = roll,
            consecutiveSixes = newSixCount
        )

        val validation = MoveValidator.computeLegalMovesDetailed(rolledState, roll, rules)
        val legalMoves = validation.legalMoves

        val postDashPlayers = rolledState.players.map { p ->
            if (p.seat == current.seat) p.copy(bonusDashSteps = 0) else p
        }
        val stateWithDashCleared = rolledState.copy(
            players = postDashPlayers,
            specialState = rolledState.specialState.copy(activeWarning = validation.warningMessage)
        )

        if (legalMoves.isEmpty()) {
            val reason = when {
                state.tokensFor(current.seat).all { it.isInBase() || it.isFinished(state.boardSpec) } ->
                    "Needed 6 to exit base"
                else -> "Exact roll needed to finish"
            }
            return finishNonMovingTurn(
                stateWithDashCleared,
                current,
                effects,
                "${current.name} rolled ${roll.total} ($reason)."
            )
        }

        val bannerPrefix = if (validation.warningMessage != null) "${validation.warningMessage} • " else ""
        val choosingState = stateWithDashCleared.copy(
            phase = TurnPhase.CHOOSING_MOVE,
            legalMoves = legalMoves,
            statusMessage = "$bannerPrefix${current.name} rolled ${roll.total}! Choose a token."
        )
        return EngineStepResult(choosingState, effects)
    }

    private fun rollDieWithAdaptiveStart(player: PlayerState, adaptiveEligible: Boolean): Int {
        if (!adaptiveEligible) {
            return random.nextInt(1, 7)
        }
        val sixProb = adaptiveSixProbability(player.failedStartRolls)
        return if (random.nextFloat() < sixProb) 6 else random.nextInt(1, 6)
    }

    fun selectMove(
        state: GameState,
        tokenOwner: SeatColor,
        tokenId: Int,
        exactMove: LegalMove? = null
    ): EngineStepResult {
        if (state.phase != TurnPhase.CHOOSING_MOVE || !state.currentPlayer.isMatchActive) {
            return EngineStepResult(state)
        }
        val move = exactMove?.takeIf { it in state.legalMoves }
            ?: state.legalMoves.firstOrNull { it.tokenOwner == tokenOwner && it.tokenId == tokenId }
            ?: return EngineStepResult(state)

        val rules = RulesFactory.forMode(state.mode)
        val spec = state.boardSpec
        val effects = mutableListOf<EngineEffect>()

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
        if (move.fromProgress < 0 && move.toProgress >= 0) {
            players = players.map { p ->
                if (p.seat == move.tokenOwner) p.copy(failedStartRolls = 0) else p
            }
        }
        var treasures = state.treasures
        val movingPlayer = state.currentPlayer
        var capturedEnemy = false
        val capturedDefenders = mutableListOf<SeatColor>()
        val enteredHome = move.willFinish

        val movedToken = tokens.first { it.owner == move.tokenOwner && it.id == move.tokenId }
        val landedTrackIdx = movedToken.globalTrackIndex(spec)

        // 1. Check Meteor / Hazard Surge in Chaos/Madness mode
        var destroyedByMeteor = false
        if (landedTrackIdx != null && state.meteors.any { it.trackIndex == landedTrackIdx }) {
            if (movedToken.hasShield) {
                val nextHits = (movedToken.shieldHitsRemaining - 1).coerceAtLeast(0)
                tokens = tokens.map { t ->
                    if (t.owner == movedToken.owner && t.id == movedToken.id) t.copy(shieldHitsRemaining = nextHits) else t
                }
                effects += EngineEffect.ShieldBlockedCapture(movedToken.owner, movedToken.id, nextHits)
            } else {
                tokens = tokens.map { t ->
                    if (t.owner == movedToken.owner && t.id == movedToken.id) t.copy(progress = -1) else t
                }
                effects += EngineEffect.MeteorHit(movedToken.owner, movedToken.id)
                destroyedByMeteor = true
            }
        }

        // 2. Resolve Captures + Last Player Standing Elimination
        if (!destroyedByMeteor && landedTrackIdx != null) {
            val captureResolution = resolveCaptureAndElimination(
                state = state,
                rules = rules,
                initialPlayers = players,
                initialTokens = tokens,
                attacker = movingPlayer,
                landedTrackIdx = landedTrackIdx
            )
            players = captureResolution.players
            tokens = captureResolution.tokens
            capturedEnemy = captureResolution.capturedAny
            capturedDefenders += captureResolution.capturedDefenders
            effects += captureResolution.effects
        }

        // 3. Check Treasure collection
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

                if (treasures.count { !it.collected } < 3) {
                    treasures = replenishTreasure(treasures, spec.trackLength, spec.safeTrackIndices)
                }
            }
        }

        if (enteredHome) {
            effects += EngineEffect.TokenEnteredHome(move.tokenOwner, move.tokenId)
        }
        players = players.map { p ->
            val finishedCount = tokens.count { it.owner == p.seat && it.isFinished(spec) }
            p.copy(tokensFinished = finishedCount)
        }

        var postMoveState = state.copy(
            players = players,
            tokens = tokens,
            treasures = treasures,
            legalMoves = emptyList(),
            moveCount = state.moveCount + 1,
            undoStack = updatedUndo,
            specialState = state.specialState.copy(activeWarning = null)
        )

        // 4. Special mode post-move hooks
        if (!destroyedByMeteor) {
            val (specialUpdated, specialEffects) = SpecialModeEngine.resolveAfterMove(
                state = postMoveState,
                movingSeat = movingPlayer.seat,
                movedTokenId = move.tokenId,
                capturedDefenders = capturedDefenders,
                enteredHome = enteredHome,
                random = random
            )
            postMoveState = specialUpdated
            effects += specialEffects

            val finalTok = postMoveState.tokens.firstOrNull { it.owner == move.tokenOwner && it.id == move.tokenId }
            val newLandedIdx = finalTok?.globalTrackIndex(spec)
            if (newLandedIdx != null && newLandedIdx != landedTrackIdx && finalTok.isOnMainTrack(spec)) {
                val warpCap = resolveCaptureAndElimination(
                    state = postMoveState,
                    rules = rules,
                    initialPlayers = postMoveState.players,
                    initialTokens = postMoveState.tokens,
                    attacker = movingPlayer,
                    landedTrackIdx = newLandedIdx
                )
                postMoveState = postMoveState.copy(players = warpCap.players, tokens = warpCap.tokens)
                effects += warpCap.effects
            }
        }

        // 5. Placement / Multi-Winner Continuation / Victory Check
        val (resolvedAfterMove, matchEndedAfterMove) = resolvePlacementsAndVictory(postMoveState, rules, effects)
        postMoveState = appendLogFromEffects(resolvedAfterMove, effects)
        if (matchEndedAfterMove) {
            return EngineStepResult(postMoveState, effects)
        }

        // 6. Extra roll check (only if moving player is still actively racing)
        val roll = state.lastRoll
        val movedPlayerStillActive = postMoveState.playerFor(movingPlayer.seat).isMatchActive
        val extraRoll = movedPlayerStillActive && (
            (state.rulesConfig.extraRollOnSix && roll?.hasSix == true) ||
                (state.rulesConfig.extraRollOnCapture && capturedEnemy) ||
                (state.rulesConfig.extraRollOnFinish && enteredHome)
            )

        val (specialTurnUpdated, specialTurnEffects) = SpecialModeEngine.onTurnCompleted(
            state = postMoveState,
            endingSeat = movingPlayer.seat,
            extraRoll = extraRoll,
            random = random
        )
        effects += specialTurnEffects
        postMoveState = specialTurnUpdated

        // Re-check placement / victory after passive turn effects (e.g. King of the Board scoring)
        val (resolvedAfterTurn, matchEndedAfterTurn) = resolvePlacementsAndVictory(postMoveState, rules, effects)
        postMoveState = appendLogFromEffects(resolvedAfterTurn, specialTurnEffects)
        if (matchEndedAfterTurn) {
            return EngineStepResult(postMoveState, effects)
        }

        val turnAdvance = TurnManager.advanceTurn(postMoveState, keepTurnForExtraRoll = extraRoll)
        val nextPlayer = turnAdvance.updatedPlayers[turnAdvance.nextSeatIndex]
        val nextTurnNumber = if (extraRoll) state.turnNumber else state.turnNumber + 1
        val nextChaosCounter = if (extraRoll) state.turnCountSinceChaos else state.turnCountSinceChaos + 1

        val placedJustNow = effects.filterIsInstance<EngineEffect.PlayerFinishedPlace>().lastOrNull()
        val banner = when {
            placedJustNow != null ->
                "${postMoveState.playerFor(placedJustNow.seat).name} placed #${placedJustNow.rank}! ${nextPlayer.name}'s turn!"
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
            transformedTiles = turnAdvance.updatedTransformedTiles,
            turnCountSinceChaos = nextChaosCounter,
            statusMessage = banner
        )

        return if (extraRoll) {
            EngineStepResult(nextState, effects + turnAdvance.skippedEffects)
        } else {
            maybeTriggerChaosOnNewTurn(nextState, effects + turnAdvance.skippedEffects)
        }
    }

    fun handleRushTimeout(state: GameState): EngineStepResult {
        if (state.mode != GameMode.LUDO_RUSH || state.phase == TurnPhase.GAME_OVER) {
            return EngineStepResult(state)
        }
        val current = state.currentPlayer
        val resetStats = state.specialState.rushStats.map { rs ->
            if (rs.seat == current.seat) rs.copy(streak = 0, timeouts = rs.timeouts + 1) else rs
        }
        val updatedState = state.copy(
            specialState = state.specialState.copy(rushStats = resetStats)
        )
        return when (state.phase) {
            TurnPhase.WAITING_FOR_ROLL -> {
                finishNonMovingTurn(
                    updatedState,
                    current,
                    listOf(EngineEffect.SpecialMechanicTriggered("Time Up!", "${current.name} ran out of time — turn forfeited!", true)),
                    "TIME UP! ${current.name}'s turn forfeited."
                )
            }
            TurnPhase.CHOOSING_MOVE -> {
                val fallback = state.legalMoves.minByOrNull { it.toProgress }
                if (fallback != null) {
                    selectMove(updatedState, fallback.tokenOwner, fallback.tokenId, fallback)
                } else {
                    finishNonMovingTurn(updatedState, current, emptyList(), "TIME UP! Turn forfeited.")
                }
            }
            else -> EngineStepResult(updatedState)
        }
    }

    fun recordRushActionSpeed(state: GameState, fastEnough: Boolean): GameState {
        if (state.mode != GameMode.LUDO_RUSH) return state
        val cur = state.currentPlayer.seat
        val nextStats = state.specialState.rushStats.map { rs ->
            if (rs.seat == cur) {
                val nextStreak = if (fastEnough) (rs.streak + 1).coerceAtMost(3) else 0
                rs.copy(streak = nextStreak)
            } else rs
        }
        return state.copy(specialState = state.specialState.copy(rushStats = nextStats))
    }

    fun useSpecialModeAbility(state: GameState, targetTokenId: Int? = null): EngineStepResult {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL) return EngineStepResult(state)
        val current = state.currentPlayer
        if (!current.isMatchActive) return EngineStepResult(state)
        val spec = state.boardSpec
        val rules = RulesFactory.forMode(state.mode)

        when (state.mode) {
            GameMode.ELEMENTAL_WAR -> {
                val es = state.specialState.elementFor(current.seat) ?: return EngineStepResult(state)
                if (es.charges <= 0 || es.cooldownTurns > 0) return EngineStepResult(state)
                var nextTokens = state.tokens
                var nextPlayers = state.players
                var nextEs = es.copy(charges = es.charges - 1, cooldownTurns = 2)
                var banner = "${current.name} activated ${es.element.abilityName}!"
                val effects = mutableListOf<EngineEffect>()

                when (es.element) {
                    ElementType.FIRE -> {
                        nextEs = nextEs.copy(flameStrikeActive = true)
                        banner = "${current.name} ignited Flame Strike (+2 Attack Steps & Shield Pierce)!"
                    }
                    ElementType.WATER -> {
                        val ownTrack = nextTokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) }
                        val chosen = ownTrack.firstOrNull { it.id == targetTokenId } ?: ownTrack.firstOrNull()
                        if (chosen != null) {
                            nextTokens = nextTokens.map { t ->
                                if (t.owner == chosen.owner && t.id == chosen.id) t.withShield(1) else t
                            }
                        }
                        nextEs = nextEs.copy(flowStepBonus = 1)
                        banner = "${current.name} cast Flow Shield (+1 Shield & +1 Flow Step)!"
                    }
                    ElementType.EARTH -> {
                        val ownTrack = nextTokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) }
                        val chosen = ownTrack.firstOrNull { it.id == targetTokenId } ?: ownTrack.firstOrNull()
                            ?: return EngineStepResult(state)
                        nextEs = nextEs.copy(stoneGuardTokenId = chosen.id, stoneGuardTurns = 2)
                        banner = "${current.name} anchored #${chosen.id + 1} with Stone Guard (2 turns)!"
                    }
                    ElementType.LIGHTNING -> {
                        val ownTrack = nextTokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) }
                        val chosen = ownTrack.firstOrNull { it.id == targetTokenId } ?: ownTrack.firstOrNull()
                            ?: return EngineStepResult(state)
                        val newProg = (chosen.progress + 3).coerceAtMost(spec.finishStep)
                        nextTokens = nextTokens.map { t ->
                            if (t.owner == chosen.owner && t.id == chosen.id) t.copy(progress = newProg) else t
                        }
                        effects += EngineEffect.TokenMoved(chosen.owner, chosen.id, chosen.progress, newProg)
                        val landedIdx = TokenState(chosen.id, chosen.owner, newProg).globalTrackIndex(spec)
                        if (landedIdx != null) {
                            val cap = resolveCaptureAndElimination(state, rules, nextPlayers, nextTokens, current, landedIdx)
                            nextPlayers = cap.players
                            nextTokens = cap.tokens
                            effects += cap.effects
                        }
                        banner = "${current.name} surged #${chosen.id + 1} +3 spaces with Quickstep!"
                    }
                }

                val updatedSpecial = state.specialState.copy(
                    elementStates = state.specialState.elementStates.map { if (it.seat == current.seat) nextEs else it }
                )
                effects += EngineEffect.SpecialMechanicTriggered(es.element.abilityName, banner)
                val updated = state.copy(
                    players = nextPlayers.map { p ->
                        p.copy(tokensFinished = nextTokens.count { it.owner == p.seat && it.isFinished(spec) })
                    },
                    tokens = nextTokens,
                    specialState = updatedSpecial,
                    statusMessage = banner
                )
                val (resolved, isOver) = resolvePlacementsAndVictory(updated, rules, effects)
                val logged = appendLogFromEffects(resolved, effects)
                if (isOver) return EngineStepResult(logged, effects)
                return if (!logged.currentPlayer.isMatchActive) {
                    val adv = TurnManager.advanceTurn(logged, keepTurnForExtraRoll = false)
                    EngineStepResult(
                        logged.copy(
                            players = adv.updatedPlayers,
                            currentSeatIndex = adv.nextSeatIndex,
                            turnNumber = logged.turnNumber + 1
                        ),
                        effects + adv.skippedEffects
                    )
                } else {
                    EngineStepResult(logged, effects)
                }
            }

            GameMode.HAUNTED_LUDO -> {
                val ward = state.specialState.hauntedWardCooldowns.firstOrNull { it.seat == current.seat }
                    ?: return EngineStepResult(state)
                if (ward.streak > 0) return EngineStepResult(state)
                val ownTrack = state.tokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) }
                val chosen = ownTrack.firstOrNull { it.id == targetTokenId } ?: ownTrack.firstOrNull()
                val nextTokens = if (chosen != null) {
                    state.tokens.map { t ->
                        if (t.owner == chosen.owner && t.id == chosen.id) t.withShield(1) else t
                    }
                } else state.tokens
                val nextPlayers = state.players.map { p ->
                    if (p.seat == current.seat) p.copy(slowCurseTurns = 0, reverseNextTurn = false) else p
                }
                val nextWards = state.specialState.hauntedWardCooldowns.map {
                    if (it.seat == current.seat) it.copy(streak = 3) else it
                }
                val msg = "${current.name} cast Spirit Ward — curses cleansed & token protected!"
                val effs = listOf(EngineEffect.SpecialMechanicTriggered("Spirit Ward", msg))
                val updated = appendLogFromEffects(
                    state.copy(
                        players = nextPlayers,
                        tokens = nextTokens,
                        specialState = state.specialState.copy(hauntedWardCooldowns = nextWards),
                        statusMessage = msg
                    ),
                    effs
                )
                return EngineStepResult(updated, effs)
            }

            GameMode.DREAM_LOGIC -> {
                val lucid = state.specialState.lucidFor(current.seat) ?: return EngineStepResult(state)
                if (lucid.charges <= 0 || lucid.lucidActiveThisTurn) return EngineStepResult(state)
                val nextLucids = state.specialState.lucidStates.map {
                    if (it.seat == current.seat) it.copy(charges = it.charges - 1, lucidActiveThisTurn = true, cooldownTurns = 3) else it
                }
                val msg = "${current.name} awakened Lucid Moment — standard rules restored this turn!"
                val effs = listOf(EngineEffect.SpecialMechanicTriggered("Lucid Moment", msg))
                return EngineStepResult(
                    appendLogFromEffects(
                        state.copy(
                            specialState = state.specialState.copy(lucidStates = nextLucids),
                            statusMessage = msg
                        ),
                        effs
                    ),
                    effs
                )
            }

            else -> return EngineStepResult(state)
        }
    }

    fun useAbility(
        state: GameState,
        targetTokenId: Int? = null,
        targetOpponentSeat: SeatColor? = null,
        targetOpponentTokenId: Int? = null
    ): EngineStepResult {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL) return EngineStepResult(state)
        val current = state.currentPlayer
        if (!current.isMatchActive || current.abilityCooldownTurns > 0) return EngineStepResult(state)
        val ability = current.heldAbility ?: return EngineStepResult(state)
        val spec = state.boardSpec
        val lab = state.rulesConfig.chaosLab
        val rules = RulesFactory.forMode(state.mode)

        var players = state.players
        var tokens = state.tokens
        val effects = mutableListOf<EngineEffect>()
        var banner = "${current.name} activated ${ability.title}!"

        when (ability) {
            ChaosAbilityType.SHIELD -> {
                if (!lab.cursesAndShieldsEnabled) return EngineStepResult(state)
                val ownTrack = tokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) }
                val chosen = ownTrack.firstOrNull { it.id == targetTokenId } ?: ownTrack.firstOrNull()
                    ?: return EngineStepResult(state)
                val hits = lab.intensity.shieldHits
                tokens = tokens.map { t ->
                    if (t.owner == chosen.owner && t.id == chosen.id) t.withShield(hits) else t
                }
                banner = "${current.name} shielded token #${chosen.id + 1} ($hits hit)!"
            }
            ChaosAbilityType.DASH -> {
                players = players.map { p ->
                    if (p.seat == current.seat) p.copy(bonusDashSteps = 3) else p
                }
                banner = "${current.name} primed +3 Nitro Dash for next roll!"
            }
            ChaosAbilityType.TELEPORT -> {
                if (!lab.teleportationEnabled) return EngineStepResult(state)
                val ownTrack = tokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) }
                val chosen = ownTrack.firstOrNull { it.id == targetTokenId } ?: ownTrack.firstOrNull()
                    ?: return EngineStepResult(state)
                val validTargets = spec.portalTrackIndices.mapNotNull { portalIdx ->
                    val prog = EventManager.progressForTrackIndex(current.seat, portalIdx, spec)
                    if (prog in 0..spec.maxTrackSteps && prog > chosen.progress) portalIdx to prog else null
                }.ifEmpty {
                    spec.portalTrackIndices.mapNotNull { portalIdx ->
                        val prog = EventManager.progressForTrackIndex(current.seat, portalIdx, spec)
                        if (prog in 0..spec.maxTrackSteps && prog != chosen.progress) portalIdx to prog else null
                    }
                }
                val (portalIdx, targetProg) = validTargets.firstOrNull() ?: return EngineStepResult(state)
                tokens = tokens.map { t ->
                    if (t.owner == chosen.owner && t.id == chosen.id) t.copy(progress = targetProg) else t
                }
                effects += EngineEffect.TokenMoved(chosen.owner, chosen.id, chosen.progress, targetProg)
                val capRes = resolveCaptureAndElimination(state, rules, players, tokens, current, portalIdx)
                players = capRes.players
                tokens = capRes.tokens
                effects += capRes.effects
                banner = "${current.name} warped token #${chosen.id + 1} to Portal #$portalIdx!"
            }
            ChaosAbilityType.SWAP -> {
                if (!lab.tokenSwappingEnabled) return EngineStepResult(state)
                val ownTrack = tokens.filter { it.owner == current.seat && it.isOnMainTrack(spec) && !it.hasShield }
                val oppTrack = tokens.filter { tok ->
                    val ownerState = state.playerFor(tok.owner)
                    tok.owner != current.seat &&
                        ownerState.isMatchActive &&
                        tok.isOnMainTrack(spec) &&
                        !tok.hasShield &&
                        tok.globalTrackIndex(spec)?.let { !rules.isSafeSquare(it, state) } == true
                }
                val preferredOwn = ownTrack.filter { it.id == targetTokenId }.ifEmpty { ownTrack }
                val preferredOpp = if (targetOpponentSeat != null && targetOpponentTokenId != null) {
                    oppTrack.filter { it.owner == targetOpponentSeat && it.id == targetOpponentTokenId }.ifEmpty { oppTrack }
                } else oppTrack
                val pair = EventManager.findLegalSwapPair(preferredOwn, preferredOpp, state)
                    ?: return EngineStepResult(state)
                val idx1 = pair.first.globalTrackIndex(spec) ?: return EngineStepResult(state)
                val idx2 = pair.second.globalTrackIndex(spec) ?: return EngineStepResult(state)
                val newProg1 = EventManager.progressForTrackIndex(pair.first.owner, idx2, spec)
                val newProg2 = EventManager.progressForTrackIndex(pair.second.owner, idx1, spec)
                tokens = tokens.map { t ->
                    when {
                        t.owner == pair.first.owner && t.id == pair.first.id -> t.copy(progress = newProg1)
                        t.owner == pair.second.owner && t.id == pair.second.id -> t.copy(progress = newProg2)
                        else -> t
                    }
                }
                banner = "${current.name} swapped #${pair.first.id + 1} with ${pair.second.owner.defaultName} #${pair.second.id + 1}!"
            }
            ChaosAbilityType.REVERSE -> {
                if (!lab.cursesAndShieldsEnabled) return EngineStepResult(state)
                val rivals = state.activePlayers().filter { it.seat != current.seat }
                val victim = rivals.firstOrNull { it.seat == targetOpponentSeat } ?: rivals.firstOrNull()
                    ?: return EngineStepResult(state)
                players = players.map { p ->
                    if (p.seat == victim.seat) p.copy(reverseNextTurn = true) else p
                }
                banner = "${current.name} cast Reverse Hex on ${victim.name}!"
            }
        }

        players = players.map { p ->
            if (p.seat == current.seat) p.copy(heldAbility = null, abilityCooldownTurns = 3) else p
        }
        effects += EngineEffect.AbilityUsed(current.seat, ability)

        val updatedState = state.copy(
            players = players,
            tokens = tokens,
            statusMessage = banner
        )

        val (resolved, isOver) = resolvePlacementsAndVictory(updatedState, rules, effects)
        val logged = appendLogFromEffects(resolved, effects)
        return EngineStepResult(logged, effects)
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
        if (!current.isMatchActive) return EngineStepResult(state)

        val token = state.tokens.firstOrNull { it.owner == current.seat && it.id == tokenId }
            ?: return EngineStepResult(state)

        if (token.isInBase() || token.isFinished(spec)) {
            return EngineStepResult(state)
        }

        val newProg = (token.progress + 1).coerceAtMost(spec.finishStep)
        val tokens = state.tokens.map { t ->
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

        val rules = RulesFactory.forMode(state.mode)
        val (resolved, isOver) = resolvePlacementsAndVictory(midState, rules, effects)
        val logged = appendLogFromEffects(resolved, effects)
        if (isOver) {
            return EngineStepResult(
                logged.copy(luckySevenRemaining = 0),
                effects
            )
        }

        val currentFinishedNow = !logged.currentPlayer.isMatchActive
        if (currentFinishedNow) {
            val adv = TurnManager.advanceTurn(logged, keepTurnForExtraRoll = false)
            val nextPlayer = adv.updatedPlayers[adv.nextSeatIndex]
            return EngineStepResult(
                logged.copy(
                    players = adv.updatedPlayers,
                    currentSeatIndex = adv.nextSeatIndex,
                    turnNumber = logged.turnNumber + 1,
                    phase = TurnPhase.WAITING_FOR_ROLL,
                    luckySevenRemaining = 0,
                    statusMessage = "${nextPlayer.name}'s turn — Roll the dice!"
                ),
                effects + adv.skippedEffects
            )
        }

        return if (remaining <= 0 || !anyEligibleLeft) {
            EngineStepResult(
                logged.copy(
                    phase = TurnPhase.WAITING_FOR_ROLL,
                    luckySevenRemaining = 0,
                    statusMessage = "${current.name}'s turn — Roll the dice!"
                ),
                effects
            )
        } else {
            EngineStepResult(
                logged.copy(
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
            transformedTiles = snap.transformedTiles,
            specialState = snap.specialState,
            moveCount = snap.moveCount,
            undoStack = state.undoStack.dropLast(1),
            statusMessage = "Move undone! ${snap.players[snap.currentSeatIndex].name}'s move."
        )
        return EngineStepResult(restored)
    }

    private fun finishNonMovingTurn(
        baseState: GameState,
        current: PlayerState,
        effects: List<EngineEffect>,
        prefixReason: String
    ): EngineStepResult {
        val (specialUpdated, specialEffects) = SpecialModeEngine.onTurnCompleted(
            state = baseState,
            endingSeat = current.seat,
            extraRoll = false,
            random = random
        )
        val allEffects = (effects + specialEffects).toMutableList()
        val rules = RulesFactory.forMode(specialUpdated.mode)
        val (resolved, isOver) = resolvePlacementsAndVictory(specialUpdated, rules, allEffects)
        val logged = appendLogFromEffects(resolved, specialEffects)
        if (isOver) {
            return EngineStepResult(logged, allEffects)
        }

        val turnAdvance = TurnManager.advanceTurn(logged, keepTurnForExtraRoll = false)
        val nextPlayer = turnAdvance.updatedPlayers[turnAdvance.nextSeatIndex]
        val nextState = logged.copy(
            players = turnAdvance.updatedPlayers,
            currentSeatIndex = turnAdvance.nextSeatIndex,
            turnNumber = baseState.turnNumber + 1,
            phase = TurnPhase.WAITING_FOR_ROLL,
            legalMoves = emptyList(),
            meteors = turnAdvance.updatedMeteors,
            transformedTiles = turnAdvance.updatedTransformedTiles,
            turnCountSinceChaos = baseState.turnCountSinceChaos + 1,
            statusMessage = "$prefixReason ${nextPlayer.name}'s turn!"
        )
        return maybeTriggerChaosOnNewTurn(nextState, allEffects + turnAdvance.skippedEffects)
    }

    private fun resolvePlacementsAndVictory(
        state: GameState,
        rules: ModeRules,
        effects: MutableList<EngineEffect>
    ): Pair<GameState, Boolean> {
        val spec = state.boardSpec

        // Team Battle ends when an alliance completes
        if (state.mode == GameMode.TEAM_BATTLE) {
            val win = VictoryChecker.check(state, rules) ?: return state to false
            val winningMembers = state.players.filter { it.teamId == win.winnerTeamId }.map { it.seat }
            val otherMembers = state.players.filter { it.teamId != win.winnerTeamId }.map { it.seat }
            val placements = winningMembers + otherMembers
            val updatedPlayers = state.players.map { p ->
                val isWin = p.teamId == win.winnerTeamId
                p.copy(
                    isFinishedMatch = isWin,
                    finishRank = if (isWin) 1 else 2
                )
            }
            effects += EngineEffect.MatchWon(win.seat, win.winnerTeamId)
            return state.copy(
                players = updatedPlayers,
                phase = TurnPhase.GAME_OVER,
                winnerSeat = win.seat,
                winnerTeamId = win.winnerTeamId,
                placements = placements,
                lastPlaceSeat = otherMembers.lastOrNull(),
                statusMessage = win.reason
            ) to true
        }

        // Elimination win when <= 1 player survives
        val isElimMode = (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
            state.rulesConfig.chaosLab.isEliminationEnabled
        if (isElimMode && state.activePlayers().size <= 1) {
            val survivor = state.activePlayers().firstOrNull()
            val placements = (state.placements + listOfNotNull(survivor?.seat) +
                state.players.filter { it.isEliminated }.map { it.seat }).distinct()
            val firstSeat = placements.firstOrNull() ?: state.currentPlayer.seat
            val lastSeat = state.players.lastOrNull { it.isEliminated }?.seat
            val updatedPlayers = state.players.map { p ->
                val rank = placements.indexOf(p.seat).takeIf { it >= 0 }?.plus(1)
                p.copy(
                    finishRank = rank,
                    isFinishedMatch = p.seat == firstSeat
                )
            }
            effects += EngineEffect.MatchWon(firstSeat, null)
            return state.copy(
                players = updatedPlayers,
                phase = TurnPhase.GAME_OVER,
                winnerSeat = firstSeat,
                winnerTeamId = null,
                placements = placements,
                lastPlaceSeat = lastSeat,
                statusMessage = "${state.playerFor(firstSeat).name} is the Last Player Standing!"
            ) to true
        }

        // Multi-winner individual mode continuation
        var nextPlayers = state.players
        val nextPlacements = state.placements.toMutableList()
        val kothTiebreakWinner = if (state.mode == GameMode.KING_OF_THE_BOARD) {
            VictoryChecker.check(state, rules)?.seat
        } else null

        for (player in state.activePlayers()) {
            val tokensDone = state.tokensFor(player.seat).count { it.isFinished(spec) } >= spec.tokensPerPlayer
            val modeGoalMet = when (state.mode) {
                GameMode.TREASURE_HUNT ->
                    player.coins >= state.rulesConfig.treasureTargetCoins ||
                        (state.rulesConfig.treasureWinCondition == TreasureWinCondition.COINS_OR_HOME && tokensDone)
                GameMode.KING_OF_THE_BOARD ->
                    state.specialState.scoreFor(player.seat) >= state.specialState.targetTerritoryScore ||
                        kothTiebreakWinner == player.seat
                GameMode.CHAOS, GameMode.ABSOLUTE_MADNESS -> tokensDone
                else -> tokensDone
            }

            if (modeGoalMet && player.seat !in nextPlacements) {
                val rank = nextPlacements.size + 1
                nextPlacements += player.seat
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == player.seat) p.copy(isFinishedMatch = true, finishRank = rank) else p
                }
                effects += EngineEffect.PlayerFinishedPlace(player.seat, rank)
            }
        }

        val updatedState = state.copy(
            players = nextPlayers,
            placements = nextPlacements
        )
        val remaining = updatedState.activePlayers()
        if (remaining.size <= 1) {
            val lastSeat = remaining.firstOrNull()?.seat
            val finalPlacements = (nextPlacements + listOfNotNull(lastSeat) +
                updatedState.players.filter { it.isEliminated }.map { it.seat }).distinct()
            val finalPlayers = nextPlayers.map { p ->
                val rank = finalPlacements.indexOf(p.seat).takeIf { it >= 0 }?.plus(1)
                p.copy(finishRank = p.finishRank ?: rank)
            }
            val firstSeat = finalPlacements.firstOrNull() ?: state.currentPlayer.seat
            val winnerName = finalPlayers.firstOrNull { it.seat == firstSeat }?.name ?: firstSeat.defaultName
            effects += EngineEffect.MatchWon(firstSeat, null)
            return updatedState.copy(
                players = finalPlayers,
                phase = TurnPhase.GAME_OVER,
                winnerSeat = firstSeat,
                winnerTeamId = null,
                placements = finalPlacements,
                lastPlaceSeat = lastSeat ?: finalPlacements.lastOrNull(),
                statusMessage = "$winnerName claimed 1st place!"
            ) to true
        }

        return updatedState to false
    }

    private fun appendLogFromEffects(state: GameState, effects: List<EngineEffect>): GameState {
        var nextId = (state.eventHistory.lastOrNull()?.id ?: 0) + 1
        val newEntries = mutableListOf<EventLogEntry>()
        for (eff in effects) {
            when (eff) {
                is EngineEffect.SpecialMechanicTriggered -> {
                    newEntries += EventLogEntry(
                        id = nextId++,
                        turnNumber = state.turnNumber,
                        title = eff.title,
                        description = eff.detail,
                        isHazard = eff.isHazard
                    )
                }
                is EngineEffect.PlayerFinishedPlace -> {
                    val pName = state.players.firstOrNull { it.seat == eff.seat }?.name ?: eff.seat.defaultName
                    newEntries += EventLogEntry(
                        id = nextId++,
                        turnNumber = state.turnNumber,
                        title = "$pName Finished #${eff.rank}!",
                        description = "$pName brought their tokens home and locked in place #${eff.rank}.",
                        affectedPlayerName = pName
                    )
                }
                is EngineEffect.ThreeSixesForfeit -> {
                    val pName = state.players.firstOrNull { it.seat == eff.seat }?.name ?: eff.seat.defaultName
                    newEntries += EventLogEntry(
                        id = nextId++,
                        turnNumber = state.turnNumber,
                        title = "Three 6s Forfeit",
                        description = "$pName rolled three 6s in a row and lost their turn.",
                        affectedPlayerName = pName,
                        isHazard = true
                    )
                }
                is EngineEffect.PlayerEliminated -> {
                    val pName = state.players.firstOrNull { it.seat == eff.seat }?.name ?: eff.seat.defaultName
                    newEntries += EventLogEntry(
                        id = nextId++,
                        turnNumber = state.turnNumber,
                        title = "$pName Eliminated!",
                        description = "$pName ran out of lives!",
                        affectedPlayerName = pName,
                        isHazard = true
                    )
                }
                else -> Unit
            }
        }
        if (newEntries.isEmpty()) return state
        return state.copy(eventHistory = (state.eventHistory + newEntries).takeLast(50))
    }

    private data class CaptureResolution(
        val players: List<PlayerState>,
        val tokens: List<TokenState>,
        val capturedAny: Boolean,
        val capturedDefenders: List<SeatColor>,
        val effects: List<EngineEffect>
    )

    private fun resolveCaptureAndElimination(
        state: GameState,
        rules: ModeRules,
        initialPlayers: List<PlayerState>,
        initialTokens: List<TokenState>,
        attacker: PlayerState,
        landedTrackIdx: Int
    ): CaptureResolution {
        val spec = state.boardSpec
        var players = initialPlayers
        var tokens = initialTokens
        var capturedAny = false
        val effects = mutableListOf<EngineEffect>()
        val capturedDefendersThisMove = mutableSetOf<SeatColor>()
        val flamePierce = SpecialModeEngine.hasFlameStrikePierce(state, attacker.seat)

        val enemies = tokens.filter { t ->
            val ownerState = players.first { it.seat == t.owner }
            ownerState.isMatchActive &&
                t.globalTrackIndex(spec) == landedTrackIdx &&
                !rules.isTeammate(attacker, ownerState)
        }

        for (enemy in enemies) {
            if (SpecialModeEngine.hasStoneGuard(state, enemy.owner, enemy.id)) {
                effects += EngineEffect.ShieldBlockedCapture(enemy.owner, enemy.id, 1)
                continue
            }
            val defender = players.first { it.seat == enemy.owner }
            if (rules.canCapture(attacker, defender, landedTrackIdx, state)) {
                if (enemy.hasShield && !flamePierce) {
                    val nextHits = (enemy.shieldHitsRemaining - 1).coerceAtLeast(0)
                    tokens = tokens.map { t ->
                        if (t.owner == enemy.owner && t.id == enemy.id) t.copy(shieldHitsRemaining = nextHits) else t
                    }
                    effects += EngineEffect.ShieldBlockedCapture(enemy.owner, enemy.id, nextHits)
                } else {
                    tokens = tokens.map { t ->
                        if (t.owner == enemy.owner && t.id == enemy.id) {
                            t.copy(progress = -1, shieldHitsRemaining = 0)
                        } else t
                    }
                    capturedAny = true
                    capturedDefendersThisMove += enemy.owner
                    effects += EngineEffect.TokenCaptured(attacker.seat, enemy.owner, enemy.id)
                }
            }
        }

        if (capturedAny) {
            val bounty = if (state.mode == GameMode.TREASURE_HUNT && state.rulesConfig.treasureCaptureBounty) 40 else 0
            players = players.map { p ->
                if (p.seat == attacker.seat) {
                    p.copy(
                        capturesMade = p.capturesMade + 1,
                        coins = p.coins + bounty
                    )
                } else p
            }
            if (bounty > 0) {
                effects += EngineEffect.TreasureCollected(attacker.seat, TreasureKind.GOLD_CHEST, bounty)
            }

            val isElimEnabled = (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
                state.rulesConfig.chaosLab.isEliminationEnabled
            if (isElimEnabled) {
                for (defenderSeat in capturedDefendersThisMove) {
                    val defenderState = players.first { it.seat == defenderSeat }
                    val newLives = (defenderState.livesRemaining - 1).coerceAtLeast(0)
                    val eliminatedNow = newLives == 0
                    players = players.map { p ->
                        if (p.seat == defenderSeat) {
                            p.copy(livesRemaining = newLives, isEliminated = eliminatedNow)
                        } else p
                    }
                    if (eliminatedNow) {
                        tokens = tokens.map { t ->
                            if (t.owner == defenderSeat) t.copy(progress = -1, shieldHitsRemaining = 0) else t
                        }
                        effects += EngineEffect.PlayerEliminated(defenderSeat)
                    }
                }
            }
        }

        return CaptureResolution(players, tokens, capturedAny, capturedDefendersThisMove.toList(), effects)
    }

    private fun maybeTriggerChaosOnNewTurn(
        state: GameState,
        effects: List<EngineEffect>
    ): EngineStepResult {
        val chaosActive = state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS
        if (chaosActive &&
            state.activePlayers().size > 1 &&
            EventManager.shouldTriggerChaosEvent(state)
        ) {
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
        transformedTiles = transformedTiles,
        specialState = specialState,
        moveCount = moveCount
    )

    companion object {
        const val BASE_START_SIX_PROBABILITY = 0.30f
        const val START_SIX_STEP_INCREMENT = 0.08f
        const val MAX_START_SIX_PROBABILITY = 0.70f

        fun adaptiveSixProbability(failedStartRolls: Int): Float =
            (BASE_START_SIX_PROBABILITY + failedStartRolls.coerceAtLeast(0) * START_SIX_STEP_INCREMENT)
                .coerceAtMost(MAX_START_SIX_PROBABILITY)

        fun isEligibleForAdaptiveStart(player: PlayerState, state: GameState): Boolean {
            val spec = state.boardSpec
            val mine = state.tokensFor(player.seat)
            return mine.none { it.isOnMainTrack(spec) || it.isInHomeStretch(spec) } &&
                mine.any { it.isInBase() }
        }
    }
}

package com.example.game.events

import com.example.game.engine.EngineEffect
import com.example.game.engine.GameState
import com.example.game.engine.TurnPhase
import com.example.game.model.BoardTransformType
import com.example.game.model.ChaosAbilityType
import com.example.game.model.MeteorTile
import com.example.game.model.SeatColor
import com.example.game.model.TokenState
import com.example.game.model.TransformedTile
import com.example.game.rules.RulesFactory
import kotlin.random.Random

object EventManager {

    fun shouldTriggerChaosEvent(state: GameState): Boolean {
        val lab = state.rulesConfig.chaosLab
        if (!lab.anyEventModifierEnabled) return false
        val freq = lab.eventFrequencyTurns.coerceAtLeast(1)
        return state.turnNumber > 1 && state.turnCountSinceChaos >= freq
    }

    fun generateEvent(state: GameState, random: Random = Random.Default): PendingChaosEvent {
        val spec = state.boardSpec
        val lab = state.rulesConfig.chaosLab
        val rules = RulesFactory.forMode(state.mode)
        val current = state.currentPlayer
        val ownTokens = state.tokensFor(current.seat)
        val ownOnTrack = ownTokens.filter { it.isOnMainTrack(spec) }
        val unshieldedOwnOnTrack = ownOnTrack.filter { !it.hasShield }

        val candidates = mutableListOf<ChaosEventType>()

        if (lab.teleportationEnabled && ownOnTrack.isNotEmpty()) {
            val validPortals = ownOnTrack.flatMap { tok ->
                validPortalProgresses(current.seat, tok, spec)
            }
            if (validPortals.isNotEmpty()) candidates += ChaosEventType.TELEPORT
        }

        if (lab.cursesAndShieldsEnabled) {
            if (unshieldedOwnOnTrack.isNotEmpty()) {
                candidates += ChaosEventType.SHIELD
            }
            candidates += ChaosEventType.TRAP
            candidates += ChaosEventType.SLOW_CURSE
            if (ownOnTrack.any { it.progress >= 2 }) {
                candidates += ChaosEventType.REVERSE
            }
        }

        if (lab.tokenSwappingEnabled && ownOnTrack.isNotEmpty()) {
            val eligibleOpponentTokens = eligibleSwapOpponentTokens(state, current.seat, rules)
            if (eligibleOpponentTokens.isNotEmpty()) {
                val pair = findLegalSwapPair(ownOnTrack, eligibleOpponentTokens, state)
                if (pair != null) candidates += ChaosEventType.SWAP
            }
        }

        if (lab.boardTransformationsEnabled) {
            candidates += ChaosEventType.BOARD_TRANSFORM
            candidates += ChaosEventType.METEOR_SHOWER
        }

        if (lab.randomAbilitiesEnabled) {
            candidates += ChaosEventType.GRANT_ABILITY
        }

        // Always-valid arcade chaos fallbacks so event list is never empty
        candidates += ChaosEventType.DOUBLE_DICE
        candidates += ChaosEventType.LUCKY_SEVEN

        val chosen = candidates[random.nextInt(candidates.size)]
        return buildEvent(chosen, state, random)
    }

    fun buildEvent(type: ChaosEventType, state: GameState, random: Random = Random.Default): PendingChaosEvent {
        val spec = state.boardSpec
        val lab = state.rulesConfig.chaosLab
        val rules = RulesFactory.forMode(state.mode)
        val current = state.currentPlayer
        val ownOnTrack = state.tokensFor(current.seat).filter { it.isOnMainTrack(spec) }

        return when (type) {
            ChaosEventType.TELEPORT -> {
                val token = ownOnTrack.firstOrNull { tok ->
                    validPortalProgresses(current.seat, tok, spec).isNotEmpty()
                } ?: ownOnTrack.random(random)
                val options = validPortalProgresses(current.seat, token, spec)
                val (portalIdx, targetProg) = options.random(random)
                PendingChaosEvent(
                    type = ChaosEventType.TELEPORT,
                    title = "Neon Teleport",
                    description = "${current.name}'s token #${token.id + 1} warps through a Neon Portal to tile #$portalIdx!",
                    affectedSeat = current.seat,
                    targetTokenId = token.id,
                    targetTrackIndex = portalIdx,
                    targetProgress = targetProg
                )
            }
            ChaosEventType.SHIELD -> {
                val token = ownOnTrack.filter { !it.hasShield }.ifEmpty { ownOnTrack }.random(random)
                val hits = lab.intensity.shieldHits
                PendingChaosEvent(
                    type = ChaosEventType.SHIELD,
                    title = "Aegis Shield",
                    description = "${current.name}'s token #${token.id + 1} gains a $hits-hit energy shield blocking captures & hazards!",
                    affectedSeat = current.seat,
                    targetTokenId = token.id
                )
            }
            ChaosEventType.TRAP -> {
                val victim = pickFairRivalTarget(state, current.seat, random)
                PendingChaosEvent(
                    type = ChaosEventType.TRAP,
                    title = "Stasis Trap",
                    description = "A cyber trap freezes ${victim.name}, causing them to skip their next turn!",
                    affectedSeat = victim.seat
                )
            }
            ChaosEventType.SLOW_CURSE -> {
                val victim = pickFairRivalTarget(state, current.seat, random)
                PendingChaosEvent(
                    type = ChaosEventType.SLOW_CURSE,
                    title = "Gravity Curse",
                    description = "${victim.name} is cursed for 2 turns (-1 to every dice roll, minimum 1).",
                    affectedSeat = victim.seat
                )
            }
            ChaosEventType.SWAP -> {
                val oppTokens = eligibleSwapOpponentTokens(state, current.seat, rules)
                val pair = findLegalSwapPair(ownOnTrack, oppTokens, state)!!
                val oppPlayer = state.playerFor(pair.second.owner)
                PendingChaosEvent(
                    type = ChaosEventType.SWAP,
                    title = "Quantum Swap",
                    description = "${current.name}'s token #${pair.first.id + 1} swaps places with ${oppPlayer.name}'s token #${pair.second.id + 1}!",
                    affectedSeat = current.seat,
                    targetTokenId = pair.first.id,
                    secondarySeat = pair.second.owner,
                    secondaryTokenId = pair.second.id
                )
            }
            ChaosEventType.DOUBLE_DICE -> {
                PendingChaosEvent(
                    type = ChaosEventType.DOUBLE_DICE,
                    title = "Double Dice Overdrive",
                    description = "${current.name} rolls TWO dice this turn for massive movement!",
                    affectedSeat = current.seat
                )
            }
            ChaosEventType.REVERSE -> {
                PendingChaosEvent(
                    type = ChaosEventType.REVERSE,
                    title = "Reverse Polarity",
                    description = "${current.name}'s main-track movement is reversed for 1 turn!",
                    affectedSeat = current.seat
                )
            }
            ChaosEventType.LUCKY_SEVEN -> {
                PendingChaosEvent(
                    type = ChaosEventType.LUCKY_SEVEN,
                    title = "Lucky Seven",
                    description = "${current.name} gains 7 bonus steps to distribute across eligible tokens!",
                    affectedSeat = current.seat
                )
            }
            ChaosEventType.METEOR_SHOWER -> {
                val safe = spec.safeTrackIndices
                val occupied = state.tokens.mapNotNull { it.globalTrackIndex(spec) }.toSet()
                val available = (0 until spec.trackLength).filter { it !in safe && it !in occupied }
                val count = lab.intensity.transformationTileCount
                val chosenIndices = available.shuffled(random).take(count)
                PendingChaosEvent(
                    type = ChaosEventType.METEOR_SHOWER,
                    title = "Meteor Shower",
                    description = "Meteors scorch ${chosenIndices.size} tiles for 4 turns! Unshielded tokens landing there return to base.",
                    affectedSeat = current.seat,
                    meteorTrackIndices = chosenIndices
                )
            }
            ChaosEventType.BOARD_TRANSFORM -> {
                val transformType = listOf(
                    BoardTransformType.SAFE_SANCTUARY,
                    BoardTransformType.HYPER_BOOST,
                    BoardTransformType.HAZARD_SURGE
                ).random(random)
                val safe = spec.safeTrackIndices
                val occupied = state.tokens.mapNotNull { it.globalTrackIndex(spec) }.toSet()
                val available = (0 until spec.trackLength).filter { it !in safe && it !in occupied }
                val count = lab.intensity.transformationTileCount
                val chosenIndices = available.shuffled(random).take(count)
                val desc = when (transformType) {
                    BoardTransformType.SAFE_SANCTUARY -> "${chosenIndices.size} tiles become Golden Safe Sanctuaries for 4 turns!"
                    BoardTransformType.HYPER_BOOST -> "${chosenIndices.size} tiles become +3 Hyper Boost Pads for 4 turns!"
                    BoardTransformType.HAZARD_SURGE -> "${chosenIndices.size} tiles ignite into Hazard Surge zones for 4 turns!"
                }
                PendingChaosEvent(
                    type = ChaosEventType.BOARD_TRANSFORM,
                    title = transformType.title,
                    description = desc,
                    affectedSeat = current.seat,
                    meteorTrackIndices = chosenIndices,
                    transformType = transformType
                )
            }
            ChaosEventType.GRANT_ABILITY -> {
                val pool = availableAbilitiesForConfig(state)
                val ability = pool.random(random)
                PendingChaosEvent(
                    type = ChaosEventType.GRANT_ABILITY,
                    title = "Ability Drop: ${ability.title}",
                    description = "${current.name} receives ${ability.title}! ${ability.description} (${ability.limitation})",
                    affectedSeat = current.seat,
                    grantedAbility = ability
                )
            }
        }
    }

    fun applyEvent(state: GameState, event: PendingChaosEvent): Pair<GameState, List<EngineEffect>> {
        val spec = state.boardSpec
        val lab = state.rulesConfig.chaosLab
        val rules = RulesFactory.forMode(state.mode)
        val effects = mutableListOf<EngineEffect>(EngineEffect.ChaosEventApplied(event))
        var nextTokens = state.tokens
        var nextPlayers = state.players
        var nextMeteors = state.meteors
        var nextTransforms = state.transformedTiles
        var nextPhase = TurnPhase.WAITING_FOR_ROLL
        var luckyRemaining = 0
        var banner = "${event.title} active!"
        var lastTarget = state.lastChaosTargetSeat

        when (event.type) {
            ChaosEventType.TELEPORT -> {
                val tid = event.targetTokenId
                val targetProg = event.targetProgress
                if (tid != null && targetProg != null && targetProg in 0..spec.maxTrackSteps) {
                    nextTokens = nextTokens.map { t ->
                        if (t.owner == event.affectedSeat && t.id == tid && t.isOnMainTrack(spec)) {
                            t.copy(progress = targetProg)
                        } else t
                    }
                }
            }
            ChaosEventType.SHIELD -> {
                val tid = event.targetTokenId
                val shieldHits = lab.intensity.shieldHits
                if (tid != null) {
                    nextTokens = nextTokens.map { t ->
                        if (t.owner == event.affectedSeat && t.id == tid && t.isOnMainTrack(spec)) {
                            t.withShield(shieldHits)
                        } else t
                    }
                }
            }
            ChaosEventType.TRAP -> {
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == event.affectedSeat && !p.isEliminated) p.copy(skipNextTurn = true) else p
                }
                lastTarget = event.affectedSeat
            }
            ChaosEventType.SLOW_CURSE -> {
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == event.affectedSeat && !p.isEliminated) p.copy(slowCurseTurns = 2) else p
                }
                lastTarget = event.affectedSeat
            }
            ChaosEventType.SWAP -> {
                val t1 = nextTokens.firstOrNull { it.owner == event.affectedSeat && it.id == event.targetTokenId }
                val t2 = nextTokens.firstOrNull { it.owner == event.secondarySeat && it.id == event.secondaryTokenId }
                if (t1 != null && t2 != null && t1.isOnMainTrack(spec) && t2.isOnMainTrack(spec)) {
                    val idx1 = t1.globalTrackIndex(spec)
                    val idx2 = t2.globalTrackIndex(spec)
                    val t2Safe = idx2 != null && rules.isSafeSquare(idx2, state)
                    val t1Safe = idx1 != null && rules.isSafeSquare(idx1, state)
                    if (idx1 != null && idx2 != null && !t1.hasShield && !t2.hasShield && !t1Safe && !t2Safe) {
                        val newProg1 = progressForTrackIndex(t1.owner, idx2, spec)
                        val newProg2 = progressForTrackIndex(t2.owner, idx1, spec)
                        if (newProg1 in 0..spec.maxTrackSteps && newProg2 in 0..spec.maxTrackSteps) {
                            nextTokens = nextTokens.map { t ->
                                when {
                                    t.owner == t1.owner && t.id == t1.id -> t.copy(progress = newProg1)
                                    t.owner == t2.owner && t.id == t2.id -> t.copy(progress = newProg2)
                                    else -> t
                                }
                            }
                        }
                    }
                }
            }
            ChaosEventType.DOUBLE_DICE -> {
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == event.affectedSeat) p.copy(doubleDiceNextTurn = true) else p
                }
            }
            ChaosEventType.REVERSE -> {
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == event.affectedSeat) p.copy(reverseNextTurn = true) else p
                }
                lastTarget = event.affectedSeat
            }
            ChaosEventType.LUCKY_SEVEN -> {
                val activeTokens = nextTokens.filter { it.owner == event.affectedSeat && !it.isFinished(spec) }
                val outsideBase = activeTokens.filter { !it.isInBase() }
                if (outsideBase.isNotEmpty()) {
                    nextPhase = TurnPhase.DISTRIBUTING_LUCKY_SEVEN
                    luckyRemaining = 7
                    banner = "Lucky Seven: Tap tokens to spend 7 steps!"
                } else {
                    val inBase = activeTokens.firstOrNull { it.isInBase() }
                    if (inBase != null) {
                        nextTokens = nextTokens.map { t ->
                            if (t.owner == inBase.owner && t.id == inBase.id) t.copy(progress = 0) else t
                        }
                        nextPhase = TurnPhase.DISTRIBUTING_LUCKY_SEVEN
                        luckyRemaining = 6
                        banner = "Token launched! Tap tokens to spend 6 steps!"
                    }
                }
            }
            ChaosEventType.METEOR_SHOWER -> {
                val newMeteors = event.meteorTrackIndices.map { MeteorTile(it, turnsRemaining = 4) }
                val existingIndices = nextMeteors.map { it.trackIndex }.toSet()
                nextMeteors = nextMeteors + newMeteors.filter { it.trackIndex !in existingIndices }
            }
            ChaosEventType.BOARD_TRANSFORM -> {
                val tType = event.transformType ?: BoardTransformType.SAFE_SANCTUARY
                if (tType == BoardTransformType.HAZARD_SURGE) {
                    val newMeteors = event.meteorTrackIndices.map { MeteorTile(it, turnsRemaining = 4) }
                    val existingIndices = nextMeteors.map { it.trackIndex }.toSet()
                    nextMeteors = nextMeteors + newMeteors.filter { it.trackIndex !in existingIndices }
                } else {
                    val newTiles = event.meteorTrackIndices.map { TransformedTile(it, tType, turnsRemaining = 4) }
                    val existing = nextTransforms.map { it.trackIndex }.toSet()
                    nextTransforms = nextTransforms + newTiles.filter { it.trackIndex !in existing }
                }
                effects += EngineEffect.BoardTransformed(tType, event.meteorTrackIndices.size)
            }
            ChaosEventType.GRANT_ABILITY -> {
                val ability = event.grantedAbility ?: ChaosAbilityType.DASH
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == event.affectedSeat) p.copy(heldAbility = ability) else p
                }
                effects += EngineEffect.AbilityGranted(event.affectedSeat, ability)
            }
        }

        val logEntry = com.example.game.engine.EventLogEntry(
            id = (state.eventHistory.lastOrNull()?.id ?: 0) + 1,
            turnNumber = state.turnNumber,
            title = event.title,
            description = event.description,
            affectedPlayerName = nextPlayers.firstOrNull { it.seat == event.affectedSeat }?.name,
            isHazard = event.type == ChaosEventType.METEOR_SHOWER ||
                event.type == ChaosEventType.TRAP ||
                event.type == ChaosEventType.SLOW_CURSE ||
                event.type == ChaosEventType.REVERSE
        )

        val updatedState = state.copy(
            players = nextPlayers,
            tokens = nextTokens,
            meteors = nextMeteors,
            transformedTiles = nextTransforms,
            lastChaosTargetSeat = lastTarget,
            phase = nextPhase,
            pendingChaosEvent = null,
            luckySevenRemaining = luckyRemaining,
            turnCountSinceChaos = 0,
            eventHistory = (state.eventHistory + logEntry).takeLast(50),
            statusMessage = banner
        )
        return updatedState to effects
    }

    fun availableAbilitiesForConfig(state: GameState): List<ChaosAbilityType> {
        val lab = state.rulesConfig.chaosLab
        val list = mutableListOf(ChaosAbilityType.DASH)
        if (lab.cursesAndShieldsEnabled) {
            list += ChaosAbilityType.SHIELD
            list += ChaosAbilityType.REVERSE
        }
        if (lab.teleportationEnabled) list += ChaosAbilityType.TELEPORT
        if (lab.tokenSwappingEnabled) list += ChaosAbilityType.SWAP
        return list
    }

    private fun pickFairRivalTarget(state: GameState, currentSeat: SeatColor, random: Random): com.example.game.model.PlayerState {
        val activeRivals = state.activePlayers().filter { it.seat != currentSeat }
        val nonRepeated = activeRivals.filter { it.seat != state.lastChaosTargetSeat }
        return (nonRepeated.ifEmpty { activeRivals }).random(random)
    }

    private fun eligibleSwapOpponentTokens(
        state: GameState,
        currentSeat: SeatColor,
        rules: com.example.game.rules.ModeRules
    ): List<TokenState> {
        val spec = state.boardSpec
        return state.tokens.filter { tok ->
            val ownerState = state.playerFor(tok.owner)
            tok.owner != currentSeat &&
                ownerState.isMatchActive &&
                tok.isOnMainTrack(spec) &&
                !tok.hasShield &&
                tok.globalTrackIndex(spec)?.let { !rules.isSafeSquare(it, state) } == true
        }
    }

    private fun validPortalProgresses(
        seat: SeatColor,
        token: TokenState,
        spec: com.example.game.model.BoardSpec
    ): List<Pair<Int, Int>> {
        val start = spec.startIndexFor(seat)
        return spec.portalTrackIndices.mapNotNull { idx ->
            val prog = (idx - start + spec.trackLength) % spec.trackLength
            if (prog in 0..spec.maxTrackSteps && prog != token.progress) idx to prog else null
        }
    }

    fun progressForTrackIndex(seat: SeatColor, trackIndex: Int, spec: com.example.game.model.BoardSpec): Int {
        return (trackIndex - spec.startIndexFor(seat) + spec.trackLength) % spec.trackLength
    }

    fun progressForTrackIndex(seat: SeatColor, trackIndex: Int, trackLength: Int): Int {
        return (trackIndex - seat.standardStartIndex + trackLength) % trackLength
    }

    fun findLegalSwapPair(
        ownTokens: List<TokenState>,
        oppTokens: List<TokenState>,
        state: GameState
    ): Pair<TokenState, TokenState>? {
        val spec = state.boardSpec
        val rules = RulesFactory.forMode(state.mode)
        for (mine in ownTokens) {
            if (mine.hasShield || !mine.isOnMainTrack(spec)) continue
            val myIdx = mine.globalTrackIndex(spec) ?: continue
            if (rules.isSafeSquare(myIdx, state)) continue
            for (opp in oppTokens) {
                if (opp.hasShield || !opp.isOnMainTrack(spec)) continue
                val oppIdx = opp.globalTrackIndex(spec) ?: continue
                if (rules.isSafeSquare(oppIdx, state)) continue
                if (myIdx == oppIdx) continue
                val newMyProg = progressForTrackIndex(mine.owner, oppIdx, spec)
                val newOppProg = progressForTrackIndex(opp.owner, myIdx, spec)
                if (newMyProg in 0..spec.maxTrackSteps && newOppProg in 0..spec.maxTrackSteps) {
                    return mine to opp
                }
            }
        }
        return null
    }
}

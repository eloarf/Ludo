package com.example.game.events

import com.example.game.engine.EngineEffect
import com.example.game.engine.GameState
import com.example.game.engine.TurnPhase
import com.example.game.model.MeteorTile
import com.example.game.model.SeatColor
import com.example.game.model.TokenState
import kotlin.random.Random

object EventManager {

    fun shouldTriggerChaosEvent(state: GameState): Boolean {
        val freq = state.rulesConfig.chaosFrequency.turnsBetweenEvents
        return state.turnNumber > 1 && state.turnCountSinceChaos >= freq
    }

    fun generateEvent(state: GameState, random: Random = Random.Default): PendingChaosEvent {
        val spec = state.boardSpec
        val current = state.currentPlayer
        val ownTokens = state.tokensFor(current.seat)
        val ownOnTrack = ownTokens.filter { it.isOnMainTrack(spec) }
        val unshieldedOwnOnTrack = ownOnTrack.filter { !it.hasShield }

        val candidates = mutableListOf<ChaosEventType>()

        // TELEPORT: requires own token on track with a valid portal forward/around
        if (ownOnTrack.isNotEmpty()) {
            val validPortals = validPortalProgresses(current.seat, ownOnTrack.first(), spec.portalTrackIndices, spec.trackLength, spec.maxTrackSteps)
            if (validPortals.isNotEmpty()) candidates += ChaosEventType.TELEPORT
        }

        // SHIELD: requires unshielded token on track
        if (unshieldedOwnOnTrack.isNotEmpty()) {
            candidates += ChaosEventType.SHIELD
        }

        // SWAP: requires own track token and an opponent track token that can legally map to each other's route
        val opponentTrackTokens = state.tokens.filter { it.owner != current.seat && it.isOnMainTrack(spec) }
        if (ownOnTrack.isNotEmpty() && opponentTrackTokens.isNotEmpty()) {
            val pair = findLegalSwapPair(ownOnTrack, opponentTrackTokens, spec.trackLength, spec.maxTrackSteps)
            if (pair != null) candidates += ChaosEventType.SWAP
        }

        // REVERSE: requires own token on track with progress >= 2
        if (ownOnTrack.any { it.progress >= 2 }) {
            candidates += ChaosEventType.REVERSE
        }

        // Always legal events
        candidates += ChaosEventType.DOUBLE_DICE
        candidates += ChaosEventType.TRAP
        candidates += ChaosEventType.LUCKY_SEVEN
        candidates += ChaosEventType.METEOR_SHOWER

        val chosen = candidates[random.nextInt(candidates.size)]
        return buildEvent(chosen, state, random)
    }

    fun buildEvent(type: ChaosEventType, state: GameState, random: Random = Random.Default): PendingChaosEvent {
        val spec = state.boardSpec
        val current = state.currentPlayer
        val ownOnTrack = state.tokensFor(current.seat).filter { it.isOnMainTrack(spec) }

        return when (type) {
            ChaosEventType.TELEPORT -> {
                val token = ownOnTrack.random(random)
                val options = validPortalProgresses(current.seat, token, spec.portalTrackIndices, spec.trackLength, spec.maxTrackSteps)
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
                PendingChaosEvent(
                    type = ChaosEventType.SHIELD,
                    title = "Aegis Shield",
                    description = "${current.name}'s token #${token.id + 1} gains an energy shield blocking 1 capture or meteor!",
                    affectedSeat = current.seat,
                    targetTokenId = token.id
                )
            }
            ChaosEventType.TRAP -> {
                val rivals = state.players.filter { it.seat != current.seat }
                val victim = rivals.random(random)
                PendingChaosEvent(
                    type = ChaosEventType.TRAP,
                    title = "Stasis Trap",
                    description = "A cyber trap freezes ${victim.name}, causing them to lose their next turn!",
                    affectedSeat = victim.seat
                )
            }
            ChaosEventType.SWAP -> {
                val oppTokens = state.tokens.filter { it.owner != current.seat && it.isOnMainTrack(spec) }
                val pair = findLegalSwapPair(ownOnTrack, oppTokens, spec.trackLength, spec.maxTrackSteps)!!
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
                    description = "${current.name}'s track movement is reversed this turn!",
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
                val chosenIndices = available.shuffled(random).take(3)
                PendingChaosEvent(
                    type = ChaosEventType.METEOR_SHOWER,
                    title = "Meteor Shower",
                    description = "Meteors scorch ${chosenIndices.size} tiles for 4 turns! Landing on one sends unshielded tokens to base.",
                    affectedSeat = current.seat,
                    meteorTrackIndices = chosenIndices
                )
            }
        }
    }

    fun applyEvent(state: GameState, event: PendingChaosEvent): Pair<GameState, List<EngineEffect>> {
        val spec = state.boardSpec
        val effects = mutableListOf<EngineEffect>(EngineEffect.ChaosEventApplied(event))
        var nextTokens = state.tokens
        var nextPlayers = state.players
        var nextMeteors = state.meteors
        var nextPhase = TurnPhase.WAITING_FOR_ROLL
        var luckyRemaining = 0
        var banner = "${event.title} active!"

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
                if (tid != null) {
                    nextTokens = nextTokens.map { t ->
                        if (t.owner == event.affectedSeat && t.id == tid && t.isOnMainTrack(spec)) {
                            t.copy(hasShield = true)
                        } else t
                    }
                }
            }
            ChaosEventType.TRAP -> {
                nextPlayers = nextPlayers.map { p ->
                    if (p.seat == event.affectedSeat) p.copy(skipNextTurn = true) else p
                }
            }
            ChaosEventType.SWAP -> {
                val t1 = nextTokens.firstOrNull { it.owner == event.affectedSeat && it.id == event.targetTokenId }
                val t2 = nextTokens.firstOrNull { it.owner == event.secondarySeat && it.id == event.secondaryTokenId }
                if (t1 != null && t2 != null && t1.isOnMainTrack(spec) && t2.isOnMainTrack(spec)) {
                    val idx1 = t1.globalTrackIndex(spec)
                    val idx2 = t2.globalTrackIndex(spec)
                    if (idx1 != null && idx2 != null) {
                        val newProg1 = progressForTrackIndex(t1.owner, idx2, spec.trackLength)
                        val newProg2 = progressForTrackIndex(t2.owner, idx1, spec.trackLength)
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
        }

        val updatedState = state.copy(
            players = nextPlayers,
            tokens = nextTokens,
            meteors = nextMeteors,
            phase = nextPhase,
            pendingChaosEvent = null,
            luckySevenRemaining = luckyRemaining,
            turnCountSinceChaos = 0,
            statusMessage = banner
        )
        return updatedState to effects
    }

    private fun validPortalProgresses(
        seat: SeatColor,
        token: TokenState,
        portals: List<Int>,
        trackLength: Int,
        maxTrackSteps: Int
    ): List<Pair<Int, Int>> {
        val start = seat.standardStartIndex
        return portals.mapNotNull { idx ->
            val prog = (idx - start + trackLength) % trackLength
            if (prog in 0..maxTrackSteps && prog != token.progress) idx to prog else null
        }
    }

    private fun progressForTrackIndex(seat: SeatColor, trackIndex: Int, trackLength: Int): Int {
        return (trackIndex - seat.standardStartIndex + trackLength) % trackLength
    }

    private fun findLegalSwapPair(
        ownTokens: List<TokenState>,
        oppTokens: List<TokenState>,
        trackLength: Int,
        maxTrackSteps: Int
    ): Pair<TokenState, TokenState>? {
        for (mine in ownTokens) {
            val myIdx = (mine.owner.standardStartIndex + mine.progress) % trackLength
            for (opp in oppTokens) {
                val oppIdx = (opp.owner.standardStartIndex + opp.progress) % trackLength
                if (myIdx == oppIdx) continue
                val newMyProg = progressForTrackIndex(mine.owner, oppIdx, trackLength)
                val newOppProg = progressForTrackIndex(opp.owner, myIdx, trackLength)
                if (newMyProg in 0..maxTrackSteps && newOppProg in 0..maxTrackSteps) {
                    return mine to opp
                }
            }
        }
        return null
    }
}

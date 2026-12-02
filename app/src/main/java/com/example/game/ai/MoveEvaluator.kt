package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import com.example.game.events.EventManager
import com.example.game.model.BoardTransformType
import com.example.game.model.ChaosAbilityType
import com.example.game.model.DreamRuleType
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.SeatColor
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenState
import com.example.game.rules.ModeRules
import com.example.game.rules.RulesFactory

object MoveEvaluator {

    fun scoreMove(
        state: GameState,
        move: LegalMove,
        deepLookahead: Boolean
    ): Double {
        val spec = state.boardSpec
        val rules = RulesFactory.forMode(state.mode)
        val current = state.currentPlayer
        val token = state.tokens.first { it.owner == move.tokenOwner && it.id == move.tokenId }

        var score = 0.0

        // 1. Finishing a token
        if (move.willFinish) {
            score += when (state.mode) {
                GameMode.KING_OF_THE_BOARD -> 75.0 // +4 territory points, important but secondary to Crown/zones
                else -> if (deepLookahead) 150.0 else 105.0
            }
        }

        // 2. Capturing an opponent token
        if (move.willCapture) {
            var captureValue = if (deepLookahead) 100.0 else 78.0
            if (state.mode == GameMode.TREASURE_HUNT && state.rulesConfig.treasureCaptureBounty) {
                captureValue += 25.0
            }
            val isElim = (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
                state.rulesConfig.chaosLab.isEliminationEnabled
            if (isElim) {
                // High priority for eliminating a 1-life rival!
                val destTok = TokenState(token.id, token.owner, move.toProgress, token.shieldHitsRemaining)
                val destIdx = destTok.globalTrackIndex(spec)
                val targetOnTile = if (destIdx != null) {
                    state.tokens.firstOrNull {
                        it.owner != current.seat &&
                            state.playerFor(it.owner).isMatchActive &&
                            it.globalTrackIndex(spec) == destIdx
                    }
                } else null
                val targetLives = targetOnTile?.let { state.playerFor(it.owner).livesRemaining } ?: 3
                captureValue += if (targetLives == 1) 145.0 else 40.0
            }
            if (state.mode == GameMode.ELEMENTAL_WAR) {
                val myEl = state.specialState.elementFor(current.seat)?.element
                val destTok = TokenState(token.id, token.owner, move.toProgress)
                val destIdx = destTok.globalTrackIndex(spec)
                val opp = if (destIdx != null) {
                    state.tokens.firstOrNull { it.owner != current.seat && it.globalTrackIndex(spec) == destIdx }
                } else null
                val oppEl = opp?.let { state.specialState.elementFor(it.owner)?.element }
                if (myEl != null && oppEl != null && myEl.counters(oppEl)) {
                    captureValue += 35.0
                }
            }
            score += captureValue
        }

        // 3. Releasing from base
        if (move.fromProgress < 0 && move.toProgress == 0) {
            val activeCount = state.tokensFor(current.seat).count { !it.isInBase() && !it.isFinished(spec) }
            score += if (activeCount == 0) 75.0 else 48.0
        }

        // 4. Entering home stretch
        val enteringHomeStretch = move.fromProgress <= spec.maxTrackSteps && move.toProgress > spec.maxTrackSteps
        if (enteringHomeStretch && !move.willFinish) {
            score += if (current.livesRemaining == 1 && state.rulesConfig.chaosLab.isEliminationEnabled) 90.0 else 65.0
        }

        // 5. Progress along the board
        score += (move.toProgress.toDouble() / spec.finishStep.toDouble()) * 34.0

        val destToken = TokenState(token.id, token.owner, move.toProgress, token.shieldHitsRemaining)
        var destTrackIdx = destToken.globalTrackIndex(spec)
        val srcTrackIdx = token.globalTrackIndex(spec)

        // Account for Wormhole / Glitch Portal warp destination in Cosmic Chaos & Glitch World
        if (destTrackIdx != null && (state.mode == GameMode.COSMIC_CHAOS || state.mode == GameMode.GLITCH_WORLD)) {
            val portal = state.specialState.specialTiles.firstOrNull {
                it.trackIndex == destTrackIdx &&
                    (it.kind == SpecialTileKind.WORMHOLE_ALPHA ||
                        it.kind == SpecialTileKind.WORMHOLE_BETA ||
                        it.kind == SpecialTileKind.GLITCH_PORTAL) &&
                    it.linkedTrackIndex != null
            }
            if (portal?.linkedTrackIndex != null) {
                val warpedProg = EventManager.progressForTrackIndex(current.seat, portal.linkedTrackIndex, spec)
                val progGain = warpedProg - move.toProgress
                score += progGain * 1.4
                destTrackIdx = portal.linkedTrackIndex
            }
        }

        if (destTrackIdx != null) {
            // State-aware safe square check
            if (rules.isSafeSquare(destTrackIdx, state)) {
                score += if (current.livesRemaining == 1) 62.0 else 38.0
            }

            // Meteor hazard penalty
            if (state.meteors.any { it.trackIndex == destTrackIdx }) {
                score -= if (token.hasShield) 16.0 else 190.0
            }

            // Hyper boost pad
            if (state.transformedTiles.any { it.trackIndex == destTrackIdx && it.type == BoardTransformType.HYPER_BOOST }) {
                score += 24.0
            }

            // Treasure evaluation
            if (state.mode == GameMode.TREASURE_HUNT) {
                val treasure = state.treasures.firstOrNull { !it.collected && it.trackIndex == destTrackIdx }
                if (treasure != null) {
                    score += treasure.kind.coinDelta * 1.4
                }
            }

            // Speed / Rush boost
            if (move.isSpeedBoost) {
                score += 26.0
            }

            // King of the Board territorial evaluation
            if (state.mode == GameMode.KING_OF_THE_BOARD) {
                val destZone = state.specialState.controlZones.firstOrNull { it.trackIndex == destTrackIdx }
                if (destZone != null) {
                    score += when {
                        destZone.isCrown && destZone.ownerSeat != current.seat -> 115.0
                        destZone.isCrown -> 45.0
                        destZone.ownerSeat == null -> 65.0
                        destZone.ownerSeat != current.seat -> 82.0
                        else -> 25.0
                    }
                }
                // Caution: don't abandon a held Crown/zone lightly if no other ally stands there
                if (srcTrackIdx != null) {
                    val srcZone = state.specialState.controlZones.firstOrNull { it.trackIndex == srcTrackIdx }
                    if (srcZone != null && srcZone.ownerSeat == current.seat) {
                        val alliesStillThere = state.tokensFor(current.seat).count {
                            it.id != token.id && it.globalTrackIndex(spec) == srcTrackIdx
                        }
                        if (alliesStillThere == 0) {
                            score -= if (srcZone.isCrown) 75.0 else 42.0
                        }
                    }
                }
            }

            // Haunted Ludo ghost / holy ground / spirit gate awareness
            if (state.mode == GameMode.HAUNTED_LUDO) {
                val spiritGate = state.specialState.specialTiles.firstOrNull {
                    it.trackIndex == destTrackIdx && it.kind == SpecialTileKind.SPIRIT_GATE && it.linkedTrackIndex != null
                }
                if (spiritGate?.linkedTrackIndex != null) {
                    val warpedProg = EventManager.progressForTrackIndex(current.seat, spiritGate.linkedTrackIndex, spec)
                    if (warpedProg > move.toProgress) {
                        score += (warpedProg - move.toProgress) * 1.3
                    }
                }
                val isGhost = state.specialState.specialTiles.any {
                    it.trackIndex == destTrackIdx && it.kind == SpecialTileKind.HAUNTED_GHOST
                }
                val isHoly = state.specialState.specialTiles.any {
                    it.trackIndex == destTrackIdx && it.kind == SpecialTileKind.HOLY_GROUND
                }
                if (isGhost && !token.hasShield && !isHoly) score -= 75.0
                if (isHoly) score += if (current.slowCurseTurns > 0 || current.reverseNextTurn) 58.0 else 32.0
            }

            // Glitch World unstable warning
            if (state.mode == GameMode.GLITCH_WORLD) {
                val isUnstable = state.specialState.specialTiles.any {
                    it.trackIndex == destTrackIdx && it.kind == SpecialTileKind.GLITCH_UNSTABLE
                }
                if (isUnstable) score -= 22.0
            }

            // Cosmic Chaos gravity proximity awareness
            if (state.mode == GameMode.COSMIC_CHAOS) {
                val well = state.specialState.specialTiles.firstOrNull { it.kind == SpecialTileKind.GRAVITY_WELL }
                if (well != null && destTrackIdx == well.trackIndex && !token.hasShield) {
                    score -= 12.0
                }
            }

            // Teammate stacking bonus
            if (state.mode == GameMode.TEAM_BATTLE) {
                val hasTeammateThere = state.tokens.any { t ->
                    t.owner != current.seat &&
                        rules.isTeammate(current, state.playerFor(t.owner)) &&
                        t.globalTrackIndex(spec) == destTrackIdx
                }
                if (hasTeammateThere) score += 18.0
            }

            if (deepLookahead) {
                val destThreat = threatLevelAt(state, current.seat, destTrackIdx, rules)
                val srcThreat = if (srcTrackIdx != null) threatLevelAt(state, current.seat, srcTrackIdx, rules) else 0.0
                val lifeWeight = if ((state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
                    state.rulesConfig.chaosLab.isEliminationEnabled &&
                    current.livesRemaining == 1
                ) 2.2 else 1.0

                if (!token.hasShield && !rules.isSafeSquare(destTrackIdx, state)) {
                    score -= destThreat * 16.0 * lifeWeight
                }
                if (srcThreat > 0.0 && (rules.isSafeSquare(destTrackIdx, state) || destThreat < srcThreat)) {
                    score += srcThreat * 14.0 * lifeWeight
                }
                score += offensivePressureAt(state, current.seat, destTrackIdx, rules) * 7.5
            }
        }

        if (move.isReverse && !move.willCapture) {
            score -= 14.0
        }

        return score
    }

    fun threatLevelAt(
        state: GameState,
        mySeat: SeatColor,
        trackIdx: Int,
        rules: ModeRules
    ): Double {
        val spec = state.boardSpec
        if (rules.isSafeSquare(trackIdx, state)) return 0.0
        val me = state.playerFor(mySeat)
        var threats = 0.0
        for (opp in state.tokens) {
            val oppState = state.playerFor(opp.owner)
            if (!oppState.isMatchActive || rules.isTeammate(me, oppState)) continue
            val oppIdx = opp.globalTrackIndex(spec) ?: continue
            val dist = (trackIdx - oppIdx + spec.trackLength) % spec.trackLength
            val maxThreatRange = if (oppState.doubleDiceNextTurn) 12 else 6
            if (dist in 1..maxThreatRange) {
                threats += (maxThreatRange + 1 - dist).toDouble() / maxThreatRange.toDouble()
            }
        }
        return threats
    }

    private fun offensivePressureAt(
        state: GameState,
        mySeat: SeatColor,
        trackIdx: Int,
        rules: ModeRules
    ): Double {
        val spec = state.boardSpec
        val me = state.playerFor(mySeat)
        var pressure = 0.0
        for (opp in state.tokens) {
            val oppState = state.playerFor(opp.owner)
            if (!oppState.isMatchActive || rules.isTeammate(me, oppState)) continue
            val oppIdx = opp.globalTrackIndex(spec) ?: continue
            if (rules.isSafeSquare(oppIdx, state) || opp.hasShield) continue
            val dist = (oppIdx - trackIdx + spec.trackLength) % spec.trackLength
            if (dist in 1..6) {
                pressure += 1.0
            }
        }
        return pressure
    }

    fun chooseStrategicChaosAbility(state: GameState): AbilityDecision? {
        val current = state.currentPlayer
        if (current.abilityCooldownTurns > 0) return null
        val ability = current.heldAbility ?: return null
        val spec = state.boardSpec
        val rules = RulesFactory.forMode(state.mode)
        val ownTrack = state.tokensFor(current.seat).filter { it.isOnMainTrack(spec) }

        return when (ability) {
            ChaosAbilityType.SHIELD -> {
                if (!state.rulesConfig.chaosLab.cursesAndShieldsEnabled) return null
                val endangered = ownTrack.filter { !it.hasShield }.maxByOrNull { tok ->
                    val idx = tok.globalTrackIndex(spec) ?: 0
                    threatLevelAt(state, current.seat, idx, rules) * 100.0 + tok.progress
                } ?: return null
                val idx = endangered.globalTrackIndex(spec) ?: return null
                val threat = threatLevelAt(state, current.seat, idx, rules)
                if (threat > 0.2 || current.livesRemaining == 1 || endangered.progress >= 30) {
                    AbilityDecision(targetTokenId = endangered.id)
                } else null
            }
            ChaosAbilityType.DASH -> {
                if (ownTrack.isNotEmpty() || state.tokensFor(current.seat).any { it.isInHomeStretch(spec) }) {
                    AbilityDecision()
                } else null
            }
            ChaosAbilityType.TELEPORT -> {
                if (!state.rulesConfig.chaosLab.teleportationEnabled || ownTrack.isEmpty()) return null
                val candidate = ownTrack.firstOrNull { tok ->
                    spec.portalTrackIndices.any { portalIdx ->
                        val prog = EventManager.progressForTrackIndex(current.seat, portalIdx, spec)
                        prog in 0..spec.maxTrackSteps && prog - tok.progress >= 8
                    }
                } ?: return null
                AbilityDecision(targetTokenId = candidate.id)
            }
            ChaosAbilityType.SWAP -> {
                if (!state.rulesConfig.chaosLab.tokenSwappingEnabled) return null
                val myTrailing = ownTrack.filter { !it.hasShield }.minByOrNull { it.progress } ?: return null
                val oppTokens = state.tokens.filter { t ->
                    val o = state.playerFor(t.owner)
                    t.owner != current.seat && o.isMatchActive && t.isOnMainTrack(spec) && !t.hasShield &&
                        t.globalTrackIndex(spec)?.let { !rules.isSafeSquare(it, state) } == true
                }
                val pair = EventManager.findLegalSwapPair(listOf(myTrailing), oppTokens, state) ?: return null
                val idxOpp = pair.second.globalTrackIndex(spec) ?: return null
                val newProg = EventManager.progressForTrackIndex(current.seat, idxOpp, spec)
                if (newProg - pair.first.progress >= 8) {
                    AbilityDecision(
                        targetTokenId = pair.first.id,
                        targetOpponentSeat = pair.second.owner,
                        targetOpponentTokenId = pair.second.id
                    )
                } else null
            }
            ChaosAbilityType.REVERSE -> {
                if (!state.rulesConfig.chaosLab.cursesAndShieldsEnabled) return null
                val leader = state.activePlayers()
                    .filter { it.seat != current.seat }
                    .maxByOrNull { p ->
                        state.tokensFor(p.seat).sumOf { it.progress.coerceAtLeast(0) }
                    } ?: return null
                if (state.tokensFor(leader.seat).any { it.isOnMainTrack(spec) && it.progress >= 10 }) {
                    AbilityDecision(targetOpponentSeat = leader.seat)
                } else null
            }
        }
    }

    fun chooseStrategicSpecialAbility(state: GameState): SpecialAbilityDecision? {
        val current = state.currentPlayer
        val spec = state.boardSpec
        val rules = RulesFactory.forMode(state.mode)
        val ownTrack = state.tokensFor(current.seat).filter { it.isOnMainTrack(spec) }

        return when (state.mode) {
            GameMode.ELEMENTAL_WAR -> {
                val es = state.specialState.elementFor(current.seat) ?: return null
                if (es.charges <= 0 || es.cooldownTurns > 0) return null
                when (es.element) {
                    ElementType.FIRE -> {
                        if (ownTrack.isNotEmpty() || state.tokensFor(current.seat).any { it.isInHomeStretch(spec) }) {
                            SpecialAbilityDecision()
                        } else null
                    }
                    ElementType.WATER, ElementType.EARTH -> {
                        val risky = ownTrack.maxByOrNull { tok ->
                            val idx = tok.globalTrackIndex(spec) ?: 0
                            threatLevelAt(state, current.seat, idx, rules) * 50.0 + tok.progress
                        } ?: return null
                        val idx = risky.globalTrackIndex(spec) ?: return null
                        if (threatLevelAt(state, current.seat, idx, rules) > 0.1 || risky.progress >= 25) {
                            SpecialAbilityDecision(targetTokenId = risky.id)
                        } else null
                    }
                    ElementType.LIGHTNING -> {
                        val best = ownTrack.maxByOrNull { it.progress } ?: return null
                        SpecialAbilityDecision(targetTokenId = best.id)
                    }
                }
            }
            GameMode.HAUNTED_LUDO -> {
                val cd = state.specialState.hauntedWardCooldowns.firstOrNull { it.seat == current.seat }?.streak ?: 1
                if (cd > 0) return null
                if (current.slowCurseTurns > 0 || current.reverseNextTurn) {
                    return SpecialAbilityDecision(targetTokenId = ownTrack.maxByOrNull { it.progress }?.id)
                }
                val risky = ownTrack.firstOrNull { tok ->
                    val idx = tok.globalTrackIndex(spec) ?: return@firstOrNull false
                    threatLevelAt(state, current.seat, idx, rules) > 0.2
                }
                risky?.let { SpecialAbilityDecision(targetTokenId = it.id) }
            }
            GameMode.DREAM_LOGIC -> {
                val lucid = state.specialState.lucidFor(current.seat) ?: return null
                if (lucid.charges <= 0 || lucid.lucidActiveThisTurn) return null
                val nearHome = state.tokensFor(current.seat).any {
                    it.progress >= (spec.maxTrackSteps - 8).coerceAtLeast(10) && !it.isFinished(spec)
                }
                if (nearHome && (state.specialState.activeDreamRule == DreamRuleType.REVERSE_DREAM ||
                        state.specialState.activeDreamRule == DreamRuleType.DREAM_SHIFT)
                ) {
                    SpecialAbilityDecision()
                } else null
            }
            else -> null
        }
    }
}

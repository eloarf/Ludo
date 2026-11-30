package com.example.game.ai

import com.example.game.engine.GameState
import com.example.game.engine.LegalMove
import com.example.game.model.GameMode
import com.example.game.model.SeatColor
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

        // 1. Finishing a token is highest priority
        if (move.willFinish) {
            score += if (deepLookahead) 140.0 else 100.0
        }

        // 2. Capturing an opponent token
        if (move.willCapture) {
            score += if (deepLookahead) 95.0 else 75.0
            if (state.mode == GameMode.TREASURE_HUNT && state.rulesConfig.treasureCaptureBounty) {
                score += 25.0
            }
        }

        // 3. Releasing from base
        if (move.fromProgress < 0 && move.toProgress == 0) {
            score += 48.0
        }

        // 4. Entering home stretch (safe from all captures!)
        val enteringHomeStretch = move.fromProgress <= spec.maxTrackSteps && move.toProgress > spec.maxTrackSteps
        if (enteringHomeStretch) {
            score += 65.0
        }

        // 5. Progress along the board
        score += (move.toProgress.toDouble() / spec.finishStep.toDouble()) * 32.0

        // 6. Destination track analysis
        val destToken = TokenState(token.id, token.owner, move.toProgress, token.hasShield)
        val destTrackIdx = destToken.globalTrackIndex(spec)
        val srcTrackIdx = token.globalTrackIndex(spec)

        if (destTrackIdx != null) {
            // Safe square bonus
            if (rules.isSafeSquare(destTrackIdx, state.rulesConfig)) {
                score += 36.0
            }

            // Meteor hazard penalty
            if (state.meteors.any { it.trackIndex == destTrackIdx }) {
                score -= if (token.hasShield) 15.0 else 180.0
            }

            // Treasure evaluation
            if (state.mode == GameMode.TREASURE_HUNT) {
                val treasure = state.treasures.firstOrNull { !it.collected && it.trackIndex == destTrackIdx }
                if (treasure != null) {
                    score += treasure.kind.coinDelta * 1.4
                }
            }

            // Speed boost bonus
            if (move.isSpeedBoost) {
                score += 24.0
            }

            // Teammate stacking bonus in Team Battle
            if (state.mode == GameMode.TEAM_BATTLE) {
                val hasTeammateThere = state.tokens.any { t ->
                    t.owner != current.seat &&
                        rules.isTeammate(current, state.playerFor(t.owner)) &&
                        t.globalTrackIndex(spec) == destTrackIdx
                }
                if (hasTeammateThere) score += 18.0
            }

            if (deepLookahead) {
                // Evaluate threat at destination vs safety at source
                val destThreat = threatLevelAt(state, current.seat, destTrackIdx, rules)
                val srcThreat = if (srcTrackIdx != null) threatLevelAt(state, current.seat, srcTrackIdx, rules) else 0.0
                if (!token.hasShield && !rules.isSafeSquare(destTrackIdx, state.rulesConfig)) {
                    score -= destThreat * 14.0
                }
                // Escaping an immediate threat adds defensive value
                if (srcThreat > 0.0 && (rules.isSafeSquare(destTrackIdx, state.rulesConfig) || destThreat < srcThreat)) {
                    score += srcThreat * 12.0
                }
                // Bonus if moving into prime capture range (1..6 behind an unshielded enemy)
                score += offensivePressureAt(state, current.seat, destTrackIdx, rules) * 6.0
            }
        }

        // Penalize reverse if it moves backward unnecessarily unless capturing/getting safe
        if (move.isReverse && !move.willCapture) {
            score -= 12.0
        }

        return score
    }

    private fun threatLevelAt(
        state: GameState,
        mySeat: SeatColor,
        trackIdx: Int,
        rules: ModeRules
    ): Double {
        val spec = state.boardSpec
        if (rules.isSafeSquare(trackIdx, state.rulesConfig)) return 0.0
        val me = state.playerFor(mySeat)
        var threats = 0.0
        for (opp in state.tokens) {
            if (rules.isTeammate(me, state.playerFor(opp.owner))) continue
            val oppIdx = opp.globalTrackIndex(spec) ?: continue
            val dist = (trackIdx - oppIdx + spec.trackLength) % spec.trackLength
            if (dist in 1..6) {
                threats += (7 - dist) / 6.0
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
            if (rules.isTeammate(me, state.playerFor(opp.owner))) continue
            val oppIdx = opp.globalTrackIndex(spec) ?: continue
            if (rules.isSafeSquare(oppIdx, state.rulesConfig)) continue
            val dist = (oppIdx - trackIdx + spec.trackLength) % spec.trackLength
            if (dist in 1..6) {
                pressure += 1.0
            }
        }
        return pressure
    }
}

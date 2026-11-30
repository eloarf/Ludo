package com.example.game.engine

import com.example.game.model.DiceRollResult
import com.example.game.model.GameMode
import com.example.game.model.PlayerState
import com.example.game.model.TokenState
import com.example.game.rules.ModeRules

object MoveValidator {

    fun computeLegalMoves(
        state: GameState,
        roll: DiceRollResult,
        rules: ModeRules
    ): List<LegalMove> {
        val spec = state.boardSpec
        val current = state.currentPlayer
        val steps = roll.total

        val ownTokens = state.tokensFor(current.seat)
        val ownAllFinished = ownTokens.all { it.isFinished(spec) }

        // In Team Battle, once a player finishes all their own tokens, they help move their teammate's tokens
        val candidateTokens = if (state.mode == GameMode.TEAM_BATTLE && ownAllFinished) {
            val teammate = state.players.firstOrNull { it.seat != current.seat && rules.isTeammate(current, it) }
            if (teammate != null) state.tokensFor(teammate.seat) else ownTokens
        } else {
            ownTokens
        }

        val moves = mutableListOf<LegalMove>()
        for (token in candidateTokens) {
            if (token.isFinished(spec)) continue

            if (token.isInBase()) {
                if (!current.reverseNextTurn && rules.canReleaseFromBase(steps, roll.die1, roll.die2, state.rulesConfig)) {
                    val destIdx = TokenState(token.id, token.owner, 0).globalTrackIndex(spec)
                    val capture = destIdx != null && willCaptureAt(state, current, destIdx, rules)
                    val treasure = destIdx != null && state.treasures.any { !it.collected && it.trackIndex == destIdx }
                    moves += LegalMove(
                        tokenOwner = token.owner,
                        tokenId = token.id,
                        stepsToMove = 1,
                        fromProgress = token.progress,
                        toProgress = 0,
                        willCapture = capture,
                        willFinish = false,
                        willCollectTreasure = treasure
                    )
                }
                continue
            }

            // Token is on TRACK or HOME_STRETCH
            if (current.reverseNextTurn && token.isOnMainTrack(spec) && token.progress > 0) {
                val targetProgress = (token.progress - steps).coerceAtLeast(0)
                val destIdx = TokenState(token.id, token.owner, targetProgress).globalTrackIndex(spec)
                val capture = destIdx != null && willCaptureAt(state, current, destIdx, rules)
                val treasure = destIdx != null && state.treasures.any { !it.collected && it.trackIndex == destIdx }
                moves += LegalMove(
                    tokenOwner = token.owner,
                    tokenId = token.id,
                    stepsToMove = token.progress - targetProgress,
                    fromProgress = token.progress,
                    toProgress = targetProgress,
                    willCapture = capture,
                    willFinish = false,
                    willCollectTreasure = treasure,
                    isReverse = true
                )
            } else {
                val rawTarget = token.progress + steps
                if (state.rulesConfig.exactRollToFinish && rawTarget > spec.finishStep) {
                    continue
                }
                var finalProgress = rawTarget.coerceAtMost(spec.finishStep)
                var boosted = false
                if (state.mode == GameMode.SPEED && state.rulesConfig.speedBonusMovement && finalProgress in 0..spec.maxTrackSteps) {
                    val landedIdx = TokenState(token.id, token.owner, finalProgress).globalTrackIndex(spec)
                    if (landedIdx != null && landedIdx in spec.boostTrackIndices && finalProgress + 2 <= spec.finishStep) {
                        finalProgress += 2
                        boosted = true
                    }
                }
                val destIdx = TokenState(token.id, token.owner, finalProgress).globalTrackIndex(spec)
                val capture = destIdx != null && willCaptureAt(state, current, destIdx, rules)
                val treasure = destIdx != null && state.treasures.any { !it.collected && it.trackIndex == destIdx }
                moves += LegalMove(
                    tokenOwner = token.owner,
                    tokenId = token.id,
                    stepsToMove = finalProgress - token.progress,
                    fromProgress = token.progress,
                    toProgress = finalProgress,
                    willCapture = capture,
                    willFinish = finalProgress == spec.finishStep,
                    willCollectTreasure = treasure,
                    isSpeedBoost = boosted
                )
            }
        }
        return moves
    }

    private fun willCaptureAt(
        state: GameState,
        attacker: PlayerState,
        trackIndex: Int,
        rules: ModeRules
    ): Boolean {
        val spec = state.boardSpec
        val opponentsOnTile = state.tokens.filter { t ->
            t.globalTrackIndex(spec) == trackIndex &&
                !rules.isTeammate(attacker, state.playerFor(t.owner))
        }
        if (opponentsOnTile.isEmpty()) return false
        return opponentsOnTile.any { opp ->
            val defender = state.playerFor(opp.owner)
            rules.canCapture(attacker, defender, trackIndex, state.rulesConfig)
        }
    }
}

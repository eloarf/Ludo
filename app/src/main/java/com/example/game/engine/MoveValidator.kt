package com.example.game.engine

import com.example.game.model.BoardTransformType
import com.example.game.model.DiceRollResult
import com.example.game.model.DreamRuleType
import com.example.game.model.GameMode
import com.example.game.model.PlayerState
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenState
import com.example.game.rules.ModeRules
import com.example.game.special.SpecialModeEngine

object MoveValidator {

    data class MoveValidationResult(
        val legalMoves: List<LegalMove>,
        val warningMessage: String? = null
    )

    fun effectiveStepCount(roll: DiceRollResult, player: PlayerState, state: GameState? = null): Int {
        var base = roll.total
        if (state != null && state.mode == GameMode.DREAM_LOGIC) {
            val lucid = state.specialState.lucidFor(player.seat)?.lucidActiveThisTurn == true
            if (!lucid && state.specialState.activeDreamRule == DreamRuleType.MIRROR_WORLD) {
                base = (7 - roll.die1).coerceIn(1, 6) + (roll.die2 ?: 0)
            }
        }
        var extra = player.bonusDashSteps - (if (player.slowCurseTurns > 0) 1 else 0)
        if (state != null) {
            when (state.mode) {
                GameMode.ELEMENTAL_WAR -> {
                    val el = state.specialState.elementFor(player.seat)
                    if (el != null) {
                        if (el.flameStrikeActive) extra += 2
                        extra += el.flowStepBonus
                    }
                }
                GameMode.COSMIC_CHAOS -> {
                    if (state.specialState.cosmicSolarSurgeTurns > 0) extra += 2
                }
                GameMode.LUDO_RUSH -> {
                    val streak = state.specialState.rushFor(player.seat)?.streak ?: 0
                    if (streak >= 2) extra += 1
                    if (state.specialState.suddenDeathActive) extra += 1
                }
                else -> Unit
            }
        }
        return (base + extra).coerceAtLeast(1)
    }

    fun computeLegalMoves(
        state: GameState,
        roll: DiceRollResult,
        rules: ModeRules
    ): List<LegalMove> = computeLegalMovesDetailed(state, roll, rules).legalMoves

    fun computeLegalMovesDetailed(
        state: GameState,
        roll: DiceRollResult,
        rules: ModeRules
    ): MoveValidationResult {
        val spec = state.boardSpec
        val current = state.currentPlayer
        if (current.isEliminated) return MoveValidationResult(emptyList())

        val lucid = state.mode == GameMode.DREAM_LOGIC &&
            state.specialState.lucidFor(current.seat)?.lucidActiveThisTurn == true

        val primarySteps = effectiveStepCount(roll, current, state)
        val stepChoices = if (
            state.mode == GameMode.DREAM_LOGIC &&
            !lucid &&
            state.specialState.activeDreamRule == DreamRuleType.DOUBLE_VISION
        ) {
            val echo = (7 - roll.die1).coerceIn(1, 6)
            if (echo != primarySteps) listOf(primarySteps, echo) else listOf(primarySteps)
        } else {
            listOf(primarySteps)
        }

        val isReversed = current.reverseNextTurn ||
            (state.mode == GameMode.COSMIC_CHAOS && state.specialState.cosmicTimeRiftTurns > 0) ||
            (state.mode == GameMode.DREAM_LOGIC && !lucid && state.specialState.activeDreamRule == DreamRuleType.REVERSE_DREAM)

        val mirrorReleaseAllowed = state.mode == GameMode.DREAM_LOGIC &&
            !lucid &&
            state.specialState.activeDreamRule == DreamRuleType.MIRROR_WORLD &&
            (roll.die1 == 1 || roll.die1 == 6)

        val ownTokens = state.tokensFor(current.seat)
        val ownAllFinished = ownTokens.all { it.isFinished(spec) }

        val candidateTokens = if (state.mode == GameMode.TEAM_BATTLE && ownAllFinished) {
            val teammate = state.players.firstOrNull {
                it.isMatchActive && it.seat != current.seat && rules.isTeammate(current, it)
            }
            if (teammate != null) state.tokensFor(teammate.seat) else ownTokens
        } else {
            ownTokens
        }

        val voidIndices = if (state.mode == GameMode.GLITCH_WORLD) {
            state.specialState.specialTiles
                .filter { it.kind == SpecialTileKind.GLITCH_VOID }
                .map { it.trackIndex }
                .toSet()
        } else emptySet()

        val moves = mutableListOf<LegalMove>()
        val voidBlockedMoves = mutableListOf<LegalMove>()
        var warning: String? = null

        for (token in candidateTokens) {
            if (token.isFinished(spec)) continue

            if (token.isInBase()) {
                val canRelease = !isReversed &&
                    (mirrorReleaseAllowed || rules.canReleaseFromBase(primarySteps, roll.die1, roll.die2, state.rulesConfig))
                if (canRelease) {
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
                        willCollectTreasure = treasure,
                        moveLabel = if (mirrorReleaseAllowed && roll.die1 == 1) "Mirror Launch" else null
                    )
                }
                continue
            }

            for ((choiceIdx, steps) in stepChoices.withIndex()) {
                val label = if (stepChoices.size > 1) {
                    if (choiceIdx == 0) "Roll ($steps)" else "Echo ($steps)"
                } else null

                if (isReversed && token.isOnMainTrack(spec) && token.progress > 0) {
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
                        isReverse = true,
                        moveLabel = label ?: "Reverse ($steps)"
                    )
                } else {
                    val passiveBonus = (steps - roll.total).coerceAtLeast(0)
                    val rawTarget = token.progress + steps
                    val allowSuddenDeathFinish = state.mode == GameMode.LUDO_RUSH &&
                        state.specialState.suddenDeathActive &&
                        token.progress + 1 <= spec.finishStep
                    val bonusCausedOvershoot = passiveBonus > 0 &&
                        (token.progress + roll.total) <= spec.finishStep &&
                        rawTarget > spec.finishStep
                    if (state.rulesConfig.exactRollToFinish &&
                        rawTarget > spec.finishStep &&
                        !allowSuddenDeathFinish &&
                        !bonusCausedOvershoot
                    ) {
                        continue
                    }
                    var finalProgress = rawTarget.coerceAtMost(spec.finishStep)
                    var boosted = false
                    if (finalProgress in 0..spec.maxTrackSteps) {
                        val landedIdx = TokenState(token.id, token.owner, finalProgress).globalTrackIndex(spec)
                        val speedBoostHit = (state.mode == GameMode.SPEED && state.rulesConfig.speedBonusMovement && landedIdx != null && landedIdx in spec.boostTrackIndices) ||
                            (state.mode == GameMode.LUDO_RUSH && landedIdx != null && landedIdx in spec.boostTrackIndices)
                        val chaosBoostHit = (state.mode == GameMode.CHAOS || state.mode == GameMode.ABSOLUTE_MADNESS) &&
                            landedIdx != null &&
                            state.transformedTiles.any { it.trackIndex == landedIdx && it.type == BoardTransformType.HYPER_BOOST }

                        if (speedBoostHit && finalProgress + 2 <= spec.finishStep) {
                            finalProgress += 2
                            boosted = true
                        } else if (chaosBoostHit && finalProgress + 3 <= spec.finishStep) {
                            finalProgress += 3
                            boosted = true
                        }

                        // Glitch Void check: avoid landing directly on void if other moves exist; otherwise phase +1 safely
                        if (landedIdx != null && landedIdx in voidIndices) {
                            val phaseProg = (finalProgress + 1).coerceAtMost(spec.finishStep)
                            val destIdx = TokenState(token.id, token.owner, phaseProg).globalTrackIndex(spec)
                            val cap = destIdx != null && willCaptureAt(state, current, destIdx, rules)
                            voidBlockedMoves += LegalMove(
                                tokenOwner = token.owner,
                                tokenId = token.id,
                                stepsToMove = phaseProg - token.progress,
                                fromProgress = token.progress,
                                toProgress = phaseProg,
                                willCapture = cap,
                                willFinish = phaseProg == spec.finishStep,
                                isSpeedBoost = true,
                                moveLabel = "Void Phase"
                            )
                            warning = "Glitch Warning: Void sector destabilized tile #$landedIdx!"
                            continue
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
                        isSpeedBoost = boosted,
                        moveLabel = label
                    )
                }
            }
        }

        // Guarantee route never softlocks: if all normal moves were blocked by a Void tile, unlock the Void Phase moves!
        val finalMoves = if (moves.isEmpty() && voidBlockedMoves.isNotEmpty()) {
            warning = "Void Phase activated so your token bypasses the corrupted gap!"
            voidBlockedMoves
        } else moves

        return MoveValidationResult(finalMoves, warning)
    }

    private fun willCaptureAt(
        state: GameState,
        attacker: PlayerState,
        trackIndex: Int,
        rules: ModeRules
    ): Boolean {
        val spec = state.boardSpec
        val opponentsOnTile = state.tokens.filter { t ->
            val ownerState = state.playerFor(t.owner)
            ownerState.isMatchActive &&
                t.globalTrackIndex(spec) == trackIndex &&
                !rules.isTeammate(attacker, ownerState)
        }
        if (opponentsOnTile.isEmpty()) return false
        return opponentsOnTile.any { opp ->
            if (SpecialModeEngine.hasStoneGuard(state, opp.owner, opp.id)) return@any false
            val defender = state.playerFor(opp.owner)
            rules.canCapture(attacker, defender, trackIndex, state)
        }
    }
}

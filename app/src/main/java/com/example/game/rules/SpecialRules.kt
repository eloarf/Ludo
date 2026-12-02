package com.example.game.rules

import com.example.game.engine.GameState
import com.example.game.model.BoardSpec
import com.example.game.model.DreamRuleType
import com.example.game.model.RulesConfig
import com.example.game.model.SpecialTileKind

class GlitchWorldRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun isSafeSquare(trackIndex: Int, state: GameState): Boolean {
        val corrupted = state.specialState.specialTiles.any {
            it.trackIndex == trackIndex &&
                (it.kind == SpecialTileKind.GLITCH_VOID || it.kind == SpecialTileKind.GLITCH_UNSTABLE)
        }
        if (corrupted) return false
        return super.isSafeSquare(trackIndex, state)
    }
}

class ElementalWarRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false
}

class CosmicChaosRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false
}

class KingOfTheBoardRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun isSafeSquare(trackIndex: Int, state: GameState): Boolean {
        // Control zones are ALWAYS contestable, never safe!
        if (state.specialState.controlZones.any { it.trackIndex == trackIndex }) {
            return false
        }
        return super.isSafeSquare(trackIndex, state)
    }

    override fun checkVictory(state: GameState): WinResult? {
        val spec = state.boardSpec
        val target = state.specialState.targetTerritoryScore
        val leader = state.activePlayers()
            .map { it to state.specialState.scoreFor(it.seat) }
            .filter { it.second >= target }
            .maxByOrNull { it.second }
        if (leader != null) {
            return WinResult(
                seat = leader.first.seat,
                winnerTeamId = null,
                reason = "${leader.first.name} claimed ${leader.second} Territory Points to rule the Board!"
            )
        }

        // Anti-softlock fallback: if all active players somehow finished every token without reaching target
        val active = state.activePlayers()
        val everyoneFinished = active.isNotEmpty() && active.all { p ->
            state.tokensFor(p.seat).count { it.isFinished(spec) } >= spec.tokensPerPlayer
        }
        if (everyoneFinished) {
            val top = active.maxByOrNull { state.specialState.scoreFor(it.seat) } ?: return null
            val pts = state.specialState.scoreFor(top.seat)
            return WinResult(
                seat = top.seat,
                winnerTeamId = null,
                reason = "${top.name} won Territory Tiebreak with $pts pts!"
            )
        }
        return null
    }
}

class AbsoluteMadnessRules : ChaosRules()

class HauntedLudoRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun isSafeSquare(trackIndex: Int, state: GameState): Boolean {
        val isHoly = state.specialState.specialTiles.any {
            it.trackIndex == trackIndex && it.kind == SpecialTileKind.HOLY_GROUND
        }
        if (isHoly) return true
        return super.isSafeSquare(trackIndex, state)
    }
}

class LudoRushRules : ClassicRules() {
    override val boardSpec: BoardSpec = BoardSpec.LUDO_RUSH

    override fun canReleaseFromBase(rollTotal: Int, die1: Int, die2: Int?, config: RulesConfig): Boolean {
        return die1 == 6 || die1 == 1 || die2 == 6 || die2 == 1
    }

    override fun supportsUndo(config: RulesConfig): Boolean = false
}

class DreamLogicRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false

    override fun isSafeSquare(trackIndex: Int, state: GameState): Boolean {
        val spec = state.boardSpec
        val lucid = state.specialState.lucidFor(state.currentPlayer.seat)?.lucidActiveThisTurn == true
        if (!lucid && state.specialState.activeDreamRule == DreamRuleType.DREAM_SHIFT) {
            val isPrism = state.specialState.specialTiles.any {
                it.trackIndex == trackIndex && it.kind == SpecialTileKind.DREAM_NODE
            }
            if (isPrism) return true
            if (trackIndex in spec.safeTrackIndices) return false
        }
        return super.isSafeSquare(trackIndex, state)
    }
}

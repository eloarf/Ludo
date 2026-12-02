package com.example.game.special

import com.example.game.engine.EngineEffect
import com.example.game.engine.GameState
import com.example.game.events.EventManager
import com.example.game.model.BoardSpec
import com.example.game.model.ControlZoneState
import com.example.game.model.DreamRuleType
import com.example.game.model.ElementType
import com.example.game.model.GameMode
import com.example.game.model.PlayerState
import com.example.game.model.RulesConfig
import com.example.game.model.SeatColor
import com.example.game.model.SeatElementState
import com.example.game.model.SeatLucidState
import com.example.game.model.SeatRushStats
import com.example.game.model.SeatTerritoryScore
import com.example.game.model.SpecialModeState
import com.example.game.model.SpecialTile
import com.example.game.model.SpecialTileKind
import com.example.game.model.TokenState
import com.example.game.rules.RulesFactory
import kotlin.random.Random

object SpecialModeEngine {

    private val crownCycle52 = listOf(10, 23, 36, 49)

    private fun scaleIndex(idx52: Int, spec: BoardSpec): Int {
        if (spec.trackLength == 52) return idx52
        return kotlin.math.round((idx52.toFloat() / 52f) * spec.trackLength)
            .toInt()
            .coerceIn(0, spec.trackLength - 1)
    }

    private fun scaledCycle(spec: BoardSpec): List<Int> {
        if (spec.trackLength == 52) return crownCycle52
        val raw = crownCycle52.map { scaleIndex(it, spec) }
        val seen = LinkedHashSet<Int>()
        for (item in raw) {
            var candidate = item
            while (candidate in seen) candidate = (candidate + 1) % spec.trackLength
            seen += candidate
        }
        return seen.toList()
    }

    fun createInitialSpecialState(
        mode: GameMode,
        players: List<PlayerState>,
        config: RulesConfig,
        spec: BoardSpec = BoardSpec.STANDARD
    ): SpecialModeState = when (mode) {
        GameMode.GLITCH_WORLD -> {
            val p1 = scaleIndex(15, spec)
            val p2 = scaleIndex(41, spec)
            SpecialModeState(
                specialTiles = listOf(
                    SpecialTile(p1, SpecialTileKind.GLITCH_PORTAL, turnsRemaining = 999, linkedTrackIndex = p2),
                    SpecialTile(p2, SpecialTileKind.GLITCH_PORTAL, turnsRemaining = 999, linkedTrackIndex = p1),
                    SpecialTile(scaleIndex(9, spec), SpecialTileKind.GLITCH_UNSTABLE, turnsRemaining = 3),
                    SpecialTile(scaleIndex(35, spec), SpecialTileKind.GLITCH_UNSTABLE, turnsRemaining = 3),
                    SpecialTile(scaleIndex(22, spec), SpecialTileKind.GLITCH_VOID, turnsRemaining = 3)
                ),
                activeModeBanner = "GLITCH WORLD: Avoid Void gaps & ride Anomaly Gates!"
            )
        }
        GameMode.ELEMENTAL_WAR -> {
            val elements = players.mapIndexed { idx, p ->
                val el = config.seatElements.getOrNull(p.seat.seatNumber)
                    ?: config.seatElements.getOrNull(idx)
                    ?: ElementType.defaultForSeat(p.seat)
                SeatElementState(seat = p.seat, element = el, charges = 1, maxCharges = 2)
            }
            SpecialModeState(
                elementStates = elements,
                activeModeBanner = "ELEMENTAL WAR: Fire > Earth > Lightning > Water > Fire"
            )
        }
        GameMode.COSMIC_CHAOS -> {
            val a1 = scaleIndex(6, spec)
            val a2 = scaleIndex(32, spec)
            val b1 = scaleIndex(19, spec)
            val b2 = scaleIndex(45, spec)
            SpecialModeState(
                specialTiles = listOf(
                    SpecialTile(a1, SpecialTileKind.WORMHOLE_ALPHA, turnsRemaining = 999, linkedTrackIndex = a2),
                    SpecialTile(a2, SpecialTileKind.WORMHOLE_ALPHA, turnsRemaining = 999, linkedTrackIndex = a1),
                    SpecialTile(b1, SpecialTileKind.WORMHOLE_BETA, turnsRemaining = 999, linkedTrackIndex = b2),
                    SpecialTile(b2, SpecialTileKind.WORMHOLE_BETA, turnsRemaining = 999, linkedTrackIndex = b1),
                    SpecialTile(scaleIndex(24, spec), SpecialTileKind.GRAVITY_WELL, turnsRemaining = 3)
                ),
                activeModeBanner = "COSMIC CHAOS: Twin Wormholes & Gravity Well online!"
            )
        }
        GameMode.KING_OF_THE_BOARD -> SpecialModeState(
            controlZones = listOf(
                ControlZoneState(scaleIndex(4, spec), "North Gate", isCrown = false, pointsPerTurn = 1),
                ControlZoneState(scaleIndex(17, spec), "East Bastion", isCrown = false, pointsPerTurn = 1),
                ControlZoneState(scaleIndex(30, spec), "South Spire", isCrown = false, pointsPerTurn = 1),
                ControlZoneState(scaleIndex(43, spec), "West Citadel", isCrown = false, pointsPerTurn = 1),
                ControlZoneState(scaleIndex(10, spec), "Crown Orbit", isCrown = true, pointsPerTurn = 2)
            ),
            territoryScores = players.map { SeatTerritoryScore(it.seat, 0) },
            targetTerritoryScore = config.territoryTargetScore.coerceIn(15, 50),
            activeModeBanner = "KING OF THE BOARD: Claim Zones (+1/turn) & Crown (+2/turn) to ${config.territoryTargetScore} pts!"
        )
        GameMode.ABSOLUTE_MADNESS -> SpecialModeState(
            activeModeBanner = "ABSOLUTE MADNESS: Maximum bounded arcade chaos!"
        )
        GameMode.HAUNTED_LUDO -> {
            val s1 = scaleIndex(11, spec)
            val s2 = scaleIndex(37, spec)
            SpecialModeState(
                specialTiles = listOf(
                    SpecialTile(s1, SpecialTileKind.SPIRIT_GATE, turnsRemaining = 999, linkedTrackIndex = s2),
                    SpecialTile(s2, SpecialTileKind.SPIRIT_GATE, turnsRemaining = 999, linkedTrackIndex = s1),
                    SpecialTile(scaleIndex(16, spec), SpecialTileKind.HAUNTED_GHOST, turnsRemaining = 3),
                    SpecialTile(scaleIndex(42, spec), SpecialTileKind.HAUNTED_GHOST, turnsRemaining = 3),
                    SpecialTile(scaleIndex(25, spec), SpecialTileKind.HOLY_GROUND, turnsRemaining = 4)
                ),
                hauntedWardCooldowns = players.map { SeatRushStats(it.seat, streak = 0, timeouts = 0) },
                activeModeBanner = "HAUNTED LUDO: Use Holy Ground & Spirit Ward against Ghosts!"
            )
        }
        GameMode.LUDO_RUSH -> {
            val rushIndices = if (spec.boostTrackIndices.isNotEmpty()) {
                spec.boostTrackIndices.toList()
            } else {
                listOf(5, 18, 31, 44).map { scaleIndex(it, spec) }.distinct()
            }
            SpecialModeState(
                specialTiles = rushIndices.map { SpecialTile(it, SpecialTileKind.RUSH_ZONE, turnsRemaining = 999) },
                rushStats = players.map { SeatRushStats(it.seat, streak = 0, timeouts = 0) },
                activeModeBanner = "LUDO RUSH: ${config.rushTurnSeconds}s turn clock — build Streaks & hit Rush +2!"
            )
        }
        GameMode.DREAM_LOGIC -> SpecialModeState(
            specialTiles = listOf(
                SpecialTile(scaleIndex(4, spec), SpecialTileKind.DREAM_NODE, turnsRemaining = 999),
                SpecialTile(scaleIndex(17, spec), SpecialTileKind.DREAM_NODE, turnsRemaining = 999),
                SpecialTile(scaleIndex(30, spec), SpecialTileKind.DREAM_NODE, turnsRemaining = 999),
                SpecialTile(scaleIndex(43, spec), SpecialTileKind.DREAM_NODE, turnsRemaining = 999)
            ),
            activeDreamRule = DreamRuleType.MIRROR_WORLD,
            dreamCyclesRemaining = 3,
            lucidStates = players.map { SeatLucidState(it.seat, charges = 1) },
            activeModeBanner = "DREAM LOGIC: ${DreamRuleType.MIRROR_WORLD.shortRule}"
        )
        else -> SpecialModeState()
    }

    fun hasStoneGuard(state: GameState, owner: SeatColor, tokenId: Int): Boolean {
        if (state.mode != GameMode.ELEMENTAL_WAR) return false
        val el = state.specialState.elementFor(owner) ?: return false
        return el.stoneGuardTurns > 0 && el.stoneGuardTokenId == tokenId
    }

    fun hasFlameStrikePierce(state: GameState, attacker: SeatColor): Boolean {
        if (state.mode != GameMode.ELEMENTAL_WAR) return false
        return state.specialState.elementFor(attacker)?.flameStrikeActive == true
    }

    fun resolveAfterMove(
        state: GameState,
        movingSeat: SeatColor,
        movedTokenId: Int,
        capturedDefenders: List<SeatColor>,
        enteredHome: Boolean,
        random: Random
    ): Pair<GameState, List<EngineEffect>> {
        val spec = state.boardSpec
        var nextTokens = state.tokens
        var nextPlayers = state.players
        var nextSpecial = state.specialState
        val effects = mutableListOf<EngineEffect>()

        val movedTok = nextTokens.firstOrNull { it.owner == movingSeat && it.id == movedTokenId }
            ?: return state to effects
        val landedIdx = movedTok.globalTrackIndex(spec)

        when (state.mode) {
            GameMode.GLITCH_WORLD -> {
                if (landedIdx != null && movedTok.isOnMainTrack(spec)) {
                    val tile = nextSpecial.specialTiles.firstOrNull { it.trackIndex == landedIdx }
                    when (tile?.kind) {
                        SpecialTileKind.GLITCH_PORTAL -> {
                            val linked = tile.linkedTrackIndex
                            if (linked != null) {
                                val newProg = EventManager.progressForTrackIndex(movingSeat, linked, spec)
                                if (newProg in 0..spec.maxTrackSteps) {
                                    nextTokens = nextTokens.map { t ->
                                        if (t.owner == movingSeat && t.id == movedTokenId) t.copy(progress = newProg) else t
                                    }
                                    effects += EngineEffect.SpecialMechanicTriggered(
                                        "Anomaly Warp!",
                                        "${movedTok.owner.defaultName} #${movedTokenId + 1} glitched to tile #$linked!"
                                    )
                                }
                            }
                        }
                        SpecialTileKind.GLITCH_UNSTABLE -> {
                            val shift = if (movedTok.progress + 2 <= spec.maxTrackSteps) 2 else -2
                            val newProg = (movedTok.progress + shift).coerceIn(0, spec.maxTrackSteps)
                            nextTokens = nextTokens.map { t ->
                                if (t.owner == movingSeat && t.id == movedTokenId) t.copy(progress = newProg) else t
                            }
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Unstable Phase Shift!",
                                "Corrupted tile shifted token #${movedTokenId + 1} by ${if (shift > 0) "+$shift" else "$shift"}!"
                            )
                        }
                        else -> Unit
                    }
                }
            }

            GameMode.ELEMENTAL_WAR -> {
                val attackerEl = nextSpecial.elementFor(movingSeat)
                if (attackerEl != null) {
                    var gainedCharges = 0
                    if (enteredHome) gainedCharges += 1
                    for (defSeat in capturedDefenders) {
                        val defEl = nextSpecial.elementFor(defSeat)?.element
                        if (defEl != null && attackerEl.element.counters(defEl)) {
                            gainedCharges += 1
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Elemental Counter!",
                                "${attackerEl.element.title} counters ${defEl.title}: +1 skill charge!"
                            )
                        }
                    }
                    if (gainedCharges > 0) {
                        nextSpecial = nextSpecial.copy(
                            elementStates = nextSpecial.elementStates.map { es ->
                                if (es.seat == movingSeat) {
                                    es.copy(charges = (es.charges + gainedCharges).coerceAtMost(es.maxCharges))
                                } else es
                            }
                        )
                    }
                }
            }

            GameMode.COSMIC_CHAOS -> {
                if (landedIdx != null && movedTok.isOnMainTrack(spec)) {
                    val wormhole = nextSpecial.specialTiles.firstOrNull {
                        it.trackIndex == landedIdx &&
                            (it.kind == SpecialTileKind.WORMHOLE_ALPHA || it.kind == SpecialTileKind.WORMHOLE_BETA)
                    }
                    val targetIdx = wormhole?.linkedTrackIndex
                    if (wormhole != null && targetIdx != null) {
                        val newProg = EventManager.progressForTrackIndex(movingSeat, targetIdx, spec)
                        if (newProg in 0..spec.maxTrackSteps) {
                            nextTokens = nextTokens.map { t ->
                                if (t.owner == movingSeat && t.id == movedTokenId) t.copy(progress = newProg) else t
                            }
                            effects += EngineEffect.SpecialMechanicTriggered(
                                wormhole.kind.title,
                                "${movedTok.owner.defaultName} #${movedTokenId + 1} warped to tile #$targetIdx!"
                            )
                        }
                    }
                }
            }

            GameMode.KING_OF_THE_BOARD -> {
                var scores = nextSpecial.territoryScores.toMutableList()
                val updatedZones = nextSpecial.controlZones.map { zone ->
                    val occupants = nextTokens.filter { t ->
                        !state.playerFor(t.owner).isEliminated &&
                            t.isOnMainTrack(spec) &&
                            t.globalTrackIndex(spec) == zone.trackIndex
                    }
                    val newOwner = occupants.firstOrNull { it.owner == movingSeat }?.owner
                        ?: occupants.firstOrNull()?.owner
                    if (zone.isCrown && newOwner == movingSeat && zone.ownerSeat != movingSeat) {
                        scores = scores.map { s ->
                            if (s.seat == movingSeat) s.copy(score = s.score + 3) else s
                        }.toMutableList()
                        effects += EngineEffect.SpecialMechanicTriggered(
                            "Crown Claimed!",
                            "${state.playerFor(movingSeat).name} seized the Crown (+3 Territory Pts)!"
                        )
                    } else if (!zone.isCrown && newOwner == movingSeat && zone.ownerSeat != movingSeat) {
                        effects += EngineEffect.SpecialMechanicTriggered(
                            "Zone Captured!",
                            "${state.playerFor(movingSeat).name} took ${zone.name}!"
                        )
                    }
                    zone.copy(ownerSeat = newOwner)
                }
                if (enteredHome) {
                    scores = scores.map { s ->
                        if (s.seat == movingSeat) s.copy(score = s.score + 4) else s
                    }.toMutableList()
                    effects += EngineEffect.SpecialMechanicTriggered(
                        "Royal Ascent!",
                        "${state.playerFor(movingSeat).name} finished a token (+4 Territory Pts)!"
                    )
                }
                nextSpecial = nextSpecial.copy(controlZones = updatedZones, territoryScores = scores)
            }

            GameMode.HAUNTED_LUDO -> {
                if (landedIdx != null && movedTok.isOnMainTrack(spec)) {
                    val gate = nextSpecial.specialTiles.firstOrNull {
                        it.trackIndex == landedIdx && it.kind == SpecialTileKind.SPIRIT_GATE
                    }
                    val linked = gate?.linkedTrackIndex
                    if (gate != null && linked != null) {
                        val newProg = EventManager.progressForTrackIndex(movingSeat, linked, spec)
                        if (newProg in 0..spec.maxTrackSteps && newProg > movedTok.progress) {
                            nextTokens = nextTokens.map { t ->
                                if (t.owner == movingSeat && t.id == movedTokenId) t.copy(progress = newProg) else t
                            }
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Spirit Gate",
                                "Token #${movedTokenId + 1} crossed the Spirit Gate to tile #$linked!"
                            )
                        }
                    }

                    val isHoly = nextSpecial.specialTiles.any {
                        it.trackIndex == landedIdx && it.kind == SpecialTileKind.HOLY_GROUND
                    }
                    if (isHoly) {
                        nextPlayers = nextPlayers.map { p ->
                            if (p.seat == movingSeat) p.copy(slowCurseTurns = 0, reverseNextTurn = false) else p
                        }
                        effects += EngineEffect.SpecialMechanicTriggered(
                            "Holy Ground",
                            "${state.playerFor(movingSeat).name}'s curses were cleansed!"
                        )
                    } else {
                        val ghost = nextSpecial.specialTiles.firstOrNull {
                            it.trackIndex == landedIdx && it.kind == SpecialTileKind.HAUNTED_GHOST
                        }
                        if (ghost != null) {
                            if (movedTok.hasShield) {
                                val nextHits = (movedTok.shieldHitsRemaining - 1).coerceAtLeast(0)
                                nextTokens = nextTokens.map { t ->
                                    if (t.owner == movingSeat && t.id == movedTokenId) t.copy(shieldHitsRemaining = nextHits) else t
                                }
                                effects += EngineEffect.ShieldBlockedCapture(movingSeat, movedTokenId, nextHits)
                            } else {
                                val pushedProg = (movedTok.progress - 2).coerceAtLeast(0)
                                nextTokens = nextTokens.map { t ->
                                    if (t.owner == movingSeat && t.id == movedTokenId) t.copy(progress = pushedProg) else t
                                }
                                nextPlayers = nextPlayers.map { p ->
                                    if (p.seat == movingSeat) p.copy(slowCurseTurns = 2) else p
                                }
                                effects += EngineEffect.SpecialMechanicTriggered(
                                    "Ghost Haunt!",
                                    "Token #${movedTokenId + 1} pushed back 2 tiles & cursed (-1 roll)!",
                                    isHazard = true
                                )
                            }
                        }
                    }
                }
            }

            else -> Unit
        }

        val updated = state.copy(
            players = nextPlayers,
            tokens = nextTokens,
            specialState = nextSpecial
        )
        return updated to effects
    }

    fun onTurnCompleted(
        state: GameState,
        endingSeat: SeatColor,
        extraRoll: Boolean,
        random: Random
    ): Pair<GameState, List<EngineEffect>> {
        if (extraRoll) return state to emptyList()
        val spec = state.boardSpec
        var nextPlayers = state.players
        var nextTokens = state.tokens
        var nextSpecial = state.specialState
        val effects = mutableListOf<EngineEffect>()

        // Tick down temporary special tiles (< 900)
        val agedTiles = nextSpecial.specialTiles.map { t ->
            if (t.turnsRemaining >= 900) t else t.copy(turnsRemaining = t.turnsRemaining - 1)
        }.filter { it.turnsRemaining > 0 }
        nextSpecial = nextSpecial.copy(specialTiles = agedTiles)

        when (state.mode) {
            GameMode.KING_OF_THE_BOARD -> {
                var scores = nextSpecial.territoryScores.toMutableList()
                // Refresh zone ownership and award passive points for held zones
                val refreshedZones = nextSpecial.controlZones.map { zone ->
                    val occ = nextTokens.firstOrNull { t ->
                        !state.playerFor(t.owner).isEliminated &&
                            t.isOnMainTrack(spec) &&
                            t.globalTrackIndex(spec) == zone.trackIndex
                    }
                    zone.copy(ownerSeat = occ?.owner)
                }
                for (zone in refreshedZones) {
                    val owner = zone.ownerSeat ?: continue
                    scores = scores.map { s ->
                        if (s.seat == owner) s.copy(score = s.score + zone.pointsPerTurn) else s
                    }.toMutableList()
                }
                val rotCount = nextSpecial.crownRotationCounter + 1
                var finalZones = refreshedZones
                if (rotCount % 4 == 0) {
                    val cycle = scaledCycle(spec)
                    val currentCrownIdx = refreshedZones.firstOrNull { it.isCrown }?.trackIndex ?: cycle.first()
                    val pos = cycle.indexOf(currentCrownIdx).let { if (it < 0) 0 else it }
                    val nextCrownIdx = cycle[(pos + 1) % cycle.size]
                    finalZones = refreshedZones.map { z ->
                        if (z.isCrown) z.copy(trackIndex = nextCrownIdx, ownerSeat = null) else z
                    }
                    effects += EngineEffect.SpecialMechanicTriggered(
                        "Crown Shifted!",
                        "The Royal Crown orbited to tile #$nextCrownIdx!"
                    )
                }
                nextSpecial = nextSpecial.copy(
                    controlZones = finalZones,
                    territoryScores = scores,
                    crownRotationCounter = rotCount
                )
            }

            GameMode.ELEMENTAL_WAR -> {
                val updatedEls = nextSpecial.elementStates.map { es ->
                    var next = es
                    if (es.seat == endingSeat) {
                        val nextCooldown = (es.cooldownTurns - 1).coerceAtLeast(0)
                        val nextGuardTurns = (es.stoneGuardTurns - 1).coerceAtLeast(0)
                        val nextCharges = if (state.turnNumber % 3 == 0) {
                            (es.charges + 1).coerceAtMost(es.maxCharges)
                        } else es.charges
                        next = es.copy(
                            cooldownTurns = nextCooldown,
                            stoneGuardTurns = nextGuardTurns,
                            stoneGuardTokenId = if (nextGuardTurns == 0) null else es.stoneGuardTokenId,
                            flameStrikeActive = false,
                            flowStepBonus = 0,
                            charges = nextCharges
                        )
                    }
                    next
                }
                nextSpecial = nextSpecial.copy(elementStates = updatedEls)
            }

            GameMode.GLITCH_WORLD -> {
                if (state.turnNumber % 2 == 0) {
                    val occupied = nextTokens.mapNotNull { it.globalTrackIndex(spec) }.toSet()
                    val starts = state.players.map { spec.startIndexFor(it.seat) }.toSet()
                    val existingIdx = nextSpecial.specialTiles.map { it.trackIndex }.toSet()
                    val candidates = (0 until spec.trackLength).filter { idx ->
                        idx !in occupied && idx !in starts && idx !in existingIdx && idx !in spec.safeTrackIndices
                    }.shuffled(random)

                    val rollEvent = random.nextInt(100)
                    if (rollEvent < 30) {
                        // Scramble 2 eligible unshielded tokens on non-safe track tiles
                        val rules = RulesFactory.forMode(state.mode)
                        val eligible = nextTokens.filter { t ->
                            t.isOnMainTrack(spec) &&
                                !t.hasShield &&
                                t.globalTrackIndex(spec)?.let { !rules.isSafeSquare(it, state) } == true
                        }
                        if (eligible.size >= 2) {
                            val pair = EventManager.findLegalSwapPair(eligible, eligible.reversed(), state)
                            if (pair != null && pair.first.owner != pair.second.owner) {
                                val idx1 = pair.first.globalTrackIndex(spec)!!
                                val idx2 = pair.second.globalTrackIndex(spec)!!
                                val p1 = EventManager.progressForTrackIndex(pair.first.owner, idx2, spec)
                                val p2 = EventManager.progressForTrackIndex(pair.second.owner, idx1, spec)
                                nextTokens = nextTokens.map { t ->
                                    when {
                                        t.owner == pair.first.owner && t.id == pair.first.id -> t.copy(progress = p1)
                                        t.owner == pair.second.owner && t.id == pair.second.id -> t.copy(progress = p2)
                                        else -> t
                                    }
                                }
                                effects += EngineEffect.SpecialMechanicTriggered(
                                    "Matrix Scramble!",
                                    "${pair.first.owner.defaultName} #${pair.first.id + 1} & ${pair.second.owner.defaultName} #${pair.second.id + 1} swapped sectors!",
                                    isHazard = true
                                )
                            }
                        }
                    } else if (candidates.size >= 2) {
                        val voidCount = nextSpecial.specialTiles.count { it.kind == SpecialTileKind.GLITCH_VOID }
                        val spawned = mutableListOf<SpecialTile>()
                        // Guarantee voids stay well-spaced so routes are always open
                        if (voidCount < 3) {
                            val voidTile = candidates.firstOrNull { idx ->
                                nextSpecial.specialTiles.none {
                                    it.kind == SpecialTileKind.GLITCH_VOID &&
                                        kotlin.math.abs(it.trackIndex - idx) <= 3
                                }
                            }
                            if (voidTile != null) {
                                spawned += SpecialTile(voidTile, SpecialTileKind.GLITCH_VOID, turnsRemaining = 3)
                            }
                        }
                        val unstableTile = candidates.lastOrNull { it != spawned.firstOrNull()?.trackIndex }
                        if (unstableTile != null) {
                            spawned += SpecialTile(unstableTile, SpecialTileKind.GLITCH_UNSTABLE, turnsRemaining = 3)
                        }
                        if (spawned.isNotEmpty()) {
                            nextSpecial = nextSpecial.copy(
                                specialTiles = nextSpecial.specialTiles + spawned,
                                activeModeBanner = "GLITCH SHIFT: ${spawned.size} sector anomalies active!"
                            )
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Glitch Pulse!",
                                "${spawned.size} tiles corrupted on the grid for 3 turns!",
                                isHazard = true
                            )
                        }
                    }
                }
            }

            GameMode.COSMIC_CHAOS -> {
                var solar = (nextSpecial.cosmicSolarSurgeTurns - 1).coerceAtLeast(0)
                var rift = (nextSpecial.cosmicTimeRiftTurns - 1).coerceAtLeast(0)
                var tiles = nextSpecial.specialTiles

                if (state.turnNumber % 3 == 0) {
                    when (random.nextInt(3)) {
                        0 -> {
                            // Gravity Pull toward active Gravity Well (pulls tokens within 1..3 tiles inward)
                            val well = tiles.firstOrNull { it.kind == SpecialTileKind.GRAVITY_WELL }
                            if (well != null) {
                                var pulled = 0
                                nextTokens = nextTokens.map { t ->
                                    val idx = t.globalTrackIndex(spec)
                                    if (idx != null && !t.hasShield && t.isOnMainTrack(spec)) {
                                        val ahead = (well.trackIndex - idx + spec.trackLength) % spec.trackLength
                                        val behind = (idx - well.trackIndex + spec.trackLength) % spec.trackLength
                                        when {
                                            ahead in 1..3 && t.progress + 1 <= spec.maxTrackSteps -> {
                                                pulled++
                                                t.copy(progress = t.progress + 1)
                                            }
                                            behind in 1..3 && t.progress - 1 >= 0 -> {
                                                pulled++
                                                t.copy(progress = t.progress - 1)
                                            }
                                            else -> t
                                        }
                                    } else t
                                }
                                if (pulled > 0) {
                                    effects += EngineEffect.SpecialMechanicTriggered(
                                        "Gravity Pull!",
                                        "$pulled nearby token(s) pulled toward Gravity Well #${well.trackIndex}!"
                                    )
                                }
                            } else {
                                val newWellIdx = ((0 until spec.trackLength) - spec.safeTrackIndices).random(random)
                                tiles = tiles + SpecialTile(newWellIdx, SpecialTileKind.GRAVITY_WELL, turnsRemaining = 3)
                            }
                        }
                        1 -> {
                            solar = 2
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Solar Surge!",
                                "All dice gain +2 cosmic thrust for 2 turns!"
                            )
                        }
                        else -> {
                            rift = 2
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Time Rift!",
                                "Track gravity reverses direction for 2 turns!",
                                isHazard = true
                            )
                        }
                    }
                }
                val banner = when {
                    rift > 0 -> "TIME RIFT ($rift turns): Track direction reversed!"
                    solar > 0 -> "SOLAR SURGE ($solar turns): +2 steps on every roll!"
                    else -> "COSMIC CHAOS: Wormholes & Gravity Wells active"
                }
                nextSpecial = nextSpecial.copy(
                    specialTiles = tiles,
                    cosmicSolarSurgeTurns = solar,
                    cosmicTimeRiftTurns = rift,
                    activeModeBanner = banner
                )
            }

            GameMode.HAUNTED_LUDO -> {
                val updatedWards = nextSpecial.hauntedWardCooldowns.map { w ->
                    if (w.seat == endingSeat) w.copy(streak = (w.streak - 1).coerceAtLeast(0)) else w
                }
                var tiles = nextSpecial.specialTiles
                if (state.turnNumber % 4 == 0) {
                    val occupied = nextTokens.mapNotNull { it.globalTrackIndex(spec) }.toSet()
                    val taken = tiles.map { it.trackIndex }.toSet() + spec.safeTrackIndices + occupied
                    val open = (0 until spec.trackLength).filter { it !in taken }.shuffled(random)
                    if (random.nextInt(100) < 35) {
                        val rivals = state.activePlayers().filter { it.seat != endingSeat }
                        val victim = rivals.randomOrNull(random)
                        if (victim != null) {
                            nextPlayers = nextPlayers.map { p ->
                                if (p.seat == victim.seat) p.copy(reverseNextTurn = true) else p
                            }
                            effects += EngineEffect.SpecialMechanicTriggered(
                                "Spectral Possession!",
                                "${victim.name} is possessed and moves backward next turn!",
                                isHazard = true
                            )
                        }
                    } else if (open.size >= 2) {
                        val ghostCount = tiles.count { it.kind == SpecialTileKind.HAUNTED_GHOST }
                        if (ghostCount < 3) {
                            tiles = tiles + SpecialTile(open[0], SpecialTileKind.HAUNTED_GHOST, turnsRemaining = 3)
                        }
                        tiles = tiles + SpecialTile(open[1], SpecialTileKind.HOLY_GROUND, turnsRemaining = 3)
                        effects += EngineEffect.SpecialMechanicTriggered(
                            "Midnight Shift",
                            "A Ghost & Holy Ground materialized on the haunted path!"
                        )
                    }
                }
                nextSpecial = nextSpecial.copy(specialTiles = tiles, hauntedWardCooldowns = updatedWards)
            }

            GameMode.LUDO_RUSH -> {
                val sudden = nextSpecial.suddenDeathActive ||
                    (state.rulesConfig.rushSuddenDeathEnabled && state.turnNumber >= 20)
                if (sudden && !nextSpecial.suddenDeathActive) {
                    effects += EngineEffect.SpecialMechanicTriggered(
                        "SUDDEN DEATH!",
                        "All players gain +1 Turbo Step on every roll!",
                        isHazard = true
                    )
                }
                nextSpecial = nextSpecial.copy(
                    suddenDeathActive = sudden,
                    activeModeBanner = if (sudden) "SUDDEN DEATH: +1 Turbo Step on every roll!" else "LUDO RUSH: Keep the streak alive!"
                )
            }

            GameMode.DREAM_LOGIC -> {
                val updatedLucid = nextSpecial.lucidStates.map { l ->
                    if (l.seat == endingSeat) {
                        val cd = (l.cooldownTurns - 1).coerceAtLeast(0)
                        val recharged = if (state.turnNumber % 4 == 0 && l.charges == 0) 1 else l.charges
                        l.copy(lucidActiveThisTurn = false, cooldownTurns = cd, charges = recharged)
                    } else l
                }
                var cycles = nextSpecial.dreamCyclesRemaining - 1
                var activeRule = nextSpecial.activeDreamRule
                if (cycles <= 0) {
                    val rulesOrder = listOf(
                        DreamRuleType.MIRROR_WORLD,
                        DreamRuleType.REVERSE_DREAM,
                        DreamRuleType.DOUBLE_VISION,
                        DreamRuleType.DREAM_SHIFT,
                        DreamRuleType.AWAKENED
                    )
                    val nextIdx = (rulesOrder.indexOf(activeRule) + 1) % rulesOrder.size
                    activeRule = rulesOrder[nextIdx]
                    cycles = 3
                    effects += EngineEffect.SpecialMechanicTriggered(
                        "Dream Shift: ${activeRule.title}",
                        activeRule.shortRule
                    )
                }
                nextSpecial = nextSpecial.copy(
                    activeDreamRule = activeRule,
                    dreamCyclesRemaining = cycles,
                    lucidStates = updatedLucid,
                    activeModeBanner = "${activeRule.title} ($cycles turns): ${activeRule.shortRule}"
                )
            }

            GameMode.ABSOLUTE_MADNESS -> {
                if (state.turnNumber % 3 == 0) {
                    var shifted = 0
                    nextTokens = nextTokens.map { t ->
                        if (t.isOnMainTrack(spec) && t.progress + 1 <= spec.maxTrackSteps) {
                            shifted++
                            t.copy(progress = t.progress + 1)
                        } else t
                    }
                    if (shifted > 0) {
                        effects += EngineEffect.SpecialMechanicTriggered(
                            "Tectonic Shift!",
                            "All $shifted track tokens surged +1 valid space!"
                        )
                    }
                }
            }

            else -> Unit
        }

        return state.copy(
            players = nextPlayers,
            tokens = nextTokens,
            specialState = nextSpecial
        ) to effects
    }
}

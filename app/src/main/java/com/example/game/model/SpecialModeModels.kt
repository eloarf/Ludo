package com.example.game.model

import com.squareup.moshi.JsonClass

enum class ElementType(
    val title: String,
    val abilityName: String,
    val abilityDescription: String,
    val limitation: String
) {
    FIRE(
        title = "Fire",
        abilityName = "Flame Strike",
        abilityDescription = "Next roll gains +2 attack steps and pierces shields on capture.",
        limitation = "1 charge • 2-turn cooldown • Max 2 charges"
    ),
    WATER(
        title = "Water",
        abilityName = "Flow Shield",
        abilityDescription = "Shields a track token for 1 hit and grants +1 flow step next roll.",
        limitation = "1 charge • 2-turn cooldown • Max 2 charges"
    ),
    EARTH(
        title = "Earth",
        abilityName = "Stone Guard",
        abilityDescription = "Fortifies a track token for 2 turns against captures, swaps, and pushes.",
        limitation = "1 charge • 2-turn cooldown • Max 2 charges"
    ),
    LIGHTNING(
        title = "Lightning",
        abilityName = "Quickstep",
        abilityDescription = "Instantly propels a chosen track token +3 steps forward!",
        limitation = "1 charge • 2-turn cooldown • Main track only"
    );

    fun counters(other: ElementType): Boolean = when (this) {
        FIRE -> other == EARTH
        EARTH -> other == LIGHTNING
        LIGHTNING -> other == WATER
        WATER -> other == FIRE
    }

    fun counteredBy(): ElementType = when (this) {
        FIRE -> WATER
        WATER -> LIGHTNING
        LIGHTNING -> EARTH
        EARTH -> FIRE
    }

    companion object {
        fun defaultForSeat(seat: SeatColor): ElementType = when (seat) {
            SeatColor.PINK -> FIRE
            SeatColor.BLUE -> WATER
            SeatColor.GREEN -> EARTH
            SeatColor.ORANGE -> LIGHTNING
            SeatColor.PURPLE -> LIGHTNING
            SeatColor.YELLOW -> FIRE
        }
    }
}

enum class SpecialTileKind(val title: String, val badge: String, val isHazard: Boolean) {
    GLITCH_VOID("Corrupted Void", "VOID", true),
    GLITCH_UNSTABLE("Unstable Sector", "GLITCH", true),
    GLITCH_PORTAL("Anomaly Gate", "WARP", false),
    WORMHOLE_ALPHA("Wormhole Alpha", "WORM-A", false),
    WORMHOLE_BETA("Wormhole Beta", "WORM-B", false),
    GRAVITY_WELL("Gravity Well", "GRAVITY", true),
    HAUNTED_GHOST("Roaming Ghost", "GHOST", true),
    SPIRIT_GATE("Spirit Gate", "SPIRIT", false),
    HOLY_GROUND("Holy Ground", "HOLY", false),
    RUSH_ZONE("Rush Boost", "RUSH +2", false),
    DREAM_NODE("Dream Prism", "DREAM", false)
}

@JsonClass(generateAdapter = true)
data class SpecialTile(
    val trackIndex: Int,
    val kind: SpecialTileKind,
    val turnsRemaining: Int,
    val linkedTrackIndex: Int? = null,
    val label: String = kind.badge
)

@JsonClass(generateAdapter = true)
data class ControlZoneState(
    val trackIndex: Int,
    val name: String,
    val isCrown: Boolean = false,
    val ownerSeat: SeatColor? = null,
    val pointsPerTurn: Int = if (isCrown) 2 else 1
)

enum class DreamRuleType(
    val title: String,
    val shortRule: String,
    val explanation: String
) {
    AWAKENED(
        title = "Awakened Flow",
        shortRule = "Standard forward movement",
        explanation = "Reality steadies briefly. Tokens move normally."
    ),
    MIRROR_WORLD(
        title = "Mirror World",
        shortRule = "Steps = 7 - Die (1 moves 6, 6 moves 1!)",
        explanation = "Dice values invert! Rolling 1 launches or jumps 6 steps; rolling 6 moves 1 step."
    ),
    REVERSE_DREAM(
        title = "Reverse Dream",
        shortRule = "Track tokens move backward",
        explanation = "Main-track tokens travel backward toward start (still releases from base on 6)."
    ),
    DOUBLE_VISION(
        title = "Double Vision",
        shortRule = "Choose Normal roll OR Echo (7 - Roll)",
        explanation = "Every roll offers TWO legal step options per token: normal steps or Dream Echo!"
    ),
    DREAM_SHIFT(
        title = "Dream Shift",
        shortRule = "Shifting sanctuaries & Safe Mirrors",
        explanation = "Standard stars flip! Dream Prisms guard tokens while unprismatic stars stay exposed."
    )
}

@JsonClass(generateAdapter = true)
data class SeatElementState(
    val seat: SeatColor,
    val element: ElementType,
    val charges: Int = 1,
    val maxCharges: Int = 2,
    val cooldownTurns: Int = 0,
    val flameStrikeActive: Boolean = false,
    val flowStepBonus: Int = 0,
    val stoneGuardTokenId: Int? = null,
    val stoneGuardTurns: Int = 0
)

@JsonClass(generateAdapter = true)
data class SeatTerritoryScore(
    val seat: SeatColor,
    val score: Int = 0
)

@JsonClass(generateAdapter = true)
data class SeatRushStats(
    val seat: SeatColor,
    val streak: Int = 0,
    val timeouts: Int = 0
)

@JsonClass(generateAdapter = true)
data class SeatLucidState(
    val seat: SeatColor,
    val charges: Int = 1,
    val lucidActiveThisTurn: Boolean = false,
    val cooldownTurns: Int = 0
)

@JsonClass(generateAdapter = true)
data class SpecialModeState(
    val specialTiles: List<SpecialTile> = emptyList(),
    val controlZones: List<ControlZoneState> = emptyList(),
    val territoryScores: List<SeatTerritoryScore> = emptyList(),
    val targetTerritoryScore: Int = 25,
    val elementStates: List<SeatElementState> = emptyList(),
    val cosmicSolarSurgeTurns: Int = 0,
    val cosmicTimeRiftTurns: Int = 0,
    val activeDreamRule: DreamRuleType = DreamRuleType.MIRROR_WORLD,
    val dreamCyclesRemaining: Int = 3,
    val lucidStates: List<SeatLucidState> = emptyList(),
    val rushStats: List<SeatRushStats> = emptyList(),
    val suddenDeathActive: Boolean = false,
    val crownRotationCounter: Int = 0,
    val hauntedWardCooldowns: List<SeatRushStats> = emptyList(),
    val activeModeBanner: String? = null,
    val activeWarning: String? = null
) {
    fun elementFor(seat: SeatColor): SeatElementState? = elementStates.firstOrNull { it.seat == seat }
    fun scoreFor(seat: SeatColor): Int = territoryScores.firstOrNull { it.seat == seat }?.score ?: 0
    fun rushFor(seat: SeatColor): SeatRushStats? = rushStats.firstOrNull { it.seat == seat }
    fun lucidFor(seat: SeatColor): SeatLucidState? = lucidStates.firstOrNull { it.seat == seat }
}

data class ModeCompatibilitySpec(
    val customizableItems: List<String>,
    val lockedOptions: List<String>,
    val precedenceSummary: String
)

object SpecialModeCompatibility {

    fun inspect(mode: GameMode): ModeCompatibilitySpec = when (mode) {
        GameMode.GLITCH_WORLD -> ModeCompatibilitySpec(
            customizableItems = listOf("Chaos event cadence (2–4 turns)", "AI difficulty", "Three-6s & exact-finish rules"),
            lockedOptions = listOf("Last Player Standing (Locked: Home Race)", "Independent Chaos Lab ability drops"),
            precedenceSummary = "Glitch anomalies override normal tile safety, but route safety guarantees always auto-stabilize blocked exits."
        )
        GameMode.ELEMENTAL_WAR -> ModeCompatibilitySpec(
            customizableItems = listOf("Seat Elemental Affinities", "AI difficulty", "Classic roll rules"),
            lockedOptions = listOf("Random Chaos Lab ability drops (Locked: Elemental Abilities)", "Mirror/Reverse dream overrides"),
            precedenceSummary = "Elemental skills take precedence over generic ability drops so the Fire/Water/Earth/Lightning triangle stays balanced."
        )
        GameMode.COSMIC_CHAOS -> ModeCompatibilitySpec(
            customizableItems = listOf("Event frequency", "AI difficulty", "Exact-finish rule"),
            lockedOptions = listOf("Wormhole topology (Locked)", "Random Chaos teleport override"),
            precedenceSummary = "Wormholes and Gravity Wells resolve after dice movement while preserving valid main-track progress."
        )
        GameMode.KING_OF_THE_BOARD -> ModeCompatibilitySpec(
            customizableItems = listOf("Target Territory Score (20 / 25 / 35)", "AI difficulty"),
            lockedOptions = listOf("Last Player Standing elimination (Locked: Territory Victory)", "Safe Star Shielding on Control Zones"),
            precedenceSummary = "Territory control points determine victory; Control Zones are always contestable to reward tactical defense."
        )
        GameMode.ABSOLUTE_MADNESS -> ModeCompatibilitySpec(
            customizableItems = listOf("Chaos Lab Intensity & Compatible Modifiers", "Victory Condition", "AI difficulty"),
            lockedOptions = listOf("Minimum 2 active chaos pools enforced to prevent deadlocked events"),
            precedenceSummary = "Mode validation bounds every Madness event inside legal track limits and prevents consecutive single-player targeting."
        )
        GameMode.HAUNTED_LUDO -> ModeCompatibilitySpec(
            customizableItems = listOf("Supernatural event cadence", "AI difficulty", "Safe Stars"),
            lockedOptions = listOf("Generic Chaos Shields (Replaced by Spirit Ward & Holy Ground)"),
            precedenceSummary = "Holy Ground and Spirit Ward override Ghost hazards and Possession curses cleanly."
        )
        GameMode.LUDO_RUSH -> ModeCompatibilitySpec(
            customizableItems = listOf("Turn Timer (8s / 12s / 18s)", "Sudden Death toggle", "AI difficulty"),
            lockedOptions = listOf("Undo move (Disabled in timed blitz)", "Slow Chaos popups"),
            precedenceSummary = "Turn timer auto-pauses when paused/backgrounded; Sudden Death adds late-match speed without blocking strategic moves."
        )
        GameMode.DREAM_LOGIC -> ModeCompatibilitySpec(
            customizableItems = listOf("AI difficulty", "Three-6s & exact-finish rules"),
            lockedOptions = listOf("Random Reverse/Transform Chaos stacking (Managed by Dream Cycles)"),
            precedenceSummary = "Lucid Moment overrides the active Dream Rule for your current turn; exact-finish home lane rules remain consistent."
        )
        else -> ModeCompatibilitySpec(
            customizableItems = listOf("All standard mode options"),
            lockedOptions = emptyList(),
            precedenceSummary = "Standard mode rules apply."
        )
    }

    fun sanitizeConfig(mode: GameMode, raw: RulesConfig): RulesConfig {
        return when (mode) {
            GameMode.KING_OF_THE_BOARD -> raw.copy(
                allowUndoInClassic = false,
                chaosLab = raw.chaosLab.copy(
                    victoryCondition = ChaosVictoryCondition.STANDARD_HOME,
                    teleportationEnabled = false,
                    tokenSwappingEnabled = false
                )
            )
            GameMode.ELEMENTAL_WAR -> raw.copy(
                allowUndoInClassic = false,
                chaosLab = raw.chaosLab.copy(randomAbilitiesEnabled = false)
            )
            GameMode.GLITCH_WORLD -> raw.copy(
                allowUndoInClassic = false,
                chaosLab = raw.chaosLab.copy(victoryCondition = ChaosVictoryCondition.STANDARD_HOME)
            )
            GameMode.COSMIC_CHAOS -> raw.copy(
                allowUndoInClassic = false,
                chaosLab = raw.chaosLab.copy(victoryCondition = ChaosVictoryCondition.STANDARD_HOME)
            )
            GameMode.HAUNTED_LUDO -> raw.copy(
                allowUndoInClassic = false,
                chaosLab = raw.chaosLab.copy(victoryCondition = ChaosVictoryCondition.STANDARD_HOME)
            )
            GameMode.LUDO_RUSH -> raw.copy(
                allowUndoInClassic = false,
                rushTurnSeconds = raw.rushTurnSeconds.coerceIn(8, 25),
                speedFastRelease = true
            )
            GameMode.DREAM_LOGIC -> raw.copy(
                allowUndoInClassic = false,
                chaosLab = raw.chaosLab.copy(
                    victoryCondition = ChaosVictoryCondition.STANDARD_HOME,
                    boardTransformationsEnabled = false
                )
            )
            GameMode.ABSOLUTE_MADNESS -> {
                // Ensure at least two modifiers are enabled so Madness never becomes sterile
                val lab = raw.chaosLab
                val sanitizedLab = if (!lab.anyEventModifierEnabled) {
                    lab.copy(
                        teleportationEnabled = true,
                        boardTransformationsEnabled = true,
                        randomAbilitiesEnabled = true,
                        cursesAndShieldsEnabled = true,
                        tokenSwappingEnabled = true,
                        eventFrequencyTurns = 1
                    )
                } else {
                    lab.copy(eventFrequencyTurns = lab.eventFrequencyTurns.coerceIn(1, 2))
                }
                raw.copy(allowUndoInClassic = false, chaosLab = sanitizedLab)
            }
            else -> raw
        }
    }
}

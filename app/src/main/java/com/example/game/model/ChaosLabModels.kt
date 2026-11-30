package com.example.game.model

import com.squareup.moshi.JsonClass

enum class ChaosIntensity(
    val label: String,
    val description: String,
    val shieldHits: Int,
    val transformationTileCount: Int
) {
    MILD("Mild", "Gentle twists with lighter hazards", shieldHits = 1, transformationTileCount = 2),
    WILD("Wild", "Balanced arcade mayhem", shieldHits = 1, transformationTileCount = 3),
    CHAOTIC("Chaotic", "High-stakes tactical chaos & 2-hit shields", shieldHits = 2, transformationTileCount = 3)
}

enum class ChaosVictoryCondition(
    val label: String,
    val description: String
) {
    STANDARD_HOME("Race Home", "First player to bring all 4 tokens home wins"),
    LAST_PLAYER_STANDING("Last Player Standing", "Each player has 3 lives; lose 1 per capture. Last survivor wins!"),
    HYBRID("Last Standing or Home", "Win by eliminating all rivals OR bringing all 4 tokens home")
}

enum class ChaosAbilityType(
    val title: String,
    val shortBadge: String,
    val description: String,
    val limitation: String
) {
    SHIELD(
        title = "Aegis Shield",
        shortBadge = "SHIELD",
        description = "Protects one of your track tokens, absorbing enemy captures and board hazards.",
        limitation = "Max 1 held • 3-turn cooldown • Absorbs 1–2 hits"
    ),
    DASH(
        title = "Nitro Dash (+3)",
        shortBadge = "+3 DASH",
        description = "Adds +3 bonus steps to your next dice roll for clutch captures or home finishes.",
        limitation = "Max 1 held • 3-turn cooldown • Applies to next roll only"
    ),
    TELEPORT(
        title = "Portal Warp",
        shortBadge = "WARP",
        description = "Warps one of your track tokens forward to an open Neon Portal on the main loop.",
        limitation = "Max 1 held • 3-turn cooldown • Main track tokens only"
    ),
    SWAP(
        title = "Quantum Swap",
        shortBadge = "SWAP",
        description = "Exchanges positions between your lead track token and an exposed rival token.",
        limitation = "Max 1 held • 3-turn cooldown • Safe tiles & shields are immune"
    ),
    REVERSE(
        title = "Reverse Hex",
        shortBadge = "REVERSE",
        description = "Forces a rival player to move backward on the main track on their next turn.",
        limitation = "Max 1 held • 3-turn cooldown • Lasts 1 turn"
    )
}

enum class BoardTransformType(val title: String, val badge: String) {
    HAZARD_SURGE("Meteor Scorch", "HAZARD"),
    SAFE_SANCTUARY("Golden Sanctuary", "SAFE"),
    HYPER_BOOST("Hyper Boost Pads", "+3 BOOST")
}

@JsonClass(generateAdapter = true)
data class ChaosLabConfig(
    val presetId: String = DEFAULT_PRESET_ID,
    val presetName: String = DEFAULT_PRESET_NAME,
    val intensity: ChaosIntensity = ChaosIntensity.CHAOTIC,
    val teleportationEnabled: Boolean = true,
    val boardTransformationsEnabled: Boolean = true,
    val randomAbilitiesEnabled: Boolean = true,
    val cursesAndShieldsEnabled: Boolean = true,
    val tokenSwappingEnabled: Boolean = true,
    val eventFrequencyTurns: Int = 2,
    val aiDifficulty: AIDifficulty = AIDifficulty.HARD, // Displayed as "Strategic"
    val victoryCondition: ChaosVictoryCondition = ChaosVictoryCondition.LAST_PLAYER_STANDING,
    val startingLives: Int = 3
) {
    val isEliminationEnabled: Boolean
        get() = victoryCondition == ChaosVictoryCondition.LAST_PLAYER_STANDING ||
            victoryCondition == ChaosVictoryCondition.HYBRID

    val anyEventModifierEnabled: Boolean
        get() = teleportationEnabled ||
            boardTransformationsEnabled ||
            randomAbilitiesEnabled ||
            cursesAndShieldsEnabled ||
            tokenSwappingEnabled

    companion object {
        const val DEFAULT_PRESET_ID = "fraoles_chaos"
        const val DEFAULT_PRESET_NAME = "FRAOLE'S CHAOS"

        fun fraolesDefault(): ChaosLabConfig = ChaosLabConfig()
    }
}

@JsonClass(generateAdapter = true)
data class ChaosLabPreset(
    val id: String,
    val name: String,
    val config: ChaosLabConfig,
    val isBuiltIn: Boolean = false
)

object ChaosPresetCodec {
    private const val PREFIX = "LC1"

    fun encode(config: ChaosLabConfig): String {
        val intensityCode = when (config.intensity) {
            ChaosIntensity.MILD -> "M"
            ChaosIntensity.WILD -> "W"
            ChaosIntensity.CHAOTIC -> "C"
        }
        val bits = buildString {
            append(if (config.teleportationEnabled) '1' else '0')
            append(if (config.boardTransformationsEnabled) '1' else '0')
            append(if (config.randomAbilitiesEnabled) '1' else '0')
            append(if (config.cursesAndShieldsEnabled) '1' else '0')
            append(if (config.tokenSwappingEnabled) '1' else '0')
        }
        val freq = config.eventFrequencyTurns.coerceIn(1, 6)
        val aiCode = when (config.aiDifficulty) {
            AIDifficulty.EASY -> "E"
            AIDifficulty.MEDIUM -> "M"
            AIDifficulty.HARD -> "S"
        }
        val victoryCode = when (config.victoryCondition) {
            ChaosVictoryCondition.STANDARD_HOME -> "H"
            ChaosVictoryCondition.LAST_PLAYER_STANDING -> "L"
            ChaosVictoryCondition.HYBRID -> "B"
        }
        val payload = "$PREFIX-$intensityCode-$bits-F$freq-$aiCode-$victoryCode"
        val checksum = computeChecksum(payload)
        return "$payload-$checksum"
    }

    fun decode(rawCode: String, customName: String = "Imported Chaos"): Result<ChaosLabConfig> {
        val code = rawCode.trim().uppercase()
        val parts = code.split("-")
        if (parts.size != 7 || parts[0] != PREFIX) {
            return Result.failure(IllegalArgumentException("Invalid code format. Expected LC1-..."))
        }
        val payload = parts.take(6).joinToString("-")
        val expectedChecksum = computeChecksum(payload)
        if (parts[6] != expectedChecksum) {
            return Result.failure(IllegalArgumentException("Checksum mismatch — code may be mistyped."))
        }

        val intensity = when (parts[1]) {
            "M" -> ChaosIntensity.MILD
            "W" -> ChaosIntensity.WILD
            "C" -> ChaosIntensity.CHAOTIC
            else -> return Result.failure(IllegalArgumentException("Unknown intensity flag."))
        }
        val bits = parts[2]
        if (bits.length != 5 || bits.any { it != '0' && it != '1' }) {
            return Result.failure(IllegalArgumentException("Invalid modifier bits."))
        }
        val freqStr = parts[3]
        if (!freqStr.startsWith("F") || freqStr.length != 2) {
            return Result.failure(IllegalArgumentException("Invalid frequency segment."))
        }
        val freq = freqStr.substring(1).toIntOrNull()?.coerceIn(1, 6)
            ?: return Result.failure(IllegalArgumentException("Invalid frequency number."))

        val ai = when (parts[4]) {
            "E" -> AIDifficulty.EASY
            "M" -> AIDifficulty.MEDIUM
            "S" -> AIDifficulty.HARD
            else -> return Result.failure(IllegalArgumentException("Unknown AI difficulty flag."))
        }
        val victory = when (parts[5]) {
            "H" -> ChaosVictoryCondition.STANDARD_HOME
            "L" -> ChaosVictoryCondition.LAST_PLAYER_STANDING
            "B" -> ChaosVictoryCondition.HYBRID
            else -> return Result.failure(IllegalArgumentException("Unknown victory flag."))
        }

        return Result.success(
            ChaosLabConfig(
                presetId = "imported_${code.hashCode()}",
                presetName = customName,
                intensity = intensity,
                teleportationEnabled = bits[0] == '1',
                boardTransformationsEnabled = bits[1] == '1',
                randomAbilitiesEnabled = bits[2] == '1',
                cursesAndShieldsEnabled = bits[3] == '1',
                tokenSwappingEnabled = bits[4] == '1',
                eventFrequencyTurns = freq,
                aiDifficulty = ai,
                victoryCondition = victory,
                startingLives = 3
            )
        )
    }

    private fun computeChecksum(payload: String): String {
        val sum = payload.fold(0) { acc, c -> (acc * 31 + c.code) and 0xFF }
        return sum.toString(16).uppercase().padStart(2, '0')
    }
}

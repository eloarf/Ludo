package com.example.game.model

import com.squareup.moshi.JsonClass

enum class GameMode(
    val displayName: String,
    val tagline: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val description: String,
    val isSpecialMode: Boolean = false,
    val intensityBadge: String = "Classic",
    val rulesBullets: List<String> = emptyList()
) {
    CLASSIC(
        displayName = "Classic Ludo",
        tagline = "Pure tactical race",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Roll 6 to launch, land safe stars, capture rivals, and race all 4 tokens home.",
        isSpecialMode = false,
        intensityBadge = "Standard"
    ),
    CHAOS(
        displayName = "Chaos Mode",
        tagline = "Wild arcade events",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Teleports, Shields, Swaps, Double Dice, Lucky 7s, Reverse & Meteor Showers!",
        isSpecialMode = false,
        intensityBadge = "Chaotic"
    ),
    SPEED(
        displayName = "Speed Ludo",
        tagline = "2-minute blitz",
        minPlayers = 2,
        maxPlayers = 4,
        description = "1 token per player on a compact 28-tile arena with boost pads & fast launch.",
        isSpecialMode = false,
        intensityBadge = "Fast"
    ),
    TREASURE_HUNT(
        displayName = "Treasure Hunt",
        tagline = "Loot & glory",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Collect chests & gems, dodge cursed traps, claim capture bounties to hit the coin goal.",
        isSpecialMode = false,
        intensityBadge = "Tactical"
    ),
    TEAM_BATTLE(
        displayName = "Team Battle",
        tagline = "2v2 alliance",
        minPlayers = 4,
        maxPlayers = 4,
        description = "Opposite corners unite! Teammates stack safely, share assists, and win together.",
        isSpecialMode = false,
        intensityBadge = "2v2"
    ),
    GLITCH_WORLD(
        displayName = "Glitch World",
        tagline = "Unstable digital matrix",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Corrupted Void tiles vanish, Unstable Sectors phase-shift tokens ±2 spaces, and Anomaly Gates warp across the grid.",
        isSpecialMode = true,
        intensityBadge = "High Volatility",
        rulesBullets = listOf(
            "Corrupted Void tiles cannot be landed on — routes auto-step over them and never permanently block progress.",
            "Unstable Sectors phase-shift tokens ±2 spaces; Anomaly Gates warp between linked nodes.",
            "Periodic Scramble events swap eligible unshielded track tokens with advance warnings."
        )
    ),
    ELEMENTAL_WAR(
        displayName = "Elemental War",
        tagline = "Fire • Water • Earth • Bolt",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Command Fire, Water, Earth, or Lightning! Unleash unique elemental skills and exploit counter-matchups.",
        isSpecialMode = true,
        intensityBadge = "Strategic",
        rulesBullets = listOf(
            "Counter cycle: Fire > Earth > Lightning > Water > Fire. Advantaged captures earn +1 skill charge & pierce weak shields!",
            "Each player starts with 1 skill charge (2-turn cooldown): Flame Strike, Flow Shield, Stone Guard, or Quickstep.",
            "Stone Guard fortifies a token against captures, swaps, and pushes for 2 turns."
        )
    ),
    COSMIC_CHAOS(
        displayName = "Cosmic Chaos",
        tagline = "Wormholes & gravity",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Navigate linked twin Wormholes, survive Gravity Wells that pull nearby tokens, and ride Solar Surges or Time Rifts.",
        isSpecialMode = true,
        intensityBadge = "Orbital",
        rulesBullets = listOf(
            "Linked Wormholes (6↔32 and 19↔45) warp landing tokens across deep space while preserving valid routes.",
            "Gravity Wells pull nearby exposed track tokens 1 tile inward; Solar Surge grants +2 steps for 2 turns.",
            "Time Rifts temporarily reverse track movement for 2 turns with full preview."
        )
    ),
    KING_OF_THE_BOARD(
        displayName = "King of the Board",
        tagline = "Control & crown arena",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Capture 4 Quadrant Control Zones and the roving Crown Tile! First player to hit the Territory Score target wins.",
        isSpecialMode = true,
        intensityBadge = "Domination",
        rulesBullets = listOf(
            "Hold Quadrant Zones (+1 pt/turn) and the rotating Crown Zone (+2 pts/turn, +3 instant claim bonus).",
            "Control Zones are NEVER safe squares — opponents can capture you to steal territory!",
            "Bringing tokens home awards +4 Territory Points; first to target score (default 25) claims the Crown!"
        )
    ),
    ABSOLUTE_MADNESS(
        displayName = "Absolute Madness",
        tagline = "Maximum overdrive",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Hyper-frequent Chaos Lab events fused with Tectonic Shifts, Mass Portals, and Surge drops — bounded and fair!",
        isSpecialMode = true,
        intensityBadge = "Extreme",
        rulesBullets = listOf(
            "Triggers high-impact events every 1–2 turns including Tectonic Shifts (+1 all tokens) & Mass Rifts.",
            "Supports Last Player Standing or Race Home victory with Chaos Lab customization.",
            "Validation prevents repeated unfair curses on one player and guarantees legal outcomes."
        )
    ),
    HAUNTED_LUDO(
        displayName = "Haunted Ludo",
        tagline = "Ghosts, wards & curses",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Dodge Roaming Ghosts, cross twin Spirit Gates, claim Holy Ground, and cast Spirit Ward to block Possession.",
        isSpecialMode = true,
        intensityBadge = "Supernatural",
        rulesBullets = listOf(
            "Roaming Ghosts push unguarded tokens back 2 tiles and inflict -1 Slow Curse for 2 turns.",
            "Holy Ground tiles cleanse curses and protect tokens from Ghosts and captures.",
            "Each player holds a Spirit Ward (3-turn cooldown) to shield a token and cleanse curses."
        )
    ),
    LUDO_RUSH(
        displayName = "Ludo Rush",
        tagline = "Timed arcade blitz",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Race the turn clock with 2 tokens per player! Build Speed Streaks, hit Rush +2 pads, and survive Sudden Death.",
        isSpecialMode = true,
        intensityBadge = "Hyperblitz",
        rulesBullets = listOf(
            "Every turn has a live decision clock (8s / 12s / 18s); running out of time forfeits the action cleanly.",
            "Fast turns build a Speed Streak (+1 bonus step at 2+ streak); Rush Pads propel tokens +2 spaces.",
            "Sudden Death activates late-match (+1 global turbo step on every roll) for explosive finishes!"
        )
    ),
    DREAM_LOGIC(
        displayName = "Dream Logic",
        tagline = "Reality bends each cycle",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Master Mirror World, Reverse Dreams, Double Vision choices, and Dream Shifts — or spend Lucid Moment to resist!",
        isSpecialMode = true,
        intensityBadge = "Surreal",
        rulesBullets = listOf(
            "Dream Rules cycle every 3 turns: Mirror World (Steps = 7 - Die), Reverse Dream, Double Vision (2 step choices!), and Dream Shift.",
            "All legal destinations & step counts are always previewed before you pick a token.",
            "Spend a Lucid Moment charge before rolling to restore normal physics for your turn!"
        )
    );

    companion object {
        val coreModes: List<GameMode> get() = entries.filter { !it.isSpecialMode }
        val specialModes: List<GameMode> get() = entries.filter { it.isSpecialMode }
    }
}

enum class CosmeticCollection(val title: String) {
    NEON_ARCADE("Neon Arcade Collection"),
    CANDY_DREAM("Candy Dream Collection"),
    GALAXY_COSMOS("Galaxy Cosmos Collection"),
    ROYAL_CHAOS("Royal Chaos Collection")
}

enum class BoardTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection = CosmeticCollection.NEON_ARCADE,
    val requiredAchievementId: String? = null
) {
    NEON_ARCADE("neon_arcade", "Neon Arcade", "Deep navy & electric neon grid", 1, CosmeticCollection.NEON_ARCADE),
    CYBER_VIOLET("cyber_violet", "Cyber Violet", "Ultraviolet synthwave arena", 2, CosmeticCollection.CANDY_DREAM),
    SOLAR_FLARE("solar_flare", "Solar Flare", "Volcanic amber & crimson core", 4, CosmeticCollection.ROYAL_CHAOS),
    EMERALD_MATRIX("emerald_matrix", "Emerald Matrix", "Cybernetic lime & obsidian", 6, CosmeticCollection.GALAXY_COSMOS)
}

enum class TokenSkin(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection = CosmeticCollection.NEON_ARCADE,
    val requiredAchievementId: String? = null
) {
    NEON_DISC("neon_disc", "Neon Disc", "Glossy arcade puck", 1, CosmeticCollection.NEON_ARCADE),
    CYBER_HEX("cyber_hex", "Cyber Hex", "Precision hexagonal core", 2, CosmeticCollection.CANDY_DREAM),
    STAR_CORE("star_core", "Star Core", "Radiant 5-point emblem", 3, CosmeticCollection.GALAXY_COSMOS),
    CROWN_GEM("crown_gem", "Crown Gem", "Royal faceted jewel", 5, CosmeticCollection.ROYAL_CHAOS)
}

enum class DiceStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection = CosmeticCollection.NEON_ARCADE,
    val requiredAchievementId: String? = null
) {
    ARCADE_GLOW("arcade_glow", "Arcade Glow", "Crisp neon pips", 1, CosmeticCollection.NEON_ARCADE),
    PRISM_GLASS("prism_glass", "Prism Glass", "Frosted cyan bevels", 2, CosmeticCollection.CANDY_DREAM),
    GOLD_VIP("gold_vip", "Gold VIP", "Championship bullion", 4, CosmeticCollection.ROYAL_CHAOS),
    PLASMA_CUBE("plasma_cube", "Plasma Cube", "Hyper-violet core", 5, CosmeticCollection.GALAXY_COSMOS)
}

enum class AppBackgroundStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection
) {
    MIDNIGHT_NEON("midnight_neon", "Midnight Neon", "Deep cobalt & neon aura", 1, CosmeticCollection.NEON_ARCADE),
    CANDY_CREAM("candy_cream", "Candy Cream", "Pastel rose & mint twilight", 2, CosmeticCollection.CANDY_DREAM),
    DEEP_GALAXY("deep_galaxy", "Deep Galaxy", "Starlight violet cosmos", 3, CosmeticCollection.GALAXY_COSMOS),
    ROYAL_SLATE("royal_slate", "Royal Slate", "Gilded obsidian lounge", 4, CosmeticCollection.ROYAL_CHAOS)
}

enum class VictoryEffectStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection,
    val requiredAchievementId: String? = null
) {
    NEON_FIREWORKS("neon_fireworks", "Neon Fireworks", "Electric burst & ribbons", 1, CosmeticCollection.NEON_ARCADE),
    CANDY_CONFETTI("candy_confetti", "Candy Confetti", "Sweet pastel cascade", 2, CosmeticCollection.CANDY_DREAM),
    GALAXY_SUPERNOVA("galaxy_supernova", "Supernova", "Cosmic starlight pulse", 3, CosmeticCollection.GALAXY_COSMOS),
    GOLD_SHOWER("gold_shower", "Gold Shower", "Champion bullion rain", 4, CosmeticCollection.ROYAL_CHAOS, "first_victory")
}

enum class PlayerAvatar(
    val id: String,
    val title: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection,
    val requiredAchievementId: String? = null
) {
    CYBER_ACE("cyber_ace", "Cyber Ace", 1, CosmeticCollection.NEON_ARCADE),
    CANDY_SPARK("candy_spark", "Candy Spark", 2, CosmeticCollection.CANDY_DREAM),
    ASTRO_NOVA("astro_nova", "Astro Nova", 3, CosmeticCollection.GALAXY_COSMOS),
    ROYAL_KNIGHT("royal_knight", "Royal Knight", 4, CosmeticCollection.ROYAL_CHAOS),
    CHAOS_JOKER("chaos_joker", "Chaos Joker", 5, CosmeticCollection.ROYAL_CHAOS, "chaos_survivor"),
    FRAOLE_CROWN("fraole_crown", "Fraole Crown", 1, CosmeticCollection.ROYAL_CHAOS, "fraole_hunter")
}

enum class ProfileFrame(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val collection: CosmeticCollection,
    val requiredAchievementId: String? = null
) {
    NONE("none", "Clean Rim", "Classic slate ring", 1, CosmeticCollection.NEON_ARCADE),
    NEON_PULSE("neon_pulse", "Neon Pulse", "Rotating cyber halo", 2, CosmeticCollection.NEON_ARCADE),
    CANDY_SWIRL("candy_swirl", "Candy Swirl", "Pastel rainbow orbit", 3, CosmeticCollection.CANDY_DREAM),
    GALAXY_ORBIT("galaxy_orbit", "Galaxy Orbit", "Deep space prism ring", 4, CosmeticCollection.GALAXY_COSMOS),
    CHAMPION_GOLD("champion_gold", "Champion Gold", "Gilded prestige aura", 5, CosmeticCollection.ROYAL_CHAOS, "hat_trick")
}

@JsonClass(generateAdapter = true)
data class CosmeticSelection(
    val boardTheme: BoardTheme = BoardTheme.NEON_ARCADE,
    val tokenSkin: TokenSkin = TokenSkin.NEON_DISC,
    val diceStyle: DiceStyle = DiceStyle.ARCADE_GLOW,
    val backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.MIDNIGHT_NEON,
    val victoryEffect: VictoryEffectStyle = VictoryEffectStyle.NEON_FIREWORKS,
    val avatar: PlayerAvatar = PlayerAvatar.CYBER_ACE,
    val profileFrame: ProfileFrame = ProfileFrame.NONE
)

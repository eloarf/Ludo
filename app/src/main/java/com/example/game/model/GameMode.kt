package com.example.game.model

import com.squareup.moshi.JsonClass

data class ModeGuideSpec(
    val objective: String,
    val uniqueRules: List<String>,
    val specialEvents: String,
    val tokenAbilities: String,
    val victoryAndElimination: String,
    val concreteExample: String,
    val chaosLevel: String
)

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
        maxPlayers = 6,
        description = "Roll 6 to launch, land safe stars, capture rivals, and race all 4 tokens home.",
        isSpecialMode = false,
        intensityBadge = "Standard"
    ),
    CHAOS(
        displayName = "Chaos Mode",
        tagline = "Wild arcade events",
        minPlayers = 2,
        maxPlayers = 6,
        description = "Teleports, Shields, Swaps, Double Dice, Lucky 7s, Reverse & Meteor Showers!",
        isSpecialMode = false,
        intensityBadge = "Chaotic"
    ),
    SPEED(
        displayName = "Speed Ludo",
        tagline = "2-minute blitz",
        minPlayers = 2,
        maxPlayers = 6,
        description = "1 token per player on a compact arena with boost pads & fast launch (1 or 6).",
        isSpecialMode = false,
        intensityBadge = "Fast"
    ),
    TREASURE_HUNT(
        displayName = "Treasure Hunt",
        tagline = "Loot & glory",
        minPlayers = 2,
        maxPlayers = 6,
        description = "Collect chests & gems, dodge cursed traps, claim capture bounties to hit the coin goal.",
        isSpecialMode = false,
        intensityBadge = "Tactical"
    ),
    TEAM_BATTLE(
        displayName = "Team Battle",
        tagline = "2v2 or 3v3 alliance",
        minPlayers = 4,
        maxPlayers = 6,
        description = "Opposite seats unite! Teammates stack safely, share assists, and win together.",
        isSpecialMode = false,
        intensityBadge = "Team"
    ),
    GLITCH_WORLD(
        displayName = "Glitch World",
        tagline = "Unstable digital matrix",
        minPlayers = 2,
        maxPlayers = 6,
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
        maxPlayers = 6,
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
        maxPlayers = 6,
        description = "Navigate linked twin Wormholes, survive Gravity Wells that pull nearby tokens, and ride Solar Surges or Time Rifts.",
        isSpecialMode = true,
        intensityBadge = "Orbital",
        rulesBullets = listOf(
            "Linked twin Wormholes warp landing tokens across deep space while preserving valid routes.",
            "Gravity Wells pull nearby exposed track tokens 1 tile inward; Solar Surge grants +2 steps for 2 turns.",
            "Time Rifts temporarily reverse track movement for 2 turns with full preview."
        )
    ),
    KING_OF_THE_BOARD(
        displayName = "King of the Board",
        tagline = "Control & crown arena",
        minPlayers = 2,
        maxPlayers = 6,
        description = "Capture Quadrant Control Zones and the roving Crown Tile! Hit the Territory Score target to place.",
        isSpecialMode = true,
        intensityBadge = "Domination",
        rulesBullets = listOf(
            "Hold Control Zones (+1 pt/turn) and the rotating Crown Zone (+2 pts/turn, +3 instant claim bonus).",
            "Control Zones are NEVER safe squares — opponents can capture you to steal territory!",
            "Bringing tokens home awards +4 Territory Points; hitting the target score locks in your finish rank!"
        )
    ),
    ABSOLUTE_MADNESS(
        displayName = "Absolute Madness",
        tagline = "Maximum overdrive",
        minPlayers = 2,
        maxPlayers = 6,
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
        maxPlayers = 6,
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
        maxPlayers = 6,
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
        maxPlayers = 6,
        description = "Master Mirror World, Reverse Dreams, Double Vision choices, and Dream Shifts — or spend Lucid Moment to resist!",
        isSpecialMode = true,
        intensityBadge = "Surreal",
        rulesBullets = listOf(
            "Dream Rules cycle every 3 turns: Mirror World (Steps = 7 - Die), Reverse Dream, Double Vision (2 step choices!), and Dream Shift.",
            "All legal destinations & step counts are always previewed before you pick a token.",
            "Spend a Lucid Moment charge before rolling to restore normal physics for your turn!"
        )
    );

    val guideSpec: ModeGuideSpec
        get() = when (this) {
            CLASSIC -> ModeGuideSpec(
                objective = "Bring all 4 tokens from your home base, around the track, and into the center finish wedge.",
                uniqueRules = listOf(
                    "Roll a 6 to launch a token out of base (early dry streaks boost 6 odds from 30% up to 70%).",
                    "Safe stars protect tokens from capture; captures send unshielded rivals back to base.",
                    "Rolling a 6, capturing a rival, or finishing a token grants a bonus roll."
                ),
                specialEvents = "None — pure classic Ludo skill and positioning.",
                tokenAbilities = "None. Stack allies or park on safe stars for defense.",
                victoryAndElimination = "Each player who gets all 4 tokens home locks in a podium rank (1st, 2nd, 3rd...). Match continues until only 1 unfinished player remains.",
                concreteExample = "If your token is 4 steps from a rival on an unprotected cream tile and you roll a 4, tap your token to knock them back to base and earn an immediate bonus roll!",
                chaosLevel = "Low"
            )
            CHAOS -> ModeGuideSpec(
                objective = "Survive wild Chaos Lab twists and finish all 4 tokens (or be the Last Player Standing if enabled).",
                uniqueRules = listOf(
                    "Chaos events fire on a turn cadence with step-by-step visual previews and an event log.",
                    "Includes Meteor Showers, Board Transforms, Double Dice, Lucky Seven, and Swaps.",
                    "Shields can block captures or meteor hits depending on Chaos Lab settings."
                ),
                specialEvents = "Teleport Portals, Aegis Shields, Stasis Traps, Reverse Polarity, Quantum Swaps, Meteors, & Ability Drops.",
                tokenAbilities = "Held Chaos Ability button unlocks before rolling (Dash +3, Shield, Portal Teleport, Swap, or Reverse Hex).",
                victoryAndElimination = "Players placing all tokens win podium ranks until 1 remains — or captures drain lives down to 0 if Elimination is active.",
                concreteExample = "You draw 'Double Dice Overdrive': roll two dice totaling 9, smash past a Meteor tile using your Shield, and steal a safe star!",
                chaosLevel = "High"
            )
            SPEED -> ModeGuideSpec(
                objective = "Sprint 1 token around a compact speed track and reach the center before opponents!",
                uniqueRules = listOf(
                    "1 token per player on a compact fast-loop arena.",
                    "Rolling either 1 OR 6 launches your token out of base immediately.",
                    "Speed Boost pads propel landing tokens +2 extra spaces."
                ),
                specialEvents = "Speed Boost pads at fixed intervals on the track.",
                tokenAbilities = "None — pure blitz pacing.",
                victoryAndElimination = "First players into their center wedge claim podium places until 1 player remains.",
                concreteExample = "Roll a 1 to exit base on turn 1, then roll a 2 onto a Boost Pad to shoot +2 extra tiles ahead of the pack!",
                chaosLevel = "Medium"
            )
            TREASURE_HUNT -> ModeGuideSpec(
                objective = "Collect chests and claim capture bounties to reach the coin target (or finish all tokens).",
                uniqueRules = listOf(
                    "Chests (+30), Gems (+50), Vaults (+75), and Cursed Traps (-15) spawn across the track.",
                    "Capturing rivals awards a +40 coin bounty when Capture Bounties are enabled."
                ),
                specialEvents = "Chests replenish automatically whenever fewer than 3 remain on the board.",
                tokenAbilities = "Standard movement with risk-reward routing toward high-value tiles.",
                victoryAndElimination = "Hitting the coin target or finishing all tokens earns a placement rank until 1 player remains.",
                concreteExample = "Skip a safe star to land on a Neon Gem (+50 coins) and hit 150 coins to lock in 1st place!",
                chaosLevel = "Medium"
            )
            TEAM_BATTLE -> ModeGuideSpec(
                objective = "Unite with teammates on opposite seats (2v2 or 3v3) to bring your entire team's tokens home.",
                uniqueRules = listOf(
                    "Teammates can share tiles safely without ever capturing each other.",
                    "Once your own tokens are finished, your rolls automatically help your teammate's tokens!"
                ),
                specialEvents = "Shared alliance synergy across the board.",
                tokenAbilities = "Team assist turns once you finish all your own pieces.",
                victoryAndElimination = "The first alliance whose members finish according to Team Win Condition claims victory together.",
                concreteExample = "Pink finishes all 4 tokens, then rolls a 5 on their next turn to push Green's final piece straight into home!",
                chaosLevel = "Medium"
            )
            GLITCH_WORLD -> ModeGuideSpec(
                objective = "Navigate a shifting digital matrix and get all 4 tokens home before reality scrambles your lead.",
                uniqueRules = rulesBullets,
                specialEvents = "Every 2 turns, new Void gaps or Unstable Sectors spawn, or unshielded tokens Scramble places.",
                tokenAbilities = "Void Phase automatically steps +1 if a Void tile would otherwise trap all moves.",
                victoryAndElimination = "Bring all 4 tokens home to lock in podium ranks; play continues until 1 player remains.",
                concreteExample = "Your roll lands directly on a Corrupted Void gap — Void Phase triggers cleanly so you skip +1 safely past the gap!",
                chaosLevel = "High"
            )
            ELEMENTAL_WAR -> ModeGuideSpec(
                objective = "Outplay rival elements and race all 4 tokens home using tactical cooldown abilities.",
                uniqueRules = rulesBullets,
                specialEvents = "Captures that exploit the element counter triangle award +1 bonus skill charge.",
                tokenAbilities = "Tap your Element Skill button before rolling: Flame Strike (+2 & pierce), Flow Shield (+1 & shield), Stone Guard (2-turn anchor), or Quickstep (+3 dash).",
                victoryAndElimination = "Bring all 4 tokens home to claim podium places until 1 player remains.",
                concreteExample = "Fire captures Earth: you pierce their guard, earn +1 Flame Strike charge, and ignite +2 steps next turn!",
                chaosLevel = "Medium"
            )
            COSMIC_CHAOS -> ModeGuideSpec(
                objective = "Ride linked twin Wormholes and adapt to Gravity Pulls and Time Rifts to finish all 4 tokens.",
                uniqueRules = rulesBullets,
                specialEvents = "Every 3 turns triggers either Gravity Pull (tugs nearby exposed tokens 1 tile), Solar Surge (+2 steps), or Time Rift (reverse track).",
                tokenAbilities = "Wormholes warp tokens cleanly between Alpha & Beta pairs without softlocking progress.",
                victoryAndElimination = "Finish all 4 tokens to lock in podium placements until 1 player remains.",
                concreteExample = "Land on Wormhole Alpha to catapult halfway across the board, then ride Solar Surge (+2) straight toward your home stretch!",
                chaosLevel = "High"
            )
            KING_OF_THE_BOARD -> ModeGuideSpec(
                objective = "Capture Quadrant Control Zones and the orbiting Crown Tile to reach the Territory Score goal first!",
                uniqueRules = rulesBullets,
                specialEvents = "Every 4 turns the Crown Tile orbits to a new sector, awarding +3 points on first capture.",
                tokenAbilities = "Territory Control rewards holding multiple zones simultaneously instead of passive hiding.",
                victoryAndElimination = "Reaching the Territory Score target (or breaking ties if all tokens finish) locks in your rank until 1 player remains.",
                concreteExample = "Capture the Crown Orbit (+3 instant) and hold 2 Control Zones for +4 passive points per turn to overtake the leader!",
                chaosLevel = "Medium"
            )
            ABSOLUTE_MADNESS -> ModeGuideSpec(
                objective = "Master constant high-frequency Chaos events and Tectonic Shifts to win by race or survival!",
                uniqueRules = rulesBullets,
                specialEvents = "Chaos Lab events every 1–2 turns plus Tectonic Shifts pushing all active track tokens +1 step.",
                tokenAbilities = "Full Chaos Lab abilities (Shield, Dash, Teleport, Swap, Reverse Hex) spawn rapidly.",
                victoryAndElimination = "Supports Race Home, Last Player Standing, or Hybrid podium placement until 1 player remains.",
                concreteExample = "Spend Nitro Dash +3 right before a Tectonic Shift +1 pushes your whole team past a dangerous ambush!",
                chaosLevel = "Extreme"
            )
            HAUNTED_LUDO -> ModeGuideSpec(
                objective = "Avoid Roaming Ghosts, cleanse curses on Holy Ground, and finish all 4 tokens.",
                uniqueRules = rulesBullets,
                specialEvents = "Every 4 turns spawns new Ghosts/Holy Ground or casts Spectral Possession (reverse move next turn).",
                tokenAbilities = "Activate Spirit Ward before rolling (3-turn cooldown) to shield a token and purge any active Slow or Reverse curses.",
                victoryAndElimination = "Bring all 4 tokens home to place in order until 1 player remains.",
                concreteExample = "If a Ghost tags you with -1 Slow Curse, cast Spirit Ward before rolling to cleanse the curse and guard your lead piece!",
                chaosLevel = "High"
            )
            LUDO_RUSH -> ModeGuideSpec(
                objective = "Beat the live turn timer with 2 tokens per player, chaining Speed Streaks into Sudden Death!",
                uniqueRules = rulesBullets,
                specialEvents = "Sudden Death activates late-match, adding +1 turbo step to every roll.",
                tokenAbilities = "Quick turns build up to a 2+ Speed Streak (+1 bonus step); Rush pads jump +2 tiles.",
                victoryAndElimination = "Bring both tokens home before rivals to claim podium spots until 1 player remains.",
                concreteExample = "Roll fast back-to-back to light up a Speed Streak (+1) and land on a Rush +2 pad for a massive +3 surge!",
                chaosLevel = "High"
            )
            DREAM_LOGIC -> ModeGuideSpec(
                objective = "Bend shifting Dream Rules to your advantage and guide all 4 tokens home.",
                uniqueRules = rulesBullets,
                specialEvents = "Dream Rule shifts every 3 turns: Mirror World -> Reverse Dream -> Double Vision -> Dream Shift -> Awakened Flow.",
                tokenAbilities = "Activate Lucid Moment before rolling to restore normal physics for 1 turn (ignores Mirror/Reverse/Shift!).",
                victoryAndElimination = "Finish all 4 tokens to lock in podium placements until 1 player remains.",
                concreteExample = "During Mirror World, rolling a 1 moves 6 spaces AND can launch a token from base!",
                chaosLevel = "High"
            )
        }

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

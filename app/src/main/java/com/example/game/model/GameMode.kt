package com.example.game.model

import com.squareup.moshi.JsonClass

enum class GameMode(
    val displayName: String,
    val tagline: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val description: String
) {
    CLASSIC(
        displayName = "Classic Ludo",
        tagline = "Pure tactical race",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Roll 6 to launch, land safe stars, capture rivals, and race all 4 tokens home."
    ),
    CHAOS(
        displayName = "Chaos Mode",
        tagline = "Wild arcade events",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Teleports, Shields, Swaps, Double Dice, Lucky 7s, Reverse & Meteor Showers!"
    ),
    SPEED(
        displayName = "Speed Ludo",
        tagline = "2-minute blitz",
        minPlayers = 2,
        maxPlayers = 4,
        description = "1 token per player on a compact 28-tile arena with boost pads & fast launch."
    ),
    TREASURE_HUNT(
        displayName = "Treasure Hunt",
        tagline = "Loot & glory",
        minPlayers = 2,
        maxPlayers = 4,
        description = "Collect chests & gems, dodge cursed traps, claim capture bounties to hit the coin goal."
    ),
    TEAM_BATTLE(
        displayName = "Team Battle",
        tagline = "2v2 alliance",
        minPlayers = 4,
        maxPlayers = 4,
        description = "Opposite corners unite! Teammates stack safely, share assists, and win together."
    )
}

enum class BoardTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int
) {
    NEON_ARCADE("neon_arcade", "Neon Arcade", "Deep navy & electric neon grid", 1),
    CYBER_VIOLET("cyber_violet", "Cyber Violet", "Ultraviolet synthwave arena", 2),
    SOLAR_FLARE("solar_flare", "Solar Flare", "Volcanic amber & crimson core", 4),
    EMERALD_MATRIX("emerald_matrix", "Emerald Matrix", "Cybernetic lime & obsidian", 6)
}

enum class TokenSkin(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int
) {
    NEON_DISC("neon_disc", "Neon Disc", "Glossy arcade puck", 1),
    CYBER_HEX("cyber_hex", "Cyber Hex", "Precision hexagonal core", 2),
    STAR_CORE("star_core", "Star Core", "Radiant 5-point emblem", 3),
    CROWN_GEM("crown_gem", "Crown Gem", "Royal faceted jewel", 5)
}

enum class DiceStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int
) {
    ARCADE_GLOW("arcade_glow", "Arcade Glow", "Crisp neon pips", 1),
    PRISM_GLASS("prism_glass", "Prism Glass", "Frosted cyan bevels", 2),
    GOLD_VIP("gold_vip", "Gold VIP", "Championship bullion", 4),
    PLASMA_CUBE("plasma_cube", "Plasma Cube", "Hyper-violet core", 5)
}

@JsonClass(generateAdapter = true)
data class CosmeticSelection(
    val boardTheme: BoardTheme = BoardTheme.NEON_ARCADE,
    val tokenSkin: TokenSkin = TokenSkin.NEON_DISC,
    val diceStyle: DiceStyle = DiceStyle.ARCADE_GLOW
)

package com.example.progression

enum class AchievementId(
    val id: String,
    val title: String,
    val description: String,
    val xpReward: Int,
    val badgeTag: String
) {
    FIRST_VICTORY("first_victory", "First Blood Victory", "Win your very first Ludo Chaos match.", 120, "WIN"),
    HAT_TRICK("hat_trick", "Arcade Hat-Trick", "Reach a 3-match win streak.", 250, "STREAK"),
    CAPTURE_HUNTER("capture_hunter", "Bounty Hunter", "Achieve 10 total token captures across matches.", 180, "CAPTURE"),
    CAPTURE_LEGEND("capture_legend", "Apex Predator", "Achieve 25 total token captures across matches.", 350, "LEGEND"),
    CHAOS_SURVIVOR("chaos_survivor", "Chaos Master", "Win a match in Chaos Mode.", 200, "CHAOS"),
    SPEED_DEMON("speed_demon", "Neon Blitz", "Win a Speed Ludo match in under 40 moves.", 200, "SPEED"),
    TREASURE_TYCOON("treasure_tycoon", "Treasure Tycoon", "Win a Treasure Hunt match with 150+ coins.", 220, "LOOT"),
    TEAM_CAPTAIN("team_captain", "Squad Captain", "Win a 2v2 Team Battle match.", 200, "TEAM"),
    CLASSIC_PURIST("classic_purist", "Classic Grandmaster", "Win a 4-player Classic Ludo match.", 220, "CLASSIC"),
    HARD_AI_SLAYER("hard_ai_slayer", "Machine Breaker", "Defeat at least one Hard AI opponent.", 300, "AI"),
    COIN_HOARDER("coin_hoarder", "Vault Collector", "Collect 500 cumulative coins in Treasure Hunt.", 260, "COINS"),
    VETERAN_PLAYER("veteran_player", "Arena Veteran", "Complete 10 full matches across any mode.", 250, "VET")
}

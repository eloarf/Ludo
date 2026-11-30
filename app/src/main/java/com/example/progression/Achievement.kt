package com.example.progression

import com.example.data.database.PlayerProfileEntity

enum class AchievementRarity(val label: String) {
    COMMON("COMMON"),
    RARE("RARE"),
    EPIC("EPIC"),
    SECRET("SECRET")
}

enum class AchievementId(
    val id: String,
    val title: String,
    val description: String,
    val conditionLabel: String,
    val xpReward: Int,
    val badgeTag: String,
    val rarity: AchievementRarity,
    val targetCount: Int
) {
    FIRST_VICTORY(
        "first_victory",
        "First Blood",
        "Win your very first Ludo Chaos match.",
        "Win 1 match",
        120,
        "WIN",
        AchievementRarity.COMMON,
        1
    ),
    UNTOUCHABLE(
        "untouchable",
        "Untouchable",
        "Win a match without suffering a single capture.",
        "Win with 0 captures suffered",
        260,
        "SHIELD",
        AchievementRarity.RARE,
        1
    ),
    DESTROYER(
        "destroyer",
        "Destroyer",
        "Capture 3 or more enemy tokens in a single match.",
        "3+ captures in 1 match",
        240,
        "BLAST",
        AchievementRarity.RARE,
        3
    ),
    HAT_TRICK(
        "hat_trick",
        "Arcade Hat-Trick",
        "Win 3 matches in a row without losing.",
        "3-match win streak",
        250,
        "STREAK",
        AchievementRarity.RARE,
        3
    ),
    CAPTURE_HUNTER(
        "capture_hunter",
        "Bounty Hunter",
        "Achieve 10 lifetime token captures.",
        "10 lifetime captures",
        180,
        "CAPTURE",
        AchievementRarity.COMMON,
        10
    ),
    CAPTURE_LEGEND(
        "capture_legend",
        "Apex Predator",
        "Achieve 25 lifetime token captures.",
        "25 lifetime captures",
        350,
        "LEGEND",
        AchievementRarity.EPIC,
        25
    ),
    CHAOS_SURVIVOR(
        "chaos_survivor",
        "Chaos Incarnate",
        "Survive the mayhem and win a Chaos Mode match.",
        "Win Chaos Mode",
        220,
        "CHAOS",
        AchievementRarity.RARE,
        1
    ),
    LUCKY_SEVEN(
        "lucky_seven",
        "Lucky Seven",
        "Experience and complete a match featuring a Lucky Seven event.",
        "Trigger Lucky 7 in Chaos",
        180,
        "777",
        AchievementRarity.RARE,
        1
    ),
    SPEED_DEMON(
        "speed_demon",
        "Speed Demon",
        "Win a Speed Ludo match in 40 moves or fewer.",
        "Speed win <= 40 moves",
        220,
        "SPEED",
        AchievementRarity.RARE,
        1
    ),
    COMEBACK_KING(
        "comeback_king",
        "Comeback King",
        "Win a match after being captured at least twice.",
        "Win after 2+ captures suffered",
        280,
        "CLUTCH",
        AchievementRarity.EPIC,
        1
    ),
    TREASURE_TYCOON(
        "treasure_tycoon",
        "Treasure Tycoon",
        "Win a Treasure Hunt match with 150+ coins.",
        "Win with 150+ coins",
        220,
        "LOOT",
        AchievementRarity.RARE,
        1
    ),
    TEAM_CAPTAIN(
        "team_captain",
        "Squad Captain",
        "Lead your 2v2 alliance to victory in Team Battle.",
        "Win Team Battle",
        200,
        "TEAM",
        AchievementRarity.COMMON,
        1
    ),
    HARD_AI_SLAYER(
        "hard_ai_slayer",
        "Machine Breaker",
        "Defeat a Hard difficulty AI opponent.",
        "Win vs Hard AI",
        300,
        "AI",
        AchievementRarity.EPIC,
        1
    ),
    VETERAN_PLAYER(
        "veteran_player",
        "Veteran",
        "Complete 10 full matches across any mode.",
        "Complete 10 matches",
        260,
        "VET",
        AchievementRarity.RARE,
        10
    ),
    FRAOLE_HUNTER(
        "fraole_hunter",
        "Creator's Secret",
        "Discover the hidden FRAOLE developer Easter egg.",
        "Find Fraole's secret",
        150,
        "DEV",
        AchievementRarity.SECRET,
        1
    );

    fun progressAgainst(profile: PlayerProfileEntity, isUnlocked: Boolean): Pair<Int, Int> {
        if (isUnlocked) return targetCount to targetCount
        val current = when (this) {
            FIRST_VICTORY -> profile.totalWins.coerceAtMost(1)
            HAT_TRICK -> profile.bestWinStreak.coerceAtMost(3)
            CAPTURE_HUNTER -> profile.totalCaptures.coerceAtMost(10)
            CAPTURE_LEGEND -> profile.totalCaptures.coerceAtMost(25)
            HARD_AI_SLAYER -> profile.aiHardWins.coerceAtMost(1)
            VETERAN_PLAYER -> profile.totalMatches.coerceAtMost(10)
            else -> 0
        }
        return current to targetCount
    }
}

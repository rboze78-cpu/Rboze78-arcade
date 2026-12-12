package com.example.model

enum class ProfileTab(val title: String) {
    OVERVIEW("Overview"),
    ACHIEVEMENTS("Achievements"),
    BESTIARY("Bestiary")
}

enum class AchievementTier(
    val label: String,
    val badgeColorHex: Long
) {
    BRONZE("Bronze", 0xFFCD7F32),
    SILVER("Silver", 0xFFE0E0E0),
    GOLD("Gold", 0xFFFFD700),
    MYTHIC("Mythic", 0xFFE040FB)
}

data class CareerStatsSnapshot(
    val lifetimeMolesWhacked: Long = 0L,
    val lifetimeScore: Long = 0L,
    val bestMaxStreak: Int = 0,
    val lifetimeBombsDetonated: Int = 0,
    val highScore: Int = 0,
    val bossesDefeated: Int = 0,
    val dailyCompletedCount: Int = 0
)

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val tier: AchievementTier,
    val rewardCoins: Int,
    val progressTarget: Long
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val tier: AchievementTier,
    val rewardCoins: Int,
    val progressCurrent: Long,
    val progressTarget: Long,
    val isUnlocked: Boolean,
    val isClaimed: Boolean
) {
    val isReadyToClaim: Boolean
        get() = isUnlocked && !isClaimed

    val progressFraction: Float
        get() = if (progressTarget <= 0L) {
            1f
        } else {
            (progressCurrent.toFloat() / progressTarget.toFloat()).coerceIn(0f, 1f)
        }
}

data class CareerLevelInfo(
    val level: Int = 1,
    val rankTitle: String = "Burrow Novice",
    val totalXp: Long = 0L,
    val currentLevelXp: Long = 0L,
    val xpForNextLevel: Long = 250L
) {
    val progressFraction: Float
        get() = if (xpForNextLevel <= 0L) {
            1f
        } else {
            (currentLevelXp.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)
        }
}

data class CareerLevelUpEvent(
    val previousLevel: Int,
    val newLevel: Int,
    val rankTitle: String,
    val totalXp: Long
)

object CareerLevelEngine {

    fun xpRequiredForLevel(level: Int): Long {
        val safeLevel = level.coerceAtLeast(1)
        return 250L + ((safeLevel - 1).toLong() * 150L)
    }

    fun rankTitleForLevel(level: Int): String = when {
        level >= 25 -> "Grand Mole Legend"
        level >= 18 -> "Crown Sovereign"
        level >= 12 -> "Royal Sentinel"
        level >= 8 -> "Mallet Virtuoso"
        level >= 5 -> "Peak Challenger"
        level >= 3 -> "Tunnel Scout"
        else -> "Burrow Novice"
    }

    fun computeTotalXp(
        stats: CareerStatsSnapshot,
        unlockedAchievementsCount: Int = 0
    ): Long {
        return (stats.lifetimeMolesWhacked.coerceAtLeast(0L) * 10L) +
            (stats.lifetimeScore.coerceAtLeast(0L) / 100L) +
            (stats.lifetimeBombsDetonated.coerceAtLeast(0).toLong() * 35L) +
            (stats.bestMaxStreak.coerceAtLeast(0).toLong() * 40L) +
            (stats.bossesDefeated.coerceAtLeast(0).toLong() * 300L) +
            (stats.dailyCompletedCount.coerceAtLeast(0).toLong() * 200L) +
            (unlockedAchievementsCount.coerceAtLeast(0).toLong() * 250L)
    }

    fun evaluate(
        stats: CareerStatsSnapshot,
        unlockedAchievementsCount: Int = 0
    ): CareerLevelInfo {
        val totalXp = computeTotalXp(stats, unlockedAchievementsCount).coerceAtLeast(0L)
        var level = 1
        var remainingXp = totalXp
        while (true) {
            val needed = xpRequiredForLevel(level)
            if (remainingXp < needed) {
                return CareerLevelInfo(
                    level = level,
                    rankTitle = rankTitleForLevel(level),
                    totalXp = totalXp,
                    currentLevelXp = remainingXp,
                    xpForNextLevel = needed
                )
            }
            remainingXp -= needed
            level++
        }
    }
}


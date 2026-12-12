package com.example.data

import android.content.Context
import com.example.model.AchievementBadge
import com.example.model.AchievementDefinition
import com.example.model.AchievementTier
import com.example.model.CareerLevelEngine
import com.example.model.CareerLevelInfo
import com.example.model.CareerLevelUpEvent
import com.example.model.CareerStatsSnapshot

class AchievementManager(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "whack_a_peak_achievements"
        private const val KEY_LIFETIME_MOLES_WHACKED = "lifetime_moles_whacked"
        private const val KEY_LIFETIME_SCORE = "lifetime_score"
        private const val KEY_BEST_MAX_STREAK = "best_max_streak"
        private const val KEY_LIFETIME_BOMBS_DETONATED = "lifetime_bombs_detonated"
        private const val KEY_UNLOCKED_ACHIEVEMENT_IDS = "unlocked_achievement_ids"
        private const val KEY_CLAIMED_ACHIEVEMENT_IDS = "claimed_achievement_ids"
        private const val KEY_LAST_CELEBRATED_LEVEL = "last_celebrated_career_level"

        const val ID_MOLE_WHACKS_100 = "mole_whacks_100"
        const val ID_MOLE_WHACKS_500 = "mole_whacks_500"
        const val ID_STREAK_MASTER_10 = "streak_master_10"
        const val ID_MILLIONAIRE = "millionaire"
        const val ID_BOMB_SQUAD_10 = "bomb_squad_10"
        const val ID_CENTURY_CLUB_10K = "century_club_10k"
        const val ID_BOSS_CONQUEROR_3 = "boss_conqueror_3"
        const val ID_DAILY_DEVOTEE_7 = "daily_devotee_7"

        val DEFINITIONS: List<AchievementDefinition> = listOf(
            AchievementDefinition(
                id = ID_MOLE_WHACKS_100,
                title = "100 Mole Whacks",
                description = "Whack 100 moles across all Tri-Peaks runs.",
                icon = "🔨",
                tier = AchievementTier.BRONZE,
                rewardCoins = 150,
                progressTarget = 100L
            ),
            AchievementDefinition(
                id = ID_MOLE_WHACKS_500,
                title = "Mole Master",
                description = "Whack 500 total moles across all Tri-Peaks games.",
                icon = "🏅",
                tier = AchievementTier.SILVER,
                rewardCoins = 400,
                progressTarget = 500L
            ),
            AchievementDefinition(
                id = ID_STREAK_MASTER_10,
                title = "10-Streak Master",
                description = "Chain a 10x combo streak in a single game.",
                icon = "🔥",
                tier = AchievementTier.GOLD,
                rewardCoins = 250,
                progressTarget = 10L
            ),
            AchievementDefinition(
                id = ID_MILLIONAIRE,
                title = "Millionaire",
                description = "Earn 1,000,000 lifetime cumulative points.",
                icon = "💎",
                tier = AchievementTier.MYTHIC,
                rewardCoins = 1000,
                progressTarget = 1_000_000L
            ),
            AchievementDefinition(
                id = ID_BOMB_SQUAD_10,
                title = "Demolition Expert",
                description = "Detonate 10 Bomb Moles across all games.",
                icon = "💣",
                tier = AchievementTier.SILVER,
                rewardCoins = 200,
                progressTarget = 10L
            ),
            AchievementDefinition(
                id = ID_CENTURY_CLUB_10K,
                title = "High Roller",
                description = "Score 10,000+ points in a single Tri-Peaks run.",
                icon = "⭐",
                tier = AchievementTier.BRONZE,
                rewardCoins = 150,
                progressTarget = 10_000L
            ),
            AchievementDefinition(
                id = ID_BOSS_CONQUEROR_3,
                title = "Royal Boss Slayer",
                description = "Defeat 3 Boss Rush gauntlets.",
                icon = "👑",
                tier = AchievementTier.GOLD,
                rewardCoins = 350,
                progressTarget = 3L
            ),
            AchievementDefinition(
                id = ID_DAILY_DEVOTEE_7,
                title = "Daily Devotee",
                description = "Complete 7 Daily Challenge boards.",
                icon = "📅",
                tier = AchievementTier.GOLD,
                rewardCoins = 300,
                progressTarget = 7L
            )
        )
    }

    fun getLifetimeMolesWhacked(): Long = prefs.getLong(KEY_LIFETIME_MOLES_WHACKED, 0L).coerceAtLeast(0L)

    fun getLifetimeScore(): Long = prefs.getLong(KEY_LIFETIME_SCORE, 0L).coerceAtLeast(0L)

    fun getBestMaxStreak(): Int = prefs.getInt(KEY_BEST_MAX_STREAK, 0).coerceAtLeast(0)

    fun getLifetimeBombsDetonated(): Int = prefs.getInt(KEY_LIFETIME_BOMBS_DETONATED, 0).coerceAtLeast(0)

    fun getUnlockedAchievementIds(): Set<String> =
        (prefs.getStringSet(KEY_UNLOCKED_ACHIEVEMENT_IDS, emptySet()) ?: emptySet())
            .filter { it.isNotBlank() }
            .toSet()

    fun getClaimedAchievementIds(): Set<String> =
        (prefs.getStringSet(KEY_CLAIMED_ACHIEVEMENT_IDS, emptySet()) ?: emptySet())
            .filter { it.isNotBlank() }
            .toSet()

    fun getCareerStats(
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ): CareerStatsSnapshot {
        return CareerStatsSnapshot(
            lifetimeMolesWhacked = getLifetimeMolesWhacked(),
            lifetimeScore = getLifetimeScore(),
            bestMaxStreak = getBestMaxStreak(),
            lifetimeBombsDetonated = getLifetimeBombsDetonated(),
            highScore = highScore.coerceAtLeast(0),
            bossesDefeated = bossesDefeated.coerceAtLeast(0),
            dailyCompletedCount = dailyCompletedCount.coerceAtLeast(0)
        )
    }

    fun recordGameplayProgress(
        molesDelta: Int = 0,
        scoreDelta: Int = 0,
        maxStreakCandidate: Int = 0,
        bombsDelta: Int = 0,
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ): List<AchievementBadge> {
        val previouslyUnlocked = getUnlockedAchievementIds()
        val updatedMoles = getLifetimeMolesWhacked() + molesDelta.coerceAtLeast(0).toLong()
        val updatedScore = getLifetimeScore() + scoreDelta.coerceAtLeast(0).toLong()
        val updatedStreak = maxOf(getBestMaxStreak(), maxStreakCandidate.coerceAtLeast(0))
        val updatedBombs = getLifetimeBombsDetonated() + bombsDelta.coerceAtLeast(0)

        prefs.edit()
            .putLong(KEY_LIFETIME_MOLES_WHACKED, updatedMoles)
            .putLong(KEY_LIFETIME_SCORE, updatedScore)
            .putInt(KEY_BEST_MAX_STREAK, updatedStreak)
            .putInt(KEY_LIFETIME_BOMBS_DETONATED, updatedBombs)
            .apply()

        val currentBadges = getAchievements(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        return currentBadges.filter { it.isUnlocked && it.id !in previouslyUnlocked }
    }

    fun getCareerLevelInfo(
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ): CareerLevelInfo {
        val badges = getAchievements(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val stats = getCareerStats(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        return CareerLevelEngine.evaluate(
            stats = stats,
            unlockedAchievementsCount = badges.count { it.isUnlocked }
        )
    }

    /**
     * Checks whether current career XP has crossed into a higher level since the last
     * celebrated career level, updating the local watermark and returning an event if leveled up.
     */
    fun checkAndAdvanceCareerLevel(
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ): CareerLevelUpEvent? {
        val levelInfo = getCareerLevelInfo(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val storedLevel = prefs.getInt(KEY_LAST_CELEBRATED_LEVEL, 1).coerceAtLeast(1)
        if (levelInfo.level > storedLevel) {
            prefs.edit().putInt(KEY_LAST_CELEBRATED_LEVEL, levelInfo.level).apply()
            return CareerLevelUpEvent(
                previousLevel = storedLevel,
                newLevel = levelInfo.level,
                rankTitle = levelInfo.rankTitle,
                totalXp = levelInfo.totalXp
            )
        }
        return null
    }

    fun syncCareerLevelWatermark(
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ) {
        val levelInfo = getCareerLevelInfo(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val storedLevel = prefs.getInt(KEY_LAST_CELEBRATED_LEVEL, 1).coerceAtLeast(1)
        if (levelInfo.level > storedLevel) {
            prefs.edit().putInt(KEY_LAST_CELEBRATED_LEVEL, levelInfo.level).apply()
        }
    }

    fun getAchievements(
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ): List<AchievementBadge> {
        val stats = getCareerStats(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val persistedUnlocked = getUnlockedAchievementIds().toMutableSet()
        val claimedIds = getClaimedAchievementIds()
        var unlockSetChanged = false

        val evaluated = DEFINITIONS.map { def ->
            val rawProgress = progressForDefinition(def.id, stats)
            val thresholdMet = rawProgress >= def.progressTarget
            val isUnlocked = thresholdMet || persistedUnlocked.contains(def.id) || claimedIds.contains(def.id)
            if (isUnlocked && persistedUnlocked.add(def.id)) {
                unlockSetChanged = true
            }
            val displayProgress = if (isUnlocked) {
                maxOf(rawProgress, def.progressTarget)
            } else {
                rawProgress.coerceIn(0L, def.progressTarget)
            }
            AchievementBadge(
                id = def.id,
                title = def.title,
                description = def.description,
                icon = def.icon,
                tier = def.tier,
                rewardCoins = def.rewardCoins,
                progressCurrent = displayProgress,
                progressTarget = def.progressTarget,
                isUnlocked = isUnlocked,
                isClaimed = claimedIds.contains(def.id)
            )
        }

        if (unlockSetChanged) {
            prefs.edit().putStringSet(KEY_UNLOCKED_ACHIEVEMENT_IDS, persistedUnlocked).apply()
        }

        return evaluated.sortedWith(
            compareByDescending<AchievementBadge> { it.isReadyToClaim }
                .thenBy { it.isClaimed }
                .thenByDescending { it.progressFraction }
        )
    }

    fun claimAchievement(
        achievementId: String,
        highScore: Int = 0,
        bossesDefeated: Int = 0,
        dailyCompletedCount: Int = 0
    ): AchievementBadge? {
        val badges = getAchievements(
            highScore = highScore,
            bossesDefeated = bossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val target = badges.firstOrNull { it.id == achievementId } ?: return null
        if (!target.isUnlocked || target.isClaimed) return null

        val claimed = getClaimedAchievementIds().toMutableSet()
        claimed.add(achievementId)
        val unlocked = getUnlockedAchievementIds().toMutableSet()
        unlocked.add(achievementId)

        prefs.edit()
            .putStringSet(KEY_CLAIMED_ACHIEVEMENT_IDS, claimed)
            .putStringSet(KEY_UNLOCKED_ACHIEVEMENT_IDS, unlocked)
            .apply()

        return target.copy(isClaimed = true)
    }

    /**
     * Merges remote cloud stats and badge IDs cleanly:
     * - Cumulative counters use max(local, cloud)
     * - Unlocked and claimed IDs use set union
     * Returns true if local state holds unseen unlocks/claims or higher counters requiring cloud write-back.
     */
    fun reconcileWithCloud(
        cloudLifetimeMolesWhacked: Long,
        cloudLifetimeScore: Long,
        cloudBestMaxStreak: Long,
        cloudLifetimeBombsDetonated: Long,
        cloudUnlockedIds: Collection<String>,
        cloudClaimedIds: Collection<String>,
        resolvedHighScore: Int,
        resolvedBossesDefeated: Int,
        resolvedDailyCompletedCount: Int
    ): Boolean {
        val localMoles = getLifetimeMolesWhacked()
        val localScore = getLifetimeScore()
        val localStreak = getBestMaxStreak()
        val localBombs = getLifetimeBombsDetonated()

        val mergedMoles = maxOf(localMoles, cloudLifetimeMolesWhacked.coerceAtLeast(0L))
        val mergedScore = maxOf(localScore, cloudLifetimeScore.coerceAtLeast(0L))
        val mergedStreak = maxOf(localStreak, cloudBestMaxStreak.toInt().coerceAtLeast(0))
        val mergedBombs = maxOf(localBombs, cloudLifetimeBombsDetonated.toInt().coerceAtLeast(0))

        val cleanCloudUnlocked = cloudUnlockedIds.filter { it.isNotBlank() && it.length <= 64 }.toSet()
        val cleanCloudClaimed = cloudClaimedIds.filter { it.isNotBlank() && it.length <= 64 }.toSet()

        val mergedClaimed = (getClaimedAchievementIds() + cleanCloudClaimed).toSet()
        val mergedUnlocked = (getUnlockedAchievementIds() + cleanCloudUnlocked + mergedClaimed).toMutableSet()

        prefs.edit()
            .putLong(KEY_LIFETIME_MOLES_WHACKED, mergedMoles)
            .putLong(KEY_LIFETIME_SCORE, mergedScore)
            .putInt(KEY_BEST_MAX_STREAK, mergedStreak)
            .putInt(KEY_LIFETIME_BOMBS_DETONATED, mergedBombs)
            .putStringSet(KEY_UNLOCKED_ACHIEVEMENT_IDS, mergedUnlocked)
            .putStringSet(KEY_CLAIMED_ACHIEVEMENT_IDS, mergedClaimed)
            .apply()

        // Evaluate threshold-based unlocks from the merged stats and sync level watermark cleanly
        getAchievements(
            highScore = resolvedHighScore,
            bossesDefeated = resolvedBossesDefeated,
            dailyCompletedCount = resolvedDailyCompletedCount
        )
        syncCareerLevelWatermark(
            highScore = resolvedHighScore,
            bossesDefeated = resolvedBossesDefeated,
            dailyCompletedCount = resolvedDailyCompletedCount
        )

        val finalUnlocked = getUnlockedAchievementIds()
        val finalClaimed = getClaimedAchievementIds()

        return mergedMoles > cloudLifetimeMolesWhacked.coerceAtLeast(0L) ||
            mergedScore > cloudLifetimeScore.coerceAtLeast(0L) ||
            mergedStreak > cloudBestMaxStreak.toInt().coerceAtLeast(0) ||
            mergedBombs > cloudLifetimeBombsDetonated.toInt().coerceAtLeast(0) ||
            !cleanCloudUnlocked.containsAll(finalUnlocked) ||
            !cleanCloudClaimed.containsAll(finalClaimed)
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }

    private fun progressForDefinition(id: String, stats: CareerStatsSnapshot): Long = when (id) {
        ID_MOLE_WHACKS_100, ID_MOLE_WHACKS_500 -> stats.lifetimeMolesWhacked
        ID_STREAK_MASTER_10 -> stats.bestMaxStreak.toLong()
        ID_MILLIONAIRE -> stats.lifetimeScore
        ID_BOMB_SQUAD_10 -> stats.lifetimeBombsDetonated.toLong()
        ID_CENTURY_CLUB_10K -> stats.highScore.toLong()
        ID_BOSS_CONQUEROR_3 -> stats.bossesDefeated.toLong()
        ID_DAILY_DEVOTEE_7 -> stats.dailyCompletedCount.toLong()
        else -> 0L
    }
}

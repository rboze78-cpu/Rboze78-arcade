package com.example.data

import android.content.Context
import com.example.model.Difficulty
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TrophyMilestone(
    val id: String,
    val title: String,
    val targetDays: Int,
    val icon: String,
    val isUnlocked: Boolean,
    val colorHex: Long,
    val description: String,
    val progressCurrent: Int = 0,
    val progressMax: Int = 0
)

class DailyChallengeManager(context: Context) {
    private val prefs = context.getSharedPreferences("whack_a_peak_daily_db", Context.MODE_PRIVATE)
    private val KEY_COMPLETED_DATES = "completed_dates_set"
    private val KEY_BEST_STREAK = "best_daily_streak"
    private val KEY_UNLOCKED_TROPHIES = "unlocked_trophy_ids_set"
    private val KEY_DAILY_BEST_SCORE_PREFIX = "daily_best_score_"

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun getTodayDateStr(): String = dateFormat.format(Date())

    fun getCompletedDates(): Set<String> {
        return (prefs.getStringSet(KEY_COMPLETED_DATES, emptySet()) ?: emptySet()).toSet()
    }

    fun isDateCompleted(dateStr: String): Boolean {
        return getCompletedDates().contains(dateStr)
    }

    fun isTodayCompleted(): Boolean {
        return isDateCompleted(getTodayDateStr())
    }

    fun recordCompletion(dateStr: String = getTodayDateStr()): Boolean {
        val currentSet = getCompletedDates().toMutableSet()
        val isNewCompletion = currentSet.add(dateStr)
        if (isNewCompletion) {
            prefs.edit().putStringSet(KEY_COMPLETED_DATES, HashSet(currentSet)).apply()

            val currentStreak = calculateCurrentStreak(currentSet)
            val best = getBestStreak()
            if (currentStreak > best) {
                prefs.edit().putInt(KEY_BEST_STREAK, currentStreak).apply()
            }
        }
        return isNewCompletion
    }

    fun mergeCompletedDates(cloudDates: Set<String>): Set<String> {
        val sanitized = cloudDates.filter { it.isNotBlank() && it.length <= 64 }.toSet()
        val merged = HashSet(getCompletedDates() + sanitized)
        prefs.edit().putStringSet(KEY_COMPLETED_DATES, merged).apply()

        val currentStreak = calculateCurrentStreak(merged)
        val storedBest = prefs.getInt(KEY_BEST_STREAK, 0)
        if (currentStreak > storedBest) {
            prefs.edit().putInt(KEY_BEST_STREAK, currentStreak).apply()
        }
        return merged.toSet()
    }

    fun getCurrentStreak(): Int {
        return calculateCurrentStreak(getCompletedDates())
    }

    fun getBestStreak(): Int {
        val storedBest = prefs.getInt(KEY_BEST_STREAK, 0)
        val current = getCurrentStreak()
        return maxOf(storedBest, current)
    }

    fun setBestStreak(bestStreak: Int): Int {
        val resolved = maxOf(getBestStreak(), bestStreak.coerceAtLeast(0))
        prefs.edit().putInt(KEY_BEST_STREAK, resolved).apply()
        return resolved
    }

    fun getTotalCompleted(): Int {
        return getCompletedDates().size
    }

    fun getUnlockedTrophyIds(): Set<String> {
        return (prefs.getStringSet(KEY_UNLOCKED_TROPHIES, emptySet()) ?: emptySet()).toSet()
    }

    fun mergeUnlockedTrophyIds(trophyIds: Set<String>): Set<String> {
        val sanitized = trophyIds.filter { it.isNotBlank() && it.length <= 64 }.toSet()
        val merged = HashSet(getUnlockedTrophyIds() + sanitized)
        prefs.edit().putStringSet(KEY_UNLOCKED_TROPHIES, merged).apply()
        return merged.toSet()
    }

    fun resetToDefaults() {
        val editor = prefs.edit()
            .remove(KEY_COMPLETED_DATES)
            .remove(KEY_BEST_STREAK)
            .remove(KEY_UNLOCKED_TROPHIES)
        prefs.all.keys
            .filter { it.startsWith(KEY_DAILY_BEST_SCORE_PREFIX) }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    private fun calculateCurrentStreak(completedDates: Set<String>): Int {
        if (completedDates.isEmpty()) return 0

        val cal = Calendar.getInstance()
        val todayStr = dateFormat.format(cal.time)

        val checkCal = Calendar.getInstance()
        val todayDone = completedDates.contains(todayStr)

        if (!todayDone) {
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayStr = dateFormat.format(checkCal.time)
            if (!completedDates.contains(yesterdayStr)) {
                return 0
            }
        }

        var streak = 0
        while (true) {
            val dateStr = dateFormat.format(checkCal.time)
            if (completedDates.contains(dateStr)) {
                streak++
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    fun getMilestones(): List<TrophyMilestone> {
        val streak = getCurrentStreak()
        val bestStreak = getBestStreak()
        val maxStreak = maxOf(streak, bestStreak)
        val persistedTrophies = getUnlockedTrophyIds()

        val bronzeUnlocked = maxStreak >= 3 || persistedTrophies.contains("bronze")
        val silverUnlocked = maxStreak >= 7 || persistedTrophies.contains("silver")
        val goldUnlocked = maxStreak >= 14 || persistedTrophies.contains("gold")

        return listOf(
            TrophyMilestone(
                id = "bronze",
                title = "Bronze Trophy",
                targetDays = 3,
                icon = "🥉",
                isUnlocked = bronzeUnlocked,
                colorHex = 0xFFCD7F32,
                description = "3-Day Streak: Burrow Scout",
                progressCurrent = if (bronzeUnlocked) 3 else maxStreak.coerceAtMost(3),
                progressMax = 3
            ),
            TrophyMilestone(
                id = "silver",
                title = "Silver Trophy",
                targetDays = 7,
                icon = "🥈",
                isUnlocked = silverUnlocked,
                colorHex = 0xFFC0C0C0,
                description = "7-Day Streak: Peak Conqueror",
                progressCurrent = if (silverUnlocked) 7 else maxStreak.coerceAtMost(7),
                progressMax = 7
            ),
            TrophyMilestone(
                id = "gold",
                title = "Gold Trophy",
                targetDays = 14,
                icon = "🥇",
                isUnlocked = goldUnlocked,
                colorHex = 0xFFFFD700,
                description = "14-Day Streak: Mole Master Champion",
                progressCurrent = if (goldUnlocked) 14 else maxStreak.coerceAtMost(14),
                progressMax = 14
            )
        )
    }

    fun getAllProfileMilestones(coins: Int = 0, bossesDefeated: Int = 0): List<TrophyMilestone> {
        val dailyMilestones = getMilestones()
        val persistedTrophies = getUnlockedTrophyIds()
        val totalCompleted = getTotalCompleted()

        val bossSlayerUnlocked = bossesDefeated > 0 || persistedTrophies.contains("boss_slayer")
        val coinVaultUnlocked = coins >= 500 || persistedTrophies.contains("coin_vault")
        val dailyVeteranUnlocked = totalCompleted >= 10 || persistedTrophies.contains("daily_veteran")

        val allMilestones = dailyMilestones + listOf(
            TrophyMilestone(
                id = "boss_slayer",
                title = "King Vanquisher",
                targetDays = 1,
                icon = "👑",
                isUnlocked = bossSlayerUnlocked,
                colorHex = 0xFFAB47BC,
                description = "Defeat King Digsby III in Boss Rush",
                progressCurrent = if (bossSlayerUnlocked) 1 else bossesDefeated.coerceAtMost(1),
                progressMax = 1
            ),
            TrophyMilestone(
                id = "coin_vault",
                title = "Treasury Hoarder",
                targetDays = 500,
                icon = "💰",
                isUnlocked = coinVaultUnlocked,
                colorHex = 0xFFFFB300,
                description = "Stockpile 500+ Golden Coins",
                progressCurrent = if (coinVaultUnlocked) 500 else coins.coerceAtMost(500),
                progressMax = 500
            ),
            TrophyMilestone(
                id = "daily_veteran",
                title = "Daily Master",
                targetDays = 10,
                icon = "📅",
                isUnlocked = dailyVeteranUnlocked,
                colorHex = 0xFF29B6F6,
                description = "Complete 10 Total Daily Challenges",
                progressCurrent = if (dailyVeteranUnlocked) 10 else totalCompleted.coerceAtMost(10),
                progressMax = 10
            )
        )

        val newlyUnlocked = allMilestones.filter { it.isUnlocked }.map { it.id }.toSet()
        if (newlyUnlocked.isNotEmpty() && !persistedTrophies.containsAll(newlyUnlocked)) {
            mergeUnlockedTrophyIds(newlyUnlocked)
        }

        return allMilestones
    }

    fun getTodayLayoutName(): String {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "Sunken Citadel (Triple Crown)"
            Calendar.MONDAY -> "Mole Fortress (Castle)"
            Calendar.TUESDAY -> "Hourglass Burrow (Hourglass)"
            Calendar.WEDNESDAY -> "Pyramid Peaks (Triple Pyramids)"
            Calendar.THURSDAY -> "Volcano Crater (Ring)"
            Calendar.FRIDAY -> "Diamond Cavern (Diamond)"
            Calendar.SATURDAY -> "Grand Imperial Peaks (Curated Master)"
            else -> "Classic Tri-Peaks Challenge"
        }
    }

    /**
     * Generates a positive deterministic seed (>= 1) for a calendar date and difficulty
     * so all friends competing on the same Daily Challenge receive the identical board deal.
     */
    fun getDailyLayoutSeed(
        dateStr: String = getTodayDateStr(),
        difficulty: Difficulty = Difficulty.MEDIUM
    ): Long {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$dateStr|${difficulty.name}".toByteArray(Charsets.UTF_8))
        val rawLong = ByteBuffer.wrap(digest.copyOf(8)).long
        return (rawLong and Long.MAX_VALUE).coerceAtLeast(1L)
    }

    fun recordDailyBestScore(score: Int, dateStr: String = getTodayDateStr()): Int {
        val safeScore = score.coerceAtLeast(0)
        val key = "$KEY_DAILY_BEST_SCORE_PREFIX$dateStr"
        val currentBest = prefs.getInt(key, 0)
        val resolved = maxOf(currentBest, safeScore)
        if (resolved != currentBest || !prefs.contains(key)) {
            prefs.edit().putInt(key, resolved).apply()
        }
        return resolved
    }

    fun getDailyBestScore(dateStr: String = getTodayDateStr()): Int {
        return prefs.getInt("$KEY_DAILY_BEST_SCORE_PREFIX$dateStr", 0)
    }
}

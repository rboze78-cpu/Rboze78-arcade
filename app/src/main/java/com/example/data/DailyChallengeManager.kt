package com.example.data

import android.content.Context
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
    val description: String
)

class DailyChallengeManager(context: Context) {
    private val prefs = context.getSharedPreferences("whack_a_peak_daily_db", Context.MODE_PRIVATE)
    private val KEY_COMPLETED_DATES = "completed_dates_set"
    private val KEY_BEST_STREAK = "best_daily_streak"

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getTodayDateStr(): String = dateFormat.format(Date())

    fun getCompletedDates(): Set<String> {
        return prefs.getStringSet(KEY_COMPLETED_DATES, emptySet()) ?: emptySet()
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
            prefs.edit().putStringSet(KEY_COMPLETED_DATES, currentSet).apply()

            val currentStreak = calculateCurrentStreak(currentSet)
            val best = getBestStreak()
            if (currentStreak > best) {
                prefs.edit().putInt(KEY_BEST_STREAK, currentStreak).apply()
            }
        }
        return isNewCompletion
    }

    fun getCurrentStreak(): Int {
        return calculateCurrentStreak(getCompletedDates())
    }

    fun getBestStreak(): Int {
        val storedBest = prefs.getInt(KEY_BEST_STREAK, 0)
        val current = getCurrentStreak()
        return maxOf(storedBest, current)
    }

    fun getTotalCompleted(): Int {
        return getCompletedDates().size
    }

    private fun calculateCurrentStreak(completedDates: Set<String>): Int {
        if (completedDates.isEmpty()) return 0

        val cal = Calendar.getInstance()
        val todayStr = dateFormat.format(cal.time)

        // If today is completed, streak starts today; if not, check if yesterday was completed
        var checkCal = Calendar.getInstance()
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

        return listOf(
            TrophyMilestone(
                id = "bronze",
                title = "Bronze Trophy",
                targetDays = 3,
                icon = "🥉",
                isUnlocked = maxStreak >= 3,
                colorHex = 0xFFCD7F32,
                description = "3-Day Streak: Burrow Scout"
            ),
            TrophyMilestone(
                id = "silver",
                title = "Silver Trophy",
                targetDays = 7,
                icon = "🥈",
                isUnlocked = maxStreak >= 7,
                colorHex = 0xFFC0C0C0,
                description = "7-Day Streak: Peak Conqueror"
            ),
            TrophyMilestone(
                id = "gold",
                title = "Gold Trophy",
                targetDays = 14,
                icon = "🥇",
                isUnlocked = maxStreak >= 14,
                colorHex = 0xFFFFD700,
                description = "14-Day Streak: Mole Master Champion"
            )
        )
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
}

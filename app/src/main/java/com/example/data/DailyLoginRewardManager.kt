package com.example.data

import android.content.Context
import com.example.model.DailyLoginRewardDay
import com.example.model.DailyLoginRewardStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DailyLoginRewardManager(context: Context) {
    private val prefs = context.getSharedPreferences("whack_a_peak_daily_login_db", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_CLAIM_DATE = "last_claim_date_str"
        private const val KEY_CONSECUTIVE_DAYS = "consecutive_login_days"
        private const val KEY_TOTAL_LOGIN_CLAIMS = "total_login_claims"

        // Reward amounts for Day 1 through Day 7
        val REWARD_SCHEDULE = listOf(
            DailyRewardSpec(day = 1, coins = 50, bonus = null),
            DailyRewardSpec(day = 2, coins = 80, bonus = null),
            DailyRewardSpec(day = 3, coins = 120, bonus = "↩ +1 Undo"),
            DailyRewardSpec(day = 4, coins = 180, bonus = null),
            DailyRewardSpec(day = 5, coins = 250, bonus = "👁️ +1 Peek"),
            DailyRewardSpec(day = 6, coins = 350, bonus = null),
            DailyRewardSpec(day = 7, coins = 500, bonus = "★ +1 Wild Card 👑")
        )

        data class DailyRewardSpec(
            val day: Int,
            val coins: Int,
            val bonus: String?
        )
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getTodayDateStr(): String = dateFormat.format(Date())

    fun getYesterdayDateStr(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return dateFormat.format(cal.time)
    }

    fun getLastClaimDate(): String? = prefs.getString(KEY_LAST_CLAIM_DATE, null)

    fun getConsecutiveDays(): Int {
        val lastClaim = getLastClaimDate() ?: return 1
        val today = getTodayDateStr()
        val yesterday = getYesterdayDateStr()

        val storedDays = prefs.getInt(KEY_CONSECUTIVE_DAYS, 1)

        return when (lastClaim) {
            today -> storedDays
            yesterday -> storedDays
            else -> {
                // Streak was broken if more than 1 day missed
                1
            }
        }
    }

    fun isClaimedToday(): Boolean {
        val lastClaim = getLastClaimDate()
        return lastClaim != null && lastClaim == getTodayDateStr()
    }

    fun getTotalClaims(): Int = prefs.getInt(KEY_TOTAL_LOGIN_CLAIMS, 0)

    /**
     * Computes the current status of the 7-day calendar.
     */
    fun getRewardStatus(): DailyLoginRewardStatus {
        val today = getTodayDateStr()
        val yesterday = getYesterdayDateStr()
        val lastClaim = getLastClaimDate()

        var currentDays = prefs.getInt(KEY_CONSECUTIVE_DAYS, 1)
        if (lastClaim != null && lastClaim != today && lastClaim != yesterday) {
            // Gap > 1 day resets cycle
            currentDays = 1
        }

        val claimedToday = (lastClaim == today)
        // If claimed today, active day is currentDays (1..7).
        // If not claimed today, if last claimed yesterday, the pending claim day is next in sequence.
        // Cycle wraps 1..7
        val activeDayIndex = if (claimedToday) {
            ((currentDays - 1) % 7) + 1
        } else {
            if (lastClaim == yesterday) {
                (currentDays % 7) + 1
            } else {
                1
            }
        }

        val daysList = REWARD_SCHEDULE.map { spec ->
            val isClaimed = if (claimedToday) {
                spec.day <= activeDayIndex
            } else {
                // Not claimed today yet; previous days in the current cycle were claimed
                if (lastClaim == yesterday) {
                    spec.day < activeDayIndex
                } else {
                    false
                }
            }

            val isCurrent = (spec.day == activeDayIndex)
            val isLocked = if (claimedToday) {
                spec.day > activeDayIndex
            } else {
                spec.day != activeDayIndex
            }

            DailyLoginRewardDay(
                dayNumber = spec.day,
                coinsReward = spec.coins,
                bonusPowerUp = spec.bonus,
                isClaimed = isClaimed,
                isCurrentDay = isCurrent,
                isLocked = isLocked
            )
        }

        val currentSpec = REWARD_SCHEDULE.firstOrNull { it.day == activeDayIndex } ?: REWARD_SCHEDULE[0]

        return DailyLoginRewardStatus(
            consecutiveDays = if (claimedToday) currentDays else if (lastClaim == yesterday) currentDays + 1 else 1,
            isClaimedToday = claimedToday,
            days = daysList,
            nextRewardCoins = currentSpec.coins,
            bonusPowerUpSummary = currentSpec.bonus
        )
    }

    /**
     * Claims today's daily login reward.
     * Returns the claimed spec (coins and optional bonus) if successful, or null if already claimed today.
     */
    fun claimTodayReward(): DailyRewardSpec? {
        if (isClaimedToday()) return null

        val today = getTodayDateStr()
        val yesterday = getYesterdayDateStr()
        val lastClaim = getLastClaimDate()

        val prevStreak = prefs.getInt(KEY_CONSECUTIVE_DAYS, 0)
        val newStreak = if (lastClaim == yesterday) {
            prevStreak + 1
        } else {
            1
        }

        val dayInCycle = ((newStreak - 1) % 7) + 1
        val rewardSpec = REWARD_SCHEDULE.firstOrNull { it.day == dayInCycle } ?: REWARD_SCHEDULE[0]

        prefs.edit()
            .putString(KEY_LAST_CLAIM_DATE, today)
            .putInt(KEY_CONSECUTIVE_DAYS, newStreak)
            .putInt(KEY_TOTAL_LOGIN_CLAIMS, getTotalClaims() + 1)
            .apply()

        return rewardSpec
    }

    fun resetForTesting() {
        prefs.edit().clear().apply()
    }
}

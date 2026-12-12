package com.example.data

import android.content.Context
import com.example.model.DailyStreakBonusStatus
import com.example.model.FirstWhackBonusAward
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Tracks consecutive calendar-day logins automatically and computes a cumulative
 * coin multiplier (1x up to 5x) awarded on the player's first valid Whack of the day.
 */
class DailyLoginStreakManager(
    context: Context,
    private val dateProvider: () -> Date = { Date() }
) {
    private val prefs = context.getSharedPreferences("whack_a_peak_daily_streak_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_LOGIN_DATE = "last_login_date_str"
        private const val KEY_CONSECUTIVE_DAYS = "consecutive_login_days"
        private const val KEY_LAST_FIRST_WHACK_CLAIM_DATE = "last_first_whack_claim_date_str"
        private const val KEY_LAST_FIRST_WHACK_AWARDED_COINS = "last_first_whack_awarded_coins"

        const val BASE_FIRST_WHACK_COINS = 15
        const val MAX_MULTIPLIER = 5
    }

    private fun dateFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun todayDateStr(): String = dateFormat().format(dateProvider())

    private fun yesterdayDateStr(): String {
        val cal = Calendar.getInstance().apply {
            time = dateProvider()
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return dateFormat().format(cal.time)
    }

    /**
     * Records today's login once per calendar day. Consecutive-day logins increment the streak;
     * gaps longer than 1 day reset the streak back to Day 1.
     */
    fun recordLoginIfNeeded(): DailyStreakBonusStatus {
        val today = todayDateStr()
        val yesterday = yesterdayDateStr()
        val lastLogin = prefs.getString(KEY_LAST_LOGIN_DATE, null)
        val storedDays = prefs.getInt(KEY_CONSECUTIVE_DAYS, 0)

        val resolvedDays = when (lastLogin) {
            today -> storedDays.coerceAtLeast(1)
            yesterday -> storedDays.coerceAtLeast(1) + 1
            else -> 1
        }

        if (lastLogin != today || storedDays != resolvedDays) {
            val editor = prefs.edit()
                .putString(KEY_LAST_LOGIN_DATE, today)
                .putInt(KEY_CONSECUTIVE_DAYS, resolvedDays)
            if (prefs.getString(KEY_LAST_FIRST_WHACK_CLAIM_DATE, null) != today) {
                editor.putInt(KEY_LAST_FIRST_WHACK_AWARDED_COINS, 0)
            }
            editor.apply()
        }

        return getStatus()
    }

    fun getStatus(): DailyStreakBonusStatus {
        val today = todayDateStr()
        val yesterday = yesterdayDateStr()
        val lastLogin = prefs.getString(KEY_LAST_LOGIN_DATE, null)
        val storedDays = prefs.getInt(KEY_CONSECUTIVE_DAYS, 1).coerceAtLeast(1)

        val activeDays = when (lastLogin) {
            today -> storedDays
            yesterday -> storedDays + 1
            else -> 1
        }

        val multiplier = activeDays.coerceIn(1, MAX_MULTIPLIER)
        val potentialCoins = BASE_FIRST_WHACK_COINS * multiplier
        val claimedToday = prefs.getString(KEY_LAST_FIRST_WHACK_CLAIM_DATE, null) == today
        val awardedToday = if (claimedToday) {
            prefs.getInt(KEY_LAST_FIRST_WHACK_AWARDED_COINS, potentialCoins)
        } else {
            0
        }

        return DailyStreakBonusStatus(
            consecutiveDays = activeDays,
            coinMultiplier = multiplier,
            isGlowing = activeDays >= 2,
            baseCoins = BASE_FIRST_WHACK_COINS,
            potentialBonusCoins = potentialCoins,
            isFirstWhackBonusAvailableToday = !claimedToday,
            lastAwardedCoinsToday = awardedToday
        )
    }

    /**
     * Awards the cumulative first-whack coin bonus once per calendar day.
     * Returns null if today's first-whack multiplier was already awarded.
     */
    fun claimFirstWhackBonusIfEligible(): FirstWhackBonusAward? {
        val status = recordLoginIfNeeded()
        if (!status.isFirstWhackBonusAvailableToday) return null

        val today = todayDateStr()
        prefs.edit()
            .putString(KEY_LAST_FIRST_WHACK_CLAIM_DATE, today)
            .putInt(KEY_LAST_FIRST_WHACK_AWARDED_COINS, status.potentialBonusCoins)
            .apply()

        return FirstWhackBonusAward(
            consecutiveDays = status.consecutiveDays,
            multiplier = status.coinMultiplier,
            coinsAwarded = status.potentialBonusCoins
        )
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }
}

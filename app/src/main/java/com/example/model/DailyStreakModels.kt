package com.example.model

/**
 * Status of the player's automatic consecutive-day login streak and its
 * cumulative coin multiplier applied to the first valid Whack of the day.
 */
data class DailyStreakBonusStatus(
    val consecutiveDays: Int = 1,
    val coinMultiplier: Int = 1,
    val isGlowing: Boolean = false,
    val baseCoins: Int = 15,
    val potentialBonusCoins: Int = 15,
    val isFirstWhackBonusAvailableToday: Boolean = true,
    val lastAwardedCoinsToday: Int = 0
)

data class FirstWhackBonusAward(
    val consecutiveDays: Int,
    val multiplier: Int,
    val coinsAwarded: Int
)

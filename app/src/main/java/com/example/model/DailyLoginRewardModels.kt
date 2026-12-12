package com.example.model

data class DailyLoginRewardDay(
    val dayNumber: Int,           // 1 to 7
    val coinsReward: Int,         // e.g. 50, 80, 120, 180, 250, 350, 500
    val bonusPowerUp: String? = null, // e.g. "★ Wild Mallet" on Day 7
    val isClaimed: Boolean = false,
    val isCurrentDay: Boolean = false,
    val isLocked: Boolean = true
)

data class DailyLoginRewardStatus(
    val consecutiveDays: Int = 1,
    val isClaimedToday: Boolean = false,
    val days: List<DailyLoginRewardDay> = emptyList(),
    val nextRewardCoins: Int = 50,
    val bonusPowerUpSummary: String? = null
)

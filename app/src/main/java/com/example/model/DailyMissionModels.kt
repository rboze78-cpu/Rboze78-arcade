package com.example.model

enum class MissionRewardType(val displayName: String, val badge: String) {
    COINS("Coins", "🪙"),
    WILD_MALLET_CHARGE("Wild Mallet 100%", "★"),
    EXTRA_LIFE("+1 Extra Life", "❤️"),
    PEEK_CHARGE("Periscope Peek 100%", "👁️"),
    FREE_RE_DEAL("+1 Stock Re-Deal", "🔄")
}

enum class MissionType {
    SPEED_CLEAR_10S,       // "Clear 5 cards in 10 seconds"
    USE_JOKERS,            // "Use 2 Jokers in one game"
    COMBO_STREAK,          // "Achieve a 5x Combo Streak"
    CLEAR_ALL_PEAKS,       // "Clear all 3 Peaks in one game"
    DETONATE_BOMBS,        // "Detonate 2 Bombs"
    DAILY_WHACKS           // "Whack 20 total cards today"
}

data class DailyMission(
    val id: String,
    val type: MissionType,
    val title: String,
    val description: String,
    val target: Int,
    val currentProgress: Int,
    val isCompleted: Boolean,
    val isClaimed: Boolean,
    val rewardType: MissionRewardType,
    val rewardAmount: Int,
    val iconEmoji: String
) {
    val progressPercent: Float
        get() = if (target > 0) (currentProgress.toFloat() / target).coerceIn(0f, 1f) else 1f
}

data class PowerUpShopItem(
    val rewardType: MissionRewardType,
    val title: String,
    val costCoins: Int,
    val description: String,
    val icon: String
)

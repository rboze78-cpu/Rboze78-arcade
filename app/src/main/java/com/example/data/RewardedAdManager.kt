package com.example.data

import android.content.Context
import android.content.SharedPreferences

enum class AdPlacement(
    val title: String,
    val rewardDescription: String,
    val cooldownSeconds: Long
) {
    FREE_COINS_REFILL(
        title = "Bonus Coin Stash",
        rewardDescription = "+150 Free Coins",
        cooldownSeconds = 90L // 1.5 minutes cooldown between free refills
    ),
    SECOND_CHANCE_HEART(
        title = "Second Chance Revive",
        rewardDescription = "+1 Extra Heart & Resume Game",
        cooldownSeconds = 0L // Available whenever lives run out
    )
}

data class RewardedAdResult(
    val placement: AdPlacement,
    val coinsEarned: Int = 0,
    val livesRestored: Int = 0
)

class RewardedAdManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    companion object {
        private const val PREFS_NAME = "whack_rewarded_ads_prefs"
        private const val KEY_LAST_COIN_AD_TIME = "last_coin_ad_timestamp"
        private const val KEY_TOTAL_ADS_WATCHED = "total_ads_watched_count"
        const val FREE_COINS_REWARD = 150
    }

    fun canWatchAd(placement: AdPlacement): Boolean {
        return when (placement) {
            AdPlacement.FREE_COINS_REFILL -> {
                val lastTime = prefs.getLong(KEY_LAST_COIN_AD_TIME, 0L)
                val elapsed = (System.currentTimeMillis() - lastTime) / 1000L
                elapsed >= placement.cooldownSeconds
            }
            AdPlacement.SECOND_CHANCE_HEART -> true
        }
    }

    fun getRemainingCooldownSeconds(placement: AdPlacement): Long {
        if (placement == AdPlacement.SECOND_CHANCE_HEART) return 0L
        val lastTime = prefs.getLong(KEY_LAST_COIN_AD_TIME, 0L)
        val elapsed = (System.currentTimeMillis() - lastTime) / 1000L
        val remaining = placement.cooldownSeconds - elapsed
        return if (remaining > 0L) remaining else 0L
    }

    fun recordAdWatched(placement: AdPlacement): RewardedAdResult {
        val currentCount = prefs.getInt(KEY_TOTAL_ADS_WATCHED, 0)
        val editor = prefs.edit().putInt(KEY_TOTAL_ADS_WATCHED, currentCount + 1)
        if (placement == AdPlacement.FREE_COINS_REFILL) {
            editor.putLong(KEY_LAST_COIN_AD_TIME, System.currentTimeMillis())
        }
        editor.apply()

        return when (placement) {
            AdPlacement.FREE_COINS_REFILL -> RewardedAdResult(
                placement = placement,
                coinsEarned = FREE_COINS_REWARD,
                livesRestored = 0
            )
            AdPlacement.SECOND_CHANCE_HEART -> RewardedAdResult(
                placement = placement,
                coinsEarned = 0,
                livesRestored = 1
            )
        }
    }

    fun getTotalAdsWatched(): Int {
        return prefs.getInt(KEY_TOTAL_ADS_WATCHED, 0)
    }

    fun resetCooldownsForTesting() {
        prefs.edit().clear().apply()
    }
}

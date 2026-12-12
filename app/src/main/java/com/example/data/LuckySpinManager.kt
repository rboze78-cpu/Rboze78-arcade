package com.example.data

import android.content.Context
import com.example.model.LuckySpinCatalog
import com.example.model.LuckySpinResult
import com.example.model.LuckySpinSegment
import com.example.model.LuckySpinStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tracks once-per-day Lucky Spin availability and performs weighted wheel draws.
 */
class LuckySpinManager(
    context: Context,
    private val dateProvider: () -> Date = { Date() },
    private val randomProvider: (Int) -> Int = { bound -> kotlin.random.Random.nextInt(bound) }
) {
    private val prefs = context.getSharedPreferences("whack_a_peak_lucky_spin_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_SPIN_DATE = "last_spin_date_str"
        private const val KEY_TOTAL_SPINS = "total_spins_count"
        private const val KEY_LAST_REWARD_SUMMARY = "last_reward_summary"
        private const val KEY_LAST_REWARD_EMOJI = "last_reward_emoji"
    }

    private fun todayDateStr(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(dateProvider())
    }

    fun canSpinToday(): Boolean {
        val lastDate = prefs.getString(KEY_LAST_SPIN_DATE, null)
        return lastDate != todayDateStr()
    }

    fun getStatus(): LuckySpinStatus {
        val lastDate = prefs.getString(KEY_LAST_SPIN_DATE, null)
        val today = todayDateStr()
        return LuckySpinStatus(
            canSpinToday = lastDate != today,
            lastSpinDate = lastDate,
            totalSpinsCount = prefs.getInt(KEY_TOTAL_SPINS, 0),
            lastRewardSummary = prefs.getString(KEY_LAST_REWARD_SUMMARY, null),
            lastRewardEmoji = prefs.getString(KEY_LAST_REWARD_EMOJI, null)
        )
    }

    /**
     * Spins the wheel once for today's date, returning null if already spun today.
     */
    fun spinOnce(): LuckySpinResult? {
        if (!canSpinToday()) return null

        val segment = pickWeightedSegment()
        val today = todayDateStr()
        val totalSpins = prefs.getInt(KEY_TOTAL_SPINS, 0) + 1
        val summary = segment.rewardHeadline()

        prefs.edit()
            .putString(KEY_LAST_SPIN_DATE, today)
            .putInt(KEY_TOTAL_SPINS, totalSpins)
            .putString(KEY_LAST_REWARD_SUMMARY, summary)
            .putString(KEY_LAST_REWARD_EMOJI, segment.iconEmoji)
            .apply()

        return LuckySpinResult(
            segment = segment,
            spinDateStr = today,
            totalSpinsCount = totalSpins
        )
    }

    private fun pickWeightedSegment(): LuckySpinSegment {
        val segments = LuckySpinCatalog.SEGMENTS
        val totalWeight = segments.sumOf { it.weight }.coerceAtLeast(1)
        val roll = randomProvider(totalWeight).coerceIn(0, totalWeight - 1)
        var cumulative = 0
        for (segment in segments) {
            cumulative += segment.weight
            if (roll < cumulative) {
                return segment
            }
        }
        return segments.first()
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }
}

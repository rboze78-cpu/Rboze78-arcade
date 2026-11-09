package com.example.data

import android.content.Context
import com.example.model.DailyMission
import com.example.model.MissionRewardType
import com.example.model.MissionType
import com.example.model.PowerUpShopItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DailyMissionManager(context: Context) {
    private val prefs = context.getSharedPreferences("whack_a_peak_missions_db", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_COINS = "player_coins"
        private const val DEFAULT_STARTING_COINS = 100

        val SHOP_ITEMS = listOf(
            PowerUpShopItem(
                rewardType = MissionRewardType.WILD_MALLET_CHARGE,
                title = "Wild Mallet Charge",
                costCoins = 150,
                description = "Instantly fills your Golden Mallet to 100% to whack any card!",
                icon = "★"
            ),
            PowerUpShopItem(
                rewardType = MissionRewardType.EXTRA_LIFE,
                title = "Extra Heart Refill",
                costCoins = 200,
                description = "Restore +1 lost heart to keep playing your run!",
                icon = "❤️"
            ),
            PowerUpShopItem(
                rewardType = MissionRewardType.PEEK_CHARGE,
                title = "Periscope Peek Charge",
                costCoins = 100,
                description = "Fills your periscope meter to peek at the next stock card!",
                icon = "👁️"
            ),
            PowerUpShopItem(
                rewardType = MissionRewardType.FREE_RE_DEAL,
                title = "Stock Re-Deal Bonus",
                costCoins = 150,
                description = "Adds +1 extra stock re-deal to cycle cards again!",
                icon = "🔄"
            )
        )
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getTodayDateStr(): String = dateFormat.format(Date())

    fun getCoins(): Int {
        if (!prefs.contains(KEY_COINS)) {
            prefs.edit().putInt(KEY_COINS, DEFAULT_STARTING_COINS).apply()
            return DEFAULT_STARTING_COINS
        }
        return prefs.getInt(KEY_COINS, DEFAULT_STARTING_COINS)
    }

    fun addCoins(amount: Int): Int {
        val newBalance = getCoins() + amount
        prefs.edit().putInt(KEY_COINS, newBalance).apply()
        return newBalance
    }

    fun spendCoins(cost: Int): Boolean {
        val current = getCoins()
        if (current >= cost) {
            prefs.edit().putInt(KEY_COINS, current - cost).apply()
            return true
        }
        return false
    }

    fun getDailyMissions(dateStr: String = getTodayDateStr()): List<DailyMission> {
        val cal = Calendar.getInstance()
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)

        // Mission 1: Speed Whacker (Clear 5 cards in 10 seconds)
        val m1 = buildMission(
            id = "mission_speed_clear_$dateStr",
            type = MissionType.SPEED_CLEAR_10S,
            title = "Speed Whacker",
            description = "Clear 5 cards in 10 seconds",
            target = 5,
            rewardType = MissionRewardType.COINS,
            rewardAmount = 250,
            iconEmoji = "⚡"
        )

        // Mission 2: Wild Trickster (Use 2 Jokers in one game)
        val m2 = buildMission(
            id = "mission_use_jokers_$dateStr",
            type = MissionType.USE_JOKERS,
            title = "Wild Trickster",
            description = "Use 2 Jokers in one game",
            target = 2,
            rewardType = MissionRewardType.WILD_MALLET_CHARGE,
            rewardAmount = 1,
            iconEmoji = "★"
        )

        // Mission 3: Daily rotating goal based on day of year
        val m3 = when (dayOfYear % 3) {
            0 -> buildMission(
                id = "mission_combo_streak_$dateStr",
                type = MissionType.COMBO_STREAK,
                title = "Streak Master",
                description = "Achieve a 5x Combo Streak",
                target = 5,
                rewardType = MissionRewardType.COINS,
                rewardAmount = 300,
                iconEmoji = "🔥"
            )
            1 -> buildMission(
                id = "mission_bombs_$dateStr",
                type = MissionType.DETONATE_BOMBS,
                title = "Bomb Squad",
                description = "Detonate 2 Bombs",
                target = 2,
                rewardType = MissionRewardType.EXTRA_LIFE,
                rewardAmount = 1,
                iconEmoji = "💥"
            )
            else -> buildMission(
                id = "mission_all_peaks_$dateStr",
                type = MissionType.CLEAR_ALL_PEAKS,
                title = "Peak Conqueror",
                description = "Clear all 3 Peaks in one game",
                target = 3,
                rewardType = MissionRewardType.COINS,
                rewardAmount = 350,
                iconEmoji = "⛰️"
            )
        }

        // Mission 4: Daily Grinder (Whack 20 total cards today)
        val m4 = buildMission(
            id = "mission_daily_whacks_$dateStr",
            type = MissionType.DAILY_WHACKS,
            title = "Mole Hunter",
            description = "Whack 20 total cards today",
            target = 20,
            rewardType = MissionRewardType.COINS,
            rewardAmount = 150,
            iconEmoji = "🎴"
        )

        return listOf(m1, m2, m3, m4)
    }

    private fun buildMission(
        id: String,
        type: MissionType,
        title: String,
        description: String,
        target: Int,
        rewardType: MissionRewardType,
        rewardAmount: Int,
        iconEmoji: String
    ): DailyMission {
        val progress = prefs.getInt("progress_$id", 0)
        val claimed = prefs.getBoolean("claimed_$id", false)
        val isCompleted = progress >= target
        return DailyMission(
            id = id,
            type = type,
            title = title,
            description = description,
            target = target,
            currentProgress = progress,
            isCompleted = isCompleted,
            isClaimed = claimed,
            rewardType = rewardType,
            rewardAmount = rewardAmount,
            iconEmoji = iconEmoji
        )
    }

    /**
     * Updates mission progress for a specific mission type.
     * @param isAbsolute if true, sets progress to max(existing, value). If false, adds value to existing progress.
     * Returns true if any mission was newly completed by this update.
     */
    fun updateProgress(
        type: MissionType,
        value: Int,
        isAbsolute: Boolean = false,
        dateStr: String = getTodayDateStr()
    ): Pair<List<DailyMission>, List<DailyMission>> {
        val missions = getDailyMissions(dateStr)
        val newlyCompleted = mutableListOf<DailyMission>()

        for (mission in missions) {
            if (mission.type == type && !mission.isCompleted) {
                val current = prefs.getInt("progress_${mission.id}", 0)
                val updated = if (isAbsolute) {
                    maxOf(current, value).coerceAtMost(mission.target)
                } else {
                    (current + value).coerceAtMost(mission.target)
                }
                prefs.edit().putInt("progress_${mission.id}", updated).apply()

                if (updated >= mission.target && current < mission.target) {
                    newlyCompleted.add(mission.copy(currentProgress = updated, isCompleted = true))
                }
            }
        }

        return Pair(getDailyMissions(dateStr), newlyCompleted)
    }

    fun claimMission(missionId: String): DailyMission? {
        val missions = getDailyMissions()
        val target = missions.find { it.id == missionId } ?: return null

        if (target.isCompleted && !target.isClaimed) {
            prefs.edit().putBoolean("claimed_$missionId", true).apply()
            if (target.rewardType == MissionRewardType.COINS) {
                addCoins(target.rewardAmount)
            }
            return target.copy(isClaimed = true)
        }
        return null
    }

    fun hasUnclaimedMissions(): Boolean {
        return getDailyMissions().any { it.isCompleted && !it.isClaimed }
    }

    fun getUnclaimedCount(): Int {
        return getDailyMissions().count { it.isCompleted && !it.isClaimed }
    }

    fun resetDailyProgressForTesting(dateStr: String = getTodayDateStr()) {
        val missions = getDailyMissions(dateStr)
        val editor = prefs.edit()
        for (m in missions) {
            editor.remove("progress_${m.id}")
            editor.remove("claimed_${m.id}")
        }
        editor.apply()
    }
}

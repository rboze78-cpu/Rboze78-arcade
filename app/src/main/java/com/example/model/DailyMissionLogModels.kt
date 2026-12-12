package com.example.model

enum class DailyMissionLogTaskType(val label: String) {
    CLEAR_BOMB_MOLES("Bomb Demolition"),
    REACH_COMBO_STREAK("Combo Mastery"),
    WHACK_GOLDEN_MOLES("Golden Hunt"),
    PLAY_JOKER_WILDS("Wild Magic"),
    WHACK_TOTAL_MOLES("Burrow Sweep"),
    CLEAR_PEAKS("Peak Conqueror"),
    WIN_ROUNDS("Crown Victory")
}

data class DailyMissionLogTemplate(
    val id: String,
    val taskType: DailyMissionLogTaskType,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val target: Int,
    val rewardCoins: Int
)

data class DailyMissionLogEntry(
    val id: String,
    val taskType: DailyMissionLogTaskType,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val target: Int,
    val currentProgress: Int,
    val rewardCoins: Int,
    val isClaimed: Boolean
) {
    val isCompleted: Boolean
        get() = currentProgress >= target

    val isReadyToClaim: Boolean
        get() = isCompleted && !isClaimed

    val progressFraction: Float
        get() = if (target <= 0) 1f else (currentProgress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

object DailyMissionLogCatalog {
    val ALL_TASKS: List<DailyMissionLogTemplate> = listOf(
        DailyMissionLogTemplate(
            id = "log_bomb_5",
            taskType = DailyMissionLogTaskType.CLEAR_BOMB_MOLES,
            title = "Clear 5 Bomb moles",
            description = "Detonate 5 Bomb moles on the peaks today.",
            iconEmoji = "💣",
            target = 5,
            rewardCoins = 220
        ),
        DailyMissionLogTemplate(
            id = "log_combo_7",
            taskType = DailyMissionLogTaskType.REACH_COMBO_STREAK,
            title = "Reach a 7-combo",
            description = "Chain a 7-card combo streak in a single run.",
            iconEmoji = "🔥",
            target = 7,
            rewardCoins = 250
        ),
        DailyMissionLogTemplate(
            id = "log_golden_2",
            taskType = DailyMissionLogTaskType.WHACK_GOLDEN_MOLES,
            title = "Whack 2 Golden moles",
            description = "Capture 2 Golden Treasure moles today.",
            iconEmoji = "🪙",
            target = 2,
            rewardCoins = 230
        ),
        DailyMissionLogTemplate(
            id = "log_joker_3",
            taskType = DailyMissionLogTaskType.PLAY_JOKER_WILDS,
            title = "Play 3 Joker wilds",
            description = "Use 3 Joker cards or Golden Mallets today.",
            iconEmoji = "🃏",
            target = 3,
            rewardCoins = 190
        ),
        DailyMissionLogTemplate(
            id = "log_whack_30",
            taskType = DailyMissionLogTaskType.WHACK_TOTAL_MOLES,
            title = "Whack 30 burrow moles",
            description = "Clear 30 exposed mole cards across any mode.",
            iconEmoji = "🔨",
            target = 30,
            rewardCoins = 180
        ),
        DailyMissionLogTemplate(
            id = "log_peaks_3",
            taskType = DailyMissionLogTaskType.CLEAR_PEAKS,
            title = "Clear 3 Peaks",
            description = "Reach and clear 3 Tri-Peaks summits today.",
            iconEmoji = "⛰️",
            target = 3,
            rewardCoins = 210
        ),
        DailyMissionLogTemplate(
            id = "log_win_1",
            taskType = DailyMissionLogTaskType.WIN_ROUNDS,
            title = "Win a Tri-Peaks round",
            description = "Clear a full board or Boss Rush gauntlet today.",
            iconEmoji = "👑",
            target = 1,
            rewardCoins = 260
        ),
        DailyMissionLogTemplate(
            id = "log_bomb_3",
            taskType = DailyMissionLogTaskType.CLEAR_BOMB_MOLES,
            title = "Clear 3 Bomb moles",
            description = "Set off 3 Bomb moles to blast nearby cards.",
            iconEmoji = "💥",
            target = 3,
            rewardCoins = 150
        ),
        DailyMissionLogTemplate(
            id = "log_combo_5",
            taskType = DailyMissionLogTaskType.REACH_COMBO_STREAK,
            title = "Reach a 5-combo",
            description = "Hit a 5-card combo frenzy during any match.",
            iconEmoji = "⚡",
            target = 5,
            rewardCoins = 170
        )
    )

    private val BY_ID: Map<String, DailyMissionLogTemplate> = ALL_TASKS.associateBy { it.id }

    fun findById(id: String): DailyMissionLogTemplate? = BY_ID[id]

    /**
     * Deterministically selects 3 randomized tasks with distinct task categories for a given date.
     */
    fun selectDailyTaskIds(dateStr: String): List<String> {
        val seed = dateStr.fold(0x5A17C0DE1234L) { acc, ch ->
            (acc * 31L) + ch.code.toLong()
        }
        val shuffled = ALL_TASKS.shuffled(kotlin.random.Random(seed))
        val picked = mutableListOf<DailyMissionLogTemplate>()
        val usedTypes = mutableSetOf<DailyMissionLogTaskType>()
        for (candidate in shuffled) {
            if (usedTypes.add(candidate.taskType)) {
                picked.add(candidate)
                if (picked.size == 3) break
            }
        }
        return picked.map { it.id }
    }

    fun encodeCloudEntry(taskId: String, progress: Int, isClaimed: Boolean): String {
        val safeProgress = progress.coerceAtLeast(0)
        val claimedFlag = if (isClaimed) 1 else 0
        return "$taskId|$safeProgress|$claimedFlag"
    }

    data class DecodedCloudEntry(
        val taskId: String,
        val progress: Int,
        val isClaimed: Boolean
    )

    fun decodeCloudEntry(raw: String): DecodedCloudEntry? {
        val parts = raw.trim().split("|")
        if (parts.size != 3) return null
        val id = parts[0].trim()
        if (findById(id) == null) return null
        val progress = parts[1].trim().toIntOrNull()?.coerceAtLeast(0) ?: return null
        val claimed = parts[2].trim() == "1" || parts[2].trim().equals("true", ignoreCase = true)
        return DecodedCloudEntry(id, progress, claimed)
    }
}

package com.example.data

import android.content.Context
import com.example.model.DailyMissionLogCatalog
import com.example.model.DailyMissionLogEntry
import com.example.model.DailyMissionLogTaskType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages the Profile's Daily Mission Log:
 * - Assigns 3 randomized distinct tasks per calendar day (persisted by date).
 * - Tracks gameplay progress and coin reward claims.
 * - Exports and reconciles progress bidirectionally with Firestore.
 */
class DailyMissionLogManager(
    context: Context,
    private val dateProvider: () -> Date = { Date() }
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "whack_a_peak_mission_log_prefs"
        private const val KEY_LOG_DATE = "mission_log_date"
        private const val KEY_ASSIGNED_IDS = "mission_log_assigned_ids"
        private const val KEY_PROGRESS_PREFIX = "mission_log_progress_"
        private const val KEY_CLAIMED_PREFIX = "mission_log_claimed_"
    }

    fun getTodayDateStr(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(dateProvider())
    }

    private fun ensureAssignedIdsForDate(dateStr: String): List<String> {
        val storedDate = prefs.getString(KEY_LOG_DATE, null)
        val storedIds = (prefs.getString(KEY_ASSIGNED_IDS, null) ?: "")
            .split(",")
            .map { it.trim() }
            .filter { DailyMissionLogCatalog.findById(it) != null }
            .distinct()

        if (storedDate == dateStr && storedIds.size == 3) {
            return storedIds
        }

        val freshIds = DailyMissionLogCatalog.selectDailyTaskIds(dateStr)
        val editor = prefs.edit()
        // Clear stale task keys from previous days
        prefs.all.keys
            .filter { it.startsWith(KEY_PROGRESS_PREFIX) || it.startsWith(KEY_CLAIMED_PREFIX) }
            .forEach { editor.remove(it) }

        editor.putString(KEY_LOG_DATE, dateStr)
        editor.putString(KEY_ASSIGNED_IDS, freshIds.joinToString(","))
        editor.apply()
        return freshIds
    }

    fun getDailyMissionLog(dateStr: String = getTodayDateStr()): List<DailyMissionLogEntry> {
        val assignedIds = ensureAssignedIdsForDate(dateStr)
        return assignedIds.mapNotNull { id ->
            val template = DailyMissionLogCatalog.findById(id) ?: return@mapNotNull null
            val rawProgress = prefs.getInt(KEY_PROGRESS_PREFIX + id, 0).coerceAtLeast(0)
            val isClaimed = prefs.getBoolean(KEY_CLAIMED_PREFIX + id, false)
            DailyMissionLogEntry(
                id = template.id,
                taskType = template.taskType,
                title = template.title,
                description = template.description,
                iconEmoji = template.iconEmoji,
                target = template.target,
                currentProgress = rawProgress.coerceAtMost(template.target),
                rewardCoins = template.rewardCoins,
                isClaimed = isClaimed
            )
        }
    }

    /**
     * Records gameplay progress for any active daily log tasks matching [taskType].
     * Returns Pair(progressChanged, newlyCompletedEntries).
     */
    fun recordProgress(
        taskType: DailyMissionLogTaskType,
        amount: Int,
        isAbsolute: Boolean = false,
        dateStr: String = getTodayDateStr()
    ): Pair<Boolean, List<DailyMissionLogEntry>> {
        if (amount <= 0) return false to emptyList()
        val entries = getDailyMissionLog(dateStr)
        var changed = false
        val newlyCompleted = mutableListOf<DailyMissionLogEntry>()
        val editor = prefs.edit()

        entries.forEach { entry ->
            if (entry.taskType == taskType && !entry.isClaimed) {
                val previous = entry.currentProgress
                val next = if (isAbsolute) {
                    maxOf(previous, amount).coerceAtMost(entry.target)
                } else {
                    (previous + amount).coerceAtMost(entry.target)
                }
                if (next > previous) {
                    editor.putInt(KEY_PROGRESS_PREFIX + entry.id, next)
                    changed = true
                    val updated = entry.copy(currentProgress = next)
                    if (previous < entry.target && next >= entry.target) {
                        newlyCompleted.add(updated)
                    }
                }
            }
        }

        if (changed) {
            editor.apply()
        }
        return changed to newlyCompleted
    }

    fun claimTaskReward(
        taskId: String,
        dateStr: String = getTodayDateStr()
    ): DailyMissionLogEntry? {
        val target = getDailyMissionLog(dateStr).firstOrNull { it.id == taskId } ?: return null
        if (!target.isCompleted || target.isClaimed) return null

        prefs.edit()
            .putBoolean(KEY_CLAIMED_PREFIX + taskId, true)
            .apply()

        return target.copy(isClaimed = true)
    }

    fun getUnclaimedCount(dateStr: String = getTodayDateStr()): Int {
        return getDailyMissionLog(dateStr).count { it.isReadyToClaim }
    }

    fun exportCloudEntries(dateStr: String = getTodayDateStr()): List<String> {
        return getDailyMissionLog(dateStr).map { entry ->
            DailyMissionLogCatalog.encodeCloudEntry(
                taskId = entry.id,
                progress = entry.currentProgress,
                isClaimed = entry.isClaimed
            )
        }
    }

    /**
     * Merges remote Firestore daily mission log state with today's local mission log.
     * - If cloud is from a different/older date or empty, local today's log is authoritative and needs write-back.
     * - If cloud is for the same date, adopts cloud task selection if local has zero progress/claims and merges
     *   matching task IDs using max(progress) and (localClaimed || cloudClaimed).
     * Returns true if local holds newer/higher progress or date requiring write-back to Firestore.
     */
    fun reconcileWithCloud(
        cloudDate: String,
        cloudEntriesRaw: List<String>,
        dateStr: String = getTodayDateStr()
    ): Boolean {
        val localEntries = getDailyMissionLog(dateStr)
        val localHasProgressOrClaims = localEntries.any { it.currentProgress > 0 || it.isClaimed }
        val trimmedCloudDate = cloudDate.trim()
        if (trimmedCloudDate != dateStr) {
            return localHasProgressOrClaims || trimmedCloudDate.isNotBlank()
        }

        val decodedCloud = cloudEntriesRaw.mapNotNull { DailyMissionLogCatalog.decodeCloudEntry(it) }
            .distinctBy { it.taskId }
        if (decodedCloud.isEmpty()) {
            return localHasProgressOrClaims
        }

        val localIds = localEntries.map { it.id }
        val cloudIds = decodedCloud.map { it.taskId }

        val activeIds = if (cloudIds.size == 3 && cloudIds != localIds && !localHasProgressOrClaims) {
            // Adopt cloud's assigned 3 tasks if local hasn't started today yet
            val editor = prefs.edit()
            prefs.all.keys
                .filter { it.startsWith(KEY_PROGRESS_PREFIX) || it.startsWith(KEY_CLAIMED_PREFIX) }
                .forEach { editor.remove(it) }
            editor.putString(KEY_LOG_DATE, dateStr)
            editor.putString(KEY_ASSIGNED_IDS, cloudIds.joinToString(","))
            editor.apply()
            cloudIds
        } else {
            localIds
        }

        val cloudMap = decodedCloud.associateBy { it.taskId }
        var needsWriteBack = decodedCloud.size != activeIds.size || !cloudMap.keys.containsAll(activeIds)
        val editor = prefs.edit()
        var prefsModified = false

        activeIds.forEach { id ->
            val template = DailyMissionLogCatalog.findById(id) ?: return@forEach
            val localProg = prefs.getInt(KEY_PROGRESS_PREFIX + id, 0).coerceIn(0, template.target)
            val localClaimed = prefs.getBoolean(KEY_CLAIMED_PREFIX + id, false)

            val cloudItem = cloudMap[id]
            val cloudProg = cloudItem?.progress?.coerceIn(0, template.target) ?: 0
            val cloudClaimed = cloudItem?.isClaimed ?: false

            val mergedProg = maxOf(localProg, cloudProg)
            val mergedClaimed = localClaimed || cloudClaimed

            if (mergedProg > localProg) {
                editor.putInt(KEY_PROGRESS_PREFIX + id, mergedProg)
                prefsModified = true
            }
            if (mergedClaimed && !localClaimed) {
                editor.putBoolean(KEY_CLAIMED_PREFIX + id, true)
                prefsModified = true
            }
            if (mergedProg > cloudProg || (mergedClaimed && !cloudClaimed)) {
                needsWriteBack = true
            }
        }

        if (prefsModified) {
            editor.apply()
        }
        return needsWriteBack
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }
}

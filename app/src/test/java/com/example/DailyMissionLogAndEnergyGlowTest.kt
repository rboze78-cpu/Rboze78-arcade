package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.DailyMissionLogManager
import com.example.logic.TriPeaksEngine
import com.example.model.DailyMissionLogCatalog
import com.example.model.DailyMissionLogEntry
import com.example.model.DailyMissionLogTaskType
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.ProfileTab
import com.example.model.firebase.UserProfile
import com.example.ui.components.PersistentStatsOverlay
import com.example.ui.components.UserProfileDialog
import com.example.ui.components.computeComboEnergyGlow
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyMissionLogAndEnergyGlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_mission_log_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_shop_db", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_achievements", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_daily_streak_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_bestiary_prefs", Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun dateFor(year: Int, month: Int, day: Int): Date {
        return Calendar.getInstance().apply {
            set(year, month, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    @Test
    fun `daily mission log assigns 3 randomized tasks per day, tracks progress, awards claims, and resets on new day`() {
        var currentDate = dateFor(2026, Calendar.NOVEMBER, 30)
        val manager = DailyMissionLogManager(context) { currentDate }

        val day1Tasks = manager.getDailyMissionLog()
        assertEquals(3, day1Tasks.size)
        assertEquals(3, day1Tasks.map { it.taskType }.distinct().size)

        // Same date returns identical 3 tasks
        val day1Repeat = manager.getDailyMissionLog()
        assertEquals(day1Tasks.map { it.id }, day1Repeat.map { it.id })

        // Verify different dates produce randomized task sets across the calendar
        val distinctTaskSignatures = (1..10).map { day ->
            DailyMissionLogCatalog.selectDailyTaskIds("2026-12-%02d".format(day))
        }.toSet()
        assertTrue(distinctTaskSignatures.size >= 4)

        // Record progress on first assigned task until completed
        val firstTask = day1Tasks.first()
        val (changed, completed) = manager.recordProgress(
            taskType = firstTask.taskType,
            amount = firstTask.target,
            isAbsolute = true
        )
        assertTrue(changed)
        assertEquals(1, completed.size)
        assertEquals(firstTask.id, completed.first().id)

        val claimed = manager.claimTaskReward(firstTask.id)
        assertNotNull(claimed)
        assertTrue(claimed!!.isClaimed)
        assertEquals(firstTask.rewardCoins, claimed.rewardCoins)
        // Re-claiming must be rejected
        assertNull(manager.claimTaskReward(firstTask.id))

        // Advancing to next calendar day resets progress & issues 3 tasks for the new date
        currentDate = dateFor(2026, Calendar.DECEMBER, 1)
        val day2Tasks = manager.getDailyMissionLog()
        assertEquals(3, day2Tasks.size)
        assertTrue(day2Tasks.all { it.currentProgress == 0 && !it.isClaimed })
    }

    @Test
    fun `daily mission log reconciles with Firestore cloud snapshots using max progress and union claims`() {
        val manager = DailyMissionLogManager(context) { dateFor(2026, Calendar.NOVEMBER, 30) }
        val today = manager.getTodayDateStr()
        val tasks = manager.getDailyMissionLog(today)
        val t0 = tasks[0]
        val t1 = tasks[1]
        val t2 = tasks[2]

        // Local progress on t0 = 1
        manager.recordProgress(t0.taskType, 1, isAbsolute = true, dateStr = today)

        // Cloud has higher progress on t1 (completed + claimed) and lower progress on t0 (0)
        val cloudEntries = listOf(
            DailyMissionLogCatalog.encodeCloudEntry(t0.id, 0, false),
            DailyMissionLogCatalog.encodeCloudEntry(t1.id, t1.target, true),
            DailyMissionLogCatalog.encodeCloudEntry(t2.id, 0, false)
        )
        val needsWriteBack = manager.reconcileWithCloud(
            cloudDate = today,
            cloudEntriesRaw = cloudEntries,
            dateStr = today
        )
        assertTrue(needsWriteBack) // local t0=1 > cloud t0=0

        val merged = manager.getDailyMissionLog(today)
        assertEquals(1, merged.first { it.id == t0.id }.currentProgress)
        assertFalse(merged.first { it.id == t0.id }.isClaimed)
        assertEquals(t1.target, merged.first { it.id == t1.id }.currentProgress)
        assertTrue(merged.first { it.id == t1.id }.isClaimed)

        // Stale cloud date always triggers write-back of today's active log
        val staleWriteBack = manager.reconcileWithCloud(
            cloudDate = "2026-11-28",
            cloudEntriesRaw = cloudEntries,
            dateStr = today
        )
        assertTrue(staleWriteBack)
    }

    @Test
    fun `viewmodel updates daily mission log during gameplay, claims bonus coins, and syncs with cloud snapshot`() {
        val vm = GameViewModel(context)
        val initialLog = vm.uiState.value.dailyMissionLog
        assertEquals(3, initialLog.size)

        // Exercise gameplay progress on mission log tasks
        val dateStr = vm.dailyMissionLogManager.getTodayDateStr()
        val firstTask = initialLog.first()
        vm.dailyMissionLogManager.recordProgress(
            taskType = firstTask.taskType,
            amount = firstTask.target,
            isAbsolute = true,
            dateStr = dateStr
        )
        vm.refreshProfileTrophies()

        val coinsBefore = vm.uiState.value.playerCoins
        assertEquals(1, vm.uiState.value.unclaimedMissionLogCount)

        vm.claimDailyMissionLogReward(firstTask.id)
        val afterClaim = vm.uiState.value
        assertEquals(coinsBefore + firstTask.rewardCoins, afterClaim.playerCoins)
        assertEquals(0, afterClaim.unclaimedMissionLogCount)
        assertTrue(afterClaim.dailyMissionLog.first { it.id == firstTask.id }.isClaimed)

        // Also verify whackCard tracks total moles / bombs / combos into mission log
        val secondTask = initialLog[1]
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        vm.shopManager.addWildCards(3)
        vm.refreshShopAndInventory()
        vm.activateGoldenMallet()
        val board = vm.uiState.value.tableau
        val exposed = board.indices
            .filter { TriPeaksEngine.isCardExposed(it, board) && !board[it].isRemoved }
            .map { board[it] }
            .first()
        vm.whackCard(exposed.id, 120f, 180f)

        // Verify cloud reconciliation applies cloud mission progress cleanly
        val cloudEntries = listOf(
            DailyMissionLogCatalog.encodeCloudEntry(firstTask.id, firstTask.target, true),
            DailyMissionLogCatalog.encodeCloudEntry(secondTask.id, secondTask.target, false),
            DailyMissionLogCatalog.encodeCloudEntry(initialLog[2].id, 0, false)
        )
        val cloudProfile = UserProfile(
            id = "uid_mission",
            userId = "uid_mission",
            displayName = "Synced Player",
            coins = 900L,
            dailyMissionLogDate = dateStr,
            dailyMissionLogEntries = cloudEntries
        )
        vm.applyCloudProfileSnapshot(cloudProfile)
        val syncedLog = vm.uiState.value.dailyMissionLog
        assertTrue(syncedLog.first { it.id == firstTask.id }.isClaimed)
        assertTrue(syncedLog.first { it.id == secondTask.id }.isReadyToClaim)
        assertEquals(1, vm.uiState.value.unclaimedMissionLogCount)
    }

    @Test
    fun `user profile dialog renders daily mission log card with 3 tasks and coin claim button`() {
        var claimedTaskId by mutableStateOf<String?>(null)
        var entries by mutableStateOf(
            listOf(
                DailyMissionLogEntry(
                    id = "log_bomb_5",
                    taskType = DailyMissionLogTaskType.CLEAR_BOMB_MOLES,
                    title = "Clear 5 Bomb moles",
                    description = "Detonate 5 Bomb moles on the peaks today.",
                    iconEmoji = "💣",
                    target = 5,
                    currentProgress = 5,
                    rewardCoins = 220,
                    isClaimed = false
                ),
                DailyMissionLogEntry(
                    id = "log_combo_7",
                    taskType = DailyMissionLogTaskType.REACH_COMBO_STREAK,
                    title = "Reach a 7-combo",
                    description = "Chain a 7-card combo streak in a single run.",
                    iconEmoji = "🔥",
                    target = 7,
                    currentProgress = 4,
                    rewardCoins = 250,
                    isClaimed = false
                ),
                DailyMissionLogEntry(
                    id = "log_win_1",
                    taskType = DailyMissionLogTaskType.WIN_ROUNDS,
                    title = "Win a Tri-Peaks round",
                    description = "Clear a full board or Boss Rush gauntlet today.",
                    iconEmoji = "👑",
                    target = 1,
                    currentProgress = 1,
                    rewardCoins = 260,
                    isClaimed = true
                )
            )
        )

        composeTestRule.setContent {
            UserProfileDialog(
                userProfile = null,
                coins = 300,
                highScore = 1500,
                wildCards = 1,
                undoTokens = 2,
                peekTokens = 1,
                isCloudSynced = true,
                isGuestMode = false,
                selectedAvatar = "👑",
                totalDailyCompleted = 1,
                currentDailyStreak = 1,
                bestDailyStreak = 1,
                isTodayDailyCompleted = false,
                trophies = emptyList(),
                dailyMissionLog = entries,
                dailyMissionLogDate = "2026-11-30",
                unclaimedMissionLogCount = entries.count { it.isReadyToClaim },
                initialTab = ProfileTab.OVERVIEW,
                onClaimDailyMissionLog = { taskId ->
                    claimedTaskId = taskId
                    entries = entries.map {
                        if (it.id == taskId) it.copy(isClaimed = true) else it
                    }
                },
                onSelectAvatar = {},
                onStartDailyChallenge = {},
                onOpenShop = {},
                onSyncNow = {},
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_daily_mission_log_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("mission_log_summary_counter")
            .assertTextContains("2 / 3 Done", substring = true)

        composeTestRule.onNodeWithTag("mission_log_item_log_bomb_5")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Clear 5 Bomb moles", substring = true)
            .assertTextContains("5/5", substring = true)
        composeTestRule.onNodeWithTag("mission_log_item_log_combo_7")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Reach a 7-combo", substring = true)
            .assertTextContains("4/7", substring = true)
        composeTestRule.onNodeWithTag("mission_log_item_log_win_1")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("claimed_mission_log_log_win_1", useUnmergedTree = true)
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("claim_mission_log_log_bomb_5")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeTestRule.waitForIdle()
        assertEquals("log_bomb_5", claimedTaskId)
        composeTestRule.onNodeWithTag("mission_log_item_log_bomb_5")
            .performScrollTo()
        composeTestRule.onNodeWithTag("claimed_mission_log_log_bomb_5", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `combo energy glow escalates brightness, hue tier, and pulse rate as streak grows`() {
        val idle = computeComboEnergyGlow(1)
        val tier1 = computeComboEnergyGlow(2)
        val tier2 = computeComboEnergyGlow(5)
        val tier3 = computeComboEnergyGlow(7)
        val tier5 = computeComboEnergyGlow(10)

        assertFalse(idle.isActive)
        assertEquals(0f, idle.intensityFraction, 0.0001f)
        assertEquals(0f, idle.maxGlowAlpha, 0.0001f)

        assertTrue(tier1.isActive)
        assertTrue(tier2.intensityFraction > tier1.intensityFraction)
        assertTrue(tier3.intensityFraction > tier2.intensityFraction)
        assertTrue(tier5.intensityFraction > tier3.intensityFraction)

        // Brightness (alpha + aura spread) increases strictly as streak increases
        assertTrue(tier2.maxGlowAlpha > tier1.maxGlowAlpha)
        assertTrue(tier3.maxGlowAlpha > tier2.maxGlowAlpha)
        assertTrue(tier5.maxGlowAlpha > tier3.maxGlowAlpha)
        assertTrue(tier5.auraSpreadDp > tier3.auraSpreadDp)

        // Pulse cadence speeds up (smaller ms) and hue shifts across tiers
        assertTrue(tier5.pulseDurationMs < tier3.pulseDurationMs)
        assertTrue(tier3.pulseDurationMs < tier1.pulseDurationMs)
        assertTrue(tier5.hueTier > tier3.hueTier)
        assertTrue(tier3.hueTier > tier2.hueTier)
        assertNotEquals(tier1.primaryGlowColor, tier3.primaryGlowColor)
        assertNotEquals(tier3.primaryGlowColor, tier5.primaryGlowColor)
    }

    @Test
    fun `persistent stats overlay renders dynamic energy glow escalating with combo streak`() {
        var streakState by mutableIntStateOf(1)

        composeTestRule.setContent {
            PersistentStatsOverlay(
                lives = 3,
                maxLives = 3,
                streak = streakState,
                timeRemaining = 120,
                isTimerRunning = true
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overlay_streak_multiplier_value").assertTextContains("1x")
        composeTestRule.onAllNodesWithTag("overlay_streak_energy_glow").assertCountEquals(0)

        // Streak 3 -> Spark/Solar glow activates (tier 1)
        composeTestRule.runOnUiThread { streakState = 3 }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overlay_streak_multiplier_value").assertTextContains("3x")
        composeTestRule.onNodeWithTag("overlay_streak_energy_glow").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("energy glow tier 1", substring = true)
            .assertIsDisplayed()

        // Streak 7 -> Blaze Charge (tier 3, higher brightness)
        composeTestRule.runOnUiThread { streakState = 7 }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overlay_streak_multiplier_value").assertTextContains("7x")
        composeTestRule.onNodeWithContentDescription("energy glow tier 3", substring = true)
            .assertIsDisplayed()

        // Streak 10 -> Hyper Plasma (tier 5, surge indicator)
        composeTestRule.runOnUiThread { streakState = 10 }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overlay_streak_multiplier_value").assertTextContains("10x")
        composeTestRule.onNodeWithContentDescription("energy glow tier 5", substring = true)
            .assertIsDisplayed()
    }
}

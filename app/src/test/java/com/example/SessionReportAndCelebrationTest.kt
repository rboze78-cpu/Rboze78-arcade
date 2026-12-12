package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.AchievementManager
import com.example.logic.TriPeaksEngine
import com.example.model.CareerLevelEngine
import com.example.model.CareerLevelUpEvent
import com.example.model.CareerStatsSnapshot
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.GameSessionReport
import com.example.model.GameSessionTracker
import com.example.model.ParticleFactory
import com.example.model.ParticleType
import com.example.model.PerformanceGrade
import com.example.model.SessionReportCalculator
import com.example.ui.components.FloatingComboMultiplier
import com.example.ui.components.GameSessionReportScreen
import com.example.ui.components.LevelUpBanner
import com.example.ui.components.ParticleEffectView
import com.example.ui.components.PersistentStatsOverlay
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SessionReportAndCelebrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `session report calculator computes exact accuracy, whacking speed, and combo efficiency`() {
        val startMs = 1_000_000L
        val tracker = GameSessionTracker(
            roundStartTimestampMs = startMs,
            firstActionTimestampMs = startMs + 500L,
            validWhackActions = 10,
            misWhackAttempts = 2,
            totalMolesCleared = 12,
            streakWhacks = 8,
            stockDraws = 1,
            bombsDetonated = 1,
            jokersOrWildsUsed = 1,
            whackTimestampsMs = listOf(
                startMs + 500L,
                startMs + 2_000L,
                startMs + 3_500L,
                startMs + 5_000L,
                startMs + 6_500L,
                startMs + 8_000L,
                startMs + 9_500L,
                startMs + 11_000L,
                startMs + 12_500L,
                startMs + 14_000L
            )
        )

        val report = SessionReportCalculator.buildReport(
            tracker = tracker,
            isVictory = true,
            gameMode = GameMode.CLASSIC,
            difficulty = Difficulty.MEDIUM,
            score = 8_500,
            highScore = 8_500,
            molesWhacked = 12,
            maxStreak = 8,
            peaksCleared = 3,
            timeRemainingSec = 280,
            completedAtMs = startMs + 20_500L
        )

        // 10 valid / 12 total = 83.3%
        assertEquals(83.3f, report.accuracyPercentage, 0.1f)
        // Average whack speed >= 1.5s & finite
        assertTrue(report.averageWhackSpeedSeconds >= 1.5f)
        assertNotNull(report.fastestWhackIntervalSeconds)
        assertEquals(1.5f, report.fastestWhackIntervalSeconds!!, 0.05f)
        assertTrue(report.whacksPerMinute > 0f)
        // Combo efficiency: chainShare = 8/9 = 0.8889 * 0.72 + (8/10) * 0.28 = 86.4%
        assertTrue("Expected high combo efficiency, got ${report.comboEfficiencyPercentage}", report.comboEfficiencyPercentage > 80f)
        assertEquals(PerformanceGrade.A, report.grade)
    }

    @Test
    fun `session report calculator safely handles zero attempts without NaN`() {
        val tracker = GameSessionTracker(roundStartTimestampMs = 5_000L)
        val report = SessionReportCalculator.buildReport(
            tracker = tracker,
            isVictory = false,
            gameMode = GameMode.CLASSIC,
            difficulty = Difficulty.MEDIUM,
            score = 0,
            highScore = 0,
            molesWhacked = 0,
            maxStreak = 0,
            peaksCleared = 0,
            timeRemainingSec = 0,
            completedAtMs = 15_000L
        )

        assertEquals(0f, report.accuracyPercentage, 0.01f)
        assertEquals(0f, report.averageWhackSpeedSeconds, 0.01f)
        assertEquals(0f, report.comboEfficiencyPercentage, 0.01f)
        assertEquals(PerformanceGrade.D, report.grade)
        assertFalse(report.accuracyPercentage.isNaN())
    }

    @Test
    fun `career level engine advances levels and achievement manager emits level up milestone once`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AchievementManager(context)
        manager.resetToDefaults()

        val initialLevel = manager.getCareerLevelInfo()
        assertEquals(1, initialLevel.level)
        assertEquals("Burrow Novice", initialLevel.rankTitle)
        assertEquals(0L, initialLevel.totalXp)

        // 28 moles * 10 XP + score XP crosses 250 XP -> Level 2!
        manager.recordGameplayProgress(
            molesDelta = 28,
            scoreDelta = 4000,
            maxStreakCandidate = 4
        )

        val levelUpEvent = manager.checkAndAdvanceCareerLevel()
        assertNotNull("Crossing 250 XP should trigger a Level Up event", levelUpEvent)
        assertEquals(1, levelUpEvent!!.previousLevel)
        assertEquals(2, levelUpEvent.newLevel)

        // Checking again at the same XP should NOT re-fire
        val duplicateCheck = manager.checkAndAdvanceCareerLevel()
        assertNull("Same career level should not re-trigger celebration", duplicateCheck)

        // Direct evaluation check for higher rank
        val highLevel = CareerLevelEngine.evaluate(
            CareerStatsSnapshot(
                lifetimeMolesWhacked = 600,
                lifetimeScore = 150_000,
                bestMaxStreak = 12,
                lifetimeBombsDetonated = 15,
                bossesDefeated = 4,
                dailyCompletedCount = 7
            ),
            unlockedAchievementsCount = 6
        )
        assertTrue(highLevel.level >= 12)
        assertEquals("Royal Sentinel", CareerLevelEngine.rankTitleForLevel(12))
    }

    @Test
    fun `particle factory generates distinct celebration particles for LEVEL_UP and ACHIEVEMENT_UNLOCKED`() {
        val levelBurst = ParticleFactory.createBurst(
            id = 101L,
            x = 500f,
            y = 400f,
            type = ParticleType.LEVEL_UP,
            useCanvasAnchor = true
        )
        assertEquals(ParticleType.LEVEL_UP, levelBurst.type)
        assertTrue(levelBurst.useCanvasAnchor)
        assertEquals(58, levelBurst.particles.size)
        assertTrue("LEVEL_UP should include ribbons", levelBurst.particles.any { it.isRibbon })
        assertTrue("LEVEL_UP should include stars", levelBurst.particles.any { it.isStar })

        val achievementBurst = ParticleFactory.createBurst(
            id = 102L,
            x = 500f,
            y = 250f,
            type = ParticleType.ACHIEVEMENT_UNLOCKED,
            useCanvasAnchor = true
        )
        assertEquals(ParticleType.ACHIEVEMENT_UNLOCKED, achievementBurst.type)
        assertEquals(44, achievementBurst.particles.size)
        assertTrue("ACHIEVEMENT_UNLOCKED should include ribbons", achievementBurst.particles.any { it.isRibbon })
        assertTrue("ACHIEVEMENT_UNLOCKED should include stars", achievementBurst.particles.any { it.isStar })
    }

    @Test
    fun `view model triggers session report after round ends and dismisses cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.achievementManager.resetToDefaults()
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)

        // Deplete lives with deliberate mis-whacks until round completes
        while (!vm.uiState.value.isGameOver) {
            val nonMatching = (18..27).map { vm.uiState.value.tableau[it] }.firstOrNull {
                !it.canMatchWith(vm.uiState.value.wasteCard)
            }
            if (nonMatching != null) {
                vm.whackCard(nonMatching.id, 120f, 180f)
            } else {
                vm.drawStock()
            }
        }

        val postRoundState = vm.uiState.value
        assertTrue("Session report screen should open automatically after round", postRoundState.showSessionReportScreen)
        assertNotNull("Active session report should be populated", postRoundState.activeSessionReport)
        val report = postRoundState.activeSessionReport!!
        assertTrue("Mis-whacks should be recorded in totalAttempts", report.totalAttempts >= 3)
        assertEquals(0f, report.accuracyPercentage, 0.01f)

        // Dismiss -> reveals PostGameOverlay while preserving report for reopen
        vm.dismissSessionReport()
        assertFalse(vm.uiState.value.showSessionReportScreen)
        assertNotNull(vm.uiState.value.activeSessionReport)

        // Reopen works cleanly
        vm.reopenSessionReport()
        assertTrue(vm.uiState.value.showSessionReportScreen)

        // New round resets session report
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        assertFalse(vm.uiState.value.showSessionReportScreen)
        assertNull(vm.uiState.value.activeSessionReport)
    }

    @Test
    fun `view model emits LEVEL_UP and ACHIEVEMENT_UNLOCKED celebration particles when reaching milestones`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.achievementManager.resetToDefaults()
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)

        // Pre-seed career progress right below 100-whack achievement & Level 2 threshold
        vm.achievementManager.recordGameplayProgress(
            molesDelta = 99,
            scoreDelta = 1200,
            maxStreakCandidate = 2
        )
        // Advance watermark to level 1 cleanly before testing next milestone transition
        val initialLv = vm.achievementManager.checkAndAdvanceCareerLevel()
        assertNotNull(initialLv)

        // Find one matching exposed card on the tableau and whack it
        var matchingCard = (18..27).map { vm.uiState.value.tableau[it] }.firstOrNull {
            it.canMatchWith(vm.uiState.value.wasteCard)
        }
        while (matchingCard == null && vm.uiState.value.stock.isNotEmpty()) {
            vm.drawStock()
            matchingCard = (18..27).map { vm.uiState.value.tableau[it] }.firstOrNull {
                it.canMatchWith(vm.uiState.value.wasteCard)
            }
        }
        assertNotNull("Expected an exposed matchable card for milestone whack", matchingCard)

        vm.whackCard(matchingCard!!.id, 200f, 300f)

        val state = vm.uiState.value
        assertNotNull("Unlocking 100 Mole Whacks should show achievement banner", state.activeAchievementNotification)
        assertEquals(AchievementManager.ID_MOLE_WHACKS_100, state.activeAchievementNotification!!.id)
        assertNotNull("Crossing unlocked achievement XP should trigger Level Up notification", state.activeLevelUpNotification)
        assertTrue(
            "Celebration bursts should contain ACHIEVEMENT_UNLOCKED particle burst",
            state.activeCelebrationBursts.any { it.type == ParticleType.ACHIEVEMENT_UNLOCKED }
        )
        assertTrue(
            "Celebration bursts should contain LEVEL_UP particle burst",
            state.activeCelebrationBursts.any { it.type == ParticleType.LEVEL_UP }
        )
    }

    @Test
    fun `compose ui renders game session report screen and handles continue and play again clicks`() {
        val sampleReport = GameSessionReport(
            isVictory = true,
            gameMode = GameMode.CLASSIC,
            difficulty = Difficulty.MEDIUM,
            score = 12450,
            highScore = 12450,
            molesWhacked = 28,
            validWhackActions = 26,
            misWhackAttempts = 2,
            totalAttempts = 28,
            accuracyPercentage = 92.9f,
            roundDurationSeconds = 52f,
            averageWhackSpeedSeconds = 1.85f,
            fastestWhackIntervalSeconds = 0.72f,
            whacksPerMinute = 32.3f,
            maxStreak = 9,
            streakWhacks = 21,
            comboEfficiencyPercentage = 84.5f,
            stockDraws = 3,
            peaksCleared = 3,
            bombsDetonated = 2,
            jokersUsed = 1,
            grade = PerformanceGrade.S,
            coachingInsight = "Clinical precision and 9x streak chaining carried the round."
        )

        var continueClicked = false
        var playAgainClicked = false

        composeTestRule.setContent {
            GameSessionReportScreen(
                report = sampleReport,
                onContinueToSummary = { continueClicked = true },
                onPlayAgain = { playAgainClicked = true }
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_session_report_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("session_report_title").assertTextContains("Game Session Report")
        composeTestRule.onNodeWithTag("session_report_accuracy_value").assertTextContains("92.9%")
        composeTestRule.onNodeWithTag("session_report_speed_value").assertTextContains("1.85s")
        composeTestRule.onNodeWithTag("session_report_combo_value").assertTextContains("84.5%")
        composeTestRule.onNodeWithTag("session_report_grade_badge").assertTextContains("S", substring = true)

        composeTestRule.onNodeWithTag("session_report_continue_button")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("session_report_play_again_button")
            .performScrollTo()
            .performClick()
        assertTrue(continueClicked)
        assertTrue(playAgainClicked)
    }

    @Test
    fun `compose ui renders celebration particle canvas and level up banner for milestone bursts`() {
        val celebrationBursts = listOf(
            ParticleFactory.createBurst(1L, 300f, 200f, ParticleType.LEVEL_UP, useCanvasAnchor = true),
            ParticleFactory.createBurst(2L, 300f, 160f, ParticleType.ACHIEVEMENT_UNLOCKED, useCanvasAnchor = true)
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                ParticleEffectView(
                    bursts = celebrationBursts,
                    canvasTag = "celebration_particle_canvas"
                )
                LevelUpBanner(
                    event = CareerLevelUpEvent(
                        previousLevel = 2,
                        newLevel = 3,
                        rankTitle = "Tunnel Scout",
                        totalXp = 690L
                    ),
                    onOpenProfile = {},
                    onDismiss = {}
                )
            }
        }

        repeat(6) {
            composeTestRule.mainClock.advanceTimeBy(16L)
        }
        composeTestRule.onNodeWithTag("celebration_particle_canvas").assertExists()
        composeTestRule.onNodeWithTag("level_up_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("level_up_title", useUnmergedTree = true)
            .assertTextContains("Level 3", substring = true)
    }

    @Test
    fun `particle factory generates COMBO_MILESTONE_5 and COMBO_MILESTONE_10 bursts with ribbons and stars`() {
        val fiveBurst = ParticleFactory.createBurst(
            id = 501L,
            x = 250f,
            y = 320f,
            type = ParticleType.COMBO_MILESTONE_5
        )
        assertEquals(ParticleType.COMBO_MILESTONE_5, fiveBurst.type)
        assertEquals(48, fiveBurst.particles.size)
        assertTrue(fiveBurst.particles.any { it.isRibbon })
        assertTrue(fiveBurst.particles.any { it.isStar })

        val tenBurst = ParticleFactory.createBurst(
            id = 502L,
            x = 250f,
            y = 320f,
            type = ParticleType.COMBO_MILESTONE_10
        )
        assertEquals(ParticleType.COMBO_MILESTONE_10, tenBurst.type)
        assertEquals(68, tenBurst.particles.size)
        assertTrue(tenBurst.particles.any { it.isRibbon })
        assertTrue(tenBurst.particles.any { it.isStar })
    }

    @Test
    fun `view model triggers 5-card and 10-card combo milestone particle bursts and events`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        vm.shopManager.addWildCards(12)
        vm.refreshShopAndInventory()

        // Chain 5 exposed card whacks via wild cards
        repeat(5) {
            vm.activateGoldenMallet()
            val currentTableau = vm.uiState.value.tableau
            val exposedCard = currentTableau.indices
                .first { idx -> !currentTableau[idx].isRemoved && TriPeaksEngine.isCardExposed(idx, currentTableau) }
                .let { idx -> currentTableau[idx] }
            vm.whackCard(exposedCard.id, 180f, 260f)
        }

        val stateAtFive = vm.uiState.value
        assertEquals(5, stateAtFive.streak)
        assertNotNull("5-card combo should emit comboMilestoneEvent", stateAtFive.comboMilestoneEvent)
        assertEquals(5, stateAtFive.comboMilestoneEvent!!.streak)
        assertTrue(
            "Celebration bursts should contain COMBO_MILESTONE_5",
            stateAtFive.activeCelebrationBursts.any { it.type == ParticleType.COMBO_MILESTONE_5 }
        )

        // Continue chaining up to 10-card combo streak
        repeat(5) {
            vm.activateGoldenMallet()
            val currentTableau = vm.uiState.value.tableau
            val exposedCard = currentTableau.indices
                .first { idx -> !currentTableau[idx].isRemoved && TriPeaksEngine.isCardExposed(idx, currentTableau) }
                .let { idx -> currentTableau[idx] }
            vm.whackCard(exposedCard.id, 210f, 240f)
        }

        val stateAtTen = vm.uiState.value
        assertEquals(10, stateAtTen.streak)
        assertNotNull("10-card combo should emit comboMilestoneEvent", stateAtTen.comboMilestoneEvent)
        assertEquals(10, stateAtTen.comboMilestoneEvent!!.streak)
        assertTrue(
            "Celebration bursts should contain COMBO_MILESTONE_10",
            stateAtTen.activeCelebrationBursts.any { it.type == ParticleType.COMBO_MILESTONE_10 }
        )
    }

    @Test
    fun `compose ui renders 5-card and 10-card combo milestone scaling badges and particle canvas`() {
        var streakState by mutableStateOf(4)
        val bursts = listOf(
            ParticleFactory.createBurst(701L, 300f, 200f, ParticleType.COMBO_MILESTONE_5, useCanvasAnchor = true),
            ParticleFactory.createBurst(702L, 300f, 200f, ParticleType.COMBO_MILESTONE_10, useCanvasAnchor = true)
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PersistentStatsOverlay(
                        lives = 3,
                        maxLives = 3,
                        streak = streakState,
                        timeRemaining = 240,
                        isTimerRunning = true
                    )
                    FloatingComboMultiplier(streak = streakState)
                }
                ParticleEffectView(
                    bursts = bursts,
                    canvasTag = "combo_milestone_particle_canvas"
                )
            }
        }

        repeat(4) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("combo_milestone_badge").assertDoesNotExist()
        composeTestRule.onNodeWithTag("combo_milestone_particle_canvas").assertExists()

        // Hit 5-card streak milestone
        streakState = 5
        repeat(8) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("floating_combo_multiplier").assertIsDisplayed()
        composeTestRule.onNodeWithTag("combo_milestone_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("combo_milestone_badge").assertTextContains("5-CARD COMBO STREAK!", substring = true)

        // Hit 10-card max streak milestone
        streakState = 10
        repeat(8) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("combo_milestone_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("combo_milestone_badge").assertTextContains("10-CARD MAX STREAK!", substring = true)
    }
}

package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.PersonalBestManager
import com.example.logic.TriPeaksEngine
import com.example.model.ComparisonOutcome
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.GameSessionReport
import com.example.model.PerformanceGrade
import com.example.model.PersonalBestSnapshot
import com.example.model.VictoryRecapCalculator
import com.example.ui.components.VictoryCelebrationOverlay
import com.example.ui.components.VictoryRecapScreen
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
class VictoryRecapTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleReport(
        score: Int = 14_500,
        maxStreak: Int = 9,
        accuracy: Float = 93.3f,
        durationSec: Float = 44.0f,
        avgSpeedSec: Float = 1.45f,
        comboEff: Float = 86.2f,
        isVictory: Boolean = true
    ) = GameSessionReport(
        isVictory = isVictory,
        gameMode = GameMode.CLASSIC,
        difficulty = Difficulty.MEDIUM,
        score = score,
        highScore = score,
        molesWhacked = 28,
        validWhackActions = 28,
        misWhackAttempts = 2,
        totalAttempts = 30,
        accuracyPercentage = accuracy,
        roundDurationSeconds = durationSec,
        averageWhackSpeedSeconds = avgSpeedSec,
        fastestWhackIntervalSeconds = 0.78f,
        whacksPerMinute = 38.2f,
        maxStreak = maxStreak,
        streakWhacks = 24,
        comboEfficiencyPercentage = comboEff,
        stockDraws = 2,
        peaksCleared = 3,
        bombsDetonated = 1,
        jokersUsed = 1,
        grade = PerformanceGrade.S,
        coachingInsight = "Clinical precision!"
    )

    @Test
    fun `calculator detects new personal bests, ties, and challenger gaps accurately`() {
        val baseline = PersonalBestSnapshot(
            bestScore = 12_000,
            bestMaxStreak = 9,
            bestAccuracyPercentage = 96.0f,
            fastestVictorySeconds = 52.0f,
            fastestAvgWhackSpeedSeconds = 1.60f,
            bestComboEfficiencyPercentage = 80.0f,
            bestMolesWhacked = 28,
            totalVictories = 3
        )

        val recap = VictoryRecapCalculator.buildRecap(
            report = sampleReport(
                score = 14_500,       // NEW PB (+2,500)
                maxStreak = 9,        // TIED PB
                accuracy = 93.3f,     // CHALLENGING (-2.7%)
                durationSec = 44.0f,  // NEW PB (-8.0s FASTER)
                avgSpeedSec = 1.45f,  // NEW PB (-0.15s FASTER)
                comboEff = 86.2f      // NEW PB (+6.2% PB)
            ),
            baseline = baseline,
            starsEarned = 3
        )

        assertEquals(4, recap.totalVictories)
        assertEquals(12_000, recap.previousBestScore)
        assertEquals(14_500, recap.allTimeBestScore)
        assertEquals(4, recap.newRecordsCount)

        assertEquals(ComparisonOutcome.NEW_PERSONAL_BEST, recap.scoreComparison.outcome)
        assertTrue(recap.scoreComparison.deltaFormatted.contains("+2,500"))

        val byKey = recap.metricComparisons.associateBy { it.key }
        assertEquals(ComparisonOutcome.NEW_PERSONAL_BEST, byKey["clear_time"]!!.outcome)
        assertTrue(byKey["clear_time"]!!.deltaFormatted.contains("FASTER"))
        assertEquals(ComparisonOutcome.TIED_PERSONAL_BEST, byKey["max_streak"]!!.outcome)
        assertEquals(ComparisonOutcome.CHALLENGING_BEST, byKey["accuracy"]!!.outcome)
        assertEquals(ComparisonOutcome.NEW_PERSONAL_BEST, byKey["avg_speed"]!!.outcome)
        assertEquals(ComparisonOutcome.NEW_PERSONAL_BEST, byKey["combo_efficiency"]!!.outcome)
    }

    @Test
    fun `personal best manager persists victories and updates records incrementally`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = PersonalBestManager(context)
        manager.resetToDefaults()

        // First non-victory run updates score & accuracy but not fastestVictorySeconds or totalVictories
        val lossReport = sampleReport(score = 7_500, maxStreak = 5, accuracy = 88.0f, durationSec = 12.0f, avgSpeedSec = 2.10f, isVictory = false)
        val afterLoss = manager.recordCompletedRound(lossReport)
        assertEquals(7_500, afterLoss.bestScore)
        assertEquals(5, afterLoss.bestMaxStreak)
        assertEquals(0, afterLoss.totalVictories)
        assertNull(afterLoss.fastestVictorySeconds)

        // First victory establishes fastestVictorySeconds and increments totalVictories
        val win1 = sampleReport(score = 11_000, maxStreak = 8, accuracy = 92.5f, durationSec = 55.0f, avgSpeedSec = 1.70f, isVictory = true)
        val afterWin1 = manager.recordCompletedRound(win1, afterLoss)
        assertEquals(11_000, afterWin1.bestScore)
        assertEquals(8, afterWin1.bestMaxStreak)
        assertEquals(1, afterWin1.totalVictories)
        assertEquals(55.0f, afterWin1.fastestVictorySeconds!!, 0.01f)
        assertEquals(1.70f, afterWin1.fastestAvgWhackSpeedSeconds!!, 0.01f)

        // Second victory slower time & lower score retains existing bests
        val win2 = sampleReport(score = 9_200, maxStreak = 6, accuracy = 85.0f, durationSec = 70.0f, avgSpeedSec = 2.00f, isVictory = true)
        val afterWin2 = manager.recordCompletedRound(win2, afterWin1)
        assertEquals(11_000, afterWin2.bestScore)
        assertEquals(55.0f, afterWin2.fastestVictorySeconds!!, 0.01f)
        assertEquals(1.70f, afterWin2.fastestAvgWhackSpeedSeconds!!, 0.01f)
        assertEquals(2, afterWin2.totalVictories)
    }

    @Test
    fun `view model plays victory celebration animation first and transitions to victory recap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.personalBestManager.resetToDefaults()
        vm.achievementManager.resetToDefaults()

        // Seed an existing personal best before starting the new round
        vm.personalBestManager.recordCompletedRound(
            sampleReport(score = 2_000, maxStreak = 3, accuracy = 80.0f, durationSec = 90.0f, avgSpeedSec = 3.0f, comboEff = 50.0f, isVictory = true)
        )

        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        vm.shopManager.addWildCards(35)
        vm.refreshShopAndInventory()

        // Clear all 28 tableau cards to achieve genuine Classic victory
        var safety = 0
        while (!vm.uiState.value.isVictory && safety < 40) {
            vm.activateGoldenMallet()
            val tableau = vm.uiState.value.tableau
            val exposedIdx = tableau.indices.firstOrNull { idx ->
                !tableau[idx].isRemoved && TriPeaksEngine.isCardExposed(idx, tableau)
            } ?: break
            vm.whackCard(tableau[exposedIdx].id, 200f, 250f)
            safety++
        }

        val celebratoryState = vm.uiState.value
        assertTrue("Clearing all peaks must trigger victory", celebratoryState.isVictory)
        assertTrue("Victory celebration animation should be active immediately on win", celebratoryState.isVictoryCelebrationActive)
        assertFalse("Victory Recap waits until celebration completes", celebratoryState.showVictoryRecapScreen)
        assertNotNull("Victory Recap data should already be prepared", celebratoryState.activeVictoryRecap)
        assertEquals(2_000, celebratoryState.activeVictoryRecap!!.previousBestScore)
        assertTrue(celebratoryState.activeVictoryRecap!!.score > 2_000)

        // Celebration finishes -> Victory Recap screen opens
        vm.completeVictoryCelebration()
        val recapState = vm.uiState.value
        assertFalse(recapState.isVictoryCelebrationActive)
        assertTrue(recapState.showVictoryRecapScreen)
        assertFalse(recapState.showSessionReportScreen)

        // Switching to full session report & back to victory recap works
        vm.openSessionReportFromVictoryRecap()
        assertFalse(vm.uiState.value.showVictoryRecapScreen)
        assertTrue(vm.uiState.value.showSessionReportScreen)

        vm.dismissSessionReport()
        assertFalse(vm.uiState.value.showSessionReportScreen)

        vm.reopenVictoryRecap()
        assertTrue(vm.uiState.value.showVictoryRecapScreen)

        // Starting a new game resets celebration and recap state cleanly
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        assertFalse(vm.uiState.value.isVictoryCelebrationActive)
        assertFalse(vm.uiState.value.showVictoryRecapScreen)
        assertNull(vm.uiState.value.activeVictoryRecap)
    }

    @Test
    fun `compose ui renders victory celebration overlay and triggers skip callback`() {
        var skipped = false

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            VictoryCelebrationOverlay(
                score = 14_500,
                gameMode = GameMode.CLASSIC,
                newRecordsCount = 3,
                is3DGraphicsEnabled = false,
                onContinueToRecap = { skipped = true }
            )
        }

        repeat(6) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("victory_celebration_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_celebration_title").assertTextContains("VICTORY!")
        composeTestRule.onNodeWithTag("victory_celebration_skip_button").performClick()
        assertTrue(skipped)
    }

    @Test
    fun `compose ui renders victory recap comparison screen and action buttons`() {
        val baseline = PersonalBestSnapshot(
            bestScore = 10_000,
            bestMaxStreak = 7,
            bestAccuracyPercentage = 88.0f,
            fastestVictorySeconds = 52.0f,
            fastestAvgWhackSpeedSeconds = 1.80f,
            bestComboEfficiencyPercentage = 76.0f,
            bestMolesWhacked = 28,
            totalVictories = 4
        )
        val recap = VictoryRecapCalculator.buildRecap(
            report = sampleReport(),
            baseline = baseline,
            starsEarned = 3
        )

        var continueClicked = false
        var reportClicked = false
        var playAgainClicked = false

        composeTestRule.setContent {
            VictoryRecapScreen(
                recap = recap,
                onContinueToRewards = { continueClicked = true },
                onViewSessionReport = { reportClicked = true },
                onPlayAgain = { playAgainClicked = true }
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("victory_recap_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_recap_title").assertTextContains("Victory Recap")
        composeTestRule.onNodeWithTag("victory_recap_current_score").assertTextContains("14,500", substring = true)
        composeTestRule.onNodeWithTag("victory_recap_best_score").assertTextContains("10,000", substring = true)
        composeTestRule.onNodeWithTag("victory_recap_row_clear_time").assertTextContains("44.0s", substring = true)
        composeTestRule.onNodeWithTag("victory_recap_row_max_streak").assertTextContains("9x", substring = true)
        composeTestRule.onNodeWithTag("victory_recap_row_accuracy").assertTextContains("93.3%", substring = true)
        composeTestRule.onNodeWithTag("victory_recap_row_avg_speed").assertTextContains("1.45s", substring = true)
        composeTestRule.onNodeWithTag("victory_recap_row_combo_efficiency").assertTextContains("86.2%", substring = true)

        composeTestRule.onNodeWithTag("victory_recap_continue_button")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("victory_recap_session_report_button")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("victory_recap_play_again_button")
            .performScrollTo()
            .performClick()

        assertTrue(continueClicked)
        assertTrue(reportClicked)
        assertTrue(playAgainClicked)
    }
}

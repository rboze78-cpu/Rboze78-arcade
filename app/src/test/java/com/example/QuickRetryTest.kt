package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.logic.TriPeaksEngine
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.ui.GameScreen
import com.example.ui.components.QuickRetryFab
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickRetryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `view model quickRetryCurrentBoard restores exact initial board layout without opening mode menu`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC, Difficulty.HARD)

        val initialState = vm.uiState.value
        val initialTableauSnapshot = initialState.tableau.map { Triple(it.id, it.rank, it.suit) }
        val initialWaste = initialState.wasteCard
        val initialStockIds = initialState.stock.map { it.id }

        // Mutate the board: whack an exposed card via wild mallet and draw from stock
        vm.shopManager.addWildCards(2)
        vm.refreshShopAndInventory()
        vm.activateGoldenMallet()
        val exposedIdx = initialState.tableau.indices.first { idx ->
            TriPeaksEngine.isCardExposed(idx, initialState.tableau)
        }
        vm.whackCard(initialState.tableau[exposedIdx].id, 150f, 220f)
        vm.drawStock()

        val mutatedState = vm.uiState.value
        assertTrue(mutatedState.score > 0)
        assertTrue(mutatedState.molesWhacked > 0)
        assertTrue(mutatedState.tableau[exposedIdx].isRemoved)
        assertEquals(initialStockIds.size - 1, mutatedState.stock.size)

        // Trigger Quick Retry
        vm.quickRetryCurrentBoard()

        val retriedState = vm.uiState.value
        assertEquals(
            "Quick Retry must restore the exact same tableau card layout",
            initialTableauSnapshot,
            retriedState.tableau.map { Triple(it.id, it.rank, it.suit) }
        )
        assertTrue("Previously cleared card must be restored", retriedState.tableau.none { it.isRemoved })
        assertEquals("Initial waste card must be restored", initialWaste, retriedState.wasteCard)
        assertEquals("Initial stock order must be restored", initialStockIds, retriedState.stock.map { it.id })
        assertEquals(0, retriedState.score)
        assertEquals(0, retriedState.streak)
        assertEquals(0, retriedState.molesWhacked)
        assertEquals(Difficulty.HARD.initialLives, retriedState.lives)
        assertEquals(Difficulty.HARD.timeLimitSec, retriedState.timeRemaining)
        assertFalse(retriedState.isTimerRunning)
        assertFalse("Quick Retry must not open the mode selection menu", retriedState.showModeSelectDialog)
        assertFalse(retriedState.isInitialModeSelectOpen)
        assertEquals(GameMode.CLASSIC, retriedState.gameMode)
        assertEquals(Difficulty.HARD, retriedState.difficulty)
    }

    @Test
    fun `compose ui renders quick retry fab and triggers callback on tap`() {
        var retried = false
        composeTestRule.setContent {
            QuickRetryFab(onQuickRetry = { retried = true })
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_retry_fab")
            .assertIsDisplayed()
            .assertTextContains("RETRY", substring = true)
            .performClick()

        composeTestRule.waitForIdle()
        assertTrue(retried)
    }

    @Test
    fun `game screen quick retry fab restarts active board without returning to mode menu`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)

        val originalIds = vm.uiState.value.tableau.map { it.id }
        val originalWaste = vm.uiState.value.wasteCard

        // Draw stock to advance board state
        vm.drawStock()
        assertTrue(vm.uiState.value.stock.size < 23)

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GameScreen(viewModel = vm)
        }

        repeat(4) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("quick_retry_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_retry_fab").performClick()
        repeat(4) { composeTestRule.mainClock.advanceTimeBy(16L) }

        val afterRetry = vm.uiState.value
        assertEquals(originalIds, afterRetry.tableau.map { it.id })
        assertEquals(originalWaste, afterRetry.wasteCard)
        assertEquals(23, afterRetry.stock.size)
        assertFalse(afterRetry.showModeSelectDialog)
    }
}

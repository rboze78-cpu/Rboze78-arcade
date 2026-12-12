package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.logic.ObstacleCardManager
import com.example.logic.ObstacleWhackOutcome
import com.example.logic.TriPeaksEngine
import com.example.model.ActiveObstacleCard
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.ObstacleCardConfig
import com.example.model.ObstaclePhase
import com.example.model.ObstacleType
import com.example.ui.components.TableauBoardView
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ObstacleCardFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `obstacle manager picks exposed card and enforces 3s whack window then 5s block duration`() {
        val deal = TriPeaksEngine.dealSeededGame(GameMode.CLASSIC, 42L)
        val picked = ObstacleCardManager.pickSpawnTarget(
            tableau = deal.tableau,
            activeObstacles = emptyList(),
            random = Random(7)
        )
        assertNotNull(picked)
        val (targetIdx, targetCard) = picked!!
        assertTrue(TriPeaksEngine.isCardExposed(targetIdx, deal.tableau))

        val obstacle = ObstacleCardManager.createObstacle(
            id = 1L,
            tableauIndex = targetIdx,
            cardId = targetCard.id,
            type = ObstacleType.MUD_BOULDER
        )
        assertEquals(ObstaclePhase.WARNING_WHACKABLE, obstacle.phase)
        assertEquals(ObstacleCardConfig.WHACK_WINDOW_MS, obstacle.remainingMs)
        assertEquals(3_000L, obstacle.remainingMs)

        // Still whackable at 2.9s
        val midTick = ObstacleCardManager.tickObstacles(listOf(obstacle), deal.tableau, 2_900L)
        assertEquals(1, midTick.updatedObstacles.size)
        assertEquals(ObstaclePhase.WARNING_WHACKABLE, midTick.updatedObstacles.first().phase)
        assertEquals(100L, midTick.updatedObstacles.first().remainingMs)
        assertTrue(midTick.newlyBlocked.isEmpty())

        // Crosses 3.0s -> transitions to 5-second BLOCKING_CARD state
        val blockTick = ObstacleCardManager.tickObstacles(midTick.updatedObstacles, deal.tableau, 100L)
        assertEquals(1, blockTick.newlyBlocked.size)
        val blocked = blockTick.updatedObstacles.first()
        assertEquals(ObstaclePhase.BLOCKING_CARD, blocked.phase)
        assertEquals(ObstacleCardConfig.BLOCK_DURATION_MS, blocked.remainingMs)
        assertEquals(5_000L, blocked.remainingMs)
        assertTrue(ObstacleCardManager.isCardBlocked(blockTick.updatedObstacles, targetCard.id))

        // Still blocked after 4.9s
        val stillBlockedTick = ObstacleCardManager.tickObstacles(blockTick.updatedObstacles, deal.tableau, 4_900L)
        assertEquals(1, stillBlockedTick.updatedObstacles.size)
        assertTrue(stillBlockedTick.updatedObstacles.first().isBlocking)
        assertTrue(stillBlockedTick.unblocked.isEmpty())

        // Unblocks automatically at 5.0s
        val unblockedTick = ObstacleCardManager.tickObstacles(stillBlockedTick.updatedObstacles, deal.tableau, 100L)
        assertTrue(unblockedTick.updatedObstacles.isEmpty())
        assertEquals(1, unblockedTick.unblocked.size)
        assertFalse(ObstacleCardManager.isCardBlocked(unblockedTick.updatedObstacles, targetCard.id))
    }

    @Test
    fun `whacking obstacle within 3 seconds clears it with bonus points and keeps underlying card intact`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)

        val exposedIdx = vm.uiState.value.tableau.indices.first { idx ->
            TriPeaksEngine.isCardExposed(idx, vm.uiState.value.tableau)
        }
        val targetCard = vm.uiState.value.tableau[exposedIdx]
        val initialLives = vm.uiState.value.lives

        val spawned = vm.spawnObstacleNowForTesting(exposedIdx, ObstacleType.BRAMBLE_THORNS)
        assertNotNull(spawned)
        assertEquals(1, vm.uiState.value.activeObstacles.size)

        // Advance 1.5s (still inside the 3-second window)
        vm.advanceObstacleTimeForTesting(1_500L)
        assertTrue(vm.uiState.value.activeObstacles.first().isWhackable)

        // Click/whack the obstacle card
        vm.whackObstacleCard(spawned!!.id, 180f, 300f)

        val afterClear = vm.uiState.value
        assertTrue("Obstacle should be cleared immediately on whack", afterClear.activeObstacles.isEmpty())
        assertEquals(1, afterClear.obstaclesClearedCount)
        assertTrue("Clearing obstacle should award bonus points", afterClear.score > 0)
        assertEquals("Clearing obstacle must not deduct lives", initialLives, afterClear.lives)
        assertFalse("Underlying tableau card should remain unremoved", afterClear.tableau[exposedIdx].isRemoved)
    }

    @Test
    fun `missing 3 second window covers underlying card for 5 seconds and blocks whacking until timer expires`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)

        // Arm Wild Mallet so the underlying card would otherwise be a guaranteed valid match
        vm.shopManager.addWildCards(2)
        vm.refreshShopAndInventory()
        vm.activateGoldenMallet()

        val exposedIdx = vm.uiState.value.tableau.indices.first { idx ->
            TriPeaksEngine.isCardExposed(idx, vm.uiState.value.tableau)
        }
        val targetCard = vm.uiState.value.tableau[exposedIdx]
        val initialLives = vm.uiState.value.lives

        val spawned = vm.spawnObstacleNowForTesting(exposedIdx, ObstacleType.BURROW_CRATE)
        assertNotNull(spawned)

        // Let the 3-second window expire without clicking
        vm.advanceObstacleTimeForTesting(3_000L)

        val blockedState = vm.uiState.value
        assertEquals(1, blockedState.activeObstacles.size)
        assertEquals(ObstaclePhase.BLOCKING_CARD, blockedState.activeObstacles.first().phase)
        assertEquals(5_000L, blockedState.activeObstacles.first().remainingMs)

        // Attempt to whack the covered card while blocked -> must be blocked without consuming card or losing life
        vm.whackCard(targetCard.id, 180f, 300f)
        val afterBlockedTap = vm.uiState.value
        assertFalse("Blocked card must not be removed", afterBlockedTap.tableau[exposedIdx].isRemoved)
        assertEquals("Blocked tap must not deduct life", initialLives, afterBlockedTap.lives)
        assertEquals(1, afterBlockedTap.activeObstacles.size)

        // After 5 seconds pass, obstacle vanishes and card can be whacked normally
        vm.advanceObstacleTimeForTesting(5_000L)
        assertTrue("Obstacle should disappear after 5s block duration", vm.uiState.value.activeObstacles.isEmpty())

        vm.whackCard(targetCard.id, 180f, 300f)
        assertTrue("Underlying card must be playable again after 5s block expires", vm.uiState.value.tableau[exposedIdx].isRemoved)
    }

    @Test
    fun `whacking by underlying card id during 3 second window clears obstacle safely`() {
        val deal = TriPeaksEngine.dealSeededGame(GameMode.CLASSIC, 99L)
        val targetIdx = deal.tableau.indices.first { TriPeaksEngine.isCardExposed(it, deal.tableau) }
        val targetCard = deal.tableau[targetIdx]
        val obstacle = ObstacleCardManager.createObstacle(10L, targetIdx, targetCard.id)

        val outcome = ObstacleCardManager.whackByCardId(listOf(obstacle), targetCard.id)
        assertTrue(outcome is ObstacleWhackOutcome.Cleared)
        val cleared = outcome as ObstacleWhackOutcome.Cleared
        assertEquals(obstacle.id, cleared.clearedObstacle.id)
        assertTrue(cleared.remainingObstacles.isEmpty())
    }

    @Test
    fun `compose tableau board renders whackable obstacle overlay and blocked cover states`() {
        val deal = TriPeaksEngine.dealSeededGame(GameMode.CLASSIC, 123L)
        val exposedIdx = deal.tableau.indices.first { TriPeaksEngine.isCardExposed(it, deal.tableau) }
        val exposedCard = deal.tableau[exposedIdx]

        var tappedObstacleId: Long? = null
        val whackableObstacle = ActiveObstacleCard(
            id = 77L,
            targetCardId = exposedCard.id,
            targetTableauIndex = exposedIdx,
            type = ObstacleType.MUD_BOULDER,
            phase = ObstaclePhase.WARNING_WHACKABLE,
            totalPhaseDurationMs = 3_000L,
            remainingMs = 2_400L
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            TableauBoardView(
                tableau = deal.tableau,
                wasteCard = deal.wasteCard,
                isWildMalletActive = false,
                activeObstacles = listOf(whackableObstacle),
                onWhackCard = { _, _, _ -> },
                onWhackObstacle = { id, _, _ -> tappedObstacleId = id }
            )
        }

        repeat(4) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("obstacle_card_${exposedCard.id}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("obstacle_alert_banner")
            .assertIsDisplayed()
        repeat(2) { composeTestRule.mainClock.advanceTimeBy(16L) }

        assertEquals(77L, tappedObstacleId)
    }

    @Test
    fun `compose tableau board renders 5 second blocking obstacle cover tag`() {
        val deal = TriPeaksEngine.dealSeededGame(GameMode.CLASSIC, 321L)
        val exposedIdx = deal.tableau.indices.first { TriPeaksEngine.isCardExposed(it, deal.tableau) }
        val exposedCard = deal.tableau[exposedIdx]

        val blockingObstacle = ActiveObstacleCard(
            id = 88L,
            targetCardId = exposedCard.id,
            targetTableauIndex = exposedIdx,
            type = ObstacleType.BURROW_CRATE,
            phase = ObstaclePhase.BLOCKING_CARD,
            totalPhaseDurationMs = 5_000L,
            remainingMs = 4_200L
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            TableauBoardView(
                tableau = deal.tableau,
                wasteCard = deal.wasteCard,
                isWildMalletActive = false,
                activeObstacles = listOf(blockingObstacle),
                onWhackCard = { _, _, _ -> },
                onWhackObstacle = { _, _, _ -> }
            )
        }

        repeat(4) { composeTestRule.mainClock.advanceTimeBy(16L) }
        composeTestRule.onNodeWithTag("obstacle_blocked_${exposedCard.id}")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("obstacle_alert_banner")
            .assertIsDisplayed()
    }
}

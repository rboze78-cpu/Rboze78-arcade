package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.DailyLoginStreakManager
import com.example.data.MoleBestiaryManager
import com.example.logic.TriPeaksEngine
import com.example.model.BossStage
import com.example.model.DailyStreakBonusStatus
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.MoleBestiaryCatalog
import com.example.model.MoleSkin
import com.example.model.ProfileTab
import com.example.model.SpecialCardType
import com.example.ui.components.ModeSelectDialog
import com.example.ui.components.UserProfileDialog
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BestiaryAndDailyStreakTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_daily_streak_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_bestiary_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_shop_db", Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun dayOffsetDate(daysOffset: Int): Date {
        return Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 25, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, daysOffset)
        }.time
    }

    @Test
    fun `daily login streak manager tracks consecutive logins, resets on gap, and awards cumulative first whack once per day`() {
        var currentDay = 0
        val manager = DailyLoginStreakManager(context) { dayOffsetDate(currentDay) }

        // Day 1 login
        val day1 = manager.recordLoginIfNeeded()
        assertEquals(1, day1.consecutiveDays)
        assertEquals(1, day1.coinMultiplier)
        assertFalse(day1.isGlowing)
        assertEquals(15, day1.potentialBonusCoins)
        assertTrue(day1.isFirstWhackBonusAvailableToday)

        // Same day repeated login does not inflate streak
        val day1Repeat = manager.recordLoginIfNeeded()
        assertEquals(1, day1Repeat.consecutiveDays)

        // Day 2 consecutive login -> glows & 2x multiplier
        currentDay = 1
        val day2 = manager.recordLoginIfNeeded()
        assertEquals(2, day2.consecutiveDays)
        assertEquals(2, day2.coinMultiplier)
        assertTrue(day2.isGlowing)
        assertEquals(30, day2.potentialBonusCoins)

        // Day 3 consecutive login -> 3x multiplier & 45 first-whack coins
        currentDay = 2
        val day3 = manager.recordLoginIfNeeded()
        assertEquals(3, day3.consecutiveDays)
        assertEquals(3, day3.coinMultiplier)
        assertTrue(day3.isGlowing)
        assertEquals(45, day3.potentialBonusCoins)

        val firstWhackAward = manager.claimFirstWhackBonusIfEligible()
        assertNotNull(firstWhackAward)
        assertEquals(3, firstWhackAward!!.consecutiveDays)
        assertEquals(3, firstWhackAward.multiplier)
        assertEquals(45, firstWhackAward.coinsAwarded)

        // Second whack on Day 3 yields null (once per day)
        assertNull(manager.claimFirstWhackBonusIfEligible())
        val afterClaim = manager.getStatus()
        assertFalse(afterClaim.isFirstWhackBonusAvailableToday)
        assertEquals(45, afterClaim.lastAwardedCoinsToday)

        // Day 4 consecutive login makes first-whack bonus available again at 4x (60 coins)
        currentDay = 3
        val day4 = manager.recordLoginIfNeeded()
        assertEquals(4, day4.consecutiveDays)
        assertEquals(4, day4.coinMultiplier)
        assertTrue(day4.isFirstWhackBonusAvailableToday)
        assertEquals(60, day4.potentialBonusCoins)

        // Skipping a day resets back to Day 1
        currentDay = 5
        val resetDay = manager.recordLoginIfNeeded()
        assertEquals(1, resetDay.consecutiveDays)
        assertEquals(1, resetDay.coinMultiplier)
        assertFalse(resetDay.isGlowing)
        assertEquals(15, resetDay.potentialBonusCoins)
    }

    @Test
    fun `viewmodel awards cumulative daily streak coin multiplier only on first valid whack of the day`() {
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(yesterdayCal.time)
        context.getSharedPreferences("whack_a_peak_daily_streak_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("last_login_date_str", yesterdayStr)
            .putInt("consecutive_login_days", 2)
            .apply()

        val vm = GameViewModel(context)
        val initialStatus = vm.uiState.value.dailyStreakBonusStatus
        assertEquals(3, initialStatus.consecutiveDays)
        assertEquals(3, initialStatus.coinMultiplier)
        assertTrue(initialStatus.isGlowing)
        assertTrue(initialStatus.isFirstWhackBonusAvailableToday)
        assertEquals(45, initialStatus.potentialBonusCoins)

        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        val coinsBeforeWhack = vm.uiState.value.playerCoins

        // Perform a guaranteed valid first whack using Wild Mallet if needed
        vm.shopManager.addWildCards(2)
        vm.refreshShopAndInventory()
        vm.activateGoldenMallet()

        val state1 = vm.uiState.value
        val firstCard = state1.tableau.indices
            .filter { TriPeaksEngine.isCardExposed(it, state1.tableau) && !state1.tableau[it].isRemoved }
            .map { state1.tableau[it] }
            .first()

        vm.whackCard(firstCard.id, 140f, 200f)

        val afterFirstWhack = vm.uiState.value
        assertEquals(coinsBeforeWhack + 45, afterFirstWhack.playerCoins)
        assertFalse(afterFirstWhack.dailyStreakBonusStatus.isFirstWhackBonusAvailableToday)
        assertEquals(45, afterFirstWhack.dailyStreakBonusStatus.lastAwardedCoinsToday)

        // Second whack on the same day must NOT re-award the daily streak bonus
        vm.activateGoldenMallet()
        val state2 = vm.uiState.value
        val secondCard = state2.tableau.indices
            .filter { TriPeaksEngine.isCardExposed(it, state2.tableau) && !state2.tableau[it].isRemoved }
            .map { state2.tableau[it] }
            .first()
        vm.whackCard(secondCard.id, 160f, 200f)

        assertEquals(coinsBeforeWhack + 45, vm.uiState.value.playerCoins)
    }

    @Test
    fun `main menu displays glowing daily streak card on consecutive days and non-glowing on day 1`() {
        var status by androidx.compose.runtime.mutableStateOf(
            DailyStreakBonusStatus(
                consecutiveDays = 1,
                coinMultiplier = 1,
                isGlowing = false,
                baseCoins = 15,
                potentialBonusCoins = 15,
                isFirstWhackBonusAvailableToday = true
            )
        )

        composeTestRule.setContent {
            ModeSelectDialog(
                currentMode = GameMode.CLASSIC,
                onSelectMode = {},
                onDismiss = {},
                isInitialSelection = true,
                dailyStreakBonusStatus = status
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_menu_daily_streak_card")
            .assertIsDisplayed()
            .assertTextContains("DAY 1 STREAK", substring = true)
            .assertTextContains("First Whack Ready: +15 Coins", substring = true)
        composeTestRule.onAllNodesWithTag("main_menu_daily_streak_glow", useUnmergedTree = true).assertCountEquals(0)

        // Update to consecutive Day 4 login -> glowing state & 4x multiplier
        composeTestRule.runOnUiThread {
            status = DailyStreakBonusStatus(
                consecutiveDays = 4,
                coinMultiplier = 4,
                isGlowing = true,
                baseCoins = 15,
                potentialBonusCoins = 60,
                isFirstWhackBonusAvailableToday = true
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_menu_daily_streak_card")
            .assertIsDisplayed()
            .assertTextContains("DAY 4 STREAK", substring = true)
            .assertTextContains("STREAK GLOWING", substring = true)
            .assertTextContains("4x", substring = true)
            .assertTextContains("First Whack Ready: +60 Coins", substring = true)
        composeTestRule.onNodeWithTag("main_menu_daily_streak_glow", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `mole bestiary manager preserves initial discovery date and records gameplay species`() {
        var nowMs = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 28, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val bestiary = MoleBestiaryManager(context) { nowMs }
        assertEquals(0, bestiary.getDiscoveredCount())
        assertEquals(MoleBestiaryCatalog.ALL_ENTRIES.size, bestiary.getEntries().size)

        assertTrue(bestiary.recordCardTypeEncounter(SpecialCardType.JOKER))
        assertTrue(bestiary.recordBossEncounter(BossStage.KING_DIGSBY))
        assertTrue(bestiary.recordSkinEncounter(MoleSkin.PIRATE))
        assertEquals(3, bestiary.getDiscoveredCount())

        // Later encounter on a different date must preserve original discovery date
        nowMs = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertFalse(bestiary.recordCardTypeEncounter(SpecialCardType.JOKER))

        val entries = bestiary.getEntries()
        val joker = entries.first { it.id == MoleBestiaryCatalog.ID_JOKER_MOLE }
        assertTrue(joker.isDiscovered)
        assertEquals("Nov 28, 2026", joker.discoveryDateLabel)
        assertEquals(2, joker.encounterCount)

        val king = entries.first { it.id == MoleBestiaryCatalog.ID_KING_DIGSBY }
        assertTrue(king.isDiscovered)
        assertEquals("Nov 28, 2026", king.discoveryDateLabel)

        val bomb = entries.first { it.id == MoleBestiaryCatalog.ID_BOMB_MOLE }
        assertFalse(bomb.isDiscovered)
        assertNull(bomb.discoveryDateLabel)
    }

    @Test
    fun `viewmodel records encountered mole types during gameplay and exposes them in bestiary state`() {
        val vm = GameViewModel(context)
        assertEquals(0, vm.uiState.value.discoveredMolesCount)

        vm.startNewGame(GameMode.BOSS_RUSH, Difficulty.MEDIUM)
        val afterStart = vm.uiState.value
        assertTrue(afterStart.discoveredMolesCount >= 2)
        val meadow = afterStart.bestiaryEntries.first { it.id == MoleBestiaryCatalog.ID_MEADOW_MOLE }
        val captain = afterStart.bestiaryEntries.first { it.id == MoleBestiaryCatalog.ID_CAPTAIN_CLAWS }
        assertTrue(meadow.isDiscovered)
        assertNotNull(meadow.discoveryDateLabel)
        assertTrue(captain.isDiscovered)
        assertNotNull(captain.discoveryDateLabel)
    }

    @Test
    fun `user profile dialog renders mole bestiary tab with descriptions, discovery dates, and filters`() {
        val ts = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 29, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val bestiary = MoleBestiaryManager(context) { ts }
        bestiary.recordCardTypeEncounter(SpecialCardType.NONE)
        bestiary.recordCardTypeEncounter(SpecialCardType.GOLDEN_MOLE)
        bestiary.recordBossEncounter(BossStage.KING_DIGSBY)
        val entries = bestiary.getEntries()

        composeTestRule.setContent {
            UserProfileDialog(
                userProfile = null,
                coins = 400,
                highScore = 2500,
                wildCards = 2,
                undoTokens = 2,
                peekTokens = 2,
                isCloudSynced = false,
                isGuestMode = true,
                selectedAvatar = "👑",
                totalDailyCompleted = 1,
                currentDailyStreak = 2,
                bestDailyStreak = 2,
                isTodayDailyCompleted = true,
                trophies = emptyList(),
                bestiaryEntries = entries,
                discoveredMolesCount = 3,
                initialTab = ProfileTab.OVERVIEW,
                onSelectAvatar = {},
                onStartDailyChallenge = {},
                onOpenShop = {},
                onSyncNow = {},
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_tab_bestiary")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mole_bestiary_section")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("bestiary_discovery_counter")
            .assertTextContains("3 / ${entries.size} Discovered", substring = true)

        composeTestRule.onNodeWithTag("bestiary_entry_${MoleBestiaryCatalog.ID_GOLDEN_MOLE}")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Golden Treasure Mole", substring = true)
            .assertTextContains("Awards +500 bonus points", substring = true)
            .assertTextContains("Discovered Nov 29, 2026", substring = true)

        composeTestRule.onNodeWithTag("bestiary_entry_${MoleBestiaryCatalog.ID_BOMB_MOLE}")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Undiscovered Mole", substring = true)

        // Filter to Boss category -> King Digsby shown, Meadow hidden
        composeTestRule.onNodeWithTag("bestiary_filter_boss")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bestiary_entry_${MoleBestiaryCatalog.ID_KING_DIGSBY}")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("King Digsby III", substring = true)
            .assertTextContains("Discovered Nov 29, 2026", substring = true)
        composeTestRule.onAllNodesWithTag("bestiary_entry_${MoleBestiaryCatalog.ID_MEADOW_MOLE}")
            .assertCountEquals(0)
    }
}

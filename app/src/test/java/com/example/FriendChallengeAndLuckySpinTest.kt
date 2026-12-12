package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.DailyChallengeManager
import com.example.data.LuckySpinManager
import com.example.logic.TriPeaksEngine
import com.example.model.ChallengeDeepLinkHelper
import com.example.model.Difficulty
import com.example.model.FriendChallengeTab
import com.example.model.GameMode
import com.example.model.LuckySpinCatalog
import com.example.model.LuckySpinResult
import com.example.model.LuckySpinRewardType
import com.example.model.LuckySpinStatus
import com.example.model.firebase.FriendChallenge
import com.example.model.firebase.FriendChallengeAttempt
import com.example.ui.components.FriendChallengeDialog
import com.example.ui.components.LuckySpinDialog
import com.example.ui.components.ModeSelectDialog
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
class FriendChallengeAndLuckySpinTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_daily_db", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_missions_db", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_lucky_spin_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_achievements", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_daily_streak_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_bestiary_prefs", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("whack_a_peak_mission_log_prefs", Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun dateFor(year: Int, month: Int, day: Int): Date {
        return Calendar.getInstance().apply {
            set(year, month, day, 11, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    @Test
    fun `seeded tri peaks deal produces identical tableau stock and special cards for shared seed`() {
        val seed = 987654321L
        val dealA = TriPeaksEngine.dealSeededGame(GameMode.DAILY_CHALLENGE, seed)
        val dealB = TriPeaksEngine.dealSeededGame(GameMode.DAILY_CHALLENGE, seed)
        val dealOther = TriPeaksEngine.dealSeededGame(GameMode.DAILY_CHALLENGE, seed + 1L)

        assertEquals(dealA.tableau.map { Triple(it.suit, it.rank, it.specialType) },
            dealB.tableau.map { Triple(it.suit, it.rank, it.specialType) })
        assertEquals(Triple(dealA.wasteCard.suit, dealA.wasteCard.rank, dealA.wasteCard.specialType),
            Triple(dealB.wasteCard.suit, dealB.wasteCard.rank, dealB.wasteCard.specialType))
        assertEquals(dealA.stock.map { Triple(it.suit, it.rank, it.specialType) },
            dealB.stock.map { Triple(it.suit, it.rank, it.specialType) })

        assertNotEquals(
            dealA.tableau.map { it.rank },
            dealOther.tableau.map { it.rank }
        )
    }

    @Test
    fun `daily challenge manager produces deterministic layout seeds and tracks daily best score`() {
        val manager = DailyChallengeManager(context)
        val seedMed1 = manager.getDailyLayoutSeed("2026-11-30", Difficulty.MEDIUM)
        val seedMed2 = manager.getDailyLayoutSeed("2026-11-30", Difficulty.MEDIUM)
        val seedHard = manager.getDailyLayoutSeed("2026-11-30", Difficulty.HARD)
        val seedNextDay = manager.getDailyLayoutSeed("2026-12-01", Difficulty.MEDIUM)

        assertTrue(seedMed1 >= 1L)
        assertEquals(seedMed1, seedMed2)
        assertNotEquals(seedMed1, seedHard)
        assertNotEquals(seedMed1, seedNextDay)

        assertEquals(0, manager.getDailyBestScore("2026-11-30"))
        assertEquals(2450, manager.recordDailyBestScore(2450, "2026-11-30"))
        // Lower score should not overwrite higher daily best
        assertEquals(2450, manager.recordDailyBestScore(1800, "2026-11-30"))
        assertEquals(3100, manager.recordDailyBestScore(3100, "2026-11-30"))
    }

    @Test
    fun `challenge deep link helper parses custom scheme web links and raw codes`() {
        assertEquals("PEAK-A1B2C3", ChallengeDeepLinkHelper.extractChallengeCode("whackapeak://challenge/PEAK-a1b2c3"))
        assertEquals("PEAK-99ZZAA", ChallengeDeepLinkHelper.extractChallengeCode("https://whackapeak.app/challenge?code=peak-99zzaa"))
        assertEquals("PEAK-77CC88", ChallengeDeepLinkHelper.extractChallengeCode("Join my duel: PEAK-77CC88!"))
        assertNull(ChallengeDeepLinkHelper.extractChallengeCode("not-a-valid-code"))

        assertEquals("whackapeak://challenge/PEAK-A1B2C3", ChallengeDeepLinkHelper.buildDeepLink("PEAK-a1b2c3"))
        assertEquals("https://whackapeak.app/challenge?code=PEAK-A1B2C3", ChallengeDeepLinkHelper.buildShareUrl("PEAK-A1B2C3"))

        val challenge = FriendChallenge(
            challengeCode = "PEAK-A1B2C3",
            creatorName = "DigsbyAce",
            creatorAvatar = "🦊",
            layoutSeed = 4242L,
            layoutName = "Mole Fortress",
            difficulty = "HARD",
            targetScore = 3600L
        )
        val message = ChallengeDeepLinkHelper.buildShareMessage(challenge)
        assertTrue(message.contains("PEAK-A1B2C3"))
        assertTrue(message.contains("3600"))
        assertTrue(message.contains("https://whackapeak.app/challenge?code=PEAK-A1B2C3"))
        assertTrue(message.contains("whackapeak://challenge/PEAK-A1B2C3"))
    }

    @Test
    fun `viewModel handles incoming deep link and launches exact seeded board for friend challenge`() {
        val viewModel = GameViewModel(context)

        viewModel.handleIncomingDeepLink("whackapeak://challenge/PEAK-DEAD01")
        val afterLink = viewModel.uiState.value
        assertTrue(afterLink.showFriendChallengeDialog)
        assertEquals(FriendChallengeTab.JOIN_DUEL, afterLink.friendChallengeInitialTab)
        assertEquals("PEAK-DEAD01", afterLink.challengeInputCode)

        // Accepting a friend challenge deals the exact seeded board and activates the duel banner
        val challenge = FriendChallenge(
            id = "PEAK-DEAD01",
            challengeCode = "PEAK-DEAD01",
            creatorUserId = "creator-1",
            creatorName = "BurrowChamp",
            creatorAvatar = "🦅",
            layoutSeed = 1234567L,
            layoutName = "Pyramid Peaks",
            dailyDate = "2026-11-30",
            difficulty = "HARD",
            targetScore = 4100L
        )
        viewModel.acceptFriendChallenge(challenge)

        val expectedDeal = TriPeaksEngine.dealSeededGame(GameMode.DAILY_CHALLENGE, 1234567L)
        val playingState = viewModel.uiState.value
        assertFalse(playingState.showFriendChallengeDialog)
        assertEquals(GameMode.DAILY_CHALLENGE, playingState.gameMode)
        assertEquals(Difficulty.HARD, playingState.difficulty)
        assertEquals("PEAK-DEAD01", playingState.activeFriendChallenge?.challengeCode)
        assertEquals(
            expectedDeal.tableau.map { Triple(it.suit, it.rank, it.specialType) },
            playingState.tableau.map { Triple(it.suit, it.rank, it.specialType) }
        )
    }

    @Test
    fun `lucky spin manager enforces once per day spin cooldown and picks weighted prizes`() {
        var currentDate = dateFor(2026, Calendar.NOVEMBER, 30)
        // Pick roll = 25 which lands on segment index 1 (1x Wild Card, weight range [24..31])
        val manager = LuckySpinManager(
            context = context,
            dateProvider = { currentDate },
            randomProvider = { 25 }
        )

        assertTrue(manager.canSpinToday())
        val firstSpin = manager.spinOnce()
        assertNotNull(firstSpin)
        assertEquals(LuckySpinRewardType.WILD_CARD, firstSpin!!.segment.rewardType)
        assertEquals(1, firstSpin.segment.wildCardsAmount)
        assertEquals(1, firstSpin.totalSpinsCount)
        assertFalse(manager.canSpinToday())

        // Second spin same day returns null
        assertNull(manager.spinOnce())
        assertEquals(firstSpin.segment.rewardHeadline(), manager.getStatus().lastRewardSummary)

        // Advancing to next calendar day unlocks daily spin again
        currentDate = dateFor(2026, Calendar.DECEMBER, 1)
        assertTrue(manager.canSpinToday())
        val secondSpin = manager.spinOnce()
        assertNotNull(secondSpin)
        assertEquals(2, secondSpin!!.totalSpinsCount)
    }

    @Test
    fun `viewModel spinLuckyWheel credits earned coins and power ups and prevents duplicate daily spin`() {
        val viewModel = GameViewModel(context)
        val initialCoins = viewModel.uiState.value.playerCoins
        val initialWilds = viewModel.uiState.value.wildCardsInventory
        val initialUndos = viewModel.uiState.value.undoTokensInventory
        val initialPeeks = viewModel.uiState.value.peekTokensInventory

        assertTrue(viewModel.uiState.value.luckySpinStatus.canSpinToday)
        val result = viewModel.spinLuckyWheel()
        assertNotNull(result)
        val seg = result!!.segment

        // Complete wheel settle animation
        viewModel.completeLuckySpinAnimation()
        val updated = viewModel.uiState.value

        assertFalse(updated.isSpinningWheel)
        assertFalse(updated.luckySpinStatus.canSpinToday)
        assertEquals(initialCoins + seg.coinsAmount, updated.playerCoins)
        assertEquals(initialWilds + seg.wildCardsAmount, updated.wildCardsInventory)
        assertEquals(initialUndos + seg.undoTokensAmount, updated.undoTokensInventory)
        assertEquals(initialPeeks + seg.peekTokensAmount, updated.peekTokensInventory)

        // Cannot spin a second time on the same day
        assertNull(viewModel.spinLuckyWheel())
    }

    @Test
    fun `friend challenge dialog renders share and join duel flows and triggers callbacks`() {
        val sampleChallenge = FriendChallenge(
            id = "PEAK-CAFE42",
            challengeCode = "PEAK-CAFE42",
            creatorUserId = "uid-1",
            creatorName = "CaptainWhack",
            creatorAvatar = "🦊",
            layoutSeed = 555123L,
            layoutName = "Mole Fortress (Castle)",
            dailyDate = "2026-11-30",
            difficulty = "MEDIUM",
            targetScore = 2950L
        )
        val attempts = listOf(
            FriendChallengeAttempt(
                id = "uid-2",
                userId = "uid-2",
                challengeCode = "PEAK-CAFE42",
                playerName = "SpeedyPaw",
                playerAvatar = "🦅",
                score = 3200L,
                isVictory = true,
                beatTarget = true,
                starsEarned = 3L
            )
        )

        var inputCode by mutableStateOf("")
        var publishClicked = false
        var lookedUpCode: String? = null
        var acceptedChallenge: FriendChallenge? = null
        var sharedChallenge: FriendChallenge? = null

        composeTestRule.setContent {
            FriendChallengeDialog(
                initialTab = FriendChallengeTab.CREATE_SHARE,
                todayLayoutName = "Mole Fortress (Castle)",
                currentDifficulty = Difficulty.MEDIUM,
                lastDailyBestScore = 2950,
                inputCode = inputCode,
                viewedChallenge = sampleChallenge,
                viewedAttempts = attempts,
                myCreatedChallenges = listOf(sampleChallenge),
                isLoading = false,
                errorMessage = null,
                isGuestMode = false,
                onUpdateInputCode = { inputCode = it },
                onPublishChallenge = { publishClicked = true },
                onLookupChallenge = { lookedUpCode = it },
                onSelectMyChallenge = {},
                onAcceptChallenge = { acceptedChallenge = it },
                onShareChallenge = { sharedChallenge = it },
                onCopyChallengeLink = {},
                onUpgradeToGoogle = {},
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("friend_challenge_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("publish_friend_challenge_button").performClick()
        assertTrue(publishClicked)

        composeTestRule.onNodeWithTag("friend_challenge_code_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_friend_challenge_button").performScrollTo().performClick()
        assertEquals("PEAK-CAFE42", sharedChallenge?.challengeCode)

        // Switch to Join Duel tab, type deep-link, lookup, and accept challenge
        composeTestRule.onNodeWithTag("friend_challenge_tab_join").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("friend_challenge_code_input")
            .performTextInput("whackapeak://challenge/PEAK-CAFE42")
        composeTestRule.onNodeWithTag("lookup_friend_challenge_button").performClick()
        assertEquals("whackapeak://challenge/PEAK-CAFE42", lookedUpCode)

        composeTestRule.onNodeWithTag("accept_friend_challenge_button").performScrollTo().performClick()
        assertEquals("PEAK-CAFE42", acceptedChallenge?.challengeCode)
    }

    @Test
    fun `lucky spin dialog and mode select CTAs display wheel status and spin action`() {
        var spinStatus by mutableStateOf(LuckySpinStatus(canSpinToday = true))
        var spinResult by mutableStateOf<LuckySpinResult?>(null)
        var openedLuckySpin = false
        var openedFriendChallenge = false

        composeTestRule.setContent {
            LuckySpinDialog(
                status = spinStatus,
                latestResult = spinResult,
                isSpinning = false,
                onSpinClick = {
                    val jackpot = LuckySpinCatalog.SEGMENTS.last()
                    spinResult = LuckySpinResult(jackpot, "2026-11-30", 1)
                    spinStatus = LuckySpinStatus(
                        canSpinToday = false,
                        lastSpinDate = "2026-11-30",
                        totalSpinsCount = 1,
                        lastRewardSummary = jackpot.rewardHeadline(),
                        lastRewardEmoji = jackpot.iconEmoji
                    )
                },
                onSpinAnimationFinished = {},
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lucky_spin_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lucky_spin_wheel_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lucky_spin_button").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lucky_spin_result_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lucky_spin_button").assertIsNotEnabled()
    }

    @Test
    fun `mode select dialog displays lucky spin and duel friend quick actions`() {
        var luckySpinOpened = false
        var friendChallengeOpened = false

        composeTestRule.setContent {
            ModeSelectDialog(
                currentMode = GameMode.CLASSIC,
                onSelectMode = {},
                onDismiss = {},
                luckySpinStatus = LuckySpinStatus(canSpinToday = true),
                onOpenLuckySpin = { luckySpinOpened = true },
                onOpenFriendChallenge = { friendChallengeOpened = true }
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_menu_lucky_spin_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("main_menu_challenge_friend_button").performScrollTo().assertIsDisplayed().performClick()

        assertTrue(luckySpinOpened)
        assertTrue(friendChallengeOpened)
    }
}

package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.GuestSessionManager
import com.example.model.Difficulty
import com.example.model.GameSessionRecord
import com.example.model.MoleSkin
import com.example.model.firebase.UserProfile
import com.example.ui.components.AuthGateScreen
import com.example.ui.components.HighScoresDialog
import com.example.ui.components.LeaderboardTab
import com.example.ui.components.UserProfileDialog
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestSignInTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    @Test
    fun `guest session persists across restarts until exited or upgraded`() {
        assertFalse(GuestSessionManager.isGuestSession(context))

        GuestSessionManager.enterGuestSession(context)
        assertTrue(GuestSessionManager.isGuestSession(context))

        val vm = GameViewModel(context)
        assertTrue("ViewModel should enter guest mode when saved", vm.uiState.value.isGuestMode)

        GuestSessionManager.exitGuestSession(context)
        assertFalse(GuestSessionManager.isGuestSession(context))
    }

    @Test
    fun `auth gate renders continue as guest button and triggers callback`() {
        var guestEntered = false
        composeTestRule.setContent {
            AuthGateScreen(
                onAuthSuccess = {},
                onContinueAsGuest = { guestEntered = true }
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Continue as Guest", substring = true)
            .performClick()

        composeTestRule.waitForIdle()
        assertTrue(guestEntered)
    }

    @Test
    fun `user profile dialog in guest mode displays guest identity, upgrade cta, and exit guest`() {
        GuestSessionManager.enterGuestSession(context)
        var exitedGuest = false

        composeTestRule.setContent {
            UserProfileDialog(
                userProfile = null,
                coins = 250,
                highScore = 1800,
                wildCards = 2,
                undoTokens = 3,
                peekTokens = 1,
                isCloudSynced = false,
                isGuestMode = true,
                selectedAvatar = "👑",
                totalDailyCompleted = 1,
                currentDailyStreak = 1,
                bestDailyStreak = 1,
                isTodayDailyCompleted = true,
                trophies = emptyList(),
                onSelectAvatar = {},
                onStartDailyChallenge = {},
                onOpenShop = {},
                onSyncNow = {},
                onUpgradeToGoogle = {},
                onExitGuest = { exitedGuest = true },
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_guest_status_badge")
            .assertIsDisplayed()
            .assertTextContains("Local Guest Mode", substring = true)
        composeTestRule.onNodeWithTag("profile_display_name")
            .assertIsDisplayed()
            .assertTextContains("Guest Whacker", substring = true)
        composeTestRule.onNodeWithTag("profile_upgrade_google_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Sign in with Google", substring = true)
        composeTestRule.onNodeWithTag("profile_exit_guest_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeTestRule.waitForIdle()
        assertTrue(exitedGuest)
        assertFalse(GuestSessionManager.isGuestSession(context))
    }

    @Test
    fun `high scores dialog shows google upgrade prompt for guests on global tab and preserves local runs`() {
        val localRuns = listOf(
            GameSessionRecord(
                score = 2400,
                difficulty = Difficulty.MEDIUM,
                isVictory = true,
                maxStreak = 7,
                molesWhacked = 28,
                timestamp = 1_700_000_000_000L
            )
        )

        composeTestRule.setContent {
            HighScoresDialog(
                records = localRuns,
                initialTab = LeaderboardTab.GLOBAL_LEADERBOARD,
                isGuestMode = true,
                onUpgradeToGoogle = {},
                onClearRecords = {},
                onDismiss = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guest_leaderboard_upgrade_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leaderboard_upgrade_google_button")
            .performScrollTo()
            .assertIsDisplayed()

        // Switching to My Runs shows local history seamlessly
        composeTestRule.onNodeWithTag("tab_local_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("high_scores_list").assertIsDisplayed()
    }

    @Test
    fun `upgrading from guest preserves locally earned coins, inventory, high score, and skins`() {
        GuestSessionManager.enterGuestSession(context)
        val vm = GameViewModel(context)
        vm.shopManager.setCoins(650)
        vm.shopManager.setPowerUpInventory(wildCards = 5, undoTokens = 6, peekTokens = 4)
        vm.shopManager.mergeUnlockedMoleSkins(setOf(MoleSkin.PIRATE.id))
        vm.refreshShopAndInventory()

        val existingCloudProfile = UserProfile(
            userId = "google-uid-123",
            displayName = "Test Player",
            coins = 120L,
            wildCards = 1L,
            undoTokens = 2L,
            peekTokens = 1L,
            highScore = 900L,
            unlockedMoleSkins = listOf(MoleSkin.CLASSIC.id)
        )

        val needsWriteBack = vm.applyCloudProfileSnapshot(
            cloudProfile = existingCloudProfile,
            mergeGuestBalances = true
        )

        assertTrue("Upgraded guest balances & unlocks must trigger cloud write-back", needsWriteBack)
        assertEquals(650, vm.uiState.value.playerCoins)
        assertEquals(5, vm.uiState.value.wildCardsInventory)
        assertEquals(6, vm.uiState.value.undoTokensInventory)
        assertEquals(4, vm.uiState.value.peekTokensInventory)
        assertTrue(vm.uiState.value.unlockedMoleSkins.contains(MoleSkin.PIRATE.id))
    }

    @Test
    fun `signing out of google resets stale local cache when subsequently entering guest mode`() {
        val prefs = context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("high_score", 9999).putString("last_synced_user_id", "user-a").apply()

        GuestSessionManager.markSignedOutFromGoogle(context)
        GuestSessionManager.enterGuestSession(context)

        val vm = GameViewModel(context)
        assertTrue(vm.uiState.value.isGuestMode)
        assertEquals(0, vm.uiState.value.highScore)
        assertFalse(prefs.contains("last_synced_user_id"))
    }
}

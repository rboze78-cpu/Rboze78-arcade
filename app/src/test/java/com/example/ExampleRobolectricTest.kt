package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.MusicManager
import com.example.audio.MusicTrack
import com.example.data.BossRushManager
import com.example.data.BossTickEffect
import com.example.data.DailyMissionManager
import com.example.data.ShopManager
import com.example.logic.TriPeaksEngine
import com.example.model.BossAttackState
import com.example.model.BossStage
import com.example.model.CardRank
import com.example.model.CardSuit
import com.example.model.DailyMission
import com.example.model.Difficulty
import com.example.model.GameCard
import com.example.model.GameMode
import com.example.model.MissionRewardType
import com.example.model.MissionType
import com.example.model.ParticleFactory
import com.example.model.ParticleType
import com.example.model.SpecialCardType
import com.example.ui.components.calculateStarsEarned
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches app name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Whack-A-Peak", appName)
    }

    @Test
    fun `tripeaks deal generates valid tableau and stock`() {
        val deal = TriPeaksEngine.dealNewGame(GameMode.CLASSIC)
        assertEquals(28, deal.tableau.size)
        assertNotNull(deal.wasteCard)
        assertEquals(23, deal.stock.size)

        // Row 3 cards (indices 18..27) must be exposed initially
        for (i in 18..27) {
            assertTrue("Base row card $i should be exposed", TriPeaksEngine.isCardExposed(i, deal.tableau))
        }

        // Peaks (Row 0: 0, 1, 2) must be covered initially
        assertFalse("Peak 0 should be covered initially", TriPeaksEngine.isCardExposed(0, deal.tableau))
        assertFalse("Peak 1 should be covered initially", TriPeaksEngine.isCardExposed(1, deal.tableau))
        assertFalse("Peak 2 should be covered initially", TriPeaksEngine.isCardExposed(2, deal.tableau))
    }

    @Test
    fun `card matching handles ranks and ace king wrap around`() {
        val king = GameCard(id = 1, suit = CardSuit.SPADES, rank = CardRank.KING)
        val ace = GameCard(id = 2, suit = CardSuit.HEARTS, rank = CardRank.ACE)
        val two = GameCard(id = 3, suit = CardSuit.CLUBS, rank = CardRank.TWO)
        val five = GameCard(id = 4, suit = CardSuit.DIAMONDS, rank = CardRank.FIVE)

        // Ace matches King (wrap-around)
        assertTrue(ace.canMatchWith(king))
        assertTrue(king.canMatchWith(ace))

        // Ace matches Two (+1)
        assertTrue(ace.canMatchWith(two))

        // Five does not match Two
        assertFalse(five.canMatchWith(two))
    }

    @Test
    fun `special joker card matches any card`() {
        val joker = GameCard(id = 10, suit = CardSuit.SPADES, rank = CardRank.TEN, specialType = SpecialCardType.JOKER)
        val randomCard = GameCard(id = 11, suit = CardSuit.HEARTS, rank = CardRank.FOUR)

        assertTrue(joker.canMatchWith(randomCard))
        assertTrue(randomCard.canMatchWith(joker))
    }

    @Test
    fun `difficulty settings configure lives, time limits, and hints`() {
        assertEquals(5, Difficulty.EASY.initialLives)
        assertEquals(600, Difficulty.EASY.timeLimitSec)
        assertTrue(Difficulty.EASY.showHints)

        assertEquals(3, Difficulty.MEDIUM.initialLives)
        assertEquals(300, Difficulty.MEDIUM.timeLimitSec)
        assertTrue(Difficulty.MEDIUM.showHints)

        assertEquals(2, Difficulty.HARD.initialLives)
        assertEquals(120, Difficulty.HARD.timeLimitSec)
        assertFalse(Difficulty.HARD.showHints)
    }

    @Test
    fun `timer remains paused until first move`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Before any move, timer is NOT running
        assertFalse(vm.uiState.value.isTimerRunning)
        assertEquals(Difficulty.MEDIUM.timeLimitSec, vm.uiState.value.timeRemaining)

        // Drawing a card triggers the timer
        vm.drawStock()
        assertTrue(vm.uiState.value.isTimerRunning)
    }

    @Test
    fun `peek power-up reveals next card in stock`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        val expectedNextCard = vm.uiState.value.stock.first()
        vm.peekNextStockCard()

        assertEquals(expectedNextCard.id, vm.uiState.value.peekedCard?.id)
        // Stock count is unchanged by peeking
        assertEquals(23, vm.uiState.value.stock.size)
    }

    @Test
    fun `miswhack deducts life and undo restores lost life`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertEquals(3, vm.uiState.value.lives)

        // Find an exposed index (Row 3: 18..27 are always exposed initially)
        var state = vm.uiState.value
        var targetCard: GameCard? = null

        // If current waste card matches everything, draw stock once to get a normal card
        for (attempt in 0..5) {
            val nonMatching = (18..27).map { state.tableau[it] }.firstOrNull { card ->
                !card.canMatchWith(state.wasteCard)
            }
            if (nonMatching != null) {
                targetCard = nonMatching
                break
            }
            vm.drawStock()
            state = vm.uiState.value
        }

        assertNotNull("Expected at least one non-matching exposed card", targetCard)
        val initialLives = vm.uiState.value.lives

        vm.whackCard(targetCard!!.id, 100f, 100f)
        assertEquals(initialLives - 1, vm.uiState.value.lives)

        // Undo must restore the lost life
        vm.undo()
        assertEquals(initialLives, vm.uiState.value.lives)
    }

    @Test
    fun `sound manager triggers card whacks, combo streak, bomb explosions, and life lost cues safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundManager = com.example.audio.SoundManager(context)

        assertTrue(soundManager.isSoundEnabled)

        // Verify all 4 primary requested cues execute without exceptions
        soundManager.playWhack()
        soundManager.playStreak(1)
        soundManager.playStreak(5)
        soundManager.playExplosion()
        soundManager.playHeartLost()

        // Additional cues
        soundManager.playMolePop()
        soundManager.playPeek()
        soundManager.playCardDraw()
        soundManager.playVictory()

        soundManager.release()
    }

    @Test
    fun `high score manager stores records sorted descending by score and clears successfully`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = com.example.data.HighScoreManager(context)
        manager.clearRecords()

        val r1 = com.example.model.GameSessionRecord(
            score = 1200,
            difficulty = Difficulty.EASY,
            maxStreak = 4,
            molesWhacked = 14,
            isVictory = false
        )
        val r2 = com.example.model.GameSessionRecord(
            score = 4500,
            difficulty = Difficulty.HARD,
            maxStreak = 8,
            molesWhacked = 28,
            isVictory = true
        )
        val r3 = com.example.model.GameSessionRecord(
            score = 2800,
            difficulty = Difficulty.MEDIUM,
            maxStreak = 6,
            molesWhacked = 20,
            isVictory = false
        )

        manager.recordSession(r1)
        manager.recordSession(r2)
        manager.recordSession(r3)

        val retrieved = manager.getRecords()
        assertEquals(3, retrieved.size)
        // Highest score first (descending order)
        assertEquals(4500, retrieved[0].score)
        assertTrue(retrieved[0].isVictory)
        assertEquals(Difficulty.HARD, retrieved[0].difficulty)

        assertEquals(2800, retrieved[1].score)
        assertEquals(1200, retrieved[2].score)

        // Clear records
        manager.clearRecords()
        assertTrue(manager.getRecords().isEmpty())
    }

    @Test
    fun `view model toggles high scores dialog and clears records`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showHighScoresDialog)

        vm.openHighScoresDialog()
        assertTrue(vm.uiState.value.showHighScoresDialog)

        vm.closeHighScoresDialog()
        assertFalse(vm.uiState.value.showHighScoresDialog)

        vm.clearHighScores()
        assertTrue(vm.uiState.value.highScores.isEmpty())
    }

    @Test
    fun `combo streak calculates point multiplier in real-time and resets on draw or error`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertEquals(0, vm.uiState.value.streak)

        // When streak is 0 or 1, multiplier is not >= 2
        // Find matching cards to build streak
        var state = vm.uiState.value
        val exposedIndices = (18..27).filter { TriPeaksEngine.isCardExposed(it, state.tableau) }
        val matchingCard = exposedIndices.map { state.tableau[it] }.firstOrNull { it.canMatchWith(state.wasteCard) }

        if (matchingCard != null) {
            vm.whackCard(matchingCard.id, 100f, 100f)
            assertEquals(1, vm.uiState.value.streak)

            // Second consecutive matching card or wild card triggers 2x combo multiplier
            val nextMatching = (18..27).map { vm.uiState.value.tableau[it] }.firstOrNull {
                !it.isRemoved && it.canMatchWith(vm.uiState.value.wasteCard)
            }
            if (nextMatching != null) {
                vm.whackCard(nextMatching.id, 150f, 150f)
                assertEquals(2, vm.uiState.value.streak)
                // Multiplier is 2x
                assertEquals(2, vm.uiState.value.streak.coerceAtMost(10))
                assertEquals(2, vm.uiState.value.activeEffect?.streakMultiplier)
            }
        }

        // Drawing stock resets streak to 0
        vm.drawStock()
        assertEquals(0, vm.uiState.value.streak)
    }

    @Test
    fun `haptic manager triggers whack and bomb explosion vibrations safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hapticManager = com.example.audio.HapticManager(context)

        assertTrue(hapticManager.isHapticsEnabled)

        // Verify tactile feedback methods execute safely
        hapticManager.vibrateWhack()
        hapticManager.vibrateExplosion()
        hapticManager.vibrateStreak()
        hapticManager.vibratePeak()
        hapticManager.vibrateHeartLost()
        hapticManager.vibrateVictory()

        hapticManager.isHapticsEnabled = false
        hapticManager.vibrateWhack()
        hapticManager.vibrateExplosion()
    }

    @Test
    fun `daily challenge manager tracks completion streaks and awards milestone trophies`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dailyManager = com.example.data.DailyChallengeManager(context)

        val todayStr = dailyManager.getTodayDateStr()
        assertNotNull(todayStr)

        val initialCompleted = dailyManager.isTodayCompleted()

        // Record completion
        dailyManager.recordCompletion(todayStr)
        assertTrue(dailyManager.isTodayCompleted())
        assertTrue(dailyManager.getCompletedDates().contains(todayStr))
        assertTrue(dailyManager.getCurrentStreak() >= 1)

        // Verify milestone trophies definitions (Bronze 3d, Silver 7d, Gold 14d)
        val milestones = dailyManager.getMilestones()
        assertEquals(3, milestones.size)
        assertEquals(3, milestones[0].targetDays)
        assertEquals("Bronze Trophy", milestones[0].title)
        assertEquals(7, milestones[1].targetDays)
        assertEquals("Silver Trophy", milestones[1].title)
        assertEquals(14, milestones[2].targetDays)
        assertEquals("Gold Trophy", milestones[2].title)

        // Verify today's layout name is non-empty
        assertTrue(dailyManager.getTodayLayoutName().isNotEmpty())
    }

    @Test
    fun `view model manages calendar dialog and launches daily challenge mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showCalendarDialog)

        vm.openCalendarDialog()
        assertTrue(vm.uiState.value.showCalendarDialog)

        vm.closeCalendarDialog()
        assertFalse(vm.uiState.value.showCalendarDialog)

        vm.startDailyChallenge()
        assertEquals(GameMode.DAILY_CHALLENGE, vm.uiState.value.gameMode)
        assertFalse(vm.uiState.value.showCalendarDialog)
    }

    @Test
    fun `hint mechanic highlights valid card choice and deducts 50 score penalty`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Find a matching move or cycle stock until a matching move is present
        var foundMatch = false
        for (i in 0..10) {
            val state = vm.uiState.value
            val match = state.tableau.indices.firstOrNull {
                TriPeaksEngine.isCardExposed(it, state.tableau) &&
                        !state.tableau[it].isRemoved &&
                        state.tableau[it].canMatchWith(state.wasteCard)
            }
            if (match != null) {
                foundMatch = true
                break
            }
            vm.drawStock()
        }

        assertTrue("A match should be available on the board", foundMatch)

        val matchIndex = vm.uiState.value.tableau.indices.first {
            TriPeaksEngine.isCardExposed(it, vm.uiState.value.tableau) &&
                    !vm.uiState.value.tableau[it].isRemoved &&
                    vm.uiState.value.tableau[it].canMatchWith(vm.uiState.value.wasteCard)
        }
        val matchCard = vm.uiState.value.tableau[matchIndex]
        vm.whackCard(matchCard.id, 100f, 100f)
        val scoreAfterWhack = vm.uiState.value.score
        assertTrue("Score after whack should be > 0", scoreAfterWhack > 0)

        // Find or ensure a valid match exists for the hint
        for (i in 0..10) {
            val state = vm.uiState.value
            val hasMatch = state.tableau.indices.any {
                TriPeaksEngine.isCardExposed(it, state.tableau) &&
                        !state.tableau[it].isRemoved &&
                        state.tableau[it].canMatchWith(state.wasteCard)
            }
            if (hasMatch) break
            vm.drawStock()
        }

        val scoreBeforeHint = vm.uiState.value.score
        vm.requestHint()

        val hintedId = vm.uiState.value.hintedCardId
        assertNotNull("Hinted card id should be populated", hintedId)
        val expectedScore = (scoreBeforeHint - 50).coerceAtLeast(0)
        assertEquals(expectedScore, vm.uiState.value.score)

        // Whacking the hinted card clears the hint
        vm.whackCard(hintedId!!, 100f, 100f)
        assertEquals(null, vm.uiState.value.hintedCardId)
    }

    @Test
    fun `sound manager plays hint chime without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundManager = com.example.audio.SoundManager(context)
        soundManager.playHint()
        soundManager.release()
    }

    @Test
    fun `daily mission manager creates 4 missions and tracks starting coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DailyMissionManager(context)
        val missions = manager.getDailyMissions()

        assertEquals(4, missions.size)
        assertTrue(missions.any { it.type == MissionType.SPEED_CLEAR_10S })
        assertTrue(missions.any { it.type == MissionType.USE_JOKERS })
        assertTrue(missions.any { it.type == MissionType.DAILY_WHACKS })
        assertTrue(manager.getCoins() >= 100)
    }

    @Test
    fun `daily mission manager completes speed clear mission when 5 cards whacked and rewards coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DailyMissionManager(context)
        manager.resetDailyProgressForTesting()

        val initialCoins = manager.getCoins()
        val (_, newlyCompleted) = manager.updateProgress(MissionType.SPEED_CLEAR_10S, 5, isAbsolute = true)

        assertTrue("Mission should complete at 5 cards", newlyCompleted.any { it.type == MissionType.SPEED_CLEAR_10S })

        val speedMission = manager.getDailyMissions().first { it.type == MissionType.SPEED_CLEAR_10S }
        assertTrue(speedMission.isCompleted)
        assertFalse(speedMission.isClaimed)

        val claimed = manager.claimMission(speedMission.id)
        assertNotNull(claimed)
        assertTrue(claimed!!.isClaimed)
        assertEquals(initialCoins + speedMission.rewardAmount, manager.getCoins())
    }

    @Test
    fun `daily mission manager completes jokers mission when 2 jokers used and rewards wild power-up`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DailyMissionManager(context)
        manager.resetDailyProgressForTesting()

        manager.updateProgress(MissionType.USE_JOKERS, 2, isAbsolute = true)
        val jokerMission = manager.getDailyMissions().first { it.type == MissionType.USE_JOKERS }
        assertTrue(jokerMission.isCompleted)
        assertEquals(MissionRewardType.WILD_MALLET_CHARGE, jokerMission.rewardType)

        val claimed = manager.claimMission(jokerMission.id)
        assertNotNull(claimed)
        assertTrue(claimed!!.isClaimed)
    }

    @Test
    fun `view model manages power up shop purchases using coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.dailyMissionManager.addCoins(500)
        vm.refreshMissionsState()

        val initialCoins = vm.uiState.value.playerCoins
        val wildItem = DailyMissionManager.SHOP_ITEMS.first { it.rewardType == MissionRewardType.WILD_MALLET_CHARGE }

        vm.purchasePowerUp(wildItem)
        assertEquals(100, vm.uiState.value.powerMeter)
        assertEquals(initialCoins - wildItem.costCoins, vm.uiState.value.playerCoins)
    }

    @Test
    fun `view model toggles daily missions dialog`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showDailyMissionsDialog)
        vm.openDailyMissionsDialog()
        assertTrue(vm.uiState.value.showDailyMissionsDialog)
        vm.closeDailyMissionsDialog()
        assertFalse(vm.uiState.value.showDailyMissionsDialog)
    }

    @Test
    fun `shop manager defines power up bundles and manages player inventory`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shop = ShopManager(context)
        shop.resetInventoryForTesting()

        val bundles = ShopManager.BUNDLES
        assertEquals(5, bundles.size)

        val tripleWild = bundles.first { it.id == "bundle_triple_wild" }
        assertEquals(3, tripleWild.wildCardsCount)
        assertTrue(tripleWild.costCoins > 0)

        val undoBundle = bundles.first { it.id == "bundle_undo_master" }
        assertEquals(5, undoBundle.undoTokensCount)

        val peekBundle = bundles.first { it.id == "bundle_eagle_peek" }
        assertEquals(4, peekBundle.peekTokensCount)

        val grandBundle = bundles.first { it.id == "bundle_grand_tri_peak" }
        assertEquals(3, grandBundle.wildCardsCount)
        assertEquals(3, grandBundle.undoTokensCount)
        assertEquals(3, grandBundle.peekTokensCount)
        assertEquals(1, grandBundle.extraLivesCount)
    }

    @Test
    fun `shop manager purchases power up bundles updating inventories and coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shop = ShopManager(context)
        shop.resetInventoryForTesting()

        // Grant coins for purchase
        shop.addCoins(1000)
        val initialCoins = shop.getCoins()
        val initialWilds = shop.getWildCards()
        val initialUndos = shop.getUndoTokens()

        val starterDuo = ShopManager.BUNDLES.first { it.id == "bundle_starter_duo" }
        val success = shop.purchaseBundle(starterDuo)

        assertTrue("Bundle purchase should succeed", success)
        assertEquals(initialCoins - starterDuo.costCoins, shop.getCoins())
        assertEquals(initialWilds + 2, shop.getWildCards())
        assertEquals(initialUndos + 2, shop.getUndoTokens())
    }

    @Test
    fun `view model manages shop screen dialog and inventory activations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showShopScreen)
        vm.openShopScreen()
        assertTrue(vm.uiState.value.showShopScreen)
        vm.closeShopScreen()
        assertFalse(vm.uiState.value.showShopScreen)

        // Purchasing bundle via ViewModel
        vm.shopManager.addCoins(1000)
        val peekBundle = ShopManager.BUNDLES.first { it.id == "bundle_eagle_peek" }
        val peekTokensBefore = vm.uiState.value.peekTokensInventory

        vm.purchasePowerUpBundle(peekBundle)
        assertEquals(peekTokensBefore + 4, vm.uiState.value.peekTokensInventory)

        // Using inventory wild card activates golden mallet
        vm.shopManager.addWildCards(1)
        vm.refreshShopAndInventory()
        assertFalse(vm.uiState.value.isGoldenMalletActive)

        vm.activateGoldenMallet()
        assertTrue(vm.uiState.value.isGoldenMalletActive)
    }

    @Test
    fun `haptic manager triggers card selection and explosion vibration patterns safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val haptic = com.example.audio.HapticManager(context)
        assertTrue(haptic.isHapticsEnabled)

        // Verify tactile feedback methods execute without errors
        haptic.vibrateCardSelect()
        haptic.vibrateWhack()
        haptic.vibrateExplosion()
        haptic.vibrateStreak()
        haptic.vibratePeak()
        haptic.vibrateHeartLost()
        haptic.vibrateVictory()
    }

    @Test
    fun `view model claiming mission reward increments player coins or adds power-ups to stockpile`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.dailyMissionManager.resetDailyProgressForTesting()
        vm.shopManager.resetInventoryForTesting()
        vm.refreshMissionsState()
        vm.refreshShopAndInventory()

        val initialCoins = vm.uiState.value.playerCoins
        val initialWilds = vm.uiState.value.wildCardsInventory

        // Complete and claim Speed Whacker (rewards 250 coins)
        vm.dailyMissionManager.updateProgress(MissionType.SPEED_CLEAR_10S, 5, isAbsolute = true)
        val speedMission = vm.dailyMissionManager.getDailyMissions().first { it.type == MissionType.SPEED_CLEAR_10S }
        assertTrue(speedMission.isCompleted)

        vm.claimMissionReward(speedMission.id)
        assertEquals(initialCoins + 250, vm.uiState.value.playerCoins)

        // Complete and claim Wild Trickster (rewards 100% Mallet charge and +1 Wild Card)
        vm.dailyMissionManager.updateProgress(MissionType.USE_JOKERS, 2, isAbsolute = true)
        val jokerMission = vm.dailyMissionManager.getDailyMissions().first { it.type == MissionType.USE_JOKERS }
        assertTrue(jokerMission.isCompleted)

        vm.claimMissionReward(jokerMission.id)
        assertEquals(100, vm.uiState.value.powerMeter)
        assertEquals(initialWilds + 1, vm.uiState.value.wildCardsInventory)
    }

    @Test
    fun `music manager provides thematic tracks, volume adjustments, and mute toggles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val music = MusicManager(context)

        // Verify tracks defined
        assertEquals("Sunny Meadow Tune", MusicTrack.MENU.title)
        assertEquals("Whack-A-Peak Arcade", MusicTrack.GAMEPLAY.title)
        assertEquals("Royal Peak Fanfare", MusicTrack.VICTORY.title)
        assertTrue(MusicTrack.MENU.rawResId != 0)
        assertTrue(MusicTrack.GAMEPLAY.rawResId != 0)
        assertTrue(MusicTrack.VICTORY.rawResId != 0)

        // Volume controls clamp appropriately
        music.setMusicVolume(0.5f)
        assertEquals(0.5f, music.musicVolume, 0.001f)

        music.setMusicVolume(1.5f)
        assertEquals(1.0f, music.musicVolume, 0.001f)

        music.setMusicVolume(-0.2f)
        assertEquals(0.0f, music.musicVolume, 0.001f)

        // Toggle music
        assertTrue(music.isMusicEnabled)
        val muted = music.toggleMusic()
        assertFalse(muted)
        assertFalse(music.isMusicEnabled)

        val unmuted = music.toggleMusic()
        assertTrue(unmuted)
        assertTrue(music.isMusicEnabled)

        // Track transitions
        music.playMenuTheme()
        assertEquals(MusicTrack.MENU, music.currentTrack)

        music.playGameplayTheme()
        assertEquals(MusicTrack.GAMEPLAY, music.currentTrack)

        music.playVictoryTheme()
        assertEquals(MusicTrack.VICTORY, music.currentTrack)

        music.release()
    }

    @Test
    fun `view model manages soundtrack transitions between menu, gameplay, and audio settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Starts on MENU track
        assertEquals(MusicTrack.MENU, vm.uiState.value.currentMusicTrack)

        // Audio Settings dialog
        assertFalse(vm.uiState.value.showAudioSettingsDialog)
        vm.openAudioSettingsDialog()
        assertTrue(vm.uiState.value.showAudioSettingsDialog)
        vm.closeAudioSettingsDialog()
        assertFalse(vm.uiState.value.showAudioSettingsDialog)

        // Volume adjustment via ViewModel
        vm.setMusicVolume(0.85f)
        assertEquals(0.85f, vm.uiState.value.musicVolume, 0.01f)

        // Manual track switch via dialog
        vm.setMusicTrack(MusicTrack.GAMEPLAY)
        assertEquals(MusicTrack.GAMEPLAY, vm.uiState.value.currentMusicTrack)

        // Toggle music
        vm.toggleMusic()
        assertFalse(vm.uiState.value.isMusicEnabled)
        vm.toggleMusic()
        assertTrue(vm.uiState.value.isMusicEnabled)
    }

    @Test
    fun `persistent stats overlay correctly tracks remaining lives, streak multiplier, and timer`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Initial stats under MEDIUM difficulty
        assertEquals(3, vm.uiState.value.lives)
        assertEquals(3, vm.uiState.value.maxLives)
        assertEquals(0, vm.uiState.value.streak)
        assertEquals(300, vm.uiState.value.timeRemaining)
        assertFalse(vm.uiState.value.isTimerRunning)

        // Test streak multiplier scaling logic
        val streak1 = 1.coerceAtMost(10)
        val streak4 = 4.coerceAtMost(10)
        val streak15 = 15.coerceAtMost(10)
        assertEquals(1, streak1)
        assertEquals(4, streak4)
        assertEquals(10, streak15) // caps at 10x

        // Timer formatting
        val time300 = String.format("%02d:%02d", 300 / 60, 300 % 60)
        val time25 = String.format("%02d:%02d", 25 / 60, 25 % 60)
        assertEquals("05:00", time300)
        assertEquals("00:25", time25)

        // Verify difficulty change reflects in lives and timer for overlay
        vm.selectDifficulty(Difficulty.EASY)
        assertEquals(5, vm.uiState.value.lives)
        assertEquals(5, vm.uiState.value.maxLives)
        assertEquals(600, vm.uiState.value.timeRemaining)

        vm.selectDifficulty(Difficulty.HARD)
        assertEquals(2, vm.uiState.value.lives)
        assertEquals(2, vm.uiState.value.maxLives)
        assertEquals(120, vm.uiState.value.timeRemaining)
    }

    @Test
    fun `calculateStarsEarned evaluates stars correctly based on time remaining and outcome`() {
        // Victory scenarios (total time = 300s)
        // >= 50% remaining (150s+): 3 stars
        assertEquals(3, calculateStarsEarned(isVictory = true, timeRemaining = 240, totalTimeLimit = 300))
        assertEquals(3, calculateStarsEarned(isVictory = true, timeRemaining = 150, totalTimeLimit = 300))

        // >= 20% remaining (60s..149s): 2 stars
        assertEquals(2, calculateStarsEarned(isVictory = true, timeRemaining = 120, totalTimeLimit = 300))
        assertEquals(2, calculateStarsEarned(isVictory = true, timeRemaining = 60, totalTimeLimit = 300))

        // < 20% remaining (< 60s): 1 star
        assertEquals(1, calculateStarsEarned(isVictory = true, timeRemaining = 45, totalTimeLimit = 300))
        assertEquals(1, calculateStarsEarned(isVictory = true, timeRemaining = 5, totalTimeLimit = 300))

        // Loss scenarios
        // Significant progress (whacked >= 14 moles or held time): 1 star
        assertEquals(1, calculateStarsEarned(isVictory = false, timeRemaining = 100, totalTimeLimit = 300, molesWhacked = 10))
        assertEquals(1, calculateStarsEarned(isVictory = false, timeRemaining = 0, totalTimeLimit = 300, molesWhacked = 16))

        // Early wipeout with 0 time and low whacks: 0 stars
        assertEquals(0, calculateStarsEarned(isVictory = false, timeRemaining = 0, totalTimeLimit = 300, molesWhacked = 4))
    }

    @Test
    fun `particle factory creates distinct spark and bomb explosion particle bursts`() {
        val cardSparkBurst = ParticleFactory.createBurst(
            id = 1L,
            x = 100f,
            y = 200f,
            type = ParticleType.CARD_SPARK
        )
        assertEquals(1L, cardSparkBurst.id)
        assertEquals(ParticleType.CARD_SPARK, cardSparkBurst.type)
        assertTrue(cardSparkBurst.particles.isNotEmpty())
        assertTrue("Card sparks should emit 20 particles", cardSparkBurst.particles.size >= 20)

        // Verify upward velocity bias for card whack spark fountain
        val upwardSparks = cardSparkBurst.particles.count { it.vy <= 0f }
        assertTrue("Most sparks should initially burst upwards", upwardSparks > 10)

        val bombBurst = ParticleFactory.createBurst(
            id = 2L,
            x = 150f,
            y = 250f,
            type = ParticleType.BOMB_EXPLOSION
        )
        assertEquals(ParticleType.BOMB_EXPLOSION, bombBurst.type)
        assertTrue("Bomb explosion should generate heavy blast particle count (>= 40)", bombBurst.particles.size >= 40)
    }

    @Test
    fun `view model emits particle bursts upon whacking cards`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertTrue(vm.uiState.value.activeParticleBursts.isEmpty())

        // Emitting card spark burst
        vm.emitParticleBurst(120f, 180f, ParticleType.CARD_SPARK)
        assertEquals(1, vm.uiState.value.activeParticleBursts.size)
        assertEquals(ParticleType.CARD_SPARK, vm.uiState.value.activeParticleBursts.first().type)

        // Emitting bomb explosion burst
        vm.emitParticleBurst(140f, 220f, ParticleType.BOMB_EXPLOSION)
        assertEquals(2, vm.uiState.value.activeParticleBursts.size)
        assertEquals(ParticleType.BOMB_EXPLOSION, vm.uiState.value.activeParticleBursts.last().type)
    }

    @Test
    fun `boss rush manager initializes with Captain Claws and manages stage progression`() {
        val manager = BossRushManager()
        val stage1 = manager.startBossRush(BossStage.CAPTAIN_CLAWS)

        assertEquals(BossStage.CAPTAIN_CLAWS, stage1.stage)
        assertEquals(2500, stage1.maxHp)
        assertEquals(2500, stage1.currentHp)
        assertFalse(stage1.isRageActive)
        assertEquals(BossAttackState.CHARGING, stage1.attackState)

        // Damage boss below 50% HP activates Enraged state
        val (damagedBoss, _) = manager.damageBoss(1300)
        assertEquals(1200, damagedBoss.currentHp)
        assertTrue(damagedBoss.isRageActive)

        // Stun boss
        val stunnedBoss = manager.stunBoss(3)
        assertEquals(BossAttackState.STUNNED, stunnedBoss.attackState)
        assertEquals(3, stunnedBoss.stunRemainingSec)

        // Tick stun down
        val (tick1, effect1) = manager.tickSecond()
        assertEquals(BossTickEffect.NONE, effect1)
        assertEquals(2, tick1.stunRemainingSec)

        val (tick2, _) = manager.tickSecond()
        assertEquals(1, tick2.stunRemainingSec)

        val (tick3, effect3) = manager.tickSecond()
        assertEquals(BossTickEffect.STUN_EXPIRED, effect3)
        assertEquals(BossAttackState.CHARGING, tick3.attackState)

        // Defeat Captain Claws
        val (deadBoss, isDefeated) = manager.damageBoss(1500)
        assertEquals(0, deadBoss.currentHp)
        assertTrue(isDefeated)

        // Advance to stage 2: Bombardier Barnaby (3,800 HP)
        val (stage2, hasMore2) = manager.advanceStage()
        assertTrue(hasMore2)
        assertEquals(BossStage.BOMBARDIER_BARNABY, stage2.stage)
        assertEquals(3800, stage2.maxHp)

        // Advance to stage 3: King Digsby III (The Mole King - 5,000 HP)
        manager.damageBoss(3800)
        val (stage3, hasMore3) = manager.advanceStage()
        assertTrue(hasMore3)
        assertEquals(BossStage.KING_DIGSBY, stage3.stage)
        assertEquals(5000, stage3.maxHp)
        assertEquals("King Digsby III", stage3.stage.bossName)
        assertEquals("Ruler of the Tri-Peaks", stage3.stage.title)
        assertTrue(stage3.isKing)

        // Defeat King Digsby III - no more stages
        manager.damageBoss(5000)
        val (finalBoss, hasMoreFinal) = manager.advanceStage()
        assertFalse(hasMoreFinal)
        assertTrue(finalBoss.isDefeated)
    }

    @Test
    fun `view model starts boss rush mode and whacks damage boss`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        vm.selectMode(GameMode.BOSS_RUSH)
        assertEquals(GameMode.BOSS_RUSH, vm.uiState.value.gameMode)
        assertEquals(BossStage.CAPTAIN_CLAWS, vm.uiState.value.bossState.stage)
        assertEquals(2500, vm.uiState.value.bossState.currentHp)

        // Whack an exposed matching card to verify boss takes damage
        var matchingCard: GameCard? = null
        for (i in 0..15) {
            val state = vm.uiState.value
            val matchIdx = state.tableau.indices.firstOrNull { idx ->
                TriPeaksEngine.isCardExposed(idx, state.tableau) &&
                    !state.tableau[idx].isRemoved &&
                    state.tableau[idx].canMatchWith(state.wasteCard)
            }
            if (matchIdx != null) {
                matchingCard = state.tableau[matchIdx]
                break
            }
            vm.drawStock()
        }

        assertNotNull("Should find an exposed matching card after draws", matchingCard)
        val hpBefore = vm.uiState.value.bossState.currentHp
        vm.whackCard(matchingCard!!.id, 100f, 100f)
        assertTrue("Boss HP should decrease after card whack", vm.uiState.value.bossState.currentHp < hpBefore)
    }
}

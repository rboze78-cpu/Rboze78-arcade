package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HapticIntensity
import com.example.audio.HapticManager
import com.example.audio.HapticPattern
import com.example.audio.MusicManager
import com.example.audio.MusicTrack
import com.example.data.BossRushManager
import com.example.data.BossTickEffect
import com.example.data.DailyChallengeManager
import com.example.data.DailyMissionManager
import com.example.data.ShopManager
import com.example.logic.TriPeaksEngine
import com.example.logic.TutorialEngine
import com.example.model.TutorialHighlightTarget
import com.example.model.TutorialStep
import com.example.model.BossAttackState
import com.example.model.BossStage
import com.example.model.MoleKingAttackType
import com.example.model.MoleKingSpritePhase
import com.example.model.MoleKingTelegraph
import com.example.model.CardRank
import com.example.model.CardSuit
import com.example.model.DailyMission
import com.example.model.Difficulty
import com.example.model.GameCard
import com.example.model.GameMode
import com.example.model.MoleSkin
import com.example.model.MissionRewardType
import com.example.model.MissionType
import com.example.model.ParticleFactory
import com.example.model.ParticleType
import com.example.model.SpecialCardType
import com.example.audio.SoundManager
import com.example.data.AdPlacement
import com.example.data.RewardedAdManager
import com.example.data.db.GameResultEntity
import com.example.data.db.GameResultRepository
import com.example.data.db.WhackAPeakDatabase
import com.example.ui.components.calculateStarsEarned
import com.example.viewmodel.GameViewModel
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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

        // Additional cues including new power-up and mole cues
        soundManager.playMolePop()
        soundManager.playPeek()
        soundManager.playUndo()
        soundManager.playWildPowerUp()
        soundManager.playBombDetonation()
        soundManager.playCardDraw()
        soundManager.playVictory()

        // Volume adjustment
        soundManager.soundVolume = 0.75f
        assertEquals(0.75f, soundManager.soundVolume, 0.01f)
        soundManager.testSoundEffect()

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

    @Test
    fun `user profile UI manages player avatar selection, coin totals, daily challenge summary and earned trophies`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Initial default avatar
        assertEquals("👑", vm.uiState.value.selectedAvatar)

        // Select new avatar
        vm.selectAvatar("🦔")
        assertEquals("🦔", vm.uiState.value.selectedAvatar)

        vm.selectAvatar("🦅")
        assertEquals("🦅", vm.uiState.value.selectedAvatar)

        // Profile dialog open / close
        assertFalse(vm.uiState.value.showPlayerProfileDialog)
        vm.openPlayerProfileDialog()
        assertTrue(vm.uiState.value.showPlayerProfileDialog)

        // Verify Daily Challenge summary metrics
        val dailyCompleted = vm.uiState.value.totalDailyCompleted
        val currentStreak = vm.uiState.value.dailyStreak
        val bestStreak = vm.uiState.value.bestDailyStreak
        assertTrue(dailyCompleted >= 0)
        assertTrue(currentStreak >= 0)
        assertTrue(bestStreak >= 0)

        // Verify Trophies are populated with all profile milestones
        val trophies = vm.uiState.value.trophyMilestones
        assertTrue("Trophies should have milestones", trophies.isNotEmpty())
        assertTrue(trophies.any { it.id == "bronze" })
        assertTrue(trophies.any { it.id == "silver" })
        assertTrue(trophies.any { it.id == "gold" })
        assertTrue(trophies.any { it.id == "boss_slayer" })
        assertTrue(trophies.any { it.id == "coin_vault" })

        // Check Coin Vault reflects shop manager coins
        assertEquals(vm.shopManager.getCoins(), vm.uiState.value.playerCoins)

        vm.closePlayerProfileDialog()
        assertFalse(vm.uiState.value.showPlayerProfileDialog)
    }

    @Test
    fun `daily challenge manager computes trophy milestone progress for bronze, silver and gold milestones`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dailyManager = DailyChallengeManager(context)

        val milestones = dailyManager.getMilestones()
        assertEquals(3, milestones.size)

        val bronze = milestones.first { it.id == "bronze" }
        assertEquals(3, bronze.targetDays)
        assertEquals(3, bronze.progressMax)
        assertTrue(bronze.progressCurrent >= 0)

        val allMilestones = dailyManager.getAllProfileMilestones(coins = 750, bossesDefeated = 1)
        assertEquals(6, allMilestones.size)

        val coinTrophy = allMilestones.first { it.id == "coin_vault" }
        assertTrue("Coin trophy should be unlocked at 750 coins", coinTrophy.isUnlocked)
        assertEquals(500, coinTrophy.progressCurrent)

        val bossTrophy = allMilestones.first { it.id == "boss_slayer" }
        assertTrue("Boss trophy should be unlocked with 1 defeat", bossTrophy.isUnlocked)
    }

    @Test
    fun `settings screen manages background music, sound effects volume and haptic feedback intensity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Initial settings
        assertTrue(vm.uiState.value.isMusicEnabled)
        assertTrue(vm.uiState.value.isSoundEnabled)
        assertTrue(vm.uiState.value.isHapticsEnabled)
        assertEquals(HapticIntensity.MEDIUM, vm.uiState.value.hapticIntensity)

        // Settings dialog open & close
        assertFalse(vm.uiState.value.showSettingsDialog)
        vm.openSettingsDialog()
        assertTrue(vm.uiState.value.showSettingsDialog)
        assertTrue(vm.uiState.value.showAudioSettingsDialog)

        // Music toggle and volume
        vm.toggleMusic()
        assertFalse(vm.uiState.value.isMusicEnabled)
        vm.toggleMusic()
        assertTrue(vm.uiState.value.isMusicEnabled)

        vm.setMusicVolume(0.45f)
        assertEquals(0.45f, vm.uiState.value.musicVolume, 0.01f)

        // Sound effects toggle and volume
        vm.toggleSound()
        assertFalse(vm.uiState.value.isSoundEnabled)
        vm.toggleSound()
        assertTrue(vm.uiState.value.isSoundEnabled)

        vm.setSoundVolume(0.8f)
        assertEquals(0.8f, vm.uiState.value.soundVolume, 0.01f)

        // Sound effect test trigger
        vm.testSoundEffect()

        // Haptic feedback toggle and intensity levels
        vm.toggleHaptics()
        assertFalse(vm.uiState.value.isHapticsEnabled)
        vm.toggleHaptics()
        assertTrue(vm.uiState.value.isHapticsEnabled)

        // Switch to Light (Gentle)
        vm.setHapticIntensity(HapticIntensity.LIGHT)
        assertEquals(HapticIntensity.LIGHT, vm.uiState.value.hapticIntensity)
        assertEquals(0.5f, vm.hapticManager.hapticIntensity.scaleFactor, 0.01f)

        // Switch to Strong (Heavy)
        vm.setHapticIntensity(HapticIntensity.STRONG)
        assertEquals(HapticIntensity.STRONG, vm.uiState.value.hapticIntensity)
        assertEquals(1.5f, vm.hapticManager.hapticIntensity.scaleFactor, 0.01f)

        // Test haptic feedback execution
        vm.testHapticFeedback()

        vm.closeSettingsDialog()
        assertFalse(vm.uiState.value.showSettingsDialog)
        assertFalse(vm.uiState.value.showAudioSettingsDialog)
    }

    @Test
    fun `mole king sprite phases cycle through idle, telegraph windup, attack slam, and stunned`() {
        val manager = BossRushManager()
        // Initialize with King Digsby III
        val kingState = manager.startBossRush(BossStage.KING_DIGSBY)

        assertTrue(kingState.isKing)
        assertEquals(BossStage.KING_DIGSBY, kingState.stage)
        assertEquals(5000, kingState.maxHp)
        assertEquals(10, kingState.attackTimerSec)
        assertEquals(MoleKingSpritePhase.IDLE, kingState.spritePhase)
        assertFalse(kingState.activeTelegraph.isActive)

        // Tick down from 10 to 4 (Idle phase, charging calmly)
        for (i in 10 downTo 4) {
            val (state, effect) = manager.tickSecond()
            assertEquals(BossTickEffect.NONE, effect)
            assertEquals(i - 1, state.attackTimerSec)
            assertEquals(MoleKingSpritePhase.IDLE, state.spritePhase)
            assertFalse(state.activeTelegraph.isActive)
        }

        // Timer is now 3: Next tick triggers TELEGRAPH_STARTED and switches sprite to TELEGRAPH_WINDUP!
        val (telegraphStartState, startEffect) = manager.tickSecond()
        assertEquals(BossTickEffect.TELEGRAPH_STARTED, startEffect)
        assertEquals(2, telegraphStartState.attackTimerSec)
        assertEquals(MoleKingSpritePhase.TELEGRAPH_WINDUP, telegraphStartState.spritePhase)
        assertTrue(telegraphStartState.activeTelegraph.isActive)
        assertEquals(3, telegraphStartState.activeTelegraph.remainingSeconds)
        assertTrue(telegraphStartState.activeTelegraph.warningTitle.contains("DANGER"))

        // Next tick: TELEGRAPH_COUNTDOWN (remainingSeconds = 2)
        val (countdownState1, countEffect1) = manager.tickSecond()
        assertEquals(BossTickEffect.TELEGRAPH_COUNTDOWN, countEffect1)
        assertEquals(1, countdownState1.attackTimerSec)
        assertEquals(MoleKingSpritePhase.TELEGRAPH_WINDUP, countdownState1.spritePhase)
        assertEquals(2, countdownState1.activeTelegraph.remainingSeconds)

        // Next tick: Attack fires! ATTACK_TRIGGERED, sprite switches to ATTACK_SLAM
        val (slamState, slamEffect) = manager.tickSecond()
        assertEquals(BossTickEffect.ATTACK_TRIGGERED, slamEffect)
        assertEquals(MoleKingSpritePhase.ATTACK_SLAM, slamState.spritePhase)
        assertEquals(10, slamState.attackTimerSec) // Reset for next charge
        assertFalse(slamState.activeTelegraph.isActive)

        // Reset sprite phase returns to IDLE
        val resetState = manager.resetSpritePhase()
        assertEquals(MoleKingSpritePhase.IDLE, resetState.spritePhase)

        // Now test stunning the Mole King cancels telegraph and sets STUNNED sprite phase
        // Advance to telegraph windup again
        for (i in 10 downTo 4) manager.tickSecond()
        val (windupState, _) = manager.tickSecond()
        assertTrue(windupState.activeTelegraph.isActive)
        assertEquals(MoleKingSpritePhase.TELEGRAPH_WINDUP, windupState.spritePhase)

        // Player whacks a 3+ combo and stuns King Digsby!
        val stunnedState = manager.stunBoss(4)
        assertEquals(BossAttackState.STUNNED, stunnedState.attackState)
        assertEquals(MoleKingSpritePhase.STUNNED, stunnedState.spritePhase)
        assertFalse("Stunning the king must cancel the active telegraph windup", stunnedState.activeTelegraph.isActive)
        assertEquals(4, stunnedState.stunRemainingSec)
    }

    @Test
    fun `royal locked cards prevent matching and deflect hits until unlocked or king stunned`() {
        val normalCard = GameCard(
            id = 101,
            suit = CardSuit.HEARTS,
            rank = CardRank.FIVE,
            isLockedByBoss = false
        )
        val matchingWaste = GameCard(
            id = 102,
            suit = CardSuit.SPADES,
            rank = CardRank.SIX
        )

        // Normal card can match
        assertTrue(normalCard.canMatchWith(matchingWaste))

        // Card locked under King Digsby's royal scepter lock cannot match!
        val lockedCard = normalCard.copy(isLockedByBoss = true)
        assertFalse("Locked card must not match any card while immobilized", lockedCard.canMatchWith(matchingWaste))

        val jokerWaste = GameCard(
            id = 103,
            suit = CardSuit.DIAMONDS,
            rank = CardRank.KING,
            specialType = SpecialCardType.JOKER
        )
        assertFalse("Even with a wild Joker, locked card cannot match until freed", lockedCard.canMatchWith(jokerWaste))

        // Whacking a locked card in GameViewModel deflects hit without deducting player life
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.BOSS_RUSH)

        val initialLives = vm.uiState.value.lives
        // Artificially lock card at index 18 (exposed base row card)
        val exposedCard = vm.uiState.value.tableau[18]
        vm.lockCardForTesting(exposedCard.id)
        assertTrue("Card at index 18 should be marked as locked", vm.uiState.value.tableau[18].isLockedByBoss)

        // Whack locked card
        vm.whackCard(exposedCard.id, 100f, 100f)

        // Lives must NOT be deducted on deflected locked card!
        assertEquals("Deflecting against a locked card should not penalize player lives", initialLives, vm.uiState.value.lives)

        // Shatter locks
        vm.shatterAllRoyalLocks()
        assertFalse("Card must now be unlocked", vm.uiState.value.tableau[18].isLockedByBoss)
    }

    @Test
    fun `king telegraph targets tableau cards and shatters on boss stun`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.BOSS_RUSH)

        // Trigger Mole King telegraph targeting cards
        vm.triggerMoleKingTelegraph(MoleKingAttackType.LOCK_COLUMN)
        val telegraphedCards = vm.uiState.value.tableau.filter { it.isTelegraphed }
        assertTrue("At least one card should be marked as telegraphed", telegraphedCards.isNotEmpty())

        // Shatter locks and clear telegraphs
        vm.shatterAllRoyalLocks()
        assertEquals(0, vm.uiState.value.tableau.count { it.isTelegraphed })
        assertEquals(0, vm.uiState.value.tableau.count { it.isLockedByBoss })
    }

    @Test
    fun `mole king health bar tracks hp depletion and triggers frenzy alert state below 50 percent hp`() {
        val manager = BossRushManager()
        val king = manager.startBossRush(BossStage.KING_DIGSBY)

        assertEquals(5000, king.maxHp)
        assertEquals(5000, king.currentHp)
        assertEquals(1.0f, king.hpPercent, 0.001f)
        assertFalse("At full health, King is not in frenzy state", king.isFrenzyActive)

        // Clear cards dealing 1,500 damage (70% HP remaining)
        val (damaged1, _) = manager.damageBoss(1500)
        assertEquals(3500, damaged1.currentHp)
        assertEquals(0.7f, damaged1.hpPercent, 0.001f)
        assertFalse("Above 50% HP, frenzy state remains inactive", damaged1.isFrenzyActive)

        // Whack cards dealing another 1,100 damage (2,400 HP remaining, 48% HP <= 50% threshold)
        val (damaged2, _) = manager.damageBoss(1100)
        assertEquals(2400, damaged2.currentHp)
        assertEquals(0.48f, damaged2.hpPercent, 0.001f)
        assertTrue("At or below 50% HP, King enters frenzy state with pulsing alert", damaged2.isFrenzyActive)
        assertTrue("Rage state is also activated", damaged2.isRageActive)

        // Whack cards down to 500 HP (10% HP remaining)
        val (damaged3, isDefeated) = manager.damageBoss(1900)
        assertEquals(500, damaged3.currentHp)
        assertEquals(0.1f, damaged3.hpPercent, 0.001f)
        assertTrue("Low HP maintains frenzy alert", damaged3.isFrenzyActive)
        assertFalse(isDefeated)

        // Whack lethal blow
        val (deadKing, isDead) = manager.damageBoss(500)
        assertEquals(0, deadKing.currentHp)
        assertEquals(0f, deadKing.hpPercent, 0.001f)
        assertTrue(isDead)
        assertFalse("Defeated King no longer maintains active frenzy", deadKing.isFrenzyActive)
    }

    @Test
    fun `boss encounter zoom transition activates on boss rush start and transitions into mole king lair`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Initial classic mode has standard meadow and no boss intro
        assertFalse(vm.uiState.value.isBossIntroTransitionActive)
        assertEquals(GameMode.CLASSIC, vm.uiState.value.gameMode)

        // Start Boss Rush mode
        vm.startNewGame(GameMode.BOSS_RUSH)
        assertEquals(GameMode.BOSS_RUSH, vm.uiState.value.gameMode)
        assertTrue("Boss encounter intro transition must activate on boss encounter start", vm.uiState.value.isBossIntroTransitionActive)
        assertEquals(BossStage.CAPTAIN_CLAWS, vm.uiState.value.bossIntroStage)

        // Dismiss or tap to skip transition
        vm.dismissBossEncounterIntro()
        assertFalse(vm.uiState.value.isBossIntroTransitionActive)

        // Directly trigger entering the Mole King's lair
        vm.enterMoleKingLairDirectly()
        assertTrue(vm.uiState.value.isBossIntroTransitionActive)
        assertEquals(BossStage.KING_DIGSBY, vm.uiState.value.bossIntroStage)
        assertTrue(vm.uiState.value.bossState.isKing)

        // Dismiss intro and verify game remains in Mole King encounter
        vm.dismissBossEncounterIntro()
        assertFalse(vm.uiState.value.isBossIntroTransitionActive)
        assertEquals(BossStage.KING_DIGSBY, vm.uiState.value.bossState.stage)
        assertEquals(5000, vm.uiState.value.bossState.maxHp)
    }

    @Test
    fun `global leaderboard filter switching updates selected mode in view model`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Default leaderboard mode filter is null (All)
        assertEquals(null, vm.uiState.value.selectedLeaderboardMode)

        // Select Standard Classic filter
        vm.setLeaderboardModeFilter("CLASSIC")
        assertEquals("CLASSIC", vm.uiState.value.selectedLeaderboardMode)

        // Select Boss Rush filter
        vm.setLeaderboardModeFilter("BOSS_RUSH")
        assertEquals("BOSS_RUSH", vm.uiState.value.selectedLeaderboardMode)

        // Reset to all modes
        vm.setLeaderboardModeFilter(null)
        assertEquals(null, vm.uiState.value.selectedLeaderboardMode)
    }

    @Test
    fun `cloud leaderboard dialog open and close updates ui state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showCloudLeaderboardDialog)
        assertFalse(vm.uiState.value.showHighScoresDialog)

        vm.openCloudLeaderboardDialog()
        assertTrue(vm.uiState.value.showCloudLeaderboardDialog)

        vm.closeCloudLeaderboardDialog()
        assertFalse(vm.uiState.value.showCloudLeaderboardDialog)

        vm.openHighScoresDialog()
        assertTrue(vm.uiState.value.showHighScoresDialog)

        vm.closeHighScoresDialog()
        assertFalse(vm.uiState.value.showHighScoresDialog)
    }

    @Test
    fun `daily login reward manager tracks consecutive days and increasing coin rewards`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = com.example.data.DailyLoginRewardManager(context)
        manager.resetForTesting()

        // Initial state before claiming today
        assertFalse(manager.isClaimedToday())
        val initialStatus = manager.getRewardStatus()
        assertEquals(1, initialStatus.consecutiveDays)
        assertFalse(initialStatus.isClaimedToday)
        assertEquals(7, initialStatus.days.size)
        assertEquals(50, initialStatus.nextRewardCoins)

        // Claim Day 1
        val claimed = manager.claimTodayReward()
        assertNotNull(claimed)
        assertEquals(1, claimed!!.day)
        assertEquals(50, claimed.coins)
        assertTrue(manager.isClaimedToday())

        // Attempt second claim on the same day returns null
        val secondClaim = manager.claimTodayReward()
        assertEquals(null, secondClaim)

        // Status reflects claimed state for Day 1
        val updatedStatus = manager.getRewardStatus()
        assertTrue(updatedStatus.isClaimedToday)
        assertTrue(updatedStatus.days[0].isClaimed)
    }

    @Test
    fun `view model claims daily login reward and credits coins to inventory`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.dailyLoginRewardManager.resetForTesting()
        vm.shopManager.resetInventoryForTesting()

        val initialCoins = vm.uiState.value.playerCoins
        assertFalse(vm.uiState.value.dailyLoginRewardStatus.isClaimedToday)

        // Claim today's daily reward
        vm.claimDailyLoginReward()

        assertTrue(vm.uiState.value.dailyLoginRewardStatus.isClaimedToday)
        assertTrue(vm.uiState.value.playerCoins > initialCoins)
        assertEquals(initialCoins + 50, vm.uiState.value.playerCoins)
    }

    @Test
    fun `initial game mode selection is presented upon app open after login before game begins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Initial launch presents mode selection dialog before first card move
        assertTrue("Mode select dialog should be open on initial start", vm.uiState.value.showModeSelectDialog)
        assertTrue("isInitialModeSelectOpen should be true initially", vm.uiState.value.isInitialModeSelectOpen)
        assertFalse("Timer must not be running yet", vm.uiState.value.isTimerRunning)

        // Selecting a game mode starts game in that mode and closes dialog
        vm.selectMode(GameMode.BOSS_RUSH)
        assertEquals(GameMode.BOSS_RUSH, vm.uiState.value.gameMode)

        vm.closeModeSelectDialog()
        assertFalse(vm.uiState.value.showModeSelectDialog)
        assertFalse(vm.uiState.value.isInitialModeSelectOpen)
    }

    @Test
    fun `shop manager unlocks, equips, and persists card deck appearances`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shopManager = com.example.data.ShopManager(context)
        shopManager.resetInventoryForTesting()

        // Initial default theme is Woodland Wilds
        assertEquals(com.example.model.CardDeckTheme.WOODLAND_NATURAL, shopManager.getEquippedDeck())
        assertTrue(shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.WOODLAND_NATURAL.id))
        assertFalse(shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.ARCADE_NEON.id))

        // Ensure sufficient coins
        shopManager.addCoins(1000)

        // Purchase Arcade Neon (cost 350)
        val purchaseSuccess = shopManager.purchaseDeck(com.example.model.CardDeckTheme.ARCADE_NEON)
        assertTrue("Purchase of Arcade Neon deck should succeed", purchaseSuccess)
        assertTrue("Arcade Neon should now be unlocked", shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.ARCADE_NEON.id))
        assertEquals("Equipped deck should automatically switch to purchased deck", com.example.model.CardDeckTheme.ARCADE_NEON, shopManager.getEquippedDeck())

        // Switch back to Woodland Wilds
        val equipSuccess = shopManager.equipDeck(com.example.model.CardDeckTheme.WOODLAND_NATURAL)
        assertTrue(equipSuccess)
        assertEquals(com.example.model.CardDeckTheme.WOODLAND_NATURAL, shopManager.getEquippedDeck())
    }

    @Test
    fun `view model purchases and equips card deck themes with coin deduction`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.shopManager.resetInventoryForTesting()

        // Grant coins for deck purchase
        vm.shopManager.addCoins(600)
        vm.refreshShopAndInventory()

        val startCoins = vm.uiState.value.playerCoins
        assertEquals(com.example.model.CardDeckTheme.WOODLAND_NATURAL, vm.uiState.value.equippedCardDeck)

        // Purchase Golden Royalty (cost 600)
        vm.purchaseOrEquipDeck(com.example.model.CardDeckTheme.GOLDEN_ROYALTY)

        assertEquals(com.example.model.CardDeckTheme.GOLDEN_ROYALTY, vm.uiState.value.equippedCardDeck)
        assertTrue(vm.uiState.value.unlockedCardDecks.contains(com.example.model.CardDeckTheme.GOLDEN_ROYALTY.id))
        assertEquals(startCoins - 600, vm.uiState.value.playerCoins)

        // Switch to Woodland deck
        vm.purchaseOrEquipDeck(com.example.model.CardDeckTheme.WOODLAND_NATURAL)
        assertEquals(com.example.model.CardDeckTheme.WOODLAND_NATURAL, vm.uiState.value.equippedCardDeck)
    }

    @Test
    fun `shop manager delivers microtransaction packs and unlocks all card decks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shopManager = com.example.data.ShopManager(context)
        shopManager.resetInventoryForTesting()

        val initialCoins = shopManager.getCoins()
        val initialWilds = shopManager.getWildCards()
        val initialUndos = shopManager.getUndoTokens()
        val initialPeeks = shopManager.getPeekTokens()

        // Deliver Prospector Starter Bundle (5,000 coins, 3 wilds, 3 undos, 3 peeks)
        shopManager.deliverMicrotransactionPack(com.example.model.MicrotransactionPack.PROSPECTOR_STARTER_BUNDLE)

        assertEquals(initialCoins + 5000, shopManager.getCoins())
        assertEquals(initialWilds + 3, shopManager.getWildCards())
        assertEquals(initialUndos + 3, shopManager.getUndoTokens())
        assertEquals(initialPeeks + 3, shopManager.getPeekTokens())

        // Deliver Mole King's Royal Vault which unlocks all decks
        assertFalse(shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.BURROW_CRYSTAL.id))
        shopManager.deliverMicrotransactionPack(com.example.model.MicrotransactionPack.MOLE_KING_ROYAL_VAULT)

        assertTrue("Royal Vault should unlock all decks including Burrow Crystal",
            shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.BURROW_CRYSTAL.id))
        assertTrue("Royal Vault should unlock Arcade Neon",
            shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.ARCADE_NEON.id))
        assertTrue("Royal Vault should unlock Golden Royalty",
            shopManager.isDeckUnlocked(com.example.model.CardDeckTheme.GOLDEN_ROYALTY.id))
    }

    @Test
    fun `billing manager executes purchase and delivers rewards via view model`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.shopManager.resetInventoryForTesting()
        vm.refreshShopAndInventory()

        val startCoins = vm.uiState.value.playerCoins
        assertEquals(null, vm.uiState.value.purchaseCelebration)

        // Purchase Excavator's Sack (3,500 coins, 1 wild, 1 undo)
        vm.purchaseMicrotransaction(null, com.example.model.MicrotransactionPack.EXCAVATOR_SACK)

        // Inventory and state updated
        assertEquals(startCoins + 3500, vm.uiState.value.playerCoins)
        assertNotNull(vm.uiState.value.purchaseCelebration)
        assertEquals(com.example.model.MicrotransactionPack.EXCAVATOR_SACK, vm.uiState.value.purchaseCelebration?.pack)

        // Dismiss celebration dialog
        vm.dismissPurchaseCelebration()
        assertEquals(null, vm.uiState.value.purchaseCelebration)
    }

    @Test
    fun `context tooltips provide dynamic boss mechanics onboarding for frenzy, sprite phases, and telegraphs`() {
        // Normal state tooltip (> 50% HP)
        val normalHpTooltip = com.example.ui.components.ContextTooltips.moleKingHealthBar(currentHp = 100, maxHp = 120, isFrenzy = false)
        assertEquals("boss_hp_normal", normalHpTooltip.id)
        assertTrue(normalHpTooltip.title.contains("Mole King HP"))
        assertFalse(normalHpTooltip.description.contains("twice as fast"))

        // Frenzy state tooltip (<= 50% HP)
        val frenzyHpTooltip = com.example.ui.components.ContextTooltips.moleKingHealthBar(currentHp = 45, maxHp = 120, isFrenzy = true)
        assertEquals("boss_hp_frenzy", frenzyHpTooltip.id)
        assertTrue(frenzyHpTooltip.categoryBadge.contains("RAGE"))
        assertTrue(frenzyHpTooltip.description.contains("twice as fast"))

        // Sprite phase tooltips
        val windupTooltip = com.example.ui.components.ContextTooltips.moleKingSprite(com.example.model.MoleKingSpritePhase.TELEGRAPH_WINDUP, isKing = true)
        assertEquals("boss_sprite_windup", windupTooltip.id)
        assertTrue(windupTooltip.categoryBadge.contains("WARNING TELEGRAPH"))

        val stunnedTooltip = com.example.ui.components.ContextTooltips.moleKingSprite(com.example.model.MoleKingSpritePhase.STUNNED, isKing = true)
        assertEquals("boss_sprite_stunned", stunnedTooltip.id)
        assertTrue(stunnedTooltip.categoryBadge.contains("FREE CLEAR WINDOW"))
    }

    @Test
    fun `context tooltips explain shop power-ups and microtransactions for player onboarding`() {
        // Wild Mallet
        val wildTooltip = com.example.ui.components.ContextTooltips.wildMallet()
        assertEquals("shop_wild_mallet", wildTooltip.id)
        assertTrue(wildTooltip.description.contains("universal wild card"))
        assertTrue(wildTooltip.proTip?.contains("streak multiplier") == true)

        // Undo Token
        val undoTooltip = com.example.ui.components.ContextTooltips.undoToken()
        assertEquals("shop_undo_token", undoTooltip.id)
        assertTrue(undoTooltip.description.contains("Rewinds the board state"))

        // Stock Peek
        val peekTooltip = com.example.ui.components.ContextTooltips.peekToken()
        assertEquals("shop_peek_token", peekTooltip.id)
        assertTrue(peekTooltip.description.contains("next face-down card"))

        // Appearance Decks
        val appearanceTooltip = com.example.ui.components.ContextTooltips.appearanceDecks()
        assertEquals("shop_appearance_decks", appearanceTooltip.id)
        assertTrue(appearanceTooltip.description.contains("Woodland Wilds"))

        // Coin Vault
        val vaultTooltip = com.example.ui.components.ContextTooltips.coinVault()
        assertEquals("shop_coin_vault", vaultTooltip.id)
        assertTrue(vaultTooltip.description.contains("Google Play Billing"))
    }

    @Test
    fun `bomb card blast radius strictly produces valid tableau indices and does not throw out of bounds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.BURROW_BLAST)

        val tableau = vm.uiState.value.tableau
        assertEquals(28, tableau.size)

        // Test blast radius for every single index in tableau (0..27)
        for (i in tableau.indices) {
            val blastIndices = TriPeaksEngine.getBombBlastRadiusIndices(i, tableau)
            assertTrue("Blast count should be <= 3", blastIndices.size <= 3)
            for (blastIdx in blastIndices) {
                assertTrue("Blast index $blastIdx must be within tableau bounds 0..27", blastIdx in tableau.indices)
                assertTrue("Blast index must not equal bomb card itself", blastIdx != i)
            }
        }

        // Whack a bomb card if present in base row
        val exposedBomb = tableau.firstOrNull { it.specialType == SpecialCardType.BOMB && TriPeaksEngine.isCardExposed(tableau.indexOf(it), tableau) }
        if (exposedBomb != null) {
            vm.activateGoldenMallet() // ensure match
            vm.whackCard(exposedBomb.id, 100f, 100f)
            assertTrue("Bomb card should be removed", vm.uiState.value.tableau.first { it.id == exposedBomb.id }.isRemoved)
        }
    }

    @Test
    fun `combo ember particle burst creates golden sparks and glowing energy embers with dynamic count`() {
        val burst = ParticleFactory.createBurst(
            id = 99L,
            x = 240f,
            y = 400f,
            type = ParticleType.COMBO_EMBER,
            countModifier = 18 // Streak bonus (+3 cards * 6)
        )

        assertEquals(99L, burst.id)
        assertEquals(240f, burst.originX)
        assertEquals(400f, burst.originY)
        assertEquals(ParticleType.COMBO_EMBER, burst.type)

        // Base 34 + 18 bonus = 52 particles
        assertEquals(52, burst.particles.size)

        // Verify upward floating momentum and golden arcade palette
        var hasUpwardVelocity = false
        var hasArcadeGold = false
        val goldHex = 0xFFFFD700L

        for (p in burst.particles) {
            if (p.vy < 0f) hasUpwardVelocity = true
            if (p.colorHex == goldHex) hasArcadeGold = true
        }

        assertTrue("Particles should float upward like celebratory embers", hasUpwardVelocity)
        assertTrue("Palette should include classic vibrant gold", hasArcadeGold)
    }

    @Test
    fun `high combo streak triggers screen shake and emits combo ember burst in ViewModel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC)

        // Test manual/streak screen shake trigger
        vm.triggerScreenShake()
        assertTrue("Screen shake should be active immediately upon trigger", vm.uiState.value.isScreenShaking)

        // Test combo ember emission
        vm.emitParticleBurst(300f, 450f, ParticleType.COMBO_EMBER, 12)
        val bursts = vm.uiState.value.activeParticleBursts
        assertTrue("Active bursts list should not be empty", bursts.isNotEmpty())
        val latest = bursts.last()
        assertEquals(ParticleType.COMBO_EMBER, latest.type)
        assertEquals(300f, latest.originX)
        assertEquals(450f, latest.originY)
        assertEquals(46, latest.particles.size) // 34 + 12
    }

    @Test
    fun `end of game screen mode selection starts game with chosen mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC)
        assertEquals(GameMode.CLASSIC, vm.uiState.value.gameMode)

        // Select Arcade Rush
        vm.selectMode(GameMode.ARCADE_RUSH)
        assertEquals(GameMode.ARCADE_RUSH, vm.uiState.value.gameMode)

        // Select Boss Rush
        vm.startNewGame(GameMode.BOSS_RUSH)
        assertEquals(GameMode.BOSS_RUSH, vm.uiState.value.gameMode)
        assertEquals(28, vm.uiState.value.tableau.size)
    }

    @Test
    fun `shop manager unlocks, equips, and persists cosmetic mole skins deducting coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shopManager = ShopManager(context)
        shopManager.resetInventoryForTesting()

        // Default: Classic Meadow Scout is unlocked and equipped
        assertEquals(MoleSkin.CLASSIC, shopManager.getEquippedMoleSkin())
        assertTrue(shopManager.isMoleSkinUnlocked(MoleSkin.CLASSIC.id))
        assertFalse(shopManager.isMoleSkinUnlocked(MoleSkin.PIRATE.id))
        assertFalse(shopManager.isMoleSkinUnlocked(MoleSkin.ROBOT.id))

        // Starting coins is 100, Pirate costs 350 -> cannot afford initially
        assertFalse(shopManager.canAffordMoleSkin(MoleSkin.PIRATE))
        assertFalse(shopManager.purchaseMoleSkin(MoleSkin.PIRATE))

        // Add 1000 coins
        shopManager.addCoins(1000)
        assertTrue(shopManager.canAffordMoleSkin(MoleSkin.PIRATE))
        val initialCoins = shopManager.getCoins()

        // Purchase Pirate Mole skin (350 coins)
        val successPirate = shopManager.purchaseMoleSkin(MoleSkin.PIRATE)
        assertTrue("Pirate mole purchase should succeed", successPirate)
        assertEquals(initialCoins - 350, shopManager.getCoins())
        assertTrue(shopManager.isMoleSkinUnlocked(MoleSkin.PIRATE.id))
        assertEquals(MoleSkin.PIRATE, shopManager.getEquippedMoleSkin())

        // Purchase Robot Mole skin (500 coins)
        assertTrue(shopManager.canAffordMoleSkin(MoleSkin.ROBOT))
        val successRobot = shopManager.purchaseMoleSkin(MoleSkin.ROBOT)
        assertTrue("Robot mole purchase should succeed", successRobot)
        assertEquals(MoleSkin.ROBOT, shopManager.getEquippedMoleSkin())
        assertTrue(shopManager.isMoleSkinUnlocked(MoleSkin.ROBOT.id))

        // Re-equip Pirate without spending coins
        val coinsBeforeReequip = shopManager.getCoins()
        val reequipSuccess = shopManager.equipMoleSkin(MoleSkin.PIRATE)
        assertTrue(reequipSuccess)
        assertEquals(MoleSkin.PIRATE, shopManager.getEquippedMoleSkin())
        assertEquals(coinsBeforeReequip, shopManager.getCoins())

        // Verify persistence in fresh ShopManager instance
        val freshManager = ShopManager(context)
        assertEquals(MoleSkin.PIRATE, freshManager.getEquippedMoleSkin())
        assertTrue(freshManager.isMoleSkinUnlocked(MoleSkin.ROBOT.id))
        assertTrue(freshManager.isMoleSkinUnlocked(MoleSkin.PIRATE.id))
    }

    @Test
    fun `view model handles mole skin purchase, equipping, and state emission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        val shopManager = ShopManager(context)
        shopManager.resetInventoryForTesting()
        shopManager.addCoins(1200)
        vm.refreshShopAndInventory()

        assertEquals(MoleSkin.CLASSIC, vm.uiState.value.equippedMoleSkin)

        // Purchase Ninja Mole (420 coins)
        vm.purchaseOrEquipMoleSkin(MoleSkin.NINJA)
        assertEquals(MoleSkin.NINJA, vm.uiState.value.equippedMoleSkin)
        assertTrue(vm.uiState.value.unlockedMoleSkins.contains(MoleSkin.NINJA.id))

        // Purchase Astronaut Mole (600 coins)
        vm.purchaseOrEquipMoleSkin(MoleSkin.ASTRONAUT)
        assertEquals(MoleSkin.ASTRONAUT, vm.uiState.value.equippedMoleSkin)
        assertTrue(vm.uiState.value.unlockedMoleSkins.contains(MoleSkin.ASTRONAUT.id))

        // Switch back to Classic
        vm.purchaseOrEquipMoleSkin(MoleSkin.CLASSIC)
        assertEquals(MoleSkin.CLASSIC, vm.uiState.value.equippedMoleSkin)
    }

    @Test
    fun `mole skin model defines pirate, robot, ninja, and astronaut with valid metadata`() {
        val allSkins = MoleSkin.values()
        assertEquals(5, allSkins.size)

        val pirate = MoleSkin.fromId("mole_skin_pirate")
        assertEquals(MoleSkin.PIRATE, pirate)
        assertEquals("Pirate Scallywag", pirate.title)
        assertEquals(350, pirate.costCoins)
        assertTrue(pirate.description.contains("captain's bicorne"))

        val robot = MoleSkin.fromId("mole_skin_robot")
        assertEquals(MoleSkin.ROBOT, robot)
        assertEquals(500, robot.costCoins)
        assertTrue(robot.description.contains("chrome steel"))

        val ninja = MoleSkin.fromId("mole_skin_ninja")
        assertEquals(MoleSkin.NINJA, ninja)
        assertEquals(420, ninja.costCoins)

        val astronaut = MoleSkin.fromId("mole_skin_astronaut")
        assertEquals(MoleSkin.ASTRONAUT, astronaut)
        assertEquals(600, astronaut.costCoins)

        val fallback = MoleSkin.fromId("non_existent_id")
        assertEquals(MoleSkin.CLASSIC, fallback)
    }

    @Test
    fun `room database stores and retrieves game session results with reactive queries`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WhackAPeakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.gameResultDao()

        val record1 = GameResultEntity(
            gameMode = "CLASSIC",
            difficulty = "MEDIUM",
            score = 1250,
            starsEarned = 3,
            timeRemainingSec = 160,
            maxStreak = 8,
            molesWhacked = 14,
            isVictory = true,
            moleSkin = "PIRATE"
        )
        val record2 = GameResultEntity(
            gameMode = "ARCADE_RUSH",
            difficulty = "HARD",
            score = 750,
            starsEarned = 1,
            timeRemainingSec = 0,
            maxStreak = 4,
            molesWhacked = 9,
            isVictory = false,
            moleSkin = "ROBOT"
        )

        dao.insertResult(record1)
        dao.insertResult(record2)

        val allResults = dao.getAllResults().first()
        assertEquals(2, allResults.size)

        val topScores = dao.getTopScores(1).first()
        assertEquals(1, topScores.size)
        assertEquals(1250, topScores.first().score)
        assertEquals("PIRATE", topScores.first().moleSkin)

        val totalGames = dao.getTotalGamesCount().first()
        assertEquals(2, totalGames)

        val totalVictories = dao.getTotalVictoriesCount().first()
        assertEquals(1, totalVictories)

        val highestScore = dao.getHighestScore().first()
        assertEquals(1250, highestScore)

        val classicResults = dao.getResultsByMode("CLASSIC").first()
        assertEquals(1, classicResults.size)
        assertEquals(1250, classicResults.first().score)

        dao.clearAll()
        assertEquals(0, dao.getAllResults().first().size)
        assertEquals(0, dao.getTotalGamesCount().first())

        db.close()
    }

    @Test
    fun `game result repository records session outcome and computes total victories`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WhackAPeakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = GameResultRepository(db.gameResultDao())

        assertEquals(0, repository.totalGamesCount.first())
        assertEquals(0, repository.totalVictoriesCount.first())

        repository.recordGameResult(
            gameMode = "BOSS_RUSH",
            difficulty = "EXPERT",
            score = 2400,
            starsEarned = 3,
            timeRemainingSec = 180,
            maxStreak = 12,
            molesWhacked = 22,
            isVictory = true,
            moleSkin = "NINJA"
        )

        assertEquals(1, repository.totalGamesCount.first())
        assertEquals(1, repository.totalVictoriesCount.first())
        assertEquals(2400, repository.highestScore.first())

        val topList = repository.topScores.first()
        assertEquals(1, topList.size)
        assertEquals("NINJA", topList.first().moleSkin)
        assertTrue(topList.first().isVictory)

        repository.clearHistory()
        assertEquals(0, repository.totalGamesCount.first())

        db.close()
    }

    @Test
    fun `sound manager plays victory fanfare with multi-pitch celebration arpeggio without errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundManager = SoundManager(context)
        assertTrue(soundManager.isSoundEnabled)

        // Must execute cleanly without uncaught exceptions
        soundManager.playVictoryFanfare()
        soundManager.release()
    }

    @Test
    fun `post game overlay calculate stars earned handles victory and loss correctly`() {
        // Victory cases
        assertEquals(3, calculateStarsEarned(isVictory = true, timeRemaining = 160, totalTimeLimit = 300))
        assertEquals(2, calculateStarsEarned(isVictory = true, timeRemaining = 75, totalTimeLimit = 300))
        assertEquals(1, calculateStarsEarned(isVictory = true, timeRemaining = 30, totalTimeLimit = 300))

        // Defeat / Loss cases
        assertEquals(1, calculateStarsEarned(isVictory = false, timeRemaining = 100, totalTimeLimit = 300))
        assertEquals(1, calculateStarsEarned(isVictory = false, timeRemaining = 10, totalTimeLimit = 300, molesWhacked = 15))
        assertEquals(0, calculateStarsEarned(isVictory = false, timeRemaining = 10, totalTimeLimit = 300, molesWhacked = 2))
    }

    @Test
    fun `view model records game session in room database repository`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        assertNotNull(vm.gameResultRepository)

        val id = vm.gameResultRepository.recordGameResult(
            gameMode = "CLASSIC",
            difficulty = "EASY",
            score = 980,
            starsEarned = 2,
            timeRemainingSec = 140,
            maxStreak = 6,
            molesWhacked = 11,
            isVictory = true,
            moleSkin = "ASTRONAUT"
        )
        assertTrue(id > 0)

        val allResults = vm.gameResultRepository.allResults.first()
        assertTrue(allResults.any { it.score == 980 && it.moleSkin == "ASTRONAUT" })
    }

    @Test
    fun `rewarded ad manager tracks cooldowns and delivers coin and life rewards`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val adManager = RewardedAdManager(context)
        adManager.resetCooldownsForTesting()

        assertEquals(0, adManager.getTotalAdsWatched())
        assertTrue("Coins ad should be available initially", adManager.canWatchAd(AdPlacement.FREE_COINS_REFILL))
        assertEquals(0L, adManager.getRemainingCooldownSeconds(AdPlacement.FREE_COINS_REFILL))

        // Watch free coins ad
        val coinsResult = adManager.recordAdWatched(AdPlacement.FREE_COINS_REFILL)
        assertEquals(150, coinsResult.coinsEarned)
        assertEquals(0, coinsResult.livesRestored)
        assertEquals(1, adManager.getTotalAdsWatched())

        // Cooldown should now be active
        assertFalse("Coins ad should be on cooldown", adManager.canWatchAd(AdPlacement.FREE_COINS_REFILL))
        assertTrue("Remaining cooldown should be positive", adManager.getRemainingCooldownSeconds(AdPlacement.FREE_COINS_REFILL) > 0)

        // Second chance heart ad is always available when needed
        assertTrue("Revive ad should always be available", adManager.canWatchAd(AdPlacement.SECOND_CHANCE_HEART))
        val reviveResult = adManager.recordAdWatched(AdPlacement.SECOND_CHANCE_HEART)
        assertEquals(1, reviveResult.livesRestored)
        assertEquals(0, reviveResult.coinsEarned)
        assertEquals(2, adManager.getTotalAdsWatched())
    }

    @Test
    fun `view model watches rewarded ad for coins and credits inventory`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.rewardedAdManager.resetCooldownsForTesting()
        vm.shopManager.resetInventoryForTesting()
        vm.refreshShopAndInventory()

        val startCoins = vm.uiState.value.playerCoins
        assertFalse(vm.uiState.value.showRewardedAdDialog)

        // Trigger rewarded ad for coins
        vm.showRewardedAd(AdPlacement.FREE_COINS_REFILL)
        assertTrue(vm.uiState.value.showRewardedAdDialog)
        assertEquals(AdPlacement.FREE_COINS_REFILL, vm.uiState.value.activeAdPlacement)

        // Complete the ad
        vm.onRewardedAdCompleted()
        assertFalse(vm.uiState.value.showRewardedAdDialog)
        assertEquals(startCoins + 150, vm.uiState.value.playerCoins)
        assertFalse("Coins ad should be on cooldown after completion", vm.uiState.value.canWatchCoinsAd)
    }

    @Test
    fun `view model revives player with extra heart on post game rewarded ad completion`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        // Deplete lives to simulate game over
        while (vm.uiState.value.lives > 0) {
            val nonMatching = (18..27).map { vm.uiState.value.tableau[it] }.firstOrNull {
                !it.canMatchWith(vm.uiState.value.wasteCard)
            }
            if (nonMatching != null) {
                vm.whackCard(nonMatching.id, 100f, 100f)
            } else {
                vm.drawStock()
            }
        }
        assertTrue(vm.uiState.value.isGameOver)
        assertTrue(vm.uiState.value.isOutOfLives)
        assertEquals(0, vm.uiState.value.lives)

        // Player opts to watch rewarded ad for second chance
        vm.showRewardedAd(AdPlacement.SECOND_CHANCE_HEART)
        assertTrue(vm.uiState.value.showRewardedAdDialog)

        // Complete ad and verify revival
        vm.onRewardedAdCompleted()
        assertFalse(vm.uiState.value.showRewardedAdDialog)
        assertEquals(1, vm.uiState.value.lives)
        assertFalse("Game over state should be cleared", vm.uiState.value.isGameOver)
        assertFalse("Out of lives state should be cleared", vm.uiState.value.isOutOfLives)
    }

    @Test
    fun `view model manages developer payout guide dialog open and close`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showDeveloperPayoutGuide)
        vm.openDeveloperPayoutGuide()
        assertTrue(vm.uiState.value.showDeveloperPayoutGuide)
        vm.closeDeveloperPayoutGuide()
        assertFalse(vm.uiState.value.showDeveloperPayoutGuide)
    }

    @Test
    fun `view model manages gemini chatbot dialog state and message history`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.showGeminiChatDialog)
        vm.openGeminiChat()
        assertTrue(vm.uiState.value.showGeminiChatDialog)

        // Verify initial sage message is present
        assertTrue(vm.uiState.value.chatMessages.isNotEmpty())
        assertEquals(com.example.ai.ChatSender.DIGSBY_AI, vm.uiState.value.chatMessages.first().sender)

        // Test clear history
        vm.clearChatHistory()
        assertEquals(1, vm.uiState.value.chatMessages.size)
        assertTrue(vm.uiState.value.chatMessages.first().text.contains("Tunnel swept clean"))

        vm.closeGeminiChat()
        assertFalse(vm.uiState.value.showGeminiChatDialog)
    }

    @Test
    fun `view model toggles 3d graphics mode and persists preference`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Clear any leftover setting
        context.getSharedPreferences("whack_a_peak_settings", Context.MODE_PRIVATE)
            .edit()
            .remove("is_3d_graphics_enabled")
            .apply()

        val vm = GameViewModel(context)
        assertTrue("3D graphics should default to enabled", vm.uiState.value.is3DGraphicsEnabled)

        vm.toggle3DGraphics()
        assertFalse(vm.uiState.value.is3DGraphicsEnabled)

        // Fresh ViewModel instance should read persisted false preference
        val vmReloaded = GameViewModel(context)
        assertFalse(vmReloaded.uiState.value.is3DGraphicsEnabled)

        vmReloaded.toggle3DGraphics()
        assertTrue(vmReloaded.uiState.value.is3DGraphicsEnabled)
    }

    @Test
    fun `view model cycles time of day weather themes and persists manual overrides`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE)
            .edit()
            .remove("weather_cycle_mode")
            .remove("selected_weather_theme")
            .apply()

        val vm = GameViewModel(context)
        assertEquals(com.example.model.WeatherCycleMode.AUTO_CYCLE, vm.uiState.value.weatherCycleMode)
        assertEquals(com.example.model.TimeOfDayTheme.MORNING, vm.uiState.value.currentWeatherTheme)

        // Advance cleanly through all four time-of-day phases
        vm.advanceWeatherTheme()
        assertEquals(com.example.model.TimeOfDayTheme.NOON, vm.uiState.value.currentWeatherTheme)
        vm.advanceWeatherTheme()
        assertEquals(com.example.model.TimeOfDayTheme.SUNSET, vm.uiState.value.currentWeatherTheme)
        vm.advanceWeatherTheme()
        assertEquals(com.example.model.TimeOfDayTheme.MOONLIGHT, vm.uiState.value.currentWeatherTheme)
        vm.advanceWeatherTheme()
        assertEquals(com.example.model.TimeOfDayTheme.MORNING, vm.uiState.value.currentWeatherTheme)

        // Manual override switches mode to MANUAL and locks selected theme
        vm.selectWeatherTheme(com.example.model.TimeOfDayTheme.MOONLIGHT)
        assertEquals(com.example.model.WeatherCycleMode.MANUAL, vm.uiState.value.weatherCycleMode)
        assertEquals(com.example.model.TimeOfDayTheme.MOONLIGHT, vm.uiState.value.currentWeatherTheme)

        // Fresh ViewModel instance restores persisted manual override and theme
        val vmReloaded = GameViewModel(context)
        assertEquals(com.example.model.WeatherCycleMode.MANUAL, vmReloaded.uiState.value.weatherCycleMode)
        assertEquals(com.example.model.TimeOfDayTheme.MOONLIGHT, vmReloaded.uiState.value.currentWeatherTheme)

        // Switching back to AUTO_CYCLE restores auto mode
        vmReloaded.setWeatherCycleMode(com.example.model.WeatherCycleMode.AUTO_CYCLE)
        assertEquals(com.example.model.WeatherCycleMode.AUTO_CYCLE, vmReloaded.uiState.value.weatherCycleMode)
    }

    @Test
    fun `view model deferred startup warms state off thread and prepares full board`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context = context, deferWarmUp = true)

        val readyState = kotlinx.coroutines.withTimeout(5000L) {
            vm.uiState.first { it.isStartupReady }
        }

        assertTrue(readyState.isStartupReady)
        assertEquals(28, readyState.tableau.size)
        assertEquals(23, readyState.stock.size)
        assertNotNull(readyState.wasteCard)
        assertTrue(readyState.showModeSelectDialog)
        assertTrue(readyState.isInitialModeSelectOpen)
    }

    @Test
    fun `video timeline evaluator computes ken burns, crossfade overlap, and sparkles`() {
        val slides = com.example.model.defaultStarterSlides()
        val totalDuration = com.example.video.VideoTimelineEvaluator.computeTotalDurationMs(
            slideCount = slides.size,
            slideDurationMs = 3000L,
            crossfadeMs = 600L
        )
        // 4 slides * 3000 - 3 * 600 = 10200ms
        assertEquals(10200L, totalDuration)

        // Start of slide 1: no outgoing layer, alpha == 1, sparkles active
        val frame0 = com.example.video.VideoTimelineEvaluator.evaluateFrame(
            slides = slides,
            slideDurationMs = 3000L,
            crossfadeMs = 600L,
            timeMs = 0L,
            enableSparkles = true
        )
        assertNotNull(frame0)
        assertEquals(0, frame0!!.activeSlideIndex)
        assertEquals(1f, frame0.primaryLayer.alpha, 0.001f)
        assertEquals(null, frame0.outgoingLayer)
        assertTrue(frame0.sparkles.isNotEmpty())

        // Midpoint of first crossfade (step = 2400ms, mid = 2700ms): both layers blend cleanly
        val crossfadeFrame = com.example.video.VideoTimelineEvaluator.evaluateFrame(
            slides = slides,
            slideDurationMs = 3000L,
            crossfadeMs = 600L,
            timeMs = 2700L,
            enableSparkles = false
        )
        assertNotNull(crossfadeFrame)
        assertEquals(1, crossfadeFrame!!.activeSlideIndex)
        assertNotNull(crossfadeFrame.outgoingLayer)
        assertEquals(1f, crossfadeFrame.primaryLayer.alpha + crossfadeFrame.outgoingLayer!!.alpha, 0.01f)
        assertTrue(crossfadeFrame.sparkles.isEmpty())
    }

    @Test
    fun `view model video studio manages slides, motion presets, captions, and aspect ratio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)

        assertFalse(vm.uiState.value.videoStudioState.isStudioOpen)
        assertEquals(4, vm.uiState.value.videoStudioState.slides.size)

        vm.openVideoStudio()
        assertTrue(vm.uiState.value.videoStudioState.isStudioOpen)

        // Add user photo + built-in art
        vm.addUserPhotoSlides(listOf(android.net.Uri.parse("content://media/external/images/media/42")))
        assertEquals(5, vm.uiState.value.videoStudioState.slides.size)
        vm.addBuiltInArtworkSlide(com.example.model.BuiltInArtwork.ROYAL_EMBLEM)
        assertEquals(6, vm.uiState.value.videoStudioState.slides.size)

        // Reorder, caption, and motion preset cycling
        val lastSlide = vm.uiState.value.videoStudioState.slides.last()
        val initialMotion = lastSlide.motionPreset
        vm.cycleSlideMotionPreset(lastSlide.id)
        assertEquals(initialMotion.next(), vm.uiState.value.videoStudioState.slides.last().motionPreset)

        vm.updateSlideCaption(lastSlide.id, "  Mole King Victory!  ")
        assertEquals("Mole King Victory!", vm.uiState.value.videoStudioState.slides.last().caption)

        vm.moveVideoSlide(lastSlide.id, -1)
        assertEquals(lastSlide.id, vm.uiState.value.videoStudioState.slides[4].id)

        // Remove slide & update settings
        vm.removeVideoSlide(lastSlide.id)
        assertEquals(5, vm.uiState.value.videoStudioState.slides.size)

        vm.setVideoSlideDuration(4000L)
        assertEquals(4000L, vm.uiState.value.videoStudioState.slideDurationMs)
        vm.setVideoAspectRatio(com.example.model.VideoAspectRatio.LANDSCAPE_16_9)
        assertEquals(com.example.model.VideoAspectRatio.LANDSCAPE_16_9, vm.uiState.value.videoStudioState.aspectRatio)
        vm.toggleVideoSparkles()
        assertFalse(vm.uiState.value.videoStudioState.enableSparkles)

        vm.closeVideoStudio()
        assertFalse(vm.uiState.value.videoStudioState.isStudioOpen)
    }

    @Test
    fun `view model reconciles cloud snapshot with union unlocks, sticky trophies, equipped gear, avatar, and latest cloud coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.shopManager.resetToDefaults()
        vm.dailyChallengeManager.resetToDefaults()

        // Local device has 800 coins, Pirate mole skin unlocked, and 1 local daily date
        vm.shopManager.setCoins(800)
        vm.shopManager.purchaseMoleSkin(MoleSkin.PIRATE) // coins now 450, pirate unlocked & equipped
        vm.dailyChallengeManager.recordCompletion("2026-11-10")
        vm.refreshShopAndInventory()

        // Remote cloud snapshot has Robot mole skin + Arcade deck unlocked, coins spent down to 120,
        // Cyber Robot equipped, Arcade Neon equipped, owl avatar, and boss_slayer trophy earned on another device
        val remoteProfile = com.example.model.firebase.UserProfile(
            id = "user_1",
            userId = "user_1",
            displayName = "Cross-Device Player",
            coins = 120L,
            wildCards = 4L,
            undoTokens = 5L,
            peekTokens = 3L,
            highScore = 9200L,
            bossesDefeated = 2L,
            selectedAvatar = "🦉",
            equippedMoleSkin = MoleSkin.ROBOT.id,
            unlockedMoleSkins = listOf(MoleSkin.CLASSIC.id, MoleSkin.ROBOT.id),
            equippedCardDeck = com.example.model.CardDeckTheme.ARCADE_NEON.id,
            unlockedCardDecks = listOf(
                com.example.model.CardDeckTheme.WOODLAND_NATURAL.id,
                com.example.model.CardDeckTheme.ARCADE_NEON.id
            ),
            completedDailyDates = listOf("2026-11-11", "2026-11-12"),
            bestDailyStreak = 2L,
            unlockedTrophyIds = listOf("boss_slayer", "coin_vault")
        )

        val needsWriteBack = vm.applyCloudProfileSnapshot(remoteProfile)
        // Local had Pirate skin & 2026-11-10 date missing from remote snapshot, so union write-back is needed
        assertTrue("Union merge should detect unseen local skin & date for write-back", needsWriteBack)

        val state = vm.uiState.value
        // Latest cloud coins & power-ups
        assertEquals(120, state.playerCoins)
        assertEquals(4, state.wildCardsInventory)
        assertEquals(5, state.undoTokensInventory)
        assertEquals(3, state.peekTokensInventory)

        // Union unlocks for skins, decks, daily dates
        assertTrue(state.unlockedMoleSkins.containsAll(setOf(MoleSkin.CLASSIC.id, MoleSkin.PIRATE.id, MoleSkin.ROBOT.id)))
        assertTrue(state.unlockedCardDecks.containsAll(setOf(
            com.example.model.CardDeckTheme.WOODLAND_NATURAL.id,
            com.example.model.CardDeckTheme.ARCADE_NEON.id
        )))
        assertEquals(3, state.totalDailyCompleted)

        // Latest equipped gear & avatar
        assertEquals(MoleSkin.ROBOT, state.equippedMoleSkin)
        assertEquals(com.example.model.CardDeckTheme.ARCADE_NEON, state.equippedCardDeck)
        assertEquals("🦉", state.selectedAvatar)

        // Cumulative max stats & sticky trophies (coin_vault remains unlocked even with 120 coins!)
        assertEquals(9200, state.highScore)
        assertEquals(2, state.totalBossesDefeated)
        assertTrue(state.trophyMilestones.first { it.id == "boss_slayer" }.isUnlocked)
        assertTrue(state.trophyMilestones.first { it.id == "coin_vault" }.isUnlocked)
        assertTrue(state.isCloudSynced)

        // Subsequent identical snapshot requires NO write-back (zero echo loop)
        val syncedCloudSnapshot = remoteProfile.copy(
            unlockedMoleSkins = listOf(MoleSkin.CLASSIC.id, MoleSkin.PIRATE.id, MoleSkin.ROBOT.id),
            completedDailyDates = listOf("2026-11-10", "2026-11-11", "2026-11-12")
        )
        assertFalse("Idempotent remote snapshot should not trigger write-back", vm.applyCloudProfileSnapshot(syncedCloudSnapshot))
    }

    @Test
    fun `haptic manager scales subtle pulses by intensity and suppresses when disabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var fakeTimeMs = 1_000L
        val haptic = HapticManager(context, clockMs = { fakeTimeMs })
        haptic.clearHistoryForTesting()

        // Verify subtle amplitude & primitive scaling order: LIGHT < MEDIUM < STRONG
        haptic.hapticIntensity = HapticIntensity.LIGHT
        assertEquals(0.5f, haptic.hapticIntensity.scaleFactor, 0.01f)
        val lightAmp = haptic.scaledAmplitude(150)
        val lightPrim = haptic.scaledPrimitive(0.6f)
        val lightDur = haptic.scaledDurationMs(40L)

        haptic.hapticIntensity = HapticIntensity.MEDIUM
        assertEquals(1.0f, haptic.hapticIntensity.scaleFactor, 0.01f)
        val mediumAmp = haptic.scaledAmplitude(150)
        val mediumPrim = haptic.scaledPrimitive(0.6f)
        val mediumDur = haptic.scaledDurationMs(40L)

        haptic.hapticIntensity = HapticIntensity.STRONG
        assertEquals(1.5f, haptic.hapticIntensity.scaleFactor, 0.01f)
        val strongAmp = haptic.scaledAmplitude(150)
        val strongPrim = haptic.scaledPrimitive(0.6f)
        val strongDur = haptic.scaledDurationMs(40L)

        assertTrue("Light amplitude must be subtler than Medium", lightAmp < mediumAmp)
        assertTrue("Medium amplitude must be subtler than Strong", mediumAmp < strongAmp)
        assertTrue("Light primitive must be subtler than Medium", lightPrim < mediumPrim)
        assertTrue("Medium primitive must be subtler than Strong", mediumPrim < strongPrim)
        assertTrue("Light duration must be shorter than Medium", lightDur < mediumDur)
        assertTrue("Medium duration must be shorter than Strong", mediumDur < strongDur)

        // Trigger all card, whack, and power-up tactile signatures
        haptic.vibrateCardPress()
        fakeTimeMs += 100L
        haptic.vibrateCardFlip(2)
        fakeTimeMs += 100L
        haptic.vibrateStockDraw()
        fakeTimeMs += 100L
        haptic.vibrateStockRedeal()
        fakeTimeMs += 100L
        haptic.vibrateCardDeflect()
        fakeTimeMs += 100L
        haptic.vibrateWhack()
        fakeTimeMs += 100L
        haptic.vibrateStreak(4)
        fakeTimeMs += 100L
        haptic.vibrateGoldenMole()
        fakeTimeMs += 100L
        haptic.vibrateJokerWild()
        fakeTimeMs += 100L
        haptic.vibrateBossStun()
        fakeTimeMs += 100L
        haptic.vibratePowerUpWild()
        fakeTimeMs += 100L
        haptic.vibratePowerUpPeek()
        fakeTimeMs += 100L
        haptic.vibratePowerUpUndo()
        fakeTimeMs += 100L
        haptic.vibratePowerUpHint()
        fakeTimeMs += 100L
        haptic.vibrateSoftReject()

        assertTrue(haptic.patternHistory.containsAll(listOf(
            HapticPattern.CARD_PRESS,
            HapticPattern.CARD_FLIP,
            HapticPattern.STOCK_DRAW,
            HapticPattern.STOCK_REDEAL,
            HapticPattern.CARD_DEFLECT,
            HapticPattern.WHACK,
            HapticPattern.STREAK,
            HapticPattern.GOLDEN_MOLE,
            HapticPattern.JOKER_WILD,
            HapticPattern.BOSS_STUN,
            HapticPattern.POWERUP_WILD,
            HapticPattern.POWERUP_PEEK,
            HapticPattern.POWERUP_UNDO,
            HapticPattern.POWERUP_HINT,
            HapticPattern.SOFT_REJECT
        )))

        // Master toggle off suppresses any further haptic events
        val countBeforeDisable = haptic.triggeredPatternCount
        haptic.isHapticsEnabled = false
        haptic.vibrateCardPress()
        haptic.vibrateStockDraw()
        haptic.vibratePowerUpWild()
        haptic.testHaptic(HapticIntensity.STRONG)
        assertEquals(countBeforeDisable, haptic.triggeredPatternCount)
        assertEquals(HapticPattern.SOFT_REJECT, haptic.lastTriggeredPattern)
    }

    @Test
    fun `game view model dispatches subtle haptics for card press stock draw redeal power ups and whacks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.startNewGame(GameMode.CLASSIC)
        vm.shopManager.resetInventoryForTesting()
        vm.refreshShopAndInventory()
        vm.hapticManager.isHapticsEnabled = true
        vm.hapticManager.clearHistoryForTesting()

        val initialTableau = vm.uiState.value.tableau
        val coveredIdx = initialTableau.indices.first { !TriPeaksEngine.isCardExposed(it, initialTableau) }
        val exposedIdx = initialTableau.indices.first { TriPeaksEngine.isCardExposed(it, initialTableau) }

        // Covered card press should be ignored; exposed card press dispatches CARD_PRESS
        vm.onCardPressed(initialTableau[coveredIdx].id)
        assertEquals(0, vm.hapticManager.triggeredPatternCount)

        vm.onCardPressed(initialTableau[exposedIdx].id)
        assertEquals(HapticPattern.CARD_PRESS, vm.hapticManager.lastTriggeredPattern)

        // Stock draw and re-deal haptics
        vm.hapticManager.clearHistoryForTesting()
        vm.drawStock()
        assertEquals(HapticPattern.STOCK_DRAW, vm.hapticManager.lastTriggeredPattern)

        val remainingAfterFirstDraw = vm.uiState.value.stock.size
        repeat(remainingAfterFirstDraw) { vm.drawStock() }
        vm.hapticManager.clearHistoryForTesting()
        if (vm.uiState.value.reDealsRemaining > 0 && vm.uiState.value.stock.isEmpty()) {
            vm.drawStock()
            assertEquals(HapticPattern.STOCK_REDEAL, vm.hapticManager.lastTriggeredPattern)
        }

        // Power-ups: soft reject when empty, dedicated patterns when available
        vm.startNewGame(GameMode.CLASSIC)
        while (vm.shopManager.consumeWildCard()) { /* drain starter wild cards */ }
        while (vm.shopManager.consumePeekToken()) { /* drain starter peek tokens */ }
        vm.refreshShopAndInventory()
        vm.hapticManager.clearHistoryForTesting()
        vm.activateGoldenMallet()
        assertEquals(HapticPattern.SOFT_REJECT, vm.hapticManager.lastTriggeredPattern)

        vm.shopManager.addWildCards(1)
        vm.shopManager.addPeekTokens(1)
        vm.refreshShopAndInventory()

        vm.peekNextStockCard()
        assertEquals(HapticPattern.POWERUP_PEEK, vm.hapticManager.lastTriggeredPattern)

        vm.activateGoldenMallet()
        assertEquals(HapticPattern.POWERUP_WILD, vm.hapticManager.lastTriggeredPattern)

        // Hint & Locked deflection & Whack + Undo
        vm.requestHint()
        assertEquals(HapticPattern.POWERUP_HINT, vm.hapticManager.lastTriggeredPattern)

        val currentTableau = vm.uiState.value.tableau
        val targetExposed = currentTableau.indices.first { TriPeaksEngine.isCardExposed(it, currentTableau) }
        val targetCard = currentTableau[targetExposed]

        vm.hapticManager.clearHistoryForTesting()
        vm.lockCardForTesting(targetCard.id)
        vm.whackCard(targetCard.id, 100f, 200f)
        assertEquals(HapticPattern.CARD_DEFLECT, vm.hapticManager.lastTriggeredPattern)

        // Pick another exposed card and whack with Wild Mallet active
        val updatedTableau = vm.uiState.value.tableau
        val whackTarget = updatedTableau.indices
            .map { updatedTableau[it] }
            .first { !it.isLockedByBoss && !it.isRemoved && TriPeaksEngine.isCardExposed(updatedTableau.indexOf(it), updatedTableau) }

        vm.hapticManager.clearHistoryForTesting()
        vm.whackCard(whackTarget.id, 120f, 220f)
        assertTrue(
            "Valid whack must dispatch a mole impact pattern",
            vm.hapticManager.patternHistory.any {
                it in setOf(
                    HapticPattern.WHACK,
                    HapticPattern.GOLDEN_MOLE,
                    HapticPattern.JOKER_WILD,
                    HapticPattern.EXPLOSION
                )
            }
        )

        vm.undo()
        assertEquals(HapticPattern.POWERUP_UNDO, vm.hapticManager.lastTriggeredPattern)
    }

    @Test
    fun `tutorial engine builds deterministic lesson board and defines clean step transitions`() {
        val deal = TutorialEngine.buildLessonDeal()
        assertEquals(TriPeaksEngine.TABLEAU_SIZE, deal.tableau.size)
        assertEquals(7, deal.tableau.count { !it.isRemoved })
        assertEquals(CardRank.SIX, deal.wasteCard.rank)
        assertEquals(1, deal.stock.size)
        assertEquals(CardRank.ACE, deal.stock.first().rank)

        // Check initially exposed cards on lesson board
        assertTrue(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_LEFT_GUARD_INDEX, deal.tableau))
        assertTrue(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_CENTER_GUARD_INDEX, deal.tableau))
        assertTrue(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_RIGHT_GUARD_INDEX, deal.tableau))
        assertTrue(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_DECOY_INDEX, deal.tableau))
        assertFalse(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_GOLDEN_INDEX, deal.tableau))
        assertFalse(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_BOMB_INDEX, deal.tableau))
        assertFalse(TriPeaksEngine.isCardExposed(TutorialEngine.LESSON_PEAK_TIP_INDEX, deal.tableau))

        // Verify transition sequence
        assertEquals(TutorialStep.WHACK_STREAK_UNCOVER, TutorialEngine.nextStepAfterWhack(TutorialStep.WHACK_PLUS_ONE))
        assertEquals(TutorialStep.DRAW_STOCK, TutorialEngine.nextStepAfterWhack(TutorialStep.WHACK_STREAK_UNCOVER))
        assertEquals(TutorialStep.WHACK_ACE_KING_GOLDEN, TutorialEngine.nextStepAfterStockDraw(TutorialStep.DRAW_STOCK))
        assertEquals(TutorialStep.ACTIVATE_WILD, TutorialEngine.nextStepAfterWhack(TutorialStep.WHACK_ACE_KING_GOLDEN))
        assertEquals(TutorialStep.WHACK_ANY_WITH_WILD, TutorialEngine.nextStepAfterWildActivated(TutorialStep.ACTIVATE_WILD))
        assertEquals(TutorialStep.DETONATE_BOMB, TutorialEngine.nextStepAfterWhack(TutorialStep.WHACK_ANY_WITH_WILD))
        assertEquals(TutorialStep.COMPLETED, TutorialEngine.nextStepAfterWhack(TutorialStep.DETONATE_BOMB))
    }

    @Test
    fun `guided tutorial auto starts once for new players walks all mechanics and awards one time coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE).edit().clear().apply()

        val vm = GameViewModel(context)
        vm.shopManager.resetInventoryForTesting()
        vm.refreshShopAndInventory()
        val startingCoins = vm.uiState.value.playerCoins

        assertFalse(vm.uiState.value.hasCompletedTutorial)
        assertTrue(vm.uiState.value.isInitialModeSelectOpen)

        // Player picks a mode then dismisses initial mode dialog -> auto-starts tutorial once
        vm.selectMode(GameMode.CLASSIC)
        vm.closeModeSelectDialog()

        assertTrue("Tutorial should auto-start for first-time players", vm.uiState.value.tutorialState.isActive)
        assertEquals(TutorialStep.WHACK_PLUS_ONE, vm.uiState.value.tutorialState.step)
        assertEquals(TutorialEngine.LESSON_LEFT_GUARD_INDEX, vm.uiState.value.tutorialState.targetCardId)
        assertFalse("Timer stays paused during guided tutorial", vm.uiState.value.isTimerRunning)

        // Wrong decoy whack sets helpful nudge and costs ZERO lives
        val livesBeforeWrongTap = vm.uiState.value.lives
        vm.whackCard(TutorialEngine.LESSON_DECOY_INDEX, 150f, 150f)
        assertEquals(livesBeforeWrongTap, vm.uiState.value.lives)
        assertEquals(TutorialStep.WHACK_PLUS_ONE, vm.uiState.value.tutorialState.step)
        assertNotNull(vm.uiState.value.tutorialState.nudgeMessage)

        // Step 1: Whack 7♥ (+1 onto 6♠)
        vm.whackCard(TutorialEngine.LESSON_LEFT_GUARD_INDEX, 100f, 200f)
        assertEquals(TutorialStep.WHACK_STREAK_UNCOVER, vm.uiState.value.tutorialState.step)
        assertEquals(1, vm.uiState.value.streak)
        assertEquals(25, vm.uiState.value.powerMeter)

        // Step 2: Whack 8♣ (+1) -> 2x streak and uncovers Golden K♦
        vm.whackCard(TutorialEngine.LESSON_CENTER_GUARD_INDEX, 140f, 200f)
        assertEquals(TutorialStep.DRAW_STOCK, vm.uiState.value.tutorialState.step)
        assertEquals(2, vm.uiState.value.streak)
        assertTrue(vm.uiState.value.tableau[TutorialEngine.LESSON_GOLDEN_INDEX].isFaceUp)

        // Wrong whack during DRAW_STOCK nudges without penalty
        vm.whackCard(TutorialEngine.LESSON_RIGHT_GUARD_INDEX, 180f, 200f)
        assertEquals(TutorialStep.DRAW_STOCK, vm.uiState.value.tutorialState.step)
        assertNotNull(vm.uiState.value.tutorialState.nudgeMessage)

        // Step 3: Draw Stock A♥
        vm.drawStock()
        assertEquals(TutorialStep.WHACK_ACE_KING_GOLDEN, vm.uiState.value.tutorialState.step)
        assertEquals(CardRank.ACE, vm.uiState.value.wasteCard?.rank)
        assertEquals(0, vm.uiState.value.streak)

        // Step 4: Whack Golden Mole K♦ onto A♥ (Ace-King wrap + full Wild charge)
        vm.whackCard(TutorialEngine.LESSON_GOLDEN_INDEX, 120f, 160f)
        assertEquals(TutorialStep.ACTIVATE_WILD, vm.uiState.value.tutorialState.step)
        assertEquals(100, vm.uiState.value.powerMeter)
        assertEquals(TutorialHighlightTarget.WILD_BUTTON, vm.uiState.value.tutorialState.step.highlightTarget)

        // Step 5a: Activate Wild Mallet
        vm.activateGoldenMallet()
        assertTrue(vm.uiState.value.isGoldenMalletActive)
        assertEquals(TutorialStep.WHACK_ANY_WITH_WILD, vm.uiState.value.tutorialState.step)

        // Step 5b: Whack 2♦ with Wild Mallet -> uncovers Bomb 3♣
        vm.whackCard(TutorialEngine.LESSON_RIGHT_GUARD_INDEX, 200f, 200f)
        assertEquals(TutorialStep.DETONATE_BOMB, vm.uiState.value.tutorialState.step)
        assertFalse(vm.uiState.value.isGoldenMalletActive)
        assertTrue(vm.uiState.value.tableau[TutorialEngine.LESSON_BOMB_INDEX].isFaceUp)

        // Step 6: Detonate Bomb 3♣ -> clears bomb, decoy 9♠, and Peak tip Q♠, completes tutorial & awards +100 coins
        vm.whackCard(TutorialEngine.LESSON_BOMB_INDEX, 170f, 160f)
        assertEquals(TutorialStep.COMPLETED, vm.uiState.value.tutorialState.step)
        assertTrue(vm.uiState.value.hasCompletedTutorial)
        assertTrue(vm.uiState.value.hasClaimedTutorialReward)
        assertFalse("PostGameOverlay must stay hidden during tutorial completion", vm.uiState.value.isVictory)
        assertEquals(TutorialEngine.GRADUATION_COIN_REWARD, vm.uiState.value.tutorialState.rewardCoinsAwarded)
        assertEquals(startingCoins + TutorialEngine.GRADUATION_COIN_REWARD, vm.uiState.value.playerCoins)
        assertTrue(vm.uiState.value.tableau[TutorialEngine.LESSON_PEAK_TIP_INDEX].isRemoved)

        // Replay does not double-award coins
        vm.replayTutorial()
        assertEquals(TutorialStep.WHACK_PLUS_ONE, vm.uiState.value.tutorialState.step)
        vm.whackCard(TutorialEngine.LESSON_LEFT_GUARD_INDEX, 100f, 200f)
        vm.whackCard(TutorialEngine.LESSON_CENTER_GUARD_INDEX, 140f, 200f)
        vm.drawStock()
        vm.whackCard(TutorialEngine.LESSON_GOLDEN_INDEX, 120f, 160f)
        vm.activateGoldenMallet()
        vm.whackCard(TutorialEngine.LESSON_RIGHT_GUARD_INDEX, 200f, 200f)
        vm.whackCard(TutorialEngine.LESSON_BOMB_INDEX, 170f, 160f)
        assertEquals(TutorialStep.COMPLETED, vm.uiState.value.tutorialState.step)
        assertEquals(0, vm.uiState.value.tutorialState.rewardCoinsAwarded)
        assertEquals(startingCoins + TutorialEngine.GRADUATION_COIN_REWARD, vm.uiState.value.playerCoins)

        // Finish exits tutorial into standard 28-card Tri-Peaks board
        vm.finishTutorialAndPlay()
        assertFalse(vm.uiState.value.tutorialState.isActive)
        assertEquals(23, vm.uiState.value.stock.size)

        // Returning player on subsequent launch should NOT auto-start tutorial
        val secondLaunchVm = GameViewModel(context)
        assertTrue(secondLaunchVm.uiState.value.hasCompletedTutorial)
        secondLaunchVm.closeModeSelectDialog()
        assertFalse(secondLaunchVm.uiState.value.tutorialState.isActive)
    }

    @Test
    fun `skipping guided tutorial marks completion and launches real game immediately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE).edit().clear().apply()

        val vm = GameViewModel(context)
        vm.startGuidedTutorial(isReplay = false, returnToMode = GameMode.ARCADE_RUSH, returnToDifficulty = Difficulty.HARD)
        assertTrue(vm.uiState.value.tutorialState.isActive)

        vm.skipTutorial()
        assertFalse(vm.uiState.value.tutorialState.isActive)
        assertTrue(vm.uiState.value.hasCompletedTutorial)
        assertEquals(GameMode.ARCADE_RUSH, vm.uiState.value.gameMode)
        assertEquals(Difficulty.HARD, vm.uiState.value.difficulty)
        assertEquals(23, vm.uiState.value.stock.size)
    }

    @Test
    fun `achievement manager tracks 100 mole whacks, 10-streak master, and millionaire lifetime score with idempotent claims`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = com.example.data.AchievementManager(context)
        manager.resetToDefaults()

        // Progress toward 100 Mole Whacks & 10-Streak Master & Millionaire
        val firstPassUnlocks = manager.recordGameplayProgress(
            molesDelta = 60,
            scoreDelta = 400_000,
            maxStreakCandidate = 8,
            bombsDelta = 4,
            highScore = 8_500,
            bossesDefeated = 1,
            dailyCompletedCount = 2
        )
        assertTrue("No achievements should unlock yet", firstPassUnlocks.isEmpty())

        // Second pass pushes moles past 100, streak to 10, and lifetime cumulative score past 1,000,000
        val secondPassUnlocks = manager.recordGameplayProgress(
            molesDelta = 45,
            scoreDelta = 650_000,
            maxStreakCandidate = 10,
            bombsDelta = 6,
            highScore = 12_000,
            bossesDefeated = 3,
            dailyCompletedCount = 7
        )
        val unlockedIds = secondPassUnlocks.map { it.id }.toSet()
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_MOLE_WHACKS_100))
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_STREAK_MASTER_10))
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_MILLIONAIRE))
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_BOMB_SQUAD_10))
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_CENTURY_CLUB_10K))
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_BOSS_CONQUEROR_3))
        assertTrue(unlockedIds.contains(com.example.data.AchievementManager.ID_DAILY_DEVOTEE_7))

        val stats = manager.getCareerStats(highScore = 12_000, bossesDefeated = 3, dailyCompletedCount = 7)
        assertEquals(105L, stats.lifetimeMolesWhacked)
        assertEquals(1_050_000L, stats.lifetimeScore)
        assertEquals(10, stats.bestMaxStreak)

        // Claim Millionaire (+1,000 coins) cleanly once and verify duplicate claim returns null
        val claimedMillionaire = manager.claimAchievement(
            achievementId = com.example.data.AchievementManager.ID_MILLIONAIRE,
            highScore = 12_000,
            bossesDefeated = 3,
            dailyCompletedCount = 7
        )
        assertNotNull(claimedMillionaire)
        assertEquals(1000, claimedMillionaire!!.rewardCoins)
        assertTrue(claimedMillionaire.isClaimed)

        val duplicateClaim = manager.claimAchievement(
            achievementId = com.example.data.AchievementManager.ID_MILLIONAIRE,
            highScore = 12_000,
            bossesDefeated = 3,
            dailyCompletedCount = 7
        )
        assertEquals(null, duplicateClaim)
    }

    @Test
    fun `view model advances career achievements in real gameplay, excludes tutorial whacks, claims coins, and syncs cloud snapshots`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.shopManager.resetToDefaults()
        vm.dailyChallengeManager.resetToDefaults()
        vm.achievementManager.resetToDefaults()
        vm.refreshShopAndInventory()
        vm.refreshProfileTrophies()

        // Tutorial whacks must NOT increment career achievement counters
        vm.startGuidedTutorial(isReplay = false, returnToMode = GameMode.CLASSIC, returnToDifficulty = Difficulty.MEDIUM)
        vm.whackCard(TutorialEngine.LESSON_LEFT_GUARD_INDEX, 100f, 200f)
        assertEquals(0L, vm.uiState.value.careerStats.lifetimeMolesWhacked)
        assertEquals(0L, vm.uiState.value.careerStats.lifetimeScore)

        // Real gameplay whack increments career lifetime score and mole whacks
        vm.skipTutorial()
        val state = vm.uiState.value
        val validCard = state.tableau.indices
            .filter { TriPeaksEngine.isCardExposed(it, state.tableau) }
            .map { state.tableau[it] }
            .firstOrNull { it.canMatchWith(state.wasteCard) }
        if (validCard != null) {
            vm.whackCard(validCard.id, 120f, 180f)
            assertTrue(vm.uiState.value.careerStats.lifetimeMolesWhacked >= 1L)
            assertTrue(vm.uiState.value.careerStats.lifetimeScore > 0L)
        }

        // Seed progression via AchievementManager to unlock 100 Mole Whacks & claim its +150 coin reward
        vm.achievementManager.recordGameplayProgress(
            molesDelta = 100,
            scoreDelta = 250_000,
            maxStreakCandidate = 10,
            highScore = vm.uiState.value.highScore,
            bossesDefeated = 0,
            dailyCompletedCount = 0
        )
        vm.refreshProfileTrophies()
        assertTrue(vm.uiState.value.unclaimedAchievementsCount >= 2)

        val coinsBeforeClaim = vm.uiState.value.playerCoins
        vm.claimAchievementReward(com.example.data.AchievementManager.ID_MOLE_WHACKS_100)
        assertEquals(coinsBeforeClaim + 150, vm.uiState.value.playerCoins)
        assertTrue(
            vm.uiState.value.achievements
                .first { it.id == com.example.data.AchievementManager.ID_MOLE_WHACKS_100 }
                .isClaimed
        )

        // Duplicate claim does not award coins twice
        vm.claimAchievementReward(com.example.data.AchievementManager.ID_MOLE_WHACKS_100)
        assertEquals(coinsBeforeClaim + 150, vm.uiState.value.playerCoins)

        // Cloud snapshot carries Millionaire unlock from another device + claims
        val remoteWithMillionaire = com.example.model.firebase.UserProfile(
            id = "user_ach",
            userId = "user_ach",
            displayName = "Badge Collector",
            coins = (coinsBeforeClaim + 150).toLong(),
            highScore = 15_000L,
            bossesDefeated = 1L,
            lifetimeMolesWhacked = 80L, // local has >= 100 so max keeps local >= 100 and triggers write-back
            lifetimeScore = 1_100_000L,
            bestMaxStreak = 6L,
            lifetimeBombsDetonated = 3L,
            unlockedAchievementIds = listOf(com.example.data.AchievementManager.ID_MILLIONAIRE),
            claimedAchievementIds = listOf(com.example.data.AchievementManager.ID_STREAK_MASTER_10)
        )
        val needsWriteBack = vm.applyCloudProfileSnapshot(remoteWithMillionaire)
        assertTrue("Local claimed 100-whack & higher mole count should trigger cloud write-back", needsWriteBack)

        val mergedState = vm.uiState.value
        assertEquals(1_100_000L, mergedState.careerStats.lifetimeScore)
        assertTrue(mergedState.careerStats.lifetimeMolesWhacked >= 100L)
        assertEquals(10, mergedState.careerStats.bestMaxStreak)
        assertTrue(mergedState.achievements.first { it.id == com.example.data.AchievementManager.ID_MILLIONAIRE }.isReadyToClaim)
        assertTrue(mergedState.achievements.first { it.id == com.example.data.AchievementManager.ID_MOLE_WHACKS_100 }.isClaimed)
        assertTrue(mergedState.achievements.first { it.id == com.example.data.AchievementManager.ID_STREAK_MASTER_10 }.isClaimed)

        // Subsequent synced snapshot requires no echo write-back
        val fullySyncedRemote = remoteWithMillionaire.copy(
            unlockedTrophyIds = vm.dailyChallengeManager.getUnlockedTrophyIds().sorted(),
            lifetimeMolesWhacked = mergedState.careerStats.lifetimeMolesWhacked,
            lifetimeScore = mergedState.careerStats.lifetimeScore,
            bestMaxStreak = mergedState.careerStats.bestMaxStreak.toLong(),
            unlockedAchievementIds = vm.achievementManager.getUnlockedAchievementIds().sorted(),
            claimedAchievementIds = vm.achievementManager.getClaimedAchievementIds().sorted(),
            dailyMissionLogDate = mergedState.dailyMissionLogDate,
            dailyMissionLogEntries = vm.dailyMissionLogManager.exportCloudEntries()
        )
        assertFalse(vm.applyCloudProfileSnapshot(fullySyncedRemote))
    }

    @Test
    fun `mole master badge unlocks at 500 total whacks and triggers slide-in visual notification flow`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(context)
        vm.shopManager.resetToDefaults()
        vm.dailyChallengeManager.resetToDefaults()
        vm.achievementManager.resetToDefaults()
        vm.refreshShopAndInventory()
        vm.refreshProfileTrophies()

        // Verify Mole Master definition exists with 500 total whacks target
        val moleMasterInitial = vm.uiState.value.achievements
            .firstOrNull { it.id == com.example.data.AchievementManager.ID_MOLE_WHACKS_500 }
        assertNotNull("Mole Master badge should be registered", moleMasterInitial)
        assertEquals("Mole Master", moleMasterInitial!!.title)
        assertEquals(500L, moleMasterInitial.progressTarget)
        assertEquals(400, moleMasterInitial.rewardCoins)
        assertFalse(moleMasterInitial.isUnlocked)
        assertEquals(null, vm.uiState.value.activeAchievementNotification)

        // Pre-seed to 499 mole whacks (100 Mole Whacks already unlocked)
        vm.achievementManager.recordGameplayProgress(
            molesDelta = 499,
            scoreDelta = 50_000,
            maxStreakCandidate = 4,
            highScore = 5_000,
            bossesDefeated = 0,
            dailyCompletedCount = 0
        )
        vm.refreshProfileTrophies()
        assertFalse(
            "Mole Master should remain locked at 499 whacks",
            vm.uiState.value.achievements
                .first { it.id == com.example.data.AchievementManager.ID_MOLE_WHACKS_500 }
                .isUnlocked
        )

        // Perform a real gameplay whack crossing 500 total mole whacks -> triggers Mole Master slide-in notification
        vm.startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
        val state = vm.uiState.value
        val validCard = state.tableau.indices
            .filter { TriPeaksEngine.isCardExposed(it, state.tableau) }
            .map { state.tableau[it] }
            .firstOrNull { it.canMatchWith(state.wasteCard) }
            ?: run {
                vm.shopManager.addWildCards(1)
                vm.refreshShopAndInventory()
                vm.activateGoldenMallet()
                state.tableau[18]
            }

        vm.whackCard(validCard.id, 140f, 200f)

        val updatedState = vm.uiState.value
        assertTrue(updatedState.careerStats.lifetimeMolesWhacked >= 500L)
        val unlockedMoleMaster = updatedState.achievements
            .first { it.id == com.example.data.AchievementManager.ID_MOLE_WHACKS_500 }
        assertTrue("Mole Master should unlock at 500 total whacks", unlockedMoleMaster.isUnlocked)
        assertTrue(unlockedMoleMaster.isReadyToClaim)

        // Slide-in visual notification should be active for Mole Master
        val notification = updatedState.activeAchievementNotification
        assertNotNull("Slide-in notification should appear on milestone hit", notification)
        assertEquals(com.example.data.AchievementManager.ID_MOLE_WHACKS_500, notification!!.id)
        assertEquals("Mole Master", notification.title)

        // Tapping notification dismisses it and opens Profile directly on Achievements tab
        vm.openAchievementsFromNotification()
        assertEquals(null, vm.uiState.value.activeAchievementNotification)
        assertTrue(vm.uiState.value.showPlayerProfileDialog)
        assertEquals(com.example.model.ProfileTab.ACHIEVEMENTS, vm.uiState.value.profileInitialTab)

        // Closing Profile resets initialTab to Overview
        vm.closePlayerProfileDialog()
        assertFalse(vm.uiState.value.showPlayerProfileDialog)
        assertEquals(com.example.model.ProfileTab.OVERVIEW, vm.uiState.value.profileInitialTab)

        // Sequential queued notification dismissal works cleanly
        val badge1 = updatedState.achievements.first { it.id == com.example.data.AchievementManager.ID_MOLE_WHACKS_100 }
        vm.enqueueAchievementNotifications(listOf(badge1, unlockedMoleMaster))
        assertEquals(badge1.id, vm.uiState.value.activeAchievementNotification?.id)
        vm.dismissAchievementNotification()
        assertEquals(unlockedMoleMaster.id, vm.uiState.value.activeAchievementNotification?.id)
        vm.dismissAchievementNotification()
        assertEquals(null, vm.uiState.value.activeAchievementNotification)
    }

    @Test
    fun `ambient lighting system shifts intensity glow and dimming across weather themes`() {
        val noon = com.example.ui.graphics3d.AmbientLightingSystem.forWeatherTheme(
            com.example.model.TimeOfDayTheme.NOON
        )
        val morning = com.example.ui.graphics3d.AmbientLightingSystem.forWeatherTheme(
            com.example.model.TimeOfDayTheme.MORNING
        )
        val sunset = com.example.ui.graphics3d.AmbientLightingSystem.forWeatherTheme(
            com.example.model.TimeOfDayTheme.SUNSET
        )
        val moonlight = com.example.ui.graphics3d.AmbientLightingSystem.forWeatherTheme(
            com.example.model.TimeOfDayTheme.MOONLIGHT
        )

        // Intensity hierarchy: Noon (brightest glow) > Morning > Sunset > Moonlight (dimmed night)
        assertTrue(noon.ambientIntensity > morning.ambientIntensity)
        assertTrue(morning.ambientIntensity > sunset.ambientIntensity)
        assertTrue(sunset.ambientIntensity > moonlight.ambientIntensity)
        assertEquals(100, noon.ambientPercent)
        assertEquals(32, moonlight.ambientPercent)

        // Bright overhead glow at noon vs dimming overlay during moonlight
        assertTrue(noon.boardGlowAlpha > moonlight.boardGlowAlpha)
        assertTrue(noon.specularIntensity > moonlight.specularIntensity)
        assertEquals(0f, noon.boardDimAlpha, 0.001f)
        assertTrue(moonlight.boardDimAlpha > sunset.boardDimAlpha)
        assertTrue(sunset.boardDimAlpha > morning.boardDimAlpha)

        // Directional light source tracks sun/moon arc from morning left -> noon zenith -> sunset right
        assertTrue(morning.lightOriginX < noon.lightOriginX)
        assertTrue(noon.lightOriginX < sunset.lightOriginX)

        // Boss Rush lair adapts ambient lighting while retaining weather identity
        val noonBoss = com.example.ui.graphics3d.AmbientLightingSystem.forWeatherTheme(
            com.example.model.TimeOfDayTheme.NOON,
            isBossMode = true
        )
        assertTrue(noonBoss.isBossMode)
        assertTrue(noonBoss.ambientIntensity < noon.ambientIntensity)
        assertTrue(noonBoss.boardDimAlpha > noon.boardDimAlpha)
    }
}










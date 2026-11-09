package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticManager
import com.example.audio.MusicManager
import com.example.audio.MusicTrack
import com.example.audio.SoundManager
import com.example.data.BossRushManager
import com.example.data.BossTickEffect
import com.example.data.DailyChallengeManager
import com.example.data.DailyMissionManager
import com.example.data.HighScoreManager
import com.example.data.ShopManager
import com.example.logic.TriPeaksEngine
import com.example.model.BossAttackState
import com.example.model.BossStage
import com.example.model.BossState
import com.example.model.DailyMission
import com.example.model.Difficulty
import com.example.model.GameCard
import com.example.model.GameMode
import com.example.model.MissionRewardType
import com.example.model.MissionType
import com.example.model.ParticleBurst
import com.example.model.ParticleFactory
import com.example.model.ParticleType
import com.example.model.PlayerInventory
import com.example.model.PowerUpBundle
import com.example.model.PowerUpShopItem
import com.example.model.SolitaireSnapshot
import com.example.model.SpecialCardType
import com.example.model.WhackEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
    val tableau: List<GameCard> = emptyList(),
    val wasteCard: GameCard? = null,
    val stock: List<GameCard> = emptyList(),
    val wasteHistory: List<GameCard> = emptyList(),
    val score: Int = 0,
    val highScore: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val molesWhacked: Int = 0,
    val gameMode: GameMode = GameMode.CLASSIC,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val timeRemaining: Int = 300,
    val isTimerRunning: Boolean = false,
    val isGameOver: Boolean = false,
    val isOutOfLives: Boolean = false,
    val isTimeUp: Boolean = false,
    val isVictory: Boolean = false,
    val clearedPeaks: Set<Int> = emptySet(),
    val powerMeter: Int = 0, // 0..100 for Wild Card
    val isGoldenMalletActive: Boolean = false,
    val peekMeter: Int = 100, // 0..100 for Peek power-up
    val peekedCard: GameCard? = null,
    val activeEffect: WhackEffect? = null,
    val malletSwingPos: Pair<Float, Float>? = null,
    val isScreenShaking: Boolean = false,
    val reDealsRemaining: Int = 1,
    val canUndo: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val showRulesDialog: Boolean = false,
    val showModeSelectDialog: Boolean = false,
    val showDifficultyDialog: Boolean = false,
    val showHighScoresDialog: Boolean = false,
    val highScores: List<com.example.model.GameSessionRecord> = emptyList(),
    val showCalendarDialog: Boolean = false,
    val dailyStreak: Int = 0,
    val isDailyCompletedToday: Boolean = false,
    val hintedCardId: Int? = null,
    val dailyMissions: List<DailyMission> = emptyList(),
    val playerCoins: Int = 100,
    val showDailyMissionsDialog: Boolean = false,
    val unclaimedMissionsCount: Int = 0,
    val playerInventory: PlayerInventory = PlayerInventory(),
    val showShopScreen: Boolean = false,
    val wildCardsInventory: Int = 1,
    val undoTokensInventory: Int = 2,
    val peekTokensInventory: Int = 1,
    val isMusicEnabled: Boolean = true,
    val musicVolume: Float = 0.75f,
    val currentMusicTrack: MusicTrack = MusicTrack.MENU,
    val showAudioSettingsDialog: Boolean = false,
    val activeParticleBursts: List<ParticleBurst> = emptyList(),
    val bossState: BossState = BossState()
)

class GameViewModel(
    context: Context,
    val soundManager: SoundManager = SoundManager(context),
    val hapticManager: HapticManager = HapticManager(context),
    val musicManager: MusicManager = MusicManager(context)
) : ViewModel() {

    val highScoreManager = HighScoreManager(context)
    val dailyChallengeManager = DailyChallengeManager(context)
    val dailyMissionManager = DailyMissionManager(context)
    val shopManager = ShopManager(context)
    val bossRushManager = BossRushManager()
    private val prefs = context.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE)
    private var persistedHighScore = prefs.getInt("high_score", 0)

    private val _uiState = MutableStateFlow(
        GameUiState(
            highScore = persistedHighScore,
            difficulty = Difficulty.MEDIUM,
            lives = Difficulty.MEDIUM.initialLives,
            maxLives = Difficulty.MEDIUM.initialLives,
            timeRemaining = Difficulty.MEDIUM.timeLimitSec,
            reDealsRemaining = Difficulty.MEDIUM.reDeals,
            highScores = highScoreManager.getRecords(),
            dailyStreak = dailyChallengeManager.getCurrentStreak(),
            isDailyCompletedToday = dailyChallengeManager.isTodayCompleted(),
            dailyMissions = dailyMissionManager.getDailyMissions(),
            playerCoins = shopManager.getCoins(),
            unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount(),
            playerInventory = shopManager.getInventory(),
            wildCardsInventory = shopManager.getWildCards(),
            undoTokensInventory = shopManager.getUndoTokens(),
            peekTokensInventory = shopManager.getPeekTokens(),
            canUndo = shopManager.getUndoTokens() > 0,
            isMusicEnabled = musicManager.isMusicEnabled,
            musicVolume = musicManager.musicVolume,
            currentMusicTrack = musicManager.currentTrack,
            bossState = bossRushManager.state
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val undoStack = mutableListOf<SolitaireSnapshot>()
    private val recentWhackTimestamps = mutableListOf<Long>()
    private var sessionJokersUsed = 0
    private var timerJob: Job? = null
    private var molePopJob: Job? = null
    private var peekJob: Job? = null
    private var bossAttackJob: Job? = null
    private var effectIdCounter = 0L

    init {
        startNewGame(GameMode.CLASSIC, Difficulty.MEDIUM)
    }

    private fun updateHighScore(newScore: Int) {
        if (newScore > persistedHighScore) {
            persistedHighScore = newScore
            prefs.edit().putInt("high_score", newScore).apply()
        }
    }

    fun startNewGame(
        mode: GameMode = _uiState.value.gameMode,
        difficulty: Difficulty = _uiState.value.difficulty
    ) {
        timerJob?.cancel()
        molePopJob?.cancel()
        peekJob?.cancel()
        bossAttackJob?.cancel()
        undoStack.clear()
        recentWhackTimestamps.clear()
        sessionJokersUsed = 0

        if (mode == GameMode.BOSS_RUSH) {
            bossRushManager.startBossRush(BossStage.CAPTAIN_CLAWS)
        }

        val deal = TriPeaksEngine.dealNewGame(mode)

        _uiState.update { current ->
            current.copy(
                tableau = deal.tableau,
                wasteCard = deal.wasteCard,
                stock = deal.stock,
                wasteHistory = listOf(deal.wasteCard),
                score = 0,
                streak = 0,
                maxStreak = 0,
                molesWhacked = 0,
                gameMode = mode,
                difficulty = difficulty,
                lives = difficulty.initialLives,
                maxLives = difficulty.initialLives,
                timeRemaining = difficulty.timeLimitSec,
                isTimerRunning = false,
                isGameOver = false,
                isOutOfLives = false,
                isTimeUp = false,
                isVictory = false,
                clearedPeaks = emptySet(),
                powerMeter = 0,
                isGoldenMalletActive = false,
                peekMeter = 100,
                peekedCard = null,
                activeEffect = null,
                malletSwingPos = null,
                isScreenShaking = false,
                reDealsRemaining = difficulty.reDeals,
                canUndo = shopManager.getUndoTokens() > 0,
                showRulesDialog = false,
                showModeSelectDialog = false,
                showDifficultyDialog = false,
                showHighScoresDialog = false,
                showCalendarDialog = false,
                showDailyMissionsDialog = false,
                showShopScreen = false,
                hintedCardId = null,
                dailyMissions = dailyMissionManager.getDailyMissions(),
                playerCoins = shopManager.getCoins(),
                unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount(),
                playerInventory = shopManager.getInventory(),
                wildCardsInventory = shopManager.getWildCards(),
                undoTokensInventory = shopManager.getUndoTokens(),
                peekTokensInventory = shopManager.getPeekTokens(),
                currentMusicTrack = MusicTrack.MENU,
                showAudioSettingsDialog = false,
                activeParticleBursts = emptyList(),
                bossState = bossRushManager.state
            )
        }

        musicManager.playMenuTheme()
        soundManager.playMolePop()

        if (mode == GameMode.ARCADE_RUSH) {
            startArcadeMolePopCycle()
        }
    }

    private fun recordSessionCompletion(isVictory: Boolean) {
        val s = _uiState.value
        val record = com.example.model.GameSessionRecord(
            score = s.score,
            difficulty = s.difficulty,
            maxStreak = s.maxStreak,
            molesWhacked = s.molesWhacked,
            isVictory = isVictory
        )
        highScoreManager.recordSession(record)
        _uiState.update { it.copy(highScores = highScoreManager.getRecords()) }
    }

    // Timer starts ONLY when the player makes their first move
    private fun startTimerIfNeeded() {
        if (_uiState.value.isTimerRunning || _uiState.value.isGameOver || _uiState.value.isVictory) return

        musicManager.playGameplayTheme()
        _uiState.update { it.copy(isTimerRunning = true, currentMusicTrack = MusicTrack.GAMEPLAY) }
        timerJob?.cancel()

        if (_uiState.value.gameMode == GameMode.BOSS_RUSH) {
            startBossAttackCycle()
        }
        timerJob = viewModelScope.launch {
            while (_uiState.value.timeRemaining > 0 && !_uiState.value.isGameOver && !_uiState.value.isVictory) {
                delay(1000)
                var timeExpired = false
                _uiState.update { current ->
                    val newTime = current.timeRemaining - 1
                    if (newTime <= 0) {
                        timeExpired = true
                        current.copy(timeRemaining = 0, isGameOver = true, isTimeUp = true)
                    } else {
                        current.copy(timeRemaining = newTime)
                    }
                }
                if (timeExpired) {
                    recordSessionCompletion(isVictory = false)
                    break
                }
            }
        }
    }

    private fun startBossAttackCycle() {
        bossAttackJob?.cancel()
        bossAttackJob = viewModelScope.launch {
            while (_uiState.value.gameMode == GameMode.BOSS_RUSH &&
                !_uiState.value.isGameOver &&
                !_uiState.value.isVictory &&
                !_uiState.value.bossState.isDefeated) {
                delay(1000)
                if (!_uiState.value.isTimerRunning) continue
                val (newBossState, effect) = bossRushManager.tickSecond()
                when (effect) {
                    BossTickEffect.ATTACK_TRIGGERED -> {
                        soundManager.playMismatch()
                        soundManager.playHeartLost()
                        hapticManager.vibrateHeartLost()
                        triggerScreenShake()
                        showEffect("💥 BOSS ATTACK! -1 HEART", 180f, 220f, isHeartLoss = true)
                        val state = _uiState.value
                        val newLives = (state.lives - 1).coerceAtLeast(0)
                        val isDead = newLives <= 0
                        _uiState.update {
                            it.copy(
                                lives = newLives,
                                streak = 0,
                                isGameOver = isDead,
                                isOutOfLives = isDead,
                                bossState = newBossState
                            )
                        }
                        if (isDead) {
                            recordSessionCompletion(isVictory = false)
                            break
                        }
                    }
                    BossTickEffect.STUN_EXPIRED -> {
                        showEffect("⚡ BOSS RECOVERED!", 180f, 220f)
                        _uiState.update { it.copy(bossState = newBossState) }
                    }
                    BossTickEffect.NONE -> {
                        _uiState.update { it.copy(bossState = newBossState) }
                    }
                }
            }
        }
    }

    // Dynamic mole popup/duck cycle for genuine Whack-a-Mole feel in arcade rush
    private fun startArcadeMolePopCycle() {
        molePopJob = viewModelScope.launch {
            while (!_uiState.value.isGameOver && !_uiState.value.isVictory) {
                delay(2200)
                _uiState.update { state ->
                    val currentTableau = state.tableau
                    val exposedIndices = currentTableau.indices.filter {
                        TriPeaksEngine.isCardExposed(it, currentTableau)
                    }
                    if (exposedIndices.isEmpty()) return@update state

                    val targetIdx = exposedIndices.random()
                    val updatedList = currentTableau.toMutableList()
                    val card = updatedList[targetIdx]
                    updatedList[targetIdx] = card.copy(isPoppedUp = !card.isPoppedUp)
                    state.copy(tableau = updatedList)
                }
            }
        }
    }

    private fun pushSnapshot() {
        val s = _uiState.value
        undoStack.add(
            SolitaireSnapshot(
                tableau = s.tableau,
                wasteCard = s.wasteCard,
                stock = s.stock,
                score = s.score,
                streak = s.streak,
                lives = s.lives,
                powerMeter = s.powerMeter,
                peekMeter = s.peekMeter
            )
        )
        if (undoStack.size > 20) undoStack.removeAt(0)
        _uiState.update { it.copy(canUndo = true) }
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val last = undoStack.removeAt(undoStack.lastIndex)
            soundManager.playCardDraw()
            hapticManager.vibrateStreak()
            _uiState.update { current ->
                current.copy(
                    tableau = last.tableau,
                    wasteCard = last.wasteCard,
                    stock = last.stock,
                    score = last.score,
                    streak = last.streak,
                    lives = last.lives,
                    powerMeter = last.powerMeter,
                    peekMeter = last.peekMeter,
                    isGameOver = false,
                    isOutOfLives = false,
                    isTimeUp = false,
                    canUndo = undoStack.isNotEmpty() || shopManager.getUndoTokens() > 0,
                    hintedCardId = null
                )
            }
        } else if (shopManager.consumeUndoToken()) {
            val state = _uiState.value
            val restoredLives = (state.lives + 1).coerceAtMost(state.maxLives)
            soundManager.playHeartGained()
            hapticManager.vibrateStreak()
            showEffect("↩ UNDO TOKEN USED! ❤️ +1 LIFE", 180f, 320f)
            _uiState.update { current ->
                current.copy(
                    lives = restoredLives,
                    isGameOver = false,
                    isOutOfLives = false,
                    undoTokensInventory = shopManager.getUndoTokens(),
                    canUndo = shopManager.getUndoTokens() > 0
                )
            }
        }
    }

    fun whackCard(cardId: Int, tapX: Float, tapY: Float) {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory) return

        val currentTableau = state.tableau
        val cardIndex = currentTableau.indexOfFirst { it.id == cardId }
        if (cardIndex == -1) return

        val card = currentTableau[cardIndex]
        if (card.isRemoved) return

        val isExposed = TriPeaksEngine.isCardExposed(cardIndex, currentTableau)
        if (!isExposed) return

        // Tactile card selection vibration
        hapticManager.vibrateCardSelect()

        // First move triggers the timer countdown!
        startTimerIfNeeded()

        // Trigger Mallet swing visual at tap location
        triggerMalletSwing(tapX, tapY)

        val isWildMallet = state.isGoldenMalletActive
        val matches = isWildMallet || card.canMatchWith(state.wasteCard)

        if (!matches) {
            // Push snapshot so Undo can restore the lost life if desired!
            pushSnapshot()

            // Mis-whack: Deflected iron helmet, deduct 1 life!
            soundManager.playMismatch()
            soundManager.playHeartLost()
            hapticManager.vibrateHeartLost()
            showEffect("BONK! -1 LIFE 💔", tapX, tapY, isHeartLoss = true)

            val newLives = (state.lives - 1).coerceAtLeast(0)
            val isDead = newLives <= 0

            _uiState.update {
                it.copy(
                    lives = newLives,
                    streak = 0,
                    isGameOver = isDead,
                    isOutOfLives = isDead
                )
            }
            if (isDead) {
                recordSessionCompletion(isVictory = false)
            }
            return
        }

        // Valid Match!
        pushSnapshot()

        soundManager.playWhack()
        hapticManager.vibrateWhack()

        val newStreak = state.streak + 1
        if (newStreak > 1) {
            hapticManager.vibrateStreak()
        }
        val streakMultiplier = newStreak.coerceAtMost(10)
        val rawBase = 100 * streakMultiplier
        val difficultyMultiplier = state.difficulty.scoreMultiplier
        var pointsEarned = (rawBase * difficultyMultiplier).toInt()

        soundManager.playStreak(newStreak)

        val updatedTableau = currentTableau.toMutableList()
        val cardsToClear = mutableListOf(cardIndex)

        var isBomb = false
        var isJoker = false
        var isGolden = false
        var effectText = "WHACK! +$pointsEarned"

        // Handle Special Cards
        when (card.specialType) {
            SpecialCardType.BOMB -> {
                isBomb = true
                soundManager.playExplosion()
                hapticManager.vibrateExplosion()
                triggerScreenShake()

                val blastIndices = TriPeaksEngine.getBombBlastRadiusIndices(cardIndex, currentTableau)
                cardsToClear.addAll(blastIndices)
                val bonus = ((300 + blastIndices.size * 200) * difficultyMultiplier).toInt()
                pointsEarned += bonus
                effectText = if (newStreak >= 2) "💥 BOOM! (${streakMultiplier}x) +$pointsEarned" else "💥 BOOM! BLAST! +$pointsEarned"
            }
            SpecialCardType.JOKER -> {
                isJoker = true
                soundManager.playJokerWild()
                val bonus = (300 * difficultyMultiplier).toInt()
                pointsEarned += bonus
                effectText = if (newStreak >= 2) "★ WILD JOKER! (${streakMultiplier}x) +$pointsEarned" else "★ WILD JOKER! +$pointsEarned"
            }
            SpecialCardType.GOLDEN_MOLE -> {
                isGolden = true
                soundManager.playGoldenBonus()
                val bonus = (500 * difficultyMultiplier).toInt()
                pointsEarned += bonus
                effectText = if (newStreak >= 2) "✦ GOLDEN! (${streakMultiplier}x) +$pointsEarned" else "✦ GOLDEN MOLE! +$pointsEarned"
            }
            SpecialCardType.NONE -> {
                if (newStreak >= 2) {
                    effectText = "🔥 ${streakMultiplier}x COMBO! +$pointsEarned"
                }
            }
        }

        showEffect(
            text = effectText,
            x = tapX,
            y = tapY,
            isBomb = isBomb,
            isJoker = isJoker,
            isGolden = isGolden,
            streakMultiplier = if (newStreak >= 2) streakMultiplier else 1
        )

        // Trigger tactile particle bursts for card whacks and bomb detonations
        val burstType = when {
            isBomb -> ParticleType.BOMB_EXPLOSION
            isJoker -> ParticleType.JOKER_MAGIC
            else -> ParticleType.CARD_SPARK
        }
        emitParticleBurst(tapX, tapY, burstType)

        // Remove cleared cards from tableau
        for (idx in cardsToClear) {
            val c = updatedTableau[idx]
            updatedTableau[idx] = c.copy(isRemoved = true, isPoppedUp = false)
        }

        // Expose new cards whose covering cards are now all removed
        var newlyExposedCount = 0
        for (i in updatedTableau.indices) {
            val c = updatedTableau[i]
            if (!c.isRemoved && !c.isFaceUp && TriPeaksEngine.isCardExposed(i, updatedTableau)) {
                updatedTableau[i] = c.copy(isFaceUp = true, isPoppedUp = true)
                newlyExposedCount++
            }
        }
        if (newlyExposedCount > 0) {
            soundManager.playMolePop()
        }

        val newWasteCard = card.copy(isFaceUp = true)

        // Power-ups charge meters
        val powerGain = if (isGolden) 100 else 25
        val newPowerMeter = if (isWildMallet) 0 else (state.powerMeter + powerGain).coerceIn(0, 100)
        val newPeekMeter = (state.peekMeter + 35).coerceIn(0, 100)

        // Peak Cleared checks
        val newlyClearedPeaks = state.clearedPeaks.toMutableSet()
        var peakBonus = 0
        var bonusLifeAdded = false

        for (p in 0..2) {
            if (!newlyClearedPeaks.contains(p) && TriPeaksEngine.isPeakCleared(p, updatedTableau)) {
                newlyClearedPeaks.add(p)
                peakBonus += (1000 * difficultyMultiplier).toInt()
                soundManager.playPeakCleared()
                hapticManager.vibratePeak()
                emitParticleBurst(tapX, tapY - 30f, ParticleType.PEAK_CONFETTI)
                bonusLifeAdded = true
            }
        }

        // Award +1 life when clearing a peak (up to difficulty max lives)
        val livesAfterPeak = if (bonusLifeAdded) {
            soundManager.playHeartGained()
            (state.lives + 1).coerceAtMost(state.maxLives)
        } else {
            state.lives
        }

        val totalScore = state.score + pointsEarned + peakBonus
        val newHighScore = maxOf(state.highScore, totalScore)
        updateHighScore(newHighScore)

        // Track Daily Missions
        val now = System.currentTimeMillis()
        recentWhackTimestamps.removeAll { now - it > 10_000L }
        repeat(cardsToClear.size) {
            recentWhackTimestamps.add(now)
        }
        val (_, speedCompleted) = dailyMissionManager.updateProgress(
            MissionType.SPEED_CLEAR_10S,
            recentWhackTimestamps.size,
            isAbsolute = true
        )
        handleNewCompletedMissions(speedCompleted)

        if (isJoker || isWildMallet) {
            sessionJokersUsed++
            val (_, jokerCompleted) = dailyMissionManager.updateProgress(
                MissionType.USE_JOKERS,
                sessionJokersUsed,
                isAbsolute = true
            )
            handleNewCompletedMissions(jokerCompleted)
        }

        if (isBomb) {
            val (_, bombCompleted) = dailyMissionManager.updateProgress(
                MissionType.DETONATE_BOMBS,
                1,
                isAbsolute = false
            )
            handleNewCompletedMissions(bombCompleted)
        }

        if (newStreak >= 5) {
            val (_, streakCompleted) = dailyMissionManager.updateProgress(
                MissionType.COMBO_STREAK,
                newStreak,
                isAbsolute = true
            )
            handleNewCompletedMissions(streakCompleted)
        }

        if (newlyClearedPeaks.size >= 3) {
            val (_, peaksCompleted) = dailyMissionManager.updateProgress(
                MissionType.CLEAR_ALL_PEAKS,
                newlyClearedPeaks.size,
                isAbsolute = true
            )
            handleNewCompletedMissions(peaksCompleted)
        }

        val (_, whacksCompleted) = dailyMissionManager.updateProgress(
            MissionType.DAILY_WHACKS,
            cardsToClear.size,
            isAbsolute = false
        )
        handleNewCompletedMissions(whacksCompleted)

        var finalBossState = state.bossState
        var bossVictory = false
        if (state.gameMode == GameMode.BOSS_RUSH) {
            val baseBossDamage = pointsEarned + if (isBomb) 800 else 0
            val (damagedBoss, isDefeated) = bossRushManager.damageBoss(baseBossDamage)
            finalBossState = damagedBoss

            if (newStreak >= 3 || isBomb) {
                finalBossState = bossRushManager.stunBoss(3)
                showEffect("⚡ BOSS STUNNED! 3s", tapX, tapY - 40f)
            }

            if (isDefeated) {
                soundManager.playPeakCleared()
                soundManager.playCoinReward()
                hapticManager.vibrateVictory()
                triggerScreenShake()
                emitParticleBurst(tapX, tapY - 50f, ParticleType.PEAK_CONFETTI)

                val (nextBossState, hasMoreBosses) = bossRushManager.advanceStage()
                finalBossState = nextBossState
                if (!hasMoreBosses) {
                    bossVictory = true
                    shopManager.addCoins(1000)
                    showEffect("👑 MOLE KING DETHRONED! +1,000 COINS!", 180f, 220f)
                } else {
                    showEffect("💀 BOSS DEFEATED! NEXT STAGE!", 180f, 220f)
                }
            }
        }

        var isVictory = if (state.gameMode == GameMode.BOSS_RUSH) {
            bossVictory
        } else {
            TriPeaksEngine.isVictory(updatedTableau)
        }

        // In Boss Rush, if the tableau is cleared before all 3 bosses are defeated, re-deal a fresh tableau so the battle continues!
        var nextTableau: List<GameCard> = updatedTableau
        var nextWaste = newWasteCard
        var nextStock = state.stock
        if (state.gameMode == GameMode.BOSS_RUSH && !isVictory && TriPeaksEngine.isVictory(updatedTableau)) {
            val freshDeal = TriPeaksEngine.dealNewGame(GameMode.BOSS_RUSH)
            nextTableau = freshDeal.tableau
            nextWaste = freshDeal.wasteCard
            nextStock = freshDeal.stock
            soundManager.playMolePop()
            showEffect("⚡ REINFORCEMENTS ARRIVED!", 180f, 300f)
        }

        if (isVictory) {
            soundManager.playVictory()
            hapticManager.vibrateVictory()
            musicManager.playVictoryTheme()

            if (state.gameMode == GameMode.DAILY_CHALLENGE) {
                dailyChallengeManager.recordCompletion()
            }
        }

        _uiState.update { current ->
            current.copy(
                currentMusicTrack = if (isVictory) MusicTrack.VICTORY else current.currentMusicTrack,
                tableau = nextTableau,
                wasteCard = nextWaste,
                wasteHistory = current.wasteHistory + newWasteCard,
                stock = nextStock,
                score = totalScore,
                highScore = newHighScore,
                streak = newStreak,
                maxStreak = maxOf(current.maxStreak, newStreak),
                molesWhacked = current.molesWhacked + cardsToClear.size,
                clearedPeaks = newlyClearedPeaks,
                lives = livesAfterPeak,
                powerMeter = newPowerMeter,
                peekMeter = if (bonusLifeAdded) 100 else newPeekMeter,
                isGoldenMalletActive = false,
                isVictory = isVictory,
                dailyStreak = dailyChallengeManager.getCurrentStreak(),
                isDailyCompletedToday = dailyChallengeManager.isTodayCompleted(),
                hintedCardId = null,
                dailyMissions = dailyMissionManager.getDailyMissions(),
                playerCoins = shopManager.getCoins(),
                unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount(),
                bossState = finalBossState
            )
        }
        if (isVictory) {
            recordSessionCompletion(isVictory = true)
        }
    }

    fun drawStock() {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory) return

        startTimerIfNeeded()

        if (state.stock.isNotEmpty()) {
            pushSnapshot()

            val drawnCard = state.stock.first().copy(isFaceUp = true)
            val remainingStock = state.stock.drop(1)

            soundManager.playCardDraw()

            _uiState.update { current ->
                current.copy(
                    stock = remainingStock,
                    wasteCard = drawnCard,
                    wasteHistory = current.wasteHistory + drawnCard,
                    streak = 0,
                    peekedCard = null, // Reset peek upon drawing
                    hintedCardId = null
                )
            }
        } else {
            // Stock is empty! Check re-deal
            if (state.reDealsRemaining > 0 && state.wasteHistory.size > 1) {
                pushSnapshot()
                val topWaste = state.wasteCard ?: state.wasteHistory.last()
                val recycleDeck = state.wasteHistory.dropLast(1).shuffled().map { it.copy(isFaceUp = false) }

                soundManager.playCardDraw()

                _uiState.update { current ->
                    current.copy(
                        stock = recycleDeck,
                        wasteCard = topWaste,
                        wasteHistory = listOf(topWaste),
                        reDealsRemaining = current.reDealsRemaining - 1,
                        streak = 0
                    )
                }
            } else {
                // Out of stock and no re-deals left
                checkGameOverCondition()
            }
        }
    }

    private fun checkGameOverCondition() {
        val state = _uiState.value
        val hasExposedMatch = state.tableau.indices.any {
            TriPeaksEngine.isCardExposed(it, state.tableau) &&
                    state.tableau[it].canMatchWith(state.wasteCard)
        }
        if (!hasExposedMatch && state.stock.isEmpty()) {
            // Deadlock with no valid moves and no stock deducts life
            val newLives = (state.lives - 1).coerceAtLeast(0)
            if (newLives <= 0) {
                _uiState.update { it.copy(lives = 0, isGameOver = true, isOutOfLives = true) }
                recordSessionCompletion(isVictory = false)
            } else {
                _uiState.update { it.copy(lives = newLives) }
            }
        }
    }

    fun activateGoldenMallet() {
        val state = _uiState.value
        if (state.isGoldenMalletActive) return

        if (state.powerMeter >= 100) {
            soundManager.playGoldenBonus()
            hapticManager.vibratePeak()
            _uiState.update { it.copy(isGoldenMalletActive = true) }
        } else if (shopManager.consumeWildCard()) {
            soundManager.playGoldenBonus()
            hapticManager.vibratePeak()
            showEffect("★ WILD CARD ACTIVATED!", 180f, 320f)
            _uiState.update {
                it.copy(
                    isGoldenMalletActive = true,
                    powerMeter = 100,
                    wildCardsInventory = shopManager.getWildCards(),
                    playerInventory = shopManager.getInventory()
                )
            }
        } else {
            soundManager.playMismatch()
            showEffect("CHARGE MALLET OR GET IN SHOP 🛒", 180f, 320f)
        }
    }

    fun peekNextStockCard() {
        val state = _uiState.value
        if (state.stock.isEmpty()) return

        if (state.peekMeter >= 100) {
            peekJob?.cancel()
            val nextCard = state.stock.first()
            soundManager.playPeek()
            hapticManager.vibrateStreak()
            _uiState.update { it.copy(peekedCard = nextCard, peekMeter = 0) }
            peekJob = viewModelScope.launch {
                delay(5000)
                _uiState.update { it.copy(peekedCard = null) }
            }
        } else if (shopManager.consumePeekToken()) {
            peekJob?.cancel()
            val nextCard = state.stock.first()
            soundManager.playPeek()
            hapticManager.vibrateStreak()
            showEffect("👁️ PEEK TOKEN USED!", 180f, 320f)
            _uiState.update {
                it.copy(
                    peekedCard = nextCard,
                    peekMeter = 100,
                    peekTokensInventory = shopManager.getPeekTokens(),
                    playerInventory = shopManager.getInventory()
                )
            }
            peekJob = viewModelScope.launch {
                delay(5000)
                _uiState.update { it.copy(peekedCard = null) }
            }
        } else {
            soundManager.playMismatch()
            showEffect("NEED PEEKS! VISIT SHOP 👁️", 180f, 320f)
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory) return

        startTimerIfNeeded()

        val validIndices = state.tableau.indices.filter {
            TriPeaksEngine.isCardExposed(it, state.tableau) &&
                    !state.tableau[it].isRemoved &&
                    (state.isGoldenMalletActive || state.tableau[it].canMatchWith(state.wasteCard))
        }

        if (validIndices.isNotEmpty()) {
            val bestIndex = validIndices.maxByOrNull {
                when (state.tableau[it].specialType) {
                    SpecialCardType.BOMB -> 30
                    SpecialCardType.GOLDEN_MOLE -> 25
                    SpecialCardType.JOKER -> 20
                    SpecialCardType.NONE -> 10 + state.tableau[it].row
                }
            } ?: validIndices.first()

            val chosenCard = state.tableau[bestIndex]
            val penalty = 50
            val newScore = (state.score - penalty).coerceAtLeast(0)

            soundManager.playHint()
            hapticManager.vibrateStreak()

            val pos = TriPeaksEngine.CARD_POSITIONS.getOrNull(bestIndex)
            val fx = (pos?.xPercent ?: 0.5f) * 360f
            val fy = (pos?.yPercent ?: 0.5f) * 600f

            showEffect("💡 HINT! -$penalty PTS", fx, fy)

            _uiState.update {
                it.copy(
                    hintedCardId = chosenCard.id,
                    score = newScore
                )
            }

            viewModelScope.launch {
                delay(5000)
                _uiState.update { current ->
                    if (current.hintedCardId == chosenCard.id) {
                        current.copy(hintedCardId = null)
                    } else current
                }
            }
        } else {
            soundManager.playMismatch()
            hapticManager.vibrateHeartLost()
            showEffect("NO MOVES! DRAW STOCK 🎴", 180f, 400f)
        }
    }

    private fun triggerMalletSwing(x: Float, y: Float) {
        _uiState.update { it.copy(malletSwingPos = Pair(x, y)) }
        viewModelScope.launch {
            delay(280)
            _uiState.update { it.copy(malletSwingPos = null) }
        }
    }

    private fun triggerScreenShake() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScreenShaking = true) }
            delay(320)
            _uiState.update { it.copy(isScreenShaking = false) }
        }
    }

    private fun showEffect(
        text: String,
        x: Float,
        y: Float,
        isBomb: Boolean = false,
        isJoker: Boolean = false,
        isGolden: Boolean = false,
        isHeartLoss: Boolean = false,
        streakMultiplier: Int = 1
    ) {
        val effect = WhackEffect(
            id = ++effectIdCounter,
            text = text,
            xOffset = x,
            yOffset = y,
            isBomb = isBomb,
            isJoker = isJoker,
            isGolden = isGolden,
            isHeartLoss = isHeartLoss,
            streakMultiplier = streakMultiplier
        )
        _uiState.update { it.copy(activeEffect = effect) }
        viewModelScope.launch {
            delay(1200)
            _uiState.update { current ->
                if (current.activeEffect?.id == effect.id) {
                    current.copy(activeEffect = null)
                } else current
            }
        }
    }

    private var particleBurstIdCounter = 0L

    fun emitParticleBurst(x: Float, y: Float, type: ParticleType) {
        val burst = ParticleFactory.createBurst(
            id = ++particleBurstIdCounter,
            x = x,
            y = y,
            type = type
        )
        _uiState.update { current ->
            val updated = (current.activeParticleBursts + burst).takeLast(6)
            current.copy(activeParticleBursts = updated)
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.isSoundEnabled
        soundManager.isSoundEnabled = next
        _uiState.update { it.copy(isSoundEnabled = next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.isHapticsEnabled
        hapticManager.isHapticsEnabled = next
        _uiState.update { it.copy(isHapticsEnabled = next) }
    }

    fun openRulesDialog() {
        _uiState.update { it.copy(showRulesDialog = true) }
    }

    fun closeRulesDialog() {
        _uiState.update { it.copy(showRulesDialog = false) }
    }

    fun openModeSelectDialog() {
        _uiState.update { it.copy(showModeSelectDialog = true) }
    }

    fun closeModeSelectDialog() {
        _uiState.update { it.copy(showModeSelectDialog = false) }
    }

    fun openDifficultyDialog() {
        _uiState.update { it.copy(showDifficultyDialog = true) }
    }

    fun closeDifficultyDialog() {
        _uiState.update { it.copy(showDifficultyDialog = false) }
    }

    fun selectMode(mode: GameMode) {
        startNewGame(mode, _uiState.value.difficulty)
    }

    fun selectDifficulty(difficulty: Difficulty) {
        startNewGame(_uiState.value.gameMode, difficulty)
    }

    fun openHighScoresDialog() {
        _uiState.update { it.copy(showHighScoresDialog = true, highScores = highScoreManager.getRecords()) }
    }

    fun closeHighScoresDialog() {
        _uiState.update { it.copy(showHighScoresDialog = false) }
    }

    fun clearHighScores() {
        highScoreManager.clearRecords()
        _uiState.update { it.copy(highScores = emptyList()) }
    }

    fun openCalendarDialog() {
        _uiState.update {
            it.copy(
                showCalendarDialog = true,
                dailyStreak = dailyChallengeManager.getCurrentStreak(),
                isDailyCompletedToday = dailyChallengeManager.isTodayCompleted()
            )
        }
    }

    fun closeCalendarDialog() {
        _uiState.update { it.copy(showCalendarDialog = false) }
    }

    fun startDailyChallenge() {
        _uiState.update { it.copy(showCalendarDialog = false) }
        startNewGame(GameMode.DAILY_CHALLENGE, _uiState.value.difficulty)
    }

    private fun handleNewCompletedMissions(completedList: List<DailyMission>) {
        if (completedList.isNotEmpty()) {
            for (m in completedList) {
                soundManager.playMissionCompleted()
                hapticManager.vibratePeak()
                showEffect("🎯 MISSION: ${m.title}!", 180f, 260f)
            }
            refreshMissionsState()
        }
    }

    fun refreshMissionsState() {
        _uiState.update {
            it.copy(
                dailyMissions = dailyMissionManager.getDailyMissions(),
                playerCoins = dailyMissionManager.getCoins(),
                unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount()
            )
        }
    }

    fun claimMissionReward(missionId: String) {
        val claimed = dailyMissionManager.claimMission(missionId) ?: return
        when (claimed.rewardType) {
            MissionRewardType.COINS -> {
                soundManager.playCoinReward()
                hapticManager.vibrateStreak()
                showEffect("🪙 +${claimed.rewardAmount} COINS!", 180f, 300f)
            }
            MissionRewardType.WILD_MALLET_CHARGE -> {
                soundManager.playGoldenBonus()
                hapticManager.vibratePeak()
                _uiState.update { it.copy(powerMeter = 100) }
                shopManager.addWildCards(1)
                showEffect("★ +1 WILD CARD & 100% MALLET!", 180f, 300f)
            }
            MissionRewardType.EXTRA_LIFE -> {
                soundManager.playHeartGained()
                hapticManager.vibrateStreak()
                _uiState.update { it.copy(lives = (it.lives + 1).coerceAtMost(it.maxLives)) }
                showEffect("❤️ +1 EXTRA HEART!", 180f, 300f)
            }
            MissionRewardType.PEEK_CHARGE -> {
                soundManager.playPeek()
                hapticManager.vibrateStreak()
                _uiState.update { it.copy(peekMeter = 100) }
                shopManager.addPeekTokens(1)
                showEffect("👁️ +1 PEEK & RADAR READY!", 180f, 300f)
            }
            MissionRewardType.FREE_RE_DEAL -> {
                soundManager.playCardDraw()
                hapticManager.vibrateStreak()
                _uiState.update { it.copy(reDealsRemaining = it.reDealsRemaining + 1) }
                shopManager.addUndoTokens(1)
                showEffect("🔄 +1 STOCK RE-DEAL & UNDO!", 180f, 300f)
            }
        }
        refreshMissionsState()
        refreshShopAndInventory()
    }

    fun purchasePowerUp(shopItem: PowerUpShopItem) {
        if (dailyMissionManager.spendCoins(shopItem.costCoins)) {
            when (shopItem.rewardType) {
                MissionRewardType.WILD_MALLET_CHARGE -> {
                    soundManager.playGoldenBonus()
                    hapticManager.vibratePeak()
                    _uiState.update { it.copy(powerMeter = 100) }
                    showEffect("★ WILD MALLET BOUGHT!", 180f, 300f)
                }
                MissionRewardType.EXTRA_LIFE -> {
                    soundManager.playHeartGained()
                    hapticManager.vibrateStreak()
                    _uiState.update { it.copy(lives = (it.lives + 1).coerceAtMost(it.maxLives)) }
                    showEffect("❤️ HEART RESTORED!", 180f, 300f)
                }
                MissionRewardType.PEEK_CHARGE -> {
                    soundManager.playPeek()
                    hapticManager.vibrateStreak()
                    _uiState.update { it.copy(peekMeter = 100) }
                    showEffect("👁️ PEEK UNLOCKED!", 180f, 300f)
                }
                MissionRewardType.FREE_RE_DEAL -> {
                    soundManager.playCardDraw()
                    hapticManager.vibrateStreak()
                    _uiState.update { it.copy(reDealsRemaining = it.reDealsRemaining + 1) }
                    showEffect("🔄 +1 RE-DEAL BOUGHT!", 180f, 300f)
                }
                MissionRewardType.COINS -> Unit
            }
            refreshMissionsState()
        } else {
            soundManager.playMismatch()
            showEffect("NEED MORE COINS! 🪙", 180f, 300f)
        }
    }

    fun openDailyMissionsDialog() {
        refreshMissionsState()
        _uiState.update { it.copy(showDailyMissionsDialog = true) }
    }

    fun closeDailyMissionsDialog() {
        _uiState.update { it.copy(showDailyMissionsDialog = false) }
    }

    fun openShopScreen() {
        refreshShopAndInventory()
        _uiState.update { it.copy(showShopScreen = true) }
    }

    fun closeShopScreen() {
        _uiState.update { it.copy(showShopScreen = false) }
    }

    fun purchasePowerUpBundle(bundle: PowerUpBundle) {
        if (shopManager.purchaseBundle(bundle)) {
            soundManager.playGoldenBonus()
            hapticManager.vibrateVictory()
            if (bundle.extraLivesCount > 0) {
                val state = _uiState.value
                _uiState.update { it.copy(lives = (state.lives + bundle.extraLivesCount).coerceAtMost(state.maxLives)) }
            }
            showEffect("🛒 BUNDLE BOUGHT: ${bundle.title}!", 180f, 300f)
            refreshShopAndInventory()
        } else {
            soundManager.playMismatch()
            showEffect("NEED MORE COINS! 🪙", 180f, 300f)
        }
    }

    fun purchaseShopSingleItem(item: PowerUpShopItem) {
        if (shopManager.purchaseSingleItem(item)) {
            soundManager.playCoinReward()
            hapticManager.vibrateStreak()
            if (item.rewardType == MissionRewardType.EXTRA_LIFE) {
                val state = _uiState.value
                _uiState.update { it.copy(lives = (state.lives + 1).coerceAtMost(state.maxLives)) }
                showEffect("❤️ HEART RESTORED!", 180f, 300f)
            } else {
                showEffect("✨ BOUGHT: ${item.title}!", 180f, 300f)
            }
            refreshShopAndInventory()
        } else {
            soundManager.playMismatch()
            showEffect("NEED MORE COINS! 🪙", 180f, 300f)
        }
    }

    fun refreshShopAndInventory() {
        val inv = shopManager.getInventory()
        _uiState.update {
            it.copy(
                playerInventory = inv,
                playerCoins = inv.coins,
                wildCardsInventory = inv.wildCards,
                undoTokensInventory = inv.undoTokens,
                peekTokensInventory = inv.peekTokens,
                canUndo = undoStack.isNotEmpty() || inv.undoTokens > 0
            )
        }
    }

    fun setMusicVolume(volume: Float) {
        musicManager.setMusicVolume(volume)
        _uiState.update { it.copy(musicVolume = musicManager.musicVolume) }
    }

    fun toggleMusic() {
        val enabled = musicManager.toggleMusic()
        _uiState.update { it.copy(isMusicEnabled = enabled) }
    }

    fun setMusicTrack(track: MusicTrack) {
        musicManager.playTrack(track)
        _uiState.update { it.copy(currentMusicTrack = track) }
    }

    fun openAudioSettingsDialog() {
        _uiState.update { it.copy(showAudioSettingsDialog = true) }
    }

    fun closeAudioSettingsDialog() {
        _uiState.update { it.copy(showAudioSettingsDialog = false) }
    }

    override fun onCleared() {
        super.onCleared()
        bossAttackJob?.cancel()
        timerJob?.cancel()
        molePopJob?.cancel()
        peekJob?.cancel()
        soundManager.release()
        musicManager.release()
    }
}

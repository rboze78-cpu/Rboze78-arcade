package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticIntensity
import com.example.audio.HapticManager
import com.example.audio.MusicManager
import com.example.audio.MusicTrack
import com.example.audio.SoundManager
import com.example.data.AchievementManager
import com.example.data.BossRushManager
import com.example.data.BossTickEffect
import com.example.data.DailyChallengeManager
import com.example.data.DailyLoginStreakManager
import com.example.data.DailyMissionLogManager
import com.example.data.DailyMissionManager
import com.example.data.GuestSessionManager
import com.example.data.HighScoreManager
import com.example.data.LuckySpinManager
import com.example.data.MoleBestiaryManager
import com.example.data.PersonalBestManager
import com.example.data.ShopManager
import com.example.data.TrophyMilestone
import com.example.model.AchievementBadge
import com.example.model.CareerLevelInfo
import com.example.model.CareerLevelUpEvent
import com.example.model.CareerStatsSnapshot
import com.example.model.ChallengeDeepLinkHelper
import com.example.model.ComboMilestoneEvent
import com.example.model.DailyMissionLogEntry
import com.example.model.DailyMissionLogTaskType
import com.example.model.DailyStreakBonusStatus
import com.example.model.FriendChallengeTab
import com.example.model.LuckySpinResult
import com.example.model.LuckySpinStatus
import com.example.model.MoleBestiaryEntry
import com.example.model.GameSessionReport
import com.example.model.GameSessionTracker
import com.example.model.PersonalBestSnapshot
import com.example.model.SessionReportCalculator
import com.example.model.VictoryRecapCalculator
import com.example.model.VictoryRecapData
import com.example.data.db.GameResultEntity
import com.example.data.db.GameResultRepository
import com.example.data.db.WhackAPeakDatabase
import com.example.data.firebase.WhackAPeakRepository
import com.example.logic.ObstacleCardManager
import com.example.logic.ObstacleWhackOutcome
import com.example.logic.TutorialEngine
import com.example.logic.TriPeaksEngine
import com.example.model.ActiveObstacleCard
import com.example.model.ObstacleCardConfig
import com.example.model.ObstacleType
import com.example.model.BossAttackState
import com.example.model.BossStage
import com.example.model.BossState
import com.example.model.BuiltInArtwork
import com.example.model.MoleKingAttackType
import com.example.model.MoleKingSpritePhase
import com.example.model.DailyMission
import com.example.model.firebase.CloudLeaderboardEntry
import com.example.model.firebase.FriendChallenge
import com.example.model.firebase.FriendChallengeAttempt
import com.example.model.firebase.UserProfile
import com.example.model.Difficulty
import com.example.model.GameCard
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.model.GameMode
import com.example.model.KenBurnsPreset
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
import com.example.model.TimeOfDayTheme
import com.example.model.TutorialHighlightTarget
import com.example.model.TutorialStep
import com.example.model.TutorialUiState
import com.example.model.VideoAspectRatio
import com.example.model.VideoSlide
import com.example.model.VideoSlideSource
import com.example.model.VideoStudioState
import com.example.model.WeatherCycleMode
import com.example.model.WhackEffect
import com.example.model.defaultStarterSlides
import com.example.video.Mp4VideoExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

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
    val showModeSelectDialog: Boolean = true,
    val isInitialModeSelectOpen: Boolean = true,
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
    val soundVolume: Float = 1.0f,
    val hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    val currentMusicTrack: MusicTrack = MusicTrack.MENU,
    val showAudioSettingsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val activeParticleBursts: List<ParticleBurst> = emptyList(),
    val bossState: BossState = BossState(),
    val userProfile: UserProfile? = null,
    val cloudLeaderboard: List<CloudLeaderboardEntry> = emptyList(),
    val selectedLeaderboardMode: String? = null, // null = All, "CLASSIC", "BOSS_RUSH"
    val isCloudSynced: Boolean = false,
    val showCloudLeaderboardDialog: Boolean = false,
    val showPlayerProfileDialog: Boolean = false,
    val selectedAvatar: String = "👑",
    val totalDailyCompleted: Int = 0,
    val bestDailyStreak: Int = 0,
    val totalBossesDefeated: Int = 0,
    val trophyMilestones: List<TrophyMilestone> = emptyList(),
    val isBossIntroTransitionActive: Boolean = false,
    val bossIntroStage: BossStage = BossStage.KING_DIGSBY,
    val dailyLoginRewardStatus: com.example.model.DailyLoginRewardStatus = com.example.model.DailyLoginRewardStatus(),
    val equippedCardDeck: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL,
    val unlockedCardDecks: Set<String> = setOf(com.example.model.CardDeckTheme.WOODLAND_NATURAL.id),
    val equippedMoleSkin: com.example.model.MoleSkin = com.example.model.MoleSkin.CLASSIC,
    val unlockedMoleSkins: Set<String> = setOf(com.example.model.MoleSkin.CLASSIC.id),
    val sqlGameResults: List<GameResultEntity> = emptyList(),
    val sqlTotalVictories: Int = 0,
    val purchaseCelebration: com.example.model.PurchaseResult.Success? = null,
    val isPlayStoreBillingAvailable: Boolean = false,
    val showRewardedAdDialog: Boolean = false,
    val activeAdPlacement: com.example.data.AdPlacement? = null,
    val showDeveloperPayoutGuide: Boolean = false,
    val canWatchCoinsAd: Boolean = true,
    val showGeminiChatDialog: Boolean = false,
    val chatMessages: List<com.example.ai.ChatMessage> = listOf(
        com.example.ai.ChatMessage(
            sender = com.example.ai.ChatSender.DIGSBY_AI,
            text = "Greetings, apprentice miner! 🧙‍♂️🐾 I am Digsby's Royal Mole Sage, powered by Gemini. Ask me about TriPeaks Solitaire strategies, beating King Digsby in Boss Rush, building huge combos, or arcade power-ups!"
        )
    ),
    val isChatStreaming: Boolean = false,
    val chatErrorMessage: String? = null,
    val is3DGraphicsEnabled: Boolean = true,
    val weatherCycleMode: WeatherCycleMode = WeatherCycleMode.AUTO_CYCLE,
    val currentWeatherTheme: TimeOfDayTheme = TimeOfDayTheme.MORNING,
    val isStartupReady: Boolean = true,
    val videoStudioState: VideoStudioState = VideoStudioState(),
    val hasCompletedTutorial: Boolean = false,
    val hasClaimedTutorialReward: Boolean = false,
    val tutorialState: TutorialUiState = TutorialUiState(),
    val achievements: List<AchievementBadge> = emptyList(),
    val careerStats: CareerStatsSnapshot = CareerStatsSnapshot(),
    val unclaimedAchievementsCount: Int = 0,
    val profileInitialTab: com.example.model.ProfileTab = com.example.model.ProfileTab.OVERVIEW,
    val activeAchievementNotification: AchievementBadge? = null,
    val activeSessionReport: GameSessionReport? = null,
    val showSessionReportScreen: Boolean = false,
    val activeVictoryRecap: VictoryRecapData? = null,
    val isVictoryCelebrationActive: Boolean = false,
    val showVictoryRecapScreen: Boolean = false,
    val careerLevelInfo: CareerLevelInfo = CareerLevelInfo(),
    val activeLevelUpNotification: CareerLevelUpEvent? = null,
    val activeCelebrationBursts: List<ParticleBurst> = emptyList(),
    val comboMilestoneEvent: ComboMilestoneEvent? = null,
    val isGuestMode: Boolean = false,
    val dailyStreakBonusStatus: DailyStreakBonusStatus = DailyStreakBonusStatus(),
    val bestiaryEntries: List<MoleBestiaryEntry> = emptyList(),
    val discoveredMolesCount: Int = 0,
    val dailyMissionLog: List<DailyMissionLogEntry> = emptyList(),
    val dailyMissionLogDate: String = "",
    val unclaimedMissionLogCount: Int = 0,
    val showFriendChallengeDialog: Boolean = false,
    val friendChallengeInitialTab: FriendChallengeTab = FriendChallengeTab.CREATE_SHARE,
    val activeFriendChallenge: FriendChallenge? = null,
    val viewedFriendChallenge: FriendChallenge? = null,
    val viewedChallengeAttempts: List<FriendChallengeAttempt> = emptyList(),
    val myCreatedChallenges: List<FriendChallenge> = emptyList(),
    val isChallengeLoading: Boolean = false,
    val challengeErrorMessage: String? = null,
    val challengeInputCode: String = "",
    val lastDailyChallengeBestScore: Int = 0,
    val lastFriendAttemptSubmitted: FriendChallengeAttempt? = null,
    val luckySpinStatus: LuckySpinStatus = LuckySpinStatus(),
    val showLuckySpinDialog: Boolean = false,
    val luckySpinResult: LuckySpinResult? = null,
    val isSpinningWheel: Boolean = false,
    val activeObstacles: List<ActiveObstacleCard> = emptyList(),
    val obstaclesClearedCount: Int = 0
)

class GameViewModel(
    context: Context,
    providedSoundManager: SoundManager? = null,
    providedHapticManager: HapticManager? = null,
    providedMusicManager: MusicManager? = null,
    providedRepository: WhackAPeakRepository? = null,
    deferWarmUp: Boolean = false
) : ViewModel() {

    private val appContext = context.applicationContext ?: context
    private val hasProvidedRepository = providedRepository != null
    val soundManager: SoundManager by lazy { providedSoundManager ?: SoundManager(appContext) }
    val hapticManager: HapticManager by lazy { providedHapticManager ?: HapticManager(appContext) }
    val musicManager: MusicManager by lazy { providedMusicManager ?: MusicManager(appContext) }
    val whackAPeakRepository: WhackAPeakRepository by lazy { providedRepository ?: WhackAPeakRepository(appContext) }

    val highScoreManager by lazy { HighScoreManager(appContext) }
    val personalBestManager by lazy { PersonalBestManager(appContext) }
    val dailyChallengeManager by lazy { DailyChallengeManager(appContext) }
    val dailyMissionManager by lazy { DailyMissionManager(appContext) }
    val shopManager by lazy { ShopManager(appContext) }
    val achievementManager by lazy { AchievementManager(appContext) }
    val dailyLoginRewardManager by lazy { com.example.data.DailyLoginRewardManager(appContext) }
    val dailyLoginStreakManager by lazy { DailyLoginStreakManager(appContext) }
    val moleBestiaryManager by lazy { MoleBestiaryManager(appContext) }
    val dailyMissionLogManager by lazy { DailyMissionLogManager(appContext) }
    val luckySpinManager by lazy { LuckySpinManager(appContext) }
    val bossRushManager = BossRushManager()
    val whackDatabase by lazy { WhackAPeakDatabase.getInstance(appContext) }
    val gameResultRepository by lazy { GameResultRepository(whackDatabase.gameResultDao()) }
    val rewardedAdManager by lazy { com.example.data.RewardedAdManager(appContext) }
    val geminiChatManager by lazy { com.example.ai.GeminiChatManager() }
    val billingManager by lazy {
        com.example.billing.BillingManager(appContext) { success ->
            onMicrotransactionSuccess(success)
        }
    }
    private val prefs by lazy { appContext.getSharedPreferences("whack_a_peak_prefs", Context.MODE_PRIVATE) }
    @Volatile private var persistedHighScore = 0
    @Volatile private var persistedBossesDefeated = 0
    private val KEY_BOSSES_DEFEATED = "total_bosses_defeated"
    private val KEY_LAST_SYNCED_UID = "last_synced_user_id"
    private val KEY_SELECTED_AVATAR = "selected_player_avatar"
    @Volatile private var currentAvatar = "👑"
    private val KEY_SOUND_VOLUME = "sound_volume"
    private val KEY_HAPTIC_INTENSITY = "haptic_intensity"
    private val KEY_3D_GRAPHICS_ENABLED = "is_3d_graphics_enabled"
    private val KEY_WEATHER_CYCLE_MODE = "weather_cycle_mode"
    private val KEY_WEATHER_THEME = "selected_weather_theme"
    private val KEY_TUTORIAL_COMPLETED = "guided_tutorial_completed"
    private val KEY_TUTORIAL_REWARD_CLAIMED = "guided_tutorial_reward_claimed"
    @Volatile private var hasAutoTriggeredTutorial = false

    private var weatherCycleJob: Job? = null

    private val _uiState = MutableStateFlow(
        GameUiState(
            isStartupReady = !deferWarmUp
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
    private var leaderboardJob: Job? = null
    private var userProfileJob: Job? = null
    private var myChallengesJob: Job? = null
    private var viewedChallengeAttemptsJob: Job? = null
    private var videoExportJob: Job? = null
    private var achievementBannerJob: Job? = null
    private var levelUpBannerJob: Job? = null
    private var comboMilestoneJob: Job? = null
    private var victoryCelebrationJob: Job? = null
    private var obstacleLoopJob: Job? = null
    private var obstacleIdCounter = 0L
    private var nextObstacleSpawnCountdownMs = 0L
    private var comboMilestoneCounter = 0L
    private var activeSeededDailyDate: String? = null
    private var sessionTracker = GameSessionTracker()
    private var roundStartPersonalBest: PersonalBestSnapshot = PersonalBestSnapshot()
    private var initialBoardDeal: TriPeaksEngine.DealResult? = null
    private val pendingAchievementNotifications = ArrayDeque<AchievementBadge>()
    private val cloudSyncMutex = kotlinx.coroutines.sync.Mutex()
    private val pendingCloudWrites = java.util.concurrent.atomic.AtomicInteger(0)
    private var effectIdCounter = 0L

    init {
        if (deferWarmUp) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                hydrateStartupState()
            }
        } else {
            hydrateStartupState()
        }
    }

    private fun hydrateStartupState() {
        val hasAuthenticatedUid = getAuthenticatedUidSafe() != null
        val isGuest = !hasAuthenticatedUid && GuestSessionManager.isGuestSession(appContext)
        if (isGuest && GuestSessionManager.consumePendingAccountReset(appContext)) {
            resetLocalProgressionForAccountSwitch()
            prefs.edit().remove(KEY_LAST_SYNCED_UID).apply()
        }
        persistedHighScore = prefs.getInt("high_score", 0)
        persistedBossesDefeated = prefs.getInt(KEY_BOSSES_DEFEATED, 0)
        currentAvatar = prefs.getString(KEY_SELECTED_AVATAR, "👑") ?: "👑"
        val initialSoundVolume = prefs.getFloat(KEY_SOUND_VOLUME, 1.0f)
        val initial3DGraphicsEnabled = prefs.getBoolean(KEY_3D_GRAPHICS_ENABLED, true)
        val tutorialCompleted = prefs.getBoolean(KEY_TUTORIAL_COMPLETED, false)
        val tutorialRewardClaimed = prefs.getBoolean(KEY_TUTORIAL_REWARD_CLAIMED, false)
        val initialWeatherCycleMode = try {
            WeatherCycleMode.valueOf(
                prefs.getString(KEY_WEATHER_CYCLE_MODE, WeatherCycleMode.AUTO_CYCLE.name)
                    ?: WeatherCycleMode.AUTO_CYCLE.name
            )
        } catch (_: Exception) {
            WeatherCycleMode.AUTO_CYCLE
        }
        val initialWeatherTheme = try {
            TimeOfDayTheme.valueOf(
                prefs.getString(KEY_WEATHER_THEME, TimeOfDayTheme.MORNING.name)
                    ?: TimeOfDayTheme.MORNING.name
            )
        } catch (_: Exception) {
            TimeOfDayTheme.MORNING
        }
        val initialHapticIntensity = try {
            HapticIntensity.valueOf(
                prefs.getString(KEY_HAPTIC_INTENSITY, HapticIntensity.MEDIUM.name)
                    ?: HapticIntensity.MEDIUM.name
            )
        } catch (_: Exception) {
            HapticIntensity.MEDIUM
        }

        soundManager.soundVolume = initialSoundVolume
        hapticManager.hapticIntensity = initialHapticIntensity

        val undoTokens = shopManager.getUndoTokens()
        val playerCoins = shopManager.getCoins()
        val initialDailyCompleted = dailyChallengeManager.getTotalCompleted()
        val initialStreakBonusStatus = dailyLoginStreakManager.recordLoginIfNeeded()
        val initialBestiaryEntries = moleBestiaryManager.getEntries()
        val initialDiscoveredMoles = moleBestiaryManager.getDiscoveredCount()
        val initialMissionLogDate = dailyMissionLogManager.getTodayDateStr()
        val initialMissionLog = dailyMissionLogManager.getDailyMissionLog(initialMissionLogDate)
        val initialDailyBestScore = dailyChallengeManager.getDailyBestScore()
        val initialLuckySpinStatus = luckySpinManager.getStatus()
        val initialAchievements = achievementManager.getAchievements(
            highScore = persistedHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = initialDailyCompleted
        )
        val initialCareerStats = achievementManager.getCareerStats(
            highScore = persistedHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = initialDailyCompleted
        )
        roundStartPersonalBest = captureRoundStartPersonalBest()

        _uiState.update { current ->
            current.copy(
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
                playerCoins = playerCoins,
                unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount(),
                playerInventory = shopManager.getInventory(),
                wildCardsInventory = shopManager.getWildCards(),
                undoTokensInventory = undoTokens,
                peekTokensInventory = shopManager.getPeekTokens(),
                canUndo = undoTokens > 0,
                isMusicEnabled = musicManager.isMusicEnabled,
                musicVolume = musicManager.musicVolume,
                isSoundEnabled = soundManager.isSoundEnabled,
                soundVolume = initialSoundVolume,
                isHapticsEnabled = hapticManager.isHapticsEnabled,
                hapticIntensity = initialHapticIntensity,
                currentMusicTrack = musicManager.currentTrack,
                bossState = bossRushManager.state,
                selectedAvatar = currentAvatar,
                totalDailyCompleted = initialDailyCompleted,
                bestDailyStreak = dailyChallengeManager.getBestStreak(),
                totalBossesDefeated = persistedBossesDefeated,
                trophyMilestones = dailyChallengeManager.getAllProfileMilestones(
                    coins = playerCoins,
                    bossesDefeated = persistedBossesDefeated
                ),
                dailyLoginRewardStatus = dailyLoginRewardManager.getRewardStatus(),
                equippedCardDeck = shopManager.getEquippedDeck(),
                unlockedCardDecks = shopManager.getUnlockedDecks(),
                equippedMoleSkin = shopManager.getEquippedMoleSkin(),
                unlockedMoleSkins = shopManager.getUnlockedMoleSkins(),
                canWatchCoinsAd = rewardedAdManager.canWatchAd(com.example.data.AdPlacement.FREE_COINS_REFILL),
                is3DGraphicsEnabled = initial3DGraphicsEnabled,
                weatherCycleMode = initialWeatherCycleMode,
                currentWeatherTheme = initialWeatherTheme,
                hasCompletedTutorial = tutorialCompleted,
                hasClaimedTutorialReward = tutorialRewardClaimed,
                achievements = initialAchievements,
                careerStats = initialCareerStats,
                careerLevelInfo = achievementManager.getCareerLevelInfo(
                    highScore = persistedHighScore,
                    bossesDefeated = persistedBossesDefeated,
                    dailyCompletedCount = initialDailyCompleted
                ),
                unclaimedAchievementsCount = initialAchievements.count { it.isReadyToClaim },
                isGuestMode = isGuest,
                dailyStreakBonusStatus = initialStreakBonusStatus,
                bestiaryEntries = initialBestiaryEntries,
                discoveredMolesCount = initialDiscoveredMoles,
                dailyMissionLog = initialMissionLog,
                dailyMissionLogDate = initialMissionLogDate,
                unclaimedMissionLogCount = initialMissionLog.count { it.isReadyToClaim },
                lastDailyChallengeBestScore = initialDailyBestScore,
                luckySpinStatus = initialLuckySpinStatus
            )
        }

        startNewGameInternal(GameMode.CLASSIC, Difficulty.MEDIUM, recordBestiaryEncounters = false)
        // Mark startup ready and keep initial mode select dialog open upon initial startup
        _uiState.update {
            it.copy(
                showModeSelectDialog = true,
                isInitialModeSelectOpen = true,
                isStartupReady = true
            )
        }

        // Observe Room SQLite game results & cloud sync off the Main Thread
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            gameResultRepository.allResults.collect { results ->
                _uiState.update { it.copy(sqlGameResults = results) }
            }
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            gameResultRepository.totalVictoriesCount.collect { wins ->
                _uiState.update { it.copy(sqlTotalVictories = wins) }
            }
        }
        observeCloudData()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            billingManager.isPlayStoreConnected.collect { connected ->
                _uiState.update { it.copy(isPlayStoreBillingAvailable = connected) }
            }
        }
        if (initialWeatherCycleMode == WeatherCycleMode.AUTO_CYCLE) {
            startWeatherAutoCycle()
        }
    }

    private fun getAuthenticatedUidSafe(): String? {
        return if (hasProvidedRepository) {
            whackAPeakRepository.currentUserIdOrNull()
        } else {
            try {
                com.google.firebase.Firebase.auth.currentUser?.uid
            } catch (_: Throwable) {
                whackAPeakRepository.currentUserIdOrNull()
            }
        }
    }

    private fun getAuthenticatedDisplayNameSafe(): String {
        val name = if (hasProvidedRepository) {
            whackAPeakRepository.currentUserDisplayName()
        } else {
            try {
                com.google.firebase.Firebase.auth.currentUser?.displayName
            } catch (_: Throwable) {
                whackAPeakRepository.currentUserDisplayName()
            }
        }
        return name?.trim()?.ifBlank { "Whack Master" } ?: "Whack Master"
    }

    private fun resetLocalProgressionForAccountSwitch() {
        shopManager.resetToDefaults()
        dailyChallengeManager.resetToDefaults()
        achievementManager.resetToDefaults()
        dailyLoginStreakManager.resetToDefaults()
        val freshStreakStatus = dailyLoginStreakManager.recordLoginIfNeeded()
        moleBestiaryManager.resetToDefaults()
        dailyMissionLogManager.resetToDefaults()
        luckySpinManager.resetToDefaults()
        val freshMissionLogDate = dailyMissionLogManager.getTodayDateStr()
        val freshMissionLog = dailyMissionLogManager.getDailyMissionLog(freshMissionLogDate)
        val freshLuckySpinStatus = luckySpinManager.getStatus()
        myChallengesJob?.cancel()
        viewedChallengeAttemptsJob?.cancel()
        achievementBannerJob?.cancel()
        pendingAchievementNotifications.clear()
        persistedHighScore = 0
        persistedBossesDefeated = 0
        currentAvatar = "👑"
        prefs.edit()
            .putInt("high_score", 0)
            .putInt(KEY_BOSSES_DEFEATED, 0)
            .putString(KEY_SELECTED_AVATAR, "👑")
            .apply()
        val inv = shopManager.getInventory()
        val resetAchievements = achievementManager.getAchievements()
        val resetCareerStats = achievementManager.getCareerStats()
        _uiState.update { current ->
            current.copy(
                playerInventory = inv,
                playerCoins = inv.coins,
                wildCardsInventory = inv.wildCards,
                undoTokensInventory = inv.undoTokens,
                peekTokensInventory = inv.peekTokens,
                canUndo = undoStack.isNotEmpty() || inv.undoTokens > 0,
                highScore = 0,
                totalBossesDefeated = 0,
                selectedAvatar = "👑",
                equippedCardDeck = shopManager.getEquippedDeck(),
                unlockedCardDecks = shopManager.getUnlockedDecks(),
                equippedMoleSkin = shopManager.getEquippedMoleSkin(),
                unlockedMoleSkins = shopManager.getUnlockedMoleSkins(),
                totalDailyCompleted = 0,
                dailyStreak = 0,
                bestDailyStreak = 0,
                isDailyCompletedToday = false,
                trophyMilestones = dailyChallengeManager.getAllProfileMilestones(coins = inv.coins, bossesDefeated = 0),
                achievements = resetAchievements,
                careerStats = resetCareerStats,
                unclaimedAchievementsCount = resetAchievements.count { it.isReadyToClaim },
                activeAchievementNotification = null,
                isCloudSynced = false,
                dailyStreakBonusStatus = freshStreakStatus,
                bestiaryEntries = moleBestiaryManager.getEntries(),
                discoveredMolesCount = moleBestiaryManager.getDiscoveredCount(),
                dailyMissionLog = freshMissionLog,
                dailyMissionLogDate = freshMissionLogDate,
                unclaimedMissionLogCount = freshMissionLog.count { it.isReadyToClaim },
                activeFriendChallenge = null,
                viewedFriendChallenge = null,
                viewedChallengeAttempts = emptyList(),
                myCreatedChallenges = emptyList(),
                lastDailyChallengeBestScore = 0,
                lastFriendAttemptSubmitted = null,
                luckySpinStatus = freshLuckySpinStatus,
                luckySpinResult = null,
                isSpinningWheel = false
            )
        }
    }

    /**
     * Applies an incoming Firestore UserProfile snapshot to local storage and UI state.
     * Policy:
     * - Union unlocks (mole skins, card decks, completed daily dates, trophies)
     * - Max cumulative stats (highScore, bossesDefeated, bestDailyStreak)
     * - Latest cloud snapshot for coins, power-up inventory, equipped gear, and avatar
     * Returns true if local offline progress contributed new union unlocks/trophies or higher stats.
     */
    internal fun applyCloudProfileSnapshot(
        cloudProfile: UserProfile,
        mergeGuestBalances: Boolean = false
    ): Boolean {
        val cloudSkins = (cloudProfile.unlockedMoleSkins + com.example.model.MoleSkin.CLASSIC.id)
            .filter { it.isNotBlank() }
            .toSet()
        val mergedSkins = shopManager.mergeUnlockedMoleSkins(cloudSkins)

        val cloudDecks = (cloudProfile.unlockedCardDecks + com.example.model.CardDeckTheme.WOODLAND_NATURAL.id)
            .filter { it.isNotBlank() }
            .toSet()
        val mergedDecks = shopManager.mergeUnlockedDecks(cloudDecks)

        val cloudDates = cloudProfile.completedDailyDates.filter { it.isNotBlank() }.toSet()
        val mergedDates = dailyChallengeManager.mergeCompletedDates(cloudDates)

        val resolvedHighScore = maxOf(persistedHighScore, cloudProfile.highScore.toInt().coerceAtLeast(0))
        updateHighScore(resolvedHighScore)

        val resolvedBossesDefeated = maxOf(persistedBossesDefeated, cloudProfile.bossesDefeated.toInt().coerceAtLeast(0))
        if (resolvedBossesDefeated != persistedBossesDefeated) {
            persistedBossesDefeated = resolvedBossesDefeated
            prefs.edit().putInt(KEY_BOSSES_DEFEATED, resolvedBossesDefeated).apply()
        }

        val resolvedBestStreak = dailyChallengeManager.setBestStreak(
            maxOf(dailyChallengeManager.getBestStreak(), cloudProfile.bestDailyStreak.toInt().coerceAtLeast(0))
        )

        val cloudCoins = cloudProfile.coins.toInt().coerceAtLeast(0)
        val cloudWildCards = cloudProfile.wildCards.toInt().coerceAtLeast(0)
        val cloudUndoTokens = cloudProfile.undoTokens.toInt().coerceAtLeast(0)
        val cloudPeekTokens = cloudProfile.peekTokens.toInt().coerceAtLeast(0)

        val resolvedCoins = if (mergeGuestBalances) maxOf(shopManager.getCoins(), cloudCoins) else cloudCoins
        val resolvedWildCards = if (mergeGuestBalances) maxOf(shopManager.getWildCards(), cloudWildCards) else cloudWildCards
        val resolvedUndoTokens = if (mergeGuestBalances) maxOf(shopManager.getUndoTokens(), cloudUndoTokens) else cloudUndoTokens
        val resolvedPeekTokens = if (mergeGuestBalances) maxOf(shopManager.getPeekTokens(), cloudPeekTokens) else cloudPeekTokens
        shopManager.setCoins(resolvedCoins)
        shopManager.setPowerUpInventory(resolvedWildCards, resolvedUndoTokens, resolvedPeekTokens)

        // Authoritative latest equipped gear & avatar
        val resolvedMoleSkin = shopManager.setEquippedMoleSkinById(cloudProfile.equippedMoleSkin)
        val resolvedDeck = shopManager.setEquippedDeckById(cloudProfile.equippedCardDeck)

        val resolvedAvatar = cloudProfile.selectedAvatar.trim().ifBlank { "👑" }.take(16)
        currentAvatar = resolvedAvatar
        prefs.edit().putString(KEY_SELECTED_AVATAR, resolvedAvatar).apply()

        // Union persisted trophies with any locally newly achieved milestones
        val cloudTrophies = cloudProfile.unlockedTrophyIds.filter { it.isNotBlank() }.toSet()
        dailyChallengeManager.mergeUnlockedTrophyIds(cloudTrophies)
        val updatedMilestones = dailyChallengeManager.getAllProfileMilestones(
            coins = resolvedCoins,
            bossesDefeated = resolvedBossesDefeated
        )
        val mergedTrophies = dailyChallengeManager.getUnlockedTrophyIds()

        // Reconcile career achievement counters and badge unlock/claim states
        val needsAchievementWriteBack = achievementManager.reconcileWithCloud(
            cloudLifetimeMolesWhacked = cloudProfile.lifetimeMolesWhacked,
            cloudLifetimeScore = cloudProfile.lifetimeScore,
            cloudBestMaxStreak = cloudProfile.bestMaxStreak,
            cloudLifetimeBombsDetonated = cloudProfile.lifetimeBombsDetonated,
            cloudUnlockedIds = cloudProfile.unlockedAchievementIds,
            cloudClaimedIds = cloudProfile.claimedAchievementIds,
            resolvedHighScore = resolvedHighScore,
            resolvedBossesDefeated = resolvedBossesDefeated,
            resolvedDailyCompletedCount = mergedDates.size
        )
        val reconciledAchievements = achievementManager.getAchievements(
            highScore = resolvedHighScore,
            bossesDefeated = resolvedBossesDefeated,
            dailyCompletedCount = mergedDates.size
        )
        val reconciledCareerStats = achievementManager.getCareerStats(
            highScore = resolvedHighScore,
            bossesDefeated = resolvedBossesDefeated,
            dailyCompletedCount = mergedDates.size
        )

        val todayMissionLogDate = dailyMissionLogManager.getTodayDateStr()
        val needsMissionLogWriteBack = dailyMissionLogManager.reconcileWithCloud(
            cloudDate = cloudProfile.dailyMissionLogDate,
            cloudEntriesRaw = cloudProfile.dailyMissionLogEntries,
            dateStr = todayMissionLogDate
        )
        val reconciledMissionLog = dailyMissionLogManager.getDailyMissionLog(todayMissionLogDate)

        val inv = shopManager.getInventory()
        _uiState.update { current ->
            current.copy(
                userProfile = cloudProfile,
                playerInventory = inv,
                playerCoins = resolvedCoins,
                wildCardsInventory = resolvedWildCards,
                undoTokensInventory = resolvedUndoTokens,
                peekTokensInventory = resolvedPeekTokens,
                canUndo = undoStack.isNotEmpty() || resolvedUndoTokens > 0,
                highScore = resolvedHighScore,
                totalBossesDefeated = resolvedBossesDefeated,
                selectedAvatar = resolvedAvatar,
                equippedMoleSkin = resolvedMoleSkin,
                unlockedMoleSkins = mergedSkins,
                equippedCardDeck = resolvedDeck,
                unlockedCardDecks = mergedDecks,
                totalDailyCompleted = mergedDates.size,
                dailyStreak = dailyChallengeManager.getCurrentStreak(),
                bestDailyStreak = resolvedBestStreak,
                isDailyCompletedToday = dailyChallengeManager.isTodayCompleted(),
                trophyMilestones = updatedMilestones,
                achievements = reconciledAchievements,
                careerStats = reconciledCareerStats,
                unclaimedAchievementsCount = reconciledAchievements.count { it.isReadyToClaim },
                dailyMissionLog = reconciledMissionLog,
                dailyMissionLogDate = todayMissionLogDate,
                unclaimedMissionLogCount = reconciledMissionLog.count { it.isReadyToClaim },
                isCloudSynced = true
            )
        }

        return !cloudSkins.containsAll(mergedSkins) ||
            !cloudDecks.containsAll(mergedDecks) ||
            !cloudDates.containsAll(mergedDates) ||
            !cloudTrophies.containsAll(mergedTrophies) ||
            resolvedHighScore > cloudProfile.highScore.toInt() ||
            resolvedBossesDefeated > cloudProfile.bossesDefeated.toInt() ||
            resolvedBestStreak > cloudProfile.bestDailyStreak.toInt() ||
            (mergeGuestBalances && (
                resolvedCoins > cloudCoins ||
                    resolvedWildCards > cloudWildCards ||
                    resolvedUndoTokens > cloudUndoTokens ||
                    resolvedPeekTokens > cloudPeekTokens
                )) ||
            needsAchievementWriteBack ||
            needsMissionLogWriteBack
    }

    fun refreshAuthSessionAfterUpgrade() {
        val hasUid = getAuthenticatedUidSafe() != null
        val isGuest = !hasUid && GuestSessionManager.isGuestSession(appContext)
        _uiState.update { it.copy(isGuestMode = isGuest) }
        if (hasUid) {
            observeCloudData()
        }
    }

    private fun observeCloudData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val uid = getAuthenticatedUidSafe() ?: return@launch
            GuestSessionManager.clearPendingAccountReset(appContext)
            _uiState.update { it.copy(isGuestMode = false) }
            val displayName = getAuthenticatedDisplayNameSafe()

            val upgradedFromGuest = GuestSessionManager.consumeUpgradedFromGuest(appContext)
            val lastUid = prefs.getString(KEY_LAST_SYNCED_UID, null)
            if (!upgradedFromGuest && lastUid != null && lastUid != uid) {
                resetLocalProgressionForAccountSwitch()
            }
            prefs.edit().putString(KEY_LAST_SYNCED_UID, uid).apply()

            try {
                // Ensure trophies and achievement unlocks reflect current local state before creating a cloud profile
                dailyChallengeManager.getAllProfileMilestones(
                    coins = shopManager.getCoins(),
                    bossesDefeated = persistedBossesDefeated
                )
                achievementManager.getAchievements(
                    highScore = persistedHighScore,
                    bossesDefeated = persistedBossesDefeated,
                    dailyCompletedCount = dailyChallengeManager.getTotalCompleted()
                )
                val initialProfile = whackAPeakRepository.initializeUserProfileIfMissing(
                    displayName = displayName,
                    initialCoins = shopManager.getCoins().toLong(),
                    initialWildCards = shopManager.getWildCards().toLong(),
                    initialUndoTokens = shopManager.getUndoTokens().toLong(),
                    initialPeekTokens = shopManager.getPeekTokens().toLong(),
                    initialHighScore = persistedHighScore.toLong(),
                    initialBossesDefeated = persistedBossesDefeated.toLong(),
                    initialSelectedAvatar = currentAvatar,
                    initialEquippedMoleSkin = shopManager.getEquippedMoleSkin().id,
                    initialUnlockedMoleSkins = shopManager.getUnlockedMoleSkins().toList(),
                    initialEquippedCardDeck = shopManager.getEquippedDeck().id,
                    initialUnlockedCardDecks = shopManager.getUnlockedDecks().toList(),
                    initialCompletedDailyDates = dailyChallengeManager.getCompletedDates().sorted(),
                    initialBestDailyStreak = dailyChallengeManager.getBestStreak().toLong(),
                    initialUnlockedTrophyIds = dailyChallengeManager.getUnlockedTrophyIds().toList(),
                    initialLifetimeMolesWhacked = achievementManager.getLifetimeMolesWhacked(),
                    initialLifetimeScore = achievementManager.getLifetimeScore(),
                    initialBestMaxStreak = achievementManager.getBestMaxStreak().toLong(),
                    initialLifetimeBombsDetonated = achievementManager.getLifetimeBombsDetonated().toLong(),
                    initialUnlockedAchievementIds = achievementManager.getUnlockedAchievementIds().sorted(),
                    initialClaimedAchievementIds = achievementManager.getClaimedAchievementIds().sorted(),
                    initialDailyMissionLogDate = dailyMissionLogManager.getTodayDateStr(),
                    initialDailyMissionLogEntries = dailyMissionLogManager.exportCloudEntries()
                )
                val needsInitialMergePush = applyCloudProfileSnapshot(
                    cloudProfile = initialProfile,
                    mergeGuestBalances = upgradedFromGuest
                )
                if (needsInitialMergePush) {
                    syncCloudProfileInternal(displayName)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("CloudSync", "Initial profile load deferred: ${e.message}")
            }

            // Real-time snapshot listener for instant cross-device sync
            userProfileJob?.cancel()
            userProfileJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    whackAPeakRepository.observeUserProfile().collect { remoteProfile ->
                        if (remoteProfile != null && pendingCloudWrites.get() == 0) {
                            val needsUnionWriteBack = applyCloudProfileSnapshot(remoteProfile)
                            if (needsUnionWriteBack) {
                                syncCloudProfileInternal(displayName)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("CloudSync", "Profile listener error: ${e.message}")
                }
            }

            observeLeaderboardStream(_uiState.value.selectedLeaderboardMode)
            observeMyChallengesStream()
        }
    }

    private fun observeMyChallengesStream() {
        getAuthenticatedUidSafe() ?: return
        myChallengesJob?.cancel()
        myChallengesJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                whackAPeakRepository.observeMyCreatedChallenges(limit = 10L).collect { list ->
                    _uiState.update { it.copy(myCreatedChallenges = list) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("CloudSync", "My challenges stream: ${e.message}")
            }
        }
    }

    fun setLeaderboardModeFilter(mode: String?) {
        _uiState.update { it.copy(selectedLeaderboardMode = mode) }
        observeLeaderboardStream(mode)
    }

    private fun observeLeaderboardStream(gameMode: String?) {
        getAuthenticatedUidSafe() ?: return
        leaderboardJob?.cancel()
        leaderboardJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                whackAPeakRepository.observeTopLeaderboard(gameMode = gameMode, limit = 25L).collect { records ->
                    _uiState.update { it.copy(cloudLeaderboard = records) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("CloudSync", "Leaderboard stream: ${e.message}")
            }
        }
    }

    private suspend fun syncCloudProfileInternal(displayNameOverride: String? = null) {
        getAuthenticatedUidSafe() ?: return
        pendingCloudWrites.incrementAndGet()
        try {
            cloudSyncMutex.lock()
            try {
                val coins = shopManager.getCoins()
                dailyChallengeManager.getAllProfileMilestones(
                    coins = coins,
                    bossesDefeated = persistedBossesDefeated
                )
                val highScoreSnapshot = maxOf(persistedHighScore, _uiState.value.highScore)
                val totalDailyCompleted = dailyChallengeManager.getTotalCompleted()
                achievementManager.getAchievements(
                    highScore = highScoreSnapshot,
                    bossesDefeated = persistedBossesDefeated,
                    dailyCompletedCount = totalDailyCompleted
                )
                val unlockedSkins = shopManager.getUnlockedMoleSkins().toList()
                val equippedSkin = shopManager.getEquippedMoleSkin().id
                val unlockedDecks = shopManager.getUnlockedDecks().toList()
                val equippedDeck = shopManager.getEquippedDeck().id
                val completedDates = dailyChallengeManager.getCompletedDates().sorted()
                val bestStreak = dailyChallengeManager.getBestStreak().toLong()
                val unlockedTrophies = dailyChallengeManager.getUnlockedTrophyIds().toList()
                val displayName = displayNameOverride ?: getAuthenticatedDisplayNameSafe()

                whackAPeakRepository.syncProfile(
                    coins = coins.toLong(),
                    wildCards = shopManager.getWildCards().toLong(),
                    undoTokens = shopManager.getUndoTokens().toLong(),
                    peekTokens = shopManager.getPeekTokens().toLong(),
                    highScore = highScoreSnapshot.toLong(),
                    bossesDefeated = persistedBossesDefeated.toLong(),
                    displayName = displayName,
                    selectedAvatar = currentAvatar,
                    equippedMoleSkin = equippedSkin,
                    unlockedMoleSkins = unlockedSkins,
                    equippedCardDeck = equippedDeck,
                    unlockedCardDecks = unlockedDecks,
                    completedDailyDates = completedDates,
                    bestDailyStreak = bestStreak,
                    unlockedTrophyIds = unlockedTrophies,
                    lifetimeMolesWhacked = achievementManager.getLifetimeMolesWhacked(),
                    lifetimeScore = achievementManager.getLifetimeScore(),
                    bestMaxStreak = achievementManager.getBestMaxStreak().toLong(),
                    lifetimeBombsDetonated = achievementManager.getLifetimeBombsDetonated().toLong(),
                    unlockedAchievementIds = achievementManager.getUnlockedAchievementIds().sorted(),
                    claimedAchievementIds = achievementManager.getClaimedAchievementIds().sorted(),
                    dailyMissionLogDate = dailyMissionLogManager.getTodayDateStr(),
                    dailyMissionLogEntries = dailyMissionLogManager.exportCloudEntries()
                )
                _uiState.update { it.copy(isCloudSynced = true) }
            } finally {
                cloudSyncMutex.unlock()
            }
        } finally {
            pendingCloudWrites.decrementAndGet()
        }
    }

    fun syncCloudProfileNow() {
        getAuthenticatedUidSafe() ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                syncCloudProfileInternal()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isCloudSynced = false) }
                android.util.Log.w("CloudSync", "Profile sync failed: ${e.message}")
            }
        }
    }

    fun openCloudLeaderboardDialog() {
        _uiState.update { it.copy(showCloudLeaderboardDialog = true) }
    }

    fun closeCloudLeaderboardDialog() {
        _uiState.update { it.copy(showCloudLeaderboardDialog = false) }
    }

    fun openPlayerProfileDialog(initialTab: com.example.model.ProfileTab = com.example.model.ProfileTab.OVERVIEW) {
        refreshProfileTrophies()
        val missionLogDate = dailyMissionLogManager.getTodayDateStr()
        val missionLog = dailyMissionLogManager.getDailyMissionLog(missionLogDate)
        _uiState.update {
            it.copy(
                profileInitialTab = initialTab,
                showPlayerProfileDialog = true,
                bestiaryEntries = moleBestiaryManager.getEntries(),
                discoveredMolesCount = moleBestiaryManager.getDiscoveredCount(),
                dailyMissionLog = missionLog,
                dailyMissionLogDate = missionLogDate,
                unclaimedMissionLogCount = missionLog.count { entry -> entry.isReadyToClaim }
            )
        }
    }

    fun closePlayerProfileDialog() {
        _uiState.update {
            it.copy(
                showPlayerProfileDialog = false,
                profileInitialTab = com.example.model.ProfileTab.OVERVIEW
            )
        }
    }

    internal fun enqueueAchievementNotifications(unlocked: List<AchievementBadge>) {
        if (unlocked.isEmpty()) return
        val currentActiveId = _uiState.value.activeAchievementNotification?.id
        val queuedIds = pendingAchievementNotifications.map { it.id }.toSet()
        var newlyEnqueued = false
        unlocked.forEach { badge ->
            if (badge.id != currentActiveId && badge.id !in queuedIds) {
                pendingAchievementNotifications.addLast(badge)
                newlyEnqueued = true
            }
        }
        if (newlyEnqueued) {
            emitCelebrationParticleBurst(ParticleType.ACHIEVEMENT_UNLOCKED)
        }
        if (_uiState.value.activeAchievementNotification == null) {
            showNextAchievementNotification()
        }
    }

    private fun showNextAchievementNotification() {
        achievementBannerJob?.cancel()
        val nextBadge = pendingAchievementNotifications.removeFirstOrNull()
        _uiState.update { it.copy(activeAchievementNotification = nextBadge) }
        if (nextBadge != null) {
            achievementBannerJob = viewModelScope.launch {
                delay(3800L)
                showNextAchievementNotification()
            }
        }
    }

    fun dismissAchievementNotification() {
        showNextAchievementNotification()
    }

    fun openAchievementsFromNotification() {
        achievementBannerJob?.cancel()
        pendingAchievementNotifications.clear()
        _uiState.update { it.copy(activeAchievementNotification = null) }
        openPlayerProfileDialog(com.example.model.ProfileTab.ACHIEVEMENTS)
    }

    internal fun triggerCareerLevelUpCelebration(levelUpEvent: CareerLevelUpEvent) {
        levelUpBannerJob?.cancel()
        soundManager.playVictoryFanfare()
        hapticManager.vibrateVictory()
        emitCelebrationParticleBurst(ParticleType.LEVEL_UP)
        _uiState.update { it.copy(activeLevelUpNotification = levelUpEvent) }
        levelUpBannerJob = viewModelScope.launch {
            delay(4200L)
            _uiState.update { current ->
                if (current.activeLevelUpNotification?.newLevel == levelUpEvent.newLevel) {
                    current.copy(activeLevelUpNotification = null)
                } else {
                    current
                }
            }
        }
    }

    fun dismissLevelUpNotification() {
        levelUpBannerJob?.cancel()
        _uiState.update { it.copy(activeLevelUpNotification = null) }
    }

    fun openProfileFromLevelUp() {
        dismissLevelUpNotification()
        openPlayerProfileDialog(com.example.model.ProfileTab.OVERVIEW)
    }

    fun dismissSessionReport() {
        _uiState.update { it.copy(showSessionReportScreen = false) }
    }

    fun reopenSessionReport() {
        if (_uiState.value.activeSessionReport != null) {
            _uiState.update {
                it.copy(
                    isVictoryCelebrationActive = false,
                    showVictoryRecapScreen = false,
                    showSessionReportScreen = true
                )
            }
        }
    }

    fun completeVictoryCelebration() {
        victoryCelebrationJob?.cancel()
        _uiState.update { current ->
            if (!current.isVictory) {
                current.copy(isVictoryCelebrationActive = false)
            } else {
                current.copy(
                    isVictoryCelebrationActive = false,
                    showVictoryRecapScreen = current.activeVictoryRecap != null,
                    showSessionReportScreen = current.activeVictoryRecap == null
                )
            }
        }
    }

    fun dismissVictoryRecap() {
        _uiState.update { it.copy(showVictoryRecapScreen = false) }
    }

    fun reopenVictoryRecap() {
        if (_uiState.value.activeVictoryRecap != null) {
            _uiState.update {
                it.copy(
                    isVictoryCelebrationActive = false,
                    showVictoryRecapScreen = true,
                    showSessionReportScreen = false
                )
            }
        }
    }

    fun openSessionReportFromVictoryRecap() {
        if (_uiState.value.activeSessionReport != null) {
            _uiState.update {
                it.copy(
                    isVictoryCelebrationActive = false,
                    showVictoryRecapScreen = false,
                    showSessionReportScreen = true
                )
            }
        }
    }

    private fun captureRoundStartPersonalBest(): PersonalBestSnapshot {
        val records = highScoreManager.getRecords()
        val fallbackBestScore = maxOf(persistedHighScore, records.maxOfOrNull { it.score } ?: 0)
        val fallbackBestStreak = maxOf(
            achievementManager.getBestMaxStreak(),
            records.maxOfOrNull { it.maxStreak } ?: 0
        )
        val fallbackBestMoles = records.maxOfOrNull { it.molesWhacked } ?: 0
        return personalBestManager.getSnapshot(
            fallbackHighScore = fallbackBestScore,
            fallbackMaxStreak = fallbackBestStreak,
            fallbackBestMoles = fallbackBestMoles
        )
    }

    fun selectAvatar(avatar: String) {
        currentAvatar = avatar
        prefs.edit().putString(KEY_SELECTED_AVATAR, avatar).apply()
        _uiState.update { it.copy(selectedAvatar = avatar) }
        hapticManager.vibrateCardSelect()
        soundManager.playMolePop()
        syncCloudProfileNow()
    }

    fun refreshProfileTrophies() {
        val currentCoins = shopManager.getCoins()
        val dailyCompletedCount = dailyChallengeManager.getTotalCompleted()
        val high = maxOf(persistedHighScore, _uiState.value.highScore)
        val milestones = dailyChallengeManager.getAllProfileMilestones(
            coins = currentCoins,
            bossesDefeated = persistedBossesDefeated
        )
        val evaluatedAchievements = achievementManager.getAchievements(
            highScore = high,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val stats = achievementManager.getCareerStats(
            highScore = high,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val levelInfo = achievementManager.getCareerLevelInfo(
            highScore = high,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val missionLogDate = dailyMissionLogManager.getTodayDateStr()
        val missionLog = dailyMissionLogManager.getDailyMissionLog(missionLogDate)
        _uiState.update { current ->
            current.copy(
                playerCoins = currentCoins,
                totalDailyCompleted = dailyCompletedCount,
                dailyStreak = dailyChallengeManager.getCurrentStreak(),
                bestDailyStreak = dailyChallengeManager.getBestStreak(),
                totalBossesDefeated = persistedBossesDefeated,
                isDailyCompletedToday = dailyChallengeManager.isTodayCompleted(),
                trophyMilestones = milestones,
                achievements = evaluatedAchievements,
                careerStats = stats,
                careerLevelInfo = levelInfo,
                unclaimedAchievementsCount = evaluatedAchievements.count { it.isReadyToClaim },
                dailyStreakBonusStatus = dailyLoginStreakManager.getStatus(),
                bestiaryEntries = moleBestiaryManager.getEntries(),
                discoveredMolesCount = moleBestiaryManager.getDiscoveredCount(),
                dailyMissionLog = missionLog,
                dailyMissionLogDate = missionLogDate,
                unclaimedMissionLogCount = missionLog.count { it.isReadyToClaim }
            )
        }
    }

    fun claimDailyMissionLogReward(taskId: String) {
        val claimed = dailyMissionLogManager.claimTaskReward(taskId) ?: return
        shopManager.addCoins(claimed.rewardCoins)
        soundManager.playCoinReward()
        hapticManager.vibrateVictory()
        emitParticleBurst(180f, 300f, ParticleType.COMBO_EMBER, 16)
        showEffect("📜 ${claimed.title}: +${claimed.rewardCoins} COINS!", 180f, 260f, isGolden = true)

        refreshShopAndInventory()
        refreshProfileTrophies()
        syncCloudProfileNow()
    }

    fun claimAchievementReward(achievementId: String) {
        val high = maxOf(persistedHighScore, _uiState.value.highScore)
        val dailyCount = dailyChallengeManager.getTotalCompleted()
        val claimed = achievementManager.claimAchievement(
            achievementId = achievementId,
            highScore = high,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCount
        ) ?: return

        shopManager.addCoins(claimed.rewardCoins)
        soundManager.playCoinReward()
        hapticManager.vibrateVictory()
        emitParticleBurst(180f, 300f, ParticleType.COMBO_EMBER, 18)
        emitCelebrationParticleBurst(ParticleType.ACHIEVEMENT_UNLOCKED)
        showEffect("🏅 ${claimed.title}: +${claimed.rewardCoins} COINS!", 180f, 280f, isGolden = true)

        refreshShopAndInventory()
        refreshProfileTrophies()
        syncCloudProfileNow()
    }

    private fun updateHighScore(newScore: Int) {
        if (newScore > persistedHighScore) {
            persistedHighScore = newScore
            prefs.edit().putInt("high_score", newScore).apply()
        }
    }

    private fun recordBestiaryEncountersForActiveGame(
        mode: GameMode,
        tableau: List<GameCard>,
        bossStage: BossStage?
    ) {
        moleBestiaryManager.recordVisibleTableauEncounters(tableau)
        moleBestiaryManager.recordSkinEncounter(shopManager.getEquippedMoleSkin())
        if (mode == GameMode.BOSS_RUSH && bossStage != null) {
            moleBestiaryManager.recordBossEncounter(bossStage)
        }
        _uiState.update {
            it.copy(
                bestiaryEntries = moleBestiaryManager.getEntries(),
                discoveredMolesCount = moleBestiaryManager.getDiscoveredCount()
            )
        }
    }

    fun startNewGame(
        mode: GameMode = _uiState.value.gameMode,
        difficulty: Difficulty = _uiState.value.difficulty
    ) {
        startNewGameInternal(mode = mode, difficulty = difficulty, recordBestiaryEncounters = true)
    }

    private fun startNewGameInternal(
        mode: GameMode = _uiState.value.gameMode,
        difficulty: Difficulty = _uiState.value.difficulty,
        recordBestiaryEncounters: Boolean = true,
        seededLayoutSeed: Long? = null,
        friendChallenge: FriendChallenge? = null
    ) {
        timerJob?.cancel()
        molePopJob?.cancel()
        peekJob?.cancel()
        bossAttackJob?.cancel()
        victoryCelebrationJob?.cancel()
        obstacleLoopJob?.cancel()
        nextObstacleSpawnCountdownMs = ObstacleCardManager.initialSpawnDelayMs(difficulty)
        undoStack.clear()
        recentWhackTimestamps.clear()
        sessionJokersUsed = 0
        sessionTracker = GameSessionTracker(roundStartTimestampMs = System.currentTimeMillis())
        roundStartPersonalBest = captureRoundStartPersonalBest()

        if (mode == GameMode.BOSS_RUSH) {
            bossRushManager.startBossRush(BossStage.CAPTAIN_CLAWS)
            if (recordBestiaryEncounters) {
                triggerBossEncounterIntro(BossStage.CAPTAIN_CLAWS)
            }
        }

        val deal = when {
            seededLayoutSeed != null -> {
                activeSeededDailyDate = friendChallenge?.dailyDate ?: dailyChallengeManager.getTodayDateStr()
                TriPeaksEngine.dealSeededGame(mode, seededLayoutSeed)
            }
            mode == GameMode.DAILY_CHALLENGE -> {
                val todayDate = dailyChallengeManager.getTodayDateStr()
                activeSeededDailyDate = todayDate
                val dailySeed = dailyChallengeManager.getDailyLayoutSeed(todayDate, difficulty)
                TriPeaksEngine.dealSeededGame(GameMode.DAILY_CHALLENGE, dailySeed)
            }
            else -> {
                activeSeededDailyDate = null
                TriPeaksEngine.dealNewGame(mode)
            }
        }
        initialBoardDeal = deal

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
                showFriendChallengeDialog = false,
                activeFriendChallenge = friendChallenge,
                lastFriendAttemptSubmitted = null,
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
                activeSessionReport = null,
                showSessionReportScreen = false,
                activeVictoryRecap = null,
                isVictoryCelebrationActive = false,
                showVictoryRecapScreen = false,
                comboMilestoneEvent = null,
                bossState = bossRushManager.state,
                activeObstacles = emptyList(),
                obstaclesClearedCount = 0,
                tutorialState = TutorialUiState(
                    returnMode = mode,
                    returnDifficulty = difficulty
                )
            )
        }

        if (recordBestiaryEncounters) {
            recordBestiaryEncountersForActiveGame(
                mode = mode,
                tableau = deal.tableau,
                bossStage = if (mode == GameMode.BOSS_RUSH) bossRushManager.state.stage else null
            )
        }

        musicManager.playMenuTheme()
        soundManager.playMolePop()

        if (mode == GameMode.ARCADE_RUSH) {
            startArcadeMolePopCycle()
        }
    }

    /**
     * Instantly restarts the exact current board layout (initial tableau, waste, and stock deal)
     * in the active game mode and difficulty without returning to the game mode menu.
     */
    fun quickRetryCurrentBoard() {
        val currentState = _uiState.value
        val mode = currentState.gameMode
        val difficulty = currentState.difficulty

        timerJob?.cancel()
        molePopJob?.cancel()
        peekJob?.cancel()
        bossAttackJob?.cancel()
        comboMilestoneJob?.cancel()
        victoryCelebrationJob?.cancel()
        obstacleLoopJob?.cancel()
        nextObstacleSpawnCountdownMs = ObstacleCardManager.initialSpawnDelayMs(difficulty)
        undoStack.clear()
        recentWhackTimestamps.clear()
        sessionJokersUsed = 0
        sessionTracker = GameSessionTracker(roundStartTimestampMs = System.currentTimeMillis())
        roundStartPersonalBest = captureRoundStartPersonalBest()

        if (mode == GameMode.BOSS_RUSH) {
            bossRushManager.startBossRush(BossStage.CAPTAIN_CLAWS)
        }

        val deal = initialBoardDeal ?: TriPeaksEngine.dealNewGame(mode).also {
            initialBoardDeal = it
        }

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
                isInitialModeSelectOpen = false,
                showDifficultyDialog = false,
                showHighScoresDialog = false,
                showCalendarDialog = false,
                showDailyMissionsDialog = false,
                showShopScreen = false,
                showAudioSettingsDialog = false,
                showSettingsDialog = false,
                isBossIntroTransitionActive = false,
                hintedCardId = null,
                dailyMissions = dailyMissionManager.getDailyMissions(),
                playerCoins = shopManager.getCoins(),
                unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount(),
                playerInventory = shopManager.getInventory(),
                wildCardsInventory = shopManager.getWildCards(),
                undoTokensInventory = shopManager.getUndoTokens(),
                peekTokensInventory = shopManager.getPeekTokens(),
                currentMusicTrack = MusicTrack.MENU,
                activeParticleBursts = emptyList(),
                activeSessionReport = null,
                showSessionReportScreen = false,
                activeVictoryRecap = null,
                isVictoryCelebrationActive = false,
                showVictoryRecapScreen = false,
                lastFriendAttemptSubmitted = null,
                comboMilestoneEvent = null,
                bossState = bossRushManager.state,
                activeObstacles = emptyList(),
                obstaclesClearedCount = 0,
                tutorialState = TutorialUiState(
                    returnMode = mode,
                    returnDifficulty = difficulty
                )
            )
        }

        musicManager.playMenuTheme()
        soundManager.playMolePop()
        hapticManager.vibrateCardSelect()
        showEffect("🔄 BOARD RESTARTED!", 180f, 260f)

        if (mode == GameMode.ARCADE_RUSH) {
            startArcadeMolePopCycle()
        }
    }

    private fun recordSessionCompletion(isVictory: Boolean) {
        val s = _uiState.value
        val sessionReport = SessionReportCalculator.buildReport(
            tracker = sessionTracker,
            isVictory = isVictory,
            gameMode = s.gameMode,
            difficulty = s.difficulty,
            score = s.score,
            highScore = s.highScore,
            molesWhacked = s.molesWhacked,
            maxStreak = s.maxStreak,
            peaksCleared = s.clearedPeaks.size,
            timeRemainingSec = s.timeRemaining
        )
        val stars = com.example.ui.components.calculateStarsEarned(
            isVictory = isVictory,
            timeRemaining = s.timeRemaining,
            totalTimeLimit = s.difficulty.timeLimitSec,
            molesWhacked = s.molesWhacked
        )
        val enteringBaseline = roundStartPersonalBest
        val victoryRecap = if (isVictory) {
            VictoryRecapCalculator.buildRecap(
                report = sessionReport,
                baseline = enteringBaseline,
                starsEarned = stars
            )
        } else {
            null
        }
        personalBestManager.recordCompletedRound(
            report = sessionReport,
            enteringBaseline = enteringBaseline
        )
        val record = com.example.model.GameSessionRecord(
            score = s.score,
            difficulty = s.difficulty,
            maxStreak = s.maxStreak,
            molesWhacked = s.molesWhacked,
            isVictory = isVictory
        )
        highScoreManager.recordSession(record)
        val dailyCompletedCount = dailyChallengeManager.getTotalCompleted()
        val levelUpEvent = achievementManager.checkAndAdvanceCareerLevel(
            highScore = maxOf(persistedHighScore, s.highScore),
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val updatedLevelInfo = achievementManager.getCareerLevelInfo(
            highScore = maxOf(persistedHighScore, s.highScore),
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val updatedDailyBest = if (s.gameMode == GameMode.DAILY_CHALLENGE) {
            val dailyDate = activeSeededDailyDate ?: dailyChallengeManager.getTodayDateStr()
            dailyChallengeManager.recordDailyBestScore(s.score, dailyDate)
        } else {
            dailyChallengeManager.getDailyBestScore()
        }
        obstacleLoopJob?.cancel()
        _uiState.update {
            it.copy(
                highScores = highScoreManager.getRecords(),
                activeSessionReport = sessionReport,
                showSessionReportScreen = !isVictory,
                activeVictoryRecap = victoryRecap,
                isVictoryCelebrationActive = isVictory,
                showVictoryRecapScreen = false,
                careerLevelInfo = updatedLevelInfo,
                lastDailyChallengeBestScore = updatedDailyBest,
                activeObstacles = emptyList()
            )
        }
        if (isVictory) {
            emitCelebrationParticleBurst(ParticleType.PEAK_CONFETTI, countModifier = 18)
            emitCelebrationParticleBurst(ParticleType.LEVEL_UP, countModifier = 10)
            victoryCelebrationJob?.cancel()
            victoryCelebrationJob = viewModelScope.launch {
                delay(2200L)
                completeVictoryCelebration()
            }
        }
        if (levelUpEvent != null) {
            triggerCareerLevelUpCelebration(levelUpEvent)
        }

        // Persist game session into Room SQLite Database
        viewModelScope.launch {
            try {
                gameResultRepository.recordGameResult(
                    gameMode = s.gameMode.name,
                    difficulty = s.difficulty.name,
                    score = s.score,
                    starsEarned = stars,
                    timeRemainingSec = s.timeRemaining,
                    maxStreak = s.maxStreak,
                    molesWhacked = s.molesWhacked,
                    isVictory = isVictory,
                    moleSkin = s.equippedMoleSkin.name
                )
            } catch (e: Exception) {
                android.util.Log.w("RoomSQL", "Record session in SQLite: ${e.message}")
            }
        }

        // Sync to cloud Firestore if user is authenticated with Google
        val uid = getAuthenticatedUidSafe()
        if (uid != null) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    syncCloudProfileInternal()
                    val displayName = getAuthenticatedDisplayNameSafe()
                    if (s.score > 0) {
                        whackAPeakRepository.postLeaderboardRecord(
                            playerName = displayName,
                            score = s.score.toLong(),
                            difficulty = s.difficulty.name,
                            gameMode = s.gameMode.name,
                            maxStreak = s.maxStreak.toLong(),
                            molesWhacked = s.molesWhacked.toLong(),
                            isVictory = isVictory
                        )
                    }
                    val challenge = s.activeFriendChallenge
                    if (challenge != null) {
                        val submitted = whackAPeakRepository.submitChallengeAttempt(
                            challengeCode = challenge.challengeCode,
                            playerName = displayName,
                            playerAvatar = currentAvatar,
                            score = s.score.toLong(),
                            isVictory = isVictory,
                            targetScore = challenge.targetScore,
                            starsEarned = stars
                        )
                        _uiState.update { it.copy(lastFriendAttemptSubmitted = submitted) }
                    }
                    _uiState.update { it.copy(isCloudSynced = true) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("CloudSync", "Session cloud sync: ${e.message}")
                }
            }
        }
    }

    // Timer starts ONLY when the player makes their first move (disabled during guided tutorial)
    private fun startTimerIfNeeded() {
        val state = _uiState.value
        if (state.tutorialState.isActive || state.isTimerRunning || state.isGameOver || state.isVictory) return

        musicManager.playGameplayTheme()
        _uiState.update { it.copy(isTimerRunning = true, currentMusicTrack = MusicTrack.GAMEPLAY) }
        timerJob?.cancel()

        if (_uiState.value.gameMode == GameMode.BOSS_RUSH) {
            startBossAttackCycle()
        }
        startObstacleCycle()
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

    private fun isGameplayPausedByOverlay(state: GameUiState): Boolean {
        return state.showRulesDialog ||
            state.showModeSelectDialog ||
            state.showDifficultyDialog ||
            state.showHighScoresDialog ||
            state.showCloudLeaderboardDialog ||
            state.showCalendarDialog ||
            state.showDailyMissionsDialog ||
            state.showShopScreen ||
            state.showPlayerProfileDialog ||
            state.showAudioSettingsDialog ||
            state.showSettingsDialog ||
            state.showRewardedAdDialog ||
            state.showDeveloperPayoutGuide ||
            state.showGeminiChatDialog ||
            state.showFriendChallengeDialog ||
            state.showLuckySpinDialog ||
            state.videoStudioState.isStudioOpen ||
            state.isBossIntroTransitionActive
    }

    private fun startObstacleCycle() {
        obstacleLoopJob?.cancel()
        if (nextObstacleSpawnCountdownMs <= 0L) {
            nextObstacleSpawnCountdownMs = ObstacleCardManager.initialSpawnDelayMs(_uiState.value.difficulty)
        }
        obstacleLoopJob = viewModelScope.launch {
            while (!_uiState.value.isGameOver &&
                !_uiState.value.isVictory &&
                !_uiState.value.tutorialState.isActive
            ) {
                delay(ObstacleCardConfig.TICK_INTERVAL_MS)
                val current = _uiState.value
                if (!current.isTimerRunning || isGameplayPausedByOverlay(current)) continue
                advanceObstacleTimeInternal(
                    deltaMs = ObstacleCardConfig.TICK_INTERVAL_MS,
                    allowRandomSpawn = true
                )
            }
        }
    }

    private fun obstacleBoardCoords(tableauIndex: Int): Pair<Float, Float> {
        val pos = TriPeaksEngine.CARD_POSITIONS.getOrNull(tableauIndex)
        val x = (pos?.xPercent ?: 0.5f) * 360f
        val y = (pos?.yPercent ?: 0.45f) * 520f
        return x to y
    }

    private fun advanceObstacleTimeInternal(deltaMs: Long, allowRandomSpawn: Boolean) {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory || state.tutorialState.isActive) return

        val tickResult = ObstacleCardManager.tickObstacles(
            activeObstacles = state.activeObstacles,
            tableau = state.tableau,
            deltaMs = deltaMs
        )

        var nextObstacles = tickResult.updatedObstacles

        if (tickResult.newlyBlocked.isNotEmpty()) {
            val firstBlocked = tickResult.newlyBlocked.first()
            val (bx, by) = obstacleBoardCoords(firstBlocked.targetTableauIndex)
            soundManager.playMismatch()
            hapticManager.vibrateCardDeflect()
            triggerScreenShake()
            showEffect(
                text = "🚧 ${firstBlocked.type.title.uppercase()} COVERED CARD! (5s)",
                x = bx,
                y = by
            )
        } else if (tickResult.unblocked.isNotEmpty()) {
            val firstFreed = tickResult.unblocked.first()
            val (fx, fy) = obstacleBoardCoords(firstFreed.targetTableauIndex)
            soundManager.playMolePop()
            showEffect("✨ OBSTACLE LIFTED!", fx, fy)
        }

        if (allowRandomSpawn) {
            val maxConcurrent = ObstacleCardManager.maxConcurrentObstacles(state.difficulty, state.gameMode)
            if (nextObstacles.size < maxConcurrent) {
                nextObstacleSpawnCountdownMs -= deltaMs
                if (nextObstacleSpawnCountdownMs <= 0L) {
                    val target = ObstacleCardManager.pickSpawnTarget(
                        tableau = state.tableau,
                        activeObstacles = nextObstacles
                    )
                    if (target != null) {
                        val (targetIndex, targetCard) = target
                        val spawned = ObstacleCardManager.createObstacle(
                            id = ++obstacleIdCounter,
                            tableauIndex = targetIndex,
                            cardId = targetCard.id
                        )
                        nextObstacles = nextObstacles + spawned
                        nextObstacleSpawnCountdownMs = ObstacleCardManager.nextSpawnDelayMs(
                            difficulty = state.difficulty,
                            gameMode = state.gameMode
                        )
                        val (sx, sy) = obstacleBoardCoords(targetIndex)
                        soundManager.playMolePop()
                        hapticManager.vibrateCardSelect()
                        showEffect("⚠️ ${spawned.type.title.uppercase()}! WHACK IN 3s!", sx, sy)
                    } else {
                        nextObstacleSpawnCountdownMs = 2_000L
                    }
                }
            }
        }

        if (nextObstacles != state.activeObstacles) {
            _uiState.update { current ->
                current.copy(activeObstacles = nextObstacles)
            }
        }
    }

    fun whackObstacleCard(obstacleId: Long, tapX: Float, tapY: Float) {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory || state.tutorialState.isActive) return

        when (val outcome = ObstacleCardManager.whackByObstacleId(state.activeObstacles, obstacleId)) {
            is ObstacleWhackOutcome.Cleared -> {
                applyObstacleCleared(outcome.clearedObstacle, outcome.remainingObstacles, tapX, tapY)
            }
            is ObstacleWhackOutcome.Blocked -> {
                applyObstacleBlockedFeedback(outcome.blockingObstacle, tapX, tapY)
            }
            ObstacleWhackOutcome.NoObstacle -> Unit
        }
    }

    private fun applyObstacleCleared(
        clearedObstacle: ActiveObstacleCard,
        remainingObstacles: List<ActiveObstacleCard>,
        tapX: Float,
        tapY: Float
    ) {
        val state = _uiState.value
        val bonusPoints = (ObstacleCardConfig.CLEAR_BONUS_POINTS * state.difficulty.scoreMultiplier).toInt()
        val newScore = state.score + bonusPoints
        val newHighScore = maxOf(state.highScore, newScore)
        updateHighScore(newHighScore)

        triggerMalletSwing(tapX, tapY)
        soundManager.playWhack()
        hapticManager.vibrateWhack()
        emitParticleBurst(tapX, tapY, ParticleType.CARD_SPARK, countModifier = 10)
        showEffect(
            text = "💥 ${clearedObstacle.type.title.uppercase()} SMASHED! +$bonusPoints",
            x = tapX,
            y = tapY,
            isGolden = true
        )

        _uiState.update { current ->
            current.copy(
                activeObstacles = remainingObstacles,
                obstaclesClearedCount = current.obstaclesClearedCount + 1,
                score = newScore,
                highScore = newHighScore,
                powerMeter = (current.powerMeter + 10).coerceAtMost(100)
            )
        }
    }

    private fun applyObstacleBlockedFeedback(
        blockingObstacle: ActiveObstacleCard,
        tapX: Float,
        tapY: Float
    ) {
        triggerMalletSwing(tapX, tapY)
        soundManager.playMismatch()
        hapticManager.vibrateCardDeflect()
        showEffect(
            text = "🚧 BLOCKED BY OBSTACLE! (${blockingObstacle.remainingSecondsCeil}s)",
            x = tapX,
            y = tapY
        )
    }

    internal fun spawnObstacleNowForTesting(
        tableauIndex: Int? = null,
        type: ObstacleType = ObstacleType.MUD_BOULDER
    ): ActiveObstacleCard? {
        val state = _uiState.value
        val target: Pair<Int, GameCard>? = if (tableauIndex != null && tableauIndex in state.tableau.indices) {
            val card = state.tableau[tableauIndex]
            if (!card.isRemoved) tableauIndex to card else null
        } else {
            ObstacleCardManager.pickSpawnTarget(state.tableau, state.activeObstacles)
        }
        val (idx, card) = target ?: return null
        val spawned = ObstacleCardManager.createObstacle(
            id = ++obstacleIdCounter,
            tableauIndex = idx,
            cardId = card.id,
            type = type
        )
        _uiState.update { current ->
            current.copy(
                activeObstacles = current.activeObstacles.filterNot { it.targetCardId == card.id } + spawned
            )
        }
        return spawned
    }

    internal fun advanceObstacleTimeForTesting(deltaMs: Long) {
        advanceObstacleTimeInternal(deltaMs = deltaMs, allowRandomSpawn = false)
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
                    BossTickEffect.TELEGRAPH_STARTED -> {
                        // King Digsby telegraph begins! Select targets on the tableau grid
                        val currentTableau = _uiState.value.tableau
                        val exposedIndices = currentTableau.indices.filter {
                            !currentTableau[it].isRemoved && TriPeaksEngine.isCardExposed(it, currentTableau)
                        }

                        val targetIndices: List<Int>
                        val targetCol: Int
                        if (exposedIndices.isNotEmpty()) {
                            if (newBossState.activeTelegraph.attackType == MoleKingAttackType.LOCK_COLUMN) {
                                // Select a peak column (0, 1, or 2) that has exposed cards
                                val candidatePeaks = exposedIndices.map { currentTableau[it].peakIndex }.distinct()
                                targetCol = candidatePeaks.randomOrNull() ?: 1
                                targetIndices = exposedIndices.filter { currentTableau[it].peakIndex == targetCol }
                            } else {
                                // Shuffle nearby cards: pick 2 to 4 exposed cards
                                targetCol = -1
                                targetIndices = exposedIndices.shuffled().take(minOf(4, exposedIndices.size))
                            }
                        } else {
                            targetIndices = emptyList()
                            targetCol = -1
                        }

                        val updatedBossState = bossRushManager.updateTelegraphTargets(targetIndices, targetCol)
                        val updatedTableau = currentTableau.mapIndexed { idx, card ->
                            if (targetIndices.contains(idx)) card.copy(isTelegraphed = true) else card.copy(isTelegraphed = false)
                        }

                        soundManager.playMismatch()
                        hapticManager.vibrateCardSelect()
                        showEffect(updatedBossState.activeTelegraph.warningTitle, 180f, 220f)
                        _uiState.update {
                            it.copy(
                                tableau = updatedTableau,
                                bossState = updatedBossState
                            )
                        }
                    }
                    BossTickEffect.TELEGRAPH_COUNTDOWN -> {
                        _uiState.update { it.copy(bossState = newBossState) }
                    }
                    BossTickEffect.ATTACK_TRIGGERED -> {
                        soundManager.playMismatch()
                        soundManager.playHeartLost()
                        hapticManager.vibrateHeartLost()
                        triggerScreenShake()

                        val state = _uiState.value
                        val newLives = (state.lives - 1).coerceAtLeast(0)
                        val isDead = newLives <= 0

                        var updatedTableau = state.tableau

                        // If King Digsby, execute the special attack on the tableau
                        if (state.bossState.isKing) {
                            val activeTelegraph = state.bossState.activeTelegraph
                            val targetIndices = activeTelegraph.targetCardIndices

                            if (activeTelegraph.attackType == MoleKingAttackType.LOCK_COLUMN) {
                                // Royal Scepter Pillar Lock: Lock targeted cards under royal chains
                                updatedTableau = updatedTableau.mapIndexed { idx, card ->
                                    if (targetIndices.contains(idx) && !card.isRemoved) {
                                        card.copy(isLockedByBoss = true, isTelegraphed = false)
                                    } else {
                                        card.copy(isTelegraphed = false)
                                    }
                                }
                                val lockedCount = updatedTableau.count { it.isLockedByBoss && !it.isRemoved }
                                bossRushManager.setLockedCardsCount(lockedCount)
                                showEffect("🔒 SCEPTER PILLAR LOCK! -1 HEART", 180f, 220f, isHeartLoss = true)
                                emitParticleBurst(180f, 220f, ParticleType.CARD_SPARK)
                            } else {
                                // Royal Earth-Shuffle: Shuffle positions/values of targeted exposed cards
                                val mutableTableau = updatedTableau.toMutableList()
                                val eligible = targetIndices.filter { it in mutableTableau.indices && !mutableTableau[it].isRemoved }
                                if (eligible.size >= 2) {
                                    val shuffledCards = eligible.map { mutableTableau[it] }.shuffled()
                                    eligible.forEachIndexed { i, originalIdx ->
                                        val donor = shuffledCards[i]
                                        mutableTableau[originalIdx] = mutableTableau[originalIdx].copy(
                                            rank = donor.rank,
                                            suit = donor.suit,
                                            specialType = donor.specialType,
                                            isTelegraphed = false
                                        )
                                    }
                                }
                                updatedTableau = mutableTableau.map { it.copy(isTelegraphed = false) }
                                soundManager.playExplosion()
                                hapticManager.vibrateExplosion()
                                showEffect("🌪️ ROYAL EARTH-SHUFFLE! -1 HEART", 180f, 220f, isHeartLoss = true)
                                emitParticleBurst(180f, 220f, ParticleType.BOMB_EXPLOSION)
                            }

                            // Automatically schedule sprite phase reset back to IDLE after 1.2s
                            viewModelScope.launch {
                                delay(1200)
                                val resetBoss = bossRushManager.resetSpritePhase()
                                _uiState.update { it.copy(bossState = resetBoss) }
                            }
                        } else {
                            showEffect("💥 BOSS ATTACK! -1 HEART", 180f, 220f, isHeartLoss = true)
                        }

                        _uiState.update {
                            it.copy(
                                tableau = updatedTableau,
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
        if (_uiState.value.tutorialState.isActive) {
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            setTutorialNudge("Follow the highlighted guide — Undo is paused during the lesson.")
            return
        }
        if (undoStack.isNotEmpty()) {
            val last = undoStack.removeAt(undoStack.lastIndex)
            soundManager.playUndo()
            hapticManager.vibratePowerUpUndo()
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
            soundManager.playUndo()
            soundManager.playHeartGained()
            hapticManager.vibratePowerUpUndo()
            showEffect("↩ UNDO TOKEN USED! ❤️ +1 LIFE", 180f, 320f)
            _uiState.update { current ->
                current.copy(
                    lives = restoredLives,
                    isGameOver = false,
                    isOutOfLives = false,
                    undoTokensInventory = shopManager.getUndoTokens(),
                    playerInventory = shopManager.getInventory(),
                    canUndo = shopManager.getUndoTokens() > 0
                )
            }
            syncCloudProfileNow()
        } else {
            hapticManager.vibrateSoftReject()
        }
    }

    fun onCardPressed(cardId: Int) {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory) return
        val cardIndex = state.tableau.indexOfFirst { it.id == cardId }
        if (cardIndex == -1) return
        val card = state.tableau[cardIndex]
        if (card.isRemoved) return
        if (TriPeaksEngine.isCardExposed(cardIndex, state.tableau)) {
            hapticManager.vibrateCardPress()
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

        if (state.tutorialState.isActive) {
            handleTutorialWhack(state, card, cardIndex, tapX, tapY)
            return
        }

        // Intercept clicks on cards with an active Obstacle overlay:
        // - Within 3s window: clears the obstacle without consuming the underlying card
        // - During 5s block: deflects the tap until the obstacle expires
        when (val obstacleOutcome = ObstacleCardManager.whackByCardId(state.activeObstacles, card.id)) {
            is ObstacleWhackOutcome.Cleared -> {
                applyObstacleCleared(obstacleOutcome.clearedObstacle, obstacleOutcome.remainingObstacles, tapX, tapY)
                return
            }
            is ObstacleWhackOutcome.Blocked -> {
                applyObstacleBlockedFeedback(obstacleOutcome.blockingObstacle, tapX, tapY)
                return
            }
            ObstacleWhackOutcome.NoObstacle -> Unit
        }

        // If card is locked under King Digsby's royal chains, deflect the attack without losing life!
        if (card.isLockedByBoss) {
            sessionTracker = sessionTracker.copy(
                firstActionTimestampMs = sessionTracker.firstActionTimestampMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                lockedDeflections = sessionTracker.lockedDeflections + 1
            )
            triggerMalletSwing(tapX, tapY)
            soundManager.playMismatch()
            hapticManager.vibrateCardDeflect()
            showEffect("⛓️ LOCKED BY THE KING! (Stun King to unlock)", tapX, tapY)
            return
        }

        // First move triggers the timer countdown!
        startTimerIfNeeded()

        // Trigger Mallet swing visual at tap location
        triggerMalletSwing(tapX, tapY)

        val actionTimestamp = System.currentTimeMillis()
        val isWildMallet = state.isGoldenMalletActive
        val matches = isWildMallet || card.canMatchWith(state.wasteCard)

        if (!matches) {
            // Push snapshot so Undo can restore the lost life if desired!
            pushSnapshot()

            sessionTracker = sessionTracker.copy(
                firstActionTimestampMs = sessionTracker.firstActionTimestampMs.takeIf { it > 0L } ?: actionTimestamp,
                misWhackAttempts = sessionTracker.misWhackAttempts + 1
            )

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
                    comboMilestoneEvent = null,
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

        val newStreak = state.streak + 1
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

        // Handle Special Cards with distinct tactile signatures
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
                hapticManager.vibrateJokerWild()
                val bonus = (300 * difficultyMultiplier).toInt()
                pointsEarned += bonus
                effectText = if (newStreak >= 2) "★ WILD JOKER! (${streakMultiplier}x) +$pointsEarned" else "★ WILD JOKER! +$pointsEarned"
            }
            SpecialCardType.GOLDEN_MOLE -> {
                isGolden = true
                soundManager.playGoldenBonus()
                hapticManager.vibrateGoldenMole()
                val bonus = (500 * difficultyMultiplier).toInt()
                pointsEarned += bonus
                effectText = if (newStreak >= 2) "✦ GOLDEN! (${streakMultiplier}x) +$pointsEarned" else "✦ GOLDEN MOLE! +$pointsEarned"
            }
            SpecialCardType.NONE -> {
                hapticManager.vibrateWhack()
                if (newStreak >= 2) {
                    effectText = "🔥 ${streakMultiplier}x COMBO! +$pointsEarned"
                }
            }
        }

        if (newStreak > 1) {
            hapticManager.vibrateStreak(newStreak)
        }

        val isMilestone5 = newStreak == 5
        val isMilestone10 = newStreak == 10

        if (isMilestone10 && card.specialType == SpecialCardType.NONE) {
            effectText = "👑 10-CARD MAX COMBO! +$pointsEarned"
        } else if (isMilestone5 && card.specialType == SpecialCardType.NONE) {
            effectText = "⚡ 5-CARD COMBO FRENZY! +$pointsEarned"
        }

        // First Whack of the Day cumulative coin multiplier reward
        val firstWhackAward = dailyLoginStreakManager.claimFirstWhackBonusIfEligible()
        if (firstWhackAward != null) {
            shopManager.addCoins(firstWhackAward.coinsAwarded)
            soundManager.playCoinReward()
            emitParticleBurst(tapX, tapY - 24f, ParticleType.COMBO_EMBER, 16)
            effectText = "🔥 ${firstWhackAward.multiplier}x DAY ${firstWhackAward.consecutiveDays} WHACK! +${firstWhackAward.coinsAwarded} 🪙 • $effectText"
        }

        showEffect(
            text = effectText,
            x = tapX,
            y = tapY,
            isBomb = isBomb,
            isJoker = isJoker,
            isGolden = isGolden || isMilestone10 || firstWhackAward != null,
            streakMultiplier = if (newStreak >= 2) streakMultiplier else 1
        )

        // Trigger tactile particle bursts for card whacks, high combo embers, and 5/10-card streak milestones
        val burstType = when {
            isBomb -> ParticleType.BOMB_EXPLOSION
            isJoker -> ParticleType.JOKER_MAGIC
            isMilestone10 -> ParticleType.COMBO_MILESTONE_10
            isMilestone5 -> ParticleType.COMBO_MILESTONE_5
            newStreak >= 3 -> ParticleType.COMBO_EMBER
            else -> ParticleType.CARD_SPARK
        }
        val countMod = when {
            isMilestone10 -> 14
            isMilestone5 -> 10
            newStreak >= 3 -> (newStreak - 3) * 6
            else -> 0
        }
        emitParticleBurst(tapX, tapY, burstType, countMod)

        // Dedicated screen-wide milestone burst + chime + state event on 5-card and 10-card combo streaks
        if (isMilestone5 || isMilestone10) {
            val milestoneType = if (isMilestone10) {
                ParticleType.COMBO_MILESTONE_10
            } else {
                ParticleType.COMBO_MILESTONE_5
            }
            emitCelebrationParticleBurst(milestoneType, countModifier = if (isMilestone10) 12 else 6)
            if (isMilestone10) {
                soundManager.playVictoryFanfare()
                hapticManager.vibrateVictory()
            } else {
                soundManager.playPeakCleared()
                hapticManager.vibrateStreak(5)
            }
            val milestoneEvent = ComboMilestoneEvent(streak = newStreak, id = ++comboMilestoneCounter)
            _uiState.update { it.copy(comboMilestoneEvent = milestoneEvent) }
            comboMilestoneJob?.cancel()
            comboMilestoneJob = viewModelScope.launch {
                delay(if (isMilestone10) 2200L else 1800L)
                _uiState.update { current ->
                    if (current.comboMilestoneEvent?.id == milestoneEvent.id) {
                        current.copy(comboMilestoneEvent = null)
                    } else current
                }
            }
        }

        // 3-streak and above triggers punchy screen shake and golden energy embers
        if (newStreak >= 3) {
            triggerScreenShake()
            if (isBomb || isJoker) {
                // Emit combo embers / milestone flare alongside special explosions for double visual reward
                val extraType = when {
                    isMilestone10 -> ParticleType.COMBO_MILESTONE_10
                    isMilestone5 -> ParticleType.COMBO_MILESTONE_5
                    else -> ParticleType.COMBO_EMBER
                }
                emitParticleBurst(tapX, tapY, extraType, countMod)
            }
        }

        // Remove cleared cards from tableau
        for (idx in cardsToClear) {
            if (idx in updatedTableau.indices) {
                val c = updatedTableau[idx]
                updatedTableau[idx] = c.copy(isRemoved = true, isPoppedUp = false)
            }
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
            hapticManager.vibrateCardFlip(newlyExposedCount)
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

        // Award +1 life when clearing a peak (up to difficulty max lives) and shatter royal locks
        val livesAfterPeak = if (bonusLifeAdded) {
            soundManager.playHeartGained()
            val freedCards = updatedTableau.map { c ->
                if (c.isLockedByBoss) c.copy(isLockedByBoss = false) else c
            }
            updatedTableau.clear()
            updatedTableau.addAll(freedCards)
            bossRushManager.setLockedCardsCount(0)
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
                hapticManager.vibrateBossStun()
                showEffect("⚡ BOSS STUNNED! 3s", tapX, tapY - 40f)
                // Stun shatters King Digsby's royal chains and cancels active telegraphs
                val freedCards = updatedTableau.map { c ->
                    if (c.isLockedByBoss || c.isTelegraphed) c.copy(isLockedByBoss = false, isTelegraphed = false) else c
                }
                updatedTableau.clear()
                updatedTableau.addAll(freedCards)
                bossRushManager.setLockedCardsCount(0)
            }

            if (isDefeated) {
                soundManager.playPeakCleared()
                soundManager.playCoinReward()
                hapticManager.vibrateVictory()
                triggerScreenShake()
                emitParticleBurst(tapX, tapY - 50f, ParticleType.PEAK_CONFETTI)

                // Free all cards upon boss defeat
                val freedCards = updatedTableau.map { c ->
                    c.copy(isLockedByBoss = false, isTelegraphed = false)
                }
                updatedTableau.clear()
                updatedTableau.addAll(freedCards)
                bossRushManager.setLockedCardsCount(0)

                val (nextBossState, hasMoreBosses) = bossRushManager.advanceStage()
                finalBossState = nextBossState
                if (!hasMoreBosses) {
                    bossVictory = true
                    persistedBossesDefeated += 1
                    prefs.edit().putInt(KEY_BOSSES_DEFEATED, persistedBossesDefeated).apply()
                    shopManager.addCoins(1000)
                    showEffect("👑 MOLE KING DETHRONED! +1,000 COINS!", 180f, 220f)
                } else {
                    showEffect("💀 BOSS DEFEATED! NEXT STAGE!", 180f, 220f)
                    triggerBossEncounterIntro(nextBossState.stage)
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

        // Record session performance telemetry for Game Session Report
        sessionTracker = sessionTracker.copy(
            firstActionTimestampMs = sessionTracker.firstActionTimestampMs.takeIf { it > 0L } ?: now,
            validWhackActions = sessionTracker.validWhackActions + 1,
            totalMolesCleared = sessionTracker.totalMolesCleared + cardsToClear.size,
            streakWhacks = sessionTracker.streakWhacks + if (newStreak >= 2) 1 else 0,
            bombsDetonated = sessionTracker.bombsDetonated + if (isBomb) 1 else 0,
            jokersOrWildsUsed = sessionTracker.jokersOrWildsUsed + if (isJoker || isWildMallet) 1 else 0,
            totalWeightedMultiplier = sessionTracker.totalWeightedMultiplier + streakMultiplier,
            whackTimestampsMs = sessionTracker.whackTimestampsMs + now
        )

        // Record encountered mole species in Bestiary (whacked card, blasted cards, exposed cards, boss, and persona)
        for (idx in cardsToClear) {
            if (idx in currentTableau.indices) {
                moleBestiaryManager.recordCardTypeEncounter(currentTableau[idx].specialType)
            }
        }
        moleBestiaryManager.recordVisibleTableauEncounters(nextTableau)
        moleBestiaryManager.recordSkinEncounter(shopManager.getEquippedMoleSkin())
        if (state.gameMode == GameMode.BOSS_RUSH) {
            moleBestiaryManager.recordBossEncounter(finalBossState.stage)
        }
        val updatedBestiaryEntries = moleBestiaryManager.getEntries()
        val updatedDiscoveredCount = moleBestiaryManager.getDiscoveredCount()
        val updatedDailyStreakStatus = dailyLoginStreakManager.getStatus()

        // Track Daily Mission Log (3 randomized profile tasks/day synced to Firestore)
        val bombsClearedCount = cardsToClear.count { idx ->
            idx in currentTableau.indices && currentTableau[idx].specialType == SpecialCardType.BOMB
        }
        val goldenClearedCount = cardsToClear.count { idx ->
            idx in currentTableau.indices && currentTableau[idx].specialType == SpecialCardType.GOLDEN_MOLE
        }
        val peaksClearedDelta = (newlyClearedPeaks.size - state.clearedPeaks.size).coerceAtLeast(0)
        val missionLogDate = dailyMissionLogManager.getTodayDateStr()
        var missionLogChanged = false
        val newlyCompletedLogTasks = mutableListOf<DailyMissionLogEntry>()

        fun trackMissionLog(type: DailyMissionLogTaskType, amount: Int, isAbsolute: Boolean = false) {
            if (amount <= 0) return
            val (changed, completed) = dailyMissionLogManager.recordProgress(
                taskType = type,
                amount = amount,
                isAbsolute = isAbsolute,
                dateStr = missionLogDate
            )
            if (changed) missionLogChanged = true
            if (completed.isNotEmpty()) newlyCompletedLogTasks.addAll(completed)
        }

        trackMissionLog(DailyMissionLogTaskType.WHACK_TOTAL_MOLES, cardsToClear.size)
        trackMissionLog(DailyMissionLogTaskType.CLEAR_BOMB_MOLES, bombsClearedCount)
        trackMissionLog(DailyMissionLogTaskType.WHACK_GOLDEN_MOLES, goldenClearedCount)
        if (isJoker || isWildMallet) {
            trackMissionLog(DailyMissionLogTaskType.PLAY_JOKER_WILDS, 1)
        }
        trackMissionLog(DailyMissionLogTaskType.REACH_COMBO_STREAK, newStreak, isAbsolute = true)
        trackMissionLog(DailyMissionLogTaskType.CLEAR_PEAKS, peaksClearedDelta)
        if (isVictory) {
            trackMissionLog(DailyMissionLogTaskType.WIN_ROUNDS, 1)
        }
        if (newlyCompletedLogTasks.isNotEmpty()) {
            soundManager.playMissionCompleted()
            hapticManager.vibratePeak()
            showEffect("📜 MISSION LOG READY: ${newlyCompletedLogTasks.first().title}!", tapX, tapY - 36f, isGolden = true)
        }
        val updatedMissionLog = dailyMissionLogManager.getDailyMissionLog(missionLogDate)

        val currentCoins = shopManager.getCoins()
        val dailyCompletedCount = dailyChallengeManager.getTotalCompleted()
        val newlyUnlockedAchievements = achievementManager.recordGameplayProgress(
            molesDelta = cardsToClear.size,
            scoreDelta = pointsEarned + peakBonus,
            maxStreakCandidate = newStreak,
            bombsDelta = if (isBomb) 1 else 0,
            highScore = newHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        if (newlyUnlockedAchievements.isNotEmpty()) {
            soundManager.playMissionCompleted()
            hapticManager.vibratePeak()
            enqueueAchievementNotifications(newlyUnlockedAchievements)
        }
        val levelUpEvent = achievementManager.checkAndAdvanceCareerLevel(
            highScore = newHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val updatedCareerLevelInfo = achievementManager.getCareerLevelInfo(
            highScore = newHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val updatedAchievements = achievementManager.getAchievements(
            highScore = newHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val updatedCareerStats = achievementManager.getCareerStats(
            highScore = newHighScore,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val updatedMilestones = dailyChallengeManager.getAllProfileMilestones(
            coins = currentCoins,
            bossesDefeated = persistedBossesDefeated
        )
        val removedCardIdsAfterWhack = nextTableau.asSequence()
            .filter { it.isRemoved }
            .map { it.id }
            .toSet()
        _uiState.update { current ->
            current.copy(
                currentMusicTrack = if (isVictory) MusicTrack.VICTORY else current.currentMusicTrack,
                tableau = nextTableau,
                activeObstacles = if (isVictory) {
                    emptyList()
                } else {
                    current.activeObstacles.filterNot { it.targetCardId in removedCardIdsAfterWhack }
                },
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
                bestDailyStreak = dailyChallengeManager.getBestStreak(),
                totalDailyCompleted = dailyCompletedCount,
                totalBossesDefeated = persistedBossesDefeated,
                trophyMilestones = updatedMilestones,
                achievements = updatedAchievements,
                careerStats = updatedCareerStats,
                careerLevelInfo = updatedCareerLevelInfo,
                unclaimedAchievementsCount = updatedAchievements.count { it.isReadyToClaim },
                isDailyCompletedToday = dailyChallengeManager.isTodayCompleted(),
                hintedCardId = null,
                dailyMissions = dailyMissionManager.getDailyMissions(),
                playerCoins = currentCoins,
                playerInventory = shopManager.getInventory(),
                unclaimedMissionsCount = dailyMissionManager.getUnclaimedCount(),
                bossState = finalBossState,
                dailyStreakBonusStatus = updatedDailyStreakStatus,
                bestiaryEntries = updatedBestiaryEntries,
                discoveredMolesCount = updatedDiscoveredCount,
                dailyMissionLog = updatedMissionLog,
                dailyMissionLogDate = missionLogDate,
                unclaimedMissionLogCount = updatedMissionLog.count { it.isReadyToClaim }
            )
        }
        if (levelUpEvent != null) {
            triggerCareerLevelUpCelebration(levelUpEvent)
        }
        if (isVictory) {
            recordSessionCompletion(isVictory = true)
        } else if (newlyUnlockedAchievements.isNotEmpty() || levelUpEvent != null || firstWhackAward != null || missionLogChanged) {
            syncCloudProfileNow()
        }
    }

    fun drawStock() {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory) return

        if (state.tutorialState.isActive) {
            handleTutorialStockDraw(state)
            return
        }

        startTimerIfNeeded()

        if (state.stock.isNotEmpty()) {
            pushSnapshot()

            val nowMs = System.currentTimeMillis()
            sessionTracker = sessionTracker.copy(
                firstActionTimestampMs = sessionTracker.firstActionTimestampMs.takeIf { it > 0L } ?: nowMs,
                stockDraws = sessionTracker.stockDraws + 1
            )

            val drawnCard = state.stock.first().copy(isFaceUp = true)
            val remainingStock = state.stock.drop(1)

            soundManager.playCardDraw()
            hapticManager.vibrateStockDraw()

            _uiState.update { current ->
                current.copy(
                    stock = remainingStock,
                    wasteCard = drawnCard,
                    wasteHistory = current.wasteHistory + drawnCard,
                    streak = 0,
                    comboMilestoneEvent = null,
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
                hapticManager.vibrateStockRedeal()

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
            hapticManager.vibrateHeartLost()
            val newLives = (state.lives - 1).coerceAtLeast(0)
            if (newLives <= 0) {
                _uiState.update { it.copy(lives = 0, isGameOver = true, isOutOfLives = true) }
                recordSessionCompletion(isVictory = false)
            } else {
                _uiState.update { it.copy(lives = newLives) }
            }
        } else {
            hapticManager.vibrateSoftReject()
        }
    }

    fun activateGoldenMallet() {
        val state = _uiState.value
        if (state.tutorialState.isActive) {
            handleTutorialWildActivation(state)
            return
        }
        if (state.isGoldenMalletActive) return

        if (state.powerMeter >= 100) {
            soundManager.playWildPowerUp()
            hapticManager.vibratePowerUpWild()
            _uiState.update { it.copy(isGoldenMalletActive = true) }
        } else if (shopManager.consumeWildCard()) {
            soundManager.playWildPowerUp()
            hapticManager.vibratePowerUpWild()
            showEffect("★ WILD CARD ACTIVATED!", 180f, 320f)
            _uiState.update {
                it.copy(
                    isGoldenMalletActive = true,
                    powerMeter = 100,
                    wildCardsInventory = shopManager.getWildCards(),
                    playerInventory = shopManager.getInventory()
                )
            }
            syncCloudProfileNow()
        } else {
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            showEffect("CHARGE MALLET OR GET IN SHOP 🛒", 180f, 320f)
        }
    }

    fun peekNextStockCard() {
        val state = _uiState.value
        if (state.tutorialState.isActive) {
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            setTutorialNudge("Follow the highlighted guide — Peek isn't needed for this lesson.")
            return
        }
        if (state.stock.isEmpty()) {
            hapticManager.vibrateSoftReject()
            return
        }

        if (state.peekMeter >= 100) {
            peekJob?.cancel()
            val nextCard = state.stock.first()
            soundManager.playPeek()
            hapticManager.vibratePowerUpPeek()
            _uiState.update { it.copy(peekedCard = nextCard, peekMeter = 0) }
            peekJob = viewModelScope.launch {
                delay(5000)
                _uiState.update { it.copy(peekedCard = null) }
            }
        } else if (shopManager.consumePeekToken()) {
            peekJob?.cancel()
            val nextCard = state.stock.first()
            soundManager.playPeek()
            hapticManager.vibratePowerUpPeek()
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
            syncCloudProfileNow()
        } else {
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            showEffect("NEED PEEKS! VISIT SHOP 👁️", 180f, 320f)
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.isGameOver || state.isVictory) return
        if (state.tutorialState.isActive) {
            hapticManager.vibratePowerUpHint()
            setTutorialNudge(state.tutorialState.step.instruction)
            return
        }

        startTimerIfNeeded()

        val validIndices = state.tableau.indices.filter {
            TriPeaksEngine.isCardExposed(it, state.tableau) &&
                    !state.tableau[it].isRemoved &&
                    !ObstacleCardManager.isCardBlocked(state.activeObstacles, state.tableau[it].id) &&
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
            hapticManager.vibratePowerUpHint()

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
            hapticManager.vibrateSoftReject()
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

    fun triggerScreenShake() {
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

    fun emitParticleBurst(x: Float, y: Float, type: ParticleType, countModifier: Int = 0) {
        val burst = ParticleFactory.createBurst(
            id = ++particleBurstIdCounter,
            x = x,
            y = y,
            type = type,
            countModifier = countModifier
        )
        _uiState.update { current ->
            val updated = (current.activeParticleBursts + burst).takeLast(6)
            current.copy(activeParticleBursts = updated)
        }
    }

    fun emitCelebrationParticleBurst(
        type: ParticleType,
        x: Float = -1f,
        y: Float = -1f,
        countModifier: Int = 0
    ) {
        val useAnchor = x < 0f || y < 0f
        val anchorY = when (type) {
            ParticleType.LEVEL_UP -> 0.24f
            ParticleType.COMBO_MILESTONE_5, ParticleType.COMBO_MILESTONE_10 -> 0.21f
            else -> 0.16f
        }
        val burst = ParticleFactory.createBurst(
            id = ++particleBurstIdCounter,
            x = if (useAnchor) 540f else x,
            y = if (useAnchor) 320f else y,
            type = type,
            countModifier = countModifier,
            useCanvasAnchor = useAnchor,
            anchorXFraction = 0.5f,
            anchorYFraction = anchorY
        )
        _uiState.update { current ->
            val updated = (current.activeCelebrationBursts + burst).takeLast(6)
            current.copy(activeCelebrationBursts = updated)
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

    fun toggle3DGraphics() {
        val next = !_uiState.value.is3DGraphicsEnabled
        prefs.edit().putBoolean(KEY_3D_GRAPHICS_ENABLED, next).apply()
        hapticManager.vibrateCardSelect()
        soundManager.playMolePop()
        _uiState.update { it.copy(is3DGraphicsEnabled = next) }
    }

    private fun startWeatherAutoCycle() {
        weatherCycleJob?.cancel()
        weatherCycleJob = viewModelScope.launch {
            while (true) {
                delay(45_000L)
                if (_uiState.value.weatherCycleMode == WeatherCycleMode.AUTO_CYCLE) {
                    advanceWeatherTheme()
                }
            }
        }
    }

    fun setWeatherCycleMode(mode: WeatherCycleMode) {
        prefs.edit().putString(KEY_WEATHER_CYCLE_MODE, mode.name).apply()
        hapticManager.vibrateCardSelect()
        soundManager.playCardDraw()
        _uiState.update { it.copy(weatherCycleMode = mode) }
        if (mode == WeatherCycleMode.AUTO_CYCLE) {
            startWeatherAutoCycle()
        } else {
            weatherCycleJob?.cancel()
            weatherCycleJob = null
        }
    }

    fun selectWeatherTheme(theme: TimeOfDayTheme) {
        weatherCycleJob?.cancel()
        weatherCycleJob = null
        prefs.edit()
            .putString(KEY_WEATHER_CYCLE_MODE, WeatherCycleMode.MANUAL.name)
            .putString(KEY_WEATHER_THEME, theme.name)
            .apply()
        hapticManager.vibrateCardSelect()
        soundManager.playCardDraw()
        _uiState.update {
            it.copy(
                weatherCycleMode = WeatherCycleMode.MANUAL,
                currentWeatherTheme = theme
            )
        }
    }

    fun advanceWeatherTheme() {
        val nextTheme = _uiState.value.currentWeatherTheme.next()
        prefs.edit().putString(KEY_WEATHER_THEME, nextTheme.name).apply()
        _uiState.update { it.copy(currentWeatherTheme = nextTheme) }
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
        val current = _uiState.value
        val shouldAutoStart = current.isInitialModeSelectOpen &&
            !current.hasCompletedTutorial &&
            !hasAutoTriggeredTutorial
        if (shouldAutoStart) {
            hasAutoTriggeredTutorial = true
            startGuidedTutorial(
                isReplay = false,
                returnToMode = current.gameMode,
                returnToDifficulty = current.difficulty
            )
        } else {
            recordBestiaryEncountersForActiveGame(
                mode = current.gameMode,
                tableau = current.tableau,
                bossStage = if (current.gameMode == GameMode.BOSS_RUSH) current.bossState.stage else null
            )
            _uiState.update { it.copy(showModeSelectDialog = false, isInitialModeSelectOpen = false) }
        }
    }

    fun startGuidedTutorial(
        isReplay: Boolean = _uiState.value.hasCompletedTutorial,
        returnToMode: GameMode = _uiState.value.gameMode,
        returnToDifficulty: Difficulty = _uiState.value.difficulty
    ) {
        hasAutoTriggeredTutorial = true
        timerJob?.cancel()
        molePopJob?.cancel()
        peekJob?.cancel()
        bossAttackJob?.cancel()
        undoStack.clear()
        recentWhackTimestamps.clear()

        val lessonDeal = TutorialEngine.buildLessonDeal()
        _uiState.update { current ->
            current.copy(
                tableau = lessonDeal.tableau,
                wasteCard = lessonDeal.wasteCard,
                stock = lessonDeal.stock,
                wasteHistory = listOf(lessonDeal.wasteCard),
                score = 0,
                streak = 0,
                maxStreak = 0,
                molesWhacked = 0,
                gameMode = returnToMode,
                difficulty = returnToDifficulty,
                lives = returnToDifficulty.initialLives,
                maxLives = returnToDifficulty.initialLives,
                timeRemaining = returnToDifficulty.timeLimitSec,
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
                reDealsRemaining = 0,
                canUndo = false,
                showRulesDialog = false,
                showModeSelectDialog = false,
                isInitialModeSelectOpen = false,
                showDifficultyDialog = false,
                showHighScoresDialog = false,
                showCalendarDialog = false,
                showDailyMissionsDialog = false,
                showSettingsDialog = false,
                showAudioSettingsDialog = false,
                showShopScreen = false,
                isBossIntroTransitionActive = false,
                hintedCardId = null,
                activeParticleBursts = emptyList(),
                tutorialState = TutorialUiState(
                    isActive = true,
                    step = TutorialStep.WHACK_PLUS_ONE,
                    targetCardId = TutorialStep.WHACK_PLUS_ONE.expectedCardId,
                    nudgeMessage = null,
                    returnMode = returnToMode,
                    returnDifficulty = returnToDifficulty,
                    isReplay = isReplay,
                    rewardCoinsAwarded = 0
                )
            )
        }
        musicManager.playMenuTheme()
        soundManager.playMolePop()
        hapticManager.vibrateCardSelect()
    }

    fun skipTutorial() {
        val current = _uiState.value
        val returnMode = current.tutorialState.returnMode
        val returnDiff = current.tutorialState.returnDifficulty
        markTutorialCompletedFlag()
        hapticManager.vibrateCardSelect()
        startNewGame(returnMode, returnDiff)
    }

    fun finishTutorialAndPlay() {
        val current = _uiState.value
        val returnMode = current.tutorialState.returnMode
        val returnDiff = current.tutorialState.returnDifficulty
        markTutorialCompletedFlag()
        hapticManager.vibrateVictory()
        startNewGame(returnMode, returnDiff)
    }

    fun replayTutorial() {
        val current = _uiState.value
        startGuidedTutorial(
            isReplay = true,
            returnToMode = current.tutorialState.returnMode,
            returnToDifficulty = current.tutorialState.returnDifficulty
        )
    }

    private fun markTutorialCompletedFlag() {
        prefs.edit().putBoolean(KEY_TUTORIAL_COMPLETED, true).apply()
        _uiState.update { it.copy(hasCompletedTutorial = true) }
    }

    private fun setTutorialNudge(message: String) {
        _uiState.update { current ->
            if (!current.tutorialState.isActive) return@update current
            current.copy(
                tutorialState = current.tutorialState.copy(nudgeMessage = message)
            )
        }
    }

    private fun handleTutorialWhack(
        state: GameUiState,
        card: GameCard,
        cardIndex: Int,
        tapX: Float,
        tapY: Float
    ) {
        val tut = state.tutorialState
        val step = tut.step
        if (step == TutorialStep.COMPLETED) return

        val expectedCardId = tut.targetCardId
        if (step.highlightTarget != TutorialHighlightTarget.TABLEAU_CARD || card.id != expectedCardId) {
            triggerMalletSwing(tapX, tapY)
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            val nudge = when (step) {
                TutorialStep.DRAW_STOCK -> "Tap the glowing Stock Pile at the bottom left to draw!"
                TutorialStep.ACTIVATE_WILD -> "Tap the glowing Wild Card button in the bottom tray first!"
                else -> "Tap the pulsing card marked 👆 WHACK! — no hearts lost during practice."
            }
            showEffect("👆 FOLLOW GUIDE!", tapX, tapY)
            setTutorialNudge(nudge)
            return
        }

        // Expected tutorial whack matched!
        triggerMalletSwing(tapX, tapY)
        soundManager.playWhack()

        val newStreak = state.streak + 1
        val streakMultiplier = newStreak.coerceAtMost(10)
        val rawBase = 100 * streakMultiplier
        var pointsEarned = rawBase

        soundManager.playStreak(newStreak)

        val currentTableau = state.tableau
        val updatedTableau = currentTableau.toMutableList()
        val cardsToClear = mutableListOf(cardIndex)

        var isBomb = false
        var isGolden = false
        var effectText = "WHACK! +$pointsEarned"

        when (card.specialType) {
            SpecialCardType.BOMB -> {
                isBomb = true
                soundManager.playExplosion()
                hapticManager.vibrateExplosion()
                triggerScreenShake()
                val blastIndices = TriPeaksEngine.getBombBlastRadiusIndices(cardIndex, currentTableau)
                cardsToClear.addAll(blastIndices)
                val bonus = 300 + blastIndices.size * 200
                pointsEarned += bonus
                effectText = "💥 BOOM! BLAST! +$pointsEarned"
            }
            SpecialCardType.GOLDEN_MOLE -> {
                isGolden = true
                soundManager.playGoldenBonus()
                hapticManager.vibrateGoldenMole()
                pointsEarned += 500
                effectText = "✦ GOLDEN MOLE! +$pointsEarned"
            }
            else -> {
                hapticManager.vibrateWhack()
                if (newStreak >= 2) {
                    effectText = "🔥 ${streakMultiplier}x COMBO! +$pointsEarned"
                }
            }
        }

        if (newStreak > 1) {
            hapticManager.vibrateStreak(newStreak)
        }

        showEffect(
            text = effectText,
            x = tapX,
            y = tapY,
            isBomb = isBomb,
            isGolden = isGolden,
            streakMultiplier = if (newStreak >= 2) streakMultiplier else 1
        )
        emitParticleBurst(
            x = tapX,
            y = tapY,
            type = if (isBomb) ParticleType.BOMB_EXPLOSION else ParticleType.CARD_SPARK
        )

        for (idx in cardsToClear) {
            if (idx in updatedTableau.indices) {
                updatedTableau[idx] = updatedTableau[idx].copy(isRemoved = true, isPoppedUp = false)
            }
        }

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
            hapticManager.vibrateCardFlip(newlyExposedCount)
        }

        val isWildMallet = state.isGoldenMalletActive
        val powerGain = if (isGolden) 100 else 25
        val newPowerMeter = if (isWildMallet) 0 else (state.powerMeter + powerGain).coerceIn(0, 100)
        val newWasteCard = card.copy(isFaceUp = true)

        val nextStep = TutorialEngine.nextStepAfterWhack(step)
        var rewardAwarded = tut.rewardCoinsAwarded
        var hasClaimedRewardNow = state.hasClaimedTutorialReward
        var completedNow = state.hasCompletedTutorial

        if (nextStep == TutorialStep.COMPLETED) {
            soundManager.playVictory()
            hapticManager.vibrateVictory()
            emitParticleBurst(tapX, tapY - 24f, ParticleType.PEAK_CONFETTI)
            completedNow = true
            prefs.edit().putBoolean(KEY_TUTORIAL_COMPLETED, true).apply()
            if (!state.hasClaimedTutorialReward) {
                shopManager.addCoins(TutorialEngine.GRADUATION_COIN_REWARD)
                prefs.edit().putBoolean(KEY_TUTORIAL_REWARD_CLAIMED, true).apply()
                rewardAwarded = TutorialEngine.GRADUATION_COIN_REWARD
                hasClaimedRewardNow = true
                soundManager.playCoinReward()
            }
        }

        val currentCoins = shopManager.getCoins()
        val updatedMilestones = dailyChallengeManager.getAllProfileMilestones(
            coins = currentCoins,
            bossesDefeated = persistedBossesDefeated
        )
        _uiState.update { current ->
            current.copy(
                tableau = updatedTableau,
                wasteCard = newWasteCard,
                wasteHistory = current.wasteHistory + newWasteCard,
                score = current.score + pointsEarned,
                streak = newStreak,
                maxStreak = maxOf(current.maxStreak, newStreak),
                molesWhacked = current.molesWhacked + cardsToClear.size,
                powerMeter = newPowerMeter,
                isGoldenMalletActive = false,
                isVictory = false,
                playerCoins = currentCoins,
                playerInventory = shopManager.getInventory(),
                trophyMilestones = updatedMilestones,
                hasCompletedTutorial = completedNow,
                hasClaimedTutorialReward = hasClaimedRewardNow,
                tutorialState = tut.copy(
                    step = nextStep,
                    targetCardId = nextStep.expectedCardId,
                    nudgeMessage = null,
                    rewardCoinsAwarded = rewardAwarded
                )
            )
        }
        if (rewardAwarded > 0) {
            syncCloudProfileNow()
        }
    }

    private fun handleTutorialStockDraw(state: GameUiState) {
        val tut = state.tutorialState
        if (tut.step != TutorialStep.DRAW_STOCK || state.stock.isEmpty()) {
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            val nudge = when (tut.step) {
                TutorialStep.ACTIVATE_WILD -> "Tap the glowing Wild Card button next!"
                TutorialStep.COMPLETED -> "Tutorial complete!"
                else -> "Tap the glowing card on the board instead of drawing!"
            }
            setTutorialNudge(nudge)
            return
        }

        val drawnCard = state.stock.first().copy(isFaceUp = true)
        val remainingStock = state.stock.drop(1)
        soundManager.playCardDraw()
        hapticManager.vibrateStockDraw()

        val nextStep = TutorialEngine.nextStepAfterStockDraw(tut.step)
        _uiState.update { current ->
            current.copy(
                stock = remainingStock,
                wasteCard = drawnCard,
                wasteHistory = current.wasteHistory + drawnCard,
                streak = 0,
                peekedCard = null,
                tutorialState = tut.copy(
                    step = nextStep,
                    targetCardId = nextStep.expectedCardId,
                    nudgeMessage = null
                )
            )
        }
    }

    private fun handleTutorialWildActivation(state: GameUiState) {
        val tut = state.tutorialState
        if (tut.step != TutorialStep.ACTIVATE_WILD || state.powerMeter < 100) {
            soundManager.playMismatch()
            hapticManager.vibrateSoftReject()
            val nudge = when (tut.step) {
                TutorialStep.WHACK_ANY_WITH_WILD -> "Wild Mallet is armed! Tap 2♦ on the right side of the board!"
                TutorialStep.COMPLETED -> "Tutorial complete!"
                else -> "Follow the highlighted step first to charge the Wild Mallet!"
            }
            setTutorialNudge(nudge)
            return
        }

        soundManager.playWildPowerUp()
        hapticManager.vibratePowerUpWild()
        showEffect("★ WILD MALLET ARMED!", 180f, 320f)
        val nextStep = TutorialEngine.nextStepAfterWildActivated(tut.step)
        _uiState.update { current ->
            current.copy(
                isGoldenMalletActive = true,
                tutorialState = tut.copy(
                    step = nextStep,
                    targetCardId = nextStep.expectedCardId,
                    nudgeMessage = null
                )
            )
        }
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
        startNewGameInternal(
            mode = GameMode.DAILY_CHALLENGE,
            difficulty = _uiState.value.difficulty,
            recordBestiaryEncounters = true
        )
    }

    // ==================== FRIEND CHALLENGE & DEEP-LINKING ====================

    fun openFriendChallengeDialog(
        initialTab: FriendChallengeTab = FriendChallengeTab.CREATE_SHARE
    ) {
        val currentState = _uiState.value
        val todayBest = maxOf(
            dailyChallengeManager.getDailyBestScore(),
            currentState.lastDailyChallengeBestScore,
            if (currentState.gameMode == GameMode.DAILY_CHALLENGE) currentState.score else 0
        )
        _uiState.update {
            it.copy(
                showFriendChallengeDialog = true,
                friendChallengeInitialTab = initialTab,
                challengeErrorMessage = null,
                lastDailyChallengeBestScore = todayBest
            )
        }
        currentState.viewedFriendChallenge?.let { viewed ->
            observeViewedChallengeAttempts(viewed.challengeCode)
        }
    }

    fun closeFriendChallengeDialog() {
        viewedChallengeAttemptsJob?.cancel()
        _uiState.update {
            it.copy(
                showFriendChallengeDialog = false,
                isChallengeLoading = false,
                challengeErrorMessage = null
            )
        }
    }

    fun updateChallengeInputCode(raw: String) {
        _uiState.update {
            it.copy(
                challengeInputCode = raw,
                challengeErrorMessage = null
            )
        }
    }

    fun publishDailyFriendChallenge(customTargetScore: Int? = null) {
        val uid = getAuthenticatedUidSafe()
        if (uid == null) {
            _uiState.update {
                it.copy(
                    challengeErrorMessage = "Sign in with Google to publish and share friend challenges in the cloud."
                )
            }
            return
        }
        val state = _uiState.value
        val todayDate = dailyChallengeManager.getTodayDateStr()
        val difficulty = state.difficulty
        val layoutSeed = dailyChallengeManager.getDailyLayoutSeed(todayDate, difficulty)
        val layoutName = dailyChallengeManager.getTodayLayoutName()
        val targetScore = (customTargetScore ?: maxOf(
            state.lastDailyChallengeBestScore,
            dailyChallengeManager.getDailyBestScore(todayDate),
            if (state.gameMode == GameMode.DAILY_CHALLENGE) state.score else 0
        )).coerceAtLeast(0)

        _uiState.update { it.copy(isChallengeLoading = true, challengeErrorMessage = null) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val published = whackAPeakRepository.publishFriendChallenge(
                    creatorName = getAuthenticatedDisplayNameSafe(),
                    creatorAvatar = currentAvatar,
                    layoutSeed = layoutSeed,
                    layoutName = layoutName,
                    dailyDate = todayDate,
                    difficulty = difficulty.name,
                    targetScore = targetScore.toLong()
                )
                _uiState.update { current ->
                    val mergedMine = (listOf(published) + current.myCreatedChallenges)
                        .distinctBy { it.challengeCode }
                    current.copy(
                        viewedFriendChallenge = published,
                        myCreatedChallenges = mergedMine,
                        isChallengeLoading = false,
                        challengeErrorMessage = null
                    )
                }
                observeViewedChallengeAttempts(published.challengeCode)
                soundManager.playCoinReward()
                hapticManager.vibrateStreak()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isChallengeLoading = false,
                        challengeErrorMessage = e.message ?: "Failed to publish challenge."
                    )
                }
            }
        }
    }

    fun lookupFriendChallenge(rawCodeOrLink: String) {
        val normalized = ChallengeDeepLinkHelper.extractChallengeCode(rawCodeOrLink)
        if (normalized == null) {
            _uiState.update {
                it.copy(
                    challengeErrorMessage = "Enter a valid challenge code or deep-link (e.g. PEAK-A1B2C3)."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                challengeInputCode = normalized,
                challengeErrorMessage = null
            )
        }
        if (getAuthenticatedUidSafe() == null) {
            _uiState.update {
                it.copy(
                    challengeErrorMessage = "Sign in with Google to load and compete in friend challenges."
                )
            }
            return
        }
        _uiState.update { it.copy(isChallengeLoading = true, challengeErrorMessage = null) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val found = whackAPeakRepository.fetchFriendChallenge(normalized)
                if (found != null) {
                    _uiState.update {
                        it.copy(
                            viewedFriendChallenge = found,
                            isChallengeLoading = false,
                            challengeErrorMessage = null
                        )
                    }
                    observeViewedChallengeAttempts(found.challengeCode)
                } else {
                    _uiState.update {
                        it.copy(
                            viewedFriendChallenge = null,
                            viewedChallengeAttempts = emptyList(),
                            isChallengeLoading = false,
                            challengeErrorMessage = "No challenge found for code $normalized."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isChallengeLoading = false,
                        challengeErrorMessage = e.message ?: "Could not load friend challenge."
                    )
                }
            }
        }
    }

    fun selectMyChallenge(challenge: FriendChallenge) {
        _uiState.update {
            it.copy(
                viewedFriendChallenge = challenge,
                challengeErrorMessage = null
            )
        }
        observeViewedChallengeAttempts(challenge.challengeCode)
    }

    private fun observeViewedChallengeAttempts(challengeCode: String) {
        getAuthenticatedUidSafe() ?: return
        viewedChallengeAttemptsJob?.cancel()
        viewedChallengeAttemptsJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                whackAPeakRepository.observeChallengeAttempts(challengeCode).collect { attempts ->
                    _uiState.update { it.copy(viewedChallengeAttempts = attempts) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("CloudSync", "Challenge attempts stream: ${e.message}")
            }
        }
    }

    fun acceptFriendChallenge(challenge: FriendChallenge) {
        viewedChallengeAttemptsJob?.cancel()
        val targetDifficulty = Difficulty.entries.firstOrNull {
            it.name.equals(challenge.difficulty, ignoreCase = true)
        } ?: Difficulty.MEDIUM

        _uiState.update {
            it.copy(
                showFriendChallengeDialog = false,
                showCalendarDialog = false,
                showModeSelectDialog = false,
                isInitialModeSelectOpen = false
            )
        }
        startNewGameInternal(
            mode = GameMode.DAILY_CHALLENGE,
            difficulty = targetDifficulty,
            recordBestiaryEncounters = true,
            seededLayoutSeed = challenge.layoutSeed.coerceAtLeast(1L),
            friendChallenge = challenge
        )
        showEffect("⚔️ DUEL: BEAT ${challenge.targetScore} PTS!", 180f, 260f, isGolden = true)
    }

    fun clearActiveFriendChallenge() {
        _uiState.update {
            it.copy(
                activeFriendChallenge = null,
                lastFriendAttemptSubmitted = null
            )
        }
    }

    fun handleIncomingDeepLink(uriString: String) {
        val code = ChallengeDeepLinkHelper.extractChallengeCode(uriString) ?: return
        _uiState.update {
            it.copy(
                showFriendChallengeDialog = true,
                friendChallengeInitialTab = FriendChallengeTab.JOIN_DUEL,
                challengeInputCode = code,
                challengeErrorMessage = null
            )
        }
        if (getAuthenticatedUidSafe() != null) {
            lookupFriendChallenge(code)
        } else {
            _uiState.update {
                it.copy(
                    challengeErrorMessage = "Code $code ready! Sign in with Google to load your friend's board."
                )
            }
        }
    }

    // ==================== DAILY LUCKY SPIN WHEEL ====================

    fun openLuckySpinDialog() {
        _uiState.update {
            it.copy(
                showLuckySpinDialog = true,
                luckySpinStatus = luckySpinManager.getStatus()
            )
        }
    }

    fun closeLuckySpinDialog() {
        _uiState.update {
            it.copy(
                showLuckySpinDialog = false,
                isSpinningWheel = false
            )
        }
    }

    fun spinLuckyWheel(): LuckySpinResult? {
        if (_uiState.value.isSpinningWheel) return null
        val result = luckySpinManager.spinOnce() ?: return null
        val seg = result.segment

        if (seg.coinsAmount > 0) {
            shopManager.addCoins(seg.coinsAmount)
        }
        if (seg.wildCardsAmount > 0) {
            shopManager.addWildCards(seg.wildCardsAmount)
        }
        if (seg.undoTokensAmount > 0) {
            shopManager.addUndoTokens(seg.undoTokensAmount)
        }
        if (seg.peekTokensAmount > 0) {
            shopManager.addPeekTokens(seg.peekTokensAmount)
        }

        soundManager.playCardDraw()
        hapticManager.vibrateCardSelect()

        _uiState.update {
            it.copy(
                isSpinningWheel = true,
                luckySpinResult = result,
                luckySpinStatus = luckySpinManager.getStatus()
            )
        }
        refreshShopAndInventory()
        syncCloudProfileNow()
        return result
    }

    fun completeLuckySpinAnimation() {
        val result = _uiState.value.luckySpinResult
        _uiState.update { it.copy(isSpinningWheel = false) }
        if (result != null) {
            val seg = result.segment
            if (seg.isRare) {
                soundManager.playGoldenBonus()
                hapticManager.vibrateVictory()
                emitCelebrationParticleBurst(ParticleType.LEVEL_UP, countModifier = 12)
            } else {
                soundManager.playCoinReward()
                hapticManager.vibratePeak()
                emitCelebrationParticleBurst(ParticleType.COMBO_EMBER, countModifier = 10)
            }
            showEffect("🎡 ${seg.rewardHeadline()}", 180f, 260f, isGolden = true)
        }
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
        syncCloudProfileNow()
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
            refreshShopAndInventory()
            syncCloudProfileNow()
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
            syncCloudProfileNow()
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
            syncCloudProfileNow()
        } else {
            soundManager.playMismatch()
            showEffect("NEED MORE COINS! 🪙", 180f, 300f)
        }
    }

    fun refreshShopAndInventory() {
        val inv = shopManager.getInventory()
        val dailyStatus = dailyLoginRewardManager.getRewardStatus()
        val high = maxOf(persistedHighScore, _uiState.value.highScore)
        val dailyCompletedCount = dailyChallengeManager.getTotalCompleted()
        val updatedMilestones = dailyChallengeManager.getAllProfileMilestones(
            coins = inv.coins,
            bossesDefeated = persistedBossesDefeated
        )
        val evaluatedAchievements = achievementManager.getAchievements(
            highScore = high,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        val stats = achievementManager.getCareerStats(
            highScore = high,
            bossesDefeated = persistedBossesDefeated,
            dailyCompletedCount = dailyCompletedCount
        )
        _uiState.update {
            it.copy(
                playerInventory = inv,
                playerCoins = inv.coins,
                wildCardsInventory = inv.wildCards,
                undoTokensInventory = inv.undoTokens,
                peekTokensInventory = inv.peekTokens,
                canUndo = undoStack.isNotEmpty() || inv.undoTokens > 0,
                dailyLoginRewardStatus = dailyStatus,
                equippedCardDeck = shopManager.getEquippedDeck(),
                unlockedCardDecks = shopManager.getUnlockedDecks(),
                equippedMoleSkin = shopManager.getEquippedMoleSkin(),
                unlockedMoleSkins = shopManager.getUnlockedMoleSkins(),
                trophyMilestones = updatedMilestones,
                achievements = evaluatedAchievements,
                careerStats = stats,
                unclaimedAchievementsCount = evaluatedAchievements.count { badge -> badge.isReadyToClaim }
            )
        }
    }

    fun purchaseOrEquipDeck(deck: com.example.model.CardDeckTheme) {
        if (shopManager.isDeckUnlocked(deck.id)) {
            shopManager.equipDeck(deck)
            soundManager.playCardDraw()
            hapticManager.vibrateCardSelect()
            showEffect("🎨 EQUIPPED: ${deck.title}!", 180f, 300f)
            refreshShopAndInventory()
            syncCloudProfileNow()
        } else {
            if (shopManager.purchaseDeck(deck)) {
                soundManager.playGoldenBonus()
                hapticManager.vibratePeak()
                showEffect("✨ UNLOCKED & EQUIPPED: ${deck.title}!", 180f, 300f)
                refreshShopAndInventory()
                syncCloudProfileNow()
            } else {
                soundManager.playMismatch()
                showEffect("NEED MORE COINS! 🪙", 180f, 300f)
            }
        }
    }

    fun purchaseOrEquipMoleSkin(skin: com.example.model.MoleSkin) {
        if (shopManager.isMoleSkinUnlocked(skin.id)) {
            shopManager.equipMoleSkin(skin)
            soundManager.playCardDraw()
            hapticManager.vibrateCardSelect()
            showEffect("🎭 EQUIPPED: ${skin.title}!", 180f, 300f)
            refreshShopAndInventory()
            syncCloudProfileNow()
        } else {
            if (shopManager.purchaseMoleSkin(skin)) {
                soundManager.playGoldenBonus()
                hapticManager.vibratePeak()
                showEffect("✨ UNLOCKED & EQUIPPED: ${skin.title}!", 180f, 300f)
                emitParticleBurst(180f, 300f, ParticleType.COMBO_EMBER, 24)
                refreshShopAndInventory()
                syncCloudProfileNow()
            } else {
                soundManager.playMismatch()
                showEffect("NEED MORE COINS! 🪙", 180f, 300f)
            }
        }
    }

    fun claimDailyLoginReward() {
        val rewardSpec = dailyLoginRewardManager.claimTodayReward()
        if (rewardSpec != null) {
            shopManager.addCoins(rewardSpec.coins)
            // Bonus power-ups on specific days
            if (rewardSpec.bonus != null) {
                when {
                    rewardSpec.bonus.contains("Wild") -> shopManager.addWildCards(1)
                    rewardSpec.bonus.contains("Undo") -> shopManager.addUndoTokens(1)
                    rewardSpec.bonus.contains("Peek") -> shopManager.addPeekTokens(1)
                }
            }

            soundManager.playCoinReward()
            hapticManager.vibrateStreak()
            showEffect("🎁 CLAIMED DAY ${rewardSpec.day}: +${rewardSpec.coins} COINS!", 180f, 300f)

            // Refresh local inventory & trophy milestones before syncing to cloud
            refreshShopAndInventory()
            syncCloudProfileNow()
        } else {
            soundManager.playMismatch()
            showEffect("ALREADY CLAIMED TODAY! ⏰", 180f, 300f)
        }
    }

    fun purchaseMicrotransaction(activity: android.app.Activity?, pack: com.example.model.MicrotransactionPack) {
        billingManager.purchasePack(activity, pack)
    }

    fun onMicrotransactionSuccess(success: com.example.model.PurchaseResult.Success) {
        val pack = success.pack
        shopManager.deliverMicrotransactionPack(pack)
        refreshShopAndInventory()
        syncCloudProfileNow()
        soundManager.playGoldenBonus()
        soundManager.playVictory()
        hapticManager.vibrateVictory()
        _uiState.update { it.copy(purchaseCelebration = success) }
        showEffect("💎 PURCHASE COMPLETED! +${pack.coins} COINS 🪙", 180f, 300f)
    }

    fun dismissPurchaseCelebration() {
        _uiState.update { it.copy(purchaseCelebration = null) }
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

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundManager.soundVolume = clamped
        prefs.edit().putFloat(KEY_SOUND_VOLUME, clamped).apply()
        _uiState.update { it.copy(soundVolume = clamped) }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        hapticManager.hapticIntensity = intensity
        prefs.edit().putString(KEY_HAPTIC_INTENSITY, intensity.name).apply()
        _uiState.update { it.copy(hapticIntensity = intensity) }
        hapticManager.testHaptic(intensity)
    }

    fun testSoundEffect() {
        soundManager.testSoundEffect()
    }

    fun testHapticFeedback(intensity: HapticIntensity = _uiState.value.hapticIntensity) {
        hapticManager.testHaptic(intensity)
    }

    fun openSettingsDialog() {
        _uiState.update { it.copy(showSettingsDialog = true, showAudioSettingsDialog = true) }
    }

    fun closeSettingsDialog() {
        _uiState.update { it.copy(showSettingsDialog = false, showAudioSettingsDialog = false) }
    }

    fun openAudioSettingsDialog() {
        _uiState.update { it.copy(showAudioSettingsDialog = true) }
    }

    fun closeAudioSettingsDialog() {
        _uiState.update { it.copy(showAudioSettingsDialog = false) }
    }

    fun openDeveloperPayoutGuide() {
        _uiState.update { it.copy(showDeveloperPayoutGuide = true) }
    }

    fun closeDeveloperPayoutGuide() {
        _uiState.update { it.copy(showDeveloperPayoutGuide = false) }
    }

    fun openGeminiChat() {
        _uiState.update { it.copy(showGeminiChatDialog = true) }
    }

    fun closeGeminiChat() {
        _uiState.update { it.copy(showGeminiChatDialog = false) }
    }

    fun clearChatHistory() {
        _uiState.update {
            it.copy(
                chatMessages = listOf(
                    com.example.ai.ChatMessage(
                        sender = com.example.ai.ChatSender.DIGSBY_AI,
                        text = "Tunnel swept clean! 🧹 What's on your mind now, mole friend?"
                    )
                ),
                chatErrorMessage = null,
                isChatStreaming = false
            )
        }
    }

    fun sendChatMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _uiState.value.isChatStreaming) return

        val userMessage = com.example.ai.ChatMessage(
            sender = com.example.ai.ChatSender.USER,
            text = trimmed
        )
        val initialAiMessage = com.example.ai.ChatMessage(
            sender = com.example.ai.ChatSender.DIGSBY_AI,
            text = "",
            isStreaming = true
        )

        val updatedMessages = _uiState.value.chatMessages + userMessage + initialAiMessage
        _uiState.update {
            it.copy(
                chatMessages = updatedMessages,
                isChatStreaming = true,
                chatErrorMessage = null
            )
        }

        soundManager.playCardDraw()
        hapticManager.vibrateCardSelect()

        viewModelScope.launch {
            try {
                val previousHistory = _uiState.value.chatMessages.dropLast(2)
                val result = geminiChatManager.streamMessage(
                    history = previousHistory,
                    userPrompt = trimmed,
                    onChunk = { accumulated ->
                        _uiState.update { state ->
                            val currentList = state.chatMessages.toMutableList()
                            val lastIdx = currentList.lastIndex
                            if (lastIdx >= 0 && currentList[lastIdx].id == initialAiMessage.id) {
                                currentList[lastIdx] = currentList[lastIdx].copy(
                                    text = accumulated,
                                    isStreaming = true
                                )
                            }
                            state.copy(chatMessages = currentList)
                        }
                    }
                )

                result.fold(
                    onSuccess = { finalText ->
                        _uiState.update { state ->
                            val currentList = state.chatMessages.toMutableList()
                            val lastIdx = currentList.lastIndex
                            if (lastIdx >= 0 && currentList[lastIdx].id == initialAiMessage.id) {
                                currentList[lastIdx] = currentList[lastIdx].copy(
                                    text = finalText,
                                    isStreaming = false
                                )
                            }
                            state.copy(chatMessages = currentList, isChatStreaming = false)
                        }
                        soundManager.playGoldenBonus()
                        hapticManager.vibrateStreak()
                    },
                    onFailure = { error ->
                        _uiState.update { state ->
                            val currentList = state.chatMessages.toMutableList()
                            val lastIdx = currentList.lastIndex
                            if (lastIdx >= 0 && currentList[lastIdx].id == initialAiMessage.id) {
                                currentList.removeAt(lastIdx)
                            }
                            state.copy(
                                chatMessages = currentList,
                                isChatStreaming = false,
                                chatErrorMessage = error.localizedMessage ?: "Failed to reach King Digsby's Sage."
                            )
                        }
                    }
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    val currentList = state.chatMessages.toMutableList()
                    val lastIdx = currentList.lastIndex
                    if (lastIdx >= 0 && currentList[lastIdx].id == initialAiMessage.id) {
                        currentList.removeAt(lastIdx)
                    }
                    state.copy(
                        chatMessages = currentList,
                        isChatStreaming = false,
                        chatErrorMessage = e.localizedMessage ?: "Chat request failed."
                    )
                }
            }
        }
    }

    fun showRewardedAd(placement: com.example.data.AdPlacement) {
        _uiState.update {
            it.copy(
                showRewardedAdDialog = true,
                activeAdPlacement = placement
            )
        }
    }

    fun closeRewardedAd() {
        _uiState.update {
            it.copy(
                showRewardedAdDialog = false,
                activeAdPlacement = null
            )
        }
    }

    fun onRewardedAdCompleted() {
        val placement = _uiState.value.activeAdPlacement ?: return
        val result = rewardedAdManager.recordAdWatched(placement)
        _uiState.update {
            it.copy(
                showRewardedAdDialog = false,
                activeAdPlacement = null,
                canWatchCoinsAd = rewardedAdManager.canWatchAd(com.example.data.AdPlacement.FREE_COINS_REFILL)
            )
        }

        when (placement) {
            com.example.data.AdPlacement.FREE_COINS_REFILL -> {
                shopManager.addCoins(result.coinsEarned)
                refreshShopAndInventory()
                syncCloudProfileNow()
                soundManager.playCoinReward()
                hapticManager.vibrateStreak()
                showEffect("🪙 +${result.coinsEarned} FREE BONUS COINS!", 180f, 300f)
                emitParticleBurst(180f, 300f, ParticleType.COMBO_EMBER, 16)
            }
            com.example.data.AdPlacement.SECOND_CHANCE_HEART -> {
                _uiState.update {
                    it.copy(
                        lives = 1,
                        isGameOver = false,
                        isOutOfLives = false,
                        showSessionReportScreen = false,
                        activeSessionReport = null,
                        activeVictoryRecap = null,
                        isVictoryCelebrationActive = false,
                        showVictoryRecapScreen = false
                    )
                }
                soundManager.playHeartGained()
                hapticManager.vibrateVictory()
                showEffect("❤️ SECOND CHANCE REVIVED! +1 HEART", 180f, 300f)
                emitParticleBurst(180f, 300f, ParticleType.CARD_SPARK, 20)
            }
        }
    }

    fun triggerMoleKingTelegraph(attackType: MoleKingAttackType = MoleKingAttackType.LOCK_COLUMN) {
        val currentTableau = _uiState.value.tableau
        val exposedIndices = currentTableau.indices.filter {
            !currentTableau[it].isRemoved && TriPeaksEngine.isCardExposed(it, currentTableau)
        }
        val targetIndices = if (exposedIndices.isNotEmpty()) {
            if (attackType == MoleKingAttackType.LOCK_COLUMN) {
                val peak = exposedIndices.firstOrNull()?.let { currentTableau[it].peakIndex } ?: 0
                exposedIndices.filter { currentTableau[it].peakIndex == peak }
            } else {
                exposedIndices.take(3)
            }
        } else emptyList()

        val updatedBoss = bossRushManager.updateTelegraphTargets(targetIndices, 0)
        val updatedTableau = currentTableau.mapIndexed { idx, card ->
            if (targetIndices.contains(idx)) card.copy(isTelegraphed = true) else card
        }
        _uiState.update { it.copy(tableau = updatedTableau, bossState = updatedBoss) }
    }

    fun shatterAllRoyalLocks() {
        val updatedTableau = _uiState.value.tableau.map { it.copy(isLockedByBoss = false, isTelegraphed = false) }
        bossRushManager.setLockedCardsCount(0)
        _uiState.update { it.copy(tableau = updatedTableau) }
    }

    fun lockCardForTesting(cardId: Int) {
        val updatedTableau = _uiState.value.tableau.map {
            if (it.id == cardId) it.copy(isLockedByBoss = true) else it
        }
        bossRushManager.setLockedCardsCount(updatedTableau.count { it.isLockedByBoss })
        _uiState.update { it.copy(tableau = updatedTableau) }
    }

    fun triggerBossEncounterIntro(stage: BossStage = BossStage.KING_DIGSBY) {
        _uiState.update {
            it.copy(
                isBossIntroTransitionActive = true,
                bossIntroStage = stage
            )
        }
        soundManager.playPeakCleared()
        hapticManager.vibrateVictory()

        viewModelScope.launch {
            delay(2400)
            _uiState.update { it.copy(isBossIntroTransitionActive = false) }
        }
    }

    fun dismissBossEncounterIntro() {
        _uiState.update { it.copy(isBossIntroTransitionActive = false) }
    }

    fun enterMoleKingLairDirectly() {
        startNewGame(GameMode.BOSS_RUSH)
        bossRushManager.startBossRush(BossStage.KING_DIGSBY)
        moleBestiaryManager.recordBossEncounter(BossStage.KING_DIGSBY)
        _uiState.update {
            it.copy(
                bossState = bossRushManager.state,
                bestiaryEntries = moleBestiaryManager.getEntries(),
                discoveredMolesCount = moleBestiaryManager.getDiscoveredCount()
            )
        }
        triggerBossEncounterIntro(BossStage.KING_DIGSBY)
    }

    // ==================== Video Animator Studio Actions ====================

    fun openVideoStudio() {
        _uiState.update { state ->
            state.copy(
                showSettingsDialog = false,
                videoStudioState = state.videoStudioState.copy(
                    isStudioOpen = true,
                    exportError = null,
                    savedGalleryMessage = null
                )
            )
        }
        soundManager.playCardDraw()
    }

    fun closeVideoStudio() {
        videoExportJob?.cancel()
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    isStudioOpen = false,
                    isExporting = false
                )
            )
        }
    }

    fun addUserPhotoSlides(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val presets = KenBurnsPreset.entries
        _uiState.update { state ->
            val current = state.videoStudioState.slides
            val additions = uris.mapIndexed { idx, uri ->
                val countNum = current.size + idx + 1
                VideoSlide(
                    id = "photo_${UUID.randomUUID()}",
                    source = VideoSlideSource.UserPhoto(
                        uriString = uri.toString(),
                        label = "Photo #$countNum"
                    ),
                    motionPreset = presets[(current.size + idx) % presets.size],
                    caption = ""
                )
            }
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = current + additions,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null,
                    exportError = null
                )
            )
        }
        hapticManager.vibrateCardSelect()
    }

    fun addBuiltInArtworkSlide(artwork: BuiltInArtwork) {
        val presets = KenBurnsPreset.entries
        _uiState.update { state ->
            val current = state.videoStudioState.slides
            val nextSlide = VideoSlide(
                id = "art_${UUID.randomUUID()}",
                source = VideoSlideSource.BuiltInArt(artwork),
                motionPreset = presets[current.size % presets.size],
                caption = artwork.defaultCaption
            )
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = current + nextSlide,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null,
                    exportError = null
                )
            )
        }
        hapticManager.vibrateCardSelect()
    }

    fun moveVideoSlide(slideId: String, delta: Int) {
        _uiState.update { state ->
            val current = state.videoStudioState.slides.toMutableList()
            val idx = current.indexOfFirst { it.id == slideId }
            val targetIdx = idx + delta
            if (idx < 0 || targetIdx !in current.indices) return@update state
            val item = current.removeAt(idx)
            current.add(targetIdx, item)
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = current,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
        hapticManager.vibrateCardSelect()
    }

    fun removeVideoSlide(slideId: String) {
        _uiState.update { state ->
            val current = state.videoStudioState.slides
            if (current.size <= 1) return@update state
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = current.filterNot { it.id == slideId },
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
        hapticManager.vibrateCardSelect()
    }

    fun cycleSlideMotionPreset(slideId: String) {
        _uiState.update { state ->
            val updated = state.videoStudioState.slides.map { slide ->
                if (slide.id == slideId) slide.copy(motionPreset = slide.motionPreset.next())
                else slide
            }
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = updated,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
        hapticManager.vibrateCardSelect()
    }

    fun updateSlideCaption(slideId: String, caption: String) {
        _uiState.update { state ->
            val updated = state.videoStudioState.slides.map { slide ->
                if (slide.id == slideId) slide.copy(caption = caption.trim())
                else slide
            }
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = updated,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
    }

    fun setVideoSlideDuration(durationMs: Long) {
        val safeDuration = durationMs.coerceIn(1500L, 6000L)
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slideDurationMs = safeDuration,
                    crossfadeMs = minOf(600L, safeDuration / 3L),
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
    }

    fun setVideoAspectRatio(aspectRatio: VideoAspectRatio) {
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    aspectRatio = aspectRatio,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
    }

    fun toggleVideoSparkles() {
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    enableSparkles = !state.videoStudioState.enableSparkles,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null
                )
            )
        }
    }

    fun resetVideoStudioToStarterReel() {
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    slides = defaultStarterSlides(),
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null,
                    exportError = null
                )
            )
        }
    }

    fun exportAnimatedVideo() {
        val studio = _uiState.value.videoStudioState
        if (studio.isExporting || studio.slides.isEmpty()) return

        videoExportJob?.cancel()
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    isExporting = true,
                    exportProgress = 0.01f,
                    exportedVideoPath = null,
                    exportedFileName = null,
                    savedGalleryMessage = null,
                    exportError = null
                )
            )
        }

        videoExportJob = viewModelScope.launch {
            try {
                val outFile = Mp4VideoExporter.exportToMp4(
                    context = appContext,
                    slides = studio.slides,
                    slideDurationMs = studio.slideDurationMs,
                    crossfadeMs = studio.crossfadeMs,
                    aspectRatio = studio.aspectRatio,
                    enableSparkles = studio.enableSparkles,
                    onProgress = { progress ->
                        _uiState.update { state ->
                            state.copy(
                                videoStudioState = state.videoStudioState.copy(
                                    exportProgress = progress
                                )
                            )
                        }
                    }
                )
                _uiState.update { state ->
                    state.copy(
                        videoStudioState = state.videoStudioState.copy(
                            isExporting = false,
                            exportProgress = 1f,
                            exportedVideoPath = outFile.absolutePath,
                            exportedFileName = outFile.name,
                            savedGalleryMessage = "MP4 ready! Tap Save MP4 or Share below.",
                            exportError = null
                        )
                    )
                }
                soundManager.playVictoryFanfare()
                hapticManager.vibrateVictory()
            } catch (_: CancellationException) {
                _uiState.update { state ->
                    state.copy(
                        videoStudioState = state.videoStudioState.copy(
                            isExporting = false,
                            exportProgress = 0f
                        )
                    )
                }
            } catch (t: Throwable) {
                _uiState.update { state ->
                    state.copy(
                        videoStudioState = state.videoStudioState.copy(
                            isExporting = false,
                            exportProgress = 0f,
                            exportError = t.localizedMessage ?: "Failed to encode MP4 video."
                        )
                    )
                }
            }
        }
    }

    fun cancelVideoExport() {
        videoExportJob?.cancel()
        _uiState.update { state ->
            state.copy(
                videoStudioState = state.videoStudioState.copy(
                    isExporting = false,
                    exportProgress = 0f
                )
            )
        }
    }

    fun saveExportedVideoToMovies() {
        val studio = _uiState.value.videoStudioState
        val path = studio.exportedVideoPath ?: return
        val file = File(path)
        if (!file.exists()) {
            _uiState.update {
                it.copy(videoStudioState = studio.copy(exportError = "Exported file not found. Please export again."))
            }
            return
        }
        viewModelScope.launch {
            val displayName = studio.exportedFileName ?: "whack_a_peak_${System.currentTimeMillis()}.mp4"
            val result = Mp4VideoExporter.saveToMoviesMediaStore(appContext, file, displayName)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            videoStudioState = state.videoStudioState.copy(
                                savedGalleryMessage = "Saved to Movies/WhackAPeak/$displayName",
                                exportError = null
                            )
                        )
                    }
                    hapticManager.vibrateVictory()
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            videoStudioState = state.videoStudioState.copy(
                                exportError = err.localizedMessage ?: "Could not save video to Movies."
                            )
                        )
                    }
                }
            )
        }
    }

    fun saveExportedVideoToUri(targetUri: Uri) {
        val studio = _uiState.value.videoStudioState
        val path = studio.exportedVideoPath ?: return
        val file = File(path)
        if (!file.exists()) return
        viewModelScope.launch {
            val result = Mp4VideoExporter.copyFileToDocumentUri(appContext, file, targetUri)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            videoStudioState = state.videoStudioState.copy(
                                savedGalleryMessage = "MP4 saved to selected location!",
                                exportError = null
                            )
                        )
                    }
                    hapticManager.vibrateVictory()
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            videoStudioState = state.videoStudioState.copy(
                                exportError = err.localizedMessage ?: "Could not save MP4 file."
                            )
                        )
                    }
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.endConnection()
        userProfileJob?.cancel()
        leaderboardJob?.cancel()
        bossAttackJob?.cancel()
        obstacleLoopJob?.cancel()
        timerJob?.cancel()
        molePopJob?.cancel()
        peekJob?.cancel()
        weatherCycleJob?.cancel()
        videoExportJob?.cancel()
        achievementBannerJob?.cancel()
        soundManager.release()
        musicManager.release()
    }
}

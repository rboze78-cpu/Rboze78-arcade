package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AchievementUnlockBanner
import com.example.ui.components.AudioSettingsDialog
import com.example.ui.components.BossEncounterZoomOverlay
import com.example.ui.components.BossHeaderView
import com.example.ui.components.BottomControlTray
import com.example.ui.components.LushMeadowArcadeBackground
import com.example.ui.components.CloudLeaderboardDialog
import com.example.ui.components.DailyChallengeCalendarDialog
import com.example.ui.components.DailyMissionsDialog
import com.example.ui.components.DifficultySelectDialog
import androidx.activity.compose.BackHandler
import com.example.ui.components.FloatingComboMultiplier
import com.example.ui.components.GameOverDialog
import com.example.ui.components.GameSessionReportScreen
import com.example.ui.components.HighScoresDialog
import com.example.ui.components.LevelUpBanner
import com.example.ui.components.MalletEffectView
import com.example.ui.components.ModeSelectDialog
import com.example.ui.components.OutOfLivesDialog
import com.example.ui.components.ParticleEffectView
import com.example.ui.components.PersistentStatsOverlay
import com.example.ui.components.PostGameOverlay
import com.example.ui.components.QuickRetryFab
import com.example.ui.components.DeveloperPayoutGuideDialog
import com.example.ui.components.RewardedAdDialog
import com.example.ui.components.RulesDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.UserProfileDialog
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.model.ChallengeDeepLinkHelper
import com.example.ui.components.FriendChallengeDialog
import com.example.ui.components.LuckySpinDialog
import com.example.ui.components.PurchaseCelebrationDialog
import com.example.ui.components.ShopScreen
import com.example.ui.components.TableauBoardView
import com.example.ui.components.TimesUpDialog
import com.example.model.TutorialBannerAnchor
import com.example.model.TutorialHighlightTarget
import com.example.ui.components.TopScoreHeader
import com.example.ui.components.TutorialCoachBanner
import com.example.ui.components.TutorialCompletionOverlay
import com.example.ui.components.VideoAnimatorStudioDialog
import com.example.ui.components.VictoryCelebrationOverlay
import com.example.ui.components.VictoryDialog
import com.example.ui.components.VictoryRecapScreen
import com.example.ui.graphics3d.LocalBoardAmbientLighting
import com.example.ui.graphics3d.rememberAnimatedBoardAmbientLighting
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onUpgradeToGoogle: () -> Unit = {},
    onExitGuest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    var isInitialFrameCommitted by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.isStartupReady) {
        if (uiState.isStartupReady && !isInitialFrameCommitted) {
            withFrameNanos { }
            withFrameNanos { }
            isInitialFrameCommitted = true
        }
    }

    // Screen Shake effect on Bomb explosion & High Combo Streaks
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(uiState.isScreenShaking) {
        if (uiState.isScreenShaking) {
            val intensity = when {
                uiState.streak >= 8 -> 18f
                uiState.streak >= 5 -> 14f
                uiState.streak >= 3 -> 9f
                else -> 12f
            }
            shakeOffset.snapTo(intensity)
            shakeOffset.animateTo(-intensity * 0.7f, animationSpec = tween(70))
            shakeOffset.animateTo(intensity * 0.4f, animationSpec = tween(70))
            shakeOffset.animateTo(0f, animationSpec = tween(140))
        }
    }

    val boardAmbientLighting = rememberAnimatedBoardAmbientLighting(
        weatherTheme = uiState.currentWeatherTheme,
        isBossMode = uiState.gameMode == com.example.model.GameMode.BOSS_RUSH
    )

    CompositionLocalProvider(LocalBoardAmbientLighting provides boardAmbientLighting) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .offset { IntOffset(x = shakeOffset.value.roundToInt(), y = 0) }
                .background(MeadowDarkGreen)
        ) {
            // Adaptive Environment Background: Replaces standard meadow with Mole King's lair during Boss Rush
            LushMeadowArcadeBackground(
                isBossMode = uiState.gameMode == com.example.model.GameMode.BOSS_RUSH,
                weatherTheme = uiState.currentWeatherTheme,
                is3DGraphicsEnabled = uiState.is3DGraphicsEnabled
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
            // 1. Top Score & Controls Header (with Heart Lives & First-Move Timer)
            TopScoreHeader(
                score = uiState.score,
                highScore = uiState.highScore,
                streak = uiState.streak,
                clearedPeaks = uiState.clearedPeaks,
                gameMode = uiState.gameMode,
                difficulty = uiState.difficulty,
                lives = uiState.lives,
                maxLives = uiState.maxLives,
                timeRemaining = uiState.timeRemaining,
                isTimerRunning = uiState.isTimerRunning,
                isSoundEnabled = uiState.isSoundEnabled,
                isHapticsEnabled = uiState.isHapticsEnabled,
                isMusicEnabled = uiState.isMusicEnabled,
                playerCoins = uiState.playerCoins,
                unclaimedMissionsCount = uiState.unclaimedMissionsCount,
                unclaimedAchievementsCount = uiState.unclaimedAchievementsCount,
                weatherTheme = uiState.currentWeatherTheme,
                weatherCycleMode = uiState.weatherCycleMode,
                onToggleSound = { viewModel.toggleSound() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onOpenAudioSettings = { viewModel.openAudioSettingsDialog() },
                onOpenSettings = { viewModel.openSettingsDialog() },
                onOpenRules = { viewModel.openRulesDialog() },
                onOpenModes = { viewModel.openModeSelectDialog() },
                onOpenDifficulty = { viewModel.openDifficultyDialog() },
                onOpenHighScores = { viewModel.openHighScoresDialog() },
                onOpenCalendar = { viewModel.openCalendarDialog() },
                onOpenMissions = { viewModel.openDailyMissionsDialog() },
                onOpenShop = { viewModel.openShopScreen() },
                onOpenProfile = { viewModel.openPlayerProfileDialog() },
                onOpenGeminiChat = { viewModel.openGeminiChat() },
                onOpenVideoStudio = { viewModel.openVideoStudio() },
                canSpinLuckyWheel = uiState.luckySpinStatus.canSpinToday,
                onOpenLuckySpin = { viewModel.openLuckySpinDialog() },
                onOpenFriendChallenge = { viewModel.openFriendChallengeDialog() },
                playerAvatar = uiState.selectedAvatar,
                isGuestMode = uiState.isGuestMode
            )

            // 2. Boss Rush Battle HUD (when in Boss Rush mode)
            if (uiState.gameMode == com.example.model.GameMode.BOSS_RUSH) {
                BossHeaderView(
                    bossState = uiState.bossState,
                    is3DGraphicsEnabled = uiState.is3DGraphicsEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }

            // 3. Persistent Real-Time Stats Overlay (Lives, Combo Multiplier, Active Timer)
            PersistentStatsOverlay(
                lives = uiState.lives,
                maxLives = uiState.maxLives,
                streak = uiState.streak,
                timeRemaining = uiState.timeRemaining,
                isTimerRunning = uiState.isTimerRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )

            // Active Friend Challenge Duel Banner
            uiState.activeFriendChallenge?.let { duel ->
                val isAhead = uiState.score >= duel.targetScore.toInt()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xCC112A38),
                    border = BorderStroke(
                        1.dp,
                        if (isAhead) Color(0xFF00E676) else Color(0xFF80D8FF)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .testTag("active_friend_challenge_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚔️ DUEL vs ${duel.creatorName} (${duel.challengeCode}) • Target: ${duel.targetScore} pts",
                            color = if (isAhead) Color(0xFF69F0AE) else Color(0xFF80D8FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearActiveFriendChallenge() },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("clear_friend_challenge_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Duel Banner",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // 3. Center Tableau Play Area (Tri-Peaks Moles)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                TableauBoardView(
                    tableau = uiState.tableau,
                    wasteCard = uiState.wasteCard,
                    isWildMalletActive = uiState.isGoldenMalletActive,
                    showHints = uiState.difficulty.showHints,
                    hintedCardId = uiState.hintedCardId,
                    tutorialTargetCardId = if (uiState.tutorialState.isActive) uiState.tutorialState.targetCardId else null,
                    deckTheme = uiState.equippedCardDeck,
                    moleSkin = uiState.equippedMoleSkin,
                    activeTelegraph = uiState.bossState.activeTelegraph,
                    activeObstacles = uiState.activeObstacles,
                    is3DGraphicsEnabled = uiState.is3DGraphicsEnabled,
                    isScreenShaking = uiState.isScreenShaking,
                    ambientLighting = boardAmbientLighting,
                    onCardPressed = { cardId ->
                        viewModel.onCardPressed(cardId)
                    },
                    onWhackCard = { cardId, tapX, tapY ->
                        viewModel.whackCard(cardId, tapX, tapY)
                    },
                    onWhackObstacle = { obstacleId, tapX, tapY ->
                        viewModel.whackObstacleCard(obstacleId, tapX, tapY)
                    }
                )

                // Real-Time Floating Combo Multiplier Animation
                FloatingComboMultiplier(
                    streak = uiState.streak,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )

                // Dynamic Tactile Spark & Bomb Particle System
                ParticleEffectView(bursts = uiState.activeParticleBursts)

                // Mallet Swing & Comic Impact Layer
                MalletEffectView(
                    malletPos = uiState.malletSwingPos,
                    activeEffect = uiState.activeEffect,
                    isScreenShaking = uiState.isScreenShaking,
                    is3DGraphicsEnabled = uiState.is3DGraphicsEnabled
                )

                // Interactive Guided Tutorial Coach Banner
                if (uiState.tutorialState.isActive) {
                    val bannerAlignment = when (uiState.tutorialState.step.bannerAnchor) {
                        TutorialBannerAnchor.TOP -> Alignment.TopCenter
                        TutorialBannerAnchor.BOTTOM -> Alignment.BottomCenter
                    }
                    TutorialCoachBanner(
                        tutorialState = uiState.tutorialState,
                        onSkip = { viewModel.skipTutorial() },
                        modifier = Modifier
                            .align(bannerAlignment)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                } else if (!uiState.isVictory && !uiState.isOutOfLives && !uiState.isTimeUp && !uiState.isGameOver) {
                    // Quick Retry Floating Action Button to restart current board layout immediately
                    QuickRetryFab(
                        onQuickRetry = { viewModel.quickRetryCurrentBoard() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 4.dp)
                    )
                }
            }

            // 3. Bottom Control Tray (Stock, Waste, Wild Card, Peek, Undo, Hint)
            BottomControlTray(
                stock = uiState.stock,
                wasteCard = uiState.wasteCard,
                powerMeter = uiState.powerMeter,
                isGoldenMalletActive = uiState.isGoldenMalletActive,
                peekMeter = uiState.peekMeter,
                peekedCard = uiState.peekedCard,
                reDealsRemaining = uiState.reDealsRemaining,
                canUndo = uiState.canUndo,
                wildCardsCount = uiState.wildCardsInventory,
                undoTokensCount = uiState.undoTokensInventory,
                peekTokensCount = uiState.peekTokensInventory,
                tutorialHighlightTarget = if (uiState.tutorialState.isActive) {
                    uiState.tutorialState.step.highlightTarget
                } else {
                    TutorialHighlightTarget.NONE
                },
                deckTheme = uiState.equippedCardDeck,
                is3DGraphicsEnabled = uiState.is3DGraphicsEnabled,
                ambientLighting = boardAmbientLighting,
                onDrawStock = { viewModel.drawStock() },
                onActivateGoldenMallet = { viewModel.activateGoldenMallet() },
                onPeek = { viewModel.peekNextStockCard() },
                onUndo = { viewModel.undo() },
                onHint = { viewModel.requestHint() },
                onOpenShop = { viewModel.openShopScreen() },
                onNewGame = { viewModel.openDifficultyDialog() }
            )
        }

        // Dialogs
        if (uiState.showDifficultyDialog) {
            DifficultySelectDialog(
                currentDifficulty = uiState.difficulty,
                onSelectDifficulty = { newDiff -> viewModel.selectDifficulty(newDiff) },
                onDismiss = { viewModel.closeDifficultyDialog() }
            )
        }

        if (uiState.showRulesDialog) {
            RulesDialog(
                onDismiss = { viewModel.closeRulesDialog() },
                onStartTutorial = {
                    viewModel.startGuidedTutorial(isReplay = uiState.hasCompletedTutorial)
                }
            )
        }

        if (uiState.showAudioSettingsDialog && !uiState.showSettingsDialog) {
            AudioSettingsDialog(
                isMusicEnabled = uiState.isMusicEnabled,
                musicVolume = uiState.musicVolume,
                currentTrack = uiState.currentMusicTrack,
                isSoundEnabled = uiState.isSoundEnabled,
                soundVolume = uiState.soundVolume,
                isHapticsEnabled = uiState.isHapticsEnabled,
                onToggleMusic = { viewModel.toggleMusic() },
                onChangeMusicVolume = { viewModel.setMusicVolume(it) },
                onSelectMusicTrack = { viewModel.setMusicTrack(it) },
                onToggleSound = { viewModel.toggleSound() },
                onChangeSoundVolume = { viewModel.setSoundVolume(it) },
                onTestSound = { viewModel.testSoundEffect() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onDismiss = { viewModel.closeAudioSettingsDialog() }
            )
        } else if (uiState.showSettingsDialog) {
            SettingsDialog(
                isMusicEnabled = uiState.isMusicEnabled,
                musicVolume = uiState.musicVolume,
                currentTrack = uiState.currentMusicTrack,
                isSoundEnabled = uiState.isSoundEnabled,
                soundVolume = uiState.soundVolume,
                isHapticsEnabled = uiState.isHapticsEnabled,
                hapticIntensity = uiState.hapticIntensity,
                is3DGraphicsEnabled = uiState.is3DGraphicsEnabled,
                weatherCycleMode = uiState.weatherCycleMode,
                currentWeatherTheme = uiState.currentWeatherTheme,
                onToggleMusic = { viewModel.toggleMusic() },
                onChangeMusicVolume = { viewModel.setMusicVolume(it) },
                onSelectMusicTrack = { viewModel.setMusicTrack(it) },
                onToggleSound = { viewModel.toggleSound() },
                onChangeSoundVolume = { viewModel.setSoundVolume(it) },
                onTestSound = { viewModel.testSoundEffect() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onChangeHapticIntensity = { viewModel.setHapticIntensity(it) },
                onTestHaptics = { viewModel.testHapticFeedback() },
                onToggle3DGraphics = { viewModel.toggle3DGraphics() },
                onSelectWeatherCycleMode = { viewModel.setWeatherCycleMode(it) },
                onSelectWeatherTheme = { viewModel.selectWeatherTheme(it) },
                onOpenRules = { viewModel.openRulesDialog() },
                onOpenDeveloperPayoutGuide = { viewModel.openDeveloperPayoutGuide() },
                onOpenGeminiChat = { viewModel.openGeminiChat() },
                onOpenVideoStudio = { viewModel.openVideoStudio() },
                onStartTutorial = {
                    viewModel.startGuidedTutorial(isReplay = uiState.hasCompletedTutorial)
                },
                onDismiss = { viewModel.closeSettingsDialog() }
            )
        }

        if (isInitialFrameCommitted && uiState.showModeSelectDialog) {
            ModeSelectDialog(
                currentMode = uiState.gameMode,
                onSelectMode = { newMode: com.example.model.GameMode -> viewModel.startNewGame(newMode) },
                onDismiss = { viewModel.closeModeSelectDialog() },
                onOpenCalendar = { viewModel.openCalendarDialog() },
                onStartTutorial = {
                    viewModel.startGuidedTutorial(isReplay = uiState.hasCompletedTutorial)
                },
                isInitialSelection = uiState.isInitialModeSelectOpen,
                dailyStreakBonusStatus = uiState.dailyStreakBonusStatus,
                luckySpinStatus = uiState.luckySpinStatus,
                onOpenLuckySpin = { viewModel.openLuckySpinDialog() },
                onOpenFriendChallenge = { viewModel.openFriendChallengeDialog() }
            )
        }

        if (uiState.showCalendarDialog) {
            DailyChallengeCalendarDialog(
                dailyChallengeManager = viewModel.dailyChallengeManager,
                onStartDailyChallenge = { viewModel.startDailyChallenge() },
                onChallengeFriend = { viewModel.openFriendChallengeDialog() },
                onDismiss = { viewModel.closeCalendarDialog() }
            )
        }

        if (uiState.showDailyMissionsDialog) {
            DailyMissionsDialog(
                missions = uiState.dailyMissions,
                playerCoins = uiState.playerCoins,
                onClaimMission = { missionId -> viewModel.claimMissionReward(missionId) },
                onPurchasePowerUp = { shopItem -> viewModel.purchasePowerUp(shopItem) },
                onDismiss = { viewModel.closeDailyMissionsDialog() }
            )
        }

        if (uiState.showShopScreen) {
            ShopScreen(
                inventory = uiState.playerInventory,
                dailyLoginRewardStatus = uiState.dailyLoginRewardStatus,
                equippedDeck = uiState.equippedCardDeck,
                unlockedDecks = uiState.unlockedCardDecks,
                equippedMoleSkin = uiState.equippedMoleSkin,
                unlockedMoleSkins = uiState.unlockedMoleSkins,
                isPlayStoreBillingAvailable = uiState.isPlayStoreBillingAvailable,
                luckySpinStatus = uiState.luckySpinStatus,
                onOpenLuckySpin = { viewModel.openLuckySpinDialog() },
                canWatchCoinsAd = uiState.canWatchCoinsAd,
                onWatchCoinsAd = { viewModel.showRewardedAd(com.example.data.AdPlacement.FREE_COINS_REFILL) },
                onClaimDailyLoginReward = { viewModel.claimDailyLoginReward() },
                onPurchaseOrEquipDeck = { deck -> viewModel.purchaseOrEquipDeck(deck) },
                onPurchaseOrEquipMoleSkin = { skin -> viewModel.purchaseOrEquipMoleSkin(skin) },
                onPurchaseMicrotransaction = { pack -> viewModel.purchaseMicrotransaction(activity, pack) },
                onPurchaseBundle = { bundle -> viewModel.purchasePowerUpBundle(bundle) },
                onPurchaseSingleItem = { item -> viewModel.purchaseShopSingleItem(item) },
                onDismiss = { viewModel.closeShopScreen() }
            )
        }

        uiState.purchaseCelebration?.let { celebration ->
            PurchaseCelebrationDialog(
                celebration = celebration,
                onDismiss = { viewModel.dismissPurchaseCelebration() }
            )
        }

        if (uiState.showHighScoresDialog) {
            HighScoresDialog(
                records = uiState.highScores,
                cloudRecords = uiState.cloudLeaderboard,
                sqlRecords = uiState.sqlGameResults,
                selectedModeFilter = uiState.selectedLeaderboardMode,
                onSelectModeFilter = { viewModel.setLeaderboardModeFilter(it) },
                isGuestMode = uiState.isGuestMode,
                onUpgradeToGoogle = {
                    viewModel.refreshAuthSessionAfterUpgrade()
                    onUpgradeToGoogle()
                },
                onClearRecords = { viewModel.clearHighScores() },
                onDismiss = { viewModel.closeHighScoresDialog() }
            )
        }

        if (uiState.showCloudLeaderboardDialog) {
            HighScoresDialog(
                records = uiState.highScores,
                cloudRecords = uiState.cloudLeaderboard,
                sqlRecords = uiState.sqlGameResults,
                selectedModeFilter = uiState.selectedLeaderboardMode,
                onSelectModeFilter = { viewModel.setLeaderboardModeFilter(it) },
                initialTab = com.example.ui.components.LeaderboardTab.GLOBAL_LEADERBOARD,
                isGuestMode = uiState.isGuestMode,
                onUpgradeToGoogle = {
                    viewModel.refreshAuthSessionAfterUpgrade()
                    onUpgradeToGoogle()
                },
                onClearRecords = { viewModel.clearHighScores() },
                onDismiss = { viewModel.closeCloudLeaderboardDialog() }
            )
        }

        if (uiState.showPlayerProfileDialog) {
            UserProfileDialog(
                userProfile = uiState.userProfile,
                coins = uiState.playerCoins,
                highScore = uiState.highScore,
                wildCards = uiState.wildCardsInventory,
                undoTokens = uiState.undoTokensInventory,
                peekTokens = uiState.peekTokensInventory,
                isCloudSynced = uiState.isCloudSynced,
                isGuestMode = uiState.isGuestMode,
                selectedAvatar = uiState.selectedAvatar,
                totalDailyCompleted = uiState.totalDailyCompleted,
                currentDailyStreak = uiState.dailyStreak,
                bestDailyStreak = uiState.bestDailyStreak,
                isTodayDailyCompleted = uiState.isDailyCompletedToday,
                trophies = uiState.trophyMilestones,
                achievements = uiState.achievements,
                careerStats = uiState.careerStats,
                careerLevelInfo = uiState.careerLevelInfo,
                unclaimedAchievementsCount = uiState.unclaimedAchievementsCount,
                bestiaryEntries = uiState.bestiaryEntries,
                discoveredMolesCount = uiState.discoveredMolesCount,
                dailyMissionLog = uiState.dailyMissionLog,
                dailyMissionLogDate = uiState.dailyMissionLogDate,
                unclaimedMissionLogCount = uiState.unclaimedMissionLogCount,
                initialTab = uiState.profileInitialTab,
                onClaimAchievement = { achievementId -> viewModel.claimAchievementReward(achievementId) },
                onClaimDailyMissionLog = { taskId -> viewModel.claimDailyMissionLogReward(taskId) },
                onSelectAvatar = { avatar -> viewModel.selectAvatar(avatar) },
                onStartDailyChallenge = { viewModel.startDailyChallenge() },
                onOpenShop = { viewModel.openShopScreen() },
                onSyncNow = { viewModel.syncCloudProfileNow() },
                onUpgradeToGoogle = {
                    viewModel.refreshAuthSessionAfterUpgrade()
                    onUpgradeToGoogle()
                },
                onExitGuest = onExitGuest,
                onDismiss = { viewModel.closePlayerProfileDialog() }
            )
        }

        val isRoundFinished = !uiState.tutorialState.isActive &&
            (uiState.isVictory || uiState.isOutOfLives || uiState.isTimeUp || uiState.isGameOver)

        if (isRoundFinished && uiState.isVictory && uiState.isVictoryCelebrationActive) {
            BackHandler {
                viewModel.completeVictoryCelebration()
            }
            VictoryCelebrationOverlay(
                score = uiState.score,
                gameMode = uiState.gameMode,
                newRecordsCount = uiState.activeVictoryRecap?.newRecordsCount ?: 0,
                is3DGraphicsEnabled = uiState.is3DGraphicsEnabled,
                onContinueToRecap = { viewModel.completeVictoryCelebration() }
            )
        } else if (isRoundFinished && uiState.isVictory && uiState.showVictoryRecapScreen && uiState.activeVictoryRecap != null) {
            BackHandler {
                viewModel.dismissVictoryRecap()
            }
            VictoryRecapScreen(
                recap = uiState.activeVictoryRecap!!,
                onContinueToRewards = { viewModel.dismissVictoryRecap() },
                onViewSessionReport = { viewModel.openSessionReportFromVictoryRecap() },
                onPlayAgain = { viewModel.startNewGame() },
                activeFriendChallenge = uiState.activeFriendChallenge,
                onChallengeFriend = { viewModel.openFriendChallengeDialog() }
            )
        } else if (isRoundFinished && uiState.showSessionReportScreen && uiState.activeSessionReport != null) {
            BackHandler {
                viewModel.dismissSessionReport()
            }
            GameSessionReportScreen(
                report = uiState.activeSessionReport!!,
                onContinueToSummary = { viewModel.dismissSessionReport() },
                onPlayAgain = { viewModel.startNewGame() }
            )
        } else if (isRoundFinished) {
            PostGameOverlay(
                isVictory = uiState.isVictory,
                isOutOfLives = uiState.isOutOfLives,
                isTimeUp = uiState.isTimeUp,
                score = uiState.score,
                highScore = uiState.highScore,
                timeRemaining = uiState.timeRemaining,
                totalTimeLimit = uiState.difficulty.timeLimitSec,
                livesRemaining = uiState.lives,
                maxLives = uiState.maxLives,
                maxStreak = uiState.maxStreak,
                molesWhacked = uiState.molesWhacked,
                currentGameMode = uiState.gameMode,
                onSelectGameMode = { mode -> viewModel.selectMode(mode) },
                onPlayAgainInMode = { mode -> viewModel.startNewGame(mode) },
                onPlayAgain = { viewModel.startNewGame() },
                onViewLeaderboard = { viewModel.openHighScoresDialog() },
                onChangeDifficulty = { viewModel.openDifficultyDialog() },
                onPlayVictoryFanfare = { viewModel.soundManager.playVictoryFanfare() },
                onWatchAdForRevive = { viewModel.showRewardedAd(com.example.data.AdPlacement.SECOND_CHANCE_HEART) },
                onViewVictoryRecap = if (uiState.isVictory && uiState.activeVictoryRecap != null) {
                    { viewModel.reopenVictoryRecap() }
                } else null,
                onViewSessionReport = if (uiState.activeSessionReport != null) {
                    { viewModel.reopenSessionReport() }
                } else null,
                activeFriendChallenge = uiState.activeFriendChallenge,
                onChallengeFriend = { viewModel.openFriendChallengeDialog() },
                is3DGraphicsEnabled = uiState.is3DGraphicsEnabled
            )
        }

        TutorialCompletionOverlay(
            tutorialState = uiState.tutorialState,
            onFinishAndPlay = { viewModel.finishTutorialAndPlay() },
            onReplayTutorial = { viewModel.replayTutorial() }
        )

        // Smooth Camera Zoom Transition Animation when entering Boss Encounter
        BossEncounterZoomOverlay(
            isActive = uiState.isBossIntroTransitionActive,
            bossStage = uiState.bossIntroStage,
            onDismiss = { viewModel.dismissBossEncounterIntro() }
        )

        if (uiState.showRewardedAdDialog && uiState.activeAdPlacement != null) {
            RewardedAdDialog(
                placement = uiState.activeAdPlacement!!,
                onRewardEarned = { viewModel.onRewardedAdCompleted() },
                onDismiss = { viewModel.closeRewardedAd() }
            )
        }

        if (uiState.showDeveloperPayoutGuide) {
            DeveloperPayoutGuideDialog(
                onDismiss = { viewModel.closeDeveloperPayoutGuide() }
            )
        }

        if (uiState.showGeminiChatDialog) {
            com.example.ui.components.GeminiChatDialog(
                messages = uiState.chatMessages,
                isStreaming = uiState.isChatStreaming,
                errorMessage = uiState.chatErrorMessage,
                onSendMessage = { prompt -> viewModel.sendChatMessage(prompt) },
                onClearChat = { viewModel.clearChatHistory() },
                onDismiss = { viewModel.closeGeminiChat() }
            )
        }

        if (uiState.videoStudioState.isStudioOpen) {
            VideoAnimatorStudioDialog(
                state = uiState.videoStudioState,
                onAddUserPhotos = { uris -> viewModel.addUserPhotoSlides(uris) },
                onAddBuiltInArtwork = { art -> viewModel.addBuiltInArtworkSlide(art) },
                onMoveSlide = { slideId, delta -> viewModel.moveVideoSlide(slideId, delta) },
                onRemoveSlide = { slideId -> viewModel.removeVideoSlide(slideId) },
                onCycleMotionPreset = { slideId -> viewModel.cycleSlideMotionPreset(slideId) },
                onUpdateSlideCaption = { slideId, caption -> viewModel.updateSlideCaption(slideId, caption) },
                onSelectDurationMs = { ms -> viewModel.setVideoSlideDuration(ms) },
                onSelectAspectRatio = { ratio -> viewModel.setVideoAspectRatio(ratio) },
                onToggleSparkles = { viewModel.toggleVideoSparkles() },
                onResetToStarterReel = { viewModel.resetVideoStudioToStarterReel() },
                onExportMp4 = { viewModel.exportAnimatedVideo() },
                onCancelExport = { viewModel.cancelVideoExport() },
                onSaveToMovies = { viewModel.saveExportedVideoToMovies() },
                onSaveViaDocumentUri = { uri -> viewModel.saveExportedVideoToUri(uri) },
                onDismiss = { viewModel.closeVideoStudio() }
            )
        }

        if (uiState.showFriendChallengeDialog) {
            FriendChallengeDialog(
                initialTab = uiState.friendChallengeInitialTab,
                todayLayoutName = viewModel.dailyChallengeManager.getTodayLayoutName(),
                currentDifficulty = uiState.difficulty,
                lastDailyBestScore = uiState.lastDailyChallengeBestScore,
                inputCode = uiState.challengeInputCode,
                viewedChallenge = uiState.viewedFriendChallenge,
                viewedAttempts = uiState.viewedChallengeAttempts,
                myCreatedChallenges = uiState.myCreatedChallenges,
                isLoading = uiState.isChallengeLoading,
                errorMessage = uiState.challengeErrorMessage,
                isGuestMode = uiState.isGuestMode,
                onUpdateInputCode = { viewModel.updateChallengeInputCode(it) },
                onPublishChallenge = { viewModel.publishDailyFriendChallenge() },
                onLookupChallenge = { viewModel.lookupFriendChallenge(it) },
                onSelectMyChallenge = { viewModel.selectMyChallenge(it) },
                onAcceptChallenge = { viewModel.acceptFriendChallenge(it) },
                onShareChallenge = { challenge ->
                    val shareText = ChallengeDeepLinkHelper.buildShareMessage(challenge)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Whack-A-Peak Challenge: ${challenge.challengeCode}")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Challenge a Friend"))
                    }
                },
                onCopyChallengeLink = { challenge ->
                    val shareUrl = ChallengeDeepLinkHelper.buildShareUrl(challenge.challengeCode)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Whack-A-Peak Challenge Link", shareUrl))
                    Toast.makeText(context, "Copied challenge link: ${challenge.challengeCode}", Toast.LENGTH_SHORT).show()
                },
                onUpgradeToGoogle = {
                    viewModel.closeFriendChallengeDialog()
                    viewModel.refreshAuthSessionAfterUpgrade()
                    onUpgradeToGoogle()
                },
                onDismiss = { viewModel.closeFriendChallengeDialog() }
            )
        }

        if (uiState.showLuckySpinDialog) {
            LuckySpinDialog(
                status = uiState.luckySpinStatus,
                latestResult = uiState.luckySpinResult,
                isSpinning = uiState.isSpinningWheel,
                onSpinClick = { viewModel.spinLuckyWheel() },
                onSpinAnimationFinished = { viewModel.completeLuckySpinAnimation() },
                onDismiss = { viewModel.closeLuckySpinDialog() }
            )
        }

        // Root-level Celebration Particle Overlay for Level-Up & Achievement-Unlocked animations
        ParticleEffectView(
            bursts = uiState.activeCelebrationBursts,
            canvasTag = "celebration_particle_canvas"
        )

        // Slide-in visual notification banner when hitting achievement milestones (e.g., Mole Master)
        AchievementUnlockBanner(
            badge = uiState.activeAchievementNotification,
            onOpenAchievements = { viewModel.openAchievementsFromNotification() },
            onDismiss = { viewModel.dismissAchievementNotification() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Celebratory banner when crossing a Career Level milestone
        LevelUpBanner(
            event = uiState.activeLevelUpNotification,
            onOpenProfile = { viewModel.openProfileFromLevelUp() },
            onDismiss = { viewModel.dismissLevelUpNotification() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (uiState.activeAchievementNotification != null) 88.dp else 0.dp)
        )
        }
    }
}

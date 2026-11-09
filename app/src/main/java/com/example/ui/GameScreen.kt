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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AudioSettingsDialog
import com.example.ui.components.BossHeaderView
import com.example.ui.components.BottomControlTray
import com.example.ui.components.DailyChallengeCalendarDialog
import com.example.ui.components.DailyMissionsDialog
import com.example.ui.components.DifficultySelectDialog
import com.example.ui.components.FloatingComboMultiplier
import com.example.ui.components.GameOverDialog
import com.example.ui.components.HighScoresDialog
import com.example.ui.components.MalletEffectView
import com.example.ui.components.ModeSelectDialog
import com.example.ui.components.OutOfLivesDialog
import com.example.ui.components.ParticleEffectView
import com.example.ui.components.PersistentStatsOverlay
import com.example.ui.components.PostGameOverlay
import com.example.ui.components.RulesDialog
import com.example.ui.components.ShopScreen
import com.example.ui.components.TableauBoardView
import com.example.ui.components.TimesUpDialog
import com.example.ui.components.TopScoreHeader
import com.example.ui.components.VictoryDialog
import com.example.ui.theme.MeadowDarkGreen
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    // Screen Shake effect on Bomb explosion
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(uiState.isScreenShaking) {
        if (uiState.isScreenShaking) {
            shakeOffset.snapTo(12f)
            shakeOffset.animateTo(0f, animationSpec = tween(300))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(x = shakeOffset.value.roundToInt(), y = 0) }
            .background(MeadowDarkGreen)
    ) {
        // Lush meadow illustration backdrop
        Image(
            painter = painterResource(id = R.drawable.meadow_hills_banner),
            contentDescription = "Meadow Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.38f
        )

        // Gradient overlay to enhance contrast for game elements
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xCC0E2313),
                            Color(0x7716381E),
                            Color(0xDD0D2012)
                        )
                    )
                )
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
                onToggleSound = { viewModel.toggleSound() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onOpenAudioSettings = { viewModel.openAudioSettingsDialog() },
                onOpenRules = { viewModel.openRulesDialog() },
                onOpenModes = { viewModel.openModeSelectDialog() },
                onOpenDifficulty = { viewModel.openDifficultyDialog() },
                onOpenHighScores = { viewModel.openHighScoresDialog() },
                onOpenCalendar = { viewModel.openCalendarDialog() },
                onOpenMissions = { viewModel.openDailyMissionsDialog() },
                onOpenShop = { viewModel.openShopScreen() }
            )

            // 2. Boss Rush Battle HUD (when in Boss Rush mode)
            if (uiState.gameMode == com.example.model.GameMode.BOSS_RUSH) {
                BossHeaderView(
                    bossState = uiState.bossState,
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
                    onWhackCard = { cardId, tapX, tapY ->
                        viewModel.whackCard(cardId, tapX, tapY)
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
                    isScreenShaking = uiState.isScreenShaking
                )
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
            RulesDialog(onDismiss = { viewModel.closeRulesDialog() })
        }

        if (uiState.showAudioSettingsDialog) {
            AudioSettingsDialog(
                isMusicEnabled = uiState.isMusicEnabled,
                musicVolume = uiState.musicVolume,
                currentTrack = uiState.currentMusicTrack,
                isSoundEnabled = uiState.isSoundEnabled,
                isHapticsEnabled = uiState.isHapticsEnabled,
                onToggleMusic = { viewModel.toggleMusic() },
                onChangeMusicVolume = { viewModel.setMusicVolume(it) },
                onSelectMusicTrack = { viewModel.setMusicTrack(it) },
                onToggleSound = { viewModel.toggleSound() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onDismiss = { viewModel.closeAudioSettingsDialog() }
            )
        }

        if (uiState.showModeSelectDialog) {
            ModeSelectDialog(
                currentMode = uiState.gameMode,
                onSelectMode = { newMode: com.example.model.GameMode -> viewModel.startNewGame(newMode) },
                onDismiss = { viewModel.closeModeSelectDialog() },
                onOpenCalendar = { viewModel.openCalendarDialog() }
            )
        }

        if (uiState.showCalendarDialog) {
            DailyChallengeCalendarDialog(
                dailyChallengeManager = viewModel.dailyChallengeManager,
                onStartDailyChallenge = { viewModel.startDailyChallenge() },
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
                onPurchaseBundle = { bundle -> viewModel.purchasePowerUpBundle(bundle) },
                onPurchaseSingleItem = { item -> viewModel.purchaseShopSingleItem(item) },
                onDismiss = { viewModel.closeShopScreen() }
            )
        }

        if (uiState.showHighScoresDialog) {
            HighScoresDialog(
                records = uiState.highScores,
                onClearRecords = { viewModel.clearHighScores() },
                onDismiss = { viewModel.closeHighScoresDialog() }
            )
        }

        if (uiState.isVictory || uiState.isOutOfLives || uiState.isTimeUp || uiState.isGameOver) {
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
                onPlayAgain = { viewModel.startNewGame() },
                onViewLeaderboard = { viewModel.openHighScoresDialog() },
                onChangeDifficulty = { viewModel.openDifficultyDialog() }
            )
        }
    }
}

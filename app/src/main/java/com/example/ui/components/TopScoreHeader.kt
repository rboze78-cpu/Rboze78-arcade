package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.TimeOfDayTheme
import com.example.model.WeatherCycleMode
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

@Composable
fun TopScoreHeader(
    score: Int,
    highScore: Int,
    streak: Int,
    clearedPeaks: Set<Int>,
    gameMode: GameMode,
    difficulty: Difficulty,
    lives: Int,
    maxLives: Int,
    timeRemaining: Int,
    isTimerRunning: Boolean,
    isSoundEnabled: Boolean,
    isHapticsEnabled: Boolean,
    isMusicEnabled: Boolean = true,
    playerCoins: Int = 0,
    unclaimedMissionsCount: Int = 0,
    unclaimedAchievementsCount: Int = 0,
    weatherTheme: TimeOfDayTheme = TimeOfDayTheme.MORNING,
    weatherCycleMode: WeatherCycleMode = WeatherCycleMode.AUTO_CYCLE,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenAudioSettings: () -> Unit = {},
    onOpenSettings: () -> Unit = onOpenAudioSettings,
    onOpenRules: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenDifficulty: () -> Unit,
    onOpenHighScores: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMissions: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenGeminiChat: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    canSpinLuckyWheel: Boolean = false,
    onOpenLuckySpin: () -> Unit = {},
    onOpenFriendChallenge: () -> Unit = {},
    playerAvatar: String = "👑",
    isGuestMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF0122B18),
                        MeadowDarkGreen.copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = MeadowGrassGreen.copy(alpha = 0.4f),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // Top row: Difficulty, Mode, Peaks, and Audio/Rules Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Difficulty Selector Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (difficulty) {
                            Difficulty.EASY -> Color(0x334CAF50)
                            Difficulty.MEDIUM -> Color(0x33FFB300)
                            Difficulty.HARD -> Color(0x33F44336)
                        }
                    )
                    .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable { onOpenDifficulty() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (difficulty) {
                        Difficulty.EASY -> "🌱 Easy"
                        Difficulty.MEDIUM -> "⚡ Med"
                        Difficulty.HARD -> "🔥 Hard"
                    },
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Game Mode Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x332E7D32))
                    .border(1.dp, MeadowGrassGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { onOpenModes() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = "Game Mode",
                    tint = GoldAccent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = gameMode.title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Peak Badges (Left, Center, Right)
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (p in 0..2) {
                    val isCleared = clearedPeaks.contains(p)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isCleared) GoldAccent else Color(0x33000000))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isCleared) "⛰️✔" else "⛰️${p + 1}",
                            color = if (isCleared) BurrowDirtDark else Color(0xFFC8E6C9),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Quick controls: profile, video studio, AI chat, shop, missions, calendar, high scores, sound, vibration, help
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState())
            ) {
                Box {
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.size(34.dp).testTag("player_profile_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0x33000000))
                                .border(1.dp, GoldAccent.copy(alpha = 0.8f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = playerAvatar,
                                fontSize = 15.sp
                            )
                        }
                    }
                    if (unclaimedAchievementsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(BombOrange)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("profile_unclaimed_badge")
                        ) {
                            Text(
                                text = "$unclaimedAchievementsCount",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    } else if (isGuestMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xEE5D4037))
                                .border(0.75.dp, GoldAccent, RoundedCornerShape(4.dp))
                                .padding(horizontal = 3.dp, vertical = 0.5.dp)
                                .testTag("top_bar_guest_badge")
                        ) {
                            Text(
                                text = "GUEST",
                                color = GoldAccent,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenVideoStudio,
                    modifier = Modifier.size(34.dp).testTag("video_studio_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x44FFB300))
                            .border(1.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = "Open Video Animator Studio",
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenGeminiChat,
                    modifier = Modifier.size(34.dp).testTag("gemini_chat_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(GoldAccent, MeadowGrassGreen)
                                )
                            )
                            .border(1.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✨", fontSize = 14.sp)
                    }
                }

                IconButton(
                    onClick = onOpenShop,
                    modifier = Modifier.size(34.dp).testTag("shop_button")
                ) {
                    Text("🛒", fontSize = 16.sp)
                }

                Box {
                    IconButton(
                        onClick = onOpenMissions,
                        modifier = Modifier.size(34.dp).testTag("missions_button")
                    ) {
                        Text("🎯", fontSize = 16.sp)
                    }
                    if (unclaimedMissionsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(BombOrange)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "$unclaimedMissionsCount",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = onOpenLuckySpin,
                        modifier = Modifier.size(34.dp).testTag("lucky_spin_header_button")
                    ) {
                        Text("🎡", fontSize = 16.sp)
                    }
                    if (canSpinLuckyWheel) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(Color(0xFF00E676))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("lucky_spin_ready_badge")
                        ) {
                            Text(
                                text = "1",
                                color = Color(0xFF051F0D),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenFriendChallenge,
                    modifier = Modifier.size(34.dp).testTag("friend_challenge_header_button")
                ) {
                    Text("⚔️", fontSize = 15.sp)
                }

                IconButton(
                    onClick = onOpenCalendar,
                    modifier = Modifier.size(34.dp).testTag("calendar_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Daily Challenge Calendar",
                        tint = GoldAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenHighScores,
                    modifier = Modifier.size(34.dp).testTag("high_scores_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Leaderboard & High Scores",
                        tint = GoldAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenAudioSettings,
                    modifier = Modifier.size(34.dp).testTag("audio_settings_button")
                ) {
                    Icon(
                        imageVector = if (isMusicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = "Audio & Music Settings",
                        tint = if (isMusicEnabled) GoldAccent else Color.Gray,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp).testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Game Settings",
                        tint = GoldAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.size(34.dp).testTag("sound_toggle")
                ) {
                    Icon(
                        imageVector = if (isSoundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                        contentDescription = "Toggle Sound",
                        tint = if (isSoundEnabled) GoldAccent else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleHaptics,
                    modifier = Modifier.size(34.dp).testTag("haptic_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Vibration,
                        contentDescription = "Toggle Vibration",
                        tint = if (isHapticsEnabled) GoldAccent else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier.size(34.dp).testTag("rules_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "How To Play",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Middle row: Lives container & Countdown Timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Heart Lives row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "LIVES: ",
                    color = Color(0xFFA5D6A7),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                for (i in 0 until maxLives) {
                    val isFull = i < lives
                    Text(
                        text = if (isFull) "❤️" else "🖤",
                        fontSize = 13.sp
                    )
                }
            }

            // Compact HUD Weather Badge (tap to adjust time-of-day in Settings)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x440B1F14))
                    .border(
                        width = 1.dp,
                        color = GoldAccent.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onOpenSettings() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("hud_weather_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = weatherTheme.iconEmoji,
                    fontSize = 12.sp
                )
                Text(
                    text = weatherTheme.hudBadgeLabel.uppercase(),
                    color = Color(0xFFE8F5E9),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                if (weatherCycleMode == WeatherCycleMode.AUTO_CYCLE) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(GoldAccent)
                    )
                }
            }

            // Countdown Timer (runs only after first card action)
            val mins = timeRemaining / 60
            val secs = timeRemaining % 60
            val timeStr = if (!isTimerRunning) {
                String.format("READY (%02d:%02d)", mins, secs)
            } else {
                String.format("%02d:%02d", mins, secs)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (!isTimerRunning) Color(0x332E7D32)
                        else if (timeRemaining <= 30) BombOrange
                        else Color(0x441B5E20)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Timer",
                    tint = if (isTimerRunning && timeRemaining <= 30) Color.White else GoldAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = timeStr,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Bottom row: Score & Streak combo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Scores
            Row(verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(
                        text = "SCORE",
                        color = Color(0xFFA5D6A7),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$score",
                        color = GoldAccent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenHighScores() }
                        .background(Color(0x22000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("best_score_button")
                ) {
                    Text(
                        text = "BEST 🏆",
                        color = GoldAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$highScore",
                        color = Color(0xFFE8F5E9),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Player Coins Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenMissions() }
                        .background(Color(0x33000000))
                        .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("coins_header_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🪙", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$playerCoins",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Streak combo flame pill with dynamic pulsating Energy Glow
            AnimatedVisibility(
                visible = streak > 1,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val glowSpec = computeComboEnergyGlow(streak)
                val primaryGlow by animateColorAsState(
                    targetValue = if (glowSpec.isActive) glowSpec.primaryGlowColor else BombOrange,
                    animationSpec = tween(300),
                    label = "header_combo_primary_glow"
                )
                val secondaryGlow by animateColorAsState(
                    targetValue = if (glowSpec.isActive) glowSpec.secondaryGlowColor else GoldAccent,
                    animationSpec = tween(300),
                    label = "header_combo_secondary_glow"
                )
                val headerPulseTransition = rememberInfiniteTransition(label = "header_combo_pulse")
                val pulsePhase by headerPulseTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(glowSpec.pulseDurationMs, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "header_combo_alpha_phase"
                )
                val glowAlpha = glowSpec.minGlowAlpha +
                    (glowSpec.maxGlowAlpha - glowSpec.minGlowAlpha) * pulsePhase

                Row(
                    modifier = Modifier
                        .drawBehind {
                            val haloRadius = (size.maxDimension * 0.7f) +
                                (glowSpec.auraSpreadDp.dp.toPx() * (0.7f + 0.4f * pulsePhase))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        secondaryGlow.copy(alpha = (glowAlpha * 0.7f).coerceIn(0f, 0.9f)),
                                        primaryGlow.copy(alpha = (glowAlpha * 0.35f).coerceIn(0f, 0.7f)),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = haloRadius
                                ),
                                radius = haloRadius,
                                center = Offset(size.width / 2f, size.height / 2f)
                            )
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(primaryGlow, secondaryGlow)
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = (0.35f + 0.5f * glowSpec.intensityFraction).coerceIn(0.3f, 0.95f)),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("top_header_combo_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Streak",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    val multiplier = streak.coerceAtMost(10)
                    Text(
                        text = "${multiplier}x MULTIPLIER 🔥",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

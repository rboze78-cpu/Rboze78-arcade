package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Difficulty
import com.example.model.GameMode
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
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenAudioSettings: () -> Unit = {},
    onOpenRules: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenDifficulty: () -> Unit,
    onOpenHighScores: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMissions: () -> Unit = {},
    onOpenShop: () -> Unit = {},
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

            // Quick controls: shop, missions, calendar, high scores, sound, vibration, help
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.size(34.dp).testTag("music_settings_button")
                ) {
                    Icon(
                        imageVector = if (isMusicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = "Background Music & Volume Settings",
                        tint = if (isMusicEnabled) GoldAccent else Color.Gray,
                        modifier = Modifier.size(18.dp)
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

            // Streak combo flame pill
            AnimatedVisibility(
                visible = streak > 1,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(BombOrange, GoldAccent)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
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

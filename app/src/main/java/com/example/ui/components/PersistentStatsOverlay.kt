package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import com.example.ui.theme.SuitRed

/**
 * Persistent real-time stats overlay component for the gameplay screen.
 * Displays:
 * 1. Remaining lives with heart icons and critical-health pulse animations.
 * 2. Current combo streak multiplier with real-time fiery boost badges.
 * 3. Active countdown game timer with low-time warning alerts.
 */
@Composable
fun PersistentStatsOverlay(
    lives: Int,
    maxLives: Int,
    streak: Int,
    timeRemaining: Int,
    isTimerRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "stats_overlay_anim")

    // Pulsing heartbeat animation when player is down to 1 life
    val heartPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (lives <= 1) 1.22f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (lives <= 1) 450 else 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_pulse"
    )

    // Pulsing streak flame animation when streak >= 2
    val flamePulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (streak >= 2) 1.15f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_pulse"
    )

    // Urgent low timer pulse
    val timerUrgentPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isTimerRunning && timeRemaining <= 30) 1.1f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timer_pulse"
    )

    val streakMultiplier = streak.coerceAtMost(10)
    val isStreakActive = streak >= 2
    val isLowTime = isTimerRunning && timeRemaining <= 30
    val isLowLives = lives <= 1

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        BurrowHole.copy(alpha = 0.92f),
                        MeadowDarkGreen.copy(alpha = 0.90f)
                    )
                )
            )
            .border(
                width = if (isStreakActive || isLowTime || isLowLives) 1.5.dp else 1.dp,
                brush = when {
                    isStreakActive -> Brush.horizontalGradient(listOf(BombOrange, GoldAccent))
                    isLowTime -> Brush.horizontalGradient(listOf(BombOrange, Color.Red))
                    isLowLives -> Brush.horizontalGradient(listOf(SuitRed, BombOrange))
                    else -> Brush.horizontalGradient(listOf(MeadowGrassGreen.copy(alpha = 0.6f), GoldAccent.copy(alpha = 0.4f)))
                },
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("persistent_stats_overlay")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. STAT BLOCK 1: Remaining Lives with Heart Icons
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isLowLives) Color(0x33D32F2F) else Color(0x22000000)
                    )
                    .border(
                        1.dp,
                        if (isLowLives) SuitRed else Color(0x33FFFFFF),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("overlay_lives_section")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "LIVES",
                            color = if (isLowLives) Color(0xFFFF8A80) else Color(0xFFA5D6A7),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$lives/$maxLives",
                            color = if (isLowLives) Color.White else GoldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Hearts Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.then(
                            if (isLowLives) Modifier.scale(heartPulse) else Modifier
                        )
                    ) {
                        for (i in 0 until maxLives) {
                            val isFull = i < lives
                            if (isFull) {
                                Text(
                                    text = "❤️",
                                    fontSize = 13.sp,
                                    modifier = Modifier.testTag("overlay_heart_active_$i")
                                )
                            } else {
                                Text(
                                    text = "🖤",
                                    fontSize = 13.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.testTag("overlay_heart_lost_$i")
                                )
                            }
                        }
                    }

                    if (isLowLives) {
                        Text(
                            text = if (lives <= 0) "GAME OVER" else "CRITICAL!",
                            color = Color(0xFFFF5252),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // 2. STAT BLOCK 2: Current Combo Streak Multiplier
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isStreakActive) {
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0x44E65100),
                                    Color(0x44FF8F00)
                                )
                            )
                        } else {
                            Brush.linearGradient(listOf(Color(0x22000000), Color(0x22000000)))
                        }
                    )
                    .border(
                        1.dp,
                        if (isStreakActive) GoldAccent else Color(0x33FFFFFF),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("overlay_streak_multiplier_section")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isStreakActive) {
                            Text(
                                text = "🔥",
                                fontSize = 12.sp,
                                modifier = Modifier.scale(flamePulse)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        Text(
                            text = if (isStreakActive) "COMBO STREAK" else "MULTIPLIER",
                            color = if (isStreakActive) GoldAccent else Color(0xFFA5D6A7),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isStreakActive) "${streakMultiplier}x" else "1x",
                            color = if (isStreakActive) GoldAccent else Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .testTag("overlay_streak_multiplier_value")
                                .then(if (isStreakActive) Modifier.scale(flamePulse) else Modifier)
                        )
                        if (isStreakActive) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ACTIVE",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(BombOrange)
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isStreakActive) "+${(streakMultiplier - 1) * 100}% SCORE BOOST" else "Chain cards to boost",
                        color = if (isStreakActive) Color(0xFFFFD54F) else Color(0xFF81C784),
                        fontSize = 8.sp,
                        fontWeight = if (isStreakActive) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // 3. STAT BLOCK 3: Active Game Countdown Timer
            val mins = timeRemaining / 60
            val secs = timeRemaining % 60
            val timeFormatted = String.format("%02d:%02d", mins, secs)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isLowTime -> Color(0x44D32F2F)
                            isTimerRunning -> Color(0x331B5E20)
                            else -> Color(0x22000000)
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            isLowTime -> Color(0xFFFF5252)
                            isTimerRunning -> MeadowGrassGreen
                            else -> Color(0x33FFFFFF)
                        },
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("overlay_timer_section")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Active Timer",
                            tint = when {
                                isLowTime -> Color(0xFFFF5252)
                                isTimerRunning -> GoldAccent
                                else -> Color(0xFFA5D6A7)
                            },
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (!isTimerRunning) "TIMER" else if (isLowTime) "HURRY!" else "RUNNING",
                            color = when {
                                isLowTime -> Color(0xFFFF8A80)
                                isTimerRunning -> GoldAccent
                                else -> Color(0xFFA5D6A7)
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = timeFormatted,
                        color = when {
                            isLowTime -> Color(0xFFFF5252)
                            isTimerRunning -> Color.White
                            else -> Color(0xFFE0E0E0)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .testTag("overlay_timer_value")
                            .then(if (isLowTime) Modifier.scale(timerUrgentPulse) else Modifier)
                    )

                    Text(
                        text = if (!isTimerRunning) "Starts on whack" else if (isLowTime) "Low time warning!" else "Time remaining",
                        color = if (isLowTime) Color(0xFFFFCDD2) else Color(0xFFC8E6C9),
                        fontSize = 8.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

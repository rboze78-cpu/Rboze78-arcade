package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    val streakMultiplier = streak.coerceAtMost(10)
    val glowSpec = remember(streak) { computeComboEnergyGlow(streak) }
    val isStreakActive = glowSpec.isActive
    val isLowTime = isTimerRunning && timeRemaining <= 30
    val isLowLives = lives <= 1

    val animatedPrimaryGlow by animateColorAsState(
        targetValue = if (glowSpec.isActive) glowSpec.primaryGlowColor else Color.Transparent,
        animationSpec = tween(durationMillis = 320),
        label = "combo_primary_glow"
    )
    val animatedSecondaryGlow by animateColorAsState(
        targetValue = if (glowSpec.isActive) glowSpec.secondaryGlowColor else Color.Transparent,
        animationSpec = tween(durationMillis = 320),
        label = "combo_secondary_glow"
    )

    val heartPulse = if (isLowLives) {
        val t = rememberInfiniteTransition(label = "stats_heart_anim")
        val v by t.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(450, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heart_pulse"
        )
        v
    } else 1.0f

    val energyPulsePhase = if (glowSpec.isActive) {
        val t = rememberInfiniteTransition(label = "stats_energy_glow_anim")
        val v by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(glowSpec.pulseDurationMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "energy_pulse_phase"
        )
        v
    } else 0f

    val glowAlpha = if (glowSpec.isActive) {
        glowSpec.minGlowAlpha + (glowSpec.maxGlowAlpha - glowSpec.minGlowAlpha) * energyPulsePhase
    } else {
        0f
    }
    val flamePulse = if (glowSpec.isActive) {
        1.0f + ((glowSpec.pulseScalePeak - 1.0f) * energyPulsePhase)
    } else {
        1.0f
    }

    val milestonePopScale = remember { Animatable(1.0f) }
    LaunchedEffect(streak) {
        if (streak == 5 || streak == 10) {
            milestonePopScale.snapTo(if (streak == 10) 1.36f else 1.24f)
            milestonePopScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val timerUrgentPulse = if (isLowTime) {
        val t = rememberInfiniteTransition(label = "stats_timer_anim")
        val v by t.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "timer_pulse"
        )
        v
    } else 1.0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false }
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
                    isStreakActive -> Brush.horizontalGradient(listOf(animatedPrimaryGlow, animatedSecondaryGlow))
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
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { clip = false },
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

            // 2. STAT BLOCK 2: Current Combo Streak Multiplier with Dynamic Pulsating Energy Glow
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .graphicsLayer { clip = false }
                    .scale(milestonePopScale.value)
                    .then(
                        if (glowSpec.isActive) {
                            Modifier
                                .testTag("overlay_streak_energy_glow")
                                .semantics {
                                    contentDescription =
                                        "Combo ${streakMultiplier}x energy glow tier ${glowSpec.hueTier} brightness ${(glowSpec.intensityFraction * 100).toInt()}%"
                                }
                                .drawBehind {
                                    val spreadPx = glowSpec.auraSpreadDp.dp.toPx() * (0.85f + 0.35f * energyPulsePhase)
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val radius = (maxOf(size.width, size.height) * 0.62f) + spreadPx
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                animatedSecondaryGlow.copy(alpha = (glowAlpha * 0.72f).coerceIn(0f, 0.95f)),
                                                animatedPrimaryGlow.copy(alpha = (glowAlpha * 0.45f).coerceIn(0f, 0.85f)),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = radius
                                        ),
                                        radius = radius,
                                        center = center
                                    )
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                animatedPrimaryGlow.copy(alpha = (glowAlpha * 0.55f).coerceIn(0f, 0.9f)),
                                                animatedSecondaryGlow.copy(alpha = (glowAlpha * 0.65f).coerceIn(0f, 0.9f))
                                            )
                                        ),
                                        topLeft = Offset(-spreadPx * 0.35f, -spreadPx * 0.25f),
                                        size = androidx.compose.ui.geometry.Size(
                                            width = size.width + (spreadPx * 0.7f),
                                            height = size.height + (spreadPx * 0.5f)
                                        ),
                                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                                    )
                                }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isStreakActive) {
                                Brush.horizontalGradient(
                                    listOf(
                                        animatedPrimaryGlow.copy(alpha = (0.20f + glowSpec.intensityFraction * 0.34f).coerceIn(0.2f, 0.65f)),
                                        animatedSecondaryGlow.copy(alpha = (0.18f + glowSpec.intensityFraction * 0.36f).coerceIn(0.18f, 0.68f))
                                    )
                                )
                            } else {
                                Brush.linearGradient(listOf(Color(0x22000000), Color(0x22000000)))
                            }
                        )
                        .border(
                            width = if (isStreakActive) glowSpec.borderWidthDp.dp else 1.dp,
                            brush = if (isStreakActive) {
                                Brush.horizontalGradient(
                                    listOf(
                                        animatedPrimaryGlow.copy(alpha = (0.65f + 0.35f * energyPulsePhase).coerceIn(0.6f, 1f)),
                                        animatedSecondaryGlow.copy(alpha = (0.70f + 0.30f * energyPulsePhase).coerceIn(0.65f, 1f))
                                    )
                                )
                            } else {
                                Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x33FFFFFF)))
                            },
                            shape = RoundedCornerShape(12.dp)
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
                                text = if (glowSpec.hueTier >= 4) "⚡" else "🔥",
                                fontSize = 12.sp,
                                modifier = Modifier.scale(flamePulse)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        Text(
                            text = if (isStreakActive) "COMBO STREAK" else "MULTIPLIER",
                            color = if (isStreakActive) animatedSecondaryGlow else Color(0xFFA5D6A7),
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
                            color = if (isStreakActive) Color.White else Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .testTag("overlay_streak_multiplier_value")
                                .then(if (isStreakActive) Modifier.scale(flamePulse) else Modifier)
                        )
                        if (isStreakActive) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (glowSpec.hueTier >= 4) "SURGE" else "ACTIVE",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(animatedPrimaryGlow.copy(alpha = 0.92f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isStreakActive) "+${(streakMultiplier - 1) * 100}% SCORE BOOST" else "Chain cards to boost",
                        color = if (isStreakActive) animatedSecondaryGlow else Color(0xFF81C784),
                        fontSize = 8.sp,
                        fontWeight = if (isStreakActive) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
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

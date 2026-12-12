package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.model.GameMode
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import com.example.ui.theme.SuitRed
import kotlinx.coroutines.delay

/**
 * Calculates the number of stars earned based on game outcome and remaining time.
 * - Victory with >= 50% time remaining: 3 Stars (Master Speed Whacker)
 * - Victory with >= 20% time remaining: 2 Stars (Swift Whacker)
 * - Victory with < 20% time remaining: 1 Star (Peak Conqueror)
 * - Loss with significant progress: 1 Star (Valiant Effort)
 * - Loss with early wipeout: 0 Stars
 */
fun calculateStarsEarned(
    isVictory: Boolean,
    timeRemaining: Int,
    totalTimeLimit: Int,
    molesWhacked: Int = 0
): Int {
    if (!isVictory) {
        val timeRatio = if (totalTimeLimit > 0) timeRemaining.toFloat() / totalTimeLimit else 0f
        return if (timeRatio >= 0.3f || molesWhacked >= 14) 1 else 0
    }
    val safeTotal = if (totalTimeLimit > 0) totalTimeLimit.toFloat() else 300f
    val ratio = (timeRemaining.toFloat() / safeTotal).coerceIn(0f, 1f)

    return when {
        ratio >= 0.50f -> 3
        ratio >= 0.20f -> 2
        else -> 1
    }
}

@Composable
fun PostGameOverlay(
    isVictory: Boolean,
    isOutOfLives: Boolean,
    isTimeUp: Boolean,
    score: Int,
    highScore: Int,
    timeRemaining: Int,
    totalTimeLimit: Int,
    livesRemaining: Int,
    maxLives: Int,
    maxStreak: Int,
    molesWhacked: Int,
    currentGameMode: GameMode = GameMode.CLASSIC,
    onSelectGameMode: ((GameMode) -> Unit)? = null,
    onPlayAgainInMode: ((GameMode) -> Unit)? = null,
    onPlayAgain: () -> Unit,
    onViewLeaderboard: (() -> Unit)? = null,
    onChangeDifficulty: (() -> Unit)? = null,
    onPlayVictoryFanfare: (() -> Unit)? = null,
    onWatchAdForRevive: (() -> Unit)? = null,
    onViewVictoryRecap: (() -> Unit)? = null,
    onViewSessionReport: (() -> Unit)? = null,
    activeFriendChallenge: com.example.model.firebase.FriendChallenge? = null,
    onChallengeFriend: (() -> Unit)? = null,
    is3DGraphicsEnabled: Boolean = true
) {
    var selectedMode by remember(currentGameMode) { mutableStateOf(currentGameMode) }

    val starsEarned = remember(isVictory, timeRemaining, totalTimeLimit, molesWhacked) {
        calculateStarsEarned(isVictory, timeRemaining, totalTimeLimit, molesWhacked)
    }

    val isNewHighScore = score > 0 && score >= highScore

    // Animated star entrance scales
    val star1Scale = remember { Animatable(0f) }
    val star2Scale = remember { Animatable(0f) }
    val star3Scale = remember { Animatable(0f) }

    LaunchedEffect(isVictory) {
        if (isVictory) {
            onPlayVictoryFanfare?.invoke()
        }
    }

    LaunchedEffect(starsEarned) {
        delay(150)
        star1Scale.animateTo(1.2f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        star1Scale.animateTo(1.0f, animationSpec = tween(120))
        delay(100)
        star2Scale.animateTo(1.2f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        star2Scale.animateTo(1.0f, animationSpec = tween(120))
        delay(100)
        star3Scale.animateTo(1.2f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        star3Scale.animateTo(1.0f, animationSpec = tween(120))
    }

    // Crown / trophy pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "post_game_pulse")
    val heroPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_pulse"
    )

    val mins = timeRemaining / 60
    val secs = timeRemaining % 60
    val timeRemainingStr = String.format("%02d:%02d", mins, secs)
    val timePercent = if (totalTimeLimit > 0) ((timeRemaining.toFloat() / totalTimeLimit) * 100).toInt() else 0

    Dialog(
        onDismissRequest = onPlayAgain,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        if (isVictory) {
                            listOf(
                                Color(0xFF1B4D25),
                                MeadowDarkGreen,
                                BurrowHole
                            )
                        } else {
                            listOf(
                                Color(0xFF3E1B1B),
                                Color(0xFF241010),
                                BurrowHole
                            )
                        }
                    )
                )
                .border(
                    width = 2.5.dp,
                    brush = if (isVictory) {
                        Brush.verticalGradient(listOf(GoldAccent, GoldGlow))
                    } else {
                        Brush.verticalGradient(listOf(BombOrange, Color(0xFF8D6E63)))
                    },
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(20.dp)
                .testTag("post_game_overlay")
        ) {
            // Cascading celebratory confetti shower on victory
            if (isVictory) {
                VictoryConfettiShower(modifier = Modifier.matchParentSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Header Icon & Outcome Banner (Dancing Mole King on Victory!)
                if (isVictory) {
                    DancingMoleKingView(
                        modifier = Modifier
                            .size(110.dp)
                            .padding(bottom = 2.dp),
                        is3DGraphicsEnabled = is3DGraphicsEnabled
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FF5252))
                            .border(
                                1.5.dp,
                                Color(0xFFFF5252),
                                CircleShape
                            )
                            .scale(heroPulse),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isTimeUp -> "⏱️"
                                isOutOfLives -> "💔"
                                else -> "🔨"
                            },
                            fontSize = 32.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = when {
                        isVictory -> "ALL PEAKS CLEARED!"
                        isTimeUp -> "TIME EXPIRED!"
                        isOutOfLives -> "OUT OF LIVES!"
                        else -> "GAME OVER!"
                    },
                    color = if (isVictory) GoldAccent else Color(0xFFFF8A80),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.testTag("post_game_outcome_title")
                )

                Text(
                    text = when {
                        isVictory -> "You whacked every mole & conquered the peaks!"
                        isTimeUp -> "Ran out of time! Speed up your card chains next time!"
                        isOutOfLives -> "Ran out of hearts from deflected mis-whacks!"
                        else -> "No moves left! Keep trying to clear the board!"
                    },
                    color = if (isVictory) Color(0xFFA5D6A7) else Color(0xFFFFCDD2),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )

                // 2. Stars Earned Display (Based on Time Remaining)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("post_game_stars_section")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SPEED STARS RATING",
                            color = GoldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Star Icons Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Star 1
                            Box(modifier = Modifier.scale(star1Scale.value)) {
                                Icon(
                                    imageVector = if (starsEarned >= 1) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Star 1",
                                    tint = if (starsEarned >= 1) GoldAccent else Color.Gray,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            // Star 2
                            Box(modifier = Modifier.scale(star2Scale.value)) {
                                Icon(
                                    imageVector = if (starsEarned >= 2) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Star 2",
                                    tint = if (starsEarned >= 2) GoldAccent else Color.Gray,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            // Star 3
                            Box(modifier = Modifier.scale(star3Scale.value)) {
                                Icon(
                                    imageVector = if (starsEarned >= 3) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Star 3",
                                    tint = if (starsEarned >= 3) GoldAccent else Color.Gray,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = when (starsEarned) {
                                3 -> "⭐⭐⭐ THREE-STAR SPEED RUN!"
                                2 -> "⭐⭐ SWIFT WHACKER!"
                                1 -> if (isVictory) "⭐ PEAK CONQUEROR!" else "⭐ VALIANT EFFORT!"
                                else -> "☆☆☆ TRY AGAIN FOR 3 STARS!"
                            },
                            color = if (starsEarned > 0) GoldAccent else Color.LightGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )

                        Text(
                            text = if (isVictory) {
                                "Time remaining: $timeRemainingStr ($timePercent% left)"
                            } else {
                                "Cleared with $timeRemainingStr remaining on clock"
                            },
                            color = Color(0xFFC8E6C9),
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Final Score & New High Score Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0x33FFB300),
                                    Color(0x442E7D32)
                                )
                            )
                        )
                        .border(1.dp, GoldAccent, RoundedCornerShape(16.dp))
                        .padding(vertical = 10.dp, horizontal = 14.dp)
                        .testTag("post_game_score_box")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "FINAL SCORE",
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "$score",
                            color = GoldAccent,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("post_game_final_score_value")
                        )

                        if (isNewHighScore) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldAccent)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "🏆 NEW HIGH SCORE!",
                                    color = BurrowDirtDark,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        } else {
                            Text(
                                text = "Personal Best: $highScore",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }

                        if (activeFriendChallenge != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val beatTarget = score >= activeFriendChallenge.targetScore.toInt()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (beatTarget) Color(0xFF00E676) else Color(0xFF1976D2))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("post_game_friend_duel_banner")
                            ) {
                                Text(
                                    text = if (beatTarget) {
                                        "⚔️ BEAT ${activeFriendChallenge.creatorName.uppercase()} (${activeFriendChallenge.targetScore} PTS)!"
                                    } else {
                                        "⚔️ DUEL TARGET: ${activeFriendChallenge.targetScore} PTS (${activeFriendChallenge.challengeCode})"
                                    },
                                    color = if (beatTarget) BurrowDirtDark else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. Stats Breakdown Breakdown Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BurrowHole.copy(alpha = 0.85f))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PostGameStatRow(
                            icon = "⏱️",
                            label = "Time Remaining",
                            value = "$timeRemainingStr ($timePercent%)"
                        )
                        PostGameStatRow(
                            icon = "❤️",
                            label = "Hearts Remaining",
                            value = "$livesRemaining / $maxLives"
                        )
                        PostGameStatRow(
                            icon = "🔥",
                            label = "Best Combo Streak",
                            value = "${maxStreak}x Multiplier"
                        )
                        PostGameStatRow(
                            icon = "🔨",
                            label = "Moles Whacked",
                            value = "$molesWhacked Moles"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 5. Game Mode Selector Section (Prominent Cards on Victory, Compact Chips on Game Over)
                if (isVictory) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF13361E),
                                        Color(0xFF0D2414),
                                        BurrowHole
                                    )
                                )
                            )
                            .border(1.5.dp, GoldAccent, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                            .testTag("victory_mode_selection_section")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🏆", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "NEXT ADVENTURE MODE",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldAccent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "VICTORY 🌟",
                                    color = BurrowDirtDark,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Prominent horizontal scroll of distinct mode cards
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GameMode.values().forEach { mode ->
                                val isSelected = (mode == selectedMode)
                                val (badge, icon) = when (mode) {
                                    GameMode.CLASSIC -> Pair("SOLITAIRE", "🏔️")
                                    GameMode.DAILY_CHALLENGE -> Pair("TROPHY 🏆", "📅")
                                    GameMode.ARCADE_RUSH -> Pair("SPEED ⚡", "⚡")
                                    GameMode.BURROW_BLAST -> Pair("CHAOS 💣", "💣")
                                    GameMode.BOSS_RUSH -> Pair("EPIC BOSS", "👑")
                                }

                                Box(
                                    modifier = Modifier
                                        .width(135.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelected) Brush.verticalGradient(listOf(Color(0xFF2E7D32), Color(0xFF1B5E20)))
                                            else Brush.verticalGradient(listOf(Color(0x33000000), Color(0x66000000)))
                                        )
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) GoldAccent else Color(0x33FFFFFF),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            selectedMode = mode
                                            onSelectGameMode?.invoke(mode)
                                        }
                                        .padding(10.dp)
                                        .testTag("victory_mode_card_${mode.name.lowercase()}"),
                                    contentAlignment = Alignment.TopStart
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = icon, fontSize = 22.sp)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSelected) GoldAccent else Color(0x44FFFFFF))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = badge,
                                                    color = if (isSelected) BurrowDirtDark else Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Text(
                                            text = mode.title,
                                            color = if (isSelected) GoldAccent else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )

                                        Spacer(modifier = Modifier.height(3.dp))

                                        Text(
                                            text = mode.description,
                                            color = if (isSelected) Color(0xFFC8E6C9) else Color.LightGray,
                                            fontSize = 9.sp,
                                            maxLines = 2,
                                            lineHeight = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x33000000))
                            .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                            .testTag("end_game_mode_selection_section")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🎮 SELECT NEXT GAME MODE",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = selectedMode.title,
                                color = Color(0xFFA5D6A7),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GameMode.values().forEach { mode ->
                                val isSelected = (mode == selectedMode)
                                val chipIcon = when (mode) {
                                    GameMode.CLASSIC -> "🏔️"
                                    GameMode.DAILY_CHALLENGE -> "📅"
                                    GameMode.ARCADE_RUSH -> "⚡"
                                    GameMode.BURROW_BLAST -> "💣"
                                    GameMode.BOSS_RUSH -> "👑"
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) GoldAccent
                                            else Color(0x33FFFFFF)
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) GoldGlow else Color(0x44FFFFFF),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            selectedMode = mode
                                            onSelectGameMode?.invoke(mode)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("end_game_mode_chip_${mode.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(text = chipIcon, fontSize = 13.sp)
                                        Text(
                                            text = mode.title,
                                            color = if (isSelected) BurrowDirtDark else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = selectedMode.description,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 6. Action Buttons (Play Again & Leaderboard)
                // Second Chance Revive with Rewarded Ad
                if (!isVictory && isOutOfLives && onWatchAdForRevive != null) {
                    Button(
                        onClick = onWatchAdForRevive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("second_chance_revive_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF5252),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text("❤️", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "WATCH AD FOR +1 LIFE (REVIVE) 📺",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = {
                        if (onPlayAgainInMode != null) {
                            onPlayAgainInMode(selectedMode)
                        } else {
                            onPlayAgain()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("play_again_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = BurrowDirtDark
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = BurrowDirtDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PLAY AGAIN (${selectedMode.title.uppercase()}) 🚀",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (onViewLeaderboard != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onViewLeaderboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("view_high_scores_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "VIEW HIGH SCORES 🏆",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isVictory && onViewVictoryRecap != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onViewVictoryRecap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reopen_victory_recap_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF69F0AE)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF69F0AE))
                    ) {
                        Text(
                            text = "VICTORY RECAP vs PERSONAL BEST 🏆",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onChallengeFriend != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onChallengeFriend,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("post_game_challenge_friend_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF80D8FF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF80D8FF))
                    ) {
                        Text(
                            text = "⚔️ CHALLENGE A FRIEND (SHARE LINK)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (onViewSessionReport != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onViewSessionReport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reopen_session_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF40C4FF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF40C4FF))
                    ) {
                        Text(
                            text = "VIEW SESSION REPORT 📊",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onChangeDifficulty != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onChangeDifficulty,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("change_difficulty_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55FFFFFF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text(
                            text = "CHANGE DIFFICULTY 🎯",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostGameStatRow(
    icon: String,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = icon, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = Color(0xFFC8E6C9),
                fontSize = 12.sp
            )
        }
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.DailyStreakBonusStatus
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.LuckySpinStatus
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowBrightGreen
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

@Composable
fun DifficultySelectDialog(
    currentDifficulty: Difficulty,
    onSelectDifficulty: (Difficulty) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(MeadowDarkGreen, BurrowDirtDark)))
                .border(2.dp, GoldAccent.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Difficulty 🎯",
                        color = GoldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Difficulty.values().forEach { diff ->
                    val isSelected = diff == currentDifficulty
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MeadowGrassGreen
                                else Color(0x332E7D32)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) GoldAccent else Color(0x55FFFFFF),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onSelectDifficulty(diff)
                                onDismiss()
                            }
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when (diff) {
                                        Difficulty.EASY -> "🌱 Easy"
                                        Difficulty.MEDIUM -> "⚡ Medium"
                                        Difficulty.HARD -> "🔥 Hard"
                                    },
                                    color = if (isSelected) GoldAccent else Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${diff.scoreMultiplier}x Score",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = diff.description,
                                color = Color(0xFFC8E6C9),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGrassGreen)
                ) {
                    Text("Cancel", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun OutOfLivesDialog(
    score: Int,
    molesWhacked: Int,
    onRestart: () -> Unit,
    onViewLeaderboard: (() -> Unit)? = null
) {
    Dialog(onDismissRequest = onRestart) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(BurrowDirtDark, Color(0xFF26120E))))
                .border(2.5.dp, BombOrange, RoundedCornerShape(24.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "💔", fontSize = 48.sp)
                Text(
                    text = "OUT OF LIVES!",
                    color = BombOrange,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "You lost all your hearts from mis-whacks!",
                    color = Color(0xFFFFCCBC),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatRow(label = "Final Score", value = "$score ⭐")
                        StatRow(label = "Moles Whacked", value = "$molesWhacked 🔨")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restart_game_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BombOrange)
                ) {
                    Text(text = "TRY AGAIN 🔄", color = Color.White, fontWeight = FontWeight.Bold)
                }

                if (onViewLeaderboard != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onViewLeaderboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("view_high_scores_game_over"),
                        border = BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Text(text = "VIEW HIGH SCORES 🏆", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TimesUpDialog(
    score: Int,
    molesWhacked: Int,
    onRestart: () -> Unit,
    onViewLeaderboard: (() -> Unit)? = null
) {
    Dialog(onDismissRequest = onRestart) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(BurrowDirtDark, Color(0xFF26120E))))
                .border(2.5.dp, GoldAccent, RoundedCornerShape(24.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "⏱️", fontSize = 48.sp)
                Text(
                    text = "TIME'S UP!",
                    color = GoldAccent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "The clock ran out before you cleared the peaks!",
                    color = Color(0xFFFFE082),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatRow(label = "Final Score", value = "$score ⭐")
                        StatRow(label = "Moles Whacked", value = "$molesWhacked 🔨")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text(text = "PLAY AGAIN 🔄", color = BurrowDirtDark, fontWeight = FontWeight.Bold)
                }

                if (onViewLeaderboard != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onViewLeaderboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("view_high_scores_times_up"),
                        border = BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Text(text = "VIEW HIGH SCORES 🏆", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverDialog(
    score: Int,
    molesWhacked: Int,
    onRestart: () -> Unit,
    onViewLeaderboard: (() -> Unit)? = null
) {
    OutOfLivesDialog(
        score = score,
        molesWhacked = molesWhacked,
        onRestart = onRestart,
        onViewLeaderboard = onViewLeaderboard
    )
}

@Composable
fun RulesDialog(
    onDismiss: () -> Unit,
    onStartTutorial: (() -> Unit)? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1B3D23), BurrowDirtDark)
                    )
                )
                .border(2.dp, GoldAccent.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "How To Play 🔨",
                        color = GoldAccent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                RuleItem(
                    icon = "🐾",
                    title = "Whack-A-Mole Tri-Peaks",
                    desc = "Exposed cards pop out of their burrows! Whack any exposed card whose rank is +/-1 from the active Target Card (Aces wrap around to Kings & 2s)."
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "❤️",
                    title = "Lives & Accuracy",
                    desc = "You start with lives (5 on Easy, 3 on Medium, 2 on Hard). Mis-whacking a card that doesn't match costs 1 heart! Clear a peak to recover +1 heart."
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "⏱️",
                    title = "First-Move Timer",
                    desc = "The timer starts ONLY when you play your first card or draw! Easy has 10 min, Medium has 5 min, and Hard has a fast 2-minute limit."
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "🪨",
                    title = "Obstacle Cards (3s Whack / 5s Block)",
                    desc = "Special obstacle cards pop up randomly on the tableau! Whack them within 3 seconds to clear them for bonus points, or they cover and block that card for 5 seconds."
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "🌟",
                    title = "Power-Up: Wild Card",
                    desc = "Arms your mallet to whack ANY card regardless of rank! Charged by combo streaks or whacking golden moles."
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "↩️",
                    title = "Power-Up: Undo Move",
                    desc = "Reverses your last card whack or stock draw. If you accidentally mis-whacked, undoing also restores your lost heart!"
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "👁️",
                    title = "Power-Up: Peek Stock",
                    desc = "Sends a periscope mole to reveal the upcoming card in the draw pile for 5 seconds without consuming it!"
                )

                Spacer(modifier = Modifier.height(8.dp))

                RuleItem(
                    icon = "💣",
                    title = "Special Bomb & Joker Moles",
                    desc = "Jokers match anything. Bombs explode to clear neighboring cards in a small radius, opening up blocked peaks!"
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (onStartTutorial != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onStartTutorial()
                        },
                        border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF80D8FF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rules_replay_tutorial_button")
                    ) {
                        Text(text = "PLAY INTERACTIVE TUTORIAL 🎓", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_rules_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text(text = "LET'S WHACK!", color = BurrowDirtDark, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun RuleItem(icon: String, title: String, desc: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = icon, fontSize = 20.sp, modifier = Modifier.padding(end = 8.dp))
        Column {
            Text(text = title, color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = desc, color = Color(0xFFE8F5E9), fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
fun ModeSelectDialog(
    currentMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    onDismiss: () -> Unit,
    onOpenCalendar: (() -> Unit)? = null,
    onStartTutorial: (() -> Unit)? = null,
    isInitialSelection: Boolean = false,
    dailyStreakBonusStatus: DailyStreakBonusStatus = DailyStreakBonusStatus(),
    luckySpinStatus: LuckySpinStatus = LuckySpinStatus(),
    onOpenLuckySpin: (() -> Unit)? = null,
    onOpenFriendChallenge: (() -> Unit)? = null
) {
    BackHandler(enabled = !isInitialSelection) {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (!isInitialSelection) onDismiss()
            }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* Consume clicks within dialog card */ }
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0F2615), MeadowDarkGreen, BurrowDirtDark)))
                .border(2.5.dp, GoldAccent.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                .padding(20.dp)
                .testTag("mode_select_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🎮", fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isInitialSelection) "Choose Your Challenge!" else "Select Game Mode",
                                color = GoldAccent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = if (isInitialSelection) "Select a game mode before beginning your run" else "Switch your current play mode anytime",
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp
                        )
                    }

                    if (!isInitialSelection) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_mode_select_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                DailyStreakMainMenuCard(status = dailyStreakBonusStatus)

                if (onOpenLuckySpin != null || onOpenFriendChallenge != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenLuckySpin != null) {
                            val spinReady = luckySpinStatus.canSpinToday
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (spinReady) Color(0x44FFB300) else Color(0x33000000),
                                border = BorderStroke(
                                    width = if (spinReady) 1.5.dp else 1.dp,
                                    color = if (spinReady) GoldAccent else Color(0x44FFFFFF)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { onOpenLuckySpin() }
                                    .testTag("main_menu_lucky_spin_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text("🎡", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "LUCKY SPIN",
                                            color = if (spinReady) GoldAccent else Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = if (spinReady) "FREE SPIN READY!" else "SPUN TODAY ✔",
                                            color = if (spinReady) Color(0xFF69F0AE) else Color(0xFFA5D6A7),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (onOpenFriendChallenge != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x331976D2),
                                border = BorderStroke(1.2.dp, Color(0xFF64B5F6)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { onOpenFriendChallenge() }
                                    .testTag("main_menu_challenge_friend_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text("⚔️", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "DUEL FRIEND",
                                            color = Color(0xFF80D8FF),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "SHARE OR JOIN",
                                            color = Color(0xFFC8E6C9),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                GameMode.values().forEach { mode ->
                    val isSelected = mode == currentMode
                    val modeColor = when (mode) {
                        GameMode.BOSS_RUSH -> Color(0xFFD32F2F)
                        GameMode.ARCADE_RUSH -> BombOrange
                        GameMode.DAILY_CHALLENGE -> Color(0xFF1976D2)
                        GameMode.BURROW_BLAST -> Color(0xFF7B1FA2)
                        GameMode.CLASSIC -> MeadowGrassGreen
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) modeColor.copy(alpha = 0.35f) else Color(0x33000000))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) GoldAccent else Color(0x44FFFFFF),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onSelectMode(mode)
                                onDismiss()
                            }
                            .padding(12.dp)
                            .testTag("mode_option_${mode.name.lowercase()}")
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = when (mode) {
                                        GameMode.CLASSIC -> "🌲"
                                        GameMode.DAILY_CHALLENGE -> "📅"
                                        GameMode.ARCADE_RUSH -> "⚡"
                                        GameMode.BURROW_BLAST -> "💥"
                                        GameMode.BOSS_RUSH -> "👑"
                                    }
                                    Text(text = icon, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode.title,
                                        color = if (isSelected) GoldAccent else Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GoldAccent)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "SELECTED", color = BurrowDirtDark, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                } else if (mode == GameMode.BOSS_RUSH) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFD32F2F))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "BOSS BATTLE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                } else if (mode == GameMode.DAILY_CHALLENGE) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF1976D2))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "DAILY STREAK", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = mode.description,
                                color = Color(0xFFC8E6C9),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                if (onStartTutorial != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onStartTutorial()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mode_select_tutorial_button"),
                        border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF80D8FF))
                    ) {
                        Text(text = "PLAY GUIDED TUTORIAL 🎓", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }

                if (onOpenCalendar != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenCalendar()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_streak_calendar_from_mode_select"),
                        border = BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Text(text = "VIEW STREAK CALENDAR 📅", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        onSelectMode(currentMode)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_mode_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text(
                        text = if (isInitialSelection) "START GAME (${currentMode.title.uppercase()}) 🚀" else "CLOSE & RESUME",
                        color = BurrowDirtDark,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyStreakMainMenuCard(status: DailyStreakBonusStatus) {
    val isGlowing = status.isGlowing
    val infiniteTransition = rememberInfiniteTransition(label = "daily_streak_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val badgePulseScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    val borderBrush = if (isGlowing) {
        Brush.horizontalGradient(
            listOf(
                GoldAccent.copy(alpha = glowAlpha),
                BombOrange.copy(alpha = glowAlpha),
                GoldAccent.copy(alpha = glowAlpha)
            )
        )
    } else {
        Brush.horizontalGradient(listOf(Color(0x44A5D6A7), Color(0x44FFD700)))
    }

    val backgroundBrush = if (isGlowing) {
        Brush.horizontalGradient(listOf(Color(0xFF4A2506), Color(0xFF2D1908)))
    } else {
        Brush.horizontalGradient(listOf(Color(0x44000000), Color(0x331B3821)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isGlowing) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GoldAccent.copy(alpha = glowAlpha * 0.28f),
                                    BombOrange.copy(alpha = glowAlpha * 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundBrush)
            .border(
                width = if (isGlowing) 2.dp else 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("main_menu_daily_streak_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isGlowing) BombOrange.copy(alpha = 0.35f) else Color(0x33FFFFFF),
                    border = BorderStroke(
                        width = if (isGlowing) 1.5.dp else 1.dp,
                        color = if (isGlowing) GoldAccent.copy(alpha = glowAlpha) else Color(0x55A5D6A7)
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .then(if (isGlowing) Modifier.scale(badgePulseScale) else Modifier)
                        .then(if (isGlowing) Modifier.testTag("main_menu_daily_streak_glow") else Modifier)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = stringResource(R.string.daily_streak_title),
                            tint = if (isGlowing) GoldAccent else Color(0xFFA5D6A7),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "DAY ${status.consecutiveDays} STREAK",
                            color = if (isGlowing) GoldAccent else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (isGlowing) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(BombOrange.copy(alpha = 0.85f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.daily_streak_glowing_badge),
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Text(
                        text = if (status.isFirstWhackBonusAvailableToday) {
                            stringResource(R.string.daily_streak_first_whack_ready, status.potentialBonusCoins)
                        } else {
                            stringResource(R.string.daily_streak_first_whack_claimed, status.lastAwardedCoinsToday)
                        },
                        color = if (status.isFirstWhackBonusAvailableToday) Color(0xFFFFE082) else Color(0xFF81C784),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (!isGlowing) {
                        Text(
                            text = stringResource(R.string.daily_streak_day_one_hint),
                            color = Color(0xFFA5D6A7),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isGlowing) GoldAccent else Color(0x33FFFFFF))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("main_menu_daily_streak_multiplier"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${status.coinMultiplier}x",
                    color = if (isGlowing) BurrowDirtDark else GoldAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "1ST WHACK",
                    color = if (isGlowing) BurrowDirtDark else Color(0xFFC8E6C9),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun VictoryDialog(
    score: Int,
    maxStreak: Int,
    molesWhacked: Int,
    livesRemaining: Int,
    onPlayAgain: () -> Unit,
    onViewLeaderboard: (() -> Unit)? = null
) {
    Dialog(onDismissRequest = onPlayAgain) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1B4D25), Color(0xFF0E2713))))
                .border(3.dp, GoldAccent, RoundedCornerShape(24.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "🎉", fontSize = 48.sp)
                Text(
                    text = "ALL PEAKS CLEARED!",
                    color = GoldAccent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "You conquered the burrows!",
                    color = Color(0xFFA5D6A7),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatRow(label = "Final Score", value = "$score ⭐")
                        StatRow(label = "Best Streak", value = "x$maxStreak 🔥")
                        StatRow(label = "Lives Saved", value = "$livesRemaining ❤️")
                        StatRow(label = "Moles Whacked", value = "$molesWhacked 🔨")
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_again_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text(
                        text = "PLAY AGAIN 🚀",
                        color = BurrowDirtDark,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                if (onViewLeaderboard != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onViewLeaderboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("view_high_scores_victory"),
                        border = BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Text(text = "VIEW HIGH SCORES 🏆", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color(0xFFC8E6C9), fontSize = 13.sp)
        Text(text = value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CloudLeaderboardDialog(
    records: List<com.example.model.firebase.CloudLeaderboardEntry>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(MeadowDarkGreen, BurrowDirtDark)))
                .border(2.dp, GoldAccent.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "☁️ GLOBAL LEADERBOARD",
                        color = GoldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (records.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No cloud scores yet!\nComplete a game to submit your high score.",
                            color = Color(0xFFC8E6C9),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    records.forEachIndexed { index, record ->
                        val medal = when (index) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> "#${index + 1}"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x33000000))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = medal,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                )
                                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                                Column {
                                    Text(
                                        text = record.playerName,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${record.gameMode} • ${record.difficulty}",
                                        color = Color(0xFFA5D6A7),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = "${record.score} pts",
                                color = GoldAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text(
                        text = "CLOSE",
                        color = BurrowDirtDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

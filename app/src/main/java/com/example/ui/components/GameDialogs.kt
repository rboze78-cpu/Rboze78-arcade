package com.example.ui.components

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Difficulty
import com.example.model.GameMode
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
fun RulesDialog(onDismiss: () -> Unit) {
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

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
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
    onOpenCalendar: (() -> Unit)? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(MeadowDarkGreen, BurrowDirtDark)))
                .border(2.dp, MeadowBrightGreen.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Select Game Mode 🎮",
                    color = GoldAccent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.height(14.dp))

                GameMode.values().forEach { mode ->
                    val isSelected = mode == currentMode
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) MeadowGrassGreen else Color(0x332E7D32))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) GoldAccent else Color(0x55FFFFFF),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onSelectMode(mode)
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
                                    text = mode.title,
                                    color = if (isSelected) GoldAccent else Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isSelected) {
                                    Text(text = "CURRENT", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else if (mode == GameMode.BOSS_RUSH) {
                                    Text(text = "👑 BOSS BATTLE", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                } else if (mode == GameMode.DAILY_CHALLENGE) {
                                    Text(text = "📅 24H", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = mode.description,
                                color = Color(0xFFC8E6C9),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                if (onOpenCalendar != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenCalendar()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Text(text = "VIEW STREAK CALENDAR 📅", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGrassGreen)
                ) {
                    Text("Close", color = Color.White)
                }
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

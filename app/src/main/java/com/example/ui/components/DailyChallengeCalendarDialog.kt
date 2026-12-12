package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.window.DialogProperties
import com.example.data.DailyChallengeManager
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun DailyChallengeCalendarDialog(
    dailyChallengeManager: DailyChallengeManager,
    onStartDailyChallenge: () -> Unit,
    onChallengeFriend: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val completedDates = remember { dailyChallengeManager.getCompletedDates() }
    val currentStreak = remember { dailyChallengeManager.getCurrentStreak() }
    val bestStreak = remember { dailyChallengeManager.getBestStreak() }
    val isTodayCompleted = remember { dailyChallengeManager.isTodayCompleted() }
    val milestones = remember { dailyChallengeManager.getMilestones() }
    val todayLayoutName = remember { dailyChallengeManager.getTodayLayoutName() }

    // Calendar Calculations
    val cal = remember { Calendar.getInstance() }
    val currentYear = cal.get(Calendar.YEAR)
    val currentMonth = cal.get(Calendar.MONTH)
    val todayDayOfMonth = cal.get(Calendar.DAY_OF_MONTH)

    val monthName = remember {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    // Days in current month
    val daysInMonth = remember {
        val c = Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, 1)
        c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // First day of week offset (Sunday = 1, so 0 offset for Sunday)
    val firstDayOfWeekOffset = remember {
        val c = Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, 1)
        c.get(Calendar.DAY_OF_WEEK) - 1 // 0..6
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF132F1A),
                            BurrowDirtDark,
                            Color(0xFF1B120C)
                        )
                    )
                )
                .border(2.5.dp, GoldAccent.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(16.dp)
                .testTag("daily_calendar_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📅", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Daily Challenge",
                                color = GoldAccent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = monthName,
                                color = Color(0xFFA5D6A7),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Stats Banner: Current Streak, Best Streak, Total Cleared
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, MeadowGrassGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = BombOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(text = "STREAK", color = Color(0xFFC8E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(text = "$currentStreak Days", color = BombOrange, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Best Streak",
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(text = "BEST", color = Color(0xFFC8E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(text = "$bestStreak Days", color = GoldAccent, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Total Cleared",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(text = "CLEARED", color = Color(0xFFC8E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(text = "${dailyChallengeManager.getTotalCompleted()}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Trophy Milestones Showcase (Bronze 3d, Silver 7d, Gold 14d)
                Text(
                    text = "🏆 STREAK MILESTONE TROPHIES",
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    milestones.forEach { milestone ->
                        val isAchieved = milestone.isUnlocked
                        val progress = (currentStreak.toFloat() / milestone.targetDays).coerceIn(0f, 1f)
                        val badgeColor = Color(milestone.colorHex)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isAchieved) Color(0x33000000)
                                    else Color(0x22000000)
                                )
                                .border(
                                    width = if (isAchieved) 1.5.dp else 1.dp,
                                    color = if (isAchieved) badgeColor else Color(0x44FFFFFF),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = milestone.icon,
                                    fontSize = 26.sp,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                                Text(
                                    text = milestone.title.replace(" Trophy", ""),
                                    color = if (isAchieved) badgeColor else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${milestone.targetDays} Days",
                                    color = Color(0xFFA5D6A7),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                if (isAchieved) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF2E7D32))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(text = "UNLOCKED ✔", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = badgeColor,
                                            trackColor = Color(0x44FFFFFF)
                                        )
                                        Text(
                                            text = "$currentStreak/${milestone.targetDays}",
                                            color = Color(0x88FFFFFF),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Visual Calendar Grid
                Text(
                    text = "STREAK CALENDAR",
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Days of week header: Sun, Mon, Tue, Wed, Thu, Fri, Sat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { dayLabel ->
                        Text(
                            text = dayLabel,
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Calendar Days Grid (7 columns)
                val totalCells = firstDayOfWeekOffset + daysInMonth
                val totalRows = (totalCells + 6) / 7

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x22000000))
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (row in 0 until totalRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            for (col in 0..6) {
                                val cellIndex = row * 7 + col
                                val dayNumber = cellIndex - firstDayOfWeekOffset + 1

                                if (dayNumber in 1..daysInMonth) {
                                    val dateStr = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth + 1, dayNumber)
                                    val isCompleted = completedDates.contains(dateStr)
                                    val isToday = dayNumber == todayDayOfMonth

                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    isCompleted -> Color(0x554CAF50)
                                                    isToday -> Color(0x33FFB300)
                                                    else -> Color(0x15000000)
                                                }
                                            )
                                            .border(
                                                width = when {
                                                    isToday -> 1.5.dp
                                                    isCompleted -> 1.dp
                                                    else -> 0.5.dp
                                                },
                                                color = when {
                                                    isToday -> GoldAccent
                                                    isCompleted -> MeadowGrassGreen
                                                    else -> Color(0x22FFFFFF)
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNumber",
                                                color = when {
                                                    isCompleted -> GoldAccent
                                                    isToday -> Color.White
                                                    dayNumber < todayDayOfMonth -> Color(0xFFC8E6C9)
                                                    else -> Color(0x77FFFFFF)
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = if (isToday || isCompleted) FontWeight.Black else FontWeight.Normal
                                            )
                                            if (isCompleted) {
                                                Text(text = "🐾", fontSize = 9.sp)
                                            } else if (isToday) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(GoldAccent)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Empty placeholder cell
                                    Box(modifier = Modifier.size(38.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Today's Layout Banner & Play CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x332E7D32))
                        .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TODAY'S SPECIAL LAYOUT",
                                color = Color(0xFFA5D6A7),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = todayLayoutName,
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (isTodayCompleted) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF2E7D32))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "DONE ✔",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons
                Button(
                    onClick = {
                        onDismiss()
                        onStartDailyChallenge()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_daily_challenge_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTodayCompleted) MeadowGrassGreen else GoldAccent
                    )
                ) {
                    Text(
                        text = if (isTodayCompleted) "PLAY AGAIN (COMPLETED ✔)" else "PLAY TODAY'S CHALLENGE 🎯",
                        color = if (isTodayCompleted) Color.White else BurrowDirtDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                if (onChallengeFriend != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onChallengeFriend()
                        },
                        border = BorderStroke(1.2.dp, Color(0xFF80D8FF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF80D8FF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("challenge_friend_from_calendar_button")
                    ) {
                        Text(
                            text = "⚔️ CHALLENGE A FRIEND (SHARE LINK)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33000000))
                ) {
                    Text(text = "Close", color = Color(0xFFC8E6C9), fontSize = 12.sp)
                }
            }
        }
    }
}

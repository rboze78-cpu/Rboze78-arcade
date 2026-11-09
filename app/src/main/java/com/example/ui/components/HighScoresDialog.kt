package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.Difficulty
import com.example.model.GameSessionRecord
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.CardBorder
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HighScoresDialog(
    records: List<GameSessionRecord>,
    onClearRecords: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<Difficulty?>(null) } // null = All

    val filteredRecords = remember(records, selectedFilter) {
        if (selectedFilter == null) records
        else records.filter { it.difficulty == selectedFilter }
    }

    val totalGames = records.size
    val totalWins = records.count { it.isVictory }
    val winRate = if (totalGames > 0) ((totalWins.toFloat() / totalGames) * 100).toInt() else 0
    val bestOverallScore = records.maxOfOrNull { it.score } ?: 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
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
                .testTag("high_scores_overlay")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🏆", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Hall of Fame",
                                color = GoldAccent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "$totalGames games played • $winRate% cleared",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp).testTag("close_high_scores_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Stats Banner (Best Score, Total Wins, Max Streak)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, MeadowGrassGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "BEST SCORE", color = Color(0xFFC8E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(text = "$bestOverallScore", color = GoldAccent, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "VICTORIES", color = Color(0xFFC8E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(text = "$totalWins 🌟", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "BEST STREAK", color = Color(0xFFC8E6C9), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        val maxStreakOverall = records.maxOfOrNull { it.maxStreak } ?: 0
                        Text(text = "x$maxStreakOverall 🔥", color = BombOrange, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Tabs: All, Easy, Medium, Hard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterTab(
                        label = "All",
                        isSelected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        modifier = Modifier.weight(1f)
                    )
                    FilterTab(
                        label = "🌱 Easy",
                        isSelected = selectedFilter == Difficulty.EASY,
                        onClick = { selectedFilter = Difficulty.EASY },
                        modifier = Modifier.weight(1f)
                    )
                    FilterTab(
                        label = "⚡ Med",
                        isSelected = selectedFilter == Difficulty.MEDIUM,
                        onClick = { selectedFilter = Difficulty.MEDIUM },
                        modifier = Modifier.weight(1f)
                    )
                    FilterTab(
                        label = "🔥 Hard",
                        isSelected = selectedFilter == Difficulty.HARD,
                        onClick = { selectedFilter = Difficulty.HARD },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable List of High Scores
                if (filteredRecords.isEmpty()) {
                    // Empty state
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(text = "🦔", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No records yet!",
                                color = GoldAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Whack matching mole cards and clear peaks to establish your leaderboard high score!",
                                color = Color(0xFFC8E6C9),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("high_scores_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(filteredRecords) { index, record ->
                            ScoreRecordItem(rank = index + 1, record = record)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (records.isNotEmpty()) {
                        IconButton(
                            onClick = onClearRecords,
                            modifier = Modifier.testTag("clear_records_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear History",
                                tint = Color(0xFFFF8A80)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGrassGreen)
                    ) {
                        Text(text = "Back to Game", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) GoldAccent else Color(0x33000000))
            .border(
                width = 1.dp,
                color = if (isSelected) GoldGlow else Color(0x33FFFFFF),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) BurrowDirtDark else Color(0xFFC8E6C9),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium
        )
    }
}

@Composable
private fun ScoreRecordItem(
    rank: Int,
    record: GameSessionRecord
) {
    val rankBadge = when (rank) {
        1 -> "🥇"
        2 -> "🥈"
        3 -> "🥉"
        else -> "#$rank"
    }

    val rankColor = when (rank) {
        1 -> GoldAccent
        2 -> Color(0xFFCFD8DC)
        3 -> Color(0xFFD7CCC8)
        else -> Color(0xFFA5D6A7)
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val formattedDate = remember(record.timestamp) { dateFormatter.format(Date(record.timestamp)) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (rank == 1) Color(0x40FFD54F)
                else Color(0x2B000000)
            )
            .border(
                width = if (rank <= 3) 1.5.dp else 1.dp,
                color = if (rank <= 3) rankColor.copy(alpha = 0.7f) else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Rank & Score
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x33000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = rankBadge,
                        color = rankColor,
                        fontSize = if (rank <= 3) 16.sp else 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${record.score}",
                            color = GoldAccent,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (record.isVictory) Color(0xFF2E7D32)
                                    else Color(0xFFC62828)
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (record.isVictory) "WIN 🌟" else "LOSS 💔",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = formattedDate,
                        color = Color(0x88C8E6C9),
                        fontSize = 10.sp
                    )
                }
            }

            // Right: Difficulty, Streak, and Whacks
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when (record.difficulty) {
                                    Difficulty.EASY -> Color(0x334CAF50)
                                    Difficulty.MEDIUM -> Color(0x33FFB300)
                                    Difficulty.HARD -> Color(0x33F44336)
                                }
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = record.difficulty.title,
                            color = GoldAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "x${record.maxStreak} 🔥",
                        color = BombOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${record.molesWhacked} moles whacked 🔨",
                    color = Color(0xFFC8E6C9),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

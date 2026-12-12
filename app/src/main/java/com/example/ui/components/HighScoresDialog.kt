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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.GuestSessionManager
import com.example.model.Difficulty
import com.example.model.GameSessionRecord
import com.example.model.firebase.CloudLeaderboardEntry
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LeaderboardTab {
    GLOBAL_LEADERBOARD,
    LOCAL_HISTORY
}

@Composable
fun HighScoresDialog(
    records: List<GameSessionRecord>,
    cloudRecords: List<CloudLeaderboardEntry> = emptyList(),
    sqlRecords: List<com.example.data.db.GameResultEntity> = emptyList(),
    selectedModeFilter: String? = null,
    onSelectModeFilter: (String?) -> Unit = {},
    initialTab: LeaderboardTab = LeaderboardTab.GLOBAL_LEADERBOARD,
    isGuestMode: Boolean = false,
    onUpgradeToGoogle: () -> Unit = {},
    onClearRecords: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialTab) }
    var selectedDifficultyFilter by remember { mutableStateOf<Difficulty?>(null) } // null = All
    var guestAuthError by remember { mutableStateOf<String?>(null) }
    val currentUser = try { Firebase.auth.currentUser } catch (_: Throwable) { null }
    val isUnauthenticatedGuest = isGuestMode || currentUser == null

    val filteredLocalRecords = remember(records, selectedDifficultyFilter) {
        if (selectedDifficultyFilter == null) records
        else records.filter { it.difficulty == selectedDifficultyFilter }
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
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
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
                // Top Title & Close Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🏆", fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Hall of Fame",
                                color = GoldAccent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = if (activeTab == LeaderboardTab.GLOBAL_LEADERBOARD)
                                    "Global Live Rankings • Standard & Boss Rush"
                                else
                                    "$totalGames local games • $winRate% cleared",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_high_scores_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Navigation Tabs: Global Leaderboard vs Local History
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, MeadowGrassGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (activeTab == LeaderboardTab.GLOBAL_LEADERBOARD) GoldAccent
                                else Color.Transparent
                            )
                            .clickable { activeTab = LeaderboardTab.GLOBAL_LEADERBOARD }
                            .testTag("tab_global_leaderboard"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🌐", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Global Ranks",
                                color = if (activeTab == LeaderboardTab.GLOBAL_LEADERBOARD) BurrowDirtDark else Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (activeTab == LeaderboardTab.LOCAL_HISTORY) GoldAccent
                                else Color.Transparent
                            )
                            .clickable { activeTab = LeaderboardTab.LOCAL_HISTORY }
                            .testTag("tab_local_history"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "📜", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "My Runs",
                                color = if (activeTab == LeaderboardTab.LOCAL_HISTORY) BurrowDirtDark else Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeTab == LeaderboardTab.GLOBAL_LEADERBOARD) {
                    // Global Mode Filter Chips (Standard Mode vs Boss Rush vs All Modes)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModeFilterChip(
                            label = "🌲 Standard",
                            isSelected = selectedModeFilter == "CLASSIC",
                            onClick = { onSelectModeFilter("CLASSIC") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("filter_mode_standard")
                        )
                        ModeFilterChip(
                            label = "👑 Boss Rush",
                            isSelected = selectedModeFilter == "BOSS_RUSH",
                            onClick = { onSelectModeFilter("BOSS_RUSH") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("filter_mode_boss_rush")
                        )
                        ModeFilterChip(
                            label = "🌟 All Modes",
                            isSelected = selectedModeFilter == null,
                            onClick = { onSelectModeFilter(null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("filter_mode_all")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Cloud Leaderboard List or Guest Upgrade Prompt
                    if (isUnauthenticatedGuest) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0x44000000))
                                    .border(1.5.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                    .padding(20.dp)
                                    .testTag("guest_leaderboard_upgrade_card")
                            ) {
                                Text(text = "🌐🏆", fontSize = 42.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.guest_leaderboard_title),
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.guest_leaderboard_subtitle),
                                    color = Color(0xFFC8E6C9),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (guestAuthError != null) {
                                    Text(
                                        text = guestAuthError ?: "",
                                        color = Color(0xFFFF8B8B),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                }
                                GoogleSignInButton(
                                    onAuthSuccess = {
                                        guestAuthError = null
                                        GuestSessionManager.markUpgradedFromGuest(context)
                                        onUpgradeToGoogle()
                                        onDismiss()
                                    },
                                    onAuthError = { errorMsg ->
                                        guestAuthError = errorMsg
                                    },
                                    buttonText = stringResource(R.string.sign_in_with_google),
                                    buttonTag = "leaderboard_upgrade_google_button"
                                )
                            }
                        }
                    } else if (cloudRecords.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Text(text = "👑", fontSize = 48.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No records for this mode yet!",
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Clear peaks in Standard or Boss Rush mode to claim the #1 spot on the global leaderboard!",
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
                                .testTag("cloud_leaderboard_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(cloudRecords) { index, entry ->
                                val isCurrentPlayer = entry.userId == currentUser?.uid
                                CloudRecordItem(
                                    rank = index + 1,
                                    entry = entry,
                                    isCurrentPlayer = isCurrentPlayer
                                )
                            }
                        }
                    }
                } else {
                    // Local History View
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
                            isSelected = selectedDifficultyFilter == null,
                            onClick = { selectedDifficultyFilter = null },
                            modifier = Modifier.weight(1f)
                        )
                        FilterTab(
                            label = "🌱 Easy",
                            isSelected = selectedDifficultyFilter == Difficulty.EASY,
                            onClick = { selectedDifficultyFilter = Difficulty.EASY },
                            modifier = Modifier.weight(1f)
                        )
                        FilterTab(
                            label = "⚡ Med",
                            isSelected = selectedDifficultyFilter == Difficulty.MEDIUM,
                            onClick = { selectedDifficultyFilter = Difficulty.MEDIUM },
                            modifier = Modifier.weight(1f)
                        )
                        FilterTab(
                            label = "🔥 Hard",
                            isSelected = selectedDifficultyFilter == Difficulty.HARD,
                            onClick = { selectedDifficultyFilter = Difficulty.HARD },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (filteredLocalRecords.isEmpty()) {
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
                                    text = "No runs logged yet!",
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Whack matching mole cards and clear peaks to establish your run history!",
                                    color = Color(0xFFC8E6C9),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            if (sqlRecords.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x3300E5FF))
                                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("sql_database_status_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "💾 SQLite Room DB • ${sqlRecords.size} Match Logs",
                                            color = Color(0xFFE0F7FA),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "SYNCED LOCAL",
                                            color = Color(0xFF80D8FF),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("high_scores_list"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(filteredLocalRecords) { index, record ->
                                    ScoreRecordItem(rank = index + 1, record = record)
                                }
                            }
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
                    if (activeTab == LeaderboardTab.LOCAL_HISTORY && records.isNotEmpty()) {
                        IconButton(
                            onClick = onClearRecords,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("clear_records_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear History",
                                tint = Color(0xFFFF8A80)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGrassGreen),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dismiss_leaderboard_button")
                    ) {
                        Text(text = "Back to Game", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) GoldAccent else Color(0x33000000))
            .border(
                width = 1.dp,
                color = if (isSelected) GoldGlow else Color(0x33FFFFFF),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) BurrowDirtDark else Color(0xFFC8E6C9),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CloudRecordItem(
    rank: Int,
    entry: CloudLeaderboardEntry,
    isCurrentPlayer: Boolean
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

    val modeLabel = when (entry.gameMode) {
        "BOSS_RUSH" -> "👑 BOSS RUSH"
        "CLASSIC" -> "🌲 STANDARD"
        "ARCADE_RUSH" -> "⚡ ARCADE"
        "DAILY_CHALLENGE" -> "📅 DAILY"
        else -> entry.gameMode
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isCurrentPlayer) Color(0x4DFFD54F)
                else if (rank == 1) Color(0x33FFD54F)
                else Color(0x2B000000)
            )
            .border(
                width = if (isCurrentPlayer) 2.dp else if (rank <= 3) 1.5.dp else 1.dp,
                color = if (isCurrentPlayer) GoldAccent else if (rank <= 3) rankColor.copy(alpha = 0.8f) else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Rank & Player info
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
                            text = entry.playerName,
                            color = if (isCurrentPlayer) GoldAccent else Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCurrentPlayer) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GoldAccent)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "YOU",
                                    color = BurrowDirtDark,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x332E7D32))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = modeLabel,
                                color = Color(0xFFA5D6A7),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = "${entry.difficulty} • ${entry.molesWhacked} 🔨",
                            color = Color(0x88C8E6C9),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Right: Score & Victory badge
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.score}",
                    color = GoldAccent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (entry.maxStreak > 1) {
                        Text(
                            text = "x${entry.maxStreak} 🔥",
                            color = BombOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (entry.isVictory) {
                        Text(text = "👑 CLEAR", color = Color(0xFF81C784), fontSize = 9.sp, fontWeight = FontWeight.Black)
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
            .height(48.dp)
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

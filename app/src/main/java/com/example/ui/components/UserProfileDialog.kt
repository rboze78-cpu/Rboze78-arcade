package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.ui.graphics3d.Graphics3D.rememberSampledImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.GuestSessionManager
import com.example.data.TrophyMilestone
import com.example.model.AchievementBadge
import com.example.model.AchievementTier
import com.example.model.CareerLevelInfo
import com.example.model.CareerStatsSnapshot
import com.example.model.DailyMissionLogEntry
import com.example.model.MoleBestiaryEntry
import com.example.model.MoleCategory
import com.example.model.ProfileTab
import com.example.model.firebase.UserProfile
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowDirtLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.NumberFormat
import java.util.Locale

/**
 * Avatar option metadata.
 */
data class AvatarOption(
    val emoji: String,
    val name: String,
    val title: String
)

val AVAILABLE_AVATARS = listOf(
    AvatarOption("👑", "Mole King", "Royal Whacker"),
    AvatarOption("🦔", "Burrow Scout", "Pathfinder"),
    AvatarOption("🦊", "Fox Climber", "Cunning Trickster"),
    AvatarOption("🦉", "Wise Lookout", "Tactician"),
    AvatarOption("🧙‍♂️", "Arcane Whacker", "Mallet Mage"),
    AvatarOption("🎩", "Dapper Digger", "Gentleman"),
    AvatarOption("🐻", "Timber Bruiser", "Heavy Hitter"),
    AvatarOption("🦅", "Sky Falcon", "Eagle Eye")
)

/**
 * Comprehensive User Profile Dialog displaying player's avatar, total collected coins,
 * Daily Challenges streak & completion summary, and earned trophies showcase.
 */
@Composable
fun UserProfileDialog(
    userProfile: UserProfile?,
    coins: Int,
    highScore: Int,
    wildCards: Int,
    undoTokens: Int,
    peekTokens: Int,
    isCloudSynced: Boolean,
    isGuestMode: Boolean = false,
    selectedAvatar: String,
    totalDailyCompleted: Int,
    currentDailyStreak: Int,
    bestDailyStreak: Int,
    isTodayDailyCompleted: Boolean,
    trophies: List<TrophyMilestone>,
    achievements: List<AchievementBadge> = emptyList(),
    careerStats: CareerStatsSnapshot = CareerStatsSnapshot(),
    careerLevelInfo: CareerLevelInfo = CareerLevelInfo(),
    unclaimedAchievementsCount: Int = 0,
    bestiaryEntries: List<MoleBestiaryEntry> = emptyList(),
    discoveredMolesCount: Int = bestiaryEntries.count { it.isDiscovered },
    dailyMissionLog: List<DailyMissionLogEntry> = emptyList(),
    dailyMissionLogDate: String = "",
    unclaimedMissionLogCount: Int = dailyMissionLog.count { it.isReadyToClaim },
    initialTab: ProfileTab = ProfileTab.OVERVIEW,
    onClaimAchievement: (String) -> Unit = {},
    onClaimDailyMissionLog: (String) -> Unit = {},
    onSelectAvatar: (String) -> Unit,
    onStartDailyChallenge: () -> Unit,
    onOpenShop: () -> Unit,
    onSyncNow: () -> Unit,
    onUpgradeToGoogle: () -> Unit = {},
    onExitGuest: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val currentUser = try { Firebase.auth.currentUser } catch (e: Throwable) { null }
    val effectiveGuestMode = isGuestMode || currentUser == null
    var isAvatarPickerExpanded by remember { mutableStateOf(false) }
    var isSyncingNow by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    val activeAvatar = AVAILABLE_AVATARS.firstOrNull { it.emoji == selectedAvatar }
        ?: AvatarOption(selectedAvatar, "Champion", "Peak Solitaire Whacker")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = BurrowDirtDark),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.6f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp)
                .testTag("user_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // 1. Trophy Room Hero Header with Illustration
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    val trophyBannerBitmap = rememberSampledImageBitmap(R.drawable.img_trophy_hall_banner, maxDimensionPx = 720)
                    if (trophyBannerBitmap != null) {
                        Image(
                            bitmap = trophyBannerBitmap,
                            contentDescription = "Trophy Room Banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Contrast gradient overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x55000000),
                                        BurrowDirtDark.copy(alpha = 0.95f)
                                    )
                                )
                            )
                    )

                    // Close Button
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("close_profile_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x66000000),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("✕", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }

                    // Cloud Sync / Guest Mode Pill Badge
                    val badgeBg = when {
                        effectiveGuestMode -> Color(0xCC5D4037)
                        isCloudSynced -> Color(0x991B5E20)
                        else -> Color(0x99E65100)
                    }
                    val badgeBorder = when {
                        effectiveGuestMode -> GoldAccent
                        isCloudSynced -> Color(0xFF81C784)
                        else -> GoldAccent
                    }
                    val badgeIcon = when {
                        effectiveGuestMode -> Icons.Default.PersonOutline
                        isCloudSynced -> Icons.Default.CloudDone
                        else -> Icons.Default.CloudSync
                    }
                    val badgeText = when {
                        effectiveGuestMode -> stringResource(R.string.guest_profile_badge)
                        isCloudSynced -> "Cloud Synced"
                        else -> "Sync Pending"
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(badgeBg)
                            .border(1.dp, badgeBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .semantics(mergeDescendants = true) {}
                            .testTag(if (effectiveGuestMode) "profile_guest_status_badge" else "profile_cloud_status_badge"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = "Account Sync Status",
                            tint = if (!effectiveGuestMode && isCloudSynced) Color(0xFFA5D6A7) else GoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = badgeText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 2. Avatar & Player Identity Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Avatar Frame with Interactive Switch
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Surface(
                            shape = CircleShape,
                            color = BurrowDirtLight,
                            border = androidx.compose.foundation.BorderStroke(3.dp, GoldAccent),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(82.dp)
                                .clickable { isAvatarPickerExpanded = !isAvatarPickerExpanded }
                                .testTag("player_avatar_icon")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = selectedAvatar,
                                    fontSize = 42.sp
                                )
                            }
                        }

                        // Edit Avatar small badge button
                        Surface(
                            shape = CircleShape,
                            color = GoldAccent,
                            modifier = Modifier
                                .size(26.dp)
                                .clickable { isAvatarPickerExpanded = !isAvatarPickerExpanded }
                                .testTag("edit_avatar_badge")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Choose Avatar",
                                    tint = BurrowDirtDark,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (effectiveGuestMode) {
                            stringResource(R.string.guest_display_name)
                        } else {
                            currentUser?.displayName ?: userProfile?.displayName ?: activeAvatar.name
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("profile_display_name")
                    )

                    Text(
                        text = activeAvatar.title,
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (effectiveGuestMode) {
                        Text(
                            text = stringResource(R.string.guest_profile_subtitle),
                            color = Color(0xFFFFE082),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_guest_subtitle")
                        )
                    } else if (currentUser?.email != null) {
                        Text(
                            text = currentUser.email ?: "",
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Expandable Avatar Selector Row
                    AnimatedVisibility(visible = isAvatarPickerExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x33000000))
                                .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Choose Your Whacker Persona",
                                color = Color(0xFFC8E6C9),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(AVAILABLE_AVATARS) { option ->
                                    val isSelected = option.emoji == selectedAvatar
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) GoldAccent else BurrowDirtLight,
                                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, Color.White) else null,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clickable {
                                                onSelectAvatar(option.emoji)
                                                isAvatarPickerExpanded = false
                                            }
                                            .testTag("avatar_option_${option.name.lowercase().replace(" ", "_")}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = option.emoji, fontSize = 22.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Career Level & XP Progress Pill Card
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x5500262A)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("career_level_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⭐ LV. ${careerLevelInfo.level} • ${careerLevelInfo.rankTitle}",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.testTag("career_level_title")
                                )
                                Text(
                                    text = "${careerLevelInfo.currentLevelXp} / ${careerLevelInfo.xpForNextLevel} XP",
                                    color = Color(0xFFE0F7FA),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { careerLevelInfo.progressFraction },
                                color = Color(0xFF00E5FF),
                                trackColor = Color(0x33FFFFFF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Segmented Tab Switcher: Overview | Achievements | Bestiary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x44000000))
                            .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(4.dp)
                            .testTag("profile_tab_bar"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProfileTab.entries.forEach { tab ->
                            val isSelected = activeTab == tab
                            val tabTag = when (tab) {
                                ProfileTab.OVERVIEW -> "profile_tab_overview"
                                ProfileTab.ACHIEVEMENTS -> "profile_tab_achievements"
                                ProfileTab.BESTIARY -> "profile_tab_bestiary"
                            }
                            val tabLabel = when (tab) {
                                ProfileTab.OVERVIEW -> "🏛️ Overview"
                                ProfileTab.ACHIEVEMENTS -> "🏅 Badges"
                                ProfileTab.BESTIARY -> "🐾 Bestiary"
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) GoldAccent else Color.Transparent)
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag(tabTag),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tabLabel,
                                    color = if (isSelected) BurrowDirtDark else Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tab == ProfileTab.ACHIEVEMENTS && unclaimedAchievementsCount > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(BombOrange)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                            .testTag("achievements_tab_badge")
                                    ) {
                                        Text(
                                            text = "$unclaimedAchievementsCount",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeTab == ProfileTab.OVERVIEW) {
                    // 3. Royal Coin Vault Card (Total Collected Coins)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B3821)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldAccent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coin_vault_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x33FFD700),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🪙", fontSize = 26.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "ROYAL COIN VAULT",
                                        color = Color(0xFFA5D6A7),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "$coins COINS",
                                        color = GoldAccent,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = if (coins >= 500) "🌟 Master Treasury Tier" else "⚡ Keep Whacking to Hoard More",
                                        color = Color(0xFFE8F5E9),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenShop()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("vault_shop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "Shop",
                                    tint = BurrowDirtDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "SPEND",
                                    color = BurrowDirtDark,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3.5 Daily Mission Log (3 randomized tasks/day -> bonus coins, synced to Firestore)
                    DailyMissionLogCard(
                        entries = dailyMissionLog,
                        missionDate = dailyMissionLogDate,
                        unclaimedCount = unclaimedMissionLogCount,
                        isGuestMode = effectiveGuestMode,
                        isCloudSynced = isCloudSynced,
                        onClaimTask = onClaimDailyMissionLog
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Daily Challenges Summary Card
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x44000000)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MeadowGrassGreen.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_challenges_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Daily Challenges",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "DAILY CHALLENGES SUMMARY",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }

                                if (isTodayDailyCompleted) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x334CAF50))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Done",
                                            tint = Color(0xFF81C784),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "TODAY DONE",
                                            color = Color(0xFF81C784),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 3-Metric Metric Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricPill(
                                    icon = "🏆",
                                    label = "Completed",
                                    value = "$totalDailyCompleted Days"
                                )
                                MetricPill(
                                    icon = "🔥",
                                    label = "Active Streak",
                                    value = "$currentDailyStreak Days"
                                )
                                MetricPill(
                                    icon = "⚡",
                                    label = "Best Streak",
                                    value = "$bestDailyStreak Days"
                                )
                            }

                            if (!isTodayDailyCompleted) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onStartDailyChallenge()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGrassGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("play_today_challenge_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "PLAY TODAY'S CHALLENGE",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 5. Earned Trophies Showcase Section
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x44000000)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trophies_showcase_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Trophies",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "EARNED TROPHIES",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }

                                val unlockedCount = trophies.count { it.isUnlocked }
                                Text(
                                    text = "$unlockedCount / ${trophies.size} Unlocked",
                                    color = GoldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                trophies.forEach { trophy ->
                                    TrophyItemRow(trophy = trophy)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 6. Stats & Inventory Highlights
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatSmallCard(
                            emoji = "🏆",
                            label = "High Score",
                            value = "$highScore",
                            modifier = Modifier.weight(1f)
                        )
                        StatSmallCard(
                            emoji = "🃏",
                            label = "Wild Cards",
                            value = "$wildCards",
                            modifier = Modifier.weight(1f)
                        )
                        StatSmallCard(
                            emoji = "↩️",
                            label = "Undo Tokens",
                            value = "$undoTokens",
                            modifier = Modifier.weight(1f)
                        )
                        StatSmallCard(
                            emoji = "👁️",
                            label = "Peek Tokens",
                            value = "$peekTokens",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    } else if (activeTab == ProfileTab.ACHIEVEMENTS) {
                        // Achievements Tab Content
                        val unlockedCount = achievements.count { it.isUnlocked }
                        CareerTelemetryCard(
                            unlockedCount = unlockedCount,
                            totalCount = achievements.size,
                            readyToClaimCount = unclaimedAchievementsCount,
                            careerStats = careerStats
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0x44000000)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("achievements_list_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "MILESTONE BADGES",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Tap Claim Reward to credit coins & sync to cloud",
                                            color = Color(0xFFA5D6A7),
                                            fontSize = 10.sp
                                        )
                                    }
                                    Text(
                                        text = "$unlockedCount / ${achievements.size}",
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                }

                                achievements.forEach { badge ->
                                    AchievementMilestoneCard(
                                        badge = badge,
                                        onClaim = { onClaimAchievement(badge.id) }
                                    )
                                }
                            }
                        }
                    } else {
                        // Mole Bestiary Gallery Tab Content
                        MoleBestiarySection(
                            entries = bestiaryEntries,
                            discoveredCount = discoveredMolesCount
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 7. Account Actions Row: Guest Upgrade or Cloud Sync / Sign Out
                    if (effectiveGuestMode) {
                        if (authErrorMessage != null) {
                            Text(
                                text = authErrorMessage ?: "",
                                color = Color(0xFFFF8B8B),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        GoogleSignInButton(
                            onAuthSuccess = {
                                authErrorMessage = null
                                GuestSessionManager.markUpgradedFromGuest(context)
                                onUpgradeToGoogle()
                                onDismiss()
                            },
                            onAuthError = { errorMsg ->
                                authErrorMessage = errorMsg
                            },
                            buttonText = stringResource(R.string.sign_in_with_google),
                            buttonTag = "profile_upgrade_google_button"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    GuestSessionManager.exitGuestSession(context)
                                    onDismiss()
                                    onExitGuest()
                                },
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF8A80)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x337F2626),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_exit_guest_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Exit Guest Mode",
                                    tint = Color(0xFFFFCDD2),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.exit_guest_button),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_close_button")
                            ) {
                                Text(
                                    text = "CLOSE",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    isSyncingNow = true
                                    onSyncNow()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_sync_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sync",
                                    tint = BurrowDirtDark,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SYNC NOW",
                                    color = BurrowDirtDark,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }

                            Button(
                                onClick = {
                                    GuestSessionManager.markSignedOutFromGoogle(context)
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = coroutineScope,
                                        onSignOutComplete = onDismiss
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F2626)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign Out",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SIGN OUT",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("profile_close_button")
                        ) {
                            Text(
                                text = "CLOSE",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    icon: String,
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x33000000))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = icon, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Text(
            text = label,
            color = Color(0xFFA5D6A7),
            fontSize = 9.sp
        )
    }
}

@Composable
private fun TrophyItemRow(trophy: TrophyMilestone) {
    val isUnlocked = trophy.isUnlocked
    val trophyColor = Color(trophy.colorHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isUnlocked) Color(0x22FFFFFF) else Color(0x1A000000))
            .border(
                width = 1.dp,
                color = if (isUnlocked) trophyColor.copy(alpha = 0.8f) else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("trophy_item_${trophy.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = if (isUnlocked) trophyColor.copy(alpha = 0.25f) else Color(0x22000000),
            border = if (isUnlocked) androidx.compose.foundation.BorderStroke(1.5.dp, trophyColor) else null,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = trophy.icon,
                    fontSize = 20.sp,
                    modifier = Modifier.scale(if (isUnlocked) 1f else 0.85f)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trophy.title,
                    color = if (isUnlocked) trophyColor else Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                if (isUnlocked) {
                    Text(
                        text = "UNLOCKED 🏆",
                        color = Color(0xFF81C784),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = Color.Gray,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (trophy.progressMax > 0) "${trophy.progressCurrent}/${trophy.progressMax}" else "LOCKED",
                            color = Color.LightGray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = trophy.description,
                color = if (isUnlocked) Color(0xFFE8F5E9) else Color(0xFF888888),
                fontSize = 10.sp
            )

            // Progress bar if locked
            if (!isUnlocked && trophy.progressMax > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                val progress = (trophy.progressCurrent.toFloat() / trophy.progressMax).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = trophyColor,
                    trackColor = Color(0x33000000),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun StatSmallCard(
    emoji: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x33000000))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = emoji, fontSize = 14.sp)
        Text(
            text = value,
            color = GoldAccent,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp
        )
        Text(
            text = label,
            color = Color(0xFFA5D6A7),
            fontSize = 8.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

private fun formatAchievementNumber(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

@Composable
private fun CareerTelemetryCard(
    unlockedCount: Int,
    totalCount: Int,
    readyToClaimCount: Int,
    careerStats: CareerStatsSnapshot
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B3821)),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("career_telemetry_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CAREER TELEMETRY",
                    color = Color(0xFFA5D6A7),
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                if (readyToClaimCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BombOrange)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$readyToClaimCount READY TO CLAIM",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatSmallCard(
                    emoji = "🏅",
                    label = "Unlocked",
                    value = "$unlockedCount/$totalCount",
                    modifier = Modifier.weight(1f)
                )
                StatSmallCard(
                    emoji = "🔨",
                    label = "Total Whacks",
                    value = formatAchievementNumber(careerStats.lifetimeMolesWhacked),
                    modifier = Modifier.weight(1f)
                )
                StatSmallCard(
                    emoji = "💎",
                    label = "Lifetime Score",
                    value = formatAchievementNumber(careerStats.lifetimeScore),
                    modifier = Modifier.weight(1f)
                )
                StatSmallCard(
                    emoji = "🔥",
                    label = "Best Streak",
                    value = "${careerStats.bestMaxStreak}x",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AchievementMilestoneCard(
    badge: AchievementBadge,
    onClaim: () -> Unit
) {
    val tierColor = Color(badge.tier.badgeColorHex)
    val borderColor = when {
        badge.isReadyToClaim -> GoldAccent
        badge.isClaimed -> Color(0xFF81C784).copy(alpha = 0.7f)
        badge.isUnlocked -> tierColor.copy(alpha = 0.85f)
        else -> Color(0x2AFFFFFF)
    }
    val containerBg = when {
        badge.isReadyToClaim -> Color(0x33FFD700)
        badge.isUnlocked -> Color(0x22FFFFFF)
        else -> Color(0x18000000)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(1.2.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("achievement_item_${badge.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (badge.isUnlocked) tierColor.copy(alpha = 0.25f) else Color(0x28000000),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (badge.isUnlocked) 2.dp else 1.dp,
                    color = if (badge.isUnlocked) tierColor else Color(0x44FFFFFF)
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = badge.icon,
                        fontSize = 23.sp,
                        modifier = Modifier.scale(if (badge.isUnlocked) 1f else 0.88f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badge.title,
                        color = if (badge.isUnlocked) Color.White else Color(0xFFD0D7D1),
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tierColor.copy(alpha = 0.2f))
                            .border(1.dp, tierColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge.tier.label.uppercase(),
                            color = tierColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = badge.description,
                    color = if (badge.isUnlocked) Color(0xFFE8F5E9) else Color(0xFF9EB5A2),
                    fontSize = 11.sp
                )
            }
        }

        // Progress Bar + Numeric Telemetry
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatAchievementNumber(badge.progressCurrent)} / ${formatAchievementNumber(badge.progressTarget)}",
                    color = if (badge.isUnlocked) GoldAccent else Color(0xFFC8E6C9),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Text(
                    text = "${(badge.progressFraction * 100).toInt()}%",
                    color = if (badge.isUnlocked) Color(0xFF81C784) else Color(0xFFA5D6A7),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            LinearProgressIndicator(
                progress = { badge.progressFraction },
                color = if (badge.isClaimed) Color(0xFF81C784) else tierColor,
                trackColor = Color(0x44000000),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }

        // Reward Coin Pill & Interactive Claim Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x33000000))
                    .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🪙", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "+${formatAchievementNumber(badge.rewardCoins.toLong())} Coins",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            when {
                badge.isReadyToClaim -> {
                    Button(
                        onClick = onClaim,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("claim_achievement_${badge.id}")
                    ) {
                        Text(
                            text = "CLAIM +${badge.rewardCoins} 🪙",
                            color = BurrowDirtDark,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
                badge.isClaimed -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x334CAF50))
                            .border(1.dp, Color(0xFF81C784), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("claimed_achievement_${badge.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Claimed",
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CLAIMED",
                            color = Color(0xFF81C784),
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x22000000))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "In Progress",
                            tint = Color(0xFF9EB5A2),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "IN PROGRESS",
                            color = Color(0xFF9EB5A2),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoleBestiarySection(
    entries: List<MoleBestiaryEntry>,
    discoveredCount: Int
) {
    var selectedCategory by remember { mutableStateOf<MoleCategory?>(null) }
    val totalCount = entries.size.coerceAtLeast(1)
    val progressFraction = (discoveredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val filteredEntries = remember(entries, selectedCategory) {
        if (selectedCategory == null) entries else entries.filter { it.category == selectedCategory }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x44000000)),
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mole_bestiary_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mole_bestiary_title),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                    Text(
                        text = stringResource(R.string.mole_bestiary_subtitle),
                        color = Color(0xFFA5D6A7),
                        fontSize = 10.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33FFD700))
                        .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("bestiary_discovery_counter")
                ) {
                    Text(
                        text = "$discoveredCount / ${entries.size} Discovered",
                        color = GoldAccent,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = GoldAccent,
                trackColor = Color(0x33FFFFFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            // Category Filter Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    BestiaryFilterChip(
                        label = "All (${entries.size})",
                        isSelected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        tag = "bestiary_filter_all"
                    )
                }
                items(MoleCategory.entries) { category ->
                    BestiaryFilterChip(
                        label = category.label,
                        isSelected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        tag = "bestiary_filter_${category.name.lowercase()}"
                    )
                }
            }

            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No mole species in this category yet.",
                        color = Color(0xFFA5D6A7),
                        fontSize = 12.sp
                    )
                }
            } else {
                // 2-Column Bestiary Gallery
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredEntries.chunked(2).forEach { rowEntries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowEntries.forEach { entry ->
                                MoleBestiaryGalleryCard(
                                    entry = entry,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowEntries.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BestiaryFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isSelected) GoldAccent else Color(0x33000000),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isSelected) GoldAccent else Color(0x44FFFFFF)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) BurrowDirtDark else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MoleBestiaryGalleryCard(
    entry: MoleBestiaryEntry,
    modifier: Modifier = Modifier
) {
    val categoryColor = Color(entry.category.accentColorHex)
    val rarityColor = Color(entry.rarity.badgeColorHex)
    val borderColor = if (entry.isDiscovered) categoryColor.copy(alpha = 0.8f) else Color(0x2AFFFFFF)
    val bgColor = if (entry.isDiscovered) Color(0x28FFFFFF) else Color(0x18000000)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.2.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(10.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("bestiary_entry_${entry.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = if (entry.isDiscovered) categoryColor.copy(alpha = 0.22f) else Color(0x2A000000),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (entry.isDiscovered) 1.5.dp else 1.dp,
                    color = if (entry.isDiscovered) rarityColor else Color(0x44FFFFFF)
                ),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (entry.isDiscovered) entry.emoji else "❓",
                        fontSize = 22.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(rarityColor.copy(alpha = if (entry.isDiscovered) 0.2f else 0.1f))
                    .border(
                        width = 0.8.dp,
                        color = rarityColor.copy(alpha = if (entry.isDiscovered) 0.75f else 0.35f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = entry.category.label.uppercase(),
                    color = if (entry.isDiscovered) rarityColor else Color(0xFF9EB5A2),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Text(
            text = if (entry.isDiscovered) entry.name else "Undiscovered Mole",
            color = if (entry.isDiscovered) Color.White else Color(0xFFB0BEC5),
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = if (entry.isDiscovered) {
                entry.description
            } else {
                "${stringResource(R.string.mole_bestiary_undiscovered_hint)} ${entry.habitatHint}"
            },
            color = if (entry.isDiscovered) Color(0xFFE8F5E9) else Color(0xFF90A4AE),
            fontSize = 10.sp,
            lineHeight = 14.sp
        )

        if (entry.isDiscovered && entry.discoveryDateLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x331B5E20))
                    .border(1.dp, Color(0xFF81C784).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Discovered ${entry.discoveryDateLabel}",
                    color = Color(0xFFA5D6A7),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x22000000))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Undiscovered",
                    tint = Color(0xFF90A4AE),
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Undiscovered",
                    color = Color(0xFF90A4AE),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DailyMissionLogCard(
    entries: List<DailyMissionLogEntry>,
    missionDate: String,
    unclaimedCount: Int,
    isGuestMode: Boolean,
    isCloudSynced: Boolean,
    onClaimTask: (String) -> Unit
) {
    val completedCount = entries.count { it.isCompleted }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x44000000)),
        border = androidx.compose.foundation.BorderStroke(
            width = if (unclaimedCount > 0) 1.5.dp else 1.dp,
            color = if (unclaimedCount > 0) GoldAccent else GoldAccent.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_daily_mission_log_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📜", fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.daily_mission_log_title),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isGuestMode) {
                            stringResource(R.string.daily_mission_log_guest_subtitle)
                        } else {
                            stringResource(R.string.daily_mission_log_subtitle)
                        },
                        color = if (!isGuestMode && isCloudSynced) Color(0xFFA5D6A7) else Color(0xFFFFE082),
                        fontSize = 10.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x33FFD700))
                            .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .semantics(mergeDescendants = true) {}
                            .testTag("mission_log_summary_counter")
                    ) {
                        Text(
                            text = "$completedCount / ${entries.size} Done",
                            color = GoldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    if (missionDate.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = missionDate,
                            color = Color(0xFF9EB5A2),
                            fontSize = 9.sp,
                            modifier = Modifier.testTag("mission_log_date_badge")
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                Text(
                    text = "Generating today's 3 mission tasks...",
                    color = Color(0xFFA5D6A7),
                    fontSize = 11.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entries.forEach { entry ->
                        DailyMissionLogRow(
                            entry = entry,
                            onClaim = { onClaimTask(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMissionLogRow(
    entry: DailyMissionLogEntry,
    onClaim: () -> Unit
) {
    val borderColor = when {
        entry.isReadyToClaim -> GoldAccent
        entry.isClaimed -> Color(0xFF81C784).copy(alpha = 0.7f)
        else -> Color(0x2EFFFFFF)
    }
    val rowBg = when {
        entry.isReadyToClaim -> Color(0x2AFFD700)
        entry.isClaimed -> Color(0x221B5E20)
        else -> Color(0x22000000)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(10.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("mission_log_item_${entry.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (entry.isCompleted) Color(0x33FFD700) else Color(0x22000000),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (entry.isCompleted) GoldAccent else Color(0x33FFFFFF)
                ),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = entry.iconEmoji, fontSize = 18.sp)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.description,
                    color = Color(0xFFC8E6C9),
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "${entry.currentProgress}/${entry.target}",
                color = if (entry.isCompleted) GoldAccent else Color(0xFFE8F5E9),
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
        }

        LinearProgressIndicator(
            progress = { entry.progressFraction },
            color = if (entry.isClaimed) Color(0xFF81C784) else GoldAccent,
            trackColor = Color(0x33FFFFFF),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x33000000))
                    .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "+${entry.rewardCoins} Coins",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            when {
                entry.isReadyToClaim -> {
                    Button(
                        onClick = onClaim,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("claim_mission_log_${entry.id}")
                    ) {
                        Text(
                            text = "CLAIM +${entry.rewardCoins} 🪙",
                            color = BurrowDirtDark,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
                entry.isClaimed -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x334CAF50))
                            .border(1.dp, Color(0xFF81C784), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("claimed_mission_log_${entry.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Claimed",
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CLAIMED",
                            color = Color(0xFF81C784),
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        )
                    }
                }
                else -> {
                    Text(
                        text = "IN PROGRESS",
                        color = Color(0xFF9EB5A2),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.testTag("in_progress_mission_log_${entry.id}")
                    )
                }
            }
        }
    }
}

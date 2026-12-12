package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ChallengeDeepLinkHelper
import com.example.model.Difficulty
import com.example.model.FriendChallengeTab
import com.example.model.firebase.FriendChallenge
import com.example.model.firebase.FriendChallengeAttempt
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

@Composable
fun FriendChallengeDialog(
    initialTab: FriendChallengeTab = FriendChallengeTab.CREATE_SHARE,
    todayLayoutName: String,
    currentDifficulty: Difficulty,
    lastDailyBestScore: Int,
    inputCode: String,
    viewedChallenge: FriendChallenge?,
    viewedAttempts: List<FriendChallengeAttempt>,
    myCreatedChallenges: List<FriendChallenge>,
    isLoading: Boolean,
    errorMessage: String?,
    isGuestMode: Boolean,
    onUpdateInputCode: (String) -> Unit,
    onPublishChallenge: () -> Unit,
    onLookupChallenge: (String) -> Unit,
    onSelectMyChallenge: (FriendChallenge) -> Unit,
    onAcceptChallenge: (FriendChallenge) -> Unit,
    onShareChallenge: (FriendChallenge) -> Unit,
    onCopyChallengeLink: (FriendChallenge) -> Unit,
    onUpgradeToGoogle: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF102A18),
                            MeadowDarkGreen,
                            BurrowDirtDark
                        )
                    )
                )
                .border(2.dp, GoldAccent.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(16.dp)
                .testTag("friend_challenge_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text("⚔️", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.friend_challenge_title),
                                color = GoldAccent,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = stringResource(R.string.friend_challenge_subtitle),
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("close_friend_challenge_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Friend Challenge",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x33000000))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChallengeTabChip(
                        label = "📤 Share Daily Board",
                        selected = selectedTab == FriendChallengeTab.CREATE_SHARE,
                        onClick = { selectedTab = FriendChallengeTab.CREATE_SHARE },
                        tag = "friend_challenge_tab_create",
                        modifier = Modifier.weight(1f)
                    )
                    ChallengeTabChip(
                        label = "🎯 Join Friend Duel",
                        selected = selectedTab == FriendChallengeTab.JOIN_DUEL,
                        onClick = { selectedTab = FriendChallengeTab.JOIN_DUEL },
                        tag = "friend_challenge_tab_join",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isGuestMode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x33FF9800),
                        border = BorderStroke(1.dp, BombOrange.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("friend_challenge_guest_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Google Sign-In unlocks cloud Friend Challenges so friends can open your deep-link and post duel scores.",
                                color = Color(0xFFFFE082),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Button(
                                onClick = onUpgradeToGoogle,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = BurrowDirtDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("friend_challenge_guest_upgrade_button")
                            ) {
                                Text(
                                    text = "SIGN IN WITH GOOGLE TO DUEL 🔐",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x44D32F2F),
                        border = BorderStroke(1.dp, Color(0xFFFF8A80)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("friend_challenge_error_banner")
                    ) {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFFFCDD2),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == FriendChallengeTab.CREATE_SHARE) {
                        // Today's Daily Challenge Summary Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BurrowHole.copy(alpha = 0.85f),
                            border = BorderStroke(1.2.dp, MeadowGrassGreen.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "TODAY'S SEEDED DAILY BOARD",
                                    color = Color(0xFFA5D6A7),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = todayLayoutName,
                                    color = GoldAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Difficulty: ${currentDifficulty.title}",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Target Score: $lastDailyBestScore pts",
                                        color = Color(0xFF69F0AE),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(
                                    text = if (lastDailyBestScore > 0) {
                                        "Your highest Daily score today ($lastDailyBestScore pts) will be set as the target for friends!"
                                    } else {
                                        "Publish now with an open 0-pt duel or play Daily Challenge first to set a high score target."
                                    },
                                    color = Color(0xFFC8E6C9),
                                    fontSize = 11.sp
                                )

                                Button(
                                    onClick = onPublishChallenge,
                                    enabled = !isLoading,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldAccent,
                                        contentColor = BurrowDirtDark
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("publish_friend_challenge_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            color = BurrowDirtDark,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "PUBLISH & GENERATE DEEP-LINK 🚀",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        if (viewedChallenge != null) {
                            ViewedChallengeDetailCard(
                                challenge = viewedChallenge,
                                attempts = viewedAttempts,
                                onShare = { onShareChallenge(viewedChallenge) },
                                onCopyLink = { onCopyChallengeLink(viewedChallenge) },
                                onAcceptDuel = { onAcceptChallenge(viewedChallenge) }
                            )
                        }

                        if (myCreatedChallenges.isNotEmpty()) {
                            Text(
                                text = "YOUR SHARED CHALLENGES",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp
                            )
                            myCreatedChallenges.forEach { item ->
                                val isSelected = viewedChallenge?.challengeCode == item.challengeCode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) Color(0x442E7D32) else Color(0x33000000),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) GoldAccent else Color(0x33FFFFFF)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectMyChallenge(item) }
                                        .padding(2.dp)
                                        .testTag("my_challenge_item_${item.challengeCode}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${item.challengeCode} • ${item.difficulty}",
                                                color = GoldAccent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "${item.layoutName} (${item.dailyDate})",
                                                color = Color(0xFFC8E6C9),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "🎯 ${item.targetScore}",
                                            color = Color(0xFF69F0AE),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // JOIN DUEL TAB
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BurrowHole.copy(alpha = 0.85f),
                            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ENTER CODE OR DEEP-LINK",
                                    color = GoldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.7.sp
                                )
                                OutlinedTextField(
                                    value = inputCode,
                                    onValueChange = onUpdateInputCode,
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = "e.g. PEAK-A1B2C3 or whackapeak://challenge/...",
                                            color = Color(0x88FFFFFF),
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = GoldAccent,
                                        unfocusedBorderColor = Color(0x66FFFFFF),
                                        cursorColor = GoldAccent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("friend_challenge_code_input")
                                )

                                Button(
                                    onClick = { onLookupChallenge(inputCode) },
                                    enabled = !isLoading,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MeadowGrassGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("lookup_friend_challenge_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "LOAD FRIEND CHALLENGE 🔍",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        if (viewedChallenge != null) {
                            ViewedChallengeDetailCard(
                                challenge = viewedChallenge,
                                attempts = viewedAttempts,
                                onShare = { onShareChallenge(viewedChallenge) },
                                onCopyLink = { onCopyChallengeLink(viewedChallenge) },
                                onAcceptDuel = { onAcceptChallenge(viewedChallenge) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) GoldAccent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) BurrowDirtDark else Color(0xFFC8E6C9),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ViewedChallengeDetailCard(
    challenge: FriendChallenge,
    attempts: List<FriendChallengeAttempt>,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onAcceptDuel: () -> Unit
) {
    val deepLink = ChallengeDeepLinkHelper.buildDeepLink(challenge.challengeCode)
    val shareUrl = ChallengeDeepLinkHelper.buildShareUrl(challenge.challengeCode)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF163220),
        border = BorderStroke(1.8.dp, GoldAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("viewed_friend_challenge_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x44FFB300))
                            .border(1.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = challenge.creatorAvatar.ifBlank { "👑" }, fontSize = 20.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${challenge.creatorName}'s Duel",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${challenge.layoutName} • ${challenge.difficulty}",
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldAccent,
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("friend_challenge_code_badge")
                ) {
                    Text(
                        text = challenge.challengeCode,
                        color = BurrowDirtDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Target Score + Deep-link box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x33000000),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TARGET SCORE TO BEAT",
                            color = Color(0xFFC8E6C9),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "🎯 ${challenge.targetScore} pts",
                            color = GoldAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "Deep-link: $deepLink",
                        color = Color(0xFF80D8FF),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Web Link: $shareUrl",
                        color = Color(0xFFA5D6A7),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Share & Copy buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onShare,
                    border = BorderStroke(1.2.dp, GoldAccent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("share_friend_challenge_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SHARE LINK", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }

                OutlinedButton(
                    onClick = onCopyLink,
                    border = BorderStroke(1.2.dp, Color(0xFF80D8FF)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF80D8FF)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("copy_friend_challenge_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("COPY LINK", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }

            // Accept & Play Duel CTA
            Button(
                onClick = onAcceptDuel,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00E676),
                    contentColor = Color(0xFF062010)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("accept_friend_challenge_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PLAY THIS EXACT BOARD ⚔️",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Friend Attempts Standings
            Text(
                text = "DUEL STANDINGS (${attempts.size})",
                color = GoldAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.7.sp
            )

            if (attempts.isEmpty()) {
                Text(
                    text = "No friend runs posted yet. Share the link or play the board first!",
                    color = Color(0xFFC8E6C9),
                    fontSize = 11.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    attempts.forEachIndexed { index, attempt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x33000000))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = when (index) {
                                        0 -> "🥇"
                                        1 -> "🥈"
                                        2 -> "🥉"
                                        else -> "#${index + 1}"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = attempt.playerAvatar.ifBlank { "👑" }, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = attempt.playerName,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (attempt.beatTarget) "BEAT TARGET ✔" else "CHALLENGER",
                                        color = if (attempt.beatTarget) Color(0xFF69F0AE) else Color(0xFFA5D6A7),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            Text(
                                text = "${attempt.score} pts",
                                color = GoldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComparisonOutcome
import com.example.model.RecapMetricComparison
import com.example.model.VictoryRecapData
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowGrassGreen
import java.text.NumberFormat
import java.util.Locale

/**
 * Post-celebration 'Victory Recap' screen comparing the current winning round's
 * performance against the player's all-time personal best benchmarks.
 */
@Composable
fun VictoryRecapScreen(
    recap: VictoryRecapData,
    onContinueToRewards: () -> Unit,
    onViewSessionReport: () -> Unit,
    onPlayAgain: () -> Unit,
    activeFriendChallenge: com.example.model.firebase.FriendChallenge? = null,
    onChallengeFriend: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val badgeScale = remember(recap) { Animatable(0.7f) }
    val barReveal = remember(recap) { Animatable(0f) }

    LaunchedEffect(recap) {
        badgeScale.snapTo(0.7f)
        barReveal.snapTo(0f)
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        barReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val gradeColor = Color(recap.grade.badgeColorHex)
    val hasNewBest = recap.newRecordsCount > 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF60A1D12),
                        Color(0xF8152B1B),
                        Color(0xFA140D07)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("victory_recap_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Victory Recap Hero Header
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF173120)),
                border = BorderStroke(
                    width = 1.6.dp,
                    brush = Brush.horizontalGradient(
                        listOf(GoldAccent, Color(0xFF00E676), GoldAccent)
                    )
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (hasNewBest) {
                                    GoldAccent.copy(alpha = 0.22f)
                                } else {
                                    MeadowGrassGreen.copy(alpha = 0.28f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (hasNewBest) GoldAccent else Color(0xFF69F0AE)
                                ),
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("victory_recap_records_pill")
                            ) {
                                Text(
                                    text = recap.headlineBanner,
                                    color = if (hasNewBest) GoldAccent else Color(0xFF69F0AE),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Victory Recap",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.testTag("victory_recap_title")
                            )
                            Text(
                                text = "${recap.gameMode.title} • ${recap.difficulty.title} • Victory #${recap.totalVictories}",
                                color = Color(0xFFC8E6C9),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Trophy / Stars + Grade Medallion
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.scale(badgeScale.value)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(gradeColor.copy(alpha = 0.18f))
                                    .border(2.dp, gradeColor, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "Victory Trophy",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        imageVector = if (idx < recap.starsEarned) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        tint = if (idx < recap.starsEarned) GoldAccent else Color.Gray,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = recap.subtitleSummary,
                        color = Color(0xFFE8F5E9),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            if (activeFriendChallenge != null) {
                val beatTarget = recap.score >= activeFriendChallenge.targetScore.toInt()
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF132D3B)),
                    border = BorderStroke(
                        1.5.dp,
                        if (beatTarget) Color(0xFF00E676) else Color(0xFF80D8FF)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("victory_recap_friend_duel_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "⚔️ FRIEND DUEL • ${activeFriendChallenge.challengeCode}",
                                color = Color(0xFF80D8FF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "vs ${activeFriendChallenge.creatorName} (${activeFriendChallenge.targetScore} pts)",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (beatTarget) Color(0xFF00E676) else GoldAccent
                        ) {
                            Text(
                                text = if (beatTarget) "TARGET BEATEN 🏆" else "DUEL POSTED ✔",
                                color = Color(0xFF051A0D),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Hero Score Duel Card (This Round vs All-Time Personal Best)
            val scoreCmp = recap.scoreComparison
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2A16)),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (scoreCmp.isNewRecord) GoldAccent else Color(0xFF69F0AE).copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("victory_recap_score_duel_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🏆 SCORE SHOWDOWN",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp
                        )
                        OutcomeDeltaPill(
                            text = scoreCmp.deltaFormatted,
                            outcome = scoreCmp.outcome,
                            tag = "victory_recap_score_delta"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Current Round Score Tile
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x4400E676))
                                .border(1.dp, Color(0xFF00E676).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                                .semantics(mergeDescendants = true) {}
                                .testTag("victory_recap_current_score"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "THIS ROUND",
                                color = Color(0xFFB9F6CA),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = scoreCmp.currentFormatted,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Text(
                            text = "VS",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )

                        // All-Time Personal Best Tile
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x33FFB300))
                                .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                                .semantics(mergeDescendants = true) {}
                                .testTag("victory_recap_best_score"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (scoreCmp.outcome == ComparisonOutcome.NEW_PERSONAL_BEST) {
                                    "PREVIOUS PB"
                                } else {
                                    "ALL-TIME BEST"
                                },
                                color = Color(0xFFFFECB3),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = scoreCmp.personalBestFormatted,
                                color = GoldAccent,
                                fontSize = if (recap.previousBestScore > 0) 22.sp else 16.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    ComparisonDualBars(
                        currentRatio = scoreCmp.currentProgressRatio * barReveal.value,
                        bestRatio = scoreCmp.bestProgressRatio * barReveal.value,
                        isNewBest = scoreCmp.isNewRecord
                    )

                    Text(
                        text = "Updated All-Time High Score: ${numberFormat.format(recap.allTimeBestScore)} pts",
                        color = Color(0xFFC8E6C9),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Head-to-Head Performance Benchmarks List
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF132619)),
                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("victory_recap_metrics_card")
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
                            text = "ROUND VS PERSONAL BEST",
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "THIS ROUND  |  ALL-TIME PB",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    recap.metricComparisons.forEach { comparison ->
                        VictoryRecapMetricRow(
                            comparison = comparison,
                            revealProgress = barReveal.value
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 4. Footer CTAs (all >= 48.dp touch target)
            Button(
                onClick = onContinueToRewards,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = BurrowDirtDark
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("victory_recap_continue_button")
            ) {
                Text(
                    text = "CONTINUE TO REWARDS & MODES",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Continue to rewards and modes",
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onViewSessionReport,
                    border = BorderStroke(1.2.dp, Color(0xFF40C4FF)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF40C4FF)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("victory_recap_session_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "FULL REPORT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onPlayAgain,
                    border = BorderStroke(1.2.dp, Color(0x88FFFFFF)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("victory_recap_play_again_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "PLAY AGAIN",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onChallengeFriend != null) {
                OutlinedButton(
                    onClick = onChallengeFriend,
                    border = BorderStroke(1.2.dp, Color(0xFF80D8FF)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF80D8FF)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("victory_recap_challenge_friend_button")
                ) {
                    Text(
                        text = "⚔️ CHALLENGE A FRIEND WITH TODAY'S BOARD",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun VictoryRecapMetricRow(
    comparison: RecapMetricComparison,
    revealProgress: Float
) {
    val containerBg = if (comparison.isNewRecord) Color(0x22FFD700) else Color(0x28000000)
    val borderColor = if (comparison.isNewRecord) GoldAccent.copy(alpha = 0.55f) else Color(0x24FFFFFF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("victory_recap_row_${comparison.key}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = comparison.icon, fontSize = 15.sp)
                Text(
                    text = comparison.label,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutcomeDeltaPill(
                text = comparison.deltaFormatted,
                outcome = comparison.outcome,
                tag = "victory_recap_delta_${comparison.key}"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Round: ${comparison.currentFormatted}",
                color = if (comparison.isNewRecord) Color(0xFF69F0AE) else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Best: ${comparison.personalBestFormatted}",
                color = GoldAccent.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        ComparisonDualBars(
            currentRatio = comparison.currentProgressRatio * revealProgress,
            bestRatio = comparison.bestProgressRatio * revealProgress,
            isNewBest = comparison.isNewRecord
        )
    }
}

@Composable
private fun ComparisonDualBars(
    currentRatio: Float,
    bestRatio: Float,
    isNewBest: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Current round bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x22FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(currentRatio.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isNewBest) {
                                listOf(Color(0xFF00E676), GoldAccent)
                            } else {
                                listOf(Color(0xFF40C4FF), Color(0xFF69F0AE))
                            }
                        )
                    )
            )
        }
        // All-Time Personal Best bar (shown if prior best exists)
        if (bestRatio > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x18FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bestRatio.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(GoldAccent.copy(alpha = 0.72f))
                )
            }
        }
    }
}

@Composable
private fun OutcomeDeltaPill(
    text: String,
    outcome: ComparisonOutcome,
    tag: String
) {
    val (bgColor, textColor) = when (outcome) {
        ComparisonOutcome.FIRST_RECORD -> Color(0xFF00C853) to Color(0xFF051A0D)
        ComparisonOutcome.NEW_PERSONAL_BEST -> GoldAccent to BurrowDirtDark
        ComparisonOutcome.TIED_PERSONAL_BEST -> Color(0xFF40C4FF) to Color(0xFF051B26)
        ComparisonOutcome.CHALLENGING_BEST -> Color(0x33FFFFFF) to Color(0xFFE0E0E0)
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .testTag(tag)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

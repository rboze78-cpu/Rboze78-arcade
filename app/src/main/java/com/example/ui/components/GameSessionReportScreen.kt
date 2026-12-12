package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameSessionReport
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowGrassGreen
import java.text.NumberFormat
import java.util.Locale

/**
 * Full-screen analytical 'Game Session Report' triggered after each round,
 * detailing accuracy percentage, average whacking speed, and total combo efficiency.
 */
@Composable
fun GameSessionReportScreen(
    report: GameSessionReport,
    onContinueToSummary: () -> Unit,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradeScale = remember(report) { Animatable(0.6f) }
    val gaugeProgress = remember(report) { Animatable(0f) }

    LaunchedEffect(report) {
        gradeScale.snapTo(0.6f)
        gaugeProgress.snapTo(0f)
        gradeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        gaugeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
        )
    }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val gradeColor = Color(report.grade.badgeColorHex)
    val accentBorder = if (report.isVictory) GoldAccent else Color(0xFFFF8A65)

    val accuracyFormatted = String.format(Locale.US, "%.1f%%", report.accuracyPercentage)
    val speedFormatted = if (report.validWhackActions > 0 || report.molesWhacked > 0) {
        String.format(Locale.US, "%.2fs", report.averageWhackSpeedSeconds)
    } else {
        "—"
    }
    val wpmFormatted = String.format(Locale.US, "%.1f / min", report.whacksPerMinute)
    val comboFormatted = String.format(Locale.US, "%.1f%%", report.comboEfficiencyPercentage)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF50B1D13),
                        Color(0xF7162A1B),
                        Color(0xFA120C08)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("game_session_report_screen"),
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
            // 1. Report Hero Header Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF162C1C)),
                border = BorderStroke(1.5.dp, accentBorder.copy(alpha = 0.85f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = (if (report.isVictory) MeadowGrassGreen else Color(0xFFE65100)).copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                if (report.isVictory) Color(0xFF69F0AE) else Color(0xFFFFAB91)
                            )
                        ) {
                            Text(
                                text = if (report.isVictory) "PEAKS CLEARED • ROUND VICTORY" else "ROUND COMPLETE • ANALYSIS",
                                color = if (report.isVictory) Color(0xFF69F0AE) else Color(0xFFFFCCBC),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Game Session Report",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("session_report_title")
                        )
                        Text(
                            text = "${report.gameMode.title} • ${report.difficulty.title} • ${numberFormat.format(report.score)} pts",
                            color = Color(0xFFC8E6C9),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Performance Grade Medallion
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.scale(gradeScale.value)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = gradeColor.copy(alpha = 0.18f),
                            border = BorderStroke(2.5.dp, gradeColor),
                            modifier = Modifier
                                .size(68.dp)
                                .semantics(mergeDescendants = true) {}
                                .testTag("session_report_grade_badge")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = report.grade.letter,
                                    color = gradeColor,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 26.sp
                                )
                                Text(
                                    text = "GRADE",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = report.grade.label,
                            color = gradeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 2. Accuracy & Whacking Speed Top Analytical Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Accuracy Percentage Card with Radial Gauge
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D3422)),
                    border = BorderStroke(1.dp, Color(0xFF00E676).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_report_accuracy_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ReportMetricLabel(
                            icon = Icons.Default.TrackChanges,
                            title = "ACCURACY",
                            tint = Color(0xFF69F0AE)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val animSweep = ((report.accuracyPercentage / 100f) * gaugeProgress.value).coerceIn(0f, 1f)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(86.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 9.dp.toPx()
                                drawArc(
                                    color = Color(0x33FFFFFF),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color(0xFF00E676),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = accuracyFormatted,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.testTag("session_report_accuracy_value")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${report.validWhackActions}/${report.totalAttempts} hits • ${report.misWhackAttempts} miss",
                            color = Color(0xFFC8E6C9),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Average Whacking Speed Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D303A)),
                    border = BorderStroke(1.dp, Color(0xFF40C4FF).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_report_speed_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ReportMetricLabel(
                            icon = Icons.Default.Speed,
                            title = "AVG SPEED",
                            tint = Color(0xFF40C4FF)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(Color(0x2240C4FF))
                                .border(2.5.dp, Color(0xFF40C4FF).copy(alpha = 0.7f), CircleShape)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = speedFormatted,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.testTag("session_report_speed_value")
                                )
                                Text(
                                    text = "per whack",
                                    color = Color(0xFFB3E5FC),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        val fastestText = report.fastestWhackIntervalSeconds?.let {
                            String.format(Locale.US, " • Best %.2fs", it)
                        } ?: ""
                        Text(
                            text = "$wpmFormatted$fastestText",
                            color = Color(0xFFB3E5FC),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Total Combo Efficiency Breakdown Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2113)),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_report_combo_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReportMetricLabel(
                            icon = Icons.Default.Bolt,
                            title = "TOTAL COMBO EFFICIENCY",
                            tint = GoldAccent
                        )
                        Text(
                            text = comboFormatted,
                            color = GoldAccent,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("session_report_combo_value")
                        )
                    }

                    LinearProgressIndicator(
                        progress = { ((report.comboEfficiencyPercentage / 100f) * gaugeProgress.value).coerceIn(0f, 1f) },
                        color = GoldAccent,
                        trackColor = Color(0x33FFFFFF),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${report.streakWhacks} chained whacks (2x+)",
                            color = Color(0xFFFFECB3),
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Peak Streak: ${report.maxStreak}x",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 4. Tactical Breakdown & Coaching Insight Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0x33000000)),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_report_insight_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SessionMiniStat("🔨 Moles", "${report.molesWhacked}")
                        SessionMiniStat("🃏 Stock Draws", "${report.stockDraws}")
                        SessionMiniStat("🏔️ Peaks", "${report.peaksCleared}/3")
                        SessionMiniStat("💥 Specials", "${report.bombsDetonated + report.jokersUsed}")
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x441B5E20))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "💡 Coach Tip: ${report.coachingInsight}",
                            color = Color(0xFFE8F5E9),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 5. Action Buttons (>= 48.dp touch targets)
            Button(
                onClick = onContinueToSummary,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = BurrowDirtDark
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("session_report_continue_button")
            ) {
                Text(
                    text = "CONTINUE TO REWARDS & MODES",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Continue to summary",
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onPlayAgain,
                border = BorderStroke(1.2.dp, Color(0x88FFFFFF)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("session_report_play_again_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PLAY AGAIN (${report.gameMode.title.uppercase()})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ReportMetricLabel(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
private fun SessionMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = Color(0xFFA5D6A7),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )
    }
}

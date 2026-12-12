package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FloatingComboMultiplier(
    streak: Int,
    modifier: Modifier = Modifier
) {
    val isVisible = streak >= 2
    val multiplier = streak.coerceAtMost(10)
    val isFiveComboMilestone = streak == 5
    val isTenComboMilestone = streak == 10
    val isMilestone = isFiveComboMilestone || isTenComboMilestone

    // 1. Continuous floating vertical wave motion (hover effect)
    val infiniteTransition = rememberInfiniteTransition(label = "floating_bob")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vertical_float"
    )

    // Gentle flame wobble rotation
    val flameRotation by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_rotation"
    )

    // 2. Scaling animation: intensified bouncy surge on 5-card and 10-card combo milestones
    val popScale = remember { Animatable(1f) }
    val milestoneBurstProgress = remember { Animatable(0f) }

    LaunchedEffect(streak) {
        if (streak >= 2) {
            val peakScale = when {
                streak == 10 -> 2.15f
                streak == 5 -> 1.85f
                else -> 1.38f
            }
            val restingScale = when {
                streak == 10 -> 1.12f
                streak == 5 -> 1.06f
                else -> 1.0f
            }
            popScale.snapTo(peakScale)
            if (streak == 5 || streak == 10) {
                launch {
                    milestoneBurstProgress.snapTo(0f)
                    milestoneBurstProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                    )
                }
            } else {
                milestoneBurstProgress.snapTo(1f)
            }
            popScale.animateTo(
                targetValue = restingScale,
                animationSpec = spring(
                    dampingRatio = if (isMilestone) Spring.DampingRatioLowBouncy else Spring.DampingRatioMediumBouncy,
                    stiffness = if (isMilestone) Spring.StiffnessMediumLow else Spring.StiffnessMedium
                )
            )
        }
    }

    // Dynamic gradient colors based on multiplier tiers
    val (gradientColors, auraColor) = when {
        multiplier >= 10 -> Pair(
            listOf(Color(0xFFFF1744), Color(0xFFFFD700), Color(0xFF00E5FF)),
            Color(0xFFFFD700)
        )
        multiplier >= 8 -> Pair(
            listOf(Color(0xFFFF1744), Color(0xFFFF9100), Color(0xFFFFEA00)),
            Color(0xFFFFEA00)
        )
        multiplier >= 5 -> Pair(
            listOf(Color(0xFFD500F9), Color(0xFFFF4081), Color(0xFFFFD700)),
            Color(0xFFFF80AB)
        )
        multiplier >= 3 -> Pair(
            listOf(BombOrange, Color(0xFFFF9800), GoldAccent),
            GoldAccent
        )
        else -> Pair(
            listOf(Color(0xFFFF8F00), Color(0xFFFFB300), Color(0xFFFFE082)),
            GoldGlow
        )
    }

    val glowSpec = remember(streak) { computeComboEnergyGlow(streak) }
    val glowPulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(glowSpec.pulseDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floating_energy_glow_phase"
    )
    val floatingGlowAlpha = glowSpec.minGlowAlpha +
        (glowSpec.maxGlowAlpha - glowSpec.minGlowAlpha) * glowPulsePhase

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(220)) +
            scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) +
            slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut(animationSpec = tween(200)) +
            scaleOut(animationSpec = tween(200)) +
            slideOutVertically(targetOffsetY = { -it / 3 }),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .offset { IntOffset(0, floatOffset.roundToInt()) }
                .scale(popScale.value)
        ) {
            Box(
                modifier = Modifier
                    .drawBehind {
                        if (glowSpec.isActive) {
                            val haloRadius = (size.maxDimension * 0.6f) +
                                (glowSpec.auraSpreadDp.dp.toPx() * (0.9f + 0.35f * glowPulsePhase))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glowSpec.secondaryGlowColor.copy(alpha = (floatingGlowAlpha * 0.65f).coerceIn(0f, 0.9f)),
                                        glowSpec.primaryGlowColor.copy(alpha = (floatingGlowAlpha * 0.35f).coerceIn(0f, 0.7f)),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = haloRadius
                                ),
                                radius = haloRadius,
                                center = Offset(size.width / 2f, size.height / 2f)
                            )
                        }
                    }
                    .shadow(
                        elevation = if (isMilestone) 20.dp else 14.dp,
                        shape = RoundedCornerShape(22.dp),
                        spotColor = auraColor
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                BurrowDirtDark.copy(alpha = 0.94f),
                                Color(0xFF210E08).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .border(
                        width = if (isMilestone) 2.5.dp else 2.dp,
                        brush = Brush.horizontalGradient(gradientColors),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("floating_combo_multiplier"),
                contentAlignment = Alignment.Center
            ) {
                // Expanding halo + radial burst particles for 5-card and 10-card milestones
                if (isMilestone && milestoneBurstProgress.value < 0.99f) {
                    MilestoneSparkBurstCanvas(
                        progress = milestoneBurstProgress.value,
                        primaryColor = auraColor,
                        secondaryColor = if (isTenComboMilestone) Color(0xFF00E5FF) else Color(0xFFD500F9),
                        starCount = if (isTenComboMilestone) 12 else 8
                    )
                }

                // Ambient particle sparks background on high multipliers
                if (multiplier >= 4) {
                    SparkleParticleEffect(color = auraColor)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Wobbling Flame Icon
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Streak Fire",
                        tint = auraColor,
                        modifier = Modifier
                            .size(if (isMilestone) 28.dp else 24.dp)
                            .rotate(flameRotation)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${multiplier}x",
                            color = Color.White,
                            fontSize = if (isMilestone) 27.sp else 24.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("multiplier_text")
                        )

                        Text(
                            text = when {
                                multiplier >= 10 -> "MAX MULTIPLIER! 🔥"
                                streak == 5 -> "FRENZY TIER! ⚡"
                                else -> "POINT MULTIPLIER"
                            },
                            color = auraColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(gradientColors))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "+${multiplier * 100} pts",
                            color = BurrowDirtDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Milestone Ribbon Callout Pill for 5-Card & 10-Card Streaks
            if (isMilestone) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(gradientColors))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("combo_milestone_badge")
                ) {
                    Text(
                        text = if (isTenComboMilestone) {
                            "👑 10-CARD MAX STREAK!"
                        } else {
                            "⚡ 5-CARD COMBO STREAK!"
                        },
                        color = BurrowDirtDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneSparkBurstCanvas(
    progress: Float,
    primaryColor: Color,
    secondaryColor: Color,
    starCount: Int
) {
    val starPath = remember { Path() }
    Canvas(modifier = Modifier.size(190.dp, 54.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val alpha = (1f - progress).coerceIn(0f, 1f)
        val haloRadius = 18f + (progress * 82f)

        drawCircle(
            color = primaryColor.copy(alpha = alpha * 0.72f),
            radius = haloRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 4.5f * alpha)
        )
        drawCircle(
            color = secondaryColor.copy(alpha = alpha * 0.65f),
            radius = haloRadius * 0.74f,
            center = Offset(cx, cy),
            style = Stroke(width = 3.0f * alpha)
        )

        val stepRad = (2.0 * PI) / starCount
        val travel = 16f + (progress * 74f)
        for (i in 0 until starCount) {
            val angle = (i * stepRad) + (progress * 0.65)
            val px = cx + (cos(angle) * travel).toFloat()
            val py = cy + (sin(angle) * (travel * 0.55f)).toFloat()
            val r = (7f * alpha).coerceAtLeast(1.5f)
            val color = if (i % 2 == 0) primaryColor else secondaryColor

            starPath.reset()
            starPath.moveTo(px, py - r)
            starPath.lineTo(px + r * 0.42f, py - r * 0.42f)
            starPath.lineTo(px + r, py)
            starPath.lineTo(px + r * 0.42f, py + r * 0.42f)
            starPath.lineTo(px, py + r)
            starPath.lineTo(px - r * 0.42f, py + r * 0.42f)
            starPath.lineTo(px - r, py)
            starPath.lineTo(px - r * 0.42f, py - r * 0.42f)
            starPath.close()

            drawPath(path = starPath, color = color.copy(alpha = alpha))
        }
    }
}

@Composable
private fun SparkleParticleEffect(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "sparks")
    val sparkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_phase"
    )

    Canvas(modifier = Modifier.size(160.dp, 40.dp)) {
        val w = size.width
        val h = size.height

        val p1Y = (h * (1f - ((sparkPhase * 1.2f) % 1f)))
        val p1Alpha = (1f - (p1Y / h)).coerceIn(0f, 1f)
        drawCircle(
            color = color.copy(alpha = p1Alpha * 0.7f),
            radius = 3f,
            center = Offset(w * 0.15f, p1Y)
        )

        val p2Y = (h * (1f - (((sparkPhase + 0.4f) * 1.1f) % 1f)))
        val p2Alpha = (1f - (p2Y / h)).coerceIn(0f, 1f)
        drawCircle(
            color = color.copy(alpha = p2Alpha * 0.8f),
            radius = 2.5f,
            center = Offset(w * 0.85f, p2Y)
        )

        val p3Y = (h * (1f - (((sparkPhase + 0.7f) * 1.3f) % 1f)))
        val p3Alpha = (1f - (p3Y / h)).coerceIn(0f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = p3Alpha * 0.9f),
            radius = 2f,
            center = Offset(w * 0.50f, p3Y)
        )
    }
}

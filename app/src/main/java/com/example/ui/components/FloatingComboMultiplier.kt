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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import kotlin.math.roundToInt

@Composable
fun FloatingComboMultiplier(
    streak: Int,
    modifier: Modifier = Modifier
) {
    val isVisible = streak >= 2
    val multiplier = streak.coerceAtMost(10)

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

    // 2. Punch / Scale-Pop animation whenever the streak updates
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(streak) {
        if (streak >= 2) {
            popScale.snapTo(1.4f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // Dynamic gradient colors based on multiplier tiers
    val (gradientColors, auraColor) = when {
        multiplier >= 8 -> Pair(
            listOf(Color(0xFFFF1744), Color(0xFFFF9100), Color(0xFFFFEA00)),
            Color(0xFFFFEA00)
        )
        multiplier >= 5 -> Pair(
            listOf(Color(0xFFD500F9), Color(0xFFFF3D00), Color(0xFFFFB300)),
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
        Box(
            modifier = Modifier
                .offset { IntOffset(0, floatOffset.roundToInt()) }
                .scale(popScale.value)
                .shadow(elevation = 14.dp, shape = RoundedCornerShape(22.dp), spotColor = auraColor)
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
                    width = 2.dp,
                    brush = Brush.horizontalGradient(gradientColors),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("floating_combo_multiplier"),
            contentAlignment = Alignment.Center
        ) {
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
                        .size(24.dp)
                        .rotate(flameRotation)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Big Point Multiplier Text
                    Text(
                        text = "${multiplier}x",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("multiplier_text")
                    )

                    // Point Multiplier Pill / Subtitle
                    Text(
                        text = if (multiplier >= 10) "MAX MULTIPLIER! 🔥" else "POINT MULTIPLIER",
                        color = auraColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Small badge showing point gain per whack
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

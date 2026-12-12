package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BombDark
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowBrightGreen
import com.example.ui.theme.SuitRed

/**
 * Custom UI component for the 'Mole King' boss health bar.
 * Visually depletes as the player clears cards, featuring:
 * 1. Dual-layer depletion: rapid primary HP drain + trailing amber ghost damage chunk.
 * 2. Leading edge impact spark as damage is inflicted.
 * 3. High-energy pulsing alert animation with flame embers when the boss enters 'frenzy' state.
 * 4. 25%, 50% (Frenzy Gate), and 75% milestone markers engraved in royal gold.
 */
@Composable
fun MoleKingHealthBar(
    currentHp: Int,
    maxHp: Int,
    isFrenzyActive: Boolean,
    isKing: Boolean = true,
    barHeight: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val hpFraction = if (maxHp > 0) (currentHp.toFloat() / maxHp).coerceIn(0f, 1f) else 0f

    // 1. Smooth Primary HP Depletion Animation (reacts swiftly to card whacks)
    val animatedHpFraction by animateFloatAsState(
        targetValue = hpFraction,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = 350f
        ),
        label = "mole_king_hp_fill"
    )

    // 2. Trailing Lag / Ghost Damage Bar (shows chunks of HP whacked away)
    val ghostHpFraction by animateFloatAsState(
        targetValue = hpFraction,
        animationSpec = tween(
            durationMillis = 650,
            delayMillis = 200,
            easing = FastOutSlowInEasing
        ),
        label = "mole_king_hp_ghost"
    )

    // 3. Frenzy State Pulsing Alert Animations
    val infiniteTransition = rememberInfiniteTransition(label = "frenzy_alert_anim")

    val frenzyPulse by if (isFrenzyActive) {
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(280, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "frenzy_pulse"
        )
    } else {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(animation = tween(1000)),
            label = "frenzy_idle"
        )
    }

    val frenzyFlameShift by if (isFrenzyActive) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frenzy_flame_shift"
        )
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(animation = tween(1000)),
            label = "frenzy_flame_idle"
        )
    }

    val frenzyScale by if (isFrenzyActive) {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(320, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "frenzy_scale"
        )
    } else {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(animation = tween(1000)),
            label = "frenzy_scale_idle"
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .scale(if (isFrenzyActive) frenzyScale else 1.0f)
            .testTag("mole_king_health_bar")
    ) {
        // Top Header Row with HP Counter and Frenzy Status Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isKing) "👑 MOLE KING HP" else "BOSS HEALTH",
                    color = if (isFrenzyActive) Color(0xFFFF8A80) else GoldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )

                if (isFrenzyActive) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFD50000),
                                        Color(0xFFFF3D00).copy(alpha = frenzyPulse),
                                        Color(0xFFD50000)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Color(0xFFFFD600).copy(alpha = frenzyPulse),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                            .testTag("frenzy_alert_badge")
                    ) {
                        Text(
                            text = "🔥 FRENZY ACTIVE!",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Numeric HP fraction & percentage
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$currentHp / $maxHp",
                    color = if (isFrenzyActive) Color(0xFFFFD180) else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.testTag("mole_king_hp_text")
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "(${(hpFraction * 100).toInt()}%)",
                    color = if (isFrenzyActive) BombOrange else Color(0xFFA5D6A7),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Custom Visual Gauge Track
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(elevation = if (isFrenzyActive) 4.dp else 1.dp, shape = RoundedCornerShape(7.dp))
                .clip(RoundedCornerShape(7.dp))
                .background(BurrowHole)
                .border(
                    width = if (isFrenzyActive) 2.dp else 1.dp,
                    brush = if (isFrenzyActive) {
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFFF1744).copy(alpha = frenzyPulse),
                                Color(0xFFFF9100).copy(alpha = frenzyPulse),
                                Color(0xFFFFD600).copy(alpha = frenzyPulse),
                                Color(0xFFFF1744).copy(alpha = frenzyPulse)
                            )
                        )
                    } else if (isKing) {
                        Brush.horizontalGradient(listOf(GoldAccent, Color(0xFF6D4C41)))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF388E3C), Color(0xFF1B5E20)))
                    },
                    shape = RoundedCornerShape(7.dp)
                )
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()

            // 1. Underground Hatch Pattern Background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 16f
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = Color(0x22FFFFFF),
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
            }

            // 2. Trailing Lag / Ghost Damage Chunk Bar
            if (ghostHpFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(ghostHpFraction)
                        .background(
                            Brush.horizontalGradient(
                                if (isFrenzyActive) {
                                    listOf(Color(0xFFFF8A80), Color(0xFFFF5252))
                                } else {
                                    listOf(Color(0xFFFFCC80), Color(0xFFFFAB40))
                                }
                            )
                        )
                        .testTag("mole_king_health_bar_ghost")
                )
            }

            // 3. Primary Depleting Health Bar Fill
            if (animatedHpFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedHpFraction)
                        .background(
                            when {
                                isFrenzyActive -> {
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFFFF1744),
                                            Color(0xFFFF5722),
                                            Color(0xFFFF9100),
                                            Color(0xFFFFD600)
                                        )
                                    )
                                }
                                animatedHpFraction > 0.5f -> {
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF00E676),
                                            MeadowBrightGreen,
                                            GoldAccent
                                        )
                                    )
                                }
                                animatedHpFraction > 0.25f -> {
                                    Brush.horizontalGradient(
                                        listOf(
                                            GoldAccent,
                                            GoldGlow,
                                            BombOrange
                                        )
                                    )
                                }
                                else -> {
                                    Brush.horizontalGradient(
                                        listOf(
                                            SuitRed,
                                            Color(0xFFFF1744),
                                            BombOrange
                                        )
                                    )
                                }
                            }
                        )
                        .testTag("mole_king_health_bar_fill")
                )
            }

            // 4. Milestone Notch Dividers (25%, 50% Frenzy Gate, 75%)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val notches = listOf(0.25f, 0.50f, 0.75f)
                for (notch in notches) {
                    val nx = size.width * notch
                    val isFrenzyGate = notch == 0.50f

                    drawLine(
                        color = if (isFrenzyGate && isFrenzyActive) {
                            Color(0xFFFFD600)
                        } else {
                            Color(0x88000000)
                        },
                        start = Offset(nx, 0f),
                        end = Offset(nx, size.height),
                        strokeWidth = if (isFrenzyGate) 2.dp.toPx() else 1.2.dp.toPx()
                    )

                    // Small gate notch diamond at 50% Frenzy mark
                    if (isFrenzyGate) {
                        drawCircle(
                            color = if (isFrenzyActive) Color(0xFFFF1744) else GoldAccent,
                            radius = 2.dp.toPx(),
                            center = Offset(nx, size.height / 2f)
                        )
                    }
                }
            }

            // 5. Leading Edge Impact Spark Indicator
            if (animatedHpFraction in 0.02f..0.98f) {
                val sparkX = maxWidth * animatedHpFraction
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = sparkX - 3.dp)
                        .size(6.dp, barHeight)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isFrenzyActive) frenzyPulse else 0.8f),
                                    GoldAccent,
                                    Color.White.copy(alpha = if (isFrenzyActive) frenzyPulse else 0.8f)
                                )
                            ),
                            shape = RoundedCornerShape(1.dp)
                        )
                )
            }
        }
    }
}

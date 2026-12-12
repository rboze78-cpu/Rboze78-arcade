package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveObstacleCard
import com.example.model.ObstaclePhase
import com.example.ui.theme.BombDark
import com.example.ui.theme.BombOrange
import com.example.ui.theme.GoldAccent

/**
 * Renders an interactive special 'Obstacle' card layered on top of a tableau card.
 * - [ObstaclePhase.WARNING_WHACKABLE]: Pulsing 3-second target that clears immediately when tapped.
 * - [ObstaclePhase.BLOCKING_CARD]: Heavy 5-second cover that shields and blocks the underlying card.
 */
@Composable
fun ObstacleCardOverlay(
    obstacle: ActiveObstacleCard,
    cardWidth: Dp,
    cardHeight: Dp,
    onTapObstacle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val popScale = remember(obstacle.id, obstacle.phase) { Animatable(if (obstacle.isWhackable) 0.45f else 1.18f) }
    LaunchedEffect(obstacle.id, obstacle.phase) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = if (obstacle.isWhackable) Spring.DampingRatioMediumBouncy else Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val urgencyTransition = rememberInfiniteTransition(label = "obstacle_urgency_${obstacle.id}")
    val wobbleDegrees by urgencyTransition.animateFloat(
        initialValue = -3.2f,
        targetValue = 3.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "obstacle_wobble"
    )
    val pulseAlpha by urgencyTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "obstacle_pulse"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val secondsLeft = obstacle.remainingSecondsCeil
    val accessibilityLabel = if (obstacle.isWhackable) {
        "${obstacle.type.title} obstacle card. Tap within $secondsLeft seconds to clear."
    } else {
        "Card covered by ${obstacle.type.title} obstacle for $secondsLeft more seconds."
    }

    val boxWidth = cardWidth.coerceAtLeast(48.dp)
    val boxHeight = (cardHeight + 16.dp).coerceAtLeast(48.dp)

    Box(
        modifier = modifier
            .size(boxWidth, boxHeight)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
                rotationZ = if (obstacle.isWhackable) wobbleDegrees else 0f
            }
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityLabel
            }
            .testTag(
                if (obstacle.isWhackable) {
                    "obstacle_card_${obstacle.targetCardId}"
                } else {
                    "obstacle_blocked_${obstacle.targetCardId}"
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 44.dp),
                role = Role.Button,
                onClick = onTapObstacle
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (obstacle.isWhackable) {
            WhackableObstacleSurface(
                obstacle = obstacle,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                pulseAlpha = pulseAlpha
            )
        } else {
            BlockingObstacleSurface(
                obstacle = obstacle,
                cardWidth = cardWidth,
                cardHeight = cardHeight
            )
        }
    }
}

@Composable
private fun WhackableObstacleSurface(
    obstacle: ActiveObstacleCard,
    cardWidth: Dp,
    cardHeight: Dp,
    pulseAlpha: Float
) {
    val progress = obstacle.progressFraction
    val timerColor = when {
        progress <= 0.34f -> Color(0xFFFF1744)
        progress <= 0.67f -> Color(0xFFFF9100)
        else -> GoldAccent
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight + 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Obstacle Card Body layered directly over the tableau card
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .align(Alignment.BottomCenter)
                .offset(y = (-4).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF53B140C),
                            Color(0xF8240B06),
                            Color(0xFA160705)
                        )
                    )
                )
                .border(
                    width = 2.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFF1744).copy(alpha = pulseAlpha),
                            GoldAccent.copy(alpha = pulseAlpha),
                            BombOrange.copy(alpha = pulseAlpha)
                        )
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            // Subtle diagonal hazard stripes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripeStep = 14.dp.toPx()
                val stripeColor = Color(0x28FF9100)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 4.dp.toPx()
                    )
                    x += stripeStep
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OBSTACLE",
                    color = Color(0xFFFFCC80),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )

                Text(
                    text = obstacle.type.icon,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center
                )

                // Countdown bar + seconds readout
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${obstacle.remainingSecondsCeil}s",
                        color = timerColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 11.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x55FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(timerColor)
                        )
                    }
                }
            }
        }

        // Floating urgent call-to-action pill perched above the obstacle card
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFD50000), BombOrange)
                    )
                )
                .border(1.2.dp, GoldAccent.copy(alpha = pulseAlpha), RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "🔨 ${obstacle.type.whackPrompt}",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BlockingObstacleSurface(
    obstacle: ActiveObstacleCard,
    cardWidth: Dp,
    cardHeight: Dp
) {
    val progress = obstacle.progressFraction

    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight + 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFA37474F),
                        Color(0xFC263238),
                        Color(0xFF151C20)
                    )
                )
            )
            .border(
                width = 2.2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF90A4AE), Color(0xFF455A64))
                ),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        // Heavy steel/caution barrier stripes completely concealing the card face
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripeStep = 13.dp.toPx()
            val stripeColor = Color(0x26000000)
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = stripeColor,
                    start = Offset(x, 0f),
                    end = Offset(x + size.height, size.height),
                    strokeWidth = 5.dp.toPx()
                )
                x += stripeStep
            }
            // Crossed steel straps
            drawLine(
                color = Color(0x66B0BEC5),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = Color(0x66B0BEC5),
                start = Offset(size.width, 0f),
                end = Offset(0f, size.height),
                strokeWidth = 2.dp.toPx()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(BombDark.copy(alpha = 0.85f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = obstacle.type.blockedLabel,
                    color = Color.White,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "🚧",
                    fontSize = 18.sp,
                    lineHeight = 18.sp
                )
                Text(
                    text = obstacle.type.icon,
                    fontSize = 14.sp,
                    lineHeight = 14.sp
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${obstacle.remainingSecondsCeil}s",
                    color = Color(0xFF80D8FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 11.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x44FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF40C4FF))
                    )
                }
            }
        }
    }
}

/**
 * Compact floating board banner alerting the player when an Obstacle card is active.
 */
@Composable
fun ObstacleAlertBanner(
    activeObstacles: List<ActiveObstacleCard>,
    modifier: Modifier = Modifier
) {
    val whackable = activeObstacles.firstOrNull { it.isWhackable }
    val blocking = activeObstacles.firstOrNull { it.isBlocking }
    val featured = whackable ?: blocking ?: return

    val backgroundBrush = if (featured.isWhackable) {
        Brush.horizontalGradient(listOf(Color(0xEED50000), Color(0xEEFF6D00), Color(0xEED50000)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xEE263238), Color(0xEE37474F), Color(0xEE263238)))
    }
    val borderColor = if (featured.isWhackable) GoldAccent else Color(0xFF80D8FF)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundBrush)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .testTag("obstacle_alert_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (featured.isWhackable) "🔨" else "🚧",
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (featured.isWhackable) {
                "WHACK ${featured.type.title.uppercase()}! (${featured.remainingSecondsCeil}s)"
            } else {
                "CARD COVERED BY OBSTACLE (${featured.remainingSecondsCeil}s)"
            },
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

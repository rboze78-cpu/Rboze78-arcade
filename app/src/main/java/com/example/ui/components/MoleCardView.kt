package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCard
import com.example.model.SpecialCardType
import com.example.ui.theme.BombDark
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowDirtLight
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardCream
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.JokerMagenta
import com.example.ui.theme.JokerPurple
import com.example.ui.theme.MeadowBrightGreen
import com.example.ui.theme.SuitBlack
import com.example.ui.theme.SuitRed

@Composable
fun MoleCardView(
    card: GameCard,
    isExposed: Boolean,
    isValidMatch: Boolean,
    showHints: Boolean = true,
    isHinted: Boolean = false,
    cardWidth: Dp = 62.dp,
    cardHeight: Dp = 86.dp,
    onWhack: (cardId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (card.isRemoved) {
        // Render cleared burrow hole with soft green grass
        Box(
            modifier = modifier
                .size(cardWidth, cardHeight),
            contentAlignment = Alignment.BottomCenter
        ) {
            BurrowBase(cardWidth, cardHeight * 0.45f, isCleared = true)
        }
        return
    }

    val displayHint = (showHints && isValidMatch && isExposed) || isHinted

    // Animation for valid matches or hinted card (inviting bounce to whack!)
    val infiniteTransition = rememberInfiniteTransition(label = "mole_bounce")
    val bounceOffset by if (displayHint) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = if (isHinted) -9f else -6f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isHinted) 300 else 400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bounce"
        )
    } else {
        remember { androidx.compose.animation.core.Animatable(0f) }.asState()
    }

    val glowAlpha by if (displayHint) {
        infiniteTransition.animateFloat(
            initialValue = if (isHinted) 0.6f else 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isHinted) 350 else 500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow"
        )
    } else {
        remember { androidx.compose.animation.core.Animatable(0f) }.asState()
    }

    Box(
        modifier = modifier
            .size(cardWidth, cardHeight + 14.dp)
            .offset(y = bounceOffset.dp)
            .testTag(if (isHinted) "card_${card.id}_hinted" else "card_${card.id}")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 40.dp)
            ) {
                onWhack(card.id)
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        // 1. Burrow Mound at bottom
        BurrowBase(cardWidth, 24.dp, isCleared = false)

        // 2. Mole Head popping up from burrow
        if (isExposed) {
            MoleHead(
                specialType = card.specialType,
                isMatch = isValidMatch,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(cardWidth * 0.72f, 32.dp)
                    .offset(y = (-4).dp)
            )
        }

        // 3. The Card Body
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .align(Alignment.BottomCenter)
                .shadow(elevation = if (isExposed) 6.dp else 2.dp, shape = RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isExposed) {
                        when (card.specialType) {
                            SpecialCardType.JOKER -> Brush.verticalGradient(listOf(Color(0xFFFFF9C4), Color(0xFFF3E5F5), CardCream))
                            SpecialCardType.BOMB -> Brush.verticalGradient(listOf(Color(0xFFFFE0B2), Color(0xFFFFCCBC), CardCream))
                            SpecialCardType.GOLDEN_MOLE -> Brush.verticalGradient(listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3), CardCream))
                            SpecialCardType.NONE -> Brush.verticalGradient(listOf(CardCream, Color(0xFFF5F5ED)))
                        }
                    } else {
                        Brush.linearGradient(listOf(BurrowDirtDark, BurrowDirtLight))
                    }
                )
                .border(
                    width = if (displayHint) 2.5.dp else 1.dp,
                    color = if (displayHint) {
                        GoldAccent.copy(alpha = glowAlpha)
                    } else if (isExposed) {
                        when (card.specialType) {
                            SpecialCardType.JOKER -> JokerMagenta
                            SpecialCardType.BOMB -> BombOrange
                            SpecialCardType.GOLDEN_MOLE -> GoldAccent
                            SpecialCardType.NONE -> CardBorder
                        }
                    } else {
                        BurrowDirtDark
                    },
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(4.dp)
        ) {
            if (isExposed) {
                CardFaceContent(card)
            } else {
                CardBackPattern()
            }
        }

        // 4. Special Type Ribbon/Badge
        if (isExposed && card.isSpecial) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = 14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        when (card.specialType) {
                            SpecialCardType.JOKER -> JokerPurple
                            SpecialCardType.BOMB -> BombDark
                            SpecialCardType.GOLDEN_MOLE -> GoldAccent
                            SpecialCardType.NONE -> Color.Transparent
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = card.specialType.badge,
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 5. Hint Beacon Badge
        if (isHinted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-14).dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(GoldAccent, Color(0xFFFF6D00))))
                    .border(1.dp, GoldGlow, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "💡 MATCH!",
                    color = BurrowHole,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun CardFaceContent(card: GameCard) {
    val suitColor = if (card.suit.isRed) SuitRed else SuitBlack

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Left Rank & Mini Suit
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = card.rank.label,
                color = suitColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 14.sp
            )
            Text(
                text = card.suit.symbol,
                color = suitColor,
                fontSize = 10.sp,
                lineHeight = 10.sp
            )
        }

        // Center Graphic
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (card.specialType) {
                SpecialCardType.JOKER -> {
                    Text(
                        text = "🃏",
                        fontSize = 24.sp
                    )
                }
                SpecialCardType.BOMB -> {
                    Text(
                        text = "💣",
                        fontSize = 24.sp
                    )
                }
                SpecialCardType.GOLDEN_MOLE -> {
                    Text(
                        text = "⭐",
                        fontSize = 24.sp
                    )
                }
                SpecialCardType.NONE -> {
                    Text(
                        text = card.suit.symbol,
                        color = suitColor,
                        fontSize = 26.sp
                    )
                }
            }
        }

        // Bottom Right Inverted Rank
        Text(
            text = card.rank.label,
            color = suitColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.End),
            lineHeight = 12.sp
        )
    }
}

@Composable
private fun CardBackPattern() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Outer margin border
        drawRoundRect(
            color = Color(0xFF8D6E63),
            topLeft = Offset(4f, 4f),
            size = Size(w - 8f, h - 8f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )

        // Diamond grid pattern for card back
        val step = 12f
        var x = 0f
        while (x < w) {
            drawLine(
                color = Color(0x33FFFFFF),
                start = Offset(x, 0f),
                end = Offset(x + h, h),
                strokeWidth = 1.5f
            )
            drawLine(
                color = Color(0x33FFFFFF),
                start = Offset(x, h),
                end = Offset(x + h, 0f),
                strokeWidth = 1.5f
            )
            x += step
        }

        // Center paw print icon
        drawCircle(
            color = Color(0xFFD7CCC8),
            radius = 6f,
            center = Offset(w / 2f, h / 2f + 2f)
        )
        drawCircle(
            color = Color(0xFFD7CCC8),
            radius = 2.5f,
            center = Offset(w / 2f - 4f, h / 2f - 4f)
        )
        drawCircle(
            color = Color(0xFFD7CCC8),
            radius = 2.5f,
            center = Offset(w / 2f, h / 2f - 6f)
        )
        drawCircle(
            color = Color(0xFFD7CCC8),
            radius = 2.5f,
            center = Offset(w / 2f + 4f, h / 2f - 4f)
        )
    }
}

@Composable
private fun BurrowBase(width: Dp, height: Dp, isCleared: Boolean) {
    Canvas(modifier = Modifier.size(width, height)) {
        val w = size.width
        val h = size.height

        // Dark underground hole
        drawOval(
            color = BurrowHole,
            topLeft = Offset(w * 0.08f, h * 0.15f),
            size = Size(w * 0.84f, h * 0.75f)
        )

        // Dirt mound lip
        drawOval(
            color = if (isCleared) MeadowBrightGreen else BurrowDirtLight,
            topLeft = Offset(w * 0.04f, h * 0.35f),
            size = Size(w * 0.92f, h * 0.60f)
        )

        // Grass tufts
        val grassPath = Path().apply {
            moveTo(w * 0.15f, h * 0.40f)
            lineTo(w * 0.22f, h * 0.10f)
            lineTo(w * 0.28f, h * 0.45f)

            moveTo(w * 0.72f, h * 0.45f)
            lineTo(w * 0.78f, h * 0.15f)
            lineTo(w * 0.85f, h * 0.40f)
        }
        drawPath(grassPath, color = MeadowBrightGreen)
    }
}

@Composable
private fun MoleHead(
    specialType: SpecialCardType,
    isMatch: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Mole body/head
        val moleBrown = Color(0xFF795548)
        drawOval(
            color = moleBrown,
            topLeft = Offset(w * 0.15f, 0f),
            size = Size(w * 0.70f, h * 1.1f)
        )

        // Snout
        val snoutPink = Color(0xFFFFAB91)
        drawOval(
            color = snoutPink,
            topLeft = Offset(w * 0.32f, h * 0.45f),
            size = Size(w * 0.36f, h * 0.45f)
        )

        // Nose
        drawCircle(
            color = Color(0xFFD84315),
            radius = w * 0.08f,
            center = Offset(w * 0.50f, h * 0.55f)
        )

        // Eyes
        val eyeColor = Color(0xFF212121)
        drawCircle(
            color = eyeColor,
            radius = w * 0.05f,
            center = Offset(w * 0.36f, h * 0.30f)
        )
        drawCircle(
            color = eyeColor,
            radius = w * 0.05f,
            center = Offset(w * 0.64f, h * 0.30f)
        )
        // Eye reflections
        drawCircle(
            color = Color.White,
            radius = w * 0.02f,
            center = Offset(w * 0.35f, h * 0.28f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.02f,
            center = Offset(w * 0.63f, h * 0.28f)
        )

        // Hat according to special type
        when (specialType) {
            SpecialCardType.JOKER -> {
                // Jester hat
                val jesterPath = Path().apply {
                    moveTo(w * 0.25f, h * 0.15f)
                    lineTo(w * 0.10f, -h * 0.4f)
                    lineTo(w * 0.35f, 0f)
                    lineTo(w * 0.50f, -h * 0.5f)
                    lineTo(w * 0.65f, 0f)
                    lineTo(w * 0.90f, -h * 0.4f)
                    lineTo(w * 0.75f, h * 0.15f)
                    close()
                }
                drawPath(jesterPath, color = JokerMagenta)
                drawCircle(color = GoldAccent, radius = 3.dp.toPx(), center = Offset(w * 0.10f, -h * 0.4f))
                drawCircle(color = GoldAccent, radius = 3.dp.toPx(), center = Offset(w * 0.50f, -h * 0.5f))
                drawCircle(color = GoldAccent, radius = 3.dp.toPx(), center = Offset(w * 0.90f, -h * 0.4f))
            }
            SpecialCardType.BOMB -> {
                // Miner helmet with dynamite fuse
                drawArc(
                    color = BombOrange,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.20f, -h * 0.25f),
                    size = Size(w * 0.60f, h * 0.60f)
                )
                // Sparking fuse
                drawLine(
                    color = Color(0xFF5D4037),
                    start = Offset(w * 0.50f, -h * 0.25f),
                    end = Offset(w * 0.55f, -h * 0.60f),
                    strokeWidth = 2f
                )
                drawCircle(
                    color = Color(0xFFFFEB3B),
                    radius = 3.dp.toPx(),
                    center = Offset(w * 0.55f, -h * 0.60f)
                )
            }
            SpecialCardType.GOLDEN_MOLE -> {
                // Cool dark sunglasses
                drawRoundRect(
                    color = Color(0xFF212121),
                    topLeft = Offset(w * 0.26f, h * 0.22f),
                    size = Size(w * 0.20f, h * 0.20f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                )
                drawRoundRect(
                    color = Color(0xFF212121),
                    topLeft = Offset(w * 0.54f, h * 0.22f),
                    size = Size(w * 0.20f, h * 0.20f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                )
                drawLine(
                    color = Color(0xFF212121),
                    start = Offset(w * 0.46f, h * 0.28f),
                    end = Offset(w * 0.54f, h * 0.28f),
                    strokeWidth = 2f
                )
            }
            SpecialCardType.NONE -> {
                // If matching, wears cute little bandana or smile
                if (isMatch) {
                    drawArc(
                        color = GoldAccent,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.25f, -h * 0.10f),
                        size = Size(w * 0.50f, h * 0.35f)
                    )
                }
            }
        }
    }
}

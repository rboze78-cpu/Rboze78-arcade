package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCard
import com.example.model.MoleSkin
import com.example.model.SpecialCardType
import com.example.ui.graphics3d.BoardAmbientLighting
import com.example.ui.graphics3d.Graphics3D.Cached3DBurrowMound
import com.example.ui.graphics3d.Graphics3D.Cached3DCardExtrusion
import com.example.ui.graphics3d.Graphics3D.drawCachedEllipsoid
import com.example.ui.graphics3d.Graphics3D.drawCachedSphere
import com.example.ui.graphics3d.Graphics3D.prepare3DEllipsoid
import com.example.ui.graphics3d.Graphics3D.prepare3DSphere
import com.example.ui.graphics3d.LocalBoardAmbientLighting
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
    isTutorialTarget: Boolean = false,
    sharedHintPulse: Float = 0f,
    deckTheme: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL,
    moleSkin: MoleSkin = MoleSkin.CLASSIC,
    cardWidth: Dp = 62.dp,
    cardHeight: Dp = 86.dp,
    is3DGraphicsEnabled: Boolean = true,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current,
    onCardPressed: (cardId: Int) -> Unit = {},
    onWhack: (cardId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (card.isRemoved) {
        // Render cleared 3D burrow crater with lush grass rim
        Box(
            modifier = modifier
                .size(cardWidth, cardHeight),
            contentAlignment = Alignment.BottomCenter
        ) {
            BurrowBase(
                width = cardWidth,
                height = cardHeight * 0.45f,
                isCleared = true,
                ambientLighting = ambientLighting
            )
        }
        return
    }

    val isTelegraphed = card.isTelegraphed
    val isLocked = card.isLockedByBoss
    val displayHint = !isLocked && ((showHints && isValidMatch && isExposed) || isHinted || isTutorialTarget)

    // Smooth 3D Y-axis card flip when a covered card becomes exposed!
    val flipRotation by animateFloatAsState(
        targetValue = if (isExposed) 0f else 180f,
        animationSpec = if (is3DGraphicsEnabled) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
        } else {
            tween(durationMillis = 120)
        },
        label = "card_flip_3d"
    )
    val showFrontFace = if (is3DGraphicsEnabled) flipRotation <= 90f else isExposed

    // 3D spring pop-up lift when a mole emerges from its burrow
    val molePopProgress by animateFloatAsState(
        targetValue = if (isExposed) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "mole_pop_3d"
    )

    // Drive bounce & glow from the single board-level sharedHintPulse to avoid 10-20 simultaneous InfiniteTransitions
    val bounceOffset = if (displayHint) {
        (if (isHinted || isTutorialTarget) -10f else -6.5f) * sharedHintPulse
    } else {
        0f
    }

    val glowAlpha = if (displayHint) {
        val baseAlpha = if (isHinted || isTutorialTarget) 0.6f else 0.4f
        baseAlpha + (1f - baseAlpha) * sharedHintPulse
    } else {
        0f
    }

    // High urgency warning telegraph pulse (only allocate when telegraphed)
    val dangerPulse = if (isTelegraphed) {
        val infiniteTransition = rememberInfiniteTransition(label = "mole_danger")
        val value by infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(280, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "danger_pulse"
        )
        value
    } else {
        0f
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed, card.id, isExposed) {
        if (isPressed && isExposed && !card.isRemoved) {
            onCardPressed(card.id)
        }
    }

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && isExposed && !card.isRemoved) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "card_press_3d"
    )
    val pressScale = if (is3DGraphicsEnabled) 1f - (0.045f * pressProgress) else 1f
    val pressSinkY = if (is3DGraphicsEnabled) 2.dp * pressProgress else 0.dp

    Box(
        modifier = modifier
            .size(cardWidth, cardHeight + 16.dp)
            .offset(y = bounceOffset.dp + pressSinkY)
            .then(
                if (pressProgress > 0.01f && is3DGraphicsEnabled) {
                    Modifier.graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                } else {
                    Modifier
                }
            )
            .testTag(
                when {
                    isLocked -> "card_${card.id}_locked"
                    isTelegraphed -> "card_${card.id}_telegraphed"
                    isHinted -> "card_${card.id}_hinted"
                    else -> "card_${card.id}"
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 40.dp)
            ) {
                onWhack(card.id)
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        // 1. 3D Volumetric Burrow Mound at bottom
        BurrowBase(
            width = cardWidth,
            height = 26.dp,
            isCleared = false,
            ambientLighting = ambientLighting
        )

        // 2. 3D Shaded Mole Head springing up from burrow (only allocate RenderNode layer while mid-pop)
        if (molePopProgress > 0.05f) {
            MoleHead(
                specialType = card.specialType,
                isMatch = isValidMatch && !isLocked,
                skin = moleSkin,
                ambientLighting = ambientLighting,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(cardWidth * 0.74f, 34.dp)
                    .offset(y = (10f - (14f * molePopProgress)).dp)
                    .then(
                        if (molePopProgress < 0.995f) {
                            Modifier.graphicsLayer {
                                scaleX = 0.75f + (0.25f * molePopProgress)
                                scaleY = 0.55f + (0.45f * molePopProgress)
                                alpha = molePopProgress.coerceIn(0f, 1f)
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // 3. 3D Flipping Card Body with Extruded Cardboard Bevel
        val extrudeDepth = 4.5.dp
        val isActivelyFlipping = is3DGraphicsEnabled && flipRotation > 0.5f && flipRotation < 179.5f
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight + extrudeDepth)
                .align(Alignment.BottomCenter)
                .then(
                    if (isActivelyFlipping) {
                        Modifier.graphicsLayer {
                            rotationY = flipRotation
                            cameraDistance = 14f * density
                            val midFlipBoost = 1f + 0.12f * kotlin.math.sin(Math.toRadians(flipRotation.toDouble())).toFloat()
                            scaleX = midFlipBoost
                            scaleY = midFlipBoost
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            // 3D Extruded Bottom/Side Cardboard Thickness + Ground Shadow (cached via drawWithCache)
            Cached3DCardExtrusion(
                extrudeDepth = extrudeDepth,
                cornerRadius = 9.dp,
                edgeColorTop = when {
                    isLocked -> Color(0xFF5D4037)
                    showFrontFace -> Color(0xFFD7CCC8)
                    else -> Color(0xFF4E342E)
                },
                edgeColorBottom = when {
                    isLocked -> Color(0xFF1B0D05)
                    showFrontFace -> Color(0xFF8D6E63)
                    else -> Color(0xFF26140B)
                },
                shadowAlpha = if (displayHint) {
                    (ambientLighting.shadowAlpha + 0.14f).coerceAtMost(0.74f)
                } else {
                    ambientLighting.shadowAlpha
                },
                modifier = Modifier.fillMaxSize()
            )

            // Card Top Tile Face (drop shadow handled cleanly by draw3DCardExtrusion without hardware shadow layers)
            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (isLocked) {
                            Brush.verticalGradient(listOf(Color(0xFF4E342E), Color(0xFF1B0D05)))
                        } else if (showFrontFace) {
                            when (card.specialType) {
                                SpecialCardType.JOKER -> Brush.verticalGradient(listOf(Color(0xFFFFFDE7), Color(0xFFF3E5F5), Color(0xFFE1BEE7)))
                                SpecialCardType.BOMB -> Brush.verticalGradient(listOf(Color(0xFFFFF3E0), Color(0xFFFFCCBC), Color(0xFFFFAB91)))
                                SpecialCardType.GOLDEN_MOLE -> Brush.verticalGradient(listOf(Color(0xFFFFFDE7), Color(0xFFFFECB3), Color(0xFFFFE082)))
                                SpecialCardType.NONE -> Brush.linearGradient(
                                    colors = listOf(Color.White, CardCream, Color(0xFFEFECE0)),
                                    start = Offset(0f, 0f),
                                    end = Offset(140f, 220f)
                                )
                            }
                        } else {
                            Brush.linearGradient(listOf(BurrowDirtLight, BurrowDirtDark))
                        }
                    )
                    .background(
                        if (!isLocked) {
                            ambientLighting.cardSurfaceTintColor.copy(alpha = ambientLighting.cardSurfaceTintAlpha)
                        } else {
                            Color.Transparent
                        }
                    )
                    .border(
                        width = when {
                            isTelegraphed -> 3.dp
                            isLocked -> 2.dp
                            displayHint -> 2.5.dp
                            else -> 1.2.dp
                        },
                        brush = when {
                            isTelegraphed -> Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFF1744).copy(alpha = dangerPulse),
                                    Color(0xFFFFD600).copy(alpha = dangerPulse),
                                    Color(0xFFFF1744).copy(alpha = dangerPulse)
                                )
                            )
                            isLocked -> Brush.linearGradient(listOf(GoldAccent, Color(0xFF8D6E63)))
                            displayHint -> Brush.linearGradient(
                                listOf(
                                    GoldAccent.copy(alpha = glowAlpha),
                                    GoldGlow.copy(alpha = glowAlpha)
                                )
                            )
                            showFrontFace -> when (card.specialType) {
                                SpecialCardType.JOKER -> Brush.linearGradient(listOf(JokerMagenta, JokerPurple))
                                SpecialCardType.BOMB -> Brush.linearGradient(listOf(BombOrange, BombDark))
                                SpecialCardType.GOLDEN_MOLE -> Brush.linearGradient(listOf(GoldAccent, GoldGlow))
                                SpecialCardType.NONE -> Brush.linearGradient(
                                    listOf(
                                        ambientLighting.keyLightColor.copy(alpha = (0.45f + 0.45f * ambientLighting.specularIntensity).coerceIn(0.3f, 0.95f)),
                                        CardBorder
                                    )
                                )
                            }
                            else -> Brush.linearGradient(listOf(Color(0xFF8D6E63), BurrowDirtDark))
                        },
                        shape = RoundedCornerShape(9.dp)
                    )
                    .padding(4.dp)
            ) {
                if (showFrontFace) {
                    CardFaceContent(card = card, deckTheme = deckTheme)
                } else {
                    // Counter-mirror back face only while rotationY is between 90 and 180 degrees during flip
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isActivelyFlipping) {
                                    Modifier.graphicsLayer { scaleX = -1f }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        CardBackPattern(deckTheme = deckTheme)
                    }
                }

                // Overlay Royal Dungeon Chains & Padlock if card is locked by King Digsby
                if (isLocked) {
                    RoyalChainsOverlay()
                }
            }
        }

        // 4. Special Type Ribbon/Badge
        if (isExposed && card.isSpecial && !isLocked) {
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

        // 5. Warning Telegraph Beacon Badge
        if (isTelegraphed && !isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-16).dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFD50000), Color(0xFFFF6D00))))
                    .border(1.5.dp, Color(0xFFFFD600).copy(alpha = dangerPulse), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "⚠️ TARGET",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        } else if (isTutorialTarget && !isLocked) {
            // 6a. Guided Tutorial Target Beacon Badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-16).dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), GoldAccent)))
                    .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("tutorial_target_badge")
            ) {
                Text(
                    text = "👆 WHACK!",
                    color = BurrowHole,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        } else if (isHinted && !isLocked) {
            // 6b. Hint Beacon Badge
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
private fun RoyalChainsOverlay() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Dark semi-transparent shade
            drawRect(color = Color(0xAA100803))

            // Diagonal royal chains
            drawLine(
                color = Color(0xFFD4AF37),
                start = Offset(0f, 0f),
                end = Offset(w, h),
                strokeWidth = 3.dp.toPx()
            )
            drawLine(
                color = Color(0xFF212121),
                start = Offset(0f, 0f),
                end = Offset(w, h),
                strokeWidth = 1.dp.toPx()
            )

            drawLine(
                color = Color(0xFFD4AF37),
                start = Offset(w, 0f),
                end = Offset(0f, h),
                strokeWidth = 3.dp.toPx()
            )
            drawLine(
                color = Color(0xFF212121),
                start = Offset(w, 0f),
                end = Offset(0f, h),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Center King's Golden Padlock
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3E2723), Color(0xFF1B0D05))))
                .border(1.5.dp, GoldAccent, RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "🔒",
                    fontSize = 13.sp
                )
                Text(
                    text = "LOCKED",
                    color = GoldAccent,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun CardFaceContent(
    card: GameCard,
    deckTheme: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL
) {
    val suitSymbol = when (card.suit) {
        com.example.model.CardSuit.SPADES -> deckTheme.spadeSymbol
        com.example.model.CardSuit.CLUBS -> deckTheme.clubSymbol
        com.example.model.CardSuit.HEARTS -> deckTheme.heartSymbol
        com.example.model.CardSuit.DIAMONDS -> deckTheme.diamondSymbol
    }

    val suitColor = when (deckTheme) {
        com.example.model.CardDeckTheme.ARCADE_NEON -> {
            when (card.suit) {
                com.example.model.CardSuit.HEARTS -> Color(0xFFFF4081)    // Neon Magenta
                com.example.model.CardSuit.DIAMONDS -> Color(0xFF00E5FF)  // Electric Cyan
                com.example.model.CardSuit.CLUBS -> Color(0xFF76FF03)     // Neon Lime
                com.example.model.CardSuit.SPADES -> Color(0xFFE040FB)    // Neon Violet
            }
        }
        com.example.model.CardDeckTheme.GOLDEN_ROYALTY -> {
            if (card.suit.isRed) Color(0xFFC62828) else Color(0xFFBF360C)
        }
        com.example.model.CardDeckTheme.BURROW_CRYSTAL -> {
            if (card.suit.isRed) Color(0xFFAB47BC) else Color(0xFF3F51B5)
        }
        com.example.model.CardDeckTheme.WOODLAND_NATURAL -> {
            if (card.suit.isRed) SuitRed else SuitBlack
        }
    }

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
                text = suitSymbol,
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
                        text = suitSymbol,
                        color = suitColor,
                        fontSize = 24.sp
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
private fun CardBackPattern(
    deckTheme: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL
) {
    val backColor = when (deckTheme) {
        com.example.model.CardDeckTheme.ARCADE_NEON -> Color(0xFF00E5FF)
        com.example.model.CardDeckTheme.GOLDEN_ROYALTY -> GoldAccent
        com.example.model.CardDeckTheme.BURROW_CRYSTAL -> Color(0xFFCE93D8)
        com.example.model.CardDeckTheme.WOODLAND_NATURAL -> Color(0xFF8D6E63)
    }

    val cardBackMod = remember(backColor) {
        Modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val marginCorner = CornerRadius(6f, 6f)
            val marginSize = Size((w - 8f).coerceAtLeast(1f), (h - 8f).coerceAtLeast(1f))
            val gridPath = Path().apply {
                val step = 12f
                var x = 0f
                while (x < w) {
                    moveTo(x, 0f)
                    lineTo(x + h, h)
                    moveTo(x, h)
                    lineTo(x + h, 0f)
                    x += step
                }
            }
            val gridStroke = Stroke(width = 1.5f)
            val pawColor = Color(0xFFD7CCC8)
            val centerMain = Offset(w / 2f, h / 2f + 2f)
            val toe1 = Offset(w / 2f - 4f, h / 2f - 4f)
            val toe2 = Offset(w / 2f, h / 2f - 6f)
            val toe3 = Offset(w / 2f + 4f, h / 2f - 4f)

            onDrawBehind {
                drawRoundRect(
                    color = backColor,
                    topLeft = Offset(4f, 4f),
                    size = marginSize,
                    cornerRadius = marginCorner
                )
                drawPath(
                    path = gridPath,
                    color = Color(0x33FFFFFF),
                    style = gridStroke
                )
                drawCircle(color = pawColor, radius = 6f, center = centerMain)
                drawCircle(color = pawColor, radius = 2.5f, center = toe1)
                drawCircle(color = pawColor, radius = 2.5f, center = toe2)
                drawCircle(color = pawColor, radius = 2.5f, center = toe3)
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize().then(cardBackMod))
}

@Composable
private fun BurrowBase(
    width: Dp,
    height: Dp,
    isCleared: Boolean,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current
) {
    Cached3DBurrowMound(
        isCleared = isCleared,
        dirtLight = ambientLighting.burrowDirtLight,
        dirtDark = ambientLighting.burrowDirtDark,
        pitColor = BurrowHole,
        grassLight = ambientLighting.burrowGrassLight,
        grassDark = ambientLighting.burrowGrassDark,
        rimHighlightAlpha = (if (isCleared) 0.14f else 0.08f) + (0.20f * ambientLighting.specularIntensity),
        rimTintColor = ambientLighting.keyLightColor,
        modifier = Modifier.size(width, height)
    )
}

@Composable
fun MoleSkinPreviewCanvas(
    skin: MoleSkin,
    modifier: Modifier = Modifier
) {
    MoleHead(
        specialType = SpecialCardType.NONE,
        isMatch = true,
        skin = skin,
        modifier = modifier
    )
}

@Composable
private fun MoleHead(
    specialType: SpecialCardType,
    isMatch: Boolean,
    skin: MoleSkin = MoleSkin.CLASSIC,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current,
    modifier: Modifier = Modifier
) {
    val moleDrawMod = remember(skin, specialType, isMatch) {
        Modifier.drawWithCache {
            val w = size.width
            val h = size.height

            // 1. Volumetric 3D Shaded Mole Head/Body based on cosmetic skin
            val (bodyHighlight, bodyBase, bodyShadow) = when (skin) {
                MoleSkin.ROBOT -> Triple(Color(0xFFB0BEC5), Color(0xFF546E7A), Color(0xFF263238))
                MoleSkin.NINJA -> Triple(Color(0xFF546E7A), Color(0xFF263238), Color(0xFF0A0F12))
                MoleSkin.ASTRONAUT -> Triple(Color.White, Color(0xFFE0E5E8), Color(0xFF90A4AE))
                MoleSkin.PIRATE, MoleSkin.CLASSIC -> Triple(Color(0xFFA1887F), Color(0xFF795548), Color(0xFF3E2723))
            }

            val bodyEllipsoid = prepare3DEllipsoid(
                topLeft = Offset(w * 0.14f, 0f),
                size = Size(w * 0.72f, h * 1.12f),
                highlightColor = bodyHighlight,
                baseColor = bodyBase,
                shadowColor = bodyShadow,
                specularAlpha = if (skin == MoleSkin.ROBOT || skin == MoleSkin.ASTRONAUT) 0.42f else 0.18f
            )

            // 2. 3D Snout & Volumetric Nose Sphere
            val snoutEllipsoid = when (skin) {
                MoleSkin.ROBOT -> prepare3DEllipsoid(
                    topLeft = Offset(w * 0.31f, h * 0.44f),
                    size = Size(w * 0.38f, h * 0.46f),
                    highlightColor = Color(0xFF78909C),
                    baseColor = Color(0xFF37474F),
                    shadowColor = Color(0xFF1C262B),
                    drawDropShadow = false,
                    specularAlpha = 0.25f
                )
                MoleSkin.NINJA -> prepare3DEllipsoid(
                    topLeft = Offset(w * 0.27f, h * 0.41f),
                    size = Size(w * 0.46f, h * 0.50f),
                    highlightColor = Color(0xFF37474F),
                    baseColor = Color(0xFF1E272C),
                    shadowColor = Color(0xFF080C0E),
                    drawDropShadow = false,
                    specularAlpha = 0.12f
                )
                MoleSkin.ASTRONAUT -> prepare3DEllipsoid(
                    topLeft = Offset(w * 0.29f, h * 0.44f),
                    size = Size(w * 0.42f, h * 0.46f),
                    highlightColor = Color.White,
                    baseColor = Color(0xFFCFD8DC),
                    shadowColor = Color(0xFF78909C),
                    drawDropShadow = false,
                    specularAlpha = 0.32f
                )
                MoleSkin.PIRATE, MoleSkin.CLASSIC -> prepare3DEllipsoid(
                    topLeft = Offset(w * 0.31f, h * 0.44f),
                    size = Size(w * 0.38f, h * 0.46f),
                    highlightColor = Color(0xFFFFE0B2),
                    baseColor = Color(0xFFFFAB91),
                    shadowColor = Color(0xFFD84315).copy(alpha = 0.7f),
                    drawDropShadow = false,
                    specularAlpha = 0.30f
                )
            }

            val noseSphere = when (skin) {
                MoleSkin.ROBOT -> prepare3DSphere(
                    center = Offset(w * 0.50f, h * 0.55f),
                    radius = w * 0.075f,
                    highlightColor = Color(0xFFE0F7FA),
                    baseColor = Color(0xFF00E5FF),
                    shadowColor = Color(0xFF00838F),
                    specularAlpha = 0.7f
                )
                MoleSkin.NINJA -> prepare3DSphere(
                    center = Offset(w * 0.50f, h * 0.55f),
                    radius = w * 0.065f,
                    highlightColor = Color(0xFF455A64),
                    baseColor = Color(0xFF10161A),
                    shadowColor = Color.Black,
                    specularAlpha = 0.35f
                )
                MoleSkin.ASTRONAUT -> prepare3DSphere(
                    center = Offset(w * 0.50f, h * 0.55f),
                    radius = w * 0.075f,
                    highlightColor = Color(0xFFFFF8E1),
                    baseColor = Color(0xFFFFB300),
                    shadowColor = Color(0xFFE65100),
                    specularAlpha = 0.65f
                )
                MoleSkin.PIRATE, MoleSkin.CLASSIC -> prepare3DSphere(
                    center = Offset(w * 0.50f, h * 0.55f),
                    radius = w * 0.085f,
                    highlightColor = Color(0xFFFF8A65),
                    baseColor = Color(0xFFD84315),
                    shadowColor = Color(0xFF7F0000),
                    specularAlpha = 0.65f
                )
            }

            // 3. Cached Eye / Visor Brushes & Spheres
            val robotVisorBrush = if (skin == MoleSkin.ROBOT) {
                Brush.verticalGradient(listOf(Color(0xFF006064), Color(0xFF00E5FF), Color(0xFF84FFFF)))
            } else null
            val piratePatch = if (skin == MoleSkin.PIRATE) {
                prepare3DEllipsoid(
                    topLeft = Offset(w * 0.26f, h * 0.19f),
                    size = Size(w * 0.19f, h * 0.23f),
                    highlightColor = Color(0xFF424242),
                    baseColor = Color(0xFF1A1A1A),
                    shadowColor = Color.Black,
                    drawDropShadow = false,
                    specularAlpha = 0.25f
                )
            } else null
            val pirateEarringBrush = if (skin == MoleSkin.PIRATE) {
                Brush.linearGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFD700), Color(0xFFE65100)))
            } else null
            val ninjaEyeBrush = if (skin == MoleSkin.NINJA) {
                Brush.radialGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFD700), Color(0xFFFF8F00)))
            } else null
            val astronautVisorBrush = if (skin == MoleSkin.ASTRONAUT) {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFE082), Color(0xFFFFB300), Color(0xFFE65100)),
                    start = Offset(w * 0.25f, h * 0.18f),
                    end = Offset(w * 0.75f, h * 0.46f)
                )
            } else null

            val eyeLeftSphere = when (skin) {
                MoleSkin.CLASSIC -> prepare3DSphere(Offset(w * 0.36f, h * 0.30f), w * 0.055f, Color(0xFF424242), Color(0xFF212121), Color.Black, 0.85f)
                MoleSkin.NINJA -> prepare3DSphere(Offset(w * 0.38f, h * 0.30f), w * 0.025f, Color(0xFF424242), Color(0xFF212121), Color.Black, 0.7f)
                else -> null
            }
            val eyeRightSphere = when (skin) {
                MoleSkin.CLASSIC, MoleSkin.PIRATE -> prepare3DSphere(Offset(w * 0.64f, h * 0.30f), w * 0.055f, Color(0xFF424242), Color(0xFF212121), Color.Black, 0.85f)
                MoleSkin.NINJA -> prepare3DSphere(Offset(w * 0.62f, h * 0.30f), w * 0.025f, Color(0xFF424242), Color(0xFF212121), Color.Black, 0.7f)
                else -> null
            }

            // 4. Cached Headgear Paths, Brushes & Spheres
            val jesterPath = if (specialType == SpecialCardType.JOKER) {
                Path().apply {
                    moveTo(w * 0.25f, h * 0.15f)
                    lineTo(w * 0.10f, -h * 0.4f)
                    lineTo(w * 0.35f, 0f)
                    lineTo(w * 0.50f, -h * 0.5f)
                    lineTo(w * 0.65f, 0f)
                    lineTo(w * 0.90f, -h * 0.4f)
                    lineTo(w * 0.75f, h * 0.15f)
                    close()
                }
            } else null
            val jesterBrush = if (specialType == SpecialCardType.JOKER) {
                Brush.verticalGradient(listOf(Color(0xFFFF80AB), JokerMagenta, JokerPurple))
            } else null
            val jesterBell1 = if (specialType == SpecialCardType.JOKER) prepare3DSphere(Offset(w * 0.10f, -h * 0.4f), 3.4.dp.toPx(), Color(0xFFFFF59D), GoldAccent, Color(0xFFE65100)) else null
            val jesterBell2 = if (specialType == SpecialCardType.JOKER) prepare3DSphere(Offset(w * 0.50f, -h * 0.5f), 3.8.dp.toPx(), Color(0xFFFFF59D), GoldAccent, Color(0xFFE65100)) else null
            val jesterBell3 = if (specialType == SpecialCardType.JOKER) prepare3DSphere(Offset(w * 0.90f, -h * 0.4f), 3.4.dp.toPx(), Color(0xFFFFF59D), GoldAccent, Color(0xFFE65100)) else null

            val bombHelmetBrush = if (specialType == SpecialCardType.BOMB) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFCC80), BombOrange, BombDark),
                    center = Offset(w * 0.40f, -h * 0.12f),
                    radius = (w * 0.5f).coerceAtLeast(1f)
                )
            } else null
            val bombSparkSphere = if (specialType == SpecialCardType.BOMB) {
                prepare3DSphere(Offset(w * 0.55f, -h * 0.60f), 3.5.dp.toPx(), Color.White, Color(0xFFFFEB3B), Color(0xFFFF6D00), specularAlpha = 0.8f)
            } else null
            val shadesBrush = if (specialType == SpecialCardType.GOLDEN_MOLE) {
                Brush.linearGradient(listOf(Color(0xFF616161), Color(0xFF212121), Color.Black))
            } else null

            val pirateHatPath = if (specialType == SpecialCardType.NONE && skin == MoleSkin.PIRATE) {
                Path().apply {
                    moveTo(w * 0.08f, h * 0.12f)
                    cubicTo(w * 0.15f, -h * 0.40f, w * 0.85f, -h * 0.40f, w * 0.92f, h * 0.12f)
                    cubicTo(w * 0.68f, -h * 0.12f, w * 0.32f, -h * 0.12f, w * 0.08f, h * 0.12f)
                    close()
                }
            } else null
            val pirateHatFillBrush = if (pirateHatPath != null) Brush.verticalGradient(listOf(Color(0xFF424242), Color(0xFF1A1A1A), Color.Black)) else null
            val pirateHatTrimBrush = if (pirateHatPath != null) Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFFF59D), Color(0xFFE65100))) else null
            val pirateSkullSphere = if (pirateHatPath != null) prepare3DSphere(Offset(w * 0.50f, -h * 0.18f), w * 0.048f, Color.White, Color(0xFFEEEEEE), Color(0xFF9E9E9E)) else null

            val robotAntennaBrush = if (specialType == SpecialCardType.NONE && skin == MoleSkin.ROBOT) Brush.horizontalGradient(listOf(Color(0xFFCFD8DC), Color(0xFF607D8B))) else null
            val robotTipSphere = if (specialType == SpecialCardType.NONE && skin == MoleSkin.ROBOT) prepare3DSphere(Offset(w * 0.50f, -h * 0.35f), w * 0.068f, Color(0xFFFF8A80), Color(0xFFFF1744), Color(0xFFB71C1C), specularAlpha = 0.75f) else null
            val robotRivetL = if (specialType == SpecialCardType.NONE && skin == MoleSkin.ROBOT) prepare3DSphere(Offset(w * 0.22f, h * 0.15f), 2.5f, Color.White, Color(0xFFB0BEC5), Color(0xFF455A64)) else null
            val robotRivetR = if (specialType == SpecialCardType.NONE && skin == MoleSkin.ROBOT) prepare3DSphere(Offset(w * 0.78f, h * 0.15f), 2.5f, Color.White, Color(0xFFB0BEC5), Color(0xFF455A64)) else null

            val ninjaPlateBrush = if (specialType == SpecialCardType.NONE && skin == MoleSkin.NINJA) Brush.horizontalGradient(listOf(Color(0xFF78909C), Color(0xFFECEFF1), Color(0xFF607D8B))) else null
            val ninjaRivetSphere = if (specialType == SpecialCardType.NONE && skin == MoleSkin.NINJA) prepare3DSphere(Offset(w * 0.50f, h * 0.14f), w * 0.022f, Color(0xFF78909C), Color(0xFF37474F), Color.Black) else null

            val astroHelmetBrush = if (specialType == SpecialCardType.NONE && skin == MoleSkin.ASTRONAUT) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), Color(0xFF81D4FA).copy(alpha = 0.45f))) else null
            val astroTipSphere = if (specialType == SpecialCardType.NONE && skin == MoleSkin.ASTRONAUT) prepare3DSphere(Offset(w * 0.90f, -h * 0.30f), w * 0.045f, Color(0xFFE0F7FA), Color(0xFF00E5FF), Color(0xFF006064)) else null

            val classicCrownBrush = if (specialType == SpecialCardType.NONE && skin == MoleSkin.CLASSIC && isMatch) {
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF59D), GoldAccent, Color(0xFFE65100)),
                    center = Offset(w * 0.42f, 0f),
                    radius = (w * 0.4f).coerceAtLeast(1f)
                )
            } else null

            onDrawBehind {
                drawCachedEllipsoid(bodyEllipsoid)
                drawCachedEllipsoid(snoutEllipsoid)
                drawCachedSphere(noseSphere)

                when (skin) {
                    MoleSkin.ROBOT -> {
                        if (robotVisorBrush != null) {
                            drawRoundRect(
                                brush = robotVisorBrush,
                                topLeft = Offset(w * 0.25f, h * 0.21f),
                                size = Size(w * 0.50f, h * 0.17f),
                                cornerRadius = CornerRadius(5f, 5f)
                            )
                        }
                        drawLine(
                            color = Color.White.copy(alpha = 0.9f),
                            start = Offset(w * 0.30f, h * 0.27f),
                            end = Offset(w * 0.70f, h * 0.27f),
                            strokeWidth = 2.5f
                        )
                    }
                    MoleSkin.PIRATE -> {
                        if (piratePatch != null) drawCachedEllipsoid(piratePatch)
                        drawLine(
                            color = Color(0xFF212121),
                            start = Offset(w * 0.16f, h * 0.14f),
                            end = Offset(w * 0.54f, h * 0.42f),
                            strokeWidth = 2.5f
                        )
                        drawCachedSphere(eyeRightSphere)
                        if (pirateEarringBrush != null) {
                            drawArc(
                                brush = pirateEarringBrush,
                                startAngle = 290f,
                                sweepAngle = 240f,
                                useCenter = false,
                                topLeft = Offset(w * 0.80f, h * 0.22f),
                                size = Size(w * 0.14f, h * 0.18f),
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }
                    MoleSkin.NINJA -> {
                        if (ninjaEyeBrush != null) {
                            drawOval(brush = ninjaEyeBrush, topLeft = Offset(w * 0.31f, h * 0.26f), size = Size(w * 0.14f, h * 0.09f))
                            drawOval(brush = ninjaEyeBrush, topLeft = Offset(w * 0.55f, h * 0.26f), size = Size(w * 0.14f, h * 0.09f))
                        }
                        drawCachedSphere(eyeLeftSphere)
                        drawCachedSphere(eyeRightSphere)
                    }
                    MoleSkin.ASTRONAUT -> {
                        if (astronautVisorBrush != null) {
                            drawRoundRect(
                                brush = astronautVisorBrush,
                                topLeft = Offset(w * 0.25f, h * 0.18f),
                                size = Size(w * 0.50f, h * 0.28f),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                        }
                        drawLine(
                            color = Color.White.copy(alpha = 0.90f),
                            start = Offset(w * 0.30f, h * 0.23f),
                            end = Offset(w * 0.48f, h * 0.23f),
                            strokeWidth = 2.5f
                        )
                    }
                    MoleSkin.CLASSIC -> {
                        drawCachedSphere(eyeLeftSphere)
                        drawCachedSphere(eyeRightSphere)
                    }
                }

                when (specialType) {
                    SpecialCardType.JOKER -> {
                        if (jesterPath != null && jesterBrush != null) {
                            drawPath(jesterPath, brush = jesterBrush)
                        }
                        drawCachedSphere(jesterBell1)
                        drawCachedSphere(jesterBell2)
                        drawCachedSphere(jesterBell3)
                    }
                    SpecialCardType.BOMB -> {
                        if (bombHelmetBrush != null) {
                            drawArc(
                                brush = bombHelmetBrush,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(w * 0.20f, -h * 0.25f),
                                size = Size(w * 0.60f, h * 0.60f)
                            )
                        }
                        drawLine(
                            color = Color(0xFF5D4037),
                            start = Offset(w * 0.50f, -h * 0.25f),
                            end = Offset(w * 0.55f, -h * 0.60f),
                            strokeWidth = 2.5f
                        )
                        drawCachedSphere(bombSparkSphere)
                    }
                    SpecialCardType.GOLDEN_MOLE -> {
                        if (shadesBrush != null) {
                            drawRoundRect(brush = shadesBrush, topLeft = Offset(w * 0.25f, h * 0.21f), size = Size(w * 0.21f, h * 0.21f), cornerRadius = CornerRadius(3f, 3f))
                            drawRoundRect(brush = shadesBrush, topLeft = Offset(w * 0.54f, h * 0.21f), size = Size(w * 0.21f, h * 0.21f), cornerRadius = CornerRadius(3f, 3f))
                        }
                        drawLine(Color(0xFFD4AF37), Offset(w * 0.46f, h * 0.28f), Offset(w * 0.54f, h * 0.28f), strokeWidth = 2.5f)
                        drawLine(Color.White.copy(alpha = 0.6f), Offset(w * 0.28f, h * 0.25f), Offset(w * 0.38f, h * 0.25f), strokeWidth = 1.8f)
                        drawLine(Color.White.copy(alpha = 0.6f), Offset(w * 0.57f, h * 0.25f), Offset(w * 0.67f, h * 0.25f), strokeWidth = 1.8f)
                    }
                    SpecialCardType.NONE -> {
                        when (skin) {
                            MoleSkin.PIRATE -> {
                                if (pirateHatPath != null && pirateHatFillBrush != null && pirateHatTrimBrush != null) {
                                    drawPath(pirateHatPath, brush = pirateHatFillBrush)
                                    drawPath(pirateHatPath, brush = pirateHatTrimBrush, style = Stroke(width = 2.2f))
                                }
                                drawCachedSphere(pirateSkullSphere)
                                drawLine(Color.White, Offset(w * 0.46f, -h * 0.14f), Offset(w * 0.54f, -h * 0.14f), strokeWidth = 2f)
                            }
                            MoleSkin.ROBOT -> {
                                if (robotAntennaBrush != null) {
                                    drawLine(brush = robotAntennaBrush, start = Offset(w * 0.50f, 0f), end = Offset(w * 0.50f, -h * 0.35f), strokeWidth = 3.5f)
                                }
                                drawCachedSphere(robotTipSphere)
                                drawCachedSphere(robotRivetL)
                                drawCachedSphere(robotRivetR)
                            }
                            MoleSkin.NINJA -> {
                                if (ninjaPlateBrush != null) {
                                    drawRoundRect(brush = ninjaPlateBrush, topLeft = Offset(w * 0.30f, h * 0.08f), size = Size(w * 0.40f, h * 0.12f), cornerRadius = CornerRadius(2.5f, 2.5f))
                                }
                                drawCachedSphere(ninjaRivetSphere)
                            }
                            MoleSkin.ASTRONAUT -> {
                                if (astroHelmetBrush != null) {
                                    drawArc(
                                        brush = astroHelmetBrush,
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        topLeft = Offset(w * 0.10f, -h * 0.28f),
                                        size = Size(w * 0.80f, h * 0.85f),
                                        style = Stroke(width = 3f)
                                    )
                                }
                                drawLine(Color(0xFFCFD8DC), Offset(w * 0.80f, 0f), Offset(w * 0.90f, -h * 0.30f), strokeWidth = 2.5f)
                                drawCachedSphere(astroTipSphere)
                            }
                            MoleSkin.CLASSIC -> {
                                if (classicCrownBrush != null) {
                                    drawArc(
                                        brush = classicCrownBrush,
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
            }
        }
    }
    Box(modifier = modifier.then(moleDrawMod)) {
        // Lightweight ambient key-light rim & nocturnal shade pass without rebuilding cached 3D geometry
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shadeAlpha = (ambientLighting.boardDimAlpha * 0.45f).coerceIn(0f, 0.24f)
            if (shadeAlpha > 0.01f) {
                drawOval(
                    color = ambientLighting.dimOverlayColor.copy(alpha = shadeAlpha),
                    topLeft = Offset(w * 0.14f, 0f),
                    size = Size(w * 0.72f, h * 1.02f)
                )
            }
            val rimGlowAlpha = (0.14f * ambientLighting.specularIntensity).coerceIn(0.03f, 0.22f)
            drawArc(
                color = ambientLighting.keyLightColor.copy(alpha = rimGlowAlpha),
                startAngle = 195f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(w * 0.16f, h * 0.03f),
                size = Size(w * 0.68f, h * 0.90f),
                style = Stroke(width = (w * 0.03f).coerceIn(1.2f, 3.2f))
            )
        }
    }
}

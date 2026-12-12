package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.graphics3d.BoardAmbientLighting
import com.example.ui.graphics3d.Graphics3D.Cached3DCardExtrusion
import com.example.ui.graphics3d.LocalBoardAmbientLighting
import com.example.model.GameCard
import com.example.model.SpecialCardType
import com.example.model.TutorialHighlightTarget
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowDirtLight
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardCream
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.JokerMagenta
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import com.example.ui.theme.SuitBlack
import com.example.ui.theme.SuitRed

@Composable
fun BottomControlTray(
    stock: List<GameCard>,
    wasteCard: GameCard?,
    powerMeter: Int,
    isGoldenMalletActive: Boolean,
    peekMeter: Int,
    peekedCard: GameCard?,
    reDealsRemaining: Int,
    canUndo: Boolean,
    wildCardsCount: Int = 0,
    undoTokensCount: Int = 0,
    peekTokensCount: Int = 0,
    deckTheme: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL,
    is3DGraphicsEnabled: Boolean = true,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current,
    tutorialHighlightTarget: TutorialHighlightTarget = TutorialHighlightTarget.NONE,
    onDrawStock: () -> Unit,
    onActivateGoldenMallet: () -> Unit,
    onPeek: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onOpenShop: () -> Unit = {},
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        ambientLighting.trayBackgroundTop,
                        ambientLighting.trayBackgroundBottom
                    )
                )
            )
            .border(
                width = 1.dp,
                color = ambientLighting.trayBorderColor,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. 3D Stock Pile Stack (with Peek Overlay)
            StockPileView(
                count = stock.size,
                peekedCard = peekedCard,
                reDealsRemaining = reDealsRemaining,
                is3DGraphicsEnabled = is3DGraphicsEnabled,
                ambientLighting = ambientLighting,
                isTutorialHighlighted = tutorialHighlightTarget == TutorialHighlightTarget.STOCK_PILE,
                onDraw = onDrawStock
            )

            // 2. 3D Waste Pile (Current Card with 3D Flip on Draw)
            WastePileView(
                wasteCard = wasteCard,
                deckTheme = deckTheme,
                is3DGraphicsEnabled = is3DGraphicsEnabled,
                ambientLighting = ambientLighting
            )

            // 3. Power-Up: Wild Card (Golden Mallet Smash)
            WildCardButton(
                powerMeter = powerMeter,
                isActive = isGoldenMalletActive,
                wildCardsCount = wildCardsCount,
                isTutorialHighlighted = tutorialHighlightTarget == TutorialHighlightTarget.WILD_BUTTON,
                onActivate = onActivateGoldenMallet
            )

            // 4. Power-Up: Peek (Periscope Mole)
            PeekButton(
                peekMeter = peekMeter,
                isPeeking = peekedCard != null,
                peekTokensCount = peekTokensCount,
                onPeek = onPeek
            )

            // 5. Utility: Hint, Undo & New Deal Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Hint Pill Button (Costs 50 Points)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(GoldAccent, Color(0xFFEF6C00))))
                        .clickable { onHint() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("hint_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Hint (Costs 50 Points)",
                        tint = BurrowDirtDark,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "HINT",
                        color = BurrowDirtDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasUndoAvailable = canUndo || undoTokensCount > 0
                    Box {
                        IconButton(
                            onClick = onUndo,
                            enabled = hasUndoAvailable,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (hasUndoAvailable) MeadowGrassGreen else Color(0x332E7D32))
                                .testTag("undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Undo,
                                contentDescription = "Undo Move",
                                tint = if (hasUndoAvailable) Color.White else Color(0x66FFFFFF),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (undoTokensCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1976D2))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "$undoTokensCount",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onNewGame,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MeadowGrassGreen)
                            .testTag("new_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "New Game",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StockPileView(
    count: Int,
    peekedCard: GameCard?,
    reDealsRemaining: Int,
    is3DGraphicsEnabled: Boolean = true,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current,
    isTutorialHighlighted: Boolean = false,
    onDraw: () -> Unit
) {
    val stackThickness = when {
        count >= 12 -> 7.dp
        count >= 5 -> 5.dp
        count > 0 -> 3.dp
        else -> 0.dp
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(62.dp, 86.dp + 7.dp)
                .graphicsLayer {
                    if (is3DGraphicsEnabled) {
                        rotationX = 8f
                        cameraDistance = 14f * density
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            if (stackThickness > 0.dp) {
                Cached3DCardExtrusion(
                    extrudeDepth = stackThickness,
                    cornerRadius = 9.dp,
                    edgeColorTop = Color(0xFF8D6E63),
                    edgeColorBottom = Color(0xFF2E1A12),
                    shadowAlpha = ambientLighting.shadowAlpha,
                    modifier = Modifier
                        .size(62.dp, 86.dp + stackThickness)
                        .align(Alignment.BottomCenter)
                )
            }

            val stockInteractionSource = remember { MutableInteractionSource() }
            val isStockPressed by stockInteractionSource.collectIsPressedAsState()
            val stockPressScale by animateFloatAsState(
                targetValue = if (isStockPressed && is3DGraphicsEnabled) 0.955f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
                label = "stock_press_scale"
            )
            val stockPressSink = if (isStockPressed && is3DGraphicsEnabled) 1.5.dp else 0.dp

            Box(
                modifier = Modifier
                    .size(62.dp, 86.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (7.dp - stackThickness) + stockPressSink)
                    .scale(stockPressScale)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (peekedCard != null) Brush.verticalGradient(listOf(CardCream, Color(0xFFF1F8E9)))
                        else if (count > 0) Brush.linearGradient(listOf(BurrowDirtLight, BurrowDirtDark))
                        else SolidColor(Color(0x33000000))
                    )
                    .border(
                        width = if (isTutorialHighlighted) 3.dp else if (peekedCard != null) 2.dp else 1.5.dp,
                        color = if (isTutorialHighlighted) Color(0xFF00E5FF)
                        else if (peekedCard != null) Color(0xFF00E676)
                        else if (count > 0) GoldAccent.copy(alpha = 0.7f)
                        else Color.Gray.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(9.dp)
                    )
                    .testTag("stock_pile")
                    .clickable(
                        interactionSource = stockInteractionSource,
                        indication = ripple()
                    ) {
                        onDraw()
                    },
                contentAlignment = Alignment.Center
            ) {
            if (peekedCard != null) {
                // Reveal the next card in stock (Peek power-up active!)
                val suitColor = if (peekedCard.suit.isRed) SuitRed else SuitBlack
                Column(
                    modifier = Modifier.padding(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "👁️ NEXT",
                        color = Color(0xFF00C853),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${peekedCard.rank.label}${peekedCard.suit.symbol}",
                        color = suitColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "TAP DRAW",
                        color = Color.DarkGray,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (count > 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DRAW",
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$count",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "cards",
                        color = Color(0xFFC8E6C9),
                        fontSize = 9.sp
                    )
                }
            } else if (reDealsRemaining > 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "RE-DEAL",
                        color = GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "♻ ($reDealsRemaining)",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "EMPTY",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        }
        Text(
            text = "Stock",
            color = Color(0xFFC8E6C9),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun WastePileView(
    wasteCard: GameCard?,
    deckTheme: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL,
    is3DGraphicsEnabled: Boolean = true,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current
) {
    // Animate 3D card flip & scale bounce whenever wasteCard changes
    val flipAnim = remember { Animatable(0f) }
    LaunchedEffect(wasteCard?.id) {
        if (is3DGraphicsEnabled && wasteCard != null) {
            flipAnim.snapTo(-72f)
            flipAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
        } else {
            flipAnim.snapTo(0f)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(62.dp, 86.dp + 5.dp)
                .graphicsLayer {
                    if (is3DGraphicsEnabled) {
                        rotationX = 8f
                        rotationY = flipAnim.value
                        val liftScale = 1f + 0.10f * (kotlin.math.abs(flipAnim.value) / 72f)
                        scaleX = liftScale
                        scaleY = liftScale
                        cameraDistance = 14f * density
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            if (wasteCard != null) {
                Cached3DCardExtrusion(
                    extrudeDepth = 5.dp,
                    cornerRadius = 9.dp,
                    edgeColorTop = Color(0xFFD7CCC8),
                    edgeColorBottom = Color(0xFF8D6E63),
                    shadowAlpha = ambientLighting.shadowAlpha,
                    modifier = Modifier
                        .size(62.dp, 86.dp + 5.dp)
                        .align(Alignment.BottomCenter)
                )
            }

            Box(
                modifier = Modifier
                    .size(62.dp, 86.dp)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (wasteCard != null) {
                            when (wasteCard.specialType) {
                                SpecialCardType.JOKER -> Brush.verticalGradient(listOf(Color(0xFFFFF9C4), Color(0xFFF3E5F5), CardCream))
                                SpecialCardType.BOMB -> Brush.verticalGradient(listOf(Color(0xFFFFE0B2), Color(0xFFFFCCBC), CardCream))
                                SpecialCardType.GOLDEN_MOLE -> Brush.verticalGradient(listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3), CardCream))
                                SpecialCardType.NONE -> Brush.linearGradient(listOf(Color.White, CardCream, Color(0xFFEFECE0)))
                            }
                        } else SolidColor(Color.DarkGray)
                    )
                    .background(
                        if (wasteCard != null) {
                            ambientLighting.cardSurfaceTintColor.copy(alpha = ambientLighting.cardSurfaceTintAlpha * 0.85f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .border(
                        width = 2.dp,
                        color = when (wasteCard?.specialType) {
                            SpecialCardType.JOKER -> JokerMagenta
                            SpecialCardType.BOMB -> Color(0xFFFF5722)
                            SpecialCardType.GOLDEN_MOLE -> GoldAccent
                            else -> CardBorder
                        },
                        shape = RoundedCornerShape(9.dp)
                    )
                    .padding(4.dp)
                    .testTag("waste_pile"),
                contentAlignment = Alignment.Center
            ) {
            if (wasteCard != null) {
                val suitSymbol = when (wasteCard.suit) {
                    com.example.model.CardSuit.SPADES -> deckTheme.spadeSymbol
                    com.example.model.CardSuit.CLUBS -> deckTheme.clubSymbol
                    com.example.model.CardSuit.HEARTS -> deckTheme.heartSymbol
                    com.example.model.CardSuit.DIAMONDS -> deckTheme.diamondSymbol
                }

                val suitColor = when (deckTheme) {
                    com.example.model.CardDeckTheme.ARCADE_NEON -> {
                        when (wasteCard.suit) {
                            com.example.model.CardSuit.HEARTS -> Color(0xFFFF4081)
                            com.example.model.CardSuit.DIAMONDS -> Color(0xFF00E5FF)
                            com.example.model.CardSuit.CLUBS -> Color(0xFF76FF03)
                            com.example.model.CardSuit.SPADES -> Color(0xFFE040FB)
                        }
                    }
                    com.example.model.CardDeckTheme.GOLDEN_ROYALTY -> {
                        if (wasteCard.suit.isRed) Color(0xFFC62828) else Color(0xFFBF360C)
                    }
                    com.example.model.CardDeckTheme.BURROW_CRYSTAL -> {
                        if (wasteCard.suit.isRed) Color(0xFFAB47BC) else Color(0xFF3F51B5)
                    }
                    com.example.model.CardDeckTheme.WOODLAND_NATURAL -> {
                        if (wasteCard.suit.isRed) SuitRed else SuitBlack
                    }
                }

                Column(
                    modifier = Modifier.padding(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = wasteCard.rank.label,
                            color = suitColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = suitSymbol,
                            color = suitColor,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        text = when (wasteCard.specialType) {
                            SpecialCardType.JOKER -> "🃏"
                            SpecialCardType.BOMB -> "💣"
                            SpecialCardType.GOLDEN_MOLE -> "⭐"
                            SpecialCardType.NONE -> suitSymbol
                        },
                        color = suitColor,
                        fontSize = 22.sp
                    )

                    Text(
                        text = when (wasteCard.specialType) {
                            SpecialCardType.JOKER -> "WILD"
                            SpecialCardType.BOMB -> "BOOM"
                            SpecialCardType.GOLDEN_MOLE -> "+500"
                            SpecialCardType.NONE -> wasteCard.rank.label
                        },
                        color = if (wasteCard.isSpecial) GoldAccent else suitColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(text = "Play", color = Color.Gray, fontSize = 11.sp)
            }
            }
        }
        Text(
            text = "Active Target",
            color = GoldAccent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun WildCardButton(
    powerMeter: Int,
    isActive: Boolean,
    wildCardsCount: Int = 0,
    isTutorialHighlighted: Boolean = false,
    onActivate: () -> Unit
) {
    val isReady = powerMeter >= 100
    val canUse = isReady || wildCardsCount > 0

    val infiniteTransition = rememberInfiniteTransition(label = "wild_pulse")
    val pulseScale by if (isReady || isTutorialHighlighted || (canUse && !isActive)) {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else {
        remember { androidx.compose.animation.core.Animatable(1.0f) }.asState()
    }

    val wildInteractionSource = remember { MutableInteractionSource() }
    val isWildPressed by wildInteractionSource.collectIsPressedAsState()
    val wildPressScale by animateFloatAsState(
        targetValue = if (isWildPressed && (canUse || isActive)) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "wild_press_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.scale(pulseScale * wildPressScale)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) Brush.radialGradient(listOf(GoldGlow, GoldAccent, Color(0xFFFF8F00)))
                    else if (isReady || wildCardsCount > 0) Brush.radialGradient(listOf(GoldGlow, GoldAccent))
                    else Brush.radialGradient(listOf(BurrowDirtLight, BurrowDirtDark))
                )
                .border(
                    width = if (isTutorialHighlighted) 3.dp else if (isReady || isActive || wildCardsCount > 0) 2.dp else 1.dp,
                    color = if (isTutorialHighlighted) Color(0xFF00E5FF)
                    else if (isActive || isReady || wildCardsCount > 0) GoldAccent
                    else Color(0x66FFFFFF),
                    shape = CircleShape
                )
                .testTag("wild_card_button")
                .clickable(
                    interactionSource = wildInteractionSource,
                    indication = ripple(bounded = false, radius = 28.dp),
                    enabled = canUse || isActive,
                    onClick = onActivate
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "🌟", fontSize = 18.sp)
                Text(
                    text = if (isActive) "ACTIVE" else if (isReady) "READY" else if (wildCardsCount > 0) "+$wildCardsCount" else "$powerMeter%",
                    color = if (isReady || isActive || wildCardsCount > 0) BurrowDirtDark else Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }

            if (wildCardsCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(GoldAccent)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$wildCardsCount",
                        color = BurrowDirtDark,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { powerMeter / 100f },
            modifier = Modifier
                .width(44.dp)
                .height(3.dp)
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = GoldAccent,
            trackColor = Color(0x33FFFFFF)
        )

        Text(
            text = "Wild Card",
            color = if (isReady || isActive || wildCardsCount > 0) GoldAccent else Color(0xFFC8E6C9),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

@Composable
private fun PeekButton(
    peekMeter: Int,
    isPeeking: Boolean,
    peekTokensCount: Int = 0,
    onPeek: () -> Unit
) {
    val isReady = peekMeter >= 100
    val canUse = isReady || peekTokensCount > 0

    val peekInteractionSource = remember { MutableInteractionSource() }
    val isPeekPressed by peekInteractionSource.collectIsPressedAsState()
    val peekPressScale by animateFloatAsState(
        targetValue = if (isPeekPressed && canUse) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "peek_press_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.scale(peekPressScale)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    if (isPeeking) Brush.radialGradient(listOf(Color(0xFF80D8FF), Color(0xFF00B0FF)))
                    else if (isReady || peekTokensCount > 0) Brush.radialGradient(listOf(Color(0xFFE0F7FA), Color(0xFF26C6DA)))
                    else Brush.radialGradient(listOf(BurrowDirtLight, BurrowDirtDark))
                )
                .border(
                    width = if (isReady || isPeeking || peekTokensCount > 0) 2.dp else 1.dp,
                    color = if (isPeeking || isReady || peekTokensCount > 0) Color(0xFF00E5FF) else Color(0x66FFFFFF),
                    shape = CircleShape
                )
                .testTag("peek_button")
                .clickable(
                    interactionSource = peekInteractionSource,
                    indication = ripple(bounded = false, radius = 28.dp),
                    enabled = canUse,
                    onClick = onPeek
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "👁️", fontSize = 18.sp)
                Text(
                    text = if (isPeeking) "PEEK!" else if (isReady) "READY" else if (peekTokensCount > 0) "+$peekTokensCount" else "$peekMeter%",
                    color = if (isReady || isPeeking || peekTokensCount > 0) Color(0xFF004D40) else Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }

            if (peekTokensCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF00E5FF))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$peekTokensCount",
                        color = Color(0xFF004D40),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { peekMeter / 100f },
            modifier = Modifier
                .width(44.dp)
                .height(3.dp)
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = Color(0xFF00E5FF),
            trackColor = Color(0x33FFFFFF)
        )

        Text(
            text = "Peek Stock",
            color = if (isReady || isPeeking || peekTokensCount > 0) Color(0xFF80D8FF) else Color(0xFFC8E6C9),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

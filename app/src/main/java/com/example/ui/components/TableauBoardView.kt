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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.logic.TriPeaksEngine
import com.example.model.ActiveObstacleCard
import com.example.model.GameCard
import com.example.model.MoleKingAttackType
import com.example.model.MoleKingTelegraph
import com.example.ui.graphics3d.BoardAmbientLighting
import com.example.ui.graphics3d.LocalBoardAmbientLighting

@Composable
fun TableauBoardView(
    tableau: List<GameCard>,
    wasteCard: GameCard?,
    isWildMalletActive: Boolean,
    showHints: Boolean = true,
    hintedCardId: Int? = null,
    tutorialTargetCardId: Int? = null,
    deckTheme: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL,
    moleSkin: com.example.model.MoleSkin = com.example.model.MoleSkin.CLASSIC,
    activeTelegraph: MoleKingTelegraph? = null,
    activeObstacles: List<ActiveObstacleCard> = emptyList(),
    is3DGraphicsEnabled: Boolean = true,
    isScreenShaking: Boolean = false,
    ambientLighting: BoardAmbientLighting = LocalBoardAmbientLighting.current,
    onCardPressed: (cardId: Int) -> Unit = {},
    onWhackCard: (cardId: Int, tapX: Float, tapY: Float) -> Unit,
    onWhackObstacle: (obstacleId: Long, tapX: Float, tapY: Float) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val hasTelegraph = activeTelegraph != null && activeTelegraph.isActive
    val beaconPulse: Float
    val shockwaveRing: Float
    if (hasTelegraph) {
        val telegraphTransition = rememberInfiniteTransition(label = "telegraph_beacon")
        val bp by telegraphTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "beacon_alpha"
        )
        val sr by telegraphTransition.animateFloat(
            initialValue = 10f,
            targetValue = 65f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shockwave_radius"
        )
        beaconPulse = bp
        shockwaveRing = sr
    } else {
        beaconPulse = 0f
        shockwaveRing = 10f
    }

    val sharedHintPulse = if (showHints || hintedCardId != null || tutorialTargetCardId != null) {
        val hintTransition = rememberInfiniteTransition(label = "shared_card_hint_pulse")
        val pulse by hintTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hint_pulse"
        )
        pulse
    } else {
        0f
    }

    // Smooth animated 3D arcade table tilt + seismic impact wobble
    val tableTiltX by animateFloatAsState(
        targetValue = when {
            !is3DGraphicsEnabled -> 0f
            isScreenShaking -> 16f
            else -> 11f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "table_tilt_x"
    )
    val tableShakeY by animateFloatAsState(
        targetValue = if (is3DGraphicsEnabled && isScreenShaking) 4.5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy),
        label = "table_shake_y"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (is3DGraphicsEnabled) {
                    rotationX = tableTiltX
                    rotationY = tableShakeY
                    cameraDistance = 18f * density
                }
            }
            .testTag("tableau_board_3d_stage")
    ) {
        val totalWidth = maxWidth
        val totalHeight = maxHeight

        // Dynamic card sizing based on screen width (compact vs tablet)
        val calculatedCardWidth = (totalWidth * 0.165f).coerceIn(48.dp, 84.dp)
        val calculatedCardHeight = calculatedCardWidth * 1.36f

        // 0. 3D Arcade Felt / Meadow Table Rim Surface with weather-reactive ambient lighting
        if (is3DGraphicsEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val padX = 4.dp.toPx()
                        val padY = 6.dp.toPx()
                        val cr = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                        val rectSize = Size(
                            (size.width - padX * 2f).coerceAtLeast(1f),
                            (size.height - padY * 2f).coerceAtLeast(1f)
                        )
                        val woodOffset = Offset(padX, padY + 6.dp.toPx())
                        val feltOffset = Offset(padX, padY)
                        val bevelStroke = Stroke(width = 1.5.dp.toPx())

                        onDrawBehind {
                            val woodBrush = Brush.verticalGradient(
                                listOf(ambientLighting.tableWoodTop, ambientLighting.tableWoodBottom)
                            )
                            val feltBrush = Brush.verticalGradient(
                                listOf(
                                    ambientLighting.tableFeltTop,
                                    ambientLighting.tableFeltMid,
                                    ambientLighting.tableFeltBottom
                                )
                            )
                            val bevelBrush = Brush.linearGradient(
                                colors = listOf(
                                    ambientLighting.bevelHighlightColor,
                                    ambientLighting.keyLightColor.copy(alpha = 0.20f * ambientLighting.specularIntensity),
                                    ambientLighting.bevelShadowColor
                                ),
                                start = Offset(size.width * ambientLighting.lightOriginX, 0f),
                                end = Offset(size.width * (1f - ambientLighting.lightOriginX), size.height)
                            )
                            drawRoundRect(
                                brush = woodBrush,
                                topLeft = woodOffset,
                                size = rectSize,
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                brush = feltBrush,
                                topLeft = feltOffset,
                                size = rectSize,
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                brush = bevelBrush,
                                topLeft = feltOffset,
                                size = rectSize,
                                cornerRadius = cr,
                                style = bevelStroke
                            )
                        }
                    }
                    .testTag("tableau_board_ambient_surface")
            )
        }

        // 1. Telegraph Warning Danger Zones (Underlay Canvas)
        if (activeTelegraph != null && activeTelegraph.isActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                when (activeTelegraph.attackType) {
                    MoleKingAttackType.LOCK_COLUMN -> {
                        // Vertical Warning Column Beacon Beam
                        val targetCol = activeTelegraph.targetColumn
                        if (targetCol >= 0) {
                            val peakFraction = when (targetCol) {
                                0 -> 0.22f
                                1 -> 0.50f
                                2 -> 0.78f
                                else -> 0.50f
                            }
                            val columnCenter = w * peakFraction
                            val beamWidth = w * 0.32f

                            // Pulsing crimson/amber hazard pillar
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color(0xDDFF1744).copy(alpha = beaconPulse),
                                        Color(0x77FF9100).copy(alpha = beaconPulse * 0.6f),
                                        Color(0x22FF1744).copy(alpha = 0.1f)
                                    )
                                ),
                                topLeft = Offset(columnCenter - beamWidth / 2f, 0f),
                                size = Size(beamWidth, h)
                            )

                            // Pillar hazard border lines
                            drawLine(
                                color = Color(0xFFFFD600).copy(alpha = beaconPulse),
                                start = Offset(columnCenter - beamWidth / 2f, 0f),
                                end = Offset(columnCenter - beamWidth / 2f, h),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawLine(
                                color = Color(0xFFFFD600).copy(alpha = beaconPulse),
                                start = Offset(columnCenter + beamWidth / 2f, 0f),
                                end = Offset(columnCenter + beamWidth / 2f, h),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                    MoleKingAttackType.SHUFFLE_NEARBY -> {
                        // Expanding seismic tremor rings centered around target cards
                        for (idx in activeTelegraph.targetCardIndices) {
                            val pos = TriPeaksEngine.CARD_POSITIONS.getOrNull(idx) ?: continue
                            val cx = pos.xPercent * w
                            val cy = pos.yPercent * h

                            drawCircle(
                                color = Color(0xFFFF3D00).copy(alpha = (1f - (shockwaveRing / 65f)).coerceIn(0f, 0.8f)),
                                radius = shockwaveRing.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                    else -> {}
                }
            }
        }

        // 2. Tableau Cards
        val obstacleByCardId = activeObstacles.associateBy { it.targetCardId }
        tableau.forEachIndexed { index, card ->
            val pos = TriPeaksEngine.CARD_POSITIONS.getOrNull(index) ?: return@forEachIndexed
            val isExposed = TriPeaksEngine.isCardExposed(index, tableau)
            val hasObstacle = obstacleByCardId.containsKey(card.id)
            val isValidMatch = isExposed && !hasObstacle && (isWildMalletActive || card.canMatchWith(wasteCard))
            val isHinted = card.id == hintedCardId && !hasObstacle

            // Subtle depth scaling from upper peaks (0.95) to front row (1.03) without extra per-card RenderNode layers
            val depthScale = if (is3DGraphicsEnabled) 0.94f + (pos.yPercent * 0.10f) else 1f
            val scaledCardWidth = calculatedCardWidth * depthScale
            val scaledCardHeight = calculatedCardHeight * depthScale

            // X and Y positions centered around scaled card width & height
            val xOffset = (totalWidth * pos.xPercent) - (scaledCardWidth / 2)
            val yOffset = (totalHeight * pos.yPercent) - (scaledCardHeight / 2)

            MoleCardView(
                card = card,
                isExposed = isExposed,
                isValidMatch = isValidMatch,
                showHints = showHints,
                isHinted = isHinted,
                isTutorialTarget = card.id == tutorialTargetCardId,
                sharedHintPulse = sharedHintPulse,
                deckTheme = deckTheme,
                moleSkin = moleSkin,
                cardWidth = scaledCardWidth,
                cardHeight = scaledCardHeight,
                is3DGraphicsEnabled = is3DGraphicsEnabled,
                ambientLighting = ambientLighting,
                onCardPressed = onCardPressed,
                onWhack = { cardId ->
                    val tapX = (pos.xPercent * totalWidth.value)
                    val tapY = (pos.yPercent * totalHeight.value)
                    onWhackCard(cardId, tapX, tapY)
                },
                modifier = Modifier.offset(x = xOffset, y = yOffset)
            )
        }

        // 2a. Special Obstacle Cards layered directly on top of targeted tableau cards
        activeObstacles.forEach { obstacle ->
            val cardIndex = tableau.indexOfFirst { it.id == obstacle.targetCardId }
            if (cardIndex == -1 || tableau[cardIndex].isRemoved) return@forEach
            val pos = TriPeaksEngine.CARD_POSITIONS.getOrNull(cardIndex) ?: return@forEach

            val depthScale = if (is3DGraphicsEnabled) 0.94f + (pos.yPercent * 0.10f) else 1f
            val scaledCardWidth = calculatedCardWidth * depthScale
            val scaledCardHeight = calculatedCardHeight * depthScale

            val xOffset = (totalWidth * pos.xPercent) - (scaledCardWidth / 2)
            val yOffset = (totalHeight * pos.yPercent) - (scaledCardHeight / 2)

            ObstacleCardOverlay(
                obstacle = obstacle,
                cardWidth = scaledCardWidth,
                cardHeight = scaledCardHeight,
                onTapObstacle = {
                    val tapX = (pos.xPercent * totalWidth.value)
                    val tapY = (pos.yPercent * totalHeight.value)
                    onWhackObstacle(obstacle.id, tapX, tapY)
                },
                modifier = Modifier.offset(x = xOffset, y = yOffset)
            )
        }

        // 2b. Directional Overhead Key-Light Glow & Nocturnal Dimming Pass across the 3D board
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_ambient_lighting_overlay")
        ) {
            val w = size.width
            val h = size.height
            val padX = 4.dp.toPx()
            val padY = 6.dp.toPx()
            val cr = CornerRadius(22.dp.toPx(), 22.dp.toPx())
            val boardRectSize = Size(
                (w - padX * 2f).coerceAtLeast(1f),
                (h - padY * 2f).coerceAtLeast(1f)
            )
            val boardTopLeft = Offset(padX, padY)
            val lightCenter = Offset(
                x = w * ambientLighting.lightOriginX,
                y = h * ambientLighting.lightOriginY
            )
            val bloomRadius = (maxOf(w, h) * 0.92f).coerceAtLeast(1f)

            // Nocturnal / Dusk atmospheric dimming vignette preserving center playability
            if (ambientLighting.boardDimAlpha > 0.01f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientLighting.dimOverlayColor.copy(alpha = ambientLighting.boardDimAlpha * 0.38f),
                            ambientLighting.dimOverlayColor.copy(alpha = ambientLighting.boardDimAlpha * 0.72f),
                            ambientLighting.dimOverlayColor.copy(alpha = ambientLighting.boardDimAlpha)
                        ),
                        center = Offset(w * 0.50f, h * 0.48f),
                        radius = (maxOf(w, h) * 0.78f).coerceAtLeast(1f)
                    ),
                    topLeft = boardTopLeft,
                    size = boardRectSize,
                    cornerRadius = cr
                )
            }

            // Directional weather ambient glow (intense warm bloom at Noon, cool lunar halo at Moonlight)
            val glowStrength = (ambientLighting.boardGlowAlpha * if (is3DGraphicsEnabled) 1f else 0.65f)
                .coerceIn(0f, 0.42f)
            if (glowStrength > 0.01f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientLighting.keyLightColor.copy(alpha = glowStrength),
                            ambientLighting.keyLightColor.copy(alpha = glowStrength * 0.42f),
                            Color.Transparent
                        ),
                        center = lightCenter,
                        radius = bloomRadius
                    ),
                    topLeft = boardTopLeft,
                    size = boardRectSize,
                    cornerRadius = cr
                )
            }

            // Subtle specular top-rim light sweep scaled by weather specularIntensity
            if (is3DGraphicsEnabled && ambientLighting.specularIntensity > 0.1f) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ambientLighting.keyLightColor.copy(alpha = 0.24f * ambientLighting.specularIntensity),
                            Color.Transparent,
                            Color.Transparent
                        ),
                        start = lightCenter,
                        end = Offset(w * (1f - ambientLighting.lightOriginX), h)
                    ),
                    topLeft = boardTopLeft,
                    size = boardRectSize,
                    cornerRadius = cr,
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
        }

        // 3. Floating Telegraph or Obstacle Alert Banner across bottom of board
        if (activeTelegraph != null && activeTelegraph.isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xEED50000), Color(0xEEFF6D00), Color(0xEED50000))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(1.5.dp, Color(0xFFFFD600), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("telegraph_alert_banner")
            ) {
                Text(
                    text = "${activeTelegraph.warningTitle} (${activeTelegraph.remainingSeconds}s)",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        } else if (activeObstacles.isNotEmpty()) {
            ObstacleAlertBanner(
                activeObstacles = activeObstacles,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )
        }
    }
}

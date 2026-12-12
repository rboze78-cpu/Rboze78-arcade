package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val initialXPercent: Float,
    val speedY: Float,
    val driftAmplitude: Float,
    val driftFrequency: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    val rotationSpeed: Float,
    val isRibbon: Boolean,
    val phaseOffset: Float
)

/**
 * Animated victory confetti shower overlay that continuously rains down colorful
 * ribbons, stars, and rectangular confetti across the victory dialog.
 */
@Composable
fun VictoryConfettiShower(
    modifier: Modifier = Modifier
) {
    val confettiPalette = remember {
        listOf(
            Color(0xFFFFD700), // Royal Gold
            Color(0xFF00E676), // Meadow Green
            Color(0xFFFF1744), // Ruby Red
            Color(0xFF00E5FF), // Cyan Spark
            Color(0xFFFFEA00), // Sun Yellow
            Color(0xFFD500F9), // Purple Neon
            Color(0xFFFF6D00), // Vibrant Orange
            Color(0xFFFFFFFF)  // Diamond White
        )
    }

    val confettiPieces = remember {
        val rand = Random(42)
        List(72) {
            ConfettiPiece(
                initialXPercent = rand.nextFloat(),
                speedY = 0.45f + rand.nextFloat() * 0.75f,
                driftAmplitude = 18f + rand.nextFloat() * 32f,
                driftFrequency = 1.5f + rand.nextFloat() * 2.5f,
                width = 7f + rand.nextFloat() * 8f,
                height = 12f + rand.nextFloat() * 14f,
                color = confettiPalette[rand.nextInt(confettiPalette.size)],
                rotationSpeed = (rand.nextFloat() - 0.5f) * 720f,
                isRibbon = rand.nextBoolean(),
                phaseOffset = rand.nextFloat() * 6.28f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "victory_confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_progress"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("victory_confetti_overlay")
    ) {
        val w = size.width
        val h = size.height

        for (piece in confettiPieces) {
            // Calculate continuous cascading position
            val rawY = ((progress * piece.speedY * 1.6f + piece.phaseOffset) % 1.0f) * (h + 80f) - 40f
            val drift = sin((progress * 6.28f * piece.driftFrequency) + piece.phaseOffset) * piece.driftAmplitude
            val x = (piece.initialXPercent * w + drift).coerceIn(0f, w)

            val currentRotation = (progress * piece.rotationSpeed + piece.phaseOffset * 60f) % 360f

            rotate(degrees = currentRotation, pivot = Offset(x, rawY)) {
                if (piece.isRibbon) {
                    // Curved / streamer ribbon
                    drawRoundRect(
                        color = piece.color,
                        topLeft = Offset(x - piece.width / 2, rawY - piece.height / 2),
                        size = Size(piece.width * 0.75f, piece.height * 1.3f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
                    )
                } else {
                    // Rectangular confetti paper
                    drawRect(
                        color = piece.color,
                        topLeft = Offset(x - piece.width / 2, rawY - piece.height / 2),
                        size = Size(piece.width, piece.height)
                    )
                }
            }
        }
    }
}

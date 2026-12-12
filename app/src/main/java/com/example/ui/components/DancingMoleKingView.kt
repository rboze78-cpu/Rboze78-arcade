package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.graphics3d.Graphics3D.draw3DEllipsoid
import com.example.ui.graphics3d.Graphics3D.draw3DSphere
import com.example.ui.graphics3d.Graphics3D.perspective3D
import com.example.ui.theme.GoldAccent
import kotlin.math.sin

/**
 * Animated dancing Mole King character performing a royal victory jig
 * with rhythmic hops, 3D crown wobbles, flapping velvet cape, and floating celebration notes.
 */
@Composable
fun DancingMoleKingView(
    modifier: Modifier = Modifier,
    onTapMoleKing: (() -> Unit)? = null,
    is3DGraphicsEnabled: Boolean = true
) {
    var tapSpinTarget by remember { mutableStateOf(0f) }
    val tapSpinRotation by animateFloatAsState(
        targetValue = tapSpinTarget,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "mole_king_spin"
    )

    val transition = rememberInfiniteTransition(label = "mole_king_jig")

    // Rhythmic hopping bounce (0 to -14dp)
    val hopProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hop_bounce"
    )

    // Crown tilt and wobble (-12deg to +12deg)
    val crownWobble by transition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_wobble"
    )

    // Floating notes drift
    val notesFloat by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "notes_float"
    )

    val verticalOffset = (-hopProgress * 14).dp
    val scaleX = 1f + (1f - hopProgress) * 0.10f
    val scaleY = 1f - (1f - hopProgress) * 0.08f

    Box(
        modifier = modifier
            .testTag("dancing_mole_king_character")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 54.dp)
            ) {
                tapSpinTarget += 360f
                onTapMoleKing?.invoke()
            },
        contentAlignment = Alignment.Center
    ) {
        // Floating celebratory music notes and sparkles
        CelebrationNotesOverlay(
            progress = notesFloat,
            is3DGraphicsEnabled = is3DGraphicsEnabled,
            modifier = Modifier.size(140.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .offset(y = verticalOffset)
                .scale(scaleX, scaleY)
                .then(
                    if (is3DGraphicsEnabled) {
                        Modifier.perspective3D(
                            rotationX = (hopProgress - 0.5f) * 14f,
                            rotationY = (crownWobble * 1.35f) + tapSpinRotation,
                            cameraDistanceFactor = 14f
                        )
                    } else {
                        Modifier.rotate(tapSpinRotation)
                    }
                )
        ) {
            // Tilting Royal Crown with 3D metallic sheen & rubies
            Box(
                modifier = Modifier
                    .then(
                        if (is3DGraphicsEnabled) {
                            Modifier.perspective3D(
                                rotationY = crownWobble * 0.8f,
                                rotationZ = crownWobble,
                                cameraDistanceFactor = 12f
                            )
                        } else {
                            Modifier.rotate(crownWobble)
                        }
                    )
                    .offset(y = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(46.dp, 28.dp)) {
                    val w = size.width
                    val h = size.height

                    val crownPath = Path().apply {
                        moveTo(w * 0.10f, h * 0.90f)
                        lineTo(w * 0.05f, h * 0.20f)
                        lineTo(w * 0.30f, h * 0.55f)
                        lineTo(w * 0.50f, h * 0.10f)
                        lineTo(w * 0.70f, h * 0.55f)
                        lineTo(w * 0.95f, h * 0.20f)
                        lineTo(w * 0.90f, h * 0.90f)
                        close()
                    }
                    if (is3DGraphicsEnabled) {
                        drawPath(
                            crownPath,
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFFFFF8E1), GoldAccent, Color(0xFFE65100))
                            )
                        )
                        drawPath(
                            crownPath,
                            color = Color(0xFFFFE082),
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                        // Extruded lower crown band
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFFFB300), Color(0xFFFFF59D), Color(0xFFE65100))
                            ),
                            topLeft = Offset(w * 0.09f, h * 0.76f),
                            size = Size(w * 0.82f, h * 0.16f),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                        // 3D Ruby & Sapphire Jewels
                        draw3DSphere(
                            center = Offset(w * 0.06f, h * 0.20f),
                            radius = 3.2.dp.toPx(),
                            highlightColor = Color(0xFFFF8A80),
                            baseColor = Color(0xFFFF1744),
                            shadowColor = Color(0xFF8E0000)
                        )
                        draw3DSphere(
                            center = Offset(w * 0.50f, h * 0.11f),
                            radius = 4.2.dp.toPx(),
                            highlightColor = Color(0xFFFF8A80),
                            baseColor = Color(0xFFFF1744),
                            shadowColor = Color(0xFF8E0000)
                        )
                        draw3DSphere(
                            center = Offset(w * 0.94f, h * 0.20f),
                            radius = 3.2.dp.toPx(),
                            highlightColor = Color(0xFFFF8A80),
                            baseColor = Color(0xFFFF1744),
                            shadowColor = Color(0xFF8E0000)
                        )
                        draw3DSphere(
                            center = Offset(w * 0.50f, h * 0.69f),
                            radius = 2.8.dp.toPx(),
                            highlightColor = Color(0xFFB2EBF2),
                            baseColor = Color(0xFF00E5FF),
                            shadowColor = Color(0xFF006064)
                        )
                    } else {
                        drawPath(crownPath, color = GoldAccent)
                        drawPath(crownPath, color = Color(0xFFFFB300), style = Stroke(width = 2.dp.toPx()))
                        drawCircle(color = Color(0xFFFF1744), radius = 3.dp.toPx(), center = Offset(w * 0.05f, h * 0.20f))
                        drawCircle(color = Color(0xFFFF1744), radius = 4.dp.toPx(), center = Offset(w * 0.50f, h * 0.10f))
                        drawCircle(color = Color(0xFFFF1744), radius = 3.dp.toPx(), center = Offset(w * 0.95f, h * 0.20f))
                        drawCircle(color = Color(0xFF00E5FF), radius = 2.5.dp.toPx(), center = Offset(w * 0.50f, h * 0.70f))
                    }
                }
            }

            // King Digsby Head & Body with Royal Velvet Mantle
            Canvas(modifier = Modifier.size(86.dp, 78.dp)) {
                val w = size.width
                val h = size.height

                // Royal Velvet Cape behind body
                val capePath = Path().apply {
                    moveTo(w * 0.20f, h * 0.35f)
                    lineTo(w * 0.05f, h * 0.95f)
                    lineTo(w * 0.95f, h * 0.95f)
                    lineTo(w * 0.80f, h * 0.35f)
                    close()
                }
                if (is3DGraphicsEnabled) {
                    drawPath(
                        capePath,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF4A148C), Color(0xFF8E24AA), Color(0xFF311B92))
                        )
                    )
                    drawPath(
                        capePath,
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFE082), GoldAccent)),
                        style = Stroke(width = 2.2.dp.toPx())
                    )

                    // 3D Fur Head / Body
                    draw3DEllipsoid(
                        topLeft = Offset(w * 0.18f, h * 0.12f),
                        size = Size(w * 0.64f, h * 0.72f),
                        highlightColor = Color(0xFF8D6E63),
                        baseColor = Color(0xFF6D4C41),
                        shadowColor = Color(0xFF3E2723),
                        specularAlpha = 0.22f
                    )

                    // 3D Volumetric Snout
                    draw3DEllipsoid(
                        topLeft = Offset(w * 0.30f, h * 0.42f),
                        size = Size(w * 0.40f, h * 0.38f),
                        highlightColor = Color(0xFFFFE0B2),
                        baseColor = Color(0xFFFFCCBC),
                        shadowColor = Color(0xFFD7A08E),
                        drawDropShadow = false,
                        specularAlpha = 0.32f
                    )

                    // Glossy 3D Big Red Nose
                    draw3DSphere(
                        center = Offset(w * 0.50f, h * 0.52f),
                        radius = w * 0.095f,
                        highlightColor = Color(0xFFFF8A65),
                        baseColor = Color(0xFFD84315),
                        shadowColor = Color(0xFF870000),
                        specularAlpha = 0.65f
                    )

                    // 3D Cheerful Eyes
                    draw3DSphere(
                        center = Offset(w * 0.36f, h * 0.32f),
                        radius = w * 0.056f,
                        highlightColor = Color(0xFF616161),
                        baseColor = Color(0xFF212121),
                        shadowColor = Color.Black,
                        specularAlpha = 0.78f
                    )
                    draw3DSphere(
                        center = Offset(w * 0.64f, h * 0.32f),
                        radius = w * 0.056f,
                        highlightColor = Color(0xFF616161),
                        baseColor = Color(0xFF212121),
                        shadowColor = Color.Black,
                        specularAlpha = 0.78f
                    )
                } else {
                    drawPath(capePath, color = Color(0xFF6A1B9A)) // Royal Purple
                    drawPath(capePath, color = GoldAccent, style = Stroke(width = 2.dp.toPx()))

                    drawOval(
                        color = Color(0xFF6D4C41),
                        topLeft = Offset(w * 0.18f, h * 0.12f),
                        size = Size(w * 0.64f, h * 0.72f)
                    )
                    drawOval(
                        color = Color(0xFFFFCCBC),
                        topLeft = Offset(w * 0.30f, h * 0.42f),
                        size = Size(w * 0.40f, h * 0.38f)
                    )
                    drawCircle(
                        color = Color(0xFFD84315),
                        radius = w * 0.09f,
                        center = Offset(w * 0.50f, h * 0.52f)
                    )
                    drawCircle(color = Color(0xFF212121), radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.32f))
                    drawCircle(color = Color(0xFF212121), radius = w * 0.055f, center = Offset(w * 0.64f, h * 0.32f))
                    drawCircle(color = Color.White, radius = w * 0.02f, center = Offset(w * 0.35f, h * 0.30f))
                    drawCircle(color = Color.White, radius = w * 0.02f, center = Offset(w * 0.63f, h * 0.30f))
                }

                // Rosy Blushing Cheeks
                drawCircle(color = Color(0xFFFF8A80).copy(alpha = 0.6f), radius = w * 0.07f, center = Offset(w * 0.24f, h * 0.52f))
                drawCircle(color = Color(0xFFFF8A80).copy(alpha = 0.6f), radius = w * 0.07f, center = Offset(w * 0.76f, h * 0.52f))

                // Huge Victory Smile Arc
                val smilePath = Path().apply {
                    moveTo(w * 0.38f, h * 0.64f)
                    quadraticTo(w * 0.50f, h * 0.78f, w * 0.62f, h * 0.64f)
                }
                drawPath(smilePath, color = Color(0xFF212121), style = Stroke(width = 2.5.dp.toPx()))

                // Golden Ermine Fur Collar / Mantle clasp
                drawRoundRect(
                    brush = if (is3DGraphicsEnabled) {
                        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFF9C4), Color(0xFFE6EE9C)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFFFF9C4), Color(0xFFFFF9C4)))
                    },
                    topLeft = Offset(w * 0.28f, h * 0.74f),
                    size = Size(w * 0.44f, h * 0.16f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (is3DGraphicsEnabled) {
                    draw3DSphere(
                        center = Offset(w * 0.50f, h * 0.82f),
                        radius = 3.4.dp.toPx(),
                        highlightColor = Color(0xFFFFF9C4),
                        baseColor = GoldAccent,
                        shadowColor = Color(0xFFE65100)
                    )
                } else {
                    drawCircle(color = GoldAccent, radius = 3.dp.toPx(), center = Offset(w * 0.50f, h * 0.82f))
                }
            }
        }
    }
}

@Composable
private fun CelebrationNotesOverlay(
    progress: Float,
    is3DGraphicsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val note1Y = (h * 0.70f) - (progress * h * 0.60f)
        val note1X = (w * 0.15f) + sin(progress * 6.28f) * 12.dp.toPx()

        val note2Y = (h * 0.80f) - (((progress + 0.5f) % 1.0f) * h * 0.65f)
        val note2X = (w * 0.85f) - sin(progress * 6.28f) * 14.dp.toPx()

        val alpha1 = (1f - progress).coerceIn(0.2f, 1f)
        val alpha2 = (1f - ((progress + 0.5f) % 1f)).coerceIn(0.2f, 1f)

        if (is3DGraphicsEnabled) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldAccent.copy(alpha = alpha1 * 0.55f), Color.Transparent),
                    center = Offset(note1X, note1Y),
                    radius = 10.dp.toPx()
                ),
                radius = 10.dp.toPx(),
                center = Offset(note1X, note1Y)
            )
            draw3DSphere(
                center = Offset(note1X, note1Y),
                radius = 4.dp.toPx(),
                highlightColor = Color(0xFFFFF9C4),
                baseColor = GoldAccent.copy(alpha = alpha1),
                shadowColor = Color(0xFFE65100).copy(alpha = alpha1)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = alpha2 * 0.55f), Color.Transparent),
                    center = Offset(note2X, note2Y),
                    radius = 11.dp.toPx()
                ),
                radius = 11.dp.toPx(),
                center = Offset(note2X, note2Y)
            )
            draw3DSphere(
                center = Offset(note2X, note2Y),
                radius = 4.5.dp.toPx(),
                highlightColor = Color(0xFFE0F7FA),
                baseColor = Color(0xFF00E5FF).copy(alpha = alpha2),
                shadowColor = Color(0xFF006064).copy(alpha = alpha2)
            )
        } else {
            drawCircle(
                color = GoldAccent.copy(alpha = alpha1),
                radius = 3.5.dp.toPx(),
                center = Offset(note1X, note1Y)
            )
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = alpha2),
                radius = 4.dp.toPx(),
                center = Offset(note2X, note2Y)
            )
        }
    }
}

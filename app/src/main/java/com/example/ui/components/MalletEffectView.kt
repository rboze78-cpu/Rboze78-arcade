package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WhackEffect
import com.example.ui.graphics3d.Graphics3D.draw3DSphere
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JokerMagenta
import com.example.ui.theme.MalletHead
import com.example.ui.theme.MalletWood
import kotlin.math.roundToInt

@Composable
fun MalletEffectView(
    malletPos: Pair<Float, Float>?,
    activeEffect: WhackEffect?,
    isScreenShaking: Boolean,
    is3DGraphicsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // 1. 3D Animated Mallet Swing (Foreshortened Z-strike into the board)
        if (malletPos != null) {
            val rotation = remember { Animatable(-52f) }
            val pitchX = remember { Animatable(-38f) }
            val scale = remember { Animatable(1.25f) }

            LaunchedEffect(malletPos) {
                rotation.snapTo(-52f)
                pitchX.snapTo(-38f)
                scale.snapTo(1.25f)
                rotation.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh)
                )
            }
            LaunchedEffect(malletPos) {
                pitchX.animateTo(
                    targetValue = 18f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh)
                )
            }
            LaunchedEffect(malletPos) {
                scale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                )
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = malletPos.first.roundToInt() - 30,
                            y = malletPos.second.roundToInt() - 60
                        )
                    }
                    .size(94.dp, 94.dp)
                    .graphicsLayer {
                        rotationZ = rotation.value
                        if (is3DGraphicsEnabled) {
                            rotationX = pitchX.value
                            cameraDistance = 12f * density
                        }
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            ) {
                MalletGraphic()
            }
        }

        // 2. Comic Action Impact & Score Burst
        if (activeEffect != null) {
            val floatUp = remember { Animatable(0f) }
            val scale = remember { Animatable(0.7f) }
            val alpha = remember { Animatable(1f) }

            LaunchedEffect(activeEffect.id) {
                scale.animateTo(
                    targetValue = 1.05f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                )
            }
            LaunchedEffect(activeEffect.id) {
                floatUp.animateTo(-55f, animationSpec = tween(900, easing = FastOutSlowInEasing))
            }
            LaunchedEffect(activeEffect.id) {
                kotlinx.coroutines.delay(650)
                alpha.animateTo(0f, animationSpec = tween(350))
            }

            val hasMultiplier = activeEffect.streakMultiplier >= 2

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (activeEffect.xOffset - 65).roundToInt(),
                            y = (activeEffect.yOffset + floatUp.value).roundToInt()
                        )
                    }
                    .scale(scale.value)
                    .background(
                        color = when {
                            activeEffect.isBomb -> BombOrange.copy(alpha = alpha.value * 0.95f)
                            activeEffect.isJoker -> JokerMagenta.copy(alpha = alpha.value * 0.95f)
                            activeEffect.isGolden -> GoldAccent.copy(alpha = alpha.value * 0.95f)
                            hasMultiplier -> BombOrange.copy(alpha = alpha.value * 0.95f)
                            else -> BurrowDirtDark.copy(alpha = alpha.value * 0.90f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .then(
                        if (hasMultiplier) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = GoldAccent.copy(alpha = alpha.value),
                                shape = RoundedCornerShape(14.dp)
                            )
                        } else Modifier
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasMultiplier) {
                        Text(
                            text = "${activeEffect.streakMultiplier}x",
                            color = GoldAccent.copy(alpha = alpha.value),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = activeEffect.text,
                        color = Color.White.copy(alpha = alpha.value),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun MalletGraphic() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 0. Soft impact shadow ellipse on the board below the head
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55000000), Color.Transparent),
                center = Offset(w * 0.44f, h * 0.48f),
                radius = w * 0.34f
            ),
            topLeft = Offset(w * 0.14f, h * 0.36f),
            size = Size(w * 0.60f, h * 0.24f)
        )

        // 1. 3D Shaded Wooden Handle (cylindrical light-to-shadow gradient)
        val handlePath = Path().apply {
            moveTo(w * 0.65f, h * 0.20f)
            lineTo(w * 0.95f, h * 0.85f)
            lineTo(w * 0.85f, h * 0.90f)
            lineTo(w * 0.55f, h * 0.25f)
            close()
        }
        drawPath(
            handlePath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFD7CCC8), MalletWood, Color(0xFF3E2723)),
                start = Offset(w * 0.55f, h * 0.20f),
                end = Offset(w * 0.95f, h * 0.90f)
            )
        )

        // Grip wraps on handle
        drawLine(
            color = Color(0xFFFFE082),
            start = Offset(w * 0.75f, h * 0.55f),
            end = Offset(w * 0.82f, h * 0.70f),
            strokeWidth = 3.5f
        )
        drawLine(
            color = Color(0xFFFFE082),
            start = Offset(w * 0.80f, h * 0.65f),
            end = Offset(w * 0.87f, h * 0.80f),
            strokeWidth = 3.5f
        )

        // 2. 3D Cylindrical Wooden Mallet Head (vertical barrel shading + top highlight)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD7CCC8), MalletHead, Color(0xFF4E342E), Color(0xFF26140B)),
                startY = h * 0.10f,
                endY = h * 0.42f
            ),
            topLeft = Offset(w * 0.20f, h * 0.10f),
            size = Size(w * 0.50f, h * 0.32f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
        )

        // 3D End Cap Face on left edge of cylinder for depth foreshortening
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFEFEBE9), Color(0xFFA1887F), Color(0xFF3E2723)),
                center = Offset(w * 0.22f, h * 0.23f),
                radius = w * 0.14f
            ),
            topLeft = Offset(w * 0.17f, h * 0.10f),
            size = Size(w * 0.11f, h * 0.32f)
        )

        // Specular wooden highlight streak along top cylinder ridge
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(w * 0.28f, h * 0.15f),
            end = Offset(w * 0.65f, h * 0.15f),
            strokeWidth = 3f
        )

        // 3. 3D Metallic Brass Bands around hammer cylinder
        val brassBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF8E1), GoldAccent, Color(0xFFE65100)),
            startY = h * 0.10f,
            endY = h * 0.42f
        )
        drawRect(
            brush = brassBrush,
            topLeft = Offset(w * 0.27f, h * 0.10f),
            size = Size(w * 0.075f, h * 0.32f)
        )
        drawRect(
            brush = brassBrush,
            topLeft = Offset(w * 0.58f, h * 0.10f),
            size = Size(w * 0.075f, h * 0.32f)
        )

        // 4. 3D Impact Star Spheres
        draw3DSphere(Offset(w * 0.11f, h * 0.15f), 4.8f, Color(0xFFFFF8E1), GoldAccent, Color(0xFFE65100))
        draw3DSphere(Offset(w * 0.15f, h * 0.36f), 3.8f, Color.White, Color(0xFFFFECB3), GoldAccent)
    }
}

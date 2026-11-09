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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WhackEffect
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
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // 1. Animated Mallet Swing
        if (malletPos != null) {
            val rotation = remember { Animatable(-50f) }
            val scale = remember { Animatable(1.2f) }

            LaunchedEffect(malletPos) {
                rotation.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh)
                )
                scale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(150, easing = FastOutSlowInEasing)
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
                    .size(90.dp, 90.dp)
                    .rotate(rotation.value)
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

        // Handle (wood barrel stick)
        val handlePath = Path().apply {
            moveTo(w * 0.65f, h * 0.20f)
            lineTo(w * 0.95f, h * 0.85f)
            lineTo(w * 0.85f, h * 0.90f)
            lineTo(w * 0.55f, h * 0.25f)
            close()
        }
        drawPath(handlePath, color = MalletWood)

        // Grip wraps on handle
        drawLine(
            color = Color(0xFFFFCC80),
            start = Offset(w * 0.75f, h * 0.55f),
            end = Offset(w * 0.82f, h * 0.70f),
            strokeWidth = 3f
        )
        drawLine(
            color = Color(0xFFFFCC80),
            start = Offset(w * 0.80f, h * 0.65f),
            end = Offset(w * 0.87f, h * 0.80f),
            strokeWidth = 3f
        )

        // Hammer Head (Chunky wooden mallet head)
        drawRoundRect(
            color = MalletHead,
            topLeft = Offset(w * 0.20f, h * 0.10f),
            size = Size(w * 0.50f, h * 0.32f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
        )

        // Metal / Brass bands on hammer head
        drawRect(
            color = GoldAccent,
            topLeft = Offset(w * 0.24f, h * 0.10f),
            size = Size(w * 0.08f, h * 0.32f)
        )
        drawRect(
            color = GoldAccent,
            topLeft = Offset(w * 0.58f, h * 0.10f),
            size = Size(w * 0.08f, h * 0.32f)
        )

        // Impact stars around mallet face
        drawCircle(color = GoldAccent, radius = 4f, center = Offset(w * 0.12f, h * 0.15f))
        drawCircle(color = Color.White, radius = 3f, center = Offset(w * 0.16f, h * 0.35f))
    }
}

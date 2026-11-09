package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import com.example.model.ParticleBurst
import com.example.model.ParticleType
import com.example.model.SparkParticle

private class ActiveParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    val color: Color,
    var alpha: Float,
    var life: Float,
    val decay: Float,
    val gravity: Float,
    val isStar: Boolean,
    var rotation: Float,
    val vRot: Float
)

private class ActiveShockwave(
    val originX: Float,
    val originY: Float,
    var radius: Float = 6f,
    var maxRadius: Float = 75f,
    var alpha: Float = 0.9f,
    val color: Color = Color(0xFFFF5722)
)

@Composable
fun ParticleEffectView(
    bursts: List<ParticleBurst>,
    modifier: Modifier = Modifier
) {
    val activeParticles = remember { mutableStateListOf<ActiveParticle>() }
    val activeShockwaves = remember { mutableStateListOf<ActiveShockwave>() }
    val processedBurstIds = remember { mutableSetOf<Long>() }

    // Ingest newly added bursts
    LaunchedEffect(bursts) {
        for (burst in bursts) {
            if (processedBurstIds.add(burst.id)) {
                // If it's a bomb explosion, add an expanding shockwave ring
                if (burst.type == ParticleType.BOMB_EXPLOSION) {
                    activeShockwaves.add(
                        ActiveShockwave(
                            originX = burst.originX,
                            originY = burst.originY,
                            radius = 8f,
                            maxRadius = 85f,
                            alpha = 0.95f,
                            color = Color(0xFFFF6E40)
                        )
                    )
                }

                // Add all spark particles
                for (p in burst.particles) {
                    activeParticles.add(
                        ActiveParticle(
                            x = p.x,
                            y = p.y,
                            vx = p.vx,
                            vy = p.vy,
                            size = p.size,
                            color = Color(p.colorHex),
                            alpha = p.alpha,
                            life = p.life,
                            decay = p.decay,
                            gravity = p.gravity,
                            isStar = p.isStar,
                            rotation = p.rotation,
                            vRot = p.vRot
                        )
                    )
                }
            }
        }
    }

    // High performance frame ticker for 60fps physics simulation
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { _ ->
                // 1. Advance Shockwaves
                var swIndex = activeShockwaves.lastIndex
                while (swIndex >= 0) {
                    val sw = activeShockwaves[swIndex]
                    sw.radius += 5.5f
                    sw.alpha = (1.0f - (sw.radius / sw.maxRadius)).coerceIn(0f, 1f)
                    if (sw.radius >= sw.maxRadius || sw.alpha <= 0.02f) {
                        activeShockwaves.removeAt(swIndex)
                    }
                    swIndex--
                }

                // 2. Advance Particles
                var pIndex = activeParticles.lastIndex
                while (pIndex >= 0) {
                    val p = activeParticles[pIndex]
                    p.x += p.vx
                    p.y += p.vy
                    p.vy += p.gravity
                    p.vx *= 0.98f // air drag
                    p.life -= p.decay
                    p.alpha = p.life.coerceIn(0f, 1f)
                    p.size = (p.size * 0.985f).coerceAtLeast(0.5f)
                    p.rotation += p.vRot

                    if (p.life <= 0f || p.alpha <= 0.02f) {
                        activeParticles.removeAt(pIndex)
                    }
                    pIndex--
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("particle_canvas")
    ) {
        // 1. Draw Shockwave Rings (for bomb blasts)
        for (sw in activeShockwaves) {
            if (sw.alpha > 0.01f) {
                drawCircle(
                    color = sw.color.copy(alpha = sw.alpha),
                    radius = sw.radius,
                    center = Offset(sw.originX, sw.originY),
                    style = Stroke(width = 3.5f * sw.alpha)
                )
                // White hot core halo
                drawCircle(
                    color = Color.White.copy(alpha = sw.alpha * 0.5f),
                    radius = sw.radius * 0.7f,
                    center = Offset(sw.originX, sw.originY),
                    style = Stroke(width = 2f * sw.alpha)
                )
            }
        }

        // 2. Draw Sparks & Confetti Particles
        val starPath = Path()
        for (p in activeParticles) {
            if (p.alpha <= 0.01f) continue

            val particleColor = p.color.copy(alpha = p.alpha)

            if (p.isStar) {
                // Diamond/Star shaped spark
                val s = p.size * 1.3f
                starPath.reset()
                starPath.moveTo(p.x, p.y - s)
                starPath.lineTo(p.x + s * 0.45f, p.y - s * 0.45f)
                starPath.lineTo(p.x + s, p.y)
                starPath.lineTo(p.x + s * 0.45f, p.y + s * 0.45f)
                starPath.lineTo(p.x, p.y + s)
                starPath.lineTo(p.x - s * 0.45f, p.y + s * 0.45f)
                starPath.lineTo(p.x - s, p.y)
                starPath.lineTo(p.x - s * 0.45f, p.y - s * 0.45f)
                starPath.close()

                drawPath(path = starPath, color = particleColor)
            } else {
                // Circular glowing spark ember
                drawCircle(
                    color = particleColor,
                    radius = p.size,
                    center = Offset(p.x, p.y)
                )
                // White-hot spark core for high energy
                if (p.size > 2.5f && p.alpha > 0.4f) {
                    drawCircle(
                        color = Color.White.copy(alpha = p.alpha * 0.8f),
                        radius = p.size * 0.45f,
                        center = Offset(p.x, p.y)
                    )
                }
            }
        }
    }
}

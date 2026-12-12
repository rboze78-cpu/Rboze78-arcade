package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import com.example.model.ParticleBurst
import com.example.model.ParticleType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    val vRot: Float,
    val isRibbon: Boolean = false
)

private class ActiveShockwave(
    val originX: Float,
    val originY: Float,
    var radius: Float = 6f,
    val maxRadius: Float = 75f,
    var alpha: Float = 0.9f,
    val color: Color = Color(0xFFFF5722),
    val expansionSpeed: Float = 5.5f,
    val strokeBase: Float = 3.5f
)

private class ActiveStarburstRays(
    val originX: Float,
    val originY: Float,
    var radius: Float = 14f,
    val maxRadius: Float = 220f,
    var alpha: Float = 0.95f,
    val color: Color = Color(0xFFFFD700),
    val rayCount: Int = 10,
    var rotationDeg: Float = 0f
)

@Composable
fun ParticleEffectView(
    bursts: List<ParticleBurst>,
    modifier: Modifier = Modifier,
    canvasTag: String = "particle_canvas"
) {
    val activeParticles = remember { mutableStateListOf<ActiveParticle>() }
    val activeShockwaves = remember { mutableStateListOf<ActiveShockwave>() }
    val activeRays = remember { mutableStateListOf<ActiveStarburstRays>() }
    val processedBurstIds = remember { mutableSetOf<Long>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Ingest newly added bursts
    LaunchedEffect(bursts, canvasSize) {
        for (burst in bursts) {
            if (processedBurstIds.add(burst.id)) {
                val resolvedOriginX = if (burst.useCanvasAnchor && canvasSize.width > 0) {
                    canvasSize.width * burst.anchorXFraction
                } else {
                    burst.originX
                }
                val resolvedOriginY = if (burst.useCanvasAnchor && canvasSize.height > 0) {
                    canvasSize.height * burst.anchorYFraction
                } else {
                    burst.originY
                }
                val offsetX = resolvedOriginX - burst.originX
                val offsetY = resolvedOriginY - burst.originY

                when (burst.type) {
                    ParticleType.BOMB_EXPLOSION -> {
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 8f,
                                maxRadius = 85f,
                                alpha = 0.95f,
                                color = Color(0xFFFF6E40)
                            )
                        )
                    }
                    ParticleType.COMBO_EMBER -> {
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 6f,
                                maxRadius = 65f,
                                alpha = 0.90f,
                                color = Color(0xFFFFD700)
                            )
                        )
                    }
                    ParticleType.COMBO_MILESTONE_5 -> {
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 10f,
                                maxRadius = 155f,
                                alpha = 0.94f,
                                color = Color(0xFFD500F9),
                                expansionSpeed = 6.0f,
                                strokeBase = 4.2f
                            )
                        )
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 6f,
                                maxRadius = 115f,
                                alpha = 0.90f,
                                color = Color(0xFFFFD700),
                                expansionSpeed = 4.8f,
                                strokeBase = 3.0f
                            )
                        )
                        activeRays.add(
                            ActiveStarburstRays(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 12f,
                                maxRadius = 145f,
                                alpha = 0.88f,
                                color = Color(0xFFFF4081),
                                rayCount = 8
                            )
                        )
                    }
                    ParticleType.COMBO_MILESTONE_10 -> {
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 14f,
                                maxRadius = 210f,
                                alpha = 0.98f,
                                color = Color(0xFFFF1744),
                                expansionSpeed = 7.2f,
                                strokeBase = 5.2f
                            )
                        )
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 8f,
                                maxRadius = 165f,
                                alpha = 0.92f,
                                color = Color(0xFFFFD700),
                                expansionSpeed = 5.8f,
                                strokeBase = 4.0f
                            )
                        )
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 4f,
                                maxRadius = 120f,
                                alpha = 0.90f,
                                color = Color(0xFF00E5FF),
                                expansionSpeed = 4.5f,
                                strokeBase = 3.0f
                            )
                        )
                        activeRays.add(
                            ActiveStarburstRays(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 16f,
                                maxRadius = 225f,
                                alpha = 0.95f,
                                color = Color(0xFFFFD700),
                                rayCount = 12
                            )
                        )
                    }
                    ParticleType.LEVEL_UP -> {
                        // Dual concentric shockwaves + rotating golden sunbeam rays
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 14f,
                                maxRadius = 215f,
                                alpha = 0.96f,
                                color = Color(0xFFFFD700),
                                expansionSpeed = 7.0f,
                                strokeBase = 5.0f
                            )
                        )
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 6f,
                                maxRadius = 155f,
                                alpha = 0.90f,
                                color = Color(0xFF00E5FF),
                                expansionSpeed = 5.4f,
                                strokeBase = 3.5f
                            )
                        )
                        activeRays.add(
                            ActiveStarburstRays(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 16f,
                                maxRadius = 230f,
                                alpha = 0.92f,
                                color = Color(0xFFFFD700),
                                rayCount = 12
                            )
                        )
                    }
                    ParticleType.ACHIEVEMENT_UNLOCKED -> {
                        // Trophy crest shockwaves + violet/gold rays
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 10f,
                                maxRadius = 175f,
                                alpha = 0.94f,
                                color = Color(0xFFFFD700),
                                expansionSpeed = 6.2f,
                                strokeBase = 4.2f
                            )
                        )
                        activeShockwaves.add(
                            ActiveShockwave(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 4f,
                                maxRadius = 125f,
                                alpha = 0.88f,
                                color = Color(0xFFE040FB),
                                expansionSpeed = 4.8f,
                                strokeBase = 3.0f
                            )
                        )
                        activeRays.add(
                            ActiveStarburstRays(
                                originX = resolvedOriginX,
                                originY = resolvedOriginY,
                                radius = 12f,
                                maxRadius = 170f,
                                alpha = 0.88f,
                                color = Color(0xFFE040FB),
                                rayCount = 8
                            )
                        )
                    }
                    else -> Unit
                }

                // Add all spark particles
                for (p in burst.particles) {
                    activeParticles.add(
                        ActiveParticle(
                            x = p.x + offsetX,
                            y = p.y + offsetY,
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
                            vRot = p.vRot,
                            isRibbon = p.isRibbon
                        )
                    )
                }
            }
        }
    }

    // High performance frame ticker for 60fps physics simulation (stops automatically when idle)
    val hasActiveEffects = activeParticles.isNotEmpty() || activeShockwaves.isNotEmpty() || activeRays.isNotEmpty()
    LaunchedEffect(hasActiveEffects) {
        while (activeParticles.isNotEmpty() || activeShockwaves.isNotEmpty() || activeRays.isNotEmpty()) {
            withFrameNanos { _ ->
                // 1. Advance Shockwaves
                var swIndex = activeShockwaves.lastIndex
                while (swIndex >= 0) {
                    val sw = activeShockwaves[swIndex]
                    sw.radius += sw.expansionSpeed
                    sw.alpha = (1.0f - (sw.radius / sw.maxRadius)).coerceIn(0f, 1f)
                    if (sw.radius >= sw.maxRadius || sw.alpha <= 0.02f) {
                        activeShockwaves.removeAt(swIndex)
                    }
                    swIndex--
                }

                // 2. Advance Starburst Celebration Rays
                var rayIndex = activeRays.lastIndex
                while (rayIndex >= 0) {
                    val rays = activeRays[rayIndex]
                    rays.radius += 6.8f
                    rays.rotationDeg += 1.8f
                    rays.alpha = (1.0f - (rays.radius / rays.maxRadius)).coerceIn(0f, 1f)
                    if (rays.radius >= rays.maxRadius || rays.alpha <= 0.02f) {
                        activeRays.removeAt(rayIndex)
                    }
                    rayIndex--
                }

                // 3. Advance Particles
                var pIndex = activeParticles.lastIndex
                while (pIndex >= 0) {
                    val p = activeParticles[pIndex]
                    p.x += p.vx
                    p.y += p.vy
                    p.vy += p.gravity
                    p.vx *= if (p.isRibbon) 0.965f else 0.98f
                    p.life -= p.decay
                    p.alpha = p.life.coerceIn(0f, 1f)
                    p.size = (p.size * if (p.isRibbon) 0.992f else 0.985f).coerceAtLeast(0.5f)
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
            .onSizeChanged { canvasSize = it }
            .testTag(canvasTag)
    ) {
        // 0. Draw Celebration Starburst Rays (for Level-Up & Achievement Unlocks)
        for (rays in activeRays) {
            if (rays.alpha <= 0.01f) continue
            val stepRad = (2.0 * PI) / rays.rayCount
            val innerR = rays.radius * 0.25f
            val outerR = rays.radius
            for (i in 0 until rays.rayCount) {
                val angle = (i * stepRad) + Math.toRadians(rays.rotationDeg.toDouble())
                val startX = rays.originX + (cos(angle) * innerR).toFloat()
                val startY = rays.originY + (sin(angle) * innerR).toFloat()
                val endX = rays.originX + (cos(angle) * outerR).toFloat()
                val endY = rays.originY + (sin(angle) * outerR).toFloat()
                drawLine(
                    color = rays.color.copy(alpha = rays.alpha * 0.72f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 3.2f * rays.alpha,
                    cap = StrokeCap.Round
                )
            }
        }

        // 1. Draw Shockwave Rings
        for (sw in activeShockwaves) {
            if (sw.alpha > 0.01f) {
                drawCircle(
                    color = sw.color.copy(alpha = sw.alpha),
                    radius = sw.radius,
                    center = Offset(sw.originX, sw.originY),
                    style = Stroke(width = sw.strokeBase * sw.alpha)
                )
                drawCircle(
                    color = Color.White.copy(alpha = sw.alpha * 0.5f),
                    radius = sw.radius * 0.7f,
                    center = Offset(sw.originX, sw.originY),
                    style = Stroke(width = 2f * sw.alpha)
                )
            }
        }

        // 2. Draw Sparks, Stars & Confetti Ribbons
        val starPath = Path()
        for (p in activeParticles) {
            if (p.alpha <= 0.01f) continue

            val particleColor = p.color.copy(alpha = p.alpha)

            when {
                p.isRibbon -> {
                    val width = p.size * 1.9f
                    val height = p.size * 0.78f
                    rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                        drawRect(
                            color = particleColor,
                            topLeft = Offset(p.x - width / 2f, p.y - height / 2f),
                            size = Size(width, height)
                        )
                    }
                }
                p.isStar -> {
                    val s = p.size * 1.35f
                    starPath.reset()
                    starPath.moveTo(p.x, p.y - s)
                    starPath.lineTo(p.x + s * 0.42f, p.y - s * 0.42f)
                    starPath.lineTo(p.x + s, p.y)
                    starPath.lineTo(p.x + s * 0.42f, p.y + s * 0.42f)
                    starPath.lineTo(p.x, p.y + s)
                    starPath.lineTo(p.x - s * 0.42f, p.y + s * 0.42f)
                    starPath.lineTo(p.x - s, p.y)
                    starPath.lineTo(p.x - s * 0.42f, p.y - s * 0.42f)
                    starPath.close()

                    drawPath(path = starPath, color = particleColor)
                    if (p.alpha > 0.45f) {
                        drawCircle(
                            color = Color.White.copy(alpha = p.alpha * 0.65f),
                            radius = s * 0.22f,
                            center = Offset(p.x, p.y)
                        )
                    }
                }
                else -> {
                    drawCircle(
                        color = particleColor,
                        radius = p.size,
                        center = Offset(p.x, p.y)
                    )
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
}

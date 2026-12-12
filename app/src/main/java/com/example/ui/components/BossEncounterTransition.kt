package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BossStage
import com.example.model.TimeOfDayTheme
import com.example.ui.graphics3d.Graphics3D.draw3DSphere
import com.example.ui.graphics3d.Graphics3D.rememberSampledImageBitmap
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class WeatherSeed(
    val xFrac: Float,
    val yFrac: Float,
    val scale: Float,
    val phaseOffset: Float
)

private val BOSS_SPORE_SEEDS = listOf(
    WeatherSeed(0.18f, 0.45f, 3.5f, 0.1f),
    WeatherSeed(0.35f, 0.70f, 4.0f, 0.4f),
    WeatherSeed(0.65f, 0.55f, 3.0f, 0.7f),
    WeatherSeed(0.82f, 0.80f, 4.5f, 0.2f),
    WeatherSeed(0.48f, 0.35f, 2.5f, 0.6f),
    WeatherSeed(0.25f, 0.90f, 3.8f, 0.8f),
    WeatherSeed(0.75f, 0.30f, 3.2f, 0.3f)
)

private val STAR_SEEDS = listOf(
    WeatherSeed(0.08f, 0.10f, 1.5f, 0.1f),
    WeatherSeed(0.17f, 0.19f, 2.1f, 0.6f),
    WeatherSeed(0.24f, 0.08f, 1.3f, 0.3f),
    WeatherSeed(0.33f, 0.24f, 1.8f, 0.9f),
    WeatherSeed(0.41f, 0.12f, 2.2f, 0.5f),
    WeatherSeed(0.50f, 0.17f, 1.4f, 0.2f),
    WeatherSeed(0.58f, 0.09f, 2.0f, 0.8f),
    WeatherSeed(0.66f, 0.23f, 1.6f, 0.4f),
    WeatherSeed(0.74f, 0.14f, 1.9f, 0.7f),
    WeatherSeed(0.85f, 0.08f, 1.5f, 0.2f),
    WeatherSeed(0.91f, 0.21f, 2.3f, 0.5f),
    WeatherSeed(0.12f, 0.31f, 1.3f, 0.7f),
    WeatherSeed(0.46f, 0.29f, 1.5f, 0.1f),
    WeatherSeed(0.79f, 0.33f, 1.4f, 0.9f)
)

private val RAIN_SEEDS = List(26) { idx ->
    val fx = ((idx * 37) % 100) / 100f
    val fy = ((idx * 53) % 100) / 100f
    val sc = 0.75f + ((idx * 19) % 50) / 100f
    val phase = ((idx * 29) % 100) / 100f
    WeatherSeed(fx, fy, sc, phase)
}

private val RIPPLE_SEEDS = listOf(
    WeatherSeed(0.15f, 0.79f, 1.0f, 0.1f),
    WeatherSeed(0.34f, 0.75f, 1.2f, 0.45f),
    WeatherSeed(0.54f, 0.78f, 0.9f, 0.75f),
    WeatherSeed(0.76f, 0.76f, 1.1f, 0.30f),
    WeatherSeed(0.88f, 0.82f, 1.0f, 0.62f)
)

private val FIREFLY_SEEDS = listOf(
    WeatherSeed(0.12f, 0.42f, 3.1f, 0.05f),
    WeatherSeed(0.22f, 0.66f, 2.7f, 0.22f),
    WeatherSeed(0.31f, 0.52f, 3.4f, 0.48f),
    WeatherSeed(0.44f, 0.74f, 2.9f, 0.63f),
    WeatherSeed(0.53f, 0.46f, 2.5f, 0.81f),
    WeatherSeed(0.62f, 0.68f, 3.6f, 0.14f),
    WeatherSeed(0.71f, 0.54f, 2.8f, 0.37f),
    WeatherSeed(0.81f, 0.79f, 3.2f, 0.55f),
    WeatherSeed(0.88f, 0.48f, 2.6f, 0.72f),
    WeatherSeed(0.18f, 0.82f, 3.0f, 0.89f),
    WeatherSeed(0.39f, 0.36f, 2.4f, 0.41f),
    WeatherSeed(0.67f, 0.39f, 2.9f, 0.94f)
)

private val NOON_POLLEN_SEEDS = listOf(
    WeatherSeed(0.16f, 0.32f, 2.8f, 0.1f),
    WeatherSeed(0.42f, 0.24f, 2.2f, 0.35f),
    WeatherSeed(0.64f, 0.48f, 2.5f, 0.60f),
    WeatherSeed(0.76f, 0.38f, 3.0f, 0.80f),
    WeatherSeed(0.84f, 0.72f, 2.6f, 0.25f)
)

/**
 * Renders the adaptive background:
 * When in a boss encounter (Boss Rush), renders the lush meadow arcade Mole King's lair
 * with dynamic ambient lantern glows, subtle weather-tinted aura, and floating crystal motes.
 * Otherwise, renders a 4-phase time-of-day sky (Morning, Noon, Sunset, Moonlight) with
 * subtle paired atmospheric overlays (mist, sunbeams, light dusk rain, moonlight fireflies).
 */
@Composable
fun LushMeadowArcadeBackground(
    isBossMode: Boolean,
    weatherTheme: TimeOfDayTheme = TimeOfDayTheme.MORNING,
    is3DGraphicsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_weather")

    // Single lightweight normalized loop driving all atmospheric particles & pulses cleanly
    val ambientDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_drift"
    )

    val lanternPulse = 0.925f + 0.075f * sin(ambientDrift * 2.0 * PI * 8.0).toFloat()

    // Smooth color palette interpolation across Morning -> Noon -> Sunset -> Moonlight
    val animSpec = tween<Color>(durationMillis = 2200, easing = FastOutSlowInEasing)
    val skyTopColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0xFF4CA8D8)
            TimeOfDayTheme.NOON -> Color(0xFF1976D2)
            TimeOfDayTheme.SUNSET -> Color(0xFF4A2574)
            TimeOfDayTheme.MOONLIGHT -> Color(0xFF0A1428)
        },
        animationSpec = animSpec,
        label = "sky_top"
    )
    val skyHorizonColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0xFFF6C68E)
            TimeOfDayTheme.NOON -> Color(0xFF81D4FA)
            TimeOfDayTheme.SUNSET -> Color(0xFFFF8A65)
            TimeOfDayTheme.MOONLIGHT -> Color(0xFF173046)
        },
        animationSpec = animSpec,
        label = "sky_horizon"
    )
    val celestialCoreColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0xFFFFE082)
            TimeOfDayTheme.NOON -> Color(0xFFFFF59D)
            TimeOfDayTheme.SUNSET -> Color(0xFFFF7043)
            TimeOfDayTheme.MOONLIGHT -> Color(0xFFE8F1FA)
        },
        animationSpec = animSpec,
        label = "celestial_core"
    )
    val celestialHaloColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0x44FFCC80)
            TimeOfDayTheme.NOON -> Color(0x40FFF59D)
            TimeOfDayTheme.SUNSET -> Color(0x4DFFAB91)
            TimeOfDayTheme.MOONLIGHT -> Color(0x38B3E5FC)
        },
        animationSpec = animSpec,
        label = "celestial_halo"
    )
    val distantHillTop by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0x6666BB6A)
            TimeOfDayTheme.NOON -> Color(0x5543A047)
            TimeOfDayTheme.SUNSET -> Color(0x77512DA8)
            TimeOfDayTheme.MOONLIGHT -> Color(0x88102A24)
        },
        animationSpec = animSpec,
        label = "distant_hill_top"
    )
    val frontHillTop by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0x88388E3C)
            TimeOfDayTheme.NOON -> Color(0x772E7D32)
            TimeOfDayTheme.SUNSET -> Color(0x9937284B)
            TimeOfDayTheme.MOONLIGHT -> Color(0xAA0C221A)
        },
        animationSpec = animSpec,
        label = "front_hill_top"
    )
    val scrimTopColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0xA60E2313)
            TimeOfDayTheme.NOON -> Color(0xB30E2313)
            TimeOfDayTheme.SUNSET -> Color(0xAE1D1128)
            TimeOfDayTheme.MOONLIGHT -> Color(0xBF07111A)
        },
        animationSpec = animSpec,
        label = "scrim_top"
    )
    val scrimMidColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0x5916381E)
            TimeOfDayTheme.NOON -> Color(0x6616381E)
            TimeOfDayTheme.SUNSET -> Color(0x5E271632)
            TimeOfDayTheme.MOONLIGHT -> Color(0x6E0B1D1B)
        },
        animationSpec = animSpec,
        label = "scrim_mid"
    )
    val scrimBottomColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0xCC0D2012)
            TimeOfDayTheme.NOON -> Color(0xD40D2012)
            TimeOfDayTheme.SUNSET -> Color(0xD9160E22)
            TimeOfDayTheme.MOONLIGHT -> Color(0xE006120D)
        },
        animationSpec = animSpec,
        label = "scrim_bottom"
    )

    // Smooth opacity fades for phase-specific subtle weather overlays
    val floatAnimSpec = tween<Float>(durationMillis = 1600, easing = FastOutSlowInEasing)
    val mistIntensity by animateFloatAsState(
        targetValue = if (weatherTheme == TimeOfDayTheme.MORNING) 1f else 0f,
        animationSpec = floatAnimSpec,
        label = "mist_intensity"
    )
    val sunbeamIntensity by animateFloatAsState(
        targetValue = if (weatherTheme == TimeOfDayTheme.NOON) 1f else 0f,
        animationSpec = floatAnimSpec,
        label = "sunbeam_intensity"
    )
    val rainIntensity by animateFloatAsState(
        targetValue = if (weatherTheme == TimeOfDayTheme.SUNSET) 1f else 0f,
        animationSpec = floatAnimSpec,
        label = "rain_intensity"
    )
    val fireflyIntensity by animateFloatAsState(
        targetValue = if (weatherTheme == TimeOfDayTheme.MOONLIGHT) 1f else 0f,
        animationSpec = floatAnimSpec,
        label = "firefly_intensity"
    )
    val starVisibility by animateFloatAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MOONLIGHT -> 1f
            TimeOfDayTheme.SUNSET -> 0.25f
            else -> 0f
        },
        animationSpec = floatAnimSpec,
        label = "star_visibility"
    )
    val celestialXFrac by animateFloatAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> 0.16f
            TimeOfDayTheme.NOON -> 0.48f
            TimeOfDayTheme.SUNSET -> 0.82f
            TimeOfDayTheme.MOONLIGHT -> 0.78f
        },
        animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        label = "celestial_x"
    )
    val celestialYFrac by animateFloatAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> 0.23f
            TimeOfDayTheme.NOON -> 0.11f
            TimeOfDayTheme.SUNSET -> 0.29f
            TimeOfDayTheme.MOONLIGHT -> 0.15f
        },
        animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        label = "celestial_y"
    )

    val bossWeatherTintColor by animateColorAsState(
        targetValue = when (weatherTheme) {
            TimeOfDayTheme.MORNING -> Color(0x2880DEEA)
            TimeOfDayTheme.NOON -> Color(0x33FFB300)
            TimeOfDayTheme.SUNSET -> Color(0x2A7E57C2)
            TimeOfDayTheme.MOONLIGHT -> Color(0x2A4FC3F7)
        },
        animationSpec = animSpec,
        label = "boss_weather_tint"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MeadowDarkGreen)
            .testTag("arcade_environment_background")
    ) {
        if (isBossMode) {
            // 1. Mole King's Subterranean Lair in Lush Meadow Arcade (decoded async off Main Thread)
            val lairBitmap = rememberSampledImageBitmap(R.drawable.img_mole_king_lair, maxDimensionPx = 768)
            if (lairBitmap != null) {
                Image(
                    bitmap = lairBitmap,
                    contentDescription = "Mole King Lair Background",
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.02f)
                        .testTag("mole_king_lair_backdrop"),
                    contentScale = ContentScale.Crop,
                    alpha = 0.58f * lanternPulse
                )
            }

            // Dynamic Underground Crystal Spores & Arcade Glow Canvas (cached ridge & glow)
            val bossBgDrawMod = remember(is3DGraphicsEnabled) {
                Modifier.drawWithCache {
                    val w = size.width
                    val h = size.height
                    val crystalGlowBrush = Brush.radialGradient(
                        colors = listOf(Color(0x33FFB300), Color(0x11FF8F00), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.65f),
                        radius = (w * 0.7f).coerceAtLeast(1f)
                    )
                    val backRidge = if (is3DGraphicsEnabled) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.72f)
                            quadraticTo(w * 0.28f, h * 0.60f, w * 0.55f, h * 0.74f)
                            quadraticTo(w * 0.80f, h * 0.62f, w, h * 0.70f)
                            lineTo(w, h)
                            close()
                        }
                    } else null
                    val backRidgeBrush = if (is3DGraphicsEnabled) {
                        Brush.verticalGradient(colors = listOf(Color(0x44281508), Color(0xBB0B190E)))
                    } else null

                    onDrawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(bossWeatherTintColor, Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.14f),
                                radius = (w * 0.72f).coerceAtLeast(1f)
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.5f, h * 0.14f)
                        )
                        drawCircle(
                            brush = crystalGlowBrush,
                            radius = w * 0.7f,
                            center = Offset(w * 0.5f, h * 0.65f)
                        )
                        if (backRidge != null && backRidgeBrush != null) {
                            drawPath(path = backRidge, brush = backRidgeBrush)
                        }
                        for (seed in BOSS_SPORE_SEEDS) {
                            val cycleDrift = (ambientDrift * 3f + seed.phaseOffset) % 1f
                            val currentY = ((seed.yFrac - (cycleDrift * 0.25f) + 1f) % 1f) * h
                            val currentX = (seed.xFrac * w) + (sin((cycleDrift * 2f * PI) + seed.xFrac * 10f) * 12.dp.toPx()).toFloat()
                            val alpha = (0.35f + (0.45f * sin(cycleDrift * PI).toFloat())).coerceIn(0f, 0.8f)

                            if (is3DGraphicsEnabled) {
                                val rPx = seed.scale.dp.toPx()
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(GoldAccent.copy(alpha = alpha * 0.45f), Color.Transparent),
                                        center = Offset(currentX, currentY),
                                        radius = (rPx * 3.0f).coerceAtLeast(1f)
                                    ),
                                    radius = rPx * 3.0f,
                                    center = Offset(currentX, currentY)
                                )
                                draw3DSphere(
                                    center = Offset(currentX, currentY),
                                    radius = rPx,
                                    highlightColor = Color(0xFFFFF8E1).copy(alpha = alpha),
                                    baseColor = GoldAccent.copy(alpha = alpha),
                                    shadowColor = Color(0xFFE65100).copy(alpha = alpha)
                                )
                            } else {
                                drawCircle(
                                    color = GoldAccent.copy(alpha = alpha),
                                    radius = seed.scale.dp.toPx(),
                                    center = Offset(currentX, currentY)
                                )
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize().then(bossBgDrawMod))

            // Contrast Gradient Overlay for Card Legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xD90E1F12),
                                Color(0x6618331E),
                                Color(0xEE0B190E)
                            )
                        )
                    )
            )
        } else {
            // 2. Dynamic Time-of-Day Sky Gradient + Subtle Meadow Hills Texture
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(skyTopColor, skyHorizonColor, frontHillTop)
                        )
                    )
            )

            // Painterly meadow hills texture blended gently according to ambient light
            val meadowBitmap = rememberSampledImageBitmap(R.drawable.meadow_hills_banner, maxDimensionPx = 768)
            if (meadowBitmap != null) {
                val textureAlpha = when (weatherTheme) {
                    TimeOfDayTheme.MORNING -> 0.28f
                    TimeOfDayTheme.NOON -> 0.32f
                    TimeOfDayTheme.SUNSET -> 0.22f
                    TimeOfDayTheme.MOONLIGHT -> 0.14f
                }
                Image(
                    bitmap = meadowBitmap,
                    contentDescription = "Meadow Background",
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("standard_meadow_backdrop"),
                    contentScale = ContentScale.Crop,
                    alpha = textureAlpha
                )
            }

            // Single Lightweight Cached Canvas: Celestial Arc, Parallax Hills & Subtle Weather Overlays
            val weatherDrawMod = remember(is3DGraphicsEnabled) {
                Modifier.drawWithCache {
                    val w = size.width
                    val h = size.height
                    val distantHillPath = if (is3DGraphicsEnabled) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.62f)
                            quadraticTo(w * 0.35f, h * 0.50f, w * 0.72f, h * 0.64f)
                            quadraticTo(w * 0.88f, h * 0.58f, w, h * 0.62f)
                            lineTo(w, h)
                            close()
                        }
                    } else null
                    val frontHillPath = if (is3DGraphicsEnabled) {
                        Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.78f)
                            quadraticTo(w * 0.45f, h * 0.70f, w, h * 0.80f)
                            lineTo(w, h)
                            close()
                        }
                    } else null
                    val reusableRayPath = Path()
                    val rainStroke = 1.25.dp.toPx()
                    val rippleStroke = Stroke(width = 1.dp.toPx())
                    val discRadius = 22.dp.toPx()

                    onDrawBehind {
                        val twoPi = (2.0 * PI).toFloat()

                        // 1) Twinkling Starfield during Moonlight & Twilight
                        if (starVisibility > 0.02f) {
                            for (star in STAR_SEEDS) {
                                val twinkle = (0.35f + 0.65f * ((sin(ambientDrift * twoPi * 2f + star.phaseOffset * twoPi) + 1f) * 0.5f))
                                val alpha = (starVisibility * twinkle * 0.75f).coerceIn(0f, 0.85f)
                                drawCircle(
                                    color = Color(0xFFE1F5FE).copy(alpha = alpha),
                                    radius = star.scale.dp.toPx(),
                                    center = Offset(w * star.xFrac, h * star.yFrac)
                                )
                            }
                        }

                        // 2) Sun / Moon Celestial Body & Atmospheric Halo
                        val celestialCenter = Offset(w * celestialXFrac, h * celestialYFrac)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(celestialHaloColor, Color.Transparent),
                                center = celestialCenter,
                                radius = (w * 0.45f).coerceAtLeast(1f)
                            ),
                            radius = w * 0.45f,
                            center = celestialCenter
                        )
                        drawCircle(
                            color = celestialCoreColor.copy(alpha = 0.88f),
                            radius = discRadius,
                            center = celestialCenter
                        )
                        if (fireflyIntensity > 0.1f) {
                            drawCircle(
                                color = skyTopColor.copy(alpha = 0.82f * fireflyIntensity),
                                radius = discRadius * 0.82f,
                                center = Offset(
                                    celestialCenter.x - discRadius * 0.36f,
                                    celestialCenter.y - discRadius * 0.22f
                                )
                            )
                        }

                        // 3) Noon Volumetric Sunbeams fanning from solar zenith
                        if (sunbeamIntensity > 0.02f) {
                            val beamSway = sin(ambientDrift * twoPi) * w * 0.03f
                            for (i in 0..2) {
                                val spread = (i - 1) * w * 0.24f
                                val beamAlpha = (0.09f - i * 0.01f) * sunbeamIntensity * lanternPulse
                                reusableRayPath.reset()
                                reusableRayPath.moveTo(celestialCenter.x - 16.dp.toPx(), celestialCenter.y)
                                reusableRayPath.lineTo(celestialCenter.x + 16.dp.toPx(), celestialCenter.y)
                                reusableRayPath.lineTo((w * 0.55f) + spread + beamSway + 60.dp.toPx(), h * 0.85f)
                                reusableRayPath.lineTo((w * 0.38f) + spread + beamSway - 60.dp.toPx(), h * 0.85f)
                                reusableRayPath.close()
                                drawPath(
                                    path = reusableRayPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFFFF9C4).copy(alpha = beamAlpha),
                                            Color(0xFFFFF59D).copy(alpha = beamAlpha * 0.4f),
                                            Color.Transparent
                                        )
                                    )
                                )
                            }
                        }

                        // 4) Parallax Meadow Hills (pre-built cached Paths)
                        if (distantHillPath != null && frontHillPath != null) {
                            drawPath(
                                path = distantHillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(distantHillTop, scrimBottomColor)
                                )
                            )
                            drawPath(
                                path = frontHillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(frontHillTop, scrimBottomColor)
                                )
                            )
                        }

                        // 5) Morning Mist Ribbons & Dew Motes (MORNING)
                        if (mistIntensity > 0.02f) {
                            for (band in 0..2) {
                                val bandY = h * (0.56f + band * 0.13f)
                                val xDrift = sin(ambientDrift * twoPi + band * 1.9f) * (w * 0.08f)
                                val ribbonHeight = (54 + band * 16).dp.toPx()
                                val alpha = (0.13f - band * 0.02f) * mistIntensity
                                drawOval(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFE0F7FA).copy(alpha = alpha), Color.Transparent),
                                        center = Offset(w * 0.5f + xDrift, bandY),
                                        radius = (w * 0.68f).coerceAtLeast(1f)
                                    ),
                                    topLeft = Offset(-w * 0.15f + xDrift, bandY - ribbonHeight * 0.5f),
                                    size = Size(w * 1.3f, ribbonHeight)
                                )
                            }
                        }

                        // 6) Daytime Pollen / Dew Motes (MORNING & NOON)
                        val sunMoteStrength = (sunbeamIntensity * 0.85f + mistIntensity * 0.55f).coerceIn(0f, 1f)
                        if (sunMoteStrength > 0.02f) {
                            for (seed in NOON_POLLEN_SEEDS) {
                                val drift = (ambientDrift * 2f + seed.phaseOffset) % 1f
                                val cy = ((seed.yFrac - drift * 0.16f + 1f) % 1f) * h
                                val cx = (seed.xFrac * w) + sin(drift * twoPi + seed.xFrac * 8f) * 10.dp.toPx()
                                val alpha = (0.24f + 0.25f * sin(drift * PI.toFloat())) * sunMoteStrength
                                if (is3DGraphicsEnabled) {
                                    draw3DSphere(
                                        center = Offset(cx, cy),
                                        radius = seed.scale.dp.toPx(),
                                        highlightColor = Color(0xFFFFFFCC).copy(alpha = alpha),
                                        baseColor = Color(0xFFFFEE58).copy(alpha = alpha),
                                        shadowColor = Color(0xFF9E9D24).copy(alpha = alpha)
                                    )
                                } else {
                                    drawCircle(
                                        color = Color(0xFFFFF59D).copy(alpha = alpha),
                                        radius = seed.scale.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }

                        // 7) Subtle Light Falling Rain & Ground Shimmer Ripples (SUNSET)
                        if (rainIntensity > 0.02f) {
                            val dropLen = 18.dp.toPx()
                            val slantX = -4.5.dp.toPx()
                            for (drop in RAIN_SEEDS) {
                                val fallProg = (ambientDrift * 8f + drop.phaseOffset) % 1f
                                val startY = fallProg * (h + dropLen) - dropLen
                                val startX = ((drop.xFrac * w) + (fallProg * -18.dp.toPx()) + w) % w
                                val alpha = (0.16f + drop.scale * 0.07f) * rainIntensity
                                drawLine(
                                    color = Color(0xFFE1F5FE).copy(alpha = alpha),
                                    start = Offset(startX, startY),
                                    end = Offset(startX + slantX, startY + dropLen * drop.scale),
                                    strokeWidth = rainStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                            for (ripple in RIPPLE_SEEDS) {
                                val prog = (ambientDrift * 5f + ripple.phaseOffset) % 1f
                                val rad = (4f + prog * 12f).dp.toPx() * ripple.scale
                                val alpha = (1f - prog) * 0.22f * rainIntensity
                                drawOval(
                                    color = Color(0xFFFFCCBC).copy(alpha = alpha),
                                    topLeft = Offset(w * ripple.xFrac - rad, h * ripple.yFrac - rad * 0.35f),
                                    size = Size(rad * 2f, rad * 0.7f),
                                    style = rippleStroke
                                )
                            }
                        }

                        // 8) Glowing Moonlight Fireflies (MOONLIGHT)
                        if (fireflyIntensity > 0.02f) {
                            for (fly in FIREFLY_SEEDS) {
                                val loop = (ambientDrift * 1.5f + fly.phaseOffset) % 1f
                                val cx = (fly.xFrac * w) + sin(loop * twoPi + fly.phaseOffset * 6f) * 18.dp.toPx()
                                val cy = (fly.yFrac * h) + sin(loop * twoPi * 2f + fly.xFrac * 5f) * 12.dp.toPx()
                                val pulse = (0.25f + 0.75f * ((sin(ambientDrift * twoPi * 4f + fly.phaseOffset * twoPi) + 1f) * 0.5f))
                                val alpha = (pulse * 0.72f * fireflyIntensity).coerceIn(0f, 0.85f)
                                val rPx = fly.scale.dp.toPx()

                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFC6FF00).copy(alpha = alpha * 0.55f), Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = (rPx * 4.2f).coerceAtLeast(1f)
                                    ),
                                    radius = rPx * 4.2f,
                                    center = Offset(cx, cy)
                                )
                                if (is3DGraphicsEnabled) {
                                    draw3DSphere(
                                        center = Offset(cx, cy),
                                        radius = rPx,
                                        highlightColor = Color(0xFFFFFFCC).copy(alpha = alpha),
                                        baseColor = Color(0xFFD4FF59).copy(alpha = alpha),
                                        shadowColor = Color(0xFF64DD17).copy(alpha = alpha)
                                    )
                                } else {
                                    drawCircle(
                                        color = Color(0xFFD4FF59).copy(alpha = alpha),
                                        radius = rPx,
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(weatherDrawMod)
                    .testTag("weather_canvas_${weatherTheme.name.lowercase()}")
            )

            // Calibrated Readability Contrast Scrim so cards stay high-contrast in all weather
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(scrimTopColor, scrimMidColor, scrimBottomColor)
                        )
                    )
            )
        }
    }
}

/**
 * Smooth transition animation overlay that zooms the camera deeply into the burrow hole
 * and reveals the Mole King's underground lair when a boss encounter begins.
 */
@Composable
fun BossEncounterZoomOverlay(
    isActive: Boolean,
    bossStage: BossStage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    val isKing = bossStage == BossStage.KING_DIGSBY

    // Camera Zoom Scale (1.0f -> 2.6f dive -> settle to 1.0f)
    val cameraZoom = remember { Animatable(1.0f) }
    // Tunnel Vignette Darkness (0f -> 0.95f -> 0f)
    val tunnelVignette = remember { Animatable(0f) }
    // Lair Crossfade Alpha (0f -> 1.0f)
    val lairAlpha = remember { Animatable(0f) }
    // Splash Crest Alpha & Scale
    val bannerScale = remember { Animatable(0.7f) }
    val bannerAlpha = remember { Animatable(0f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            // Phase 1: Camera zooms forward rapidly into the burrow (0 -> 800ms)
            launch {
                cameraZoom.animateTo(
                    targetValue = 2.4f,
                    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                )
                // Settle into the lair
                cameraZoom.snapTo(1.25f)
                cameraZoom.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                )
            }

            // Phase 2: Tunnel darkness intensifies then clears into golden crystal lighting
            launch {
                tunnelVignette.animateTo(
                    targetValue = 0.92f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
                tunnelVignette.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                )
            }

            // Phase 3: Lair background reveals smoothly
            launch {
                lairAlpha.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 1000, delayMillis = 400, easing = FastOutSlowInEasing)
                )
            }

            // Phase 4: Royal Banner Splash entrance
            launch {
                bannerAlpha.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 400, delayMillis = 600)
                )
                bannerScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 450, delayMillis = 600, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "zoom_speed_lines")
    val speedLineShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "speed_lines"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Tap to skip intro immediately
                onDismiss()
            }
            .testTag("boss_encounter_zoom_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // 1. Zooming Camera Frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(cameraZoom.value)
        ) {
            // Mole King Lair image cross-fading in during zoom (decoded async off Main Thread)
            val zoomLairBitmap = rememberSampledImageBitmap(R.drawable.img_mole_king_lair, maxDimensionPx = 768)
            if (zoomLairBitmap != null) {
                Image(
                    bitmap = zoomLairBitmap,
                    contentDescription = "Mole King Lair",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = lairAlpha.value
                )
            }
        }

        // 2. Tunnel Dive Speed-Streaks & Tunnel Rings Canvas
        if (tunnelVignette.value > 0.1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f

                // Deep cave vignette
                drawRect(
                    color = Color.Black.copy(alpha = tunnelVignette.value * 0.85f)
                )

                // Expanding burrow dive rings
                for (i in 1..4) {
                    val prog = (speedLineShift + (i * 0.25f)) % 1f
                    val radius = (prog * (w * 0.9f))
                    val alpha = ((1f - prog) * tunnelVignette.value).coerceIn(0f, 1f)

                    drawCircle(
                        color = GoldAccent.copy(alpha = alpha * 0.6f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                // Speed streaks radiating from center
                val rayCount = 12
                for (r in 0 until rayCount) {
                    val angle = Math.toRadians((r * (360.0 / rayCount) + (speedLineShift * 20.0)))
                    val startDist = (w * 0.15f)
                    val endDist = (w * 0.85f)

                    val startX = cx + (startDist * kotlin.math.cos(angle)).toFloat()
                    val startY = cy + (startDist * kotlin.math.sin(angle)).toFloat()
                    val endX = cx + (endDist * kotlin.math.cos(angle)).toFloat()
                    val endY = cy + (endDist * kotlin.math.sin(angle)).toFloat()

                    drawLine(
                        color = Color(0xFFFFD54F).copy(alpha = tunnelVignette.value * 0.45f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }

        // 3. Royal Boss Encounter Cinematic Splash Banner
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .scale(bannerScale.value)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xEE2A170A),
                            Color(0xFA150903),
                            BurrowHole
                        )
                    )
                )
                .border(
                    width = 2.5.dp,
                    brush = Brush.horizontalGradient(
                        listOf(GoldAccent, GoldGlow, Color(0xFFFF6D00), GoldAccent)
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("boss_intro_banner"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Crown Emblem
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(GoldGlow.copy(alpha = 0.4f), Color(0x22000000))
                            )
                        )
                        .border(2.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isKing) "👑" else bossStage.avatarEmoji,
                        fontSize = 32.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tagline
                Text(
                    text = if (isKing) "✨ ROYAL BOSS ENCOUNTER ✨" else "⚠️ BOSS RUSH CHALLENGE",
                    color = GoldGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Main Title
                Text(
                    text = if (isKing) "ENTERING THE MOLE KING'S LAIR" else "STAGE ${bossStage.stageNumber}: ${bossStage.bossName.uppercase()}",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Subtitle
                Text(
                    text = bossStage.title,
                    color = Color(0xFFA5D6A7),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = bossStage.abilityDescription,
                    color = Color(0xFFD7CCC8),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Tap to proceed indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "⚡ TAP TO BATTLE ⚡",
                        color = GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

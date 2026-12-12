package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.BombOrange
import com.example.ui.theme.GoldAccent

/**
 * Defines visual parameters for the dynamic, pulsating HUD combo "Energy Glow" effect.
 * Brightness ([intensityFraction], [minGlowAlpha], [maxGlowAlpha], [auraSpreadDp]),
 * pulse cadence ([pulseDurationMs], [pulseScalePeak]), and hue intensity ([primaryGlowColor],
 * [secondaryGlowColor], [hueTier]) all escalate as the player's streak grows.
 */
data class ComboEnergyGlowSpec(
    val isActive: Boolean,
    val streak: Int,
    val hueTier: Int,
    val intensityFraction: Float,
    val minGlowAlpha: Float,
    val maxGlowAlpha: Float,
    val auraSpreadDp: Float,
    val borderWidthDp: Float,
    val pulseDurationMs: Int,
    val pulseScalePeak: Float,
    val primaryGlowColor: Color,
    val secondaryGlowColor: Color,
    val energyLabel: String
)

private val STREAK_COLOR_STOPS: List<Pair<Color, Color>> = listOf(
    // Tier 1 (streak 2): Warm Golden Amber
    Color(0xFFFFB300) to Color(0xFFFFE082),
    // Tier 2 (streak 4): Fiery Solar Orange-Gold
    BombOrange to GoldAccent,
    // Tier 3 (streak 6): Radiant Crimson-Solar
    Color(0xFFFF1744) to Color(0xFFFF9100),
    // Tier 4 (streak 8): Electric Magenta-Gold
    Color(0xFFE040FB) to Color(0xFFFFD700),
    // Tier 5 (streak 10+): Supernova Plasma Cyan-Magenta-White
    Color(0xFF00E5FF) to Color(0xFFFF80AB)
)

fun computeComboEnergyGlow(streak: Int): ComboEnergyGlowSpec {
    if (streak < 2) {
        return ComboEnergyGlowSpec(
            isActive = false,
            streak = streak.coerceAtLeast(0),
            hueTier = 0,
            intensityFraction = 0f,
            minGlowAlpha = 0f,
            maxGlowAlpha = 0f,
            auraSpreadDp = 0f,
            borderWidthDp = 1f,
            pulseDurationMs = 950,
            pulseScalePeak = 1f,
            primaryGlowColor = Color.Transparent,
            secondaryGlowColor = Color.Transparent,
            energyLabel = "IDLE"
        )
    }

    val clamped = streak.coerceIn(2, 12)
    val progress = (clamped - 2).toFloat() / 10f // 0.0 at streak 2 -> 1.0 at streak 12
    val intensity = (0.20f + (0.80f * progress)).coerceIn(0.20f, 1.0f)

    // Smoothly interpolate across the 5 escalating hue stops
    val scaledPos = progress * (STREAK_COLOR_STOPS.size - 1)
    val lowIdx = scaledPos.toInt().coerceIn(0, STREAK_COLOR_STOPS.lastIndex)
    val highIdx = (lowIdx + 1).coerceIn(0, STREAK_COLOR_STOPS.lastIndex)
    val localFrac = (scaledPos - lowIdx).coerceIn(0f, 1f)

    val primary = lerp(STREAK_COLOR_STOPS[lowIdx].first, STREAK_COLOR_STOPS[highIdx].first, localFrac)
    val secondary = lerp(STREAK_COLOR_STOPS[lowIdx].second, STREAK_COLOR_STOPS[highIdx].second, localFrac)

    val hueTier = when {
        streak >= 10 -> 5
        streak >= 8 -> 4
        streak >= 6 -> 3
        streak >= 4 -> 2
        else -> 1
    }

    val energyLabel = when (hueTier) {
        5 -> "HYPER PLASMA"
        4 -> "SURGE OVERDRIVE"
        3 -> "BLAZE CHARGE"
        2 -> "SOLAR FLARE"
        else -> "SPARK GLOW"
    }

    return ComboEnergyGlowSpec(
        isActive = true,
        streak = streak,
        hueTier = hueTier,
        intensityFraction = intensity,
        minGlowAlpha = 0.16f + (0.42f * progress),
        maxGlowAlpha = 0.38f + (0.60f * progress),
        auraSpreadDp = 4f + (14f * progress),
        borderWidthDp = 1.4f + (1.6f * progress),
        pulseDurationMs = (880 - (480 * progress)).toInt().coerceAtLeast(360),
        pulseScalePeak = 1.02f + (0.09f * progress),
        primaryGlowColor = primary,
        secondaryGlowColor = secondary,
        energyLabel = energyLabel
    )
}

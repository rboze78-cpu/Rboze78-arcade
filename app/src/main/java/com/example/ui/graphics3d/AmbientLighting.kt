package com.example.ui.graphics3d

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.model.TimeOfDayTheme

/**
 * Physically-inspired ambient lighting configuration for Whack-A-Peak's 3D board,
 * shifting light intensity, key light direction, specular rim highlights, shadow depth,
 * and surface color temperature across weather / time-of-day themes.
 */
@Immutable
data class BoardAmbientLighting(
    val theme: TimeOfDayTheme,
    val isBossMode: Boolean = false,
    val ambientIntensity: Float,
    val boardGlowAlpha: Float,
    val boardDimAlpha: Float,
    val specularIntensity: Float,
    val shadowAlpha: Float,
    val lightOriginX: Float,
    val lightOriginY: Float,
    val keyLightColor: Color,
    val dimOverlayColor: Color,
    val tableWoodTop: Color,
    val tableWoodBottom: Color,
    val tableFeltTop: Color,
    val tableFeltMid: Color,
    val tableFeltBottom: Color,
    val bevelHighlightColor: Color,
    val bevelShadowColor: Color,
    val burrowDirtLight: Color,
    val burrowDirtDark: Color,
    val burrowGrassLight: Color,
    val burrowGrassDark: Color,
    val cardSurfaceTintColor: Color,
    val cardSurfaceTintAlpha: Float,
    val trayBackgroundTop: Color,
    val trayBackgroundBottom: Color,
    val trayBorderColor: Color,
    val lightingLabel: String
) {
    val lightOriginFraction: Offset
        get() = Offset(lightOriginX, lightOriginY)

    val ambientPercent: Int
        get() = (ambientIntensity * 100f).toInt().coerceIn(0, 100)
}

object AmbientLightingSystem {

    /**
     * Resolves the target 3D board ambient lighting parameters for a given [TimeOfDayTheme]
     * and optional Boss Rush lair context.
     *
     * Intensity hierarchy across weather themes:
     * - NOON ("Noon Sunbeams"): 1.00f — bright overhead solar glow, strong speculars
     * - MORNING ("Morning Mist"): 0.78f — soft crisp dawn radiance
     * - SUNSET ("Dusk Light Rain"): 0.58f — warm twilight amber-violet dusk light
     * - MOONLIGHT ("Firefly Night"): 0.32f — dimmed nocturnal lighting with cool lunar rim highlights
     */
    fun forWeatherTheme(
        theme: TimeOfDayTheme,
        isBossMode: Boolean = false
    ): BoardAmbientLighting {
        val base = when (theme) {
            TimeOfDayTheme.MORNING -> BoardAmbientLighting(
                theme = TimeOfDayTheme.MORNING,
                ambientIntensity = 0.78f,
                boardGlowAlpha = 0.16f,
                boardDimAlpha = 0.05f,
                specularIntensity = 0.68f,
                shadowAlpha = 0.36f,
                lightOriginX = 0.20f,
                lightOriginY = 0.16f,
                keyLightColor = Color(0xFFFFE0B2),
                dimOverlayColor = Color(0xFF0E2313),
                tableWoodTop = Color(0xFF5D4037),
                tableWoodBottom = Color(0xFF231209),
                tableFeltTop = Color(0x2E2E7D32),
                tableFeltMid = Color(0x3D388E3C),
                tableFeltBottom = Color(0x4A1B5E20),
                bevelHighlightColor = Color(0x52FFE082),
                bevelShadowColor = Color(0x362E7D32),
                burrowDirtLight = Color(0xFF9E704D),
                burrowDirtDark = Color(0xFF472C19),
                burrowGrassLight = Color(0xFF76D24B),
                burrowGrassDark = Color(0xFF246A28),
                cardSurfaceTintColor = Color(0xFFFFF8E1),
                cardSurfaceTintAlpha = 0.05f,
                trayBackgroundTop = Color(0xE6204426),
                trayBackgroundBottom = Color(0xFF132C18),
                trayBorderColor = Color(0x8866BB6A),
                lightingLabel = "Dawn Radiance • 78%"
            )

            TimeOfDayTheme.NOON -> BoardAmbientLighting(
                theme = TimeOfDayTheme.NOON,
                ambientIntensity = 1.00f,
                boardGlowAlpha = 0.30f,
                boardDimAlpha = 0.00f,
                specularIntensity = 1.00f,
                shadowAlpha = 0.46f,
                lightOriginX = 0.50f,
                lightOriginY = 0.10f,
                keyLightColor = Color(0xFFFFF59D),
                dimOverlayColor = Color(0xFF102A16),
                tableWoodTop = Color(0xFF6D4C41),
                tableWoodBottom = Color(0xFF2B160B),
                tableFeltTop = Color(0x36388E3C),
                tableFeltMid = Color(0x474CAF50),
                tableFeltBottom = Color(0x521E6B24),
                bevelHighlightColor = Color(0x78FFF176),
                bevelShadowColor = Color(0x4243A047),
                burrowDirtLight = Color(0xFFAF7D56),
                burrowDirtDark = Color(0xFF52321C),
                burrowGrassLight = Color(0xFF8BE254),
                burrowGrassDark = Color(0xFF2E7D32),
                cardSurfaceTintColor = Color(0xFFFFFDE7),
                cardSurfaceTintAlpha = 0.11f,
                trayBackgroundTop = Color(0xE6254E2C),
                trayBackgroundBottom = Color(0xFF17351D),
                trayBorderColor = Color(0xAAFFD54F),
                lightingLabel = "Noon Sun Glow • 100%"
            )

            TimeOfDayTheme.SUNSET -> BoardAmbientLighting(
                theme = TimeOfDayTheme.SUNSET,
                ambientIntensity = 0.58f,
                boardGlowAlpha = 0.17f,
                boardDimAlpha = 0.20f,
                specularIntensity = 0.52f,
                shadowAlpha = 0.52f,
                lightOriginX = 0.82f,
                lightOriginY = 0.24f,
                keyLightColor = Color(0xFFFF8A65),
                dimOverlayColor = Color(0xFF1C0F24),
                tableWoodTop = Color(0xFF4A2E2B),
                tableWoodBottom = Color(0xFF1A0B0A),
                tableFeltTop = Color(0x2A3B234A),
                tableFeltMid = Color(0x3A2E4B32),
                tableFeltBottom = Color(0x4E161E24),
                bevelHighlightColor = Color(0x4DFFAB91),
                bevelShadowColor = Color(0x3D5E35B1),
                burrowDirtLight = Color(0xFF885942),
                burrowDirtDark = Color(0xFF3A2117),
                burrowGrassLight = Color(0xFF5FA846),
                burrowGrassDark = Color(0xFF1E4C28),
                cardSurfaceTintColor = Color(0xFFFFCCBC),
                cardSurfaceTintAlpha = 0.08f,
                trayBackgroundTop = Color(0xE6231F32),
                trayBackgroundBottom = Color(0xFF120F1C),
                trayBorderColor = Color(0x88FF8A65),
                lightingLabel = "Twilight Dusk • 58%"
            )

            TimeOfDayTheme.MOONLIGHT -> BoardAmbientLighting(
                theme = TimeOfDayTheme.MOONLIGHT,
                ambientIntensity = 0.32f,
                boardGlowAlpha = 0.07f,
                boardDimAlpha = 0.42f,
                specularIntensity = 0.34f,
                shadowAlpha = 0.62f,
                lightOriginX = 0.76f,
                lightOriginY = 0.14f,
                keyLightColor = Color(0xFF90CAF9),
                dimOverlayColor = Color(0xFF061020),
                tableWoodTop = Color(0xFF2D252B),
                tableWoodBottom = Color(0xFF0E090D),
                tableFeltTop = Color(0x260E2733),
                tableFeltMid = Color(0x3614332C),
                tableFeltBottom = Color(0x52081617),
                bevelHighlightColor = Color(0x4081D4FA),
                bevelShadowColor = Color(0x301565C0),
                burrowDirtLight = Color(0xFF5D4842),
                burrowDirtDark = Color(0xFF241816),
                burrowGrassLight = Color(0xFF3B7A4A),
                burrowGrassDark = Color(0xFF103523),
                cardSurfaceTintColor = Color(0xFF0B192E),
                cardSurfaceTintAlpha = 0.15f,
                trayBackgroundTop = Color(0xEB0E1E2B),
                trayBackgroundBottom = Color(0xFF071117),
                trayBorderColor = Color(0x7764B5F6),
                lightingLabel = "Lunar Dim • 32%"
            )
        }

        return if (!isBossMode) {
            base
        } else {
            // Boss Rush lair keeps weather mood while blending deeper cavern shadow & amber-crystal rim accents
            val cavernIntensity = (base.ambientIntensity * 0.86f).coerceIn(0.28f, 0.90f)
            base.copy(
                isBossMode = true,
                ambientIntensity = cavernIntensity,
                boardGlowAlpha = (base.boardGlowAlpha * 0.85f).coerceAtLeast(0.08f),
                boardDimAlpha = (base.boardDimAlpha + 0.10f).coerceIn(0.08f, 0.48f),
                tableWoodTop = Color(0xFF3A2319),
                tableWoodBottom = Color(0xFF140905),
                bevelHighlightColor = base.bevelHighlightColor.copy(alpha = 0.45f)
            )
        }
    }
}

val LocalBoardAmbientLighting = compositionLocalOf {
    AmbientLightingSystem.forWeatherTheme(TimeOfDayTheme.MORNING)
}

@Composable
fun rememberAnimatedBoardAmbientLighting(
    weatherTheme: TimeOfDayTheme,
    isBossMode: Boolean = false
): BoardAmbientLighting {
    val target = AmbientLightingSystem.forWeatherTheme(weatherTheme, isBossMode)
    val floatSpec = tween<Float>(durationMillis = 1400, easing = FastOutSlowInEasing)
    val colorSpec = tween<Color>(durationMillis = 1400, easing = FastOutSlowInEasing)

    val ambientIntensity by animateFloatAsState(target.ambientIntensity, floatSpec, label = "ambient_intensity")
    val boardGlowAlpha by animateFloatAsState(target.boardGlowAlpha, floatSpec, label = "board_glow_alpha")
    val boardDimAlpha by animateFloatAsState(target.boardDimAlpha, floatSpec, label = "board_dim_alpha")
    val specularIntensity by animateFloatAsState(target.specularIntensity, floatSpec, label = "specular_intensity")
    val shadowAlpha by animateFloatAsState(target.shadowAlpha, floatSpec, label = "shadow_alpha")
    val lightOriginX by animateFloatAsState(target.lightOriginX, floatSpec, label = "light_origin_x")
    val lightOriginY by animateFloatAsState(target.lightOriginY, floatSpec, label = "light_origin_y")
    val cardSurfaceTintAlpha by animateFloatAsState(target.cardSurfaceTintAlpha, floatSpec, label = "card_tint_alpha")

    val keyLightColor by animateColorAsState(target.keyLightColor, colorSpec, label = "key_light_color")
    val dimOverlayColor by animateColorAsState(target.dimOverlayColor, colorSpec, label = "dim_overlay_color")
    val tableWoodTop by animateColorAsState(target.tableWoodTop, colorSpec, label = "table_wood_top")
    val tableWoodBottom by animateColorAsState(target.tableWoodBottom, colorSpec, label = "table_wood_bottom")
    val tableFeltTop by animateColorAsState(target.tableFeltTop, colorSpec, label = "table_felt_top")
    val tableFeltMid by animateColorAsState(target.tableFeltMid, colorSpec, label = "table_felt_mid")
    val tableFeltBottom by animateColorAsState(target.tableFeltBottom, colorSpec, label = "table_felt_bottom")
    val bevelHighlightColor by animateColorAsState(target.bevelHighlightColor, colorSpec, label = "bevel_highlight")
    val bevelShadowColor by animateColorAsState(target.bevelShadowColor, colorSpec, label = "bevel_shadow")
    val burrowDirtLight by animateColorAsState(target.burrowDirtLight, colorSpec, label = "burrow_dirt_light")
    val burrowDirtDark by animateColorAsState(target.burrowDirtDark, colorSpec, label = "burrow_dirt_dark")
    val burrowGrassLight by animateColorAsState(target.burrowGrassLight, colorSpec, label = "burrow_grass_light")
    val burrowGrassDark by animateColorAsState(target.burrowGrassDark, colorSpec, label = "burrow_grass_dark")
    val cardSurfaceTintColor by animateColorAsState(target.cardSurfaceTintColor, colorSpec, label = "card_surface_tint")
    val trayBackgroundTop by animateColorAsState(target.trayBackgroundTop, colorSpec, label = "tray_bg_top")
    val trayBackgroundBottom by animateColorAsState(target.trayBackgroundBottom, colorSpec, label = "tray_bg_bottom")
    val trayBorderColor by animateColorAsState(target.trayBorderColor, colorSpec, label = "tray_border")

    return BoardAmbientLighting(
        theme = target.theme,
        isBossMode = target.isBossMode,
        ambientIntensity = ambientIntensity,
        boardGlowAlpha = boardGlowAlpha,
        boardDimAlpha = boardDimAlpha,
        specularIntensity = specularIntensity,
        shadowAlpha = shadowAlpha,
        lightOriginX = lightOriginX,
        lightOriginY = lightOriginY,
        keyLightColor = keyLightColor,
        dimOverlayColor = dimOverlayColor,
        tableWoodTop = tableWoodTop,
        tableWoodBottom = tableWoodBottom,
        tableFeltTop = tableFeltTop,
        tableFeltMid = tableFeltMid,
        tableFeltBottom = tableFeltBottom,
        bevelHighlightColor = bevelHighlightColor,
        bevelShadowColor = bevelShadowColor,
        burrowDirtLight = burrowDirtLight,
        burrowDirtDark = burrowDirtDark,
        burrowGrassLight = burrowGrassLight,
        burrowGrassDark = burrowGrassDark,
        cardSurfaceTintColor = cardSurfaceTintColor,
        cardSurfaceTintAlpha = cardSurfaceTintAlpha,
        trayBackgroundTop = trayBackgroundTop,
        trayBackgroundBottom = trayBackgroundBottom,
        trayBorderColor = trayBorderColor,
        lightingLabel = target.lightingLabel
    )
}

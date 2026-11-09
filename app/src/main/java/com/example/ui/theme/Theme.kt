package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val GameColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = BurrowDirtDark,
    primaryContainer = MeadowGrassGreen,
    onPrimaryContainer = TextPrimaryDark,
    secondary = MeadowLime,
    onSecondary = MeadowDarkGreen,
    tertiary = BombOrange,
    onTertiary = CardCream,
    background = MeadowDarkGreen,
    onBackground = TextPrimaryDark,
    surface = MeadowDarkGreen,
    onSurface = TextPrimaryDark,
    surfaceVariant = BurrowDirtLight,
    onSurfaceVariant = TextSecondaryDark
)

@Composable
fun WhackAPeakTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GameColorScheme,
        typography = Typography,
        content = content
    )
}

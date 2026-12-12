package com.example.model

/**
 * Controls whether the background sky & weather system advances automatically
 * across all four times of day or remains locked to a manually chosen theme.
 */
enum class WeatherCycleMode(val label: String) {
    AUTO_CYCLE("Auto-Cycle"),
    MANUAL("Manual Override")
}

/**
 * Time-of-day atmospheric themes paired with subtle weather overlay effects.
 */
enum class TimeOfDayTheme(
    val iconEmoji: String,
    val title: String,
    val hudBadgeLabel: String,
    val weatherEffectLabel: String,
    val description: String
) {
    MORNING(
        iconEmoji = "🌅",
        title = "Morning",
        hudBadgeLabel = "Mist",
        weatherEffectLabel = "Morning Mist",
        description = "Soft dawn horizon with drifting meadow mist"
    ),
    NOON(
        iconEmoji = "☀️",
        title = "Noon",
        hudBadgeLabel = "Sun",
        weatherEffectLabel = "Noon Sunbeams",
        description = "Bright cerulean sky with subtle golden sunbeams"
    ),
    SUNSET(
        iconEmoji = "🌧️",
        title = "Sunset",
        hudBadgeLabel = "Rain",
        weatherEffectLabel = "Dusk Light Rain",
        description = "Apricot-twilight sky with gentle falling rain"
    ),
    MOONLIGHT(
        iconEmoji = "🌙",
        title = "Moonlight",
        hudBadgeLabel = "Night",
        weatherEffectLabel = "Firefly Night",
        description = "Starlit moonlight with glowing drifting fireflies"
    );

    fun next(): TimeOfDayTheme {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

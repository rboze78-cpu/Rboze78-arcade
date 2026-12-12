package com.example.model

import kotlin.math.ceil

enum class ObstacleType(
    val title: String,
    val icon: String,
    val whackPrompt: String,
    val blockedLabel: String
) {
    MUD_BOULDER(
        title = "Mud Boulder",
        icon = "🪨",
        whackPrompt = "WHACK!",
        blockedLabel = "BURIED"
    ),
    BRAMBLE_THORNS(
        title = "Bramble Trap",
        icon = "🌿",
        whackPrompt = "WHACK!",
        blockedLabel = "TANGLED"
    ),
    BURROW_CRATE(
        title = "Burrow Crate",
        icon = "📦",
        whackPrompt = "SMASH!",
        blockedLabel = "BLOCKED"
    )
}

enum class ObstaclePhase {
    /** Appears on top of a tableau card and must be whacked within 3 seconds to clear. */
    WARNING_WHACKABLE,

    /** Missed the 3-second window: covers and blocks the underlying card for 5 seconds. */
    BLOCKING_CARD
}

object ObstacleCardConfig {
    const val WHACK_WINDOW_MS: Long = 3_000L
    const val BLOCK_DURATION_MS: Long = 5_000L
    const val TICK_INTERVAL_MS: Long = 100L
    const val CLEAR_BONUS_POINTS: Int = 150
}

data class ActiveObstacleCard(
    val id: Long,
    val targetCardId: Int,
    val targetTableauIndex: Int,
    val type: ObstacleType,
    val phase: ObstaclePhase = ObstaclePhase.WARNING_WHACKABLE,
    val totalPhaseDurationMs: Long = ObstacleCardConfig.WHACK_WINDOW_MS,
    val remainingMs: Long = ObstacleCardConfig.WHACK_WINDOW_MS
) {
    val isWhackable: Boolean
        get() = phase == ObstaclePhase.WARNING_WHACKABLE

    val isBlocking: Boolean
        get() = phase == ObstaclePhase.BLOCKING_CARD

    val progressFraction: Float
        get() = (remainingMs.toFloat() / totalPhaseDurationMs.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)

    val remainingSecondsCeil: Int
        get() = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
}

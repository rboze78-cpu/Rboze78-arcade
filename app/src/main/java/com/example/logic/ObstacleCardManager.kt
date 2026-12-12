package com.example.logic

import com.example.model.ActiveObstacleCard
import com.example.model.Difficulty
import com.example.model.GameCard
import com.example.model.GameMode
import com.example.model.ObstacleCardConfig
import com.example.model.ObstaclePhase
import com.example.model.ObstacleType
import kotlin.random.Random

data class ObstacleTickResult(
    val updatedObstacles: List<ActiveObstacleCard>,
    val newlyBlocked: List<ActiveObstacleCard>,
    val unblocked: List<ActiveObstacleCard>
)

sealed class ObstacleWhackOutcome {
    data class Cleared(
        val clearedObstacle: ActiveObstacleCard,
        val remainingObstacles: List<ActiveObstacleCard>
    ) : ObstacleWhackOutcome()

    data class Blocked(
        val blockingObstacle: ActiveObstacleCard
    ) : ObstacleWhackOutcome()

    data object NoObstacle : ObstacleWhackOutcome()
}

/**
 * Pure gameplay logic manager for random tableau 'Obstacle' cards:
 * - Spawns on top of an exposed, playable tableau card.
 * - Gives the player 3 seconds to click/whack it to clear.
 * - If missed, transitions into a 5-second blocking cover over the underlying card.
 */
object ObstacleCardManager {

    fun maxConcurrentObstacles(difficulty: Difficulty, gameMode: GameMode): Int {
        return when {
            difficulty == Difficulty.HARD || gameMode == GameMode.BURROW_BLAST -> 2
            else -> 1
        }
    }

    fun initialSpawnDelayMs(
        difficulty: Difficulty,
        random: Random = Random.Default
    ): Long {
        return when (difficulty) {
            Difficulty.EASY -> random.nextLong(7_000L, 10_000L)
            Difficulty.MEDIUM -> random.nextLong(5_000L, 8_000L)
            Difficulty.HARD -> random.nextLong(4_000L, 6_500L)
        }
    }

    fun nextSpawnDelayMs(
        difficulty: Difficulty,
        gameMode: GameMode,
        random: Random = Random.Default
    ): Long {
        val baseRange = when (difficulty) {
            Difficulty.EASY -> 11_000L to 15_000L
            Difficulty.MEDIUM -> 8_000L to 12_000L
            Difficulty.HARD -> 6_000L to 9_500L
        }
        val modeFactor = when (gameMode) {
            GameMode.ARCADE_RUSH, GameMode.BURROW_BLAST -> 0.85
            else -> 1.0
        }
        val minMs = (baseRange.first * modeFactor).toLong().coerceAtLeast(4_000L)
        val maxMs = (baseRange.second * modeFactor).toLong().coerceAtLeast(minMs + 1_000L)
        return random.nextLong(minMs, maxMs)
    }

    /**
     * Picks a random eligible exposed tableau card that is not removed, not boss-locked,
     * and does not already have an active obstacle.
     */
    fun pickSpawnTarget(
        tableau: List<GameCard>,
        activeObstacles: List<ActiveObstacleCard>,
        random: Random = Random.Default
    ): Pair<Int, GameCard>? {
        val occupiedCardIds = activeObstacles.map { it.targetCardId }.toSet()
        val eligibleIndices = tableau.indices.filter { index ->
            val card = tableau[index]
            !card.isRemoved &&
                !card.isLockedByBoss &&
                TriPeaksEngine.isCardExposed(index, tableau) &&
                card.id !in occupiedCardIds
        }
        if (eligibleIndices.isEmpty()) return null
        val chosenIndex = eligibleIndices[random.nextInt(eligibleIndices.size)]
        return chosenIndex to tableau[chosenIndex]
    }

    fun createObstacle(
        id: Long,
        tableauIndex: Int,
        cardId: Int,
        type: ObstacleType = ObstacleType.entries.random()
    ): ActiveObstacleCard {
        return ActiveObstacleCard(
            id = id,
            targetCardId = cardId,
            targetTableauIndex = tableauIndex,
            type = type,
            phase = ObstaclePhase.WARNING_WHACKABLE,
            totalPhaseDurationMs = ObstacleCardConfig.WHACK_WINDOW_MS,
            remainingMs = ObstacleCardConfig.WHACK_WINDOW_MS
        )
    }

    /**
     * Advances all active obstacle timers by [deltaMs]:
     * - Drops obstacles whose underlying card has been cleared/removed.
     * - Transitions expired WARNING_WHACKABLE (3s) obstacles into BLOCKING_CARD (5s).
     * - Clears expired BLOCKING_CARD (5s) obstacles so the underlying card becomes playable again.
     */
    fun tickObstacles(
        activeObstacles: List<ActiveObstacleCard>,
        tableau: List<GameCard>,
        deltaMs: Long
    ): ObstacleTickResult {
        if (activeObstacles.isEmpty() || deltaMs <= 0L) {
            return ObstacleTickResult(
                updatedObstacles = activeObstacles,
                newlyBlocked = emptyList(),
                unblocked = emptyList()
            )
        }

        val removedCardIds = tableau.asSequence()
            .filter { it.isRemoved }
            .map { it.id }
            .toSet()

        val updated = mutableListOf<ActiveObstacleCard>()
        val newlyBlocked = mutableListOf<ActiveObstacleCard>()
        val unblocked = mutableListOf<ActiveObstacleCard>()

        for (obstacle in activeObstacles) {
            if (obstacle.targetCardId in removedCardIds) {
                continue
            }
            val nextRemaining = obstacle.remainingMs - deltaMs
            when (obstacle.phase) {
                ObstaclePhase.WARNING_WHACKABLE -> {
                    if (nextRemaining <= 0L) {
                        val blockedObstacle = obstacle.copy(
                            phase = ObstaclePhase.BLOCKING_CARD,
                            totalPhaseDurationMs = ObstacleCardConfig.BLOCK_DURATION_MS,
                            remainingMs = ObstacleCardConfig.BLOCK_DURATION_MS
                        )
                        updated.add(blockedObstacle)
                        newlyBlocked.add(blockedObstacle)
                    } else {
                        updated.add(obstacle.copy(remainingMs = nextRemaining))
                    }
                }
                ObstaclePhase.BLOCKING_CARD -> {
                    if (nextRemaining <= 0L) {
                        unblocked.add(obstacle)
                    } else {
                        updated.add(obstacle.copy(remainingMs = nextRemaining))
                    }
                }
            }
        }

        return ObstacleTickResult(
            updatedObstacles = updated,
            newlyBlocked = newlyBlocked,
            unblocked = unblocked
        )
    }

    /**
     * Handles a player clicking/whacking either an obstacle directly or its underlying card.
     */
    fun whackByCardId(
        activeObstacles: List<ActiveObstacleCard>,
        targetCardId: Int
    ): ObstacleWhackOutcome {
        val obstacle = activeObstacles.firstOrNull { it.targetCardId == targetCardId }
            ?: return ObstacleWhackOutcome.NoObstacle
        return when (obstacle.phase) {
            ObstaclePhase.WARNING_WHACKABLE -> ObstacleWhackOutcome.Cleared(
                clearedObstacle = obstacle,
                remainingObstacles = activeObstacles.filterNot { it.id == obstacle.id }
            )
            ObstaclePhase.BLOCKING_CARD -> ObstacleWhackOutcome.Blocked(obstacle)
        }
    }

    fun whackByObstacleId(
        activeObstacles: List<ActiveObstacleCard>,
        obstacleId: Long
    ): ObstacleWhackOutcome {
        val obstacle = activeObstacles.firstOrNull { it.id == obstacleId }
            ?: return ObstacleWhackOutcome.NoObstacle
        return when (obstacle.phase) {
            ObstaclePhase.WARNING_WHACKABLE -> ObstacleWhackOutcome.Cleared(
                clearedObstacle = obstacle,
                remainingObstacles = activeObstacles.filterNot { it.id == obstacle.id }
            )
            ObstaclePhase.BLOCKING_CARD -> ObstacleWhackOutcome.Blocked(obstacle)
        }
    }

    fun isCardBlocked(
        activeObstacles: List<ActiveObstacleCard>,
        cardId: Int
    ): Boolean {
        return activeObstacles.any { it.targetCardId == cardId && it.isBlocking }
    }

    fun hasAnyObstacle(
        activeObstacles: List<ActiveObstacleCard>,
        cardId: Int
    ): Boolean {
        return activeObstacles.any { it.targetCardId == cardId }
    }
}

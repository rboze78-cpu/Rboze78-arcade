package com.example.model

import kotlin.math.roundToInt

/**
 * Performance tier badge assigned at the end of a round in the Game Session Report.
 */
enum class PerformanceGrade(
    val letter: String,
    val label: String,
    val badgeColorHex: Long,
    val emoji: String
) {
    S("S", "Grandmaster Precision", 0xFFFFD700, "👑"),
    A("A", "Sharpshooter", 0xFF00E676, "🌟"),
    B("B", "Solid Burrower", 0xFF40C4FF, "⚡"),
    C("C", "Rookie Digger", 0xFFFFB74D, "🔨"),
    D("D", "Warm-Up Run", 0xFFFF8A65, "🌱")
}

/**
 * Mutable per-round telemetry accumulator used by GameViewModel during live gameplay.
 */
data class GameSessionTracker(
    val roundStartTimestampMs: Long = 0L,
    val firstActionTimestampMs: Long = 0L,
    val validWhackActions: Int = 0,
    val misWhackAttempts: Int = 0,
    val lockedDeflections: Int = 0,
    val totalMolesCleared: Int = 0,
    val streakWhacks: Int = 0,
    val stockDraws: Int = 0,
    val jokersOrWildsUsed: Int = 0,
    val bombsDetonated: Int = 0,
    val totalWeightedMultiplier: Int = 0,
    val whackTimestampsMs: List<Long> = emptyList()
)

/**
 * Complete post-round analytical report detailing accuracy percentage,
 * average whacking speed, and total combo efficiency.
 */
data class GameSessionReport(
    val isVictory: Boolean,
    val gameMode: GameMode,
    val difficulty: Difficulty,
    val score: Int,
    val highScore: Int,
    val molesWhacked: Int,
    val validWhackActions: Int,
    val misWhackAttempts: Int,
    val totalAttempts: Int,
    val accuracyPercentage: Float,
    val roundDurationSeconds: Float,
    val averageWhackSpeedSeconds: Float,
    val fastestWhackIntervalSeconds: Float?,
    val whacksPerMinute: Float,
    val maxStreak: Int,
    val streakWhacks: Int,
    val comboEfficiencyPercentage: Float,
    val stockDraws: Int,
    val peaksCleared: Int,
    val bombsDetonated: Int,
    val jokersUsed: Int,
    val grade: PerformanceGrade,
    val coachingInsight: String
)

object SessionReportCalculator {

    fun buildReport(
        tracker: GameSessionTracker,
        isVictory: Boolean,
        gameMode: GameMode,
        difficulty: Difficulty,
        score: Int,
        highScore: Int,
        molesWhacked: Int,
        maxStreak: Int,
        peaksCleared: Int,
        timeRemainingSec: Int,
        completedAtMs: Long = System.currentTimeMillis()
    ): GameSessionReport {
        val validActions = tracker.validWhackActions.coerceAtLeast(0)
        val misWhacks = tracker.misWhackAttempts.coerceAtLeast(0)
        val totalAttempts = validActions + misWhacks

        val accuracyPct = if (totalAttempts <= 0) {
            0f
        } else {
            ((validActions.toFloat() / totalAttempts.toFloat()) * 100f).coerceIn(0f, 100f)
        }

        // Compute round elapsed seconds using both countdown delta and wall clock safely
        val timerElapsedSec = (difficulty.timeLimitSec - timeRemainingSec).coerceAtLeast(0).toFloat()
        val wallAnchor = when {
            tracker.firstActionTimestampMs > 0L -> tracker.firstActionTimestampMs
            tracker.roundStartTimestampMs > 0L -> tracker.roundStartTimestampMs
            else -> completedAtMs
        }
        val wallElapsedSec = ((completedAtMs - wallAnchor).coerceAtLeast(0L) / 1000f)
        val roundDurationSec = maxOf(timerElapsedSec, wallElapsedSec, 1f)

        // Average whacking speed: mean interval between successive whacks when >= 2 whacks occurred,
        // otherwise active round duration divided by valid whack count.
        val intervalsMs = if (tracker.whackTimestampsMs.size >= 2) {
            tracker.whackTimestampsMs.zipWithNext { a, b -> (b - a).coerceAtLeast(10L) }
        } else {
            emptyList()
        }
        val fastestIntervalSec = intervalsMs.minOrNull()?.let { it / 1000f }

        val effectiveActions = maxOf(validActions, if (molesWhacked > 0) 1 else 0)
        val avgSpeedSec = when {
            effectiveActions <= 0 -> 0f
            intervalsMs.isNotEmpty() && intervalsMs.sum() >= 250L -> {
                val meanIntervalSec = intervalsMs.average().toFloat() / 1000f
                maxOf(meanIntervalSec, timerElapsedSec / effectiveActions)
            }
            else -> roundDurationSec / effectiveActions.toFloat()
        }

        val whacksPerMinute = if (molesWhacked <= 0) {
            0f
        } else {
            (molesWhacked.toFloat() / (roundDurationSec / 60f)).coerceIn(0f, 360f)
        }

        // Combo efficiency: blends chain continuation share (whacks at streak >= 2 over chain opportunities)
        // with peak streak ceiling attainment (up to 10x cap).
        val comboEfficiencyPct = if (validActions <= 0) {
            0f
        } else {
            val chainOpportunities = (validActions - 1).coerceAtLeast(1)
            val chainShare = (tracker.streakWhacks.toFloat() / chainOpportunities.toFloat()).coerceIn(0f, 1f)
            val peakStreakFactor = (maxStreak.coerceIn(0, 10).toFloat() / 10f)
            val efficiency = if (validActions == 1) {
                peakStreakFactor * 100f
            } else {
                ((chainShare * 0.72f) + (peakStreakFactor * 0.28f)) * 100f
            }
            efficiency.coerceIn(0f, 100f)
        }

        val overallComposite = (accuracyPct * 0.40f) +
            (comboEfficiencyPct * 0.40f) +
            (if (isVictory) 20f else (peaksCleared.coerceIn(0, 3) / 3f) * 14f)

        val grade = when {
            totalAttempts == 0 -> PerformanceGrade.D
            overallComposite >= 86f && accuracyPct >= 90f -> PerformanceGrade.S
            overallComposite >= 72f -> PerformanceGrade.A
            overallComposite >= 54f -> PerformanceGrade.B
            overallComposite >= 35f -> PerformanceGrade.C
            else -> PerformanceGrade.D
        }

        val insight = buildCoachingInsight(
            isVictory = isVictory,
            totalAttempts = totalAttempts,
            accuracyPct = accuracyPct,
            avgSpeedSec = avgSpeedSec,
            comboEfficiencyPct = comboEfficiencyPct,
            stockDraws = tracker.stockDraws,
            maxStreak = maxStreak
        )

        return GameSessionReport(
            isVictory = isVictory,
            gameMode = gameMode,
            difficulty = difficulty,
            score = score,
            highScore = highScore,
            molesWhacked = molesWhacked,
            validWhackActions = validActions,
            misWhackAttempts = misWhacks,
            totalAttempts = totalAttempts,
            accuracyPercentage = (accuracyPct * 10f).roundToInt() / 10f,
            roundDurationSeconds = roundDurationSec,
            averageWhackSpeedSeconds = (avgSpeedSec * 100f).roundToInt() / 100f,
            fastestWhackIntervalSeconds = fastestIntervalSec?.let { (it * 100f).roundToInt() / 100f },
            whacksPerMinute = (whacksPerMinute * 10f).roundToInt() / 10f,
            maxStreak = maxStreak,
            streakWhacks = tracker.streakWhacks,
            comboEfficiencyPercentage = (comboEfficiencyPct * 10f).roundToInt() / 10f,
            stockDraws = tracker.stockDraws,
            peaksCleared = peaksCleared,
            bombsDetonated = tracker.bombsDetonated,
            jokersUsed = tracker.jokersOrWildsUsed,
            grade = grade,
            coachingInsight = insight
        )
    }

    private fun buildCoachingInsight(
        isVictory: Boolean,
        totalAttempts: Int,
        accuracyPct: Float,
        avgSpeedSec: Float,
        comboEfficiencyPct: Float,
        stockDraws: Int,
        maxStreak: Int
    ): String = when {
        totalAttempts == 0 ->
            "Spot exposed ranks one above or below your Waste card before the clock runs down."
        accuracyPct < 75f ->
            "Slow down half a beat before swinging — scanning ±1 rank avoids helmet bonks and keeps hearts intact."
        comboEfficiencyPct < 45f && stockDraws > 4 ->
            "Look for two-step chains (e.g., 6 → 7 → 6) before drawing from the Stock to boost combo efficiency."
        accuracyPct >= 95f && comboEfficiencyPct >= 75f && isVictory ->
            "Clinical Tri-Peaks mastery! High precision and ${maxStreak}x chaining carried the round."
        avgSpeedSec in 0.1f..2.0f && comboEfficiencyPct >= 60f ->
            "Blistering tempo at ${String.format(java.util.Locale.US, "%.1fs", avgSpeedSec)}/whack — keep extending chains past 5x for huge scores."
        else ->
            "Strong run! Use Bomb Moles and Wild Mallets on bottleneck peaks to stretch your longest combo."
    }
}

package com.example.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Persisted snapshot of the player's all-time personal best benchmarks across runs.
 */
data class PersonalBestSnapshot(
    val bestScore: Int = 0,
    val bestMaxStreak: Int = 0,
    val bestAccuracyPercentage: Float? = null,
    val fastestVictorySeconds: Float? = null,
    val fastestAvgWhackSpeedSeconds: Float? = null,
    val bestComboEfficiencyPercentage: Float? = null,
    val bestMolesWhacked: Int = 0,
    val totalVictories: Int = 0
)

enum class ComparisonOutcome {
    FIRST_RECORD,
    NEW_PERSONAL_BEST,
    TIED_PERSONAL_BEST,
    CHALLENGING_BEST
}

data class RecapMetricComparison(
    val key: String,
    val label: String,
    val icon: String,
    val currentFormatted: String,
    val personalBestFormatted: String,
    val deltaFormatted: String,
    val outcome: ComparisonOutcome,
    val currentProgressRatio: Float,
    val bestProgressRatio: Float
) {
    val isNewRecord: Boolean
        get() = outcome == ComparisonOutcome.NEW_PERSONAL_BEST || outcome == ComparisonOutcome.FIRST_RECORD
}

data class VictoryRecapData(
    val gameMode: GameMode,
    val difficulty: Difficulty,
    val score: Int,
    val previousBestScore: Int,
    val allTimeBestScore: Int,
    val starsEarned: Int,
    val grade: PerformanceGrade,
    val totalVictories: Int,
    val newRecordsCount: Int,
    val scoreComparison: RecapMetricComparison,
    val metricComparisons: List<RecapMetricComparison>,
    val headlineBanner: String,
    val subtitleSummary: String
)

object VictoryRecapCalculator {

    fun buildRecap(
        report: GameSessionReport,
        baseline: PersonalBestSnapshot,
        starsEarned: Int
    ): VictoryRecapData {
        val scoreCmp = compareScore(
            current = report.score,
            priorBest = baseline.bestScore
        )

        val clearTimeCmp = compareLowerIsBetterSeconds(
            key = "clear_time",
            label = "Clear Time",
            icon = "⏱️",
            current = report.roundDurationSeconds.coerceAtLeast(1f),
            priorBest = baseline.fastestVictorySeconds,
            emptyBestLabel = "First Clear",
            decimals = 1
        )

        val streakCmp = compareIntHigherIsBetter(
            key = "max_streak",
            label = "Peak Streak",
            icon = "🔥",
            current = report.maxStreak,
            priorBest = baseline.bestMaxStreak,
            suffix = "x"
        )

        val accuracyCmp = comparePercentageHigherIsBetter(
            key = "accuracy",
            label = "Accuracy",
            icon = "🎯",
            current = report.accuracyPercentage,
            priorBest = baseline.bestAccuracyPercentage
        )

        val avgSpeedCmp = if (report.averageWhackSpeedSeconds > 0f) {
            compareLowerIsBetterSeconds(
                key = "avg_speed",
                label = "Avg Whack Speed",
                icon = "⚡",
                current = report.averageWhackSpeedSeconds,
                priorBest = baseline.fastestAvgWhackSpeedSeconds,
                emptyBestLabel = "First Speed",
                decimals = 2
            )
        } else {
            RecapMetricComparison(
                key = "avg_speed",
                label = "Avg Whack Speed",
                icon = "⚡",
                currentFormatted = "—",
                personalBestFormatted = baseline.fastestAvgWhackSpeedSeconds?.let {
                    String.format(Locale.US, "%.2fs", it)
                } ?: "—",
                deltaFormatted = "NO WHACKS",
                outcome = ComparisonOutcome.CHALLENGING_BEST,
                currentProgressRatio = 0f,
                bestProgressRatio = if (baseline.fastestAvgWhackSpeedSeconds != null) 1f else 0f
            )
        }

        val comboEfficiencyCmp = comparePercentageHigherIsBetter(
            key = "combo_efficiency",
            label = "Combo Efficiency",
            icon = "💥",
            current = report.comboEfficiencyPercentage,
            priorBest = baseline.bestComboEfficiencyPercentage
        )

        val comparisons = listOf(
            clearTimeCmp,
            streakCmp,
            accuracyCmp,
            avgSpeedCmp,
            comboEfficiencyCmp
        )

        val allComparisons = listOf(scoreCmp) + comparisons
        val newRecordsCount = allComparisons.count { it.isNewRecord }
        val updatedBestScore = maxOf(baseline.bestScore, report.score)
        val totalVictoriesAfter = baseline.totalVictories.coerceAtLeast(0) + 1

        val (headline, subtitle) = when {
            newRecordsCount >= 3 -> {
                "🏆 $newRecordsCount NEW PERSONAL BESTS!" to
                    "Unstoppable run! You shattered $newRecordsCount all-time benchmarks in ${report.gameMode.title}."
            }
            newRecordsCount == 2 -> {
                "🔥 2 NEW PERSONAL BESTS!" to
                    "Sharp form! Two all-time career records fell during this victory."
            }
            newRecordsCount == 1 -> {
                "⭐ NEW PERSONAL BEST!" to
                    "You set a brand-new all-time benchmark on the peaks."
            }
            else -> {
                "👑 VICTORY BENCHMARK RECAP" to
                    "Peaks conquered! Compare this round against your all-time personal bests."
            }
        }

        return VictoryRecapData(
            gameMode = report.gameMode,
            difficulty = report.difficulty,
            score = report.score,
            previousBestScore = baseline.bestScore,
            allTimeBestScore = updatedBestScore,
            starsEarned = starsEarned,
            grade = report.grade,
            totalVictories = totalVictoriesAfter,
            newRecordsCount = newRecordsCount,
            scoreComparison = scoreCmp,
            metricComparisons = comparisons,
            headlineBanner = headline,
            subtitleSummary = subtitle
        )
    }

    private fun compareScore(current: Int, priorBest: Int): RecapMetricComparison {
        val currentFmt = formatScore(current)
        val bestFmt = if (priorBest > 0) formatScore(priorBest) else "First Record"

        return when {
            priorBest <= 0 && current > 0 -> RecapMetricComparison(
                key = "score",
                label = "Round Score",
                icon = "🏆",
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "NEW PB SET!",
                outcome = ComparisonOutcome.FIRST_RECORD,
                currentProgressRatio = 1f,
                bestProgressRatio = 0f
            )
            current > priorBest -> {
                val delta = current - priorBest
                val ratio = (priorBest.toFloat() / current.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 0.96f)
                RecapMetricComparison(
                    key = "score",
                    label = "Round Score",
                    icon = "🏆",
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = "+${formatScore(delta)} NEW PB!",
                    outcome = ComparisonOutcome.NEW_PERSONAL_BEST,
                    currentProgressRatio = 1f,
                    bestProgressRatio = ratio
                )
            }
            current == priorBest && current > 0 -> RecapMetricComparison(
                key = "score",
                label = "Round Score",
                icon = "🏆",
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "TIED BEST",
                outcome = ComparisonOutcome.TIED_PERSONAL_BEST,
                currentProgressRatio = 1f,
                bestProgressRatio = 1f
            )
            else -> {
                val gap = (priorBest - current).coerceAtLeast(0)
                val ratio = if (priorBest > 0) {
                    (current.toFloat() / priorBest.toFloat()).coerceIn(0.05f, 0.98f)
                } else 0f
                RecapMetricComparison(
                    key = "score",
                    label = "Round Score",
                    icon = "🏆",
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = if (priorBest > 0) "-${formatScore(gap)} vs PB" else "0",
                    outcome = ComparisonOutcome.CHALLENGING_BEST,
                    currentProgressRatio = ratio,
                    bestProgressRatio = if (priorBest > 0) 1f else 0f
                )
            }
        }
    }

    private fun compareIntHigherIsBetter(
        key: String,
        label: String,
        icon: String,
        current: Int,
        priorBest: Int,
        suffix: String
    ): RecapMetricComparison {
        val currentFmt = "$current$suffix"
        val bestFmt = if (priorBest > 0) "$priorBest$suffix" else "First Record"

        return when {
            priorBest <= 0 && current > 0 -> RecapMetricComparison(
                key = key,
                label = label,
                icon = icon,
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "NEW PB!",
                outcome = ComparisonOutcome.FIRST_RECORD,
                currentProgressRatio = 1f,
                bestProgressRatio = 0f
            )
            current > priorBest -> {
                val diff = current - priorBest
                val bestRatio = (priorBest.toFloat() / current.coerceAtLeast(1).toFloat()).coerceIn(0.1f, 0.96f)
                RecapMetricComparison(
                    key = key,
                    label = label,
                    icon = icon,
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = "+$diff$suffix NEW PB!",
                    outcome = ComparisonOutcome.NEW_PERSONAL_BEST,
                    currentProgressRatio = 1f,
                    bestProgressRatio = bestRatio
                )
            }
            current == priorBest && current > 0 -> RecapMetricComparison(
                key = key,
                label = label,
                icon = icon,
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "TIED PB",
                outcome = ComparisonOutcome.TIED_PERSONAL_BEST,
                currentProgressRatio = 1f,
                bestProgressRatio = 1f
            )
            else -> {
                val gap = (priorBest - current).coerceAtLeast(0)
                val curRatio = if (priorBest > 0) {
                    (current.toFloat() / priorBest.toFloat()).coerceIn(0.05f, 0.98f)
                } else 0f
                RecapMetricComparison(
                    key = key,
                    label = label,
                    icon = icon,
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = if (priorBest > 0) "-$gap$suffix" else "—",
                    outcome = ComparisonOutcome.CHALLENGING_BEST,
                    currentProgressRatio = curRatio,
                    bestProgressRatio = if (priorBest > 0) 1f else 0f
                )
            }
        }
    }

    private fun comparePercentageHigherIsBetter(
        key: String,
        label: String,
        icon: String,
        current: Float,
        priorBest: Float?
    ): RecapMetricComparison {
        val currentRounded = (current * 10f).roundToInt() / 10f
        val currentFmt = String.format(Locale.US, "%.1f%%", currentRounded)
        val bestRounded = priorBest?.let { (it * 10f).roundToInt() / 10f }
        val bestFmt = bestRounded?.let { String.format(Locale.US, "%.1f%%", it) } ?: "First Record"

        return when {
            bestRounded == null -> RecapMetricComparison(
                key = key,
                label = label,
                icon = icon,
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "NEW PB!",
                outcome = ComparisonOutcome.FIRST_RECORD,
                currentProgressRatio = (currentRounded / 100f).coerceIn(0.08f, 1f),
                bestProgressRatio = 0f
            )
            currentRounded > bestRounded + 0.05f -> {
                val delta = currentRounded - bestRounded
                RecapMetricComparison(
                    key = key,
                    label = label,
                    icon = icon,
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = String.format(Locale.US, "+%.1f%% PB!", delta),
                    outcome = ComparisonOutcome.NEW_PERSONAL_BEST,
                    currentProgressRatio = (currentRounded / 100f).coerceIn(0.1f, 1f),
                    bestProgressRatio = (bestRounded / 100f).coerceIn(0.05f, 1f)
                )
            }
            abs(currentRounded - bestRounded) <= 0.05f -> RecapMetricComparison(
                key = key,
                label = label,
                icon = icon,
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "TIED PB",
                outcome = ComparisonOutcome.TIED_PERSONAL_BEST,
                currentProgressRatio = (currentRounded / 100f).coerceIn(0.1f, 1f),
                bestProgressRatio = (bestRounded / 100f).coerceIn(0.1f, 1f)
            )
            else -> {
                val gap = bestRounded - currentRounded
                RecapMetricComparison(
                    key = key,
                    label = label,
                    icon = icon,
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = String.format(Locale.US, "-%.1f%%", gap),
                    outcome = ComparisonOutcome.CHALLENGING_BEST,
                    currentProgressRatio = (currentRounded / 100f).coerceIn(0.05f, 1f),
                    bestProgressRatio = (bestRounded / 100f).coerceIn(0.1f, 1f)
                )
            }
        }
    }

    private fun compareLowerIsBetterSeconds(
        key: String,
        label: String,
        icon: String,
        current: Float,
        priorBest: Float?,
        emptyBestLabel: String,
        decimals: Int
    ): RecapMetricComparison {
        val factor = if (decimals == 2) 100f else 10f
        val curRounded = (current * factor).roundToInt() / factor
        val bestRounded = priorBest?.let { (it * factor).roundToInt() / factor }
        val fmtPattern = if (decimals == 2) "%.2fs" else "%.1fs"
        val tolerance = if (decimals == 2) 0.015f else 0.05f

        val currentFmt = String.format(Locale.US, fmtPattern, curRounded)
        val bestFmt = bestRounded?.let { String.format(Locale.US, fmtPattern, it) } ?: emptyBestLabel

        return when {
            bestRounded == null -> RecapMetricComparison(
                key = key,
                label = label,
                icon = icon,
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "NEW PB!",
                outcome = ComparisonOutcome.FIRST_RECORD,
                currentProgressRatio = 1f,
                bestProgressRatio = 0f
            )
            curRounded < bestRounded - tolerance -> {
                val fasterBy = bestRounded - curRounded
                val bestSpeedRatio = (curRounded / bestRounded.coerceAtLeast(0.1f)).coerceIn(0.15f, 0.96f)
                RecapMetricComparison(
                    key = key,
                    label = label,
                    icon = icon,
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = "-" + String.format(Locale.US, fmtPattern, fasterBy) + " FASTER!",
                    outcome = ComparisonOutcome.NEW_PERSONAL_BEST,
                    currentProgressRatio = 1f,
                    bestProgressRatio = bestSpeedRatio
                )
            }
            abs(curRounded - bestRounded) <= tolerance -> RecapMetricComparison(
                key = key,
                label = label,
                icon = icon,
                currentFormatted = currentFmt,
                personalBestFormatted = bestFmt,
                deltaFormatted = "TIED PB",
                outcome = ComparisonOutcome.TIED_PERSONAL_BEST,
                currentProgressRatio = 1f,
                bestProgressRatio = 1f
            )
            else -> {
                val slowerBy = curRounded - bestRounded
                val curSpeedRatio = (bestRounded / curRounded.coerceAtLeast(0.1f)).coerceIn(0.15f, 0.96f)
                RecapMetricComparison(
                    key = key,
                    label = label,
                    icon = icon,
                    currentFormatted = currentFmt,
                    personalBestFormatted = bestFmt,
                    deltaFormatted = "+" + String.format(Locale.US, fmtPattern, slowerBy),
                    outcome = ComparisonOutcome.CHALLENGING_BEST,
                    currentProgressRatio = curSpeedRatio,
                    bestProgressRatio = 1f
                )
            }
        }
    }

    private fun formatScore(value: Int): String =
        String.format(Locale.US, "%,d", value)
}

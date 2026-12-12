package com.example.data

import android.content.Context
import com.example.model.GameSessionReport
import com.example.model.PersonalBestSnapshot

/**
 * Persists all-time personal best benchmarks (score, streak, accuracy, fastest victory clear time,
 * fastest average whack speed, and combo efficiency) independently of mid-round mutations so
 * end-of-round Victory Recap comparisons stay exact.
 */
class PersonalBestManager(context: Context) {

    private val appContext = context.applicationContext ?: context
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "whack_a_peak_personal_bests"
        private const val KEY_BEST_SCORE = "pb_best_score"
        private const val KEY_BEST_MAX_STREAK = "pb_best_max_streak"
        private const val KEY_BEST_ACCURACY_PCT = "pb_best_accuracy_pct"
        private const val KEY_FASTEST_VICTORY_SEC = "pb_fastest_victory_sec"
        private const val KEY_FASTEST_AVG_SPEED_SEC = "pb_fastest_avg_speed_sec"
        private const val KEY_BEST_COMBO_EFFICIENCY_PCT = "pb_best_combo_efficiency_pct"
        private const val KEY_BEST_MOLES_WHACKED = "pb_best_moles_whacked"
        private const val KEY_TOTAL_VICTORIES = "pb_total_victories"
        private const val UNSET_FLOAT = -1f
    }

    fun getSnapshot(
        fallbackHighScore: Int = 0,
        fallbackMaxStreak: Int = 0,
        fallbackBestMoles: Int = 0
    ): PersonalBestSnapshot {
        val storedScore = prefs.getInt(KEY_BEST_SCORE, 0).coerceAtLeast(0)
        val storedStreak = prefs.getInt(KEY_BEST_MAX_STREAK, 0).coerceAtLeast(0)
        val storedAccuracy = prefs.getFloat(KEY_BEST_ACCURACY_PCT, UNSET_FLOAT).takeIf { it >= 0f }
        val storedFastestVictory = prefs.getFloat(KEY_FASTEST_VICTORY_SEC, UNSET_FLOAT).takeIf { it > 0f }
        val storedFastestSpeed = prefs.getFloat(KEY_FASTEST_AVG_SPEED_SEC, UNSET_FLOAT).takeIf { it > 0f }
        val storedComboEff = prefs.getFloat(KEY_BEST_COMBO_EFFICIENCY_PCT, UNSET_FLOAT).takeIf { it >= 0f }
        val storedMoles = prefs.getInt(KEY_BEST_MOLES_WHACKED, 0).coerceAtLeast(0)
        val storedVictories = prefs.getInt(KEY_TOTAL_VICTORIES, 0).coerceAtLeast(0)

        return PersonalBestSnapshot(
            bestScore = maxOf(storedScore, fallbackHighScore.coerceAtLeast(0)),
            bestMaxStreak = maxOf(storedStreak, fallbackMaxStreak.coerceAtLeast(0)),
            bestAccuracyPercentage = storedAccuracy,
            fastestVictorySeconds = storedFastestVictory,
            fastestAvgWhackSpeedSeconds = storedFastestSpeed,
            bestComboEfficiencyPercentage = storedComboEff,
            bestMolesWhacked = maxOf(storedMoles, fallbackBestMoles.coerceAtLeast(0)),
            totalVictories = storedVictories
        )
    }

    fun recordCompletedRound(
        report: GameSessionReport,
        enteringBaseline: PersonalBestSnapshot = getSnapshot()
    ): PersonalBestSnapshot {
        val updatedScore = maxOf(enteringBaseline.bestScore, report.score.coerceAtLeast(0))
        val updatedStreak = maxOf(enteringBaseline.bestMaxStreak, report.maxStreak.coerceAtLeast(0))
        val updatedMoles = maxOf(enteringBaseline.bestMolesWhacked, report.molesWhacked.coerceAtLeast(0))

        val updatedAccuracy = if (report.totalAttempts > 0) {
            maxOf(enteringBaseline.bestAccuracyPercentage ?: 0f, report.accuracyPercentage.coerceIn(0f, 100f))
        } else {
            enteringBaseline.bestAccuracyPercentage
        }

        val updatedComboEfficiency = if (report.validWhackActions > 0) {
            maxOf(
                enteringBaseline.bestComboEfficiencyPercentage ?: 0f,
                report.comboEfficiencyPercentage.coerceIn(0f, 100f)
            )
        } else {
            enteringBaseline.bestComboEfficiencyPercentage
        }

        val updatedFastestSpeed = if (report.averageWhackSpeedSeconds > 0f && report.validWhackActions > 0) {
            enteringBaseline.fastestAvgWhackSpeedSeconds?.let {
                minOf(it, report.averageWhackSpeedSeconds)
            } ?: report.averageWhackSpeedSeconds
        } else {
            enteringBaseline.fastestAvgWhackSpeedSeconds
        }

        val updatedFastestVictory = if (report.isVictory) {
            val roundDuration = report.roundDurationSeconds.coerceAtLeast(1f)
            enteringBaseline.fastestVictorySeconds?.let {
                minOf(it, roundDuration)
            } ?: roundDuration
        } else {
            enteringBaseline.fastestVictorySeconds
        }

        val updatedTotalVictories = if (report.isVictory) {
            enteringBaseline.totalVictories.coerceAtLeast(0) + 1
        } else {
            enteringBaseline.totalVictories.coerceAtLeast(0)
        }

        val editor = prefs.edit()
            .putInt(KEY_BEST_SCORE, updatedScore)
            .putInt(KEY_BEST_MAX_STREAK, updatedStreak)
            .putInt(KEY_BEST_MOLES_WHACKED, updatedMoles)
            .putInt(KEY_TOTAL_VICTORIES, updatedTotalVictories)

        if (updatedAccuracy != null) {
            editor.putFloat(KEY_BEST_ACCURACY_PCT, updatedAccuracy)
        }
        if (updatedComboEfficiency != null) {
            editor.putFloat(KEY_BEST_COMBO_EFFICIENCY_PCT, updatedComboEfficiency)
        }
        if (updatedFastestSpeed != null) {
            editor.putFloat(KEY_FASTEST_AVG_SPEED_SEC, updatedFastestSpeed)
        }
        if (updatedFastestVictory != null) {
            editor.putFloat(KEY_FASTEST_VICTORY_SEC, updatedFastestVictory)
        }
        editor.apply()

        return PersonalBestSnapshot(
            bestScore = updatedScore,
            bestMaxStreak = updatedStreak,
            bestAccuracyPercentage = updatedAccuracy,
            fastestVictorySeconds = updatedFastestVictory,
            fastestAvgWhackSpeedSeconds = updatedFastestSpeed,
            bestComboEfficiencyPercentage = updatedComboEfficiency,
            bestMolesWhacked = updatedMoles,
            totalVictories = updatedTotalVictories
        )
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
    }
}

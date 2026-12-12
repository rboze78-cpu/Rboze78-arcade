package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticIntensity(
    val label: String,
    val scaleFactor: Float,
    val icon: String,
    val description: String
) {
    LIGHT("Gentle", 0.5f, "🪶", "Soft, subtle pulses"),
    MEDIUM("Standard", 1.0f, "⚡", "Crisp arcade feel"),
    STRONG("Heavy", 1.5f, "💥", "Maximum tactile impact");

    internal val primitiveScale: Float
        get() = when (this) {
            LIGHT -> 0.30f
            MEDIUM -> 0.58f
            STRONG -> 0.95f
        }

    internal val amplitudeScale: Float
        get() = when (this) {
            LIGHT -> 0.35f
            MEDIUM -> 0.65f
            STRONG -> 1.00f
        }

    internal val durationScale: Float
        get() = when (this) {
            LIGHT -> 0.72f
            MEDIUM -> 0.90f
            STRONG -> 1.15f
        }
}

enum class HapticPattern(
    val priority: Int,
    val minCooldownMs: Long
) {
    CARD_PRESS(priority = 1, minCooldownMs = 20L),
    CARD_FLIP(priority = 1, minCooldownMs = 25L),
    STOCK_DRAW(priority = 1, minCooldownMs = 22L),
    SOFT_REJECT(priority = 1, minCooldownMs = 35L),

    CARD_SELECT(priority = 2, minCooldownMs = 22L),
    STOCK_REDEAL(priority = 2, minCooldownMs = 40L),
    CARD_DEFLECT(priority = 2, minCooldownMs = 35L),
    POWERUP_PEEK(priority = 2, minCooldownMs = 35L),
    POWERUP_UNDO(priority = 2, minCooldownMs = 35L),
    POWERUP_HINT(priority = 2, minCooldownMs = 35L),
    WHACK(priority = 2, minCooldownMs = 20L),
    STREAK(priority = 2, minCooldownMs = 20L),

    POWERUP_WILD(priority = 3, minCooldownMs = 40L),
    GOLDEN_MOLE(priority = 3, minCooldownMs = 35L),
    JOKER_WILD(priority = 3, minCooldownMs = 35L),
    BOSS_STUN(priority = 3, minCooldownMs = 50L),
    HEART_LOST(priority = 3, minCooldownMs = 45L),

    EXPLOSION(priority = 4, minCooldownMs = 60L),
    PEAK(priority = 4, minCooldownMs = 60L),
    VICTORY(priority = 4, minCooldownMs = 80L)
}

class HapticManager(
    private val context: Context,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    var isHapticsEnabled = true
    var hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM

    var lastTriggeredPattern: HapticPattern? = null
        private set

    var triggeredPatternCount: Int = 0
        private set

    private val _patternHistory = mutableListOf<HapticPattern>()
    val patternHistory: List<HapticPattern>
        get() = _patternHistory.toList()

    private var lastHardwareDispatchedAtMs: Long = 0L
    private var lastHardwarePriority: Int = 0
    private var lastHardwarePattern: HapticPattern? = null
    private var activeHardwareHoldMs: Long = 0L

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private enum class AbstractPrimitive {
        LOW_TICK,
        TICK,
        CLICK,
        QUICK_RISE,
        SLOW_RISE,
        QUICK_FALL,
        THUD,
        SPIN
    }

    private data class PrimitiveStep(
        val primitive: AbstractPrimitive,
        val baseScale: Float,
        val delayMs: Int = 0
    )

    fun clearHistoryForTesting() {
        _patternHistory.clear()
        lastTriggeredPattern = null
        triggeredPatternCount = 0
        lastHardwareDispatchedAtMs = 0L
        lastHardwarePriority = 0
        lastHardwarePattern = null
        activeHardwareHoldMs = 0L
    }

    fun scaledAmplitude(baseAmplitude: Int): Int {
        if (baseAmplitude <= 0) return 0
        return (baseAmplitude * hapticIntensity.amplitudeScale).toInt().coerceIn(1, 255)
    }

    fun scaledPrimitive(baseScale: Float): Float {
        return (baseScale * hapticIntensity.primitiveScale).coerceIn(0.12f, 1.0f)
    }

    fun scaledDurationMs(baseDurationMs: Long, minDurationMs: Long = 10L): Long {
        if (baseDurationMs <= 0L) return 0L
        return (baseDurationMs * hapticIntensity.durationScale).toLong().coerceAtLeast(minDurationMs)
    }

    private inline fun dispatchPattern(pattern: HapticPattern, block: (Vibrator) -> Unit) {
        if (!isHapticsEnabled) return

        lastTriggeredPattern = pattern
        triggeredPatternCount++
        _patternHistory.add(pattern)
        if (_patternHistory.size > 60) {
            _patternHistory.removeAt(0)
        }

        val activeVibrator = vibrator ?: return
        try {
            if (!activeVibrator.hasVibrator()) return
        } catch (_: RuntimeException) {
            return
        }

        val now = clockMs()
        val elapsed = now - lastHardwareDispatchedAtMs
        if (elapsed in 0 until activeHardwareHoldMs && pattern.priority < lastHardwarePriority) {
            return
        }
        if (elapsed in 0 until pattern.minCooldownMs &&
            pattern.priority == lastHardwarePriority &&
            pattern == lastHardwarePattern
        ) {
            return
        }

        lastHardwareDispatchedAtMs = now
        lastHardwarePriority = pattern.priority
        lastHardwarePattern = pattern
        activeHardwareHoldMs = pattern.minCooldownMs

        try {
            block(activeVibrator)
        } catch (_: SecurityException) {
        } catch (_: RuntimeException) {
        }
    }

    private fun resolvePrimitiveId(primitive: AbstractPrimitive): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return when (primitive) {
            AbstractPrimitive.LOW_TICK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK
            } else {
                VibrationEffect.Composition.PRIMITIVE_TICK
            }
            AbstractPrimitive.TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
            AbstractPrimitive.CLICK -> VibrationEffect.Composition.PRIMITIVE_CLICK
            AbstractPrimitive.QUICK_RISE -> VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
            AbstractPrimitive.SLOW_RISE -> VibrationEffect.Composition.PRIMITIVE_SLOW_RISE
            AbstractPrimitive.QUICK_FALL -> VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
            AbstractPrimitive.THUD -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibrationEffect.Composition.PRIMITIVE_THUD
            } else {
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
            }
            AbstractPrimitive.SPIN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibrationEffect.Composition.PRIMITIVE_SPIN
            } else {
                VibrationEffect.Composition.PRIMITIVE_TICK
            }
        }
    }

    private fun tryVibratePrimitives(vibrator: Vibrator, steps: List<PrimitiveStep>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || steps.isEmpty()) return false
        val resolvedIds = steps.map { resolvePrimitiveId(it.primitive) ?: return false }
        val uniqueIds = resolvedIds.distinct().toIntArray()
        val supported = try {
            vibrator.areAllPrimitivesSupported(*uniqueIds)
        } catch (_: RuntimeException) {
            false
        }
        if (!supported) return false

        val composition = VibrationEffect.startComposition()
        steps.forEachIndexed { index, step ->
            composition.addPrimitive(resolvedIds[index], scaledPrimitive(step.baseScale), step.delayMs)
        }
        vibrator.vibrate(composition.compose())
        return true
    }

    private fun vibrateOneShotCompat(
        vibrator: Vibrator,
        baseDurationMs: Long,
        baseAmplitude: Int,
        predefinedApi29Fallback: Int
    ) {
        val dur = scaledDurationMs(baseDurationMs, minDurationMs = 10L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createOneShot(dur, scaledAmplitude(baseAmplitude)))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(predefinedApi29Fallback))
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(dur, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(dur)
        }
    }

    private fun vibrateWaveformCompat(
        vibrator: Vibrator,
        baseTimings: LongArray,
        baseAmplitudes: IntArray,
        predefinedApi29Fallback: Int
    ) {
        val timings = LongArray(baseTimings.size) { index ->
            val raw = baseTimings[index]
            when {
                raw <= 0L -> 0L
                index % 2 == 0 -> raw // Keep inter-pulse gaps tight & rhythmic
                else -> scaledDurationMs(raw, minDurationMs = 10L)
            }
        }
        val amplitudes = IntArray(baseAmplitudes.size) { index ->
            scaledAmplitude(baseAmplitudes[index])
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && timings.size <= 3) {
                vibrator.vibrate(VibrationEffect.createPredefined(predefinedApi29Fallback))
            } else {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings.sum().coerceAtLeast(25L))
        }
    }

    fun testHaptic(intensity: HapticIntensity = hapticIntensity) {
        if (!isHapticsEnabled) return
        val current = hapticIntensity
        hapticIntensity = intensity
        lastHardwareDispatchedAtMs = 0L
        activeHardwareHoldMs = 0L
        try {
            vibrateWhack()
        } finally {
            hapticIntensity = current
        }
    }

    // --- Card Interactions ---

    fun vibrateCardPress() {
        dispatchPattern(HapticPattern.CARD_PRESS) { activeVibrator ->
            if (!tryVibratePrimitives(activeVibrator, listOf(PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.45f)))) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                vibrateOneShotCompat(activeVibrator, 12L, 75, fallback)
            }
        }
    }

    fun vibrateCardSelect() {
        dispatchPattern(HapticPattern.CARD_SELECT) { activeVibrator ->
            if (!tryVibratePrimitives(activeVibrator, listOf(PrimitiveStep(AbstractPrimitive.TICK, 0.55f)))) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_CLICK
                } else 0
                vibrateOneShotCompat(activeVibrator, 16L, 105, fallback)
            }
        }
    }

    fun vibrateCardFlip(flippedCount: Int = 1) {
        val count = flippedCount.coerceIn(1, 3)
        dispatchPattern(HapticPattern.CARD_FLIP) { activeVibrator ->
            val steps = when (count) {
                1 -> listOf(PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.48f))
                2 -> listOf(
                    PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.42f),
                    PrimitiveStep(AbstractPrimitive.TICK, 0.58f, delayMs = 22)
                )
                else -> listOf(
                    PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.38f),
                    PrimitiveStep(AbstractPrimitive.TICK, 0.50f, delayMs = 18),
                    PrimitiveStep(AbstractPrimitive.TICK, 0.62f, delayMs = 18)
                )
            }
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                if (count == 1) {
                    vibrateOneShotCompat(activeVibrator, 14L, 85, fallback)
                } else {
                    vibrateWaveformCompat(
                        activeVibrator,
                        longArrayOf(0, 12, 22, 14),
                        intArrayOf(0, 75, 0, 105),
                        fallback
                    )
                }
            }
        }
    }

    fun vibrateStockDraw() {
        dispatchPattern(HapticPattern.STOCK_DRAW) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.45f),
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, 0.55f, delayMs = 16)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 12, 18, 16),
                    intArrayOf(0, 75, 0, 115),
                    fallback
                )
            }
        }
    }

    fun vibrateStockRedeal() {
        dispatchPattern(HapticPattern.STOCK_REDEAL) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.38f),
                PrimitiveStep(AbstractPrimitive.TICK, 0.48f, delayMs = 22),
                PrimitiveStep(AbstractPrimitive.TICK, 0.58f, delayMs = 22)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 14, 24, 14, 24, 18),
                    intArrayOf(0, 75, 0, 95, 0, 120),
                    fallback
                )
            }
        }
    }

    fun vibrateCardDeflect() {
        dispatchPattern(HapticPattern.CARD_DEFLECT) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.THUD, 0.55f),
                PrimitiveStep(AbstractPrimitive.TICK, 0.60f, delayMs = 24)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_DOUBLE_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 18, 22, 16),
                    intArrayOf(0, 130, 0, 150),
                    fallback
                )
            }
        }
    }

    // --- Mole Whacking & Combat ---

    fun vibrateWhack() {
        dispatchPattern(HapticPattern.WHACK) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.THUD, 0.78f),
                PrimitiveStep(AbstractPrimitive.CLICK, 0.55f, delayMs = 12)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_CLICK
                } else 0
                vibrateOneShotCompat(activeVibrator, 26L, 155, fallback)
            }
        }
    }

    fun vibrateStreak(streak: Int = 2) {
        val clamped = streak.coerceIn(2, 10)
        val boost = 1f + ((clamped - 2) * 0.04f)
        dispatchPattern(HapticPattern.STREAK) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.TICK, (0.62f * boost).coerceAtMost(1f)),
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, (0.70f * boost).coerceAtMost(1f), delayMs = 18)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 16, 18, 18),
                    intArrayOf(0, 110, 0, (145 * boost).toInt().coerceAtMost(240)),
                    fallback
                )
            }
        }
    }

    fun vibrateGoldenMole() {
        dispatchPattern(HapticPattern.GOLDEN_MOLE) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, 0.75f),
                PrimitiveStep(AbstractPrimitive.TICK, 0.85f, delayMs = 28)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_DOUBLE_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 22, 26, 20),
                    intArrayOf(0, 140, 0, 190),
                    fallback
                )
            }
        }
    }

    fun vibrateJokerWild() {
        dispatchPattern(HapticPattern.JOKER_WILD) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.TICK, 0.65f),
                PrimitiveStep(AbstractPrimitive.SPIN, 0.78f, delayMs = 22),
                PrimitiveStep(AbstractPrimitive.TICK, 0.72f, delayMs = 24)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_DOUBLE_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 16, 22, 24, 20, 16),
                    intArrayOf(0, 125, 0, 165, 0, 145),
                    fallback
                )
            }
        }
    }

    fun vibrateExplosion() {
        dispatchPattern(HapticPattern.EXPLOSION) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.THUD, 1.0f),
                PrimitiveStep(AbstractPrimitive.QUICK_FALL, 0.88f, delayMs = 26),
                PrimitiveStep(AbstractPrimitive.THUD, 0.72f, delayMs = 38)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_HEAVY_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 42, 24, 65, 30, 95),
                    intArrayOf(0, 195, 0, 220, 0, 240),
                    fallback
                )
            }
        }
    }

    fun vibratePeak() {
        dispatchPattern(HapticPattern.PEAK) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.TICK, 0.70f),
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, 0.85f, delayMs = 34),
                PrimitiveStep(AbstractPrimitive.THUD, 0.95f, delayMs = 36)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_DOUBLE_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 24, 34, 28, 36, 48),
                    intArrayOf(0, 145, 0, 180, 0, 220),
                    fallback
                )
            }
        }
    }

    fun vibrateHeartLost() {
        dispatchPattern(HapticPattern.HEART_LOST) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.QUICK_FALL, 0.92f),
                PrimitiveStep(AbstractPrimitive.THUD, 0.85f, delayMs = 30)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_HEAVY_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 34, 28, 42),
                    intArrayOf(0, 190, 0, 210),
                    fallback
                )
            }
        }
    }

    fun vibrateBossStun() {
        dispatchPattern(HapticPattern.BOSS_STUN) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.THUD, 0.92f),
                PrimitiveStep(AbstractPrimitive.SPIN, 0.85f, delayMs = 28),
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, 0.90f, delayMs = 32)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_HEAVY_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 32, 28, 36, 30, 48),
                    intArrayOf(0, 185, 0, 175, 0, 220),
                    fallback
                )
            }
        }
    }

    fun vibrateVictory() {
        dispatchPattern(HapticPattern.VICTORY) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.TICK, 0.65f),
                PrimitiveStep(AbstractPrimitive.TICK, 0.78f, delayMs = 40),
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, 0.90f, delayMs = 45),
                PrimitiveStep(AbstractPrimitive.THUD, 1.0f, delayMs = 55)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_HEAVY_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 28, 40, 32, 45, 52, 55, 85),
                    intArrayOf(0, 140, 0, 175, 0, 210, 0, 245),
                    fallback
                )
            }
        }
    }

    // --- Power-Ups & Soft Notifications ---

    fun vibratePowerUpWild() {
        dispatchPattern(HapticPattern.POWERUP_WILD) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.SLOW_RISE, 0.80f),
                PrimitiveStep(AbstractPrimitive.QUICK_RISE, 0.95f, delayMs = 20)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_DOUBLE_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 26, 22, 38),
                    intArrayOf(0, 150, 0, 210),
                    fallback
                )
            }
        }
    }

    fun vibratePowerUpPeek() {
        dispatchPattern(HapticPattern.POWERUP_PEEK) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.45f),
                PrimitiveStep(AbstractPrimitive.TICK, 0.60f, delayMs = 26)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 14, 26, 16),
                    intArrayOf(0, 90, 0, 130),
                    fallback
                )
            }
        }
    }

    fun vibratePowerUpUndo() {
        dispatchPattern(HapticPattern.POWERUP_UNDO) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.QUICK_FALL, 0.55f),
                PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.42f, delayMs = 20)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_CLICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 18, 22, 14),
                    intArrayOf(0, 120, 0, 85),
                    fallback
                )
            }
        }
    }

    fun vibratePowerUpHint() {
        dispatchPattern(HapticPattern.POWERUP_HINT) { activeVibrator ->
            if (!tryVibratePrimitives(activeVibrator, listOf(PrimitiveStep(AbstractPrimitive.TICK, 0.55f)))) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                vibrateOneShotCompat(activeVibrator, 16L, 105, fallback)
            }
        }
    }

    fun vibrateSoftReject() {
        dispatchPattern(HapticPattern.SOFT_REJECT) { activeVibrator ->
            val steps = listOf(
                PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.40f),
                PrimitiveStep(AbstractPrimitive.LOW_TICK, 0.32f, delayMs = 28)
            )
            if (!tryVibratePrimitives(activeVibrator, steps)) {
                val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.EFFECT_TICK
                } else 0
                vibrateWaveformCompat(
                    activeVibrator,
                    longArrayOf(0, 12, 28, 12),
                    intArrayOf(0, 75, 0, 60),
                    fallback
                )
            }
        }
    }
}

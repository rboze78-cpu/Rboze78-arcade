package com.example.video

import com.example.model.KenBurnsPreset
import com.example.model.VideoSlide
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class KenBurnsTransform(
    val scale: Float,
    val offsetXFrac: Float,
    val offsetYFrac: Float
)

data class RenderedSlideLayer(
    val slide: VideoSlide,
    val alpha: Float,
    val transform: KenBurnsTransform
)

data class SparklePoint(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val alpha: Float
)

data class VideoFrameSnapshot(
    val primaryLayer: RenderedSlideLayer,
    val outgoingLayer: RenderedSlideLayer?,
    val activeSlideIndex: Int,
    val activeCaption: String,
    val sparkles: List<SparklePoint>
)

object VideoTimelineEvaluator {

    private data class SparkleSeed(
        val xBase: Float,
        val yBase: Float,
        val speed: Float,
        val phase: Float,
        val radiusDp: Float
    )

    private val SPARKLE_SEEDS = listOf(
        SparkleSeed(0.14f, 0.22f, 0.22f, 0.05f, 3.2f),
        SparkleSeed(0.28f, 0.68f, 0.18f, 0.21f, 2.8f),
        SparkleSeed(0.41f, 0.35f, 0.25f, 0.38f, 3.6f),
        SparkleSeed(0.57f, 0.78f, 0.20f, 0.54f, 3.0f),
        SparkleSeed(0.69f, 0.26f, 0.24f, 0.69f, 3.5f),
        SparkleSeed(0.83f, 0.58f, 0.19f, 0.84f, 2.7f),
        SparkleSeed(0.21f, 0.49f, 0.23f, 0.15f, 2.5f),
        SparkleSeed(0.49f, 0.18f, 0.21f, 0.47f, 3.3f),
        SparkleSeed(0.75f, 0.81f, 0.26f, 0.76f, 3.1f),
        SparkleSeed(0.89f, 0.34f, 0.17f, 0.92f, 2.9f),
        SparkleSeed(0.36f, 0.86f, 0.22f, 0.61f, 2.6f),
        SparkleSeed(0.62f, 0.44f, 0.20f, 0.31f, 3.4f)
    )

    fun computeTotalDurationMs(
        slideCount: Int,
        slideDurationMs: Long,
        crossfadeMs: Long
    ): Long {
        if (slideCount <= 0) return 0L
        if (slideCount == 1) return slideDurationMs.coerceAtLeast(500L)
        val effectiveCrossfade = crossfadeMs.coerceIn(0L, slideDurationMs / 2L)
        val step = (slideDurationMs - effectiveCrossfade).coerceAtLeast(300L)
        return step * (slideCount - 1) + slideDurationMs
    }

    fun evaluateFrame(
        slides: List<VideoSlide>,
        slideDurationMs: Long,
        crossfadeMs: Long,
        timeMs: Long,
        enableSparkles: Boolean
    ): VideoFrameSnapshot? {
        if (slides.isEmpty()) return null

        val safeSlideDuration = slideDurationMs.coerceAtLeast(500L)
        val effectiveCrossfade = if (slides.size <= 1) 0L else crossfadeMs.coerceIn(0L, safeSlideDuration / 2L)
        val stepMs = (safeSlideDuration - effectiveCrossfade).coerceAtLeast(300L)
        val totalDuration = computeTotalDurationMs(slides.size, safeSlideDuration, effectiveCrossfade)
        val clampedTime = timeMs.coerceIn(0L, totalDuration)

        if (slides.size == 1) {
            val slide = slides[0]
            val progress = (clampedTime.toFloat() / safeSlideDuration.toFloat()).coerceIn(0f, 1f)
            return VideoFrameSnapshot(
                primaryLayer = RenderedSlideLayer(
                    slide = slide,
                    alpha = 1f,
                    transform = computeKenBurns(slide.motionPreset, progress)
                ),
                outgoingLayer = null,
                activeSlideIndex = 0,
                activeCaption = slide.caption,
                sparkles = if (enableSparkles) evaluateSparkles(clampedTime) else emptyList()
            )
        }

        val rawIndex = (clampedTime / stepMs).toInt().coerceIn(0, slides.lastIndex)
        val slideStartMs = rawIndex * stepMs
        val localTimeMs = (clampedTime - slideStartMs).coerceIn(0L, safeSlideDuration)
        val primaryProgress = (localTimeMs.toFloat() / safeSlideDuration.toFloat()).coerceIn(0f, 1f)
        val currentSlide = slides[rawIndex]

        // Check if we are currently in the crossfade overlap from the previous slide
        val inEntryCrossfade = rawIndex > 0 && effectiveCrossfade > 0L && localTimeMs < effectiveCrossfade
        if (inEntryCrossfade) {
            val fadeT = smoothstep((localTimeMs.toFloat() / effectiveCrossfade.toFloat()).coerceIn(0f, 1f))
            val prevIndex = rawIndex - 1
            val prevSlide = slides[prevIndex]
            val prevLocalTimeMs = (clampedTime - prevIndex * stepMs).coerceIn(0L, safeSlideDuration)
            val prevProgress = (prevLocalTimeMs.toFloat() / safeSlideDuration.toFloat()).coerceIn(0f, 1f)

            return VideoFrameSnapshot(
                primaryLayer = RenderedSlideLayer(
                    slide = currentSlide,
                    alpha = fadeT,
                    transform = computeKenBurns(currentSlide.motionPreset, primaryProgress)
                ),
                outgoingLayer = RenderedSlideLayer(
                    slide = prevSlide,
                    alpha = 1f - fadeT,
                    transform = computeKenBurns(prevSlide.motionPreset, prevProgress)
                ),
                activeSlideIndex = rawIndex,
                activeCaption = if (fadeT >= 0.45f) currentSlide.caption else prevSlide.caption,
                sparkles = if (enableSparkles) evaluateSparkles(clampedTime) else emptyList()
            )
        }

        return VideoFrameSnapshot(
            primaryLayer = RenderedSlideLayer(
                slide = currentSlide,
                alpha = 1f,
                transform = computeKenBurns(currentSlide.motionPreset, primaryProgress)
            ),
            outgoingLayer = null,
            activeSlideIndex = rawIndex,
            activeCaption = currentSlide.caption,
            sparkles = if (enableSparkles) evaluateSparkles(clampedTime) else emptyList()
        )
    }

    fun computeKenBurns(preset: KenBurnsPreset, rawProgress: Float): KenBurnsTransform {
        val t = smoothstep(rawProgress.coerceIn(0f, 1f))
        return KenBurnsTransform(
            scale = lerp(preset.startScale, preset.endScale, t),
            offsetXFrac = lerp(preset.startOffsetX, preset.endOffsetX, t),
            offsetYFrac = lerp(preset.startOffsetY, preset.endOffsetY, t)
        )
    }

    fun evaluateSparkles(timeMs: Long): List<SparklePoint> {
        val seconds = timeMs / 1000f
        return SPARKLE_SEEDS.map { seed ->
            val drift = (seconds * seed.speed + seed.phase) % 1f
            val yFrac = ((seed.yBase - drift * 0.28f) % 1f + 1f) % 1f
            val xFrac = (seed.xBase + sin((drift * 2.0 * PI + seed.phase * 6.0)).toFloat() * 0.03f)
                .coerceIn(0.04f, 0.96f)
            val twinkle = 0.5f + 0.5f * cos((seconds * 2.4f + seed.phase * 10f).toDouble()).toFloat()
            val alpha = (0.28f + twinkle * 0.58f).coerceIn(0.15f, 0.92f)
            SparklePoint(
                xFrac = xFrac,
                yFrac = yFrac,
                radiusDp = seed.radiusDp,
                alpha = alpha
            )
        }
    }

    private fun smoothstep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun lerp(start: Float, end: Float, t: Float): Float = start + (end - start) * t
}

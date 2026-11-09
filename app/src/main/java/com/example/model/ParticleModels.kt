package com.example.model

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleType {
    CARD_SPARK,
    BOMB_EXPLOSION,
    JOKER_MAGIC,
    PEAK_CONFETTI
}

data class SparkParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val colorHex: Long,
    val alpha: Float = 1.0f,
    val life: Float = 1.0f,
    val decay: Float = 0.035f,
    val gravity: Float = 0.45f,
    val isStar: Boolean = false,
    val rotation: Float = 0f,
    val vRot: Float = 0f
)

data class ParticleBurst(
    val id: Long,
    val originX: Float,
    val originY: Float,
    val type: ParticleType,
    val particles: List<SparkParticle>,
    val createdAt: Long = System.currentTimeMillis()
)

object ParticleFactory {

    // Palette for card whack sparks (Gold, Amber, Bright Yellow, Warm White)
    private val SPARK_COLORS = listOf(
        0xFFFFD54FL, // Amber 300
        0xFFFFC107L, // Amber 500
        0xFFFFA000L, // Amber 700
        0xFFFFEE58L, // Yellow 400
        0xFFFFF9C4L, // Soft Warm White
        0xFFFF8F00L  // Dark Amber
    )

    // Palette for explosive bomb blasts (Flames, Fiery Orange, Deep Crimson, Hot Yellow)
    private val BOMB_COLORS = listOf(
        0xFFFF3D00L, // Deep Orange
        0xFFFF5722L, // Bomb Orange
        0xFFFF9100L, // Fiery Orange
        0xFFFFD600L, // Hot Electric Yellow
        0xFFD50000L, // Blast Red
        0xFFBF360CL, // Charcoal Ember
        0xFFFFFFFFL  // White Hot Center
    )

    // Palette for Joker & Wild Card magic (Magenta, Neon Purple, Stardust Cyan)
    private val JOKER_COLORS = listOf(
        0xFFE040FBL, // Purple A200
        0xFF7C4DFFL, // Deep Purple A200
        0xFF00E5FFL, // Cyan A400
        0xFFFF4081L, // Pink A200
        0xFFFFD700L  // Gold Stardust
    )

    // Palette for Peak Conquered confetti
    private val PEAK_COLORS = listOf(
        0xFFFFD700L, // Royal Gold
        0xFF00E676L, // Vivid Green
        0xFFFF1744L, // Celebration Red
        0xFF00B0FFL, // Sky Blue
        0xFFFFEA00L  // Radiant Yellow
    )

    fun createBurst(
        id: Long,
        x: Float,
        y: Float,
        type: ParticleType,
        countModifier: Int = 0
    ): ParticleBurst {
        val count = when (type) {
            ParticleType.CARD_SPARK -> 20 + countModifier
            ParticleType.BOMB_EXPLOSION -> 42 + countModifier
            ParticleType.JOKER_MAGIC -> 26 + countModifier
            ParticleType.PEAK_CONFETTI -> 32 + countModifier
        }

        val colors = when (type) {
            ParticleType.CARD_SPARK -> SPARK_COLORS
            ParticleType.BOMB_EXPLOSION -> BOMB_COLORS
            ParticleType.JOKER_MAGIC -> JOKER_COLORS
            ParticleType.PEAK_CONFETTI -> PEAK_COLORS
        }

        val particles = ArrayList<SparkParticle>(count)

        for (i in 0 until count) {
            val angle = when (type) {
                // Bomb explodes radially in all 360 degrees
                ParticleType.BOMB_EXPLOSION -> Random.nextFloat() * 2f * Math.PI.toFloat()
                // Card whack sparks burst in an upward 180-degree fountain
                ParticleType.CARD_SPARK -> (-Math.PI.toFloat()) + (Random.nextFloat() * Math.PI.toFloat())
                // Joker magic spins radially
                ParticleType.JOKER_MAGIC -> Random.nextFloat() * 2f * Math.PI.toFloat()
                // Confetti showers from above/center
                ParticleType.PEAK_CONFETTI -> (-0.8f * Math.PI.toFloat()) + (Random.nextFloat() * 0.6f * Math.PI.toFloat())
            }

            val speed = when (type) {
                ParticleType.BOMB_EXPLOSION -> 4f + Random.nextFloat() * 16f
                ParticleType.CARD_SPARK -> 3f + Random.nextFloat() * 10f
                ParticleType.JOKER_MAGIC -> 2f + Random.nextFloat() * 8f
                ParticleType.PEAK_CONFETTI -> 3f + Random.nextFloat() * 11f
            }

            val vx = (cos(angle.toDouble()) * speed).toFloat()
            val vy = (sin(angle.toDouble()) * speed).toFloat()

            val size = when (type) {
                ParticleType.BOMB_EXPLOSION -> 4f + Random.nextFloat() * 8f
                ParticleType.CARD_SPARK -> 3f + Random.nextFloat() * 6f
                ParticleType.JOKER_MAGIC -> 3f + Random.nextFloat() * 5f
                ParticleType.PEAK_CONFETTI -> 4f + Random.nextFloat() * 7f
            }

            val decay = when (type) {
                ParticleType.BOMB_EXPLOSION -> 0.022f + Random.nextFloat() * 0.020f
                ParticleType.CARD_SPARK -> 0.030f + Random.nextFloat() * 0.025f
                ParticleType.JOKER_MAGIC -> 0.025f + Random.nextFloat() * 0.020f
                ParticleType.PEAK_CONFETTI -> 0.018f + Random.nextFloat() * 0.015f
            }

            val gravity = when (type) {
                ParticleType.BOMB_EXPLOSION -> 0.35f
                ParticleType.CARD_SPARK -> 0.50f
                ParticleType.JOKER_MAGIC -> 0.15f
                ParticleType.PEAK_CONFETTI -> 0.25f
            }

            val isStar = (type == ParticleType.JOKER_MAGIC) || (Random.nextFloat() < 0.35f)

            particles.add(
                SparkParticle(
                    x = x,
                    y = y,
                    vx = vx,
                    vy = vy,
                    size = size,
                    colorHex = colors[i % colors.size],
                    decay = decay,
                    gravity = gravity,
                    isStar = isStar,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (-12f + Random.nextFloat() * 24f)
                )
            )
        }

        return ParticleBurst(
            id = id,
            originX = x,
            originY = y,
            type = type,
            particles = particles
        )
    }
}

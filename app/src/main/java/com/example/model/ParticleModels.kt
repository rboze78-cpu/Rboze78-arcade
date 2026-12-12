package com.example.model

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleType {
    CARD_SPARK,
    BOMB_EXPLOSION,
    JOKER_MAGIC,
    PEAK_CONFETTI,
    COMBO_EMBER,
    COMBO_MILESTONE_5,
    COMBO_MILESTONE_10,
    LEVEL_UP,
    ACHIEVEMENT_UNLOCKED
}

data class ComboMilestoneEvent(
    val streak: Int,
    val id: Long
)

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
    val vRot: Float = 0f,
    val isRibbon: Boolean = false
)

data class ParticleBurst(
    val id: Long,
    val originX: Float,
    val originY: Float,
    val type: ParticleType,
    val particles: List<SparkParticle>,
    val createdAt: Long = System.currentTimeMillis(),
    val useCanvasAnchor: Boolean = false,
    val anchorXFraction: Float = 0.5f,
    val anchorYFraction: Float = 0.22f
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

    // Palette for High Combo Streaks (Golden Arcade Sparks, Radiant Amber, Electric Yellow, White-Hot Embers)
    private val COMBO_COLORS = listOf(
        0xFFFFD700L, // Vibrant Gold
        0xFFFFC107L, // Amber Glow
        0xFFFF9800L, // Electric Orange
        0xFFFFEB3BL, // Bright Sun Yellow
        0xFFFFF59DL, // Light Golden White
        0xFFFF6D00L  // Fiery Amber Accent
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

    // Palette for Career Level-Up milestone bursts (Royal Gold, Emerald, Radiant Cyan, Pure Sparkle White)
    private val LEVEL_UP_COLORS = listOf(
        0xFFFFD700L, // Royal Gold
        0xFF00E676L, // Vivid Emerald
        0xFF00E5FFL, // Electric Cyan
        0xFFFFEA00L, // Radiant Sun
        0xFFFFFFFFL, // Diamond White
        0xFFFF9100L  // Warm Amber
    )

    // Palette for Achievement Unlocked milestone bursts (Gold, Mythic Violet, Pearl White, Sky Blue)
    private val ACHIEVEMENT_COLORS = listOf(
        0xFFFFD700L, // Trophy Gold
        0xFFE040FBL, // Mythic Violet
        0xFF40C4FFL, // Sky Blue
        0xFFFFF59DL, // Warm Pearl
        0xFF69F0AEL, // Mint Spark
        0xFFFF6D00L  // Badge Amber
    )

    // Palette for 5-card Combo Milestone bursts (Blazing Magenta, Radiant Gold, Neon Pink, Fiery Orange)
    private val COMBO_MILESTONE_5_COLORS = listOf(
        0xFFD500F9L, // Vivid Magenta
        0xFFFFD700L, // Radiant Gold
        0xFFFF4081L, // Neon Pink
        0xFFFF6D00L, // Fiery Orange
        0xFFFFF59DL  // Warm Spark White
    )

    // Palette for 10-card Max Combo Milestone bursts (Solar Gold, Crimson Flare, Electric Cyan, Diamond White)
    private val COMBO_MILESTONE_10_COLORS = listOf(
        0xFFFFD700L, // Solar Gold
        0xFFFF1744L, // Crimson Flare
        0xFF00E5FFL, // Electric Cyan
        0xFFFFFFFFL, // Diamond White
        0xFFFF9100L, // Blazing Amber
        0xFFFFEA00L  // Lightning Yellow
    )

    fun createBurst(
        id: Long,
        x: Float,
        y: Float,
        type: ParticleType,
        countModifier: Int = 0,
        useCanvasAnchor: Boolean = false,
        anchorXFraction: Float = 0.5f,
        anchorYFraction: Float = 0.22f
    ): ParticleBurst {
        val count = when (type) {
            ParticleType.CARD_SPARK -> 20 + countModifier
            ParticleType.BOMB_EXPLOSION -> 42 + countModifier
            ParticleType.JOKER_MAGIC -> 26 + countModifier
            ParticleType.PEAK_CONFETTI -> 32 + countModifier
            ParticleType.COMBO_EMBER -> 34 + countModifier
            ParticleType.COMBO_MILESTONE_5 -> 48 + countModifier
            ParticleType.COMBO_MILESTONE_10 -> 68 + countModifier
            ParticleType.LEVEL_UP -> 58 + countModifier
            ParticleType.ACHIEVEMENT_UNLOCKED -> 44 + countModifier
        }

        val colors = when (type) {
            ParticleType.CARD_SPARK -> SPARK_COLORS
            ParticleType.BOMB_EXPLOSION -> BOMB_COLORS
            ParticleType.JOKER_MAGIC -> JOKER_COLORS
            ParticleType.PEAK_CONFETTI -> PEAK_COLORS
            ParticleType.COMBO_EMBER -> COMBO_COLORS
            ParticleType.COMBO_MILESTONE_5 -> COMBO_MILESTONE_5_COLORS
            ParticleType.COMBO_MILESTONE_10 -> COMBO_MILESTONE_10_COLORS
            ParticleType.LEVEL_UP -> LEVEL_UP_COLORS
            ParticleType.ACHIEVEMENT_UNLOCKED -> ACHIEVEMENT_COLORS
        }

        val particles = ArrayList<SparkParticle>(count)

        for (i in 0 until count) {
            val angle = when (type) {
                ParticleType.BOMB_EXPLOSION -> Random.nextFloat() * 2f * Math.PI.toFloat()
                ParticleType.CARD_SPARK -> (-Math.PI.toFloat()) + (Random.nextFloat() * Math.PI.toFloat())
                ParticleType.JOKER_MAGIC -> Random.nextFloat() * 2f * Math.PI.toFloat()
                ParticleType.PEAK_CONFETTI -> (-0.8f * Math.PI.toFloat()) + (Random.nextFloat() * 0.6f * Math.PI.toFloat())
                ParticleType.COMBO_EMBER -> (-Math.PI.toFloat() * 1.15f) + (Random.nextFloat() * 1.3f * Math.PI.toFloat())
                ParticleType.COMBO_MILESTONE_5 -> {
                    if (i % 2 == 0) {
                        Random.nextFloat() * 2f * Math.PI.toFloat()
                    } else {
                        (-Math.PI.toFloat() * 0.95f) + (Random.nextFloat() * 0.9f * Math.PI.toFloat())
                    }
                }
                ParticleType.COMBO_MILESTONE_10 -> {
                    if (i % 3 != 0) {
                        Random.nextFloat() * 2f * Math.PI.toFloat()
                    } else {
                        (-Math.PI.toFloat() * 0.92f) + (Random.nextFloat() * 0.84f * Math.PI.toFloat())
                    }
                }
                ParticleType.LEVEL_UP -> {
                    // Mix radial halo + sweeping upward celebratory fountain
                    if (i % 3 == 0) {
                        Random.nextFloat() * 2f * Math.PI.toFloat()
                    } else {
                        (-Math.PI.toFloat() * 0.92f) + (Random.nextFloat() * 0.84f * Math.PI.toFloat())
                    }
                }
                ParticleType.ACHIEVEMENT_UNLOCKED -> {
                    if (i % 2 == 0) {
                        Random.nextFloat() * 2f * Math.PI.toFloat()
                    } else {
                        (-Math.PI.toFloat() * 1.05f) + (Random.nextFloat() * 1.1f * Math.PI.toFloat())
                    }
                }
            }

            val speed = when (type) {
                ParticleType.BOMB_EXPLOSION -> 4f + Random.nextFloat() * 16f
                ParticleType.CARD_SPARK -> 3f + Random.nextFloat() * 10f
                ParticleType.JOKER_MAGIC -> 2f + Random.nextFloat() * 8f
                ParticleType.PEAK_CONFETTI -> 3f + Random.nextFloat() * 11f
                ParticleType.COMBO_EMBER -> 5f + Random.nextFloat() * 14f
                ParticleType.COMBO_MILESTONE_5 -> 4.5f + Random.nextFloat() * 14f
                ParticleType.COMBO_MILESTONE_10 -> 5.5f + Random.nextFloat() * 17f
                ParticleType.LEVEL_UP -> 4.5f + Random.nextFloat() * 15f
                ParticleType.ACHIEVEMENT_UNLOCKED -> 3.8f + Random.nextFloat() * 12.5f
            }

            val vx = (cos(angle.toDouble()) * speed).toFloat()
            val vy = (sin(angle.toDouble()) * speed).toFloat()

            val size = when (type) {
                ParticleType.BOMB_EXPLOSION -> 4f + Random.nextFloat() * 8f
                ParticleType.CARD_SPARK -> 3f + Random.nextFloat() * 6f
                ParticleType.JOKER_MAGIC -> 3f + Random.nextFloat() * 5f
                ParticleType.PEAK_CONFETTI -> 4f + Random.nextFloat() * 7f
                ParticleType.COMBO_EMBER -> 4f + Random.nextFloat() * 8f
                ParticleType.COMBO_MILESTONE_5 -> 4.5f + Random.nextFloat() * 8f
                ParticleType.COMBO_MILESTONE_10 -> 5.5f + Random.nextFloat() * 9.5f
                ParticleType.LEVEL_UP -> 5f + Random.nextFloat() * 8.5f
                ParticleType.ACHIEVEMENT_UNLOCKED -> 4.5f + Random.nextFloat() * 7.5f
            }

            val decay = when (type) {
                ParticleType.BOMB_EXPLOSION -> 0.022f + Random.nextFloat() * 0.020f
                ParticleType.CARD_SPARK -> 0.030f + Random.nextFloat() * 0.025f
                ParticleType.JOKER_MAGIC -> 0.025f + Random.nextFloat() * 0.020f
                ParticleType.PEAK_CONFETTI -> 0.018f + Random.nextFloat() * 0.015f
                ParticleType.COMBO_EMBER -> 0.020f + Random.nextFloat() * 0.018f
                ParticleType.COMBO_MILESTONE_5 -> 0.015f + Random.nextFloat() * 0.011f
                ParticleType.COMBO_MILESTONE_10 -> 0.012f + Random.nextFloat() * 0.009f
                ParticleType.LEVEL_UP -> 0.011f + Random.nextFloat() * 0.008f
                ParticleType.ACHIEVEMENT_UNLOCKED -> 0.013f + Random.nextFloat() * 0.009f
            }

            val gravity = when (type) {
                ParticleType.BOMB_EXPLOSION -> 0.35f
                ParticleType.CARD_SPARK -> 0.50f
                ParticleType.JOKER_MAGIC -> 0.15f
                ParticleType.PEAK_CONFETTI -> 0.25f
                ParticleType.COMBO_EMBER -> 0.25f
                ParticleType.COMBO_MILESTONE_5 -> 0.20f
                ParticleType.COMBO_MILESTONE_10 -> 0.16f
                ParticleType.LEVEL_UP -> 0.16f
                ParticleType.ACHIEVEMENT_UNLOCKED -> 0.18f
            }

            val isRibbon = when (type) {
                ParticleType.COMBO_MILESTONE_5 -> i % 4 == 2
                ParticleType.COMBO_MILESTONE_10 -> i % 4 == 1
                ParticleType.LEVEL_UP -> i % 4 == 1
                ParticleType.ACHIEVEMENT_UNLOCKED -> i % 5 == 1
                ParticleType.PEAK_CONFETTI -> i % 3 == 0
                else -> false
            }

            val isStar = !isRibbon && when (type) {
                ParticleType.JOKER_MAGIC -> true
                ParticleType.COMBO_MILESTONE_5 -> (i % 2 == 0) || Random.nextFloat() < 0.70f
                ParticleType.COMBO_MILESTONE_10 -> (i % 2 == 0) || Random.nextFloat() < 0.80f
                ParticleType.LEVEL_UP -> (i % 2 == 0) || Random.nextFloat() < 0.72f
                ParticleType.ACHIEVEMENT_UNLOCKED -> (i % 2 == 0) || Random.nextFloat() < 0.68f
                ParticleType.COMBO_EMBER -> Random.nextFloat() < 0.6f
                else -> Random.nextFloat() < 0.35f
            }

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
                    vRot = (-12f + Random.nextFloat() * 24f),
                    isRibbon = isRibbon
                )
            )
        }

        return ParticleBurst(
            id = id,
            originX = x,
            originY = y,
            type = type,
            particles = particles,
            useCanvasAnchor = useCanvasAnchor,
            anchorXFraction = anchorXFraction,
            anchorYFraction = anchorYFraction
        )
    }
}

package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.graphics3d.Graphics3D.draw3DSphere
import com.example.ui.graphics3d.Graphics3D.rememberSampledImageBitmap
import com.example.model.BossAttackState
import com.example.model.BossState
import com.example.model.MoleKingSpritePhase
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowGrassGreen
import com.example.ui.theme.SuitRed

@Composable
fun BossHeaderView(
    bossState: BossState,
    is3DGraphicsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var activeTooltip by remember { mutableStateOf<ContextTooltipData?>(null) }
    val stage = bossState.stage
    val isRage = bossState.isRageActive
    val isStunned = bossState.attackState == BossAttackState.STUNNED
    val isImminentAttack = bossState.attackState == BossAttackState.CHARGING && bossState.attackTimerSec <= 3
    val isKing = bossState.isKing
    val spritePhase = bossState.spritePhase
    val telegraph = bossState.activeTelegraph

    val infiniteTransition = rememberInfiniteTransition(label = "boss_header_pulse")

    val ragePulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isRage || isImminentAttack) 1.15f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isImminentAttack) 350 else 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rage_pulse"
    )

    // Breathing float for King Digsby idle sprite
    val idleBob by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_bob"
    )

    // Jitter tremble for telegraph windup phase
    val windupTremble by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(60, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "windup_tremble"
    )

    // Dizzy rotation wobble for stunned phase
    val stunnedWobble by infiniteTransition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stunned_wobble"
    )

    // Stunned orbiting stars angle
    val starsOrbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stars_orbit"
    )

    // Impact shockwave ring for attack slam
    val slamShockwave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slam_shockwave"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    if (isRage) {
                        listOf(Color(0xFF4A1212), Color(0xFF2B0A0A), BurrowHole)
                    } else if (isKing) {
                        listOf(Color(0xFF332008), Color(0xFF1B0D03), BurrowHole)
                    } else {
                        listOf(Color(0xFF1B3D22), Color(0xFF102816), BurrowHole)
                    }
                )
            )
            .border(
                width = if (isRage || isImminentAttack || (isKing && telegraph.isActive)) 2.5.dp else 1.5.dp,
                brush = when {
                    isRage -> Brush.horizontalGradient(listOf(BombOrange, SuitRed))
                    isKing && telegraph.isActive -> Brush.horizontalGradient(listOf(Color(0xFFFF1744), GoldAccent, Color(0xFFFF1744)))
                    isImminentAttack -> Brush.horizontalGradient(listOf(SuitRed, GoldAccent))
                    isKing -> Brush.horizontalGradient(listOf(GoldAccent, GoldGlow))
                    else -> Brush.horizontalGradient(listOf(MeadowGrassGreen, GoldAccent))
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("boss_header_view")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Boss Avatar / Mole King Animated Sprite
                if (isKing) {
                    Box(
                        modifier = Modifier.withContextTooltip(
                            tooltip = ContextTooltips.moleKingSprite(spritePhase, isKing),
                            onShowTooltip = { activeTooltip = it }
                        )
                    ) {
                        MoleKingSpriteContainer(
                            spritePhase = spritePhase,
                            idleBob = idleBob,
                            windupTremble = windupTremble,
                            stunnedWobble = stunnedWobble,
                            starsOrbitAngle = starsOrbitAngle,
                            slamShockwave = slamShockwave,
                            isRage = isRage,
                            isImminentAttack = isImminentAttack,
                            is3DGraphicsEnabled = is3DGraphicsEnabled
                        )
                    }
                } else {
                    // Regular Stage Boss Avatar Circle (Captain Claws, Bombardier Barnaby)
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (isRage) Color(0x44D32F2F)
                                else Color(0x332E7D32)
                            )
                            .border(
                                1.5.dp,
                                if (isRage) BombOrange else GoldAccent,
                                CircleShape
                            )
                            .scale(if (isRage || isImminentAttack) ragePulse else 1.0f)
                            .withContextTooltip(
                                tooltip = ContextTooltips.moleKingSprite(spritePhase, isKing),
                                onShowTooltip = { activeTooltip = it }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stage.avatarEmoji,
                            fontSize = 26.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 2. Boss Info & Health Bar
                Column(modifier = Modifier.weight(1f)) {
                    // Name & Stage Tag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stage.bossName,
                                color = if (isRage) Color(0xFFFF8A80) else GoldAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.testTag("boss_name")
                            )
                            if (isKing) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "👑 FINAL BOSS",
                                    color = BurrowHole,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(GoldAccent)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            if (isRage) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "🔥 ENRAGED",
                                    color = BombOrange,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0x44FF3D00))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Stage ${stage.stageNumber}/3",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TooltipInfoBadge(
                                tooltip = ContextTooltips.moleKingHealthBar(bossState.currentHp, bossState.maxHp, bossState.isFrenzyActive),
                                onShowTooltip = { activeTooltip = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Custom Mole King Visual Depleting Health Bar with Frenzy Pulsing Alert
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .withContextTooltip(
                                tooltip = ContextTooltips.moleKingHealthBar(bossState.currentHp, bossState.maxHp, bossState.isFrenzyActive),
                                onShowTooltip = { activeTooltip = it }
                            )
                    ) {
                        MoleKingHealthBar(
                            currentHp = bossState.currentHp,
                            maxHp = bossState.maxHp,
                            isFrenzyActive = bossState.isFrenzyActive,
                            isKing = isKing,
                            barHeight = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Attack State & Telegraph Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stage.abilityDescription,
                            color = Color(0xFFC8E6C9),
                            fontSize = 9.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isStunned -> Color(0x3300E5FF)
                                        telegraph.isActive -> Color(0x66D50000)
                                        isImminentAttack -> Color(0x66D32F2F)
                                        else -> Color(0x332E7D32)
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isStunned -> Color(0xFF00E5FF)
                                        telegraph.isActive -> Color(0xFFFF1744)
                                        isImminentAttack -> BombOrange
                                        else -> MeadowGrassGreen
                                    },
                                    RoundedCornerShape(6.dp)
                                )
                                .withContextTooltip(
                                    tooltip = ContextTooltips.bossAttackTimer(bossState.attackTimerSec, isStunned),
                                    onShowTooltip = { activeTooltip = it }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("boss_attack_timer")
                        ) {
                            Text(
                                text = when {
                                    isStunned -> "💫 STUNNED (${bossState.stunRemainingSec}s)"
                                    telegraph.isActive -> "⚠️ TELEGRAPH: ${telegraph.remainingSeconds}s"
                                    isImminentAttack -> "⚠️ ATTACK: ${bossState.attackTimerSec}s"
                                    else -> "⚡ Attack in ${bossState.attackTimerSec}s"
                                },
                                color = when {
                                    isStunned -> Color(0xFF80D8FF)
                                    telegraph.isActive -> Color(0xFFFFD600)
                                    isImminentAttack -> Color.White
                                    else -> GoldAccent
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Telegraph Danger Alert Sub-Bar for King Digsby special attacks
            if (isKing && telegraph.isActive) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF880E4F), Color(0xFFB71C1C))))
                        .border(1.dp, Color(0xFFFF8A80), RoundedCornerShape(8.dp))
                        .withContextTooltip(
                            tooltip = ContextTooltips.bossTelegraph(telegraph),
                            onShowTooltip = { activeTooltip = it }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("king_telegraph_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "👑 ${telegraph.warningTitle}",
                            color = Color(0xFFFFEB3B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "STUN TO CANCEL! (${telegraph.remainingSeconds}s)",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Context-Aware Boss Mechanics Tooltip Dialog
        ContextTooltipDialog(
            tooltip = activeTooltip,
            onDismiss = { activeTooltip = null }
        )
    }
}

/**
 * High-fidelity sprite sequence for King Digsby III with Idle, Windup, Slam, and Stunned animations.
 */
@Composable
private fun MoleKingSpriteContainer(
    spritePhase: MoleKingSpritePhase,
    idleBob: Float,
    windupTremble: Float,
    stunnedWobble: Float,
    starsOrbitAngle: Float,
    slamShockwave: Float,
    isRage: Boolean,
    isImminentAttack: Boolean,
    is3DGraphicsEnabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .testTag("mole_king_sprite_container"),
        contentAlignment = Alignment.Center
    ) {
        // Shockwave aura during ATTACK_SLAM
        if (spritePhase == MoleKingSpritePhase.ATTACK_SLAM) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.5f + (slamShockwave * 20.dp.toPx())
                drawCircle(
                    color = GoldAccent.copy(alpha = (1f - slamShockwave).coerceIn(0f, 1f)),
                    radius = radius,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        // 3D Sprite Box with dynamic perspective transformation per phase
        Box(
            modifier = Modifier
                .size(48.dp)
                .offset(
                    x = if (spritePhase == MoleKingSpritePhase.TELEGRAPH_WINDUP) windupTremble.dp else 0.dp,
                    y = when (spritePhase) {
                        MoleKingSpritePhase.IDLE -> idleBob.dp
                        MoleKingSpritePhase.TELEGRAPH_WINDUP -> (-3).dp
                        MoleKingSpritePhase.ATTACK_SLAM -> 6.dp
                        MoleKingSpritePhase.STUNNED -> 0.dp
                    }
                )
                .graphicsLayer {
                    cameraDistance = 12f * density
                    when (spritePhase) {
                        MoleKingSpritePhase.IDLE -> {
                            if (is3DGraphicsEnabled) rotationY = idleBob * 4f
                            scaleX = 1.06f
                            scaleY = 1.06f
                        }
                        MoleKingSpritePhase.TELEGRAPH_WINDUP -> {
                            if (is3DGraphicsEnabled) {
                                rotationY = windupTremble * 5f
                                rotationX = -14f
                            }
                            scaleX = 1.24f
                            scaleY = 1.24f
                        }
                        MoleKingSpritePhase.ATTACK_SLAM -> {
                            if (is3DGraphicsEnabled) rotationX = 28f
                            scaleX = 1.18f
                            scaleY = 1.18f
                        }
                        MoleKingSpritePhase.STUNNED -> {
                            rotationZ = stunnedWobble
                            if (is3DGraphicsEnabled) rotationY = stunnedWobble * 1.8f
                            scaleX = 0.96f
                            scaleY = 0.96f
                        }
                    }
                }
                .clip(CircleShape)
                .background(
                    when (spritePhase) {
                        MoleKingSpritePhase.TELEGRAPH_WINDUP -> Brush.radialGradient(listOf(Color(0xFFFF1744), Color(0xFFD50000)))
                        MoleKingSpritePhase.STUNNED -> Brush.radialGradient(listOf(Color(0xFF00E5FF), Color(0xFF0091EA)))
                        else -> Brush.radialGradient(listOf(Color(0xFFFFF59D), GoldAccent, Color(0xFF5D4037)))
                    }
                )
                .border(
                    width = if (spritePhase == MoleKingSpritePhase.TELEGRAPH_WINDUP) 2.5.dp else 2.dp,
                    brush = when (spritePhase) {
                        MoleKingSpritePhase.TELEGRAPH_WINDUP -> Brush.linearGradient(listOf(Color(0xFFFFD600), Color(0xFFFF1744)))
                        MoleKingSpritePhase.STUNNED -> Brush.linearGradient(listOf(Color(0xFF80D8FF), Color(0xFF00B0FF)))
                        else -> Brush.linearGradient(listOf(Color(0xFFFFF59D), GoldAccent, Color(0xFFE65100)))
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // King Digsby High-Res Custom 3D Character Art Sprite (downsampled async for 48dp target)
            val kingSpriteBitmap = rememberSampledImageBitmap(R.drawable.img_mole_king_sprite, maxDimensionPx = 192)
            if (kingSpriteBitmap != null) {
                Image(
                    bitmap = kingSpriteBitmap,
                    contentDescription = "King Digsby III Mole King",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mole_king_sprite_image")
                )
            }

            // 3D Glassy Rim Sheen Overlay
            if (is3DGraphicsEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.25f), Color.Transparent),
                            center = Offset(size.width * 0.30f, size.height * 0.25f),
                            radius = size.minDimension * 0.45f
                        )
                    )
                }
            }

            // Telegraph Windup Energy Sparkle Overlay
            if (spritePhase == MoleKingSpritePhase.TELEGRAPH_WINDUP) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x33FF1744)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "⚡", fontSize = 16.sp)
                }
            }
        }

        // 3D Orbiting Dizzy Stars when stunned (depth-scaled foreground/background)
        if (spritePhase == MoleKingSpritePhase.STUNNED) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.22f
                val radius = 23.dp.toPx()

                for (i in 0..2) {
                    val angleRad = Math.toRadians((starsOrbitAngle + i * 120).toDouble())
                    val sinVal = kotlin.math.sin(angleRad).toFloat()
                    val starX = cx + (radius * kotlin.math.cos(angleRad)).toFloat()
                    val starY = cy + (radius * 0.42f * sinVal)
                    val depthRadius = (2.8f + 1.4f * sinVal).dp.toPx()

                    draw3DSphere(
                        center = Offset(starX, starY),
                        radius = depthRadius,
                        highlightColor = Color.White,
                        baseColor = Color(0xFFFFEB3B),
                        shadowColor = Color(0xFFFF8F00),
                        specularAlpha = 0.85f
                    )
                }
            }
        }
    }
}

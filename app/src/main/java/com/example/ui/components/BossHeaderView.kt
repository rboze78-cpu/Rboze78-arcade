package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BossAttackState
import com.example.model.BossState
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowGrassGreen
import com.example.ui.theme.SuitRed

@Composable
fun BossHeaderView(
    bossState: BossState,
    modifier: Modifier = Modifier
) {
    val stage = bossState.stage
    val isRage = bossState.isRageActive
    val isStunned = bossState.attackState == BossAttackState.STUNNED
    val isImminentAttack = bossState.attackState == BossAttackState.CHARGING && bossState.attackTimerSec <= 4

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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    if (isRage) {
                        listOf(Color(0xFF4A1212), Color(0xFF2B0A0A), BurrowHole)
                    } else {
                        listOf(Color(0xFF1B3D22), Color(0xFF102816), BurrowHole)
                    }
                )
            )
            .border(
                width = if (isRage || isImminentAttack) 2.dp else 1.dp,
                brush = when {
                    isRage -> Brush.horizontalGradient(listOf(BombOrange, SuitRed))
                    isImminentAttack -> Brush.horizontalGradient(listOf(SuitRed, GoldAccent))
                    bossState.isKing -> Brush.horizontalGradient(listOf(GoldAccent, GoldGlow))
                    else -> Brush.horizontalGradient(listOf(MeadowGrassGreen, GoldAccent))
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("boss_header_view")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Boss Avatar Circle
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (isRage) Color(0x44D32F2F)
                        else if (bossState.isKing) GoldAccent.copy(alpha = 0.25f)
                        else Color(0x332E7D32)
                    )
                    .border(
                        1.5.dp,
                        if (isRage) BombOrange else GoldAccent,
                        CircleShape
                    )
                    .scale(if (isRage || isImminentAttack) ragePulse else 1.0f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stage.avatarEmoji,
                    fontSize = 24.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Boss Info & Health Bar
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
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("boss_name")
                        )
                        if (isRage) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "🔥 ENRAGED",
                                color = BombOrange,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x44FF3D00))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Text(
                        text = "Stage ${stage.stageNumber}/3",
                        color = Color(0xFFA5D6A7),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Health Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { bossState.hpPercent },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .testTag("boss_hp_bar"),
                        color = when {
                            bossState.hpPercent > 0.5f -> Color(0xFF4CAF50)
                            bossState.hpPercent > 0.25f -> GoldAccent
                            else -> Color(0xFFFF5252)
                        },
                        trackColor = Color(0x55000000)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${bossState.currentHp}/${bossState.maxHp}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Attack State & Telegraph Warning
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
                                    isImminentAttack -> Color(0x66D32F2F)
                                    else -> Color(0x332E7D32)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isStunned -> Color(0xFF00E5FF)
                                    isImminentAttack -> BombOrange
                                    else -> MeadowGrassGreen
                                },
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("boss_attack_timer")
                    ) {
                        Text(
                            text = when {
                                isStunned -> "💫 STUNNED (${bossState.stunRemainingSec}s)"
                                isImminentAttack -> "⚠️ ATTACK: ${bossState.attackTimerSec}s"
                                else -> "⚡ Attack in ${bossState.attackTimerSec}s"
                            },
                            color = when {
                                isStunned -> Color(0xFF80D8FF)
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
    }
}

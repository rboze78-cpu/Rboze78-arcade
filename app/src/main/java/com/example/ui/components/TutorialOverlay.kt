package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.logic.TutorialEngine
import com.example.model.TutorialStep
import com.example.model.TutorialUiState
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

@Composable
fun TutorialCoachBanner(
    tutorialState: TutorialUiState,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val step = tutorialState.step
    if (!tutorialState.isActive || step == TutorialStep.COMPLETED) return

    val pulseTransition = rememberInfiniteTransition(label = "tutorial_badge_pulse")
    val borderAlpha by pulseTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tutorial_border_alpha"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF2122E19),
                        Color(0xF21B1109)
                    )
                )
            )
            .border(
                width = 2.dp,
                color = GoldAccent.copy(alpha = borderAlpha),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("tutorial_coach_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(GoldAccent.copy(alpha = 0.2f))
                            .border(1.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Tutorial Step",
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = step.badgeLabel,
                            color = Color(0xFF80E27E),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = step.title,
                            color = GoldAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tutorial_skip_button")
                ) {
                    Text(
                        text = "SKIP",
                        color = Color(0xFFC8E6C9),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { step.stepNumber.toFloat() / step.totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = GoldAccent,
                trackColor = Color(0x33FFFFFF)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = step.instruction,
                color = Color.White,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.testTag("tutorial_instruction_text")
            )

            AnimatedVisibility(visible = tutorialState.nudgeMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x44FF9800))
                        .border(1.dp, Color(0xFFFFB74D), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("tutorial_nudge_banner")
                ) {
                    Text(
                        text = tutorialState.nudgeMessage.orEmpty(),
                        color = Color(0xFFFFE082),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun TutorialCompletionOverlay(
    tutorialState: TutorialUiState,
    onFinishAndPlay: () -> Unit,
    onReplayTutorial: () -> Unit
) {
    val visible = tutorialState.isActive && tutorialState.step == TutorialStep.COMPLETED

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* Modal barrier */ }
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF143A1E), MeadowDarkGreen, BurrowDirtDark)
                        )
                    )
                    .border(2.5.dp, GoldAccent, RoundedCornerShape(24.dp))
                    .padding(22.dp)
                    .testTag("tutorial_completion_dialog")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(GoldGlow, GoldAccent)))
                            .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🎓", fontSize = 32.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "TUTORIAL COMPLETE!",
                        color = GoldAccent,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "You're ready to conquer the Tri-Peaks!",
                        color = Color(0xFFC8E6C9),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(BurrowHole.copy(alpha = 0.7f))
                            .border(1.dp, MeadowGrassGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TutorialSkillSummaryRow("Match +/-1 ranks & Ace–King wrap-arounds")
                        TutorialSkillSummaryRow("Chain combos to multiply score & flip moles")
                        TutorialSkillSummaryRow("Draw Stock cards & trigger Wild Mallets")
                        TutorialSkillSummaryRow("Detonate Bomb Moles to blast through peaks")
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val rewardText = if (tutorialState.rewardCoinsAwarded > 0) {
                        "🪙 +${tutorialState.rewardCoinsAwarded} GRADUATION COINS CLAIMED!"
                    } else {
                        "✨ PRACTICE COMPLETE — SHARP SKILLS!"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (tutorialState.rewardCoinsAwarded > 0) {
                                    Brush.horizontalGradient(listOf(Color(0x44FFB300), Color(0x44FF6F00)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0x332E7D32), Color(0x331B5E20)))
                                }
                            )
                            .border(
                                1.5.dp,
                                if (tutorialState.rewardCoinsAwarded > 0) GoldAccent else MeadowGrassGreen,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("tutorial_reward_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rewardText,
                            color = if (tutorialState.rewardCoinsAwarded > 0) GoldGlow else Color(0xFFC8E6C9),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = onFinishAndPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("tutorial_finish_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Playing",
                            tint = BurrowDirtDark
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (tutorialState.rewardCoinsAwarded > 0) {
                                "PLAY REAL GAME (+${TutorialEngine.GRADUATION_COIN_REWARD} COINS)"
                            } else {
                                "PLAY REAL GAME"
                            },
                            color = BurrowDirtDark,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onReplayTutorial,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MeadowGrassGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = "Replay Tutorial",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "REPLAY TUTORIAL",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialSkillSummaryRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF69F0AE),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

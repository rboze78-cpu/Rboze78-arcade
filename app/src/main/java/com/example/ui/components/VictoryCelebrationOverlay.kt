package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameMode
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import java.text.NumberFormat
import java.util.Locale

/**
 * Full-screen celebratory animation shown right when the player conquers the peaks
 * before transitioning smoothly into the Victory Recap comparison screen.
 */
@Composable
fun VictoryCelebrationOverlay(
    score: Int,
    gameMode: GameMode,
    newRecordsCount: Int,
    is3DGraphicsEnabled: Boolean = true,
    onContinueToRecap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val crestScale = remember { Animatable(0.45f) }
    val bannerScale = remember { Animatable(0.75f) }
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

    LaunchedEffect(Unit) {
        crestScale.snapTo(0.45f)
        bannerScale.snapTo(0.75f)
        crestScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        bannerScale.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE6081D11),
                        Color(0xEB10301B),
                        Color(0xF00B120C)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("victory_celebration_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Full-screen tap-to-skip backdrop behind content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onContinueToRecap
                )
        )

        // Cascading celebratory confetti shower
        VictoryConfettiShower(modifier = Modifier.matchParentSize())

        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing radial emblem behind Dancing Mole King
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .scale(crestScale.value)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                GoldAccent.copy(alpha = 0.42f),
                                GoldGlow.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(2.dp, GoldAccent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                DancingMoleKingView(
                    modifier = Modifier.size(134.dp),
                    is3DGraphicsEnabled = is3DGraphicsEnabled
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = GoldAccent.copy(alpha = 0.18f),
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .scale(bannerScale.value)
                    .semantics(mergeDescendants = true) {}
            ) {
                Text(
                    text = if (gameMode == GameMode.BOSS_RUSH) {
                        "👑 MOLE KING DETHRONED!"
                    } else {
                        "🏔️ ALL PEAKS CLEARED!"
                    },
                    color = GoldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "VICTORY!",
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .scale(crestScale.value)
                    .testTag("victory_celebration_title")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${numberFormat.format(score)} PTS" + if (newRecordsCount > 0) {
                    "  •  🏆 $newRecordsCount NEW PB!"
                } else {
                    ""
                },
                color = Color(0xFFA5D6A7),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            OutlinedButton(
                onClick = onContinueToRecap,
                border = BorderStroke(1.4.dp, GoldAccent.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0x441B5E20),
                    contentColor = GoldAccent
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("victory_celebration_skip_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "VIEW VICTORY RECAP",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Skip to Victory Recap",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

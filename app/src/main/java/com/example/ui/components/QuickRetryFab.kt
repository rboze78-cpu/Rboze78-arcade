package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldAccent

/**
 * Compact Material 3 Floating Action Button mounted on the gameplay HUD
 * allowing instant restart of the current board layout without opening the mode menu.
 */
@Composable
fun QuickRetryFab(
    onQuickRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tapCount by remember { mutableIntStateOf(0) }
    val spinRotation = remember { Animatable(0f) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            spinRotation.snapTo(0f)
            spinRotation.animateTo(
                targetValue = -360f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
            spinRotation.snapTo(0f)
        }
    }

    FloatingActionButton(
        onClick = {
            tapCount++
            onQuickRetry()
        },
        shape = RoundedCornerShape(16.dp),
        containerColor = Color(0xF015331E),
        contentColor = GoldAccent,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 10.dp
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .border(
                width = 1.5.dp,
                color = GoldAccent.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp)
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "Quick Retry Current Board"
            }
            .testTag("quick_retry_fab")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Replay,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(spinRotation.value)
            )
            Text(
                text = "RETRY",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
        }
    }
}

package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.LuckySpinCatalog
import com.example.model.LuckySpinResult
import com.example.model.LuckySpinSegment
import com.example.model.LuckySpinStatus
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LuckySpinDialog(
    status: LuckySpinStatus,
    latestResult: LuckySpinResult?,
    isSpinning: Boolean,
    onSpinClick: () -> Unit,
    onSpinAnimationFinished: () -> Unit,
    onDismiss: () -> Unit
) {
    val segments = remember { LuckySpinCatalog.SEGMENTS }
    val sweepAngle = 360f / segments.size.toFloat()
    val wheelRotation = remember { Animatable(0f) }
    var lastAnimatedSpinKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isSpinning, latestResult) {
        if (isSpinning && latestResult != null) {
            val animKey = "${latestResult.spinDateStr}_${latestResult.totalSpinsCount}"
            if (lastAnimatedSpinKey != animKey) {
                lastAnimatedSpinKey = animKey
                val segmentCenterOffset = (latestResult.segment.index + 0.5f) * sweepAngle
                // Top pointer sits at -90 deg (270 deg in Canvas coordinates).
                // Desired startAngle = 270 - segmentCenterOffset modulo 360.
                val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
                val targetMod = (((270f - segmentCenterOffset) % 360f) + 360f) % 360f
                val delta = ((targetMod - currentMod) + 360f) % 360f
                val targetAngle = wheelRotation.value + (360f * 5f) + delta

                wheelRotation.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(
                        durationMillis = 3000,
                        easing = CubicBezierEasing(0.14f, 0.85f, 0.25f, 1f)
                    )
                )
                onSpinAnimationFinished()
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSpinning) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 500.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF172E1C),
                            MeadowDarkGreen,
                            BurrowDirtDark
                        )
                    )
                )
                .border(2.5.dp, GoldAccent, RoundedCornerShape(24.dp))
                .padding(16.dp)
                .testTag("lucky_spin_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text("🎡", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.lucky_spin_title),
                                color = GoldAccent,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = stringResource(R.string.lucky_spin_subtitle),
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSpinning,
                        modifier = Modifier
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("close_lucky_spin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Lucky Spin",
                            tint = Color.White
                        )
                    }
                }

                // Animated Wheel Canvas
                LuckySpinWheelCanvas(
                    segments = segments,
                    rotationDegrees = wheelRotation.value,
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .widthIn(max = 280.dp)
                        .aspectRatio(1f)
                        .testTag("lucky_spin_wheel_canvas")
                )

                // Reward Callout Banner (shown once spun or already claimed today)
                val bannerSegment = if (!isSpinning) latestResult?.segment else null
                if (bannerSegment != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (bannerSegment.isRare) Color(0x44FFD700) else Color(0x332E7D32),
                        border = BorderStroke(1.5.dp, GoldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lucky_spin_result_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(bannerSegment.iconEmoji, fontSize = 26.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (bannerSegment.isRare) "RARE PRIZE WON!" else "DAILY PRIZE WON!",
                                    color = GoldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = bannerSegment.rewardHeadline(),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                } else if (!status.canSpinToday && !status.lastRewardSummary.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x33000000),
                        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lucky_spin_cooldown_banner")
                    ) {
                        Text(
                            text = "${status.lastRewardEmoji ?: "🎁"} Today's Prize Claimed: ${status.lastRewardSummary}",
                            color = Color(0xFFC8E6C9),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Spin CTA Button (>= 48dp touch target)
                Button(
                    onClick = onSpinClick,
                    enabled = status.canSpinToday && !isSpinning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = BurrowDirtDark,
                        disabledContainerColor = Color(0x334CAF50),
                        disabledContentColor = Color(0xFFA5D6A7)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("lucky_spin_button")
                ) {
                    Text(
                        text = when {
                            isSpinning -> "SPINNING WHEEL... ✨"
                            status.canSpinToday -> "SPIN DAILY WHEEL 🎡"
                            else -> "ALREADY SPUN TODAY • COME BACK TOMORROW ⏰"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }

                // Compact Prize Legend
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x33000000),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "WHEEL REWARDS (1 FREE SPIN PER DAY)",
                            color = GoldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🪙 40–200 Coins",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "★ Rare Wild Card",
                                color = Color(0xFFE1BEE7),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "↩️ 2x Undo / 👁️ 2x Peek",
                                color = Color(0xFF90CAF9),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "👑 300 Coins + Wild!",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LuckySpinWheelCanvas(
    segments: List<LuckySpinSegment>,
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val diameter = size.minDimension
            val radius = diameter * 0.44f
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val sweep = 360f / segments.size.toFloat()

            // Outer golden glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldAccent.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.18f
                ),
                radius = radius * 1.18f,
                center = center
            )

            // Draw each wedge
            segments.forEachIndexed { index, seg ->
                val startAngle = rotationDegrees + (index * sweep)
                drawArc(
                    color = Color(seg.sliceColorHex),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawArc(
                    color = Color(0xAAFFF8E1),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Draw radial wedge label
                val midAngleDeg = startAngle + sweep / 2f
                val midRad = (midAngleDeg * PI / 180.0)
                val textRadius = radius * 0.63f
                val tx = center.x + (cos(midRad) * textRadius).toFloat()
                val ty = center.y + (sin(midRad) * textRadius).toFloat()

                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.translate(tx, ty)
                drawContext.canvas.nativeCanvas.rotate(midAngleDeg + 90f)
                labelPaint.color = Color(seg.accentColorHex).toArgb()
                labelPaint.textSize = (radius * 0.135f).coerceAtLeast(20f)
                drawContext.canvas.nativeCanvas.drawText(seg.shortLabel, 0f, 6f, labelPaint)
                drawContext.canvas.nativeCanvas.restore()
            }

            // Golden rim + decorative studs
            drawCircle(
                color = GoldAccent,
                radius = radius,
                center = center,
                style = Stroke(width = 7.dp.toPx())
            )
            for (i in segments.indices) {
                val studAngle = ((rotationDegrees + i * sweep) * PI / 180.0)
                val sx = center.x + (cos(studAngle) * radius).toFloat()
                val sy = center.y + (sin(studAngle) * radius).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = 3.5.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }

            // Center hub cap
            drawCircle(
                color = BurrowDirtDark,
                radius = radius * 0.21f,
                center = center
            )
            drawCircle(
                color = GoldAccent,
                radius = radius * 0.21f,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            // Top needle pointer triangle
            val tipY = center.y - radius + 12.dp.toPx()
            val baseY = center.y - radius - 14.dp.toPx()
            val pointerPath = Path().apply {
                moveTo(center.x, tipY)
                lineTo(center.x - 13.dp.toPx(), baseY)
                lineTo(center.x + 13.dp.toPx(), baseY)
                close()
            }
            drawPath(pointerPath, color = GoldAccent)
            drawPath(pointerPath, color = BurrowDirtDark, style = Stroke(width = 2.dp.toPx()))
        }

        // Center Hub Icon
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "👑", fontSize = 20.sp)
        }
    }
}

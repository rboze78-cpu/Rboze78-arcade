package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VideoAspectRatio
import com.example.model.VideoSlide
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.video.Mp4VideoExporter
import com.example.video.RenderedSlideLayer
import com.example.video.VideoTimelineEvaluator

@Composable
fun VideoPreviewPlayer(
    slides: List<VideoSlide>,
    slideDurationMs: Long,
    crossfadeMs: Long,
    aspectRatio: VideoAspectRatio,
    enableSparkles: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalDurationMs = remember(slides.size, slideDurationMs, crossfadeMs) {
        VideoTimelineEvaluator.computeTotalDurationMs(slides.size, slideDurationMs, crossfadeMs)
    }

    var isPlaying by remember { mutableStateOf(true) }
    var currentTimeMs by remember { mutableLongStateOf(0L) }

    // Keep playhead in valid bounds if user edits slides or duration
    LaunchedEffect(totalDurationMs) {
        if (totalDurationMs <= 0L) {
            currentTimeMs = 0L
        } else if (currentTimeMs > totalDurationMs) {
            currentTimeMs = 0L
        }
    }

    // Smooth frame clock loop when playing
    LaunchedEffect(isPlaying, totalDurationMs) {
        if (!isPlaying || totalDurationMs <= 0L) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaMs = ((frameNanos - lastFrameNanos) / 1_000_000L).coerceIn(0L, 100L)
                    val next = currentTimeMs + deltaMs
                    currentTimeMs = if (next >= totalDurationMs) 0L else next
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    // Asynchronously decode sampled preview bitmaps for the active storyboard slides
    val slideKey = remember(slides) { slides.map { it.id to it.source } }
    val previewBitmaps by produceState<Map<String, ImageBitmap>>(initialValue = emptyMap(), slideKey) {
        val loaded = LinkedHashMap<String, ImageBitmap>(slides.size)
        for (slide in slides) {
            try {
                val bmp = Mp4VideoExporter.decodeSampledBitmap(context, slide.source, maxDim = 720)
                loaded[slide.id] = bmp.asImageBitmap()
            } catch (_: Throwable) {
                // Skip unreadable URIs gracefully
            }
        }
        value = loaded
    }

    val snapshot = remember(slides, slideDurationMs, crossfadeMs, currentTimeMs, enableSparkles) {
        VideoTimelineEvaluator.evaluateFrame(
            slides = slides,
            slideDurationMs = slideDurationMs,
            crossfadeMs = crossfadeMs,
            timeMs = currentTimeMs,
            enableSparkles = enableSparkles
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF09160C))
            .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Theater Viewport fitted cleanly to chosen aspect ratio
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp),
            contentAlignment = Alignment.Center
        ) {
            val frameModifier = when (aspectRatio) {
                VideoAspectRatio.PORTRAIT_9_16 -> Modifier
                    .height(210.dp)
                    .aspectRatio(aspectRatio.aspectRatio)
                VideoAspectRatio.SQUARE_1_1 -> Modifier
                    .height(210.dp)
                    .aspectRatio(1f)
                VideoAspectRatio.LANDSCAPE_16_9 -> Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio.aspectRatio)
            }

            Box(
                modifier = frameModifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B1C0F))
                    .border(1.5.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .testTag("video_preview_viewport"),
                contentAlignment = Alignment.Center
            ) {
                if (snapshot == null) {
                    Text(
                        text = "Add photos or game art below to preview",
                        color = Color(0xFFA5D6A7),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    snapshot.outgoingLayer?.let { layer ->
                        PreviewAnimatedLayer(
                            layer = layer,
                            bitmap = previewBitmaps[layer.slide.id]
                        )
                    }
                    PreviewAnimatedLayer(
                        layer = snapshot.primaryLayer,
                        bitmap = previewBitmaps[snapshot.primaryLayer.slide.id]
                    )

                    // Subtle theater vignette matching exported MP4
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(0x4808160C),
                                    0.22f to Color.Transparent,
                                    0.70f to Color.Transparent,
                                    1f to Color(0x9108160C)
                                )
                            )
                    )

                    // Golden Sparkles overlay
                    if (snapshot.sparkles.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            for (sparkle in snapshot.sparkles) {
                                val cx = sparkle.xFrac * w
                                val cy = sparkle.yFrac * h
                                val r = sparkle.radiusDp.dp.toPx()
                                drawCircle(
                                    color = Color(0xFFFFE082).copy(alpha = sparkle.alpha * 0.38f),
                                    radius = r * 2.5f,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = Color(0xFFFFF8D2).copy(alpha = sparkle.alpha),
                                    radius = r * 0.72f,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }

                    // Active Slide Counter & Aspect Badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xAA0A190E)
                        ) {
                            Text(
                                text = "${snapshot.activeSlideIndex + 1} / ${slides.size}",
                                color = GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xAA0A190E)
                        ) {
                            Text(
                                text = aspectRatio.label,
                                color = Color(0xFFE8F5E9),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Caption Banner Overlay
                    val caption = snapshot.activeCaption.trim()
                    if (caption.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BurrowHole.copy(alpha = 0.85f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = caption,
                                color = Color(0xFFFFF8E1),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Transport Controls + Timeline Scrubber
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { isPlaying = !isPlaying },
                enabled = slides.isNotEmpty(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("video_play_pause_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = GoldAccent,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                            tint = BurrowDirtDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    currentTimeMs = 0L
                    isPlaying = true
                },
                enabled = slides.isNotEmpty(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("video_restart_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = "Restart preview",
                    tint = Color(0xFFC8E6C9),
                    modifier = Modifier.size(20.dp)
                )
            }

            Slider(
                value = if (totalDurationMs > 0L) currentTimeMs.toFloat() / totalDurationMs.toFloat() else 0f,
                onValueChange = { frac ->
                    isPlaying = false
                    currentTimeMs = (frac * totalDurationMs).toLong().coerceIn(0L, totalDurationMs)
                },
                enabled = slides.isNotEmpty() && totalDurationMs > 0L,
                colors = SliderDefaults.colors(
                    thumbColor = GoldAccent,
                    activeTrackColor = GoldAccent,
                    inactiveTrackColor = Color(0x44FFFFFF)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("video_timeline_scrubber")
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "${formatDuration(currentTimeMs)} / ${formatDuration(totalDurationMs)}",
                color = Color(0xFFE8F5E9),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PreviewAnimatedLayer(
    layer: RenderedSlideLayer,
    bitmap: ImageBitmap?
) {
    if (bitmap == null) return
    Image(
        bitmap = bitmap,
        contentDescription = layer.slide.source.displayTitle,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = layer.alpha.coerceIn(0f, 1f)
                scaleX = layer.transform.scale
                scaleY = layer.transform.scale
                translationX = size.width * layer.transform.offsetXFrac
                translationY = size.height * layer.transform.offsetYFrac
            }
    )
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}

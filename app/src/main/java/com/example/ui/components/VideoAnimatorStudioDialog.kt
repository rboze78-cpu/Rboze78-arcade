package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BuiltInArtwork
import com.example.model.VideoAspectRatio
import com.example.model.VideoSlide
import com.example.model.VideoStudioState
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowDirtLight
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowGrassGreen
import com.example.video.Mp4VideoExporter
import java.io.File
import kotlin.math.roundToInt

@Composable
fun VideoAnimatorStudioDialog(
    state: VideoStudioState,
    onAddUserPhotos: (List<Uri>) -> Unit,
    onAddBuiltInArtwork: (BuiltInArtwork) -> Unit,
    onMoveSlide: (String, Int) -> Unit,
    onRemoveSlide: (String) -> Unit,
    onCycleMotionPreset: (String) -> Unit,
    onUpdateSlideCaption: (String, String) -> Unit,
    onSelectDurationMs: (Long) -> Unit,
    onSelectAspectRatio: (VideoAspectRatio) -> Unit,
    onToggleSparkles: () -> Unit,
    onResetToStarterReel: () -> Unit,
    onExportMp4: () -> Unit,
    onCancelExport: () -> Unit,
    onSaveToMovies: () -> Unit,
    onSaveViaDocumentUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var editingCaptionSlide by remember { mutableStateOf<VideoSlide?>(null) }
    var captionDraft by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker for user gallery photos
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onAddUserPhotos(uris)
            }
        }
    )

    // Zero-permission SAF CreateDocument fallback for Android 7-9 (API < 29)
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                onSaveViaDocumentUri(uri)
            }
        }
    )

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = BurrowDirtDark,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, GoldAccent.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(10.dp)
                .testTag("video_animator_studio_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = BurrowDirtLight,
                            border = BorderStroke(1.5.dp, GoldAccent),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MovieCreation,
                                    contentDescription = "Video Animator Studio",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "VIDEO ANIMATOR STUDIO",
                                color = GoldAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Ken Burns motion, crossfades & MP4 export",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_video_studio_dialog")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x33000000),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Studio",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable Content Area (Preview + Controls + Storyboard)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Live Preview Player
                    VideoPreviewPlayer(
                        slides = state.slides,
                        slideDurationMs = state.slideDurationMs,
                        crossfadeMs = state.crossfadeMs,
                        aspectRatio = state.aspectRatio,
                        enableSparkles = state.enableSparkles
                    )

                    // 2. Add Photos & Built-In Artwork Strip
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.88f)),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ADD IMAGES TO TIMELINE",
                                    color = GoldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                TextButton(
                                    onClick = onResetToStarterReel,
                                    modifier = Modifier.testTag("studio_reset_reel_button")
                                ) {
                                    Text(
                                        text = "Reset Reel",
                                        color = Color(0xFFA5D6A7),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MeadowGrassGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_add_photos_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = "Add Photos",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "PICK PHOTOS FROM GALLERY",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Or tap Whack-A-Peak artwork:",
                                color = Color(0xFFC8E6C9),
                                fontSize = 10.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BuiltInArtwork.entries.forEach { art ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0x332E7D32),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .clickable { onAddBuiltInArtwork(art) }
                                            .testTag("studio_add_art_${art.id}")
                                    ) {
                                        Text(
                                            text = "+ ${art.title}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Video Format, Duration & Sparkle FX
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.88f)),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "FORMAT & ANIMATION",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VideoAspectRatio.entries.forEach { ratio ->
                                    val selected = state.aspectRatio == ratio
                                    StudioOptionChip(
                                        label = ratio.label,
                                        selected = selected,
                                        onClick = { onSelectAspectRatio(ratio) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_ratio_${ratio.name.lowercase()}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(2000L to "2s / slide", 3000L to "3s / slide", 4000L to "4s / slide").forEach { (ms, label) ->
                                    val selected = state.slideDurationMs == ms
                                    StudioOptionChip(
                                        label = label,
                                        selected = selected,
                                        onClick = { onSelectDurationMs(ms) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_duration_${ms}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Golden Sparkle Particles",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Switch(
                                    checked = state.enableSparkles,
                                    onCheckedChange = { onToggleSparkles() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = GoldAccent,
                                        checkedTrackColor = MeadowGrassGreen
                                    ),
                                    modifier = Modifier.testTag("studio_sparkles_switch")
                                )
                            }
                        }
                    }

                    // 4. Storyboard Slide Queue
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "STORYBOARD (${state.slides.size} SLIDES)",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        state.slides.forEachIndexed { idx, slide ->
                            StoryboardSlideRow(
                                index = idx,
                                totalCount = state.slides.size,
                                slide = slide,
                                onMoveUp = { onMoveSlide(slide.id, -1) },
                                onMoveDown = { onMoveSlide(slide.id, 1) },
                                onCycleMotion = { onCycleMotionPreset(slide.id) },
                                onEditCaption = {
                                    editingCaptionSlide = slide
                                    captionDraft = slide.caption
                                },
                                onRemove = { onRemoveSlide(slide.id) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 5. Export & Share Footer
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.exportError?.let { err ->
                        Text(
                            text = err,
                            color = BombOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    state.savedGalleryMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x334CAF50),
                            border = BorderStroke(1.dp, Color(0xFF66BB6A)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = Color(0xFFC8E6C9),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (state.isExporting) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BurrowHole)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rendering MP4 Video… ${(state.exportProgress * 100f).roundToInt()}%",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                                TextButton(
                                    onClick = onCancelExport,
                                    modifier = Modifier.testTag("studio_cancel_export_button")
                                ) {
                                    Text("Cancel", color = BombOrange, fontWeight = FontWeight.Bold)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { state.exportProgress.coerceIn(0f, 1f) },
                                color = GoldAccent,
                                trackColor = Color(0x33FFFFFF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    } else {
                        Button(
                            onClick = onExportMp4,
                            enabled = state.slides.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("studio_export_mp4_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MovieCreation,
                                contentDescription = null,
                                tint = BurrowDirtDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "EXPORT MP4 VIDEO",
                                color = BurrowDirtDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        val exportedPath = state.exportedVideoPath
                        if (exportedPath != null) {
                            val exportedFile = remember(exportedPath) { File(exportedPath) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            onSaveToMovies()
                                        } else {
                                            createDocumentLauncher.launch(
                                                state.exportedFileName ?: "whack_a_peak_reel.mp4"
                                            )
                                        }
                                    },
                                    border = BorderStroke(1.2.dp, GoldAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_save_gallery_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SaveAlt,
                                        contentDescription = "Save MP4",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SAVE MP4",
                                        color = GoldAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (exportedFile.exists()) {
                                            Mp4VideoExporter.launchShareIntent(context, exportedFile)
                                        }
                                    },
                                    border = BorderStroke(1.2.dp, Color(0xFF81C784)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_share_video_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share MP4",
                                        tint = Color(0xFFC8E6C9),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SHARE",
                                        color = Color(0xFFC8E6C9),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Caption Edit Dialog
    editingCaptionSlide?.let { targetSlide ->
        AlertDialog(
            onDismissRequest = { editingCaptionSlide = null },
            containerColor = BurrowDirtDark,
            title = {
                Text(
                    text = "Slide Caption",
                    color = GoldAccent,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                OutlinedTextField(
                    value = captionDraft,
                    onValueChange = { if (it.length <= 44) captionDraft = it },
                    label = { Text("Overlay Title (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_caption_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSlideCaption(targetSlide.id, captionDraft)
                        editingCaptionSlide = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text("Save", color = BurrowDirtDark, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCaptionSlide = null }) {
                    Text("Cancel", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun StudioOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) GoldAccent else Color(0x22FFFFFF),
        border = BorderStroke(1.dp, if (selected) GoldAccent else Color(0x44FFFFFF)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                color = if (selected) BurrowDirtDark else Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun StoryboardSlideRow(
    index: Int,
    totalCount: Int,
    slide: VideoSlide,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCycleMotion: () -> Unit,
    onEditCaption: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val thumb by produceState<ImageBitmap?>(initialValue = null, slide.id, slide.source) {
        value = try {
            Mp4VideoExporter.decodeSampledBitmap(context, slide.source, maxDim = 160).asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2E1E)),
        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_slide_row_$index")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BurrowHole)
                        .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb!!,
                            contentDescription = slide.source.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("${index + 1}", color = GoldAccent, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${index + 1}. ${slide.source.displayTitle}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x33FFB300),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clickable(onClick = onCycleMotion)
                                .testTag("studio_slide_motion_$index")
                        ) {
                            Text(
                                text = "${slide.motionPreset.iconEmoji} ${slide.motionPreset.label}",
                                color = GoldAccent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = slide.caption.ifBlank { "No title" },
                            color = Color(0xFFA5D6A7),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEditCaption,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit slide caption",
                        tint = Color(0xFFC8E6C9),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Move slide up",
                        tint = if (index > 0) GoldAccent else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onMoveDown,
                    enabled = index < totalCount - 1,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "Move slide down",
                        tint = if (index < totalCount - 1) GoldAccent else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onRemove,
                    enabled = totalCount > 1,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove slide",
                        tint = if (totalCount > 1) BombOrange else Color.Gray,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

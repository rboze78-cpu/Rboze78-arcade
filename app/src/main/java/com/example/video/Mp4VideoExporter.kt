package com.example.video

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import com.example.model.VideoAspectRatio
import com.example.model.VideoSlide
import com.example.model.VideoSlideSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

object Mp4VideoExporter {

    private const val VIDEO_MIME = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val FRAME_RATE = 30
    private const val I_FRAME_INTERVAL = 1
    private const val TIMEOUT_USEC = 10_000L

    suspend fun exportToMp4(
        context: Context,
        slides: List<VideoSlide>,
        slideDurationMs: Long,
        crossfadeMs: Long,
        aspectRatio: VideoAspectRatio,
        enableSparkles: Boolean,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.Default) {
        require(slides.isNotEmpty()) { "At least one image slide is required to export a video." }

        val width = aspectRatio.widthPx
        val height = aspectRatio.heightPx
        val totalDurationMs = VideoTimelineEvaluator.computeTotalDurationMs(
            slideCount = slides.size,
            slideDurationMs = slideDurationMs,
            crossfadeMs = crossfadeMs
        )
        val totalFrames = max(1, ((totalDurationMs / 1000.0) * FRAME_RATE).roundToInt())

        val decodedSlides = slides.associate { slide ->
            coroutineContext.ensureActive()
            slide.id to decodeSampledBitmap(context, slide.source, maxDim = max(width, height))
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean previous temporary exports beyond the newest 3 to keep cache tidy
        exportDir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(3)
            ?.forEach { it.delete() }

        val outFile = File(exportDir, "whack_a_peak_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: Surface? = null
        var muxerStarted = false

        try {
            val bitRate = when (aspectRatio) {
                VideoAspectRatio.SQUARE_1_1 -> 3_500_000
                VideoAspectRatio.PORTRAIT_9_16,
                VideoAspectRatio.LANDSCAPE_16_9 -> 4_500_000
            }

            val format = MediaFormat.createVideoFormat(VIDEO_MIME, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
            }

            codec = MediaCodec.createEncoderByType(VIDEO_MIME).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1

            // Reusable paints & matrices for fast frame rendering
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    height.toFloat(),
                    intArrayOf(
                        Color.argb(72, 8, 22, 12),
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        Color.argb(145, 8, 22, 12)
                    ),
                    floatArrayOf(0f, 0.22f, 0.70f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            val sparkleGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val sparkleCorePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 14, 34, 20)
            }
            val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(210, 255, 193, 7)
            }
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 248, 225)
                textSize = width * 0.044f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val matrix = Matrix()
            val densityScale = width / 360f

            var encodedFrameIndex = 0L

            fun drainEncoder(endOfStream: Boolean) {
                val activeCodec = codec ?: return
                val activeMuxer = muxer ?: return
                if (endOfStream) {
                    activeCodec.signalEndOfInputStream()
                }
                var tryAgainCount = 0
                while (true) {
                    val outputIndex = activeCodec.dequeueOutputBuffer(bufferInfo, TIMEOUT_USEC)
                    if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream || ++tryAgainCount > 200) break
                    } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (muxerStarted) {
                            throw IllegalStateException("Video encoder output format changed twice.")
                        }
                        trackIndex = activeMuxer.addTrack(activeCodec.outputFormat)
                        activeMuxer.start()
                        muxerStarted = true
                    } else if (outputIndex >= 0) {
                        tryAgainCount = 0
                        val encodedData = activeCodec.getOutputBuffer(outputIndex)
                            ?: throw IllegalStateException("Encoder outputBuffer $outputIndex was null.")
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size != 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            bufferInfo.presentationTimeUs = (encodedFrameIndex * 1_000_000L) / FRAME_RATE
                            encodedFrameIndex++
                            activeMuxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        activeCodec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val timeMs = ((frameIdx.toDouble() / FRAME_RATE) * 1000.0).roundToInt().toLong()
                val snapshot = VideoTimelineEvaluator.evaluateFrame(
                    slides = slides,
                    slideDurationMs = slideDurationMs,
                    crossfadeMs = crossfadeMs,
                    timeMs = timeMs,
                    enableSparkles = enableSparkles
                )

                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        inputSurface.lockHardwareCanvas()
                    } catch (_: Throwable) {
                        inputSurface.lockCanvas(null)
                    }
                } else {
                    inputSurface.lockCanvas(null)
                }

                try {
                    canvas.drawColor(Color.rgb(11, 28, 15))
                    if (snapshot != null) {
                        snapshot.outgoingLayer?.let { layer ->
                            decodedSlides[layer.slide.id]?.let { bmp ->
                                drawKenBurnsBitmap(canvas, bmp, layer, width, height, matrix, bitmapPaint)
                            }
                        }
                        decodedSlides[snapshot.primaryLayer.slide.id]?.let { bmp ->
                            drawKenBurnsBitmap(canvas, bmp, snapshot.primaryLayer, width, height, matrix, bitmapPaint)
                        }

                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)

                        for (sparkle in snapshot.sparkles) {
                            val cx = sparkle.xFrac * width
                            val cy = sparkle.yFrac * height
                            val r = sparkle.radiusDp * densityScale
                            val glowRadius = r * 3.4f
                            sparkleGlowPaint.shader = RadialGradient(
                                cx,
                                cy,
                                glowRadius.coerceAtLeast(1f),
                                intArrayOf(
                                    Color.argb((sparkle.alpha * 190).roundToInt(), 255, 224, 130),
                                    Color.TRANSPARENT
                                ),
                                null,
                                Shader.TileMode.CLAMP
                            )
                            canvas.drawCircle(cx, cy, glowRadius, sparkleGlowPaint)
                            sparkleCorePaint.color = Color.argb(
                                (sparkle.alpha * 255).roundToInt().coerceIn(0, 255),
                                255,
                                248,
                                210
                            )
                            canvas.drawCircle(cx, cy, r * 0.72f, sparkleCorePaint)
                        }

                        val caption = snapshot.activeCaption.trim()
                        if (caption.isNotEmpty()) {
                            drawCaptionBanner(canvas, caption, width, height, pillPaint, pillStrokePaint, captionPaint)
                        }
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)
                onProgress(((frameIdx + 1).toFloat() / totalFrames.toFloat()).coerceIn(0f, 0.99f))
            }

            drainEncoder(endOfStream = true)
            onProgress(1f)
            outFile
        } catch (t: Throwable) {
            if (outFile.exists()) outFile.delete()
            throw t
        } finally {
            decodedSlides.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            try {
                codec?.stop()
            } catch (_: Throwable) {}
            try {
                codec?.release()
            } catch (_: Throwable) {}
            try {
                inputSurface?.release()
            } catch (_: Throwable) {}
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Throwable) {}
            try {
                muxer?.release()
            } catch (_: Throwable) {}
        }
    }

    private fun drawKenBurnsBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        layer: RenderedSlideLayer,
        targetW: Int,
        targetH: Int,
        matrix: Matrix,
        paint: Paint
    ) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val baseScale = max(
            targetW.toFloat() / bitmap.width.toFloat(),
            targetH.toFloat() / bitmap.height.toFloat()
        )
        val totalScale = baseScale * layer.transform.scale
        val scaledW = bitmap.width * totalScale
        val scaledH = bitmap.height * totalScale
        val tx = (targetW - scaledW) * 0.5f + (layer.transform.offsetXFrac * targetW)
        val ty = (targetH - scaledH) * 0.5f + (layer.transform.offsetYFrac * targetH)

        matrix.reset()
        matrix.postScale(totalScale, totalScale)
        matrix.postTranslate(tx, ty)

        paint.alpha = (layer.alpha * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawBitmap(bitmap, matrix, paint)
    }

    private fun drawCaptionBanner(
        canvas: Canvas,
        caption: String,
        width: Int,
        height: Int,
        pillPaint: Paint,
        pillStrokePaint: Paint,
        textPaint: Paint
    ) {
        val maxTextWidth = width * 0.80f
        var display = caption
        while (display.length > 3 && textPaint.measureText(display) > maxTextWidth) {
            display = display.dropLast(2) + "…"
        }
        val textWidth = textPaint.measureText(display)
        val padH = width * 0.055f
        val padV = width * 0.028f
        val fm = textPaint.fontMetrics
        val textHeight = fm.descent - fm.ascent
        val pillWidth = (textWidth + padH * 2f).coerceAtMost(width * 0.90f)
        val pillHeight = textHeight + padV * 2f
        val cx = width * 0.5f
        val bottomMargin = height * 0.075f
        val rect = RectF(
            cx - pillWidth * 0.5f,
            height - bottomMargin - pillHeight,
            cx + pillWidth * 0.5f,
            height - bottomMargin
        )
        val radius = pillHeight * 0.45f
        canvas.drawRoundRect(rect, radius, radius, pillPaint)
        canvas.drawRoundRect(rect, radius, radius, pillStrokePaint)
        val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(display, cx, baseline, textPaint)
    }

    suspend fun decodeSampledBitmap(
        context: Context,
        source: VideoSlideSource,
        maxDim: Int = 1080
    ): Bitmap = withContext(Dispatchers.IO) {
        when (source) {
            is VideoSlideSource.BuiltInArt -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, source.artwork.resId, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, source.artwork.resId, opts)
                    ?: Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            }
            is VideoSlideSource.UserPhoto -> {
                val uri = Uri.parse(source.uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)

                val rotation = readExifRotation(context, uri)
                if (rotation != 0) {
                    val rotMatrix = Matrix().apply { postRotate(rotation.toFloat()) }
                    val rotated = Bitmap.createBitmap(
                        decoded,
                        0,
                        0,
                        decoded.width,
                        decoded.height,
                        rotMatrix,
                        true
                    )
                    if (rotated !== decoded && !decoded.isRecycled) {
                        decoded.recycle()
                    }
                    rotated
                } else {
                    decoded
                }
            }
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (width / sample > maxDim * 2 || height / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    suspend fun saveToMoviesMediaStore(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "MediaStore pending insertion requires Android 10 or higher."
            }
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/WhackAPeak")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry.")
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Could not open MediaStore output stream.")
                val publishValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(itemUri, publishValues, null, null)
                itemUri
            } catch (t: Throwable) {
                resolver.delete(itemUri, null, null)
                throw t
            }
        }
    }

    suspend fun copyFileToDocumentUri(
        context: Context,
        sourceFile: File,
        targetUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            } ?: throw IllegalStateException("Unable to open destination file.")
            Unit
        }
    }

    fun launchShareIntent(context: Context, videoFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            videoFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Whack-A-Peak Animated Video")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Animated Video").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

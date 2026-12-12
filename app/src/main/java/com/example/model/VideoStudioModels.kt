package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import com.example.audio.MusicTrack

enum class KenBurnsPreset(
    val label: String,
    val iconEmoji: String,
    val startScale: Float,
    val endScale: Float,
    val startOffsetX: Float,
    val endOffsetX: Float,
    val startOffsetY: Float,
    val endOffsetY: Float
) {
    ZOOM_IN(
        label = "Zoom In",
        iconEmoji = "🔍",
        startScale = 1.04f,
        endScale = 1.24f,
        startOffsetX = 0f,
        endOffsetX = 0f,
        startOffsetY = 0f,
        endOffsetY = 0f
    ),
    ZOOM_OUT(
        label = "Zoom Out",
        iconEmoji = "🔭",
        startScale = 1.24f,
        endScale = 1.04f,
        startOffsetX = 0f,
        endOffsetX = 0f,
        startOffsetY = 0f,
        endOffsetY = 0f
    ),
    PAN_LEFT(
        label = "Pan Left",
        iconEmoji = "⬅️",
        startScale = 1.18f,
        endScale = 1.18f,
        startOffsetX = 0.07f,
        endOffsetX = -0.07f,
        startOffsetY = 0f,
        endOffsetY = 0f
    ),
    PAN_RIGHT(
        label = "Pan Right",
        iconEmoji = "➡️",
        startScale = 1.18f,
        endScale = 1.18f,
        startOffsetX = -0.07f,
        endOffsetX = 0.07f,
        startOffsetY = 0f,
        endOffsetY = 0f
    ),
    DIAGONAL_DRIFT(
        label = "Drift",
        iconEmoji = "✨",
        startScale = 1.14f,
        endScale = 1.24f,
        startOffsetX = -0.05f,
        endOffsetX = 0.05f,
        startOffsetY = 0.04f,
        endOffsetY = -0.04f
    );

    fun next(): KenBurnsPreset {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class VideoAspectRatio(
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
    val aspectRatio: Float
) {
    PORTRAIT_9_16("9:16", 720, 1280, 9f / 16f),
    LANDSCAPE_16_9("16:9", 1280, 720, 16f / 9f),
    SQUARE_1_1("1:1", 720, 720, 1f)
}

enum class BuiltInArtwork(
    val id: String,
    val title: String,
    val defaultCaption: String,
    @DrawableRes val resId: Int
) {
    MEADOW_HILLS(
        id = "meadow",
        title = "Meadow Hills",
        defaultCaption = "Welcome to Whack-A-Peak!",
        resId = R.drawable.meadow_hills_banner
    ),
    MOLE_KING(
        id = "mole_king",
        title = "King Digsby",
        defaultCaption = "Whack Moles & Chain Combos",
        resId = R.drawable.img_mole_king_sprite
    ),
    MOLE_LAIR(
        id = "lair",
        title = "Crystal Lair",
        defaultCaption = "Brave the Boss Rush Lair",
        resId = R.drawable.img_mole_king_lair
    ),
    TROPHY_HALL(
        id = "trophy",
        title = "Trophy Hall",
        defaultCaption = "Claim the Royal Crown",
        resId = R.drawable.img_trophy_hall_banner
    ),
    ROYAL_EMBLEM(
        id = "emblem",
        title = "Peak Emblem",
        defaultCaption = "Whack-A-Peak Solitaire",
        resId = R.drawable.app_icon_mole_solitaire_1794200816790
    )
}

sealed class VideoSlideSource {
    abstract val displayTitle: String

    data class BuiltInArt(val artwork: BuiltInArtwork) : VideoSlideSource() {
        override val displayTitle: String get() = artwork.title
    }

    data class UserPhoto(val uriString: String, val label: String) : VideoSlideSource() {
        override val displayTitle: String get() = label
    }
}

data class VideoSlide(
    val id: String,
    val source: VideoSlideSource,
    val motionPreset: KenBurnsPreset = KenBurnsPreset.ZOOM_IN,
    val caption: String = ""
)

data class VideoStudioState(
    val isStudioOpen: Boolean = false,
    val slides: List<VideoSlide> = defaultStarterSlides(),
    val slideDurationMs: Long = 3000L,
    val crossfadeMs: Long = 600L,
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16,
    val enableSparkles: Boolean = true,
    val previewMusicTrack: MusicTrack = MusicTrack.MENU,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportedVideoPath: String? = null,
    val exportedFileName: String? = null,
    val savedGalleryMessage: String? = null,
    val exportError: String? = null
)

fun defaultStarterSlides(): List<VideoSlide> = listOf(
    VideoSlide(
        id = "starter_1",
        source = VideoSlideSource.BuiltInArt(BuiltInArtwork.MEADOW_HILLS),
        motionPreset = KenBurnsPreset.ZOOM_IN,
        caption = BuiltInArtwork.MEADOW_HILLS.defaultCaption
    ),
    VideoSlide(
        id = "starter_2",
        source = VideoSlideSource.BuiltInArt(BuiltInArtwork.MOLE_KING),
        motionPreset = KenBurnsPreset.PAN_RIGHT,
        caption = BuiltInArtwork.MOLE_KING.defaultCaption
    ),
    VideoSlide(
        id = "starter_3",
        source = VideoSlideSource.BuiltInArt(BuiltInArtwork.MOLE_LAIR),
        motionPreset = KenBurnsPreset.DIAGONAL_DRIFT,
        caption = BuiltInArtwork.MOLE_LAIR.defaultCaption
    ),
    VideoSlide(
        id = "starter_4",
        source = VideoSlideSource.BuiltInArt(BuiltInArtwork.TROPHY_HALL),
        motionPreset = KenBurnsPreset.ZOOM_OUT,
        caption = BuiltInArtwork.TROPHY_HALL.defaultCaption
    )
)

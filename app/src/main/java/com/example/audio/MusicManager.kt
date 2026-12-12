package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MusicTrack(
    val title: String,
    val description: String,
    val iconEmoji: String,
    val rawResId: Int
) {
    NONE(
        title = "Silent",
        description = "No background music",
        iconEmoji = "🔇",
        rawResId = 0
    ),
    MENU(
        title = "Sunny Meadow Tune",
        description = "Playful acoustic groove for menus & setup",
        iconEmoji = "🌱",
        rawResId = R.raw.bgm_menu
    ),
    GAMEPLAY(
        title = "Whack-A-Peak Arcade",
        description = "Upbeat syncopated tempo for fast whacks",
        iconEmoji = "⚡",
        rawResId = R.raw.bgm_gameplay
    ),
    VICTORY(
        title = "Royal Peak Fanfare",
        description = "Triumphant celebration for conquering peaks",
        iconEmoji = "👑",
        rawResId = R.raw.bgm_victory
    )
}

class MusicManager(private val context: Context? = null) {

    private val prefs = context?.getSharedPreferences("whack_a_peak_music_prefs", Context.MODE_PRIVATE)

    var isMusicEnabled: Boolean = prefs?.getBoolean(KEY_MUSIC_ENABLED, true) ?: true
        private set

    var musicVolume: Float = prefs?.getFloat(KEY_MUSIC_VOLUME, DEFAULT_MUSIC_VOLUME) ?: DEFAULT_MUSIC_VOLUME
        private set

    var currentTrack: MusicTrack = MusicTrack.NONE
        private set

    @Volatile
    private var activePlayer: MediaPlayer? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private var transitionJob: Job? = null

    companion object {
        private const val KEY_MUSIC_ENABLED = "key_music_enabled"
        private const val KEY_MUSIC_VOLUME = "key_music_volume"
        const val DEFAULT_MUSIC_VOLUME = 0.75f
    }

    /**
     * Plays the specified soundtrack with a smooth volume crossfade transition off the Main thread.
     */
    fun playTrack(track: MusicTrack, fadeDurationMs: Long = 300L) {
        if (currentTrack == track && activePlayer?.isPlaying == true) {
            return
        }

        currentTrack = track

        if (!isMusicEnabled || track == MusicTrack.NONE || context == null) {
            stopCurrentPlayerWithFade(fadeDurationMs)
            return
        }

        transitionJob?.cancel()
        transitionJob = scope.launch {
            try {
                // 1. Fade out current active player off the Main thread
                val oldPlayer = activePlayer
                activePlayer = null
                if (oldPlayer != null) {
                    try {
                        if (oldPlayer.isPlaying) {
                            val fadeSteps = 5
                            val stepDelay = (fadeDurationMs / 2) / fadeSteps
                            for (step in fadeSteps downTo 1) {
                                val v = (step.toFloat() / fadeSteps) * musicVolume
                                try {
                                    oldPlayer.setVolume(v, v)
                                } catch (_: Exception) {}
                                delay(stepDelay)
                            }
                            oldPlayer.stop()
                        }
                    } catch (_: Exception) {}
                    try {
                        oldPlayer.release()
                    } catch (_: Exception) {}
                }

                // 2. Instantiate and prepare new player asynchronously on Dispatchers.IO
                if (track.rawResId != 0) {
                    val newPlayer = MediaPlayer.create(context, track.rawResId) ?: return@launch
                    newPlayer.isLooping = true
                    newPlayer.setVolume(0f, 0f)
                    newPlayer.start()
                    activePlayer = newPlayer

                    // 3. Fade in new player
                    val fadeInSteps = 6
                    val inStepDelay = (fadeDurationMs / 2) / fadeInSteps
                    for (step in 1..fadeInSteps) {
                        val v = (step.toFloat() / fadeInSteps) * musicVolume
                        try {
                            newPlayer.setVolume(v, v)
                        } catch (_: Exception) {}
                        delay(inStepDelay)
                    }
                    try {
                        newPlayer.setVolume(musicVolume, musicVolume)
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {
                // Audio device fallback for headless environments or emulators
            }
        }
    }

    fun playMenuTheme() {
        playTrack(MusicTrack.MENU)
    }

    fun playGameplayTheme() {
        playTrack(MusicTrack.GAMEPLAY)
    }

    fun playVictoryTheme() {
        playTrack(MusicTrack.VICTORY)
    }

    /**
     * Sets music volume between 0.0f and 1.0f and updates active player immediately.
     */
    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        musicVolume = clamped
        prefs?.edit()?.putFloat(KEY_MUSIC_VOLUME, clamped)?.apply()

        if (isMusicEnabled && activePlayer?.isPlaying == true) {
            try {
                activePlayer?.setVolume(clamped, clamped)
            } catch (_: Exception) {}
        }
    }

    /**
     * Toggles music on/off. Pauses or resumes the current thematic track.
     */
    fun setMusicEnabled(enabled: Boolean) {
        isMusicEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_MUSIC_ENABLED, enabled)?.apply()

        if (!enabled) {
            try {
                activePlayer?.pause()
            } catch (_: Exception) {}
        } else {
            if (currentTrack != MusicTrack.NONE) {
                if (activePlayer != null) {
                    try {
                        activePlayer?.setVolume(musicVolume, musicVolume)
                        activePlayer?.start()
                    } catch (_: Exception) {
                        playTrack(currentTrack)
                    }
                } else {
                    playTrack(currentTrack)
                }
            }
        }
    }

    fun toggleMusic(): Boolean {
        setMusicEnabled(!isMusicEnabled)
        return isMusicEnabled
    }

    fun pause() {
        try {
            activePlayer?.pause()
        } catch (_: Exception) {}
    }

    fun resume() {
        if (isMusicEnabled && currentTrack != MusicTrack.NONE) {
            try {
                activePlayer?.start()
            } catch (_: Exception) {}
        }
    }

    private fun stopCurrentPlayerWithFade(fadeDurationMs: Long = 200L) {
        val player = activePlayer ?: return
        transitionJob?.cancel()
        transitionJob = scope.launch {
            try {
                val steps = 4
                val stepDelay = fadeDurationMs / steps
                for (s in steps downTo 1) {
                    val v = (s.toFloat() / steps) * musicVolume
                    try {
                        player.setVolume(v, v)
                    } catch (_: Exception) {}
                    delay(stepDelay)
                }
                player.stop()
                player.release()
            } catch (_: Exception) {} finally {
                activePlayer = null
            }
        }
    }

    fun release() {
        transitionJob?.cancel()
        try {
            activePlayer?.stop()
            activePlayer?.release()
            activePlayer = null
        } catch (_: Exception) {}
    }
}

package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SoundManager(context: Context? = null) {
    var isSoundEnabled: Boolean = true
    var soundVolume: Float = 1.0f

    @Volatile
    private var soundPool: SoundPool? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loadJob: Job? = null

    @Volatile private var soundIdWhack: Int = 0
    @Volatile private var soundIdStreak: Int = 0
    @Volatile private var soundIdBomb: Int = 0
    @Volatile private var soundIdLifeLost: Int = 0
    @Volatile private var soundIdPop: Int = 0
    @Volatile private var soundIdPeek: Int = 0
    @Volatile private var soundIdDraw: Int = 0
    @Volatile private var soundIdVictory: Int = 0

    init {
        if (context != null) {
            val appContext = context.applicationContext ?: context
            loadJob = ioScope.launch {
                try {
                    val audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()

                    val pool = SoundPool.Builder()
                        .setMaxStreams(8)
                        .setAudioAttributes(audioAttributes)
                        .build()

                    soundPool = pool
                    soundIdWhack = pool.load(appContext, R.raw.snd_whack, 1)
                    soundIdStreak = pool.load(appContext, R.raw.snd_streak, 1)
                    soundIdBomb = pool.load(appContext, R.raw.snd_bomb, 1)
                    soundIdLifeLost = pool.load(appContext, R.raw.snd_life_lost, 1)
                    soundIdPop = pool.load(appContext, R.raw.snd_pop, 1)
                    soundIdPeek = pool.load(appContext, R.raw.snd_peek, 1)
                    soundIdDraw = pool.load(appContext, R.raw.snd_draw, 1)
                    soundIdVictory = pool.load(appContext, R.raw.snd_victory, 1)
                } catch (_: Exception) {
                    // Graceful fallback if audio device unavailable
                }
            }
        }
    }

    private fun play(soundId: Int, rate: Float = 1.0f, volume: Float = 1.0f) {
        if (!isSoundEnabled || soundPool == null || soundId == 0) return
        try {
            val effVol = (volume * soundVolume).coerceIn(0f, 1f)
            soundPool?.play(soundId, effVol, effVol, 1, 0, rate.coerceIn(0.5f, 2.0f))
        } catch (_: Exception) {
            // Audio error ignored safely
        }
    }

    fun testSoundEffect() {
        play(soundIdWhack, rate = 1.1f, volume = 1.0f)
    }

    // 1. Successful card whack
    fun playWhack() {
        play(soundIdWhack, rate = 1.0f, volume = 0.95f)
    }

    // 2. Combo chain hits (pitch scales with streak level)
    fun playStreak(streakLevel: Int) {
        // Pitch steps up musically with each consecutive combo hit
        val rate = 1.0f + ((streakLevel - 1).coerceAtMost(8) * 0.12f)
        play(soundIdStreak, rate = rate, volume = 1.0f)
    }

    // 3. Bomb detonation (heavy explosive blast)
    fun playExplosion() {
        play(soundIdBomb, rate = 1.0f, volume = 1.0f)
    }

    // 4. Loss of life (metallic deflection & crack)
    fun playHeartLost() {
        play(soundIdLifeLost, rate = 1.0f, volume = 1.0f)
    }

    // 5. Gaining a life upon clearing a peak
    fun playHeartGained() {
        play(soundIdVictory, rate = 1.4f, volume = 0.9f)
    }

    // 6. Mole pop-up cue
    fun playMolePop() {
        play(soundIdPop, rate = 1.0f, volume = 0.8f)
    }

    // 7. Periscope Peek power-up
    fun playPeek() {
        play(soundIdPeek, rate = 1.0f, volume = 0.9f)
    }

    // 7b. Undo Move power-up
    fun playUndo() {
        play(soundIdDraw, rate = 1.35f, volume = 0.95f)
    }

    // 7c. Dedicated Wild Mallet Power-Up
    fun playWildPowerUp() {
        play(soundIdStreak, rate = 1.5f, volume = 1.0f)
    }

    // 7d. Dedicated Bomb Detonation
    fun playBombDetonation() {
        play(soundIdBomb, rate = 1.0f, volume = 1.0f)
    }

    // 8. Stock card draw / flip
    fun playCardDraw() {
        play(soundIdDraw, rate = 1.0f, volume = 0.7f)
    }

    // 9. Mismatch / Deflection
    fun playMismatch() {
        play(soundIdLifeLost, rate = 1.25f, volume = 0.85f)
    }

    // 10. Joker Wild activation
    fun playJokerWild() {
        play(soundIdStreak, rate = 1.5f, volume = 1.0f)
    }

    // 11. Golden Mole Bonus
    fun playGoldenBonus() {
        play(soundIdVictory, rate = 1.25f, volume = 1.0f)
    }

    // 12. Peak Cleared Fanfare
    fun playPeakCleared() {
        play(soundIdVictory, rate = 1.1f, volume = 1.0f)
    }

    // 13. Game Victory
    fun playVictory() {
        play(soundIdVictory, rate = 1.0f, volume = 1.0f)
    }

    // 14. Hint chime
    fun playHint() {
        play(soundIdPeek, rate = 1.4f, volume = 0.95f)
    }

    // 15. Daily Mission Completed fanfare
    fun playMissionCompleted() {
        play(soundIdVictory, rate = 1.35f, volume = 1.0f)
    }

    // 16. Coin Reward jingle
    fun playCoinReward() {
        play(soundIdStreak, rate = 1.6f, volume = 0.95f)
    }

    // 17. Triumphant Victory Fanfare (Multi-pitch ascending brass celebration arpeggio)
    fun playVictoryFanfare() {
        if (!isSoundEnabled || soundPool == null) return
        try {
            play(soundIdVictory, rate = 1.0f, volume = 1.0f)
            play(soundIdStreak, rate = 1.4f, volume = 0.85f)
            play(soundIdPeek, rate = 1.8f, volume = 0.75f)
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    fun release() {
        loadJob?.cancel()
        ioScope.cancel()
        try {
            soundPool?.release()
            soundPool = null
        } catch (_: Exception) {
        }
    }
}

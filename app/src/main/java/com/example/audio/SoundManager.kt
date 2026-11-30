package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R

enum class SoundEffect {
    DICE_ROLL,
    DICE_SHAKE,
    DICE_TICK,
    DICE_LAND,
    DICE_SIX,
    TOKEN_MOVE,
    CAPTURE,
    ELIMINATION,
    POWERUP,
    TREASURE,
    HOME_ENTER,
    VICTORY,
    BUTTON_TAP
}

class SoundManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundEffect, Int>()
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startMusicIfNeeded() else stopMusic()
        }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        soundIds[SoundEffect.DICE_ROLL] = pool.load(context, R.raw.sfx_dice_roll, 1)
        soundIds[SoundEffect.DICE_SHAKE] = pool.load(context, R.raw.sfx_dice_shake, 1)
        soundIds[SoundEffect.DICE_TICK] = pool.load(context, R.raw.sfx_dice_tick, 1)
        soundIds[SoundEffect.DICE_LAND] = pool.load(context, R.raw.sfx_dice_land, 1)
        soundIds[SoundEffect.DICE_SIX] = pool.load(context, R.raw.sfx_dice_six, 1)
        soundIds[SoundEffect.TOKEN_MOVE] = pool.load(context, R.raw.sfx_token_move, 1)
        soundIds[SoundEffect.CAPTURE] = pool.load(context, R.raw.sfx_capture, 1)
        soundIds[SoundEffect.ELIMINATION] = pool.load(context, R.raw.sfx_elimination, 1)
        soundIds[SoundEffect.POWERUP] = pool.load(context, R.raw.sfx_powerup, 1)
        soundIds[SoundEffect.TREASURE] = pool.load(context, R.raw.sfx_treasure, 1)
        soundIds[SoundEffect.HOME_ENTER] = pool.load(context, R.raw.sfx_home_enter, 1)
        soundIds[SoundEffect.VICTORY] = pool.load(context, R.raw.sfx_victory, 1)
        soundIds[SoundEffect.BUTTON_TAP] = pool.load(context, R.raw.sfx_button_tap, 1)
        soundPool = pool
    }

    fun play(effect: SoundEffect, rate: Float = 1.0f, volume: Float = 0.85f) {
        if (!soundEnabled) return
        val id = soundIds[effect] ?: return
        soundPool?.play(id, volume, volume, 1, 0, rate.coerceIn(0.6f, 1.5f))
    }

    fun playDiceTick(stepIndex: Int) {
        if (!soundEnabled) return
        val rate = 0.9f + ((stepIndex % 4) * 0.08f)
        play(SoundEffect.DICE_TICK, rate = rate, volume = 0.55f)
    }

    private fun startMusicIfNeeded() {
        if (mediaPlayer != null) {
            if (mediaPlayer?.isPlaying == false) mediaPlayer?.start()
            return
        }
        runCatching {
            mediaPlayer = MediaPlayer.create(context, R.raw.bgm_arcade_loop)?.apply {
                isLooping = true
                setVolume(0.28f, 0.28f)
                start()
            }
        }
    }

    private fun stopMusic() {
        runCatching {
            mediaPlayer?.pause()
        }
    }

    fun pauseAudio() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    fun resumeAudio() {
        if (musicEnabled) startMusicIfNeeded()
    }

    fun release() {
        runCatching {
            soundPool?.release()
            soundPool = null
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }
}

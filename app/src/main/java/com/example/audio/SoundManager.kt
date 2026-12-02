package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
    BUTTON_TAP,
    PORTAL_WARP,
    SPECIAL_ABILITY
}

enum class MusicSourceKind {
    BUNDLED_DEFAULT,
    CUSTOM_URI,
    FALLBACK_DEFAULT
}

data class MusicTrackEntry(
    val uri: String,
    val displayName: String
)

data class MusicPlaybackStatus(
    val isPlaying: Boolean = false,
    val isPreviewActive: Boolean = false,
    val isPreparing: Boolean = false,
    val activeSourceKind: MusicSourceKind = MusicSourceKind.BUNDLED_DEFAULT,
    val activeUri: String? = null,
    val fallbackNotice: String? = null,
    val activeTrackIndex: Int = 0,
    val trackCount: Int = 0
)

/**
 * Abstraction over Android MediaPlayer so SoundManager playback lifecycle, single-player
 * enforcement, async preparation, playlist auto-advance, and error fallback can be tested deterministically.
 */
interface MusicPlayerHandle {
    val isPlaying: Boolean
    fun setAudioAttributes(attributes: AudioAttributes)
    fun setDataSource(context: Context, uri: Uri)
    fun setLooping(looping: Boolean)
    fun setVolume(leftVolume: Float, rightVolume: Float)
    fun setOnPreparedListener(listener: () -> Unit)
    fun setOnErrorListener(listener: (what: Int, extra: Int) -> Boolean)
    fun setOnCompletionListener(listener: () -> Unit) {}
    fun prepareAsync()
    fun start()
    fun pause()
    fun stop()
    fun release()
}

interface MusicPlayerFactory {
    fun createFromRaw(context: Context, rawResId: Int): MusicPlayerHandle?
    fun createEmpty(): MusicPlayerHandle
}

private class AndroidMusicPlayerHandle(
    private val player: MediaPlayer
) : MusicPlayerHandle {
    override val isPlaying: Boolean
        get() = runCatching { player.isPlaying }.getOrDefault(false)

    override fun setAudioAttributes(attributes: AudioAttributes) {
        player.setAudioAttributes(attributes)
    }

    override fun setDataSource(context: Context, uri: Uri) {
        player.setDataSource(context, uri)
    }

    override fun setLooping(looping: Boolean) {
        player.isLooping = looping
    }

    override fun setVolume(leftVolume: Float, rightVolume: Float) {
        player.setVolume(leftVolume, rightVolume)
    }

    override fun setOnPreparedListener(listener: () -> Unit) {
        player.setOnPreparedListener { listener() }
    }

    override fun setOnErrorListener(listener: (what: Int, extra: Int) -> Boolean) {
        player.setOnErrorListener { _, what, extra -> listener(what, extra) }
    }

    override fun setOnCompletionListener(listener: () -> Unit) {
        player.setOnCompletionListener { listener() }
    }

    override fun prepareAsync() {
        player.prepareAsync()
    }

    override fun start() {
        player.start()
    }

    override fun pause() {
        player.pause()
    }

    override fun stop() {
        player.stop()
    }

    override fun release() {
        player.release()
    }
}

private object DefaultMusicPlayerFactory : MusicPlayerFactory {
    override fun createFromRaw(context: Context, rawResId: Int): MusicPlayerHandle? {
        return MediaPlayer.create(context, rawResId)?.let { AndroidMusicPlayerHandle(it) }
    }

    override fun createEmpty(): MusicPlayerHandle = AndroidMusicPlayerHandle(MediaPlayer())
}

class SoundManager(
    private val context: Context,
    private val musicPlayerFactory: MusicPlayerFactory = DefaultMusicPlayerFactory
) {

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundEffect, Int>()

    private var musicPlayer: MusicPlayerHandle? = null
    private var loadedSourceKey: String? = null
    private var isPlayerPrepared: Boolean = false
    private var isPreparing: Boolean = false
    private var isPreviewMode: Boolean = false
    private var isAudioPausedByLifecycle: Boolean = false
    private var resumeAfterFocusLoss: Boolean = false
    private var isDucked: Boolean = false
    private var audioFocusGranted: Boolean = false

    private var playlistTracks: List<MusicTrackEntry> = emptyList()
    private var activePlaylistIndex: Int = 0
    private var onActiveTrackChangedListener: ((Int) -> Unit)? = null

    private val audioManager: AudioManager? =
        runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()

    private val musicAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var focusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                audioFocusGranted = false
                resumeAfterFocusLoss = false
                isPreviewMode = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                resumeAfterFocusLoss = shouldPlayMusic() && (musicPlayer?.isPlaying == true || isPreparing)
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                isDucked = true
                applyCurrentMusicVolume()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusGranted = true
                isDucked = false
                applyCurrentMusicVolume()
                if (resumeAfterFocusLoss && !isAudioPausedByLifecycle && shouldPlayMusic()) {
                    resumeAfterFocusLoss = false
                    startOrPrepareMusic()
                }
            }
        }
    }

    private val _playbackStatus = MutableStateFlow(MusicPlaybackStatus())
    val playbackStatus: StateFlow<MusicPlaybackStatus> = _playbackStatus.asStateFlow()

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var sfxVolume: Float = 0.85f
        set(value) {
            field = value.coerceIn(0f, 1f)
        }

    @Volatile
    var musicVolume: Float = 0.40f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyCurrentMusicVolume()
        }

    @Volatile
    var customMusicUri: String? = null
        set(value) {
            val normalized = value?.takeIf { it.isNotBlank() }
            if (field == normalized) return
            field = normalized
            val shouldContinue = shouldPlayMusic()
            releaseMusicPlayer()
            if (shouldContinue && !isAudioPausedByLifecycle) {
                startOrPrepareMusic()
            } else {
                updateStatus(
                    isPlaying = false,
                    isPreparing = false,
                    sourceKind = if (normalized != null) MusicSourceKind.CUSTOM_URI else MusicSourceKind.BUNDLED_DEFAULT,
                    uri = normalized,
                    fallbackNotice = null
                )
            }
        }

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            val changed = field != value
            field = value
            if (value) {
                isPreviewMode = false
                if (!isAudioPausedByLifecycle) {
                    startOrPrepareMusic()
                }
            } else if (!isPreviewMode || changed) {
                isPreviewMode = false
                pauseAndStopPlayback()
            }
        }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        runCatching {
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
    }

    fun setOnActiveTrackChangedListener(listener: ((Int) -> Unit)?) {
        onActiveTrackChangedListener = listener
    }

    fun setPlaylist(tracks: List<MusicTrackEntry>, selectedIndex: Int) {
        val limited = tracks.filter { it.uri.isNotBlank() }.take(5)
        val clampedIndex = if (limited.isEmpty()) 0 else selectedIndex.coerceIn(0, limited.lastIndex)
        val prevSize = playlistTracks.size
        val playlistChanged = playlistTracks != limited
        playlistTracks = limited
        activePlaylistIndex = clampedIndex

        val targetUri = limited.getOrNull(clampedIndex)?.uri
        val multiModeChanged = (prevSize <= 1 && limited.size > 1) || (prevSize > 1 && limited.size <= 1)

        if (customMusicUri != targetUri) {
            customMusicUri = targetUri
        } else if (multiModeChanged || playlistChanged) {
            if (shouldPlayMusic() && !isAudioPausedByLifecycle && musicPlayer != null) {
                musicPlayer?.setLooping(limited.size <= 1)
            }
            updateStatus(
                isPlaying = _playbackStatus.value.isPlaying,
                isPreparing = _playbackStatus.value.isPreparing,
                sourceKind = _playbackStatus.value.activeSourceKind,
                uri = _playbackStatus.value.activeUri,
                fallbackNotice = _playbackStatus.value.fallbackNotice
            )
        }
    }

    fun nextTrack(triggerPreviewIfStopped: Boolean = false) {
        stepTrack(delta = 1, triggerPreviewIfStopped = triggerPreviewIfStopped)
    }

    fun previousTrack(triggerPreviewIfStopped: Boolean = false) {
        stepTrack(delta = -1, triggerPreviewIfStopped = triggerPreviewIfStopped)
    }

    fun playTrackAt(index: Int, triggerPreviewIfStopped: Boolean = false) {
        if (playlistTracks.isEmpty()) return
        val clamped = index.coerceIn(0, playlistTracks.lastIndex)
        activePlaylistIndex = clamped
        onActiveTrackChangedListener?.invoke(clamped)
        if (triggerPreviewIfStopped && !musicEnabled) {
            isAudioPausedByLifecycle = false
            isPreviewMode = true
        }
        val uri = playlistTracks[clamped].uri
        if (customMusicUri != uri) {
            customMusicUri = uri
        } else if (shouldPlayMusic() && !isAudioPausedByLifecycle) {
            startOrPrepareMusic(forceNewIfEnded = true)
        }
    }

    private fun stepTrack(delta: Int, triggerPreviewIfStopped: Boolean) {
        if (playlistTracks.isEmpty()) return
        val size = playlistTracks.size
        val nextIdx = ((activePlaylistIndex + delta) % size + size) % size
        playTrackAt(nextIdx, triggerPreviewIfStopped = triggerPreviewIfStopped)
    }

    fun play(effect: SoundEffect, rate: Float = 1.0f, volume: Float = 0.85f) {
        if (!soundEnabled) return
        val scaledVol = (volume * sfxVolume).coerceIn(0f, 1f)
        if (scaledVol <= 0.001f) return

        val (resolvedEffect, adjustedRate) = when (effect) {
            SoundEffect.PORTAL_WARP -> SoundEffect.POWERUP to 1.32f
            SoundEffect.SPECIAL_ABILITY -> SoundEffect.TREASURE to 1.18f
            else -> effect to rate
        }

        val id = soundIds[resolvedEffect] ?: return
        soundPool?.play(id, scaledVol, scaledVol, 1, 0, adjustedRate.coerceIn(0.55f, 1.6f))
    }

    fun playDiceTick(stepIndex: Int) {
        if (!soundEnabled) return
        val rate = 0.9f + ((stepIndex % 4) * 0.08f)
        play(SoundEffect.DICE_TICK, rate = rate, volume = 0.55f)
    }

    fun playPortal() {
        play(SoundEffect.PORTAL_WARP, volume = 0.9f)
    }

    fun playSpecialAbility() {
        play(SoundEffect.SPECIAL_ABILITY, volume = 0.92f)
    }

    fun previewMusic() {
        isAudioPausedByLifecycle = false
        isPreviewMode = true
        startOrPrepareMusic(forceNewIfEnded = false)
    }

    fun pausePreviewOrMusic() {
        isPreviewMode = false
        pauseAndStopPlayback()
    }

    fun stopPreviewIfActive() {
        if (!isPreviewMode) return
        isPreviewMode = false
        if (!musicEnabled) {
            pauseAndStopPlayback()
        } else {
            updateStatus(
                isPlaying = musicPlayer?.isPlaying == true,
                isPreparing = isPreparing,
                sourceKind = _playbackStatus.value.activeSourceKind,
                uri = _playbackStatus.value.activeUri,
                fallbackNotice = _playbackStatus.value.fallbackNotice
            )
        }
    }

    fun clearFallbackNotice() {
        _playbackStatus.value = _playbackStatus.value.copy(fallbackNotice = null)
    }

    fun pauseAudio() {
        isAudioPausedByLifecycle = true
        isPreviewMode = false
        pauseInternal()
    }

    fun resumeAudio() {
        isAudioPausedByLifecycle = false
        if (musicEnabled) {
            startOrPrepareMusic()
        }
    }

    fun release() {
        isPreviewMode = false
        abandonAudioFocus()
        runCatching {
            soundPool?.release()
            soundPool = null
        }
        releaseMusicPlayer()
    }

    private fun shouldPlayMusic(): Boolean = musicEnabled || isPreviewMode

    private fun shouldLoopSingleTrack(): Boolean = playlistTracks.size <= 1

    private fun effectiveMusicVolume(): Float {
        val base = musicVolume.coerceIn(0f, 1f)
        return if (isDucked) (base * 0.3f).coerceIn(0f, 1f) else base
    }

    private fun applyCurrentMusicVolume() {
        val vol = effectiveMusicVolume()
        runCatching {
            if (isPlayerPrepared) {
                musicPlayer?.setVolume(vol, vol)
            }
        }
    }

    private fun startOrPrepareMusic(forceNewIfEnded: Boolean = false) {
        if (!shouldPlayMusic()) return
        requestAudioFocus()

        val desiredUri = customMusicUri
        val desiredKey = desiredUri ?: BUNDLED_KEY

        val existing = musicPlayer
        if (existing != null && loadedSourceKey == desiredKey && !forceNewIfEnded) {
            if (isPlayerPrepared && !existing.isPlaying) {
                applyCurrentMusicVolume()
                runCatching { existing.start() }
                updateStatus(
                    isPlaying = true,
                    isPreparing = false,
                    sourceKind = if (desiredUri != null) MusicSourceKind.CUSTOM_URI else MusicSourceKind.BUNDLED_DEFAULT,
                    uri = desiredUri,
                    fallbackNotice = _playbackStatus.value.fallbackNotice
                )
            }
            return
        }

        // Always release any existing player first to guarantee zero overlapping audio.
        releaseMusicPlayer()

        if (desiredUri != null) {
            startCustomUriAsync(desiredUri)
        } else {
            startBundledDefault(fallbackReason = null)
        }
    }

    private fun startCustomUriAsync(uriString: String) {
        val parsedUri = runCatching { Uri.parse(uriString) }.getOrNull()
        if (parsedUri == null) {
            startBundledDefault(fallbackReason = "Saved audio track was invalid. Playing default arcade music.")
            return
        }

        val player = musicPlayerFactory.createEmpty()
        musicPlayer = player
        loadedSourceKey = uriString
        isPlayerPrepared = false
        isPreparing = true

        updateStatus(
            isPlaying = false,
            isPreparing = true,
            sourceKind = MusicSourceKind.CUSTOM_URI,
            uri = uriString,
            fallbackNotice = null
        )

        try {
            player.setAudioAttributes(musicAudioAttributes)
            player.setLooping(shouldLoopSingleTrack())
            player.setOnCompletionListener {
                if (musicPlayer !== player) return@setOnCompletionListener
                if (playlistTracks.size > 1 && shouldPlayMusic() && !isAudioPausedByLifecycle) {
                    val nextIdx = (activePlaylistIndex + 1) % playlistTracks.size
                    activePlaylistIndex = nextIdx
                    onActiveTrackChangedListener?.invoke(nextIdx)
                    val nextUri = playlistTracks[nextIdx].uri
                    customMusicUri = nextUri
                    // Even if nextUri equals current (identical uri edge case), ensure it replays
                    if (musicPlayer == null || loadedSourceKey != nextUri) {
                        startOrPrepareMusic(forceNewIfEnded = true)
                    }
                }
            }
            player.setOnPreparedListener {
                if (musicPlayer !== player) return@setOnPreparedListener
                isPlayerPrepared = true
                isPreparing = false
                if (shouldPlayMusic() && !isAudioPausedByLifecycle) {
                    applyCurrentMusicVolume()
                    runCatching { player.start() }
                    updateStatus(
                        isPlaying = true,
                        isPreparing = false,
                        sourceKind = MusicSourceKind.CUSTOM_URI,
                        uri = uriString,
                        fallbackNotice = null
                    )
                } else {
                    updateStatus(
                        isPlaying = false,
                        isPreparing = false,
                        sourceKind = MusicSourceKind.CUSTOM_URI,
                        uri = uriString,
                        fallbackNotice = null
                    )
                }
            }
            player.setOnErrorListener { _, _ ->
                if (musicPlayer !== player) return@setOnErrorListener true
                releaseMusicPlayer()
                if (shouldPlayMusic() && !isAudioPausedByLifecycle) {
                    startBundledDefault(fallbackReason = "Custom MP3 is unavailable. Switched to default arcade music.")
                } else {
                    updateStatus(
                        isPlaying = false,
                        isPreparing = false,
                        sourceKind = MusicSourceKind.FALLBACK_DEFAULT,
                        uri = null,
                        fallbackNotice = "Custom MP3 is unavailable. Switched to default arcade music."
                    )
                }
                true
            }
            player.setDataSource(context, parsedUri)
            player.prepareAsync()
        } catch (_: Exception) {
            releaseMusicPlayer()
            startBundledDefault(fallbackReason = "Could not open selected MP3. Switched to default arcade music.")
        }
    }

    private fun startBundledDefault(fallbackReason: String?) {
        releaseMusicPlayer()
        val player = runCatching {
            musicPlayerFactory.createFromRaw(context, R.raw.bgm_arcade_loop)
        }.getOrNull()

        if (player == null) {
            updateStatus(
                isPlaying = false,
                isPreparing = false,
                sourceKind = if (fallbackReason != null) MusicSourceKind.FALLBACK_DEFAULT else MusicSourceKind.BUNDLED_DEFAULT,
                uri = null,
                fallbackNotice = fallbackReason
            )
            return
        }

        musicPlayer = player
        loadedSourceKey = BUNDLED_KEY
        isPlayerPrepared = true
        isPreparing = false
        runCatching {
            player.setLooping(true)
            val vol = effectiveMusicVolume()
            player.setVolume(vol, vol)
            if (shouldPlayMusic() && !isAudioPausedByLifecycle) {
                player.start()
            }
        }
        updateStatus(
            isPlaying = shouldPlayMusic() && !isAudioPausedByLifecycle,
            isPreparing = false,
            sourceKind = if (fallbackReason != null) MusicSourceKind.FALLBACK_DEFAULT else MusicSourceKind.BUNDLED_DEFAULT,
            uri = null,
            fallbackNotice = fallbackReason
        )
    }

    private fun pauseInternal() {
        runCatching {
            if (isPlayerPrepared && musicPlayer?.isPlaying == true) {
                musicPlayer?.pause()
            }
        }
        updateStatus(
            isPlaying = false,
            isPreparing = false,
            sourceKind = _playbackStatus.value.activeSourceKind,
            uri = _playbackStatus.value.activeUri,
            fallbackNotice = _playbackStatus.value.fallbackNotice
        )
    }

    private fun pauseAndStopPlayback() {
        pauseInternal()
        if (!musicEnabled && !isPreviewMode) {
            abandonAudioFocus()
        }
    }

    private fun releaseMusicPlayer() {
        val current = musicPlayer
        musicPlayer = null
        loadedSourceKey = null
        isPlayerPrepared = false
        isPreparing = false
        if (current != null) {
            runCatching {
                if (current.isPlaying) current.stop()
            }
            runCatching {
                current.release()
            }
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        if (audioFocusGranted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(musicAudioAttributes)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { focusRequest = it }
            audioFocusGranted = am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioFocusGranted = am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (!audioFocusGranted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusChangeListener)
        }
        audioFocusGranted = false
    }

    private fun updateStatus(
        isPlaying: Boolean,
        isPreparing: Boolean,
        sourceKind: MusicSourceKind,
        uri: String?,
        fallbackNotice: String?
    ) {
        _playbackStatus.value = MusicPlaybackStatus(
            isPlaying = isPlaying,
            isPreviewActive = isPreviewMode && (isPlaying || isPreparing),
            isPreparing = isPreparing,
            activeSourceKind = sourceKind,
            activeUri = uri,
            fallbackNotice = fallbackNotice,
            activeTrackIndex = activePlaylistIndex,
            trackCount = playlistTracks.size
        )
    }

    companion object {
        private const val BUNDLED_KEY = "__bundled_arcade_loop__"
    }
}

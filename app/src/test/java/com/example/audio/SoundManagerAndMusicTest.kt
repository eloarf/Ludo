package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoundManagerAndMusicTest {

    private class FakeMusicPlayerHandle(
        val id: Int,
        val isBundled: Boolean,
        var throwOnSetDataSource: Boolean = false
    ) : MusicPlayerHandle {
        override var isPlaying: Boolean = false
        var released: Boolean = false
        var stopped: Boolean = false
        var isLoopingEnabled: Boolean = false
        var leftVol: Float = -1f
        var rightVol: Float = -1f
        var preparedAsyncCalled: Boolean = false
        var dataSourceUri: Uri? = null
        private var preparedListener: (() -> Unit)? = null
        private var errorListener: ((Int, Int) -> Boolean)? = null

        override fun setAudioAttributes(attributes: AudioAttributes) = Unit

        override fun setDataSource(context: Context, uri: Uri) {
            if (throwOnSetDataSource) {
                throw IllegalArgumentException("Unreadable URI")
            }
            dataSourceUri = uri
        }

        override fun setLooping(looping: Boolean) {
            this.isLoopingEnabled = looping
        }

        override fun setVolume(leftVolume: Float, rightVolume: Float) {
            leftVol = leftVolume
            rightVol = rightVolume
        }

        override fun setOnPreparedListener(listener: () -> Unit) {
            preparedListener = listener
        }

        override fun setOnErrorListener(listener: (what: Int, extra: Int) -> Boolean) {
            errorListener = listener
        }

        override fun prepareAsync() {
            preparedAsyncCalled = true
        }

        override fun start() {
            isPlaying = true
        }

        override fun pause() {
            isPlaying = false
        }

        override fun stop() {
            stopped = true
            isPlaying = false
        }

        override fun release() {
            released = true
            isPlaying = false
        }

        fun simulatePrepared() {
            preparedListener?.invoke()
        }

        fun simulateError(what: Int = 1, extra: Int = -1004) {
            errorListener?.invoke(what, extra)
        }
    }

    private class FakeMusicPlayerFactory : MusicPlayerFactory {
        val createdRawPlayers = mutableListOf<FakeMusicPlayerHandle>()
        val createdEmptyPlayers = mutableListOf<FakeMusicPlayerHandle>()
        var failNextSetDataSource: Boolean = false
        private var nextId = 1

        override fun createFromRaw(context: Context, rawResId: Int): MusicPlayerHandle? {
            assertEquals(R.raw.bgm_arcade_loop, rawResId)
            return FakeMusicPlayerHandle(nextId++, isBundled = true).also { createdRawPlayers += it }
        }

        override fun createEmpty(): MusicPlayerHandle {
            val shouldFail = failNextSetDataSource
            failNextSetDataSource = false
            return FakeMusicPlayerHandle(
                id = nextId++,
                isBundled = false,
                throwOnSetDataSource = shouldFail
            ).also { createdEmptyPlayers += it }
        }

        fun activePlayers(): List<FakeMusicPlayerHandle> =
            (createdRawPlayers + createdEmptyPlayers).filter { !it.released && it.isPlaying }
    }

    private lateinit var context: Context
    private lateinit var factory: FakeMusicPlayerFactory
    private lateinit var soundManager: SoundManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        factory = FakeMusicPlayerFactory()
        soundManager = SoundManager(context, factory)
    }

    @After
    fun tearDown() {
        soundManager.release()
    }

    @Test
    fun `enabling music plays bundled loop when no custom uri is configured`() {
        soundManager.musicVolume = 0.55f
        soundManager.musicEnabled = true

        assertEquals(1, factory.createdRawPlayers.size)
        val player = factory.createdRawPlayers.single()
        assertTrue(player.isLoopingEnabled)
        assertTrue(player.isPlaying)
        assertEquals(0.55f, player.leftVol, 0.001f)
        assertEquals(MusicSourceKind.BUNDLED_DEFAULT, soundManager.playbackStatus.value.activeSourceKind)
        assertTrue(soundManager.playbackStatus.value.isPlaying)
    }

    @Test
    fun `switching to custom mp3 releases previous player and prepares asynchronously`() {
        soundManager.musicVolume = 0.35f
        soundManager.musicEnabled = true
        val initialBundled = factory.createdRawPlayers.single()
        assertTrue(initialBundled.isPlaying)

        val uri = "content://com.example.docs/tracks/arcade_mix.mp3"
        soundManager.customMusicUri = uri

        assertTrue("Previous player must be released to prevent overlap", initialBundled.released)
        assertEquals(1, factory.createdEmptyPlayers.size)
        val customPlayer = factory.createdEmptyPlayers.single()
        assertTrue(customPlayer.isLoopingEnabled)
        assertTrue(customPlayer.preparedAsyncCalled)
        assertEquals(Uri.parse(uri), customPlayer.dataSourceUri)
        assertTrue(soundManager.playbackStatus.value.isPreparing)
        assertFalse(customPlayer.isPlaying)

        customPlayer.simulatePrepared()

        assertTrue(customPlayer.isPlaying)
        assertEquals(0.35f, customPlayer.leftVol, 0.001f)
        assertEquals(MusicSourceKind.CUSTOM_URI, soundManager.playbackStatus.value.activeSourceKind)
        assertEquals(uri, soundManager.playbackStatus.value.activeUri)
        assertEquals(1, factory.activePlayers().size)
    }

    @Test
    fun `invalid or failing custom mp3 falls back cleanly to bundled loop with notice`() {
        soundManager.musicEnabled = true
        soundManager.customMusicUri = "content://broken/missing.mp3"
        val brokenPlayer = factory.createdEmptyPlayers.single()

        brokenPlayer.simulateError()

        assertTrue(brokenPlayer.released)
        assertEquals(2, factory.createdRawPlayers.size)
        val fallbackPlayer = factory.createdRawPlayers.last()
        assertTrue(fallbackPlayer.isPlaying)
        assertEquals(MusicSourceKind.FALLBACK_DEFAULT, soundManager.playbackStatus.value.activeSourceKind)
        assertNotNull(soundManager.playbackStatus.value.fallbackNotice)
        assertEquals(1, factory.activePlayers().size)
    }

    @Test
    fun `setDataSource exception during custom mp3 load falls back without crashing`() {
        factory.failNextSetDataSource = true
        soundManager.customMusicUri = "content://revoked/track.mp3"
        soundManager.musicEnabled = true

        assertEquals(1, factory.createdEmptyPlayers.size)
        assertTrue(factory.createdEmptyPlayers.single().released)
        assertEquals(1, factory.createdRawPlayers.size)
        assertTrue(factory.createdRawPlayers.single().isPlaying)
        assertEquals(MusicSourceKind.FALLBACK_DEFAULT, soundManager.playbackStatus.value.activeSourceKind)
    }

    @Test
    fun `sfxVolume and musicVolume remain independent and lifecycle pause-resume works`() {
        soundManager.musicVolume = 0.25f
        soundManager.sfxVolume = 0.90f
        soundManager.musicEnabled = true

        val player = factory.createdRawPlayers.single()
        assertEquals(0.25f, player.leftVol, 0.001f)

        soundManager.sfxVolume = 0.10f
        assertEquals(0.25f, player.leftVol, 0.001f)

        soundManager.musicVolume = 0.72f
        assertEquals(0.72f, player.leftVol, 0.001f)
        assertEquals(0.10f, soundManager.sfxVolume, 0.001f)

        soundManager.pauseAudio()
        assertFalse(player.isPlaying)
        assertFalse(soundManager.playbackStatus.value.isPlaying)

        soundManager.resumeAudio()
        assertTrue(player.isPlaying)
        assertTrue(soundManager.playbackStatus.value.isPlaying)
    }

    @Test
    fun `previewMusic works with global music disabled and stops cleanly on pause or exit`() {
        assertFalse(soundManager.musicEnabled)

        soundManager.previewMusic()
        val player = factory.createdRawPlayers.single()
        assertTrue(player.isPlaying)
        assertTrue(soundManager.playbackStatus.value.isPreviewActive)

        soundManager.stopPreviewIfActive()
        assertFalse(player.isPlaying)
        assertFalse(soundManager.playbackStatus.value.isPreviewActive)

        soundManager.previewMusic()
        assertTrue(player.isPlaying)
        soundManager.pausePreviewOrMusic()
        assertFalse(player.isPlaying)
        assertFalse(soundManager.playbackStatus.value.isPlaying)
    }

    @Test
    fun `UserPreferencesRepository persists custom music uri, name, and independent volumes`() = runTest {
        val repo = UserPreferencesRepository(context)
        repo.setSfxVolume(0.62f)
        repo.setMusicVolume(0.31f)
        repo.setCustomMusic("content://music/cyber_loop.mp3", "cyber_loop.mp3")

        val saved = repo.preferencesFlow.first()
        assertEquals(0.62f, saved.sfxVolume, 0.001f)
        assertEquals(0.31f, saved.musicVolume, 0.001f)
        assertEquals("content://music/cyber_loop.mp3", saved.customMusicUri)
        assertEquals("cyber_loop.mp3", saved.customMusicName)

        repo.clearCustomMusic()
        val cleared = repo.preferencesFlow.first()
        assertNull(cleared.customMusicUri)
        assertNull(cleared.customMusicName)
    }
}

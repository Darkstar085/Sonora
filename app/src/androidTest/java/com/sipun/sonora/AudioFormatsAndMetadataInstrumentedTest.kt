package com.sipun.sonora

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.beatofthedrum.alacdecoder.SonoraAlacRenderer
import com.sipun.sonora.data.lyrics.LyricsRepository
import com.sipun.sonora.data.media.AudioMetadataEditor
import com.sipun.sonora.domain.Song
import com.sipun.sonora.player.ArtworkLoader
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AudioFormatsAndMetadataInstrumentedTest {
    private val targetContext by lazy { InstrumentationRegistry.getInstrumentation().targetContext }
    private val testContext by lazy { InstrumentationRegistry.getInstrumentation().context }
    private lateinit var fixtureDir: File

    @Before
    fun setUp() {
        fixtureDir = File(targetContext.cacheDir, "sonora_audio_fixtures_${System.nanoTime()}").apply {
            mkdirs()
        }
        val names = listOf(
            "sample_tone.mp3",
            "sample_lossless.flac",
            "sample_aac.m4a",
            "sample_alac.m4a",
            "sample_vorbis.ogg",
            "sample_vorbis.lrc",
            "sample_hyphen.wav",
        )
        names.forEach { name ->
            testContext.assets.open("audio/$name").use { input ->
                File(fixtureDir, name).outputStream().use { output -> input.copyTo(output) }
            }
        }
    }

    @After
    fun tearDown() {
        fixtureDir.deleteRecursively()
    }

    @Test
    fun artworkLoader_extractsEmbeddedArtForSupportedFormats() {
        val loader = ArtworkLoader(targetContext)
        listOf("sample_tone.mp3", "sample_lossless.flac", "sample_aac.m4a", "sample_alac.m4a").forEach { name ->
            val uri = Uri.fromFile(File(fixtureDir, name))
            val art = loader.extractEmbeddedArtwork(uri)
            assertNotNull("Expected artwork bytes for $name", art)
            assertTrue("Artwork should be non-empty for $name", (art?.size ?: 0) > 0)
            ArtworkLoader.invalidate(uri)
        }
    }

    @Test
    fun metadataEditor_readsTagsFromMp3FlacAndWav() = runBlocking {
        val mp3Song = songFor(1L, "sample_tone.mp3", "Fixture-MP3")
        val mp3Meta = AudioMetadataEditor.read(targetContext, mp3Song)
        assertEquals("Fixture-MP3", mp3Meta.title)
        assertEquals("Sonora Test", mp3Meta.artist)
        assertEquals("Fixtures (100%)", mp3Meta.album)
        assertNotNull(mp3Meta.artworkData)
        assertTrue(mp3Meta.lyrics.contains("Hello test line"))

        val flacSong = songFor(2L, "sample_lossless.flac", "Fixture FLAC")
        val flacMeta = AudioMetadataEditor.read(targetContext, flacSong)
        assertEquals("Fixture FLAC", flacMeta.title)
        assertEquals("Fixtures (100%)", flacMeta.album)
        assertNotNull(flacMeta.artworkData)

        val wavSong = songFor(3L, "sample_hyphen.wav", "Fixture-WAV")
        val wavMeta = AudioMetadataEditor.read(targetContext, wavSong)
        assertEquals("Fixture-WAV", wavMeta.title)
    }

    @Test
    fun lyricsRepository_readsEmbeddedAndSidecarSyncedLyrics() = runBlocking {
        val repo = LyricsRepository(targetContext)

        val embedded = repo.get(songFor(10L, "sample_tone.mp3", "Fixture-MP3"), forceRefresh = true)
        assertNotNull(embedded)
        assertTrue(embedded!!.synced)
        assertTrue(embedded.lines.any { it.text == "Hello test line" })

        val sidecar = repo.get(songFor(11L, "sample_vorbis.ogg", "Fixture OGG"), forceRefresh = true)
        assertNotNull(sidecar)
        assertTrue(sidecar!!.synced)
        assertEquals(
            listOf("Sidecar line one", "Sidecar line two"),
            sidecar.lines.map { it.text },
        )
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test
    fun alacRenderer_reportsFormatSupportAccurately() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val sink = DefaultAudioSink.Builder(targetContext).build()
            val renderer = SonoraAlacRenderer(
                Handler(Looper.getMainLooper()),
                object : AudioRendererEventListener {},
                sink,
            )

            val validConfig = byteArrayOf(0, 0, 0, 0, 0, 16, 0, 0)
            val validAlac = Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_ALAC)
                .setSampleRate(44_100)
                .setChannelCount(2)
                .setInitializationData(listOf(validConfig))
                .build()
            assertEquals(
                C.FORMAT_HANDLED,
                RendererCapabilities.getFormatSupport(renderer.supportsFormat(validAlac)),
            )

            val mp3Format = Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_MPEG)
                .setSampleRate(44_100)
                .setChannelCount(2)
                .build()
            assertEquals(
                C.FORMAT_UNSUPPORTED_TYPE,
                RendererCapabilities.getFormatSupport(renderer.supportsFormat(mp3Format)),
            )

            val badDepthConfig = byteArrayOf(0, 0, 0, 0, 0, 32, 0, 0)
            val badAlac = Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_ALAC)
                .setSampleRate(44_100)
                .setChannelCount(2)
                .setInitializationData(listOf(badDepthConfig))
                .build()
            assertEquals(
                C.FORMAT_UNSUPPORTED_SUBTYPE,
                RendererCapabilities.getFormatSupport(renderer.supportsFormat(badAlac)),
            )
        }
    }

    private fun songFor(id: Long, fileName: String, title: String): Song = Song(
        id = id,
        title = title,
        artist = "Sonora Test",
        album = "Fixtures",
        durationMs = 1_200L,
        uri = Uri.fromFile(File(fixtureDir, fileName)).toString(),
    )
}

package com.sipun.sonora.data.media

import android.content.Context
import android.provider.MediaStore
import androidx.core.net.toUri
import com.sipun.sonora.data.lyrics.LyricsRepository
import com.sipun.sonora.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import org.jaudiotagger.kt.AudioTagger
import org.jaudiotagger.kt.tag.Artwork
import org.jaudiotagger.kt.tag.FieldKey
import org.jaudiotagger.kt.tag.Tag
import org.jaudiotagger.kt.tag.flac.FlacTag
import org.jaudiotagger.kt.tag.id3.Id3v2Frame
import org.jaudiotagger.kt.tag.id3.Id3v2Tag
import org.jaudiotagger.kt.tag.mp4.Mp4Item
import org.jaudiotagger.kt.tag.mp4.Mp4Tag
import org.jaudiotagger.kt.tag.vorbiscomment.VorbisCommentTag
import org.jaudiotagger.kt.tag.wav.WavTag
import java.io.File
import java.util.Locale
import kotlin.math.log10

enum class ReplayGainMode(val key: String) {
    OFF("off"),
    TRACK("track"),
    ALBUM("album");

    companion object {
        fun fromKey(key: String?): ReplayGainMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OFF
    }
}

data class ReplayGainInfo(
    val trackGainDb: Float? = null,
    val albumGainDb: Float? = null,
    val trackPeak: Float? = null,
    val albumPeak: Float? = null,
) {
    val hasAny: Boolean get() = trackGainDb != null || albumGainDb != null
}

data class ArtworkSlotInfo(
    val pictureType: Int,
    val width: Int,
    val height: Int,
    val sizeBytes: Int,
    val mimeType: String,
    val data: ByteArray,
)

data class SongTechnicalDetails(
    val format: String,
    val encodingType: String,
    val sampleRateHz: Int,
    val channels: Int,
    val bitsPerSample: Int,
    val bitRateKbps: Int,
    val isVariableBitRate: Boolean,
    val isLossless: Boolean,
    val fileSizeBytes: Long,
    val dateAddedSeconds: Long,
    val filePath: String,
    val albumArtist: String,
    val genre: String,
    val year: Int?,
    val track: Int?,
    val disc: Int?,
    val composer: String,
    val lyricsStatus: String,
    val replayGain: ReplayGainInfo,
    val artworks: List<ArtworkSlotInfo>,
)

object AudioTechnicalInfo {
    const val PICTURE_TYPE_FRONT = 3
    const val PICTURE_TYPE_BACK = 4
    const val PICTURE_TYPE_DISC = 6
    const val PICTURE_TYPE_ARTIST = 8

    val supportedArtworkTypes = listOf(
        PICTURE_TYPE_FRONT,
        PICTURE_TYPE_BACK,
        PICTURE_TYPE_DISC,
        PICTURE_TYPE_ARTIST,
    )

    private val gainRegex = Regex("""([+-]?\d+(?:\.\d+)?)""")

    fun parseReplayGainDb(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        return gainRegex.find(raw)?.groupValues?.get(1)?.toFloatOrNull()
    }

    fun parseReplayGainPeak(raw: String?): Float? =
        raw?.trim()?.toFloatOrNull()?.takeIf { it > 0f }

    fun computeSafeReplayGainDb(
        mode: ReplayGainMode,
        info: ReplayGainInfo,
        preampDb: Float,
    ): Float? {
        if (mode == ReplayGainMode.OFF) return null
        val rawGain = when (mode) {
            ReplayGainMode.TRACK -> info.trackGainDb ?: info.albumGainDb
            ReplayGainMode.ALBUM -> info.albumGainDb ?: info.trackGainDb
            ReplayGainMode.OFF -> null
        } ?: return null
        val peak = when (mode) {
            ReplayGainMode.TRACK -> info.trackPeak ?: info.albumPeak
            ReplayGainMode.ALBUM -> info.albumPeak ?: info.trackPeak
            ReplayGainMode.OFF -> null
        }
        val boosted = rawGain + preampDb.coerceIn(-6f, 6f)
        return if (boosted > 0f && peak != null && peak > 0f) {
            minOf(boosted, -20f * log10(peak))
        } else {
            boosted
        }
    }

    fun extractReplayGain(tag: Tag): ReplayGainInfo {
        fun rawField(key: String): String? = when (tag) {
            is FlacTag -> tag.vorbisComment.firstRaw(key)
            is VorbisCommentTag -> tag.firstRaw(key)
            is Id3v2Tag -> findId3UserText(tag, key)
            is WavTag -> findId3UserText(tag.id3, key)
            is Mp4Tag -> tag.items
                .filterIsInstance<Mp4Item.ReverseDns>()
                .firstOrNull { it.identifier.equals(key, ignoreCase = true) }
                ?.value
            else -> null
        }
        return ReplayGainInfo(
            trackGainDb = parseReplayGainDb(rawField("REPLAYGAIN_TRACK_GAIN")),
            albumGainDb = parseReplayGainDb(rawField("REPLAYGAIN_ALBUM_GAIN")),
            trackPeak = parseReplayGainPeak(rawField("REPLAYGAIN_TRACK_PEAK")),
            albumPeak = parseReplayGainPeak(rawField("REPLAYGAIN_ALBUM_PEAK")),
        )
    }

    private fun findId3UserText(tag: Id3v2Tag, key: String): String? =
        tag.frames
            .filterIsInstance<Id3v2Frame.UserText>()
            .firstOrNull { it.description.equals(key, ignoreCase = true) }
            ?.value

    fun mergeArtworkSlots(
        existing: List<Artwork>,
        updates: Map<Int, Artwork?>,
    ): List<Artwork> {
        val result = existing.filterNot { it.pictureType in updates.keys }.toMutableList()
        updates.forEach { (_, artwork) ->
            if (artwork != null) result.add(artwork)
        }
        return result.sortedBy { it.pictureType }
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes <= 0L -> "—"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024f)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    }

    fun formatReplayGainLabel(info: ReplayGainInfo): String? {
        val track = info.trackGainDb?.let { String.format(Locale.US, "%+.1f", it) }
        val album = info.albumGainDb?.let { String.format(Locale.US, "%+.1f", it) }
        return when {
            track != null && album != null -> "$track / $album dB"
            track != null -> "$track dB"
            album != null -> "$album dB"
            else -> null
        }
    }

    fun formatChannels(channels: Int): String = when (channels) {
        1 -> "Mono (1 ch)"
        2 -> "Stereo (2 ch)"
        in 3..16 -> "$channels ch"
        else -> "—"
    }

    suspend fun readDetails(context: Context, song: Song): SongTechnicalDetails =
        withContext(Dispatchers.IO) {
            val uri = song.uri.toUri()
            var fileSize = 0L
            var dateAdded = song.dateAddedSeconds
            var filePath = song.folder.orEmpty()
            try {
                @Suppress("DEPRECATION")
                context.contentResolver.query(
                    uri,
                    arrayOf(
                        MediaStore.Audio.Media.SIZE,
                        MediaStore.Audio.Media.DATE_ADDED,
                        MediaStore.Audio.Media.DATA,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        fileSize = cursor.getLong(0).coerceAtLeast(0L)
                        val added = cursor.getLong(1)
                        if (added > 0L) dateAdded = added
                        cursor.getString(2)?.takeIf { it.isNotBlank() }?.let { filePath = it }
                    }
                }
            } catch (_: Exception) {
            }

            var format = ""
            var encodingType = ""
            var sampleRate = 0
            var channels = 0
            var bitsPerSample = 0
            var bitRate = 0
            var isVbr = false
            var isLossless = false
            var albumArtist = ""
            var genre = song.genre.orEmpty()
            var year = song.year
            var track = song.trackNumber
            var disc: Int? = null
            var composer = ""
            var embeddedLyrics = ""
            var replayGain = ReplayGainInfo()
            var artworks = emptyList<ArtworkSlotInfo>()

            val directFile = filePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf(File::isFile)
            val temp = if (directFile == null) {
                runCatching {
                    val ext = filePath.substringAfterLast('.', "").takeIf { it.isNotBlank() && !it.contains('/') }
                        ?: "tmp"
                    File.createTempFile("sonora-info-", ".$ext", context.cacheDir).also { tmp ->
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            tmp.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                }.getOrNull()
            } else {
                null
            }

            try {
                val target = directFile ?: temp
                if (target != null && target.isFile && target.length() > 0L) {
                    if (fileSize <= 0L) fileSize = target.length()
                    try {
                        val audioFile = AudioTagger.read(Path(target.absolutePath))
                        val props = audioFile.properties
                        format = props.format.ifBlank { audioFile.format.name }
                        encodingType = props.encodingType
                        sampleRate = props.sampleRate
                        channels = props.channels
                        bitsPerSample = props.bitsPerSample
                        bitRate = props.bitRate
                        isVbr = props.isVariableBitRate
                        isLossless = props.isLossless

                        val tag = audioFile.tag
                        albumArtist = tag.first(FieldKey.ALBUM_ARTIST).orEmpty()
                        genre = tag.first(FieldKey.GENRE).orEmpty().ifBlank { genre }
                        year = tag.first(FieldKey.YEAR)?.toIntOrNull() ?: year
                        track = tag.first(FieldKey.TRACK)?.substringBefore('/')?.trim()?.toIntOrNull() ?: track
                        disc = tag.first(FieldKey.DISC_NO)?.substringBefore('/')?.trim()?.toIntOrNull()
                        composer = tag.first(FieldKey.COMPOSER).orEmpty()
                        embeddedLyrics = tag.first(FieldKey.LYRICS).orEmpty()
                        replayGain = extractReplayGain(tag)
                        artworks = tag.artworks.map { art ->
                            ArtworkSlotInfo(
                                pictureType = art.pictureType,
                                width = art.width,
                                height = art.height,
                                sizeBytes = art.data.size,
                                mimeType = art.mimeType,
                                data = art.data,
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
            } finally {
                temp?.delete()
            }

            val syncedEmbedded = embeddedLyrics.contains(Regex("""\[\d{1,2}:\d{2}"""))
            val lyricsStatus = when {
                embeddedLyrics.isNotBlank() && syncedEmbedded -> "Embedded · Synced"
                embeddedLyrics.isNotBlank() -> "Embedded · Plain"
                hasCachedLyrics(context, song) -> "Cached · Online"
                else -> "None"
            }

            SongTechnicalDetails(
                format = format.uppercase(Locale.US),
                encodingType = encodingType,
                sampleRateHz = sampleRate,
                channels = channels,
                bitsPerSample = bitsPerSample,
                bitRateKbps = bitRate,
                isVariableBitRate = isVbr,
                isLossless = isLossless,
                fileSizeBytes = fileSize,
                dateAddedSeconds = dateAdded,
                filePath = filePath,
                albumArtist = albumArtist,
                genre = genre,
                year = year,
                track = track,
                disc = disc,
                composer = composer,
                lyricsStatus = lyricsStatus,
                replayGain = replayGain,
                artworks = artworks,
            )
        }

    private fun hasCachedLyrics(context: Context, song: Song): Boolean = runCatching {
        LyricsRepository(context).hasCached(song)
    }.getOrDefault(false)
}

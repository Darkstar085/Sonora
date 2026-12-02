package com.sipun.sonora.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.sipun.sonora.R
import com.sipun.sonora.data.preferences.LibraryPreferences
import com.sipun.sonora.domain.MusicRepository
import com.sipun.sonora.domain.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import org.jaudiotagger.kt.AudioTagger
import org.jaudiotagger.kt.tag.FieldKey
import java.io.File

class AndroidMusicRepository : MusicRepository {
    private val contentResolver: ContentResolver
    private val context: Context?

    constructor(context: Context) {
        this.contentResolver = context.contentResolver
        this.context = context.applicationContext
        appContext = context.applicationContext
    }

    constructor(contentResolver: ContentResolver) {
        this.contentResolver = contentResolver
        this.context = null
    }

    private val songsMutex = Mutex()

    @Volatile
    private var cachedSongs: List<Song>? = null

    @Volatile
    private var cacheGeneration: Long = 0L

    companion object {
        private val _refreshVersion = MutableStateFlow(0L)
        val refreshVersion = _refreshVersion.asStateFlow()

        @Volatile
        private var appContext: Context? = null

        fun notifyMetadataChanged() {
            _refreshVersion.update { it + 1L }
        }
    }

    override suspend fun songs(): List<Song> {
        cachedSongs?.let { return it }
        return songsMutex.withLock {
            cachedSongs?.let { return@withLock it }
            val generation = cacheGeneration
            val queried = withContext(Dispatchers.IO) { querySongs() }
            if (cacheGeneration == generation) {
                cachedSongs = queried
            }
            queried
        }
    }

    fun invalidateCache() {
        cacheGeneration += 1L
        cachedSongs = null
    }

    override suspend fun albums(): List<String> =
        songs().map(Song::album).distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)

    override suspend fun artists(): List<String> =
        songs().map(Song::artist).distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)

    suspend fun getAvailableFolders(): List<String> = withContext(Dispatchers.IO) {
        val folders = mutableSetOf<String>()
        val projection = arrayOf(
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.RELATIVE_PATH,
        )
        val selection = MediaStore.Audio.Media.IS_MUSIC + " != 0"
        contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            null,
        )?.use { cursor ->
            val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relIdx = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val data = if (dataIdx >= 0) cursor.getString(dataIdx).orEmpty() else ""
                val rel = if (relIdx >= 0) cursor.getString(relIdx).orEmpty() else ""
                val folder = data.substringBeforeLast('/', "").ifBlank { rel }
                if (folder.isNotBlank()) {
                    folders.add(folder)
                }
            }
        }
        folders.sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    private fun querySongs(): List<Song> {
        val songs = mutableListOf<Song>()
        val resolvedContext = context ?: appContext
        val libraryPreferences = resolvedContext?.let { LibraryPreferences(it) }
        val excludedFolders = libraryPreferences?.excludedFolders() ?: emptySet()
        val unknownTitle = resolvedContext?.getString(R.string.metadata_unknown_title).orEmpty()
        val unknownArtist = resolvedContext?.getString(R.string.metadata_unknown_artist).orEmpty()
        val unknownAlbum = resolvedContext?.getString(R.string.metadata_unknown_album).orEmpty()

        val supportsGenreColumn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            if (supportsGenreColumn) {
                add(MediaStore.Audio.Media.GENRE)
            }
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.RELATIVE_PATH)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.DATA)
        }.toTypedArray()
        val selection = MediaStore.Audio.Media.IS_MUSIC + " != 0"
        val sortOrder = MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC"

        contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder,
        )?.use { cursor ->
            val id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val genre = if (supportsGenreColumn) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else {
                -1
            }
            val duration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val track = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val year = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val relativePath = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val displayName = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val dateAdded = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModified = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val dataIndex = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                val dataPath = if (dataIndex >= 0) cursor.getString(dataIndex).orEmpty() else ""
                val relativePathValue = cursor.getString(relativePath).orEmpty()
                val folderPath = dataPath.substringBeforeLast('/', "").ifBlank { relativePathValue }

                val isExcluded = excludedFolders.any { excluded ->
                    val cleanExcluded = excluded.trim()
                    if (cleanExcluded.isBlank() || cleanExcluded == "/" || cleanExcluded == "/storage/emulated/0") {
                        return@any false
                    }
                    dataPath.equals(cleanExcluded, ignoreCase = true) ||
                            dataPath.startsWith("$cleanExcluded/", ignoreCase = true) ||
                            relativePathValue.equals(cleanExcluded, ignoreCase = true) ||
                            relativePathValue.startsWith("$cleanExcluded/", ignoreCase = true) ||
                            folderPath.equals(cleanExcluded, ignoreCase = true) ||
                            folderPath.startsWith("$cleanExcluded/", ignoreCase = true)
                }
                if (isExcluded) continue

                val songId = cursor.getLong(id)
                val currentAlbumId = cursor.getLong(albumId)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    songId,
                )
                val displayNameValue = cursor.getString(displayName).cleanMetadata(unknownTitle)
                val mediaStoreMetadata = MediaStoreMetadata(
                    title = cursor.getString(title).cleanMetadata(unknownTitle)
                        .ifBlank { displayNameValue },
                    artist = cursor.getString(artist).cleanMetadata(unknownArtist),
                    album = cursor.getString(album).cleanAlbum(folderPath, unknownAlbum),
                    genre = if (genre >= 0) {
                        cursor.getString(genre).cleanMetadata("").takeIf { it.isNotBlank() }
                    } else {
                        null
                    },
                    trackNumber = cursor.getInt(track).takeIf { it > 0 },
                    year = cursor.getInt(year).takeIf { it > 0 },
                )
                val modifiedSeconds = cursor.getLong(dateModified)
                val metadata = if (displayNameValue.endsWith(".wav", ignoreCase = true)) {
                    readWavMetadataCached(
                        songId = songId,
                        dateModified = modifiedSeconds,
                        dataPath = dataPath,
                        contentResolver = contentResolver,
                        uri = uri,
                        fallback = mediaStoreMetadata,
                    ) ?: mediaStoreMetadata
                } else {
                    mediaStoreMetadata
                }

                songs += Song(
                    id = songId,
                    title = metadata.title,
                    artist = metadata.artist,
                    album = metadata.album,
                    genre = metadata.genre,
                    durationMs = cursor.getLong(duration),
                    uri = uri.toString(),
                    albumArtUri = if (currentAlbumId > 0) {
                        ContentUris.withAppendedId(
                            MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                            currentAlbumId,
                        ).toString()
                    } else {
                        null
                    },
                    trackNumber = metadata.trackNumber,
                    year = metadata.year,
                    folder = folderPath.ifBlank { null },
                    dateAddedSeconds = cursor.getLong(dateAdded),
                )
            }
        }
        return songs
    }
}

private data class MediaStoreMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String?,
    val trackNumber: Int?,
    val year: Int?,
)

private data class CachedWavKey(val songId: Long, val dateModified: Long)

private val wavMetadataCache =
    java.util.concurrent.ConcurrentHashMap<CachedWavKey, MediaStoreMetadata>()

private fun readWavMetadataCached(
    songId: Long,
    dateModified: Long,
    dataPath: String,
    contentResolver: ContentResolver,
    uri: Uri,
    fallback: MediaStoreMetadata,
): MediaStoreMetadata? {
    val key = CachedWavKey(songId, dateModified)
    wavMetadataCache[key]?.let { return it }
    val resolved = readWavMetadata(dataPath, contentResolver, uri, fallback)
    if (resolved != null) {
        wavMetadataCache[key] = resolved
    }
    return resolved
}

private fun readWavMetadata(
    dataPath: String,
    contentResolver: ContentResolver,
    uri: Uri,
    fallback: MediaStoreMetadata,
): MediaStoreMetadata? {
    val directFile =
        dataPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile && it.canRead() }
    if (directFile != null) {
        return runCatching {
            val tag = AudioTagger.read(Path(directFile.absolutePath)).tag
            extractWavMetadata(tag, fallback)
        }.getOrNull()
    }
    val temp = File.createTempFile("sonora-wav-", ".wav")
    return try {
        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input)
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        val tag = AudioTagger.read(Path(temp.absolutePath)).tag
        extractWavMetadata(tag, fallback)
    } catch (_: Exception) {
        null
    } finally {
        temp.delete()
    }
}

private fun extractWavMetadata(
    tag: org.jaudiotagger.kt.tag.Tag,
    fallback: MediaStoreMetadata,
): MediaStoreMetadata {
    fun value(key: FieldKey): String = tag.first(key).orEmpty()
    return MediaStoreMetadata(
        title = value(FieldKey.TITLE).ifBlank { fallback.title },
        artist = value(FieldKey.ARTIST).ifBlank { fallback.artist },
        album = value(FieldKey.ALBUM).ifBlank { fallback.album },
        genre = value(FieldKey.GENRE).takeIf { it.isNotBlank() } ?: fallback.genre,
        trackNumber = parseTrackNumber(value(FieldKey.TRACK)) ?: fallback.trackNumber,
        year = value(FieldKey.YEAR).toIntOrNull() ?: fallback.year,
    )
}

private fun parseTrackNumber(value: String): Int? =
    value.substringBefore('/').trim().toIntOrNull()

private fun String?.cleanMetadata(fallback: String): String {
    val value = orEmpty().trim()
    return if (value.isBlank() || value.equals("<unknown>", ignoreCase = true)) fallback else value
}

private fun String?.cleanAlbum(folderPath: String, fallback: String): String {
    val value = orEmpty().trim()
    if (value.isBlank() || value.equals("<unknown>", ignoreCase = true) || value.equals(
            "Music",
            ignoreCase = true
        )
    ) {
        val folderName = folderPath.substringAfterLast('/').ifBlank { folderPath }
        if (folderName.isNotBlank() && !folderName.equals(
                "0",
                ignoreCase = true
            ) && !folderName.equals("Music", ignoreCase = true) && !folderName.equals(
                "Download",
                ignoreCase = true
            )
        ) {
            return folderName
        }
        return fallback
    }
    return value
}

package com.sipun.sonora.data.lyrics

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.core.net.toUri
import com.sipun.sonora.domain.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import org.jaudiotagger.kt.AudioTagger
import org.jaudiotagger.kt.tag.FieldKey
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

internal class LyricsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val client = LrcLibClient()
    private val cache = LyricsCache(File(appContext.cacheDir, "lyrics"))
    private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshingKeys = ConcurrentHashMap.newKeySet<String>()

    suspend fun get(song: Song, forceRefresh: Boolean = false): Lyrics? = withContext(Dispatchers.IO) {
        val sidecar = readSidecarLyrics(song.uri, song.title)
        if (sidecar != null && sidecar.lines.isNotEmpty()) return@withContext sidecar

        val embedded = readEmbeddedLyrics(song.uri)
        if (embedded?.synced == true && embedded.lines.isNotEmpty()) {
            return@withContext embedded
        }

        val key = cacheKey(song)
        if (!forceRefresh) {
            cache.get(key)?.takeIf { it.lines.isNotEmpty() }?.let { cached ->
                if (cache.isStale(key, CACHE_TTL_MS)) {
                    refreshInBackground(key, song)
                }
                return@withContext cached
            }
            if (embedded != null && embedded.lines.isNotEmpty()) {
                return@withContext embedded
            }
        }

        val online = try {
            fetchAndCache(key, song)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (online != null) return@withContext online
        if (embedded != null && embedded.lines.isNotEmpty()) return@withContext embedded
        null
    }

    fun invalidate(song: Song) {
        cache.remove(cacheKey(song))
    }

    fun hasCached(song: Song): Boolean =
        cache.get(cacheKey(song))?.lines?.isNotEmpty() == true

    private fun cacheKey(song: Song): String =
        "lrclib-v3|" + listOf(song.title, song.artist, song.album, (song.durationMs / 1_000L).toString())
            .joinToString("|") { it.trim().lowercase(Locale.ROOT) }

    private fun refreshInBackground(key: String, song: Song) {
        if (!refreshingKeys.add(key)) return
        refreshScope.launch {
            try {
                fetchAndCache(key, song)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                refreshingKeys.remove(key)
            }
        }
    }

    private suspend fun fetchAndCache(key: String, song: Song): Lyrics? {
        val result = client.fetch(song.title, song.artist, song.album, song.durationMs)
        if (result != null && result.lines.isNotEmpty()) {
            cache.put(key, result)
            return result
        }
        return null
    }

    private fun readSidecarLyrics(uriString: String, title: String = ""): Lyrics? {
        val uri = runCatching { uriString.toUri() }.getOrNull() ?: return null
        val directAudioPath = resolveDirectPath(uri)
        val directText = directAudioPath?.let { path ->
            val audioFile = File(path)
            val parent = audioFile.parentFile ?: return@let null
            val candidates = listOfNotNull(
                audioFile.nameWithoutExtension.takeIf { it.isNotBlank() }?.let { "$it.lrc" },
                title.trim().takeIf { it.isNotBlank() }?.let { "$it.lrc" },
            ).distinct()
            candidates.firstNotNullOfOrNull { name ->
                File(parent, name)
                    .takeIf { it.isFile && it.canRead() }
                    ?.let { file -> runCatching { file.readText() }.getOrNull() }
            }
        }
        val sidecarText = directText ?: when (uri.scheme) {
            "content" -> {
                val resolver = appContext.contentResolver
                val metadata = runCatching {
                    resolver.query(
                        uri,
                        arrayOf(
                            MediaStore.MediaColumns.DISPLAY_NAME,
                            MediaStore.MediaColumns.RELATIVE_PATH
                        ),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        if (!cursor.moveToFirst()) null else {
                            val name = cursor.getString(0).orEmpty()
                            val directory = cursor.getString(1)
                            if (name.isBlank()) null else name to directory
                        }
                    }
                }.getOrNull() ?: return null
                val candidates = listOfNotNull(
                    metadata.first.substringBeforeLast('.', metadata.first)
                        .takeIf { it.isNotBlank() }?.let { "$it.lrc" },
                    title.trim().takeIf { it.isNotBlank() }?.let { "$it.lrc" },
                ).distinct()
                candidates.firstNotNullOfOrNull { lrcName ->
                    val selection = if (metadata.second.isNullOrBlank()) {
                        "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
                    } else {
                        "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
                    }
                    val args = if (metadata.second.isNullOrBlank()) arrayOf(lrcName)
                    else arrayOf(lrcName, metadata.second)
                    runCatching {
                        resolver.query(
                            MediaStore.Files.getContentUri("external"),
                            arrayOf(MediaStore.MediaColumns._ID),
                            selection,
                            args,
                            null,
                        )?.use { cursor ->
                            if (!cursor.moveToFirst()) null else {
                                val id = cursor.getLong(0)
                                val lrcUri = Uri.withAppendedPath(
                                    MediaStore.Files.getContentUri("external"),
                                    id.toString(),
                                )
                                resolver.openInputStream(lrcUri)?.bufferedReader()
                                    ?.use { it.readText() }
                            }
                        }
                    }.getOrNull()
                }
            }

            else -> null
        }
        return sidecarText?.let { runCatching { LyricsParser.parse(it) }.getOrNull() }
            ?.takeIf { it.lines.isNotEmpty() }
    }

    private fun readEmbeddedLyrics(uriString: String): Lyrics? {
        val uri = runCatching { uriString.toUri() }.getOrNull() ?: return null
        val directPath = resolveDirectPath(uri)
        if (directPath != null) {
            return runCatching {
                val tag = AudioTagger.read(Path(directPath)).tag
                val rawLyrics = tag.first(FieldKey.LYRICS)
                    ?.takeIf { it.isNotBlank() }
                    ?: return@runCatching null
                LyricsParser.parse(rawLyrics).takeIf { it.lines.isNotEmpty() }
            }.getOrNull()
        }
        val temporaryFile = createTemporaryAudioFile(appContext.contentResolver, uri) ?: return null
        return try {
            runCatching {
                val tag = AudioTagger.read(Path(temporaryFile.absolutePath)).tag
                val rawLyrics = tag.first(FieldKey.LYRICS)
                    ?.takeIf { it.isNotBlank() }
                    ?: return@runCatching null
                LyricsParser.parse(rawLyrics).takeIf { it.lines.isNotEmpty() }
            }.getOrNull()
        } finally {
            temporaryFile.delete()
        }
    }

    private fun resolveDirectPath(uri: Uri): String? {
        if (uri.scheme == "file") {
            return uri.path?.takeIf { File(it).let { f -> f.isFile && f.canRead() } }
        }
        if (uri.scheme != "content") return null
        @Suppress("DEPRECATION")
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(MediaStore.Audio.Media.DATA),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }?.takeIf { File(it).let { f -> f.isFile && f.canRead() } }
        }.getOrNull()
    }

    private fun createTemporaryAudioFile(resolver: ContentResolver, uri: Uri): File? {
        val extension = extensionFor(resolver, uri)
        val file = runCatching {
            File.createTempFile("sonora-lyrics-", ".$extension", appContext.cacheDir)
        }.getOrNull() ?: return null

        return try {
            val input = resolver.openInputStream(uri) ?: return null.also { file.delete() }
            input.use { source ->
                file.outputStream().use { output -> source.copyTo(output) }
            }
            file.takeIf { it.length() > 0L } ?: null.also { file.delete() }
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    private fun extensionFor(resolver: ContentResolver, uri: Uri): String {
        val pathExtension = uri.lastPathSegment
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.matches(Regex("[a-z0-9]{2,5}")) }
        if (pathExtension != null) return pathExtension
        return when (resolver.getType(uri)?.lowercase(Locale.ROOT)) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/flac" -> "flac"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/mp4", "audio/x-m4a" -> "m4a"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/aac", "audio/aacp" -> "aac"
            "audio/opus" -> "opus"
            else -> "mp3"
        }
    }

    private companion object {
        private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L
    }
}

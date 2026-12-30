package com.sipun.sonora.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.graphics.scale
import kotlinx.io.files.Path
import org.jaudiotagger.kt.AudioTagger
import java.io.ByteArrayOutputStream
import java.io.File

internal class ArtworkLoader(private val context: Context) {
    companion object {
        private const val MAX_ARTWORK_SIZE = 512
        private const val MAX_ARTWORK_BYTES = 2 * 1024 * 1024
        private const val MAX_SOURCE_ARTWORK_BYTES = 16 * 1024 * 1024
        private const val MAX_MEMORY_CACHE_BYTES = 20 * 1024 * 1024
        private val memoryCache =
            object : android.util.LruCache<String, ByteArray>(MAX_MEMORY_CACHE_BYTES) {
                override fun sizeOf(key: String, value: ByteArray): Int = value.size
            }

        fun invalidate(uri: Uri?) {
            if (uri != null) memoryCache.remove(uri.toString())
        }

        fun invalidate(uriString: String?) {
            if (!uriString.isNullOrBlank()) memoryCache.remove(uriString)
        }
    }

    fun extractEmbeddedArtwork(uri: Uri?): ByteArray? {
        if (uri == null) return null
        val cacheKey = uri.toString()
        memoryCache.get(cacheKey)?.let { return it }

        val retriever = MediaMetadataRetriever()
        val result = try {
            retriever.setDataSource(context, uri)
            val embedded = retriever.embeddedPicture
            if (embedded != null) {
                if (embedded.size <= MAX_ARTWORK_BYTES) embedded else resizeArtwork(embedded)
            } else {
                extractWithJaudiotagger(uri)
            }
        } catch (_: Exception) {
            null
        } finally {
            retriever.release()
        }
        if (result != null) {
            memoryCache.put(cacheKey, result)
        }
        return result
    }

    fun loadArtwork(uri: Uri?): ByteArray? {
        if (uri == null) return null
        val cacheKey = uri.toString()
        memoryCache.get(cacheKey)?.let { return it }

        val result = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = readBytesLimited(input, MAX_SOURCE_ARTWORK_BYTES) ?: return@use null
                if (bytes.size <= MAX_ARTWORK_BYTES) bytes else resizeArtwork(bytes)
            }
        } catch (_: Exception) {
            null
        }
        if (result != null) {
            memoryCache.put(cacheKey, result)
        }
        return result
    }

    private fun extractWithJaudiotagger(uri: Uri): ByteArray? {
        val suffix = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                        .substringAfterLast('.', "")
                        .takeIf { it.isNotBlank() && !it.contains('/') }
                        ?.let { ".$it" }
                } else {
                    null
                }
            }
        }.getOrNull() ?: ".audio"

        var temp: File? = null
        return try {
            val file = File.createTempFile("sonora-artwork-", suffix, context.cacheDir)
            temp = file
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input)
                file.outputStream().use { output -> input.copyTo(output) }
            }
            AudioTagger.read(Path(file.absolutePath)).tag.artworks
                .firstOrNull()?.data
                ?.let { if (it.size <= MAX_ARTWORK_BYTES) it else resizeArtwork(it) }
        } catch (_: Exception) {
            null
        } finally {
            temp?.delete()
        }
    }

    private fun readBytesLimited(input: java.io.InputStream, maxBytes: Int): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) return null
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun resizeArtwork(embedded: ByteArray): ByteArray? {
        val bitmap = BitmapFactory.decodeByteArray(embedded, 0, embedded.size)
            ?: return null
        return try {
            val maxDimension = maxOf(bitmap.width, bitmap.height)
            val scaled = if (maxDimension > MAX_ARTWORK_SIZE) {
                val scale = MAX_ARTWORK_SIZE.toFloat() / maxDimension
                bitmap.scale(
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                )
            } else {
                bitmap
            }
            ByteArrayOutputStream().use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, output)
                output.toByteArray()
            }.also {
                if (scaled !== bitmap) scaled.recycle()
            }
        } finally {
            bitmap.recycle()
        }
    }
}

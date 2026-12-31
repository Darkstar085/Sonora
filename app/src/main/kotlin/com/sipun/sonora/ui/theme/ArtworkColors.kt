package com.sipun.sonora.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

fun dominantColorFromPixels(pixels: IntArray): Int? {
    if (pixels.isEmpty()) return null
    val buckets = HashMap<Int, LongArray>()
    var fallbackSumR = 0L
    var fallbackSumG = 0L
    var fallbackSumB = 0L
    var fallbackCount = 0L

    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 128) continue
        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF
        fallbackSumR += r
        fallbackSumG += g
        fallbackSumB += b
        fallbackCount++

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val sat = if (max == 0) 0f else (max - min).toFloat() / max.toFloat()
        if (max < 28 || min > 232 || sat < 0.14f) continue

        val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
        val acc = buckets.getOrPut(key) { LongArray(4) }
        val weight = (1 + (sat * 6).toInt()).toLong()
        acc[0] += r * weight
        acc[1] += g * weight
        acc[2] += b * weight
        acc[3] += weight
    }

    val best = buckets.values.maxByOrNull { it[3] }
    if (best != null && best[3] > 0L) {
        val r = (best[0] / best[3]).toInt().coerceIn(0, 255)
        val g = (best[1] / best[3]).toInt().coerceIn(0, 255)
        val b = (best[2] / best[3]).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    if (fallbackCount == 0L) return null
    val r = (fallbackSumR / fallbackCount).toInt().coerceIn(0, 255)
    val g = (fallbackSumG / fallbackCount).toInt().coerceIn(0, 255)
    val b = (fallbackSumB / fallbackCount).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

fun extractDominantColor(bytes: ByteArray?): Color? {
    if (bytes == null || bytes.isEmpty()) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return@runCatching null
        val sample = (longest / 48).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@runCatching null
        try {
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            dominantColorFromPixels(pixels)?.let(::Color)
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()
}

fun blendBackdropTint(dominant: Color, base: Color, darkTheme: Boolean): Color {
    val factor = if (darkTheme) 0.34f else 0.22f
    val r = dominant.red * factor + base.red * (1f - factor)
    val g = dominant.green * factor + base.green * (1f - factor)
    val b = dominant.blue * factor + base.blue * (1f - factor)
    val lumDiff = abs(r - base.red) + abs(g - base.green) + abs(b - base.blue)
    return if (lumDiff < 0.01f) base else Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f), 1f)
}

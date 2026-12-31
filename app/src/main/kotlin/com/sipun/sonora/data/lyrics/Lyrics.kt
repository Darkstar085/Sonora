package com.sipun.sonora.data.lyrics

data class Lyrics(val lines: List<LyricsLine>, val synced: Boolean)

data class LyricsWord(
    val text: String,
    val startMs: Long,
    val endMs: Long? = null,
)

data class LyricsLine(
    val text: String,
    val startMs: Long? = null,
    val words: List<LyricsWord> = emptyList(),
)

internal data class LyricsWordSpan(
    val startChar: Int,
    val endChar: Int,
    val startMs: Long,
    val endMs: Long,
)

internal data class WordSweep(
    val activeStartChar: Int,
    val activeEndChar: Int,
    val wordFraction: Float,
)

private val wordTokenRegex = Regex("""\S+""")
private val trailingPauseRegex = Regex("""[,;:.!?।॥]$""")

internal fun LyricsLine.resolveWordSpans(nextLineStartMs: Long?): List<LyricsWordSpan> {
    val lineStart = startMs ?: return emptyList()
    val ranges = wordTokenRegex.findAll(text).map { it.range }.toList()
    if (ranges.isEmpty()) return emptyList()

    if (words.size == ranges.size) {
        return ranges.mapIndexed { index, range ->
            val word = words[index]
            val start = word.startMs
            val fallbackEnd = words.getOrNull(index + 1)?.startMs ?: (start + 380L)
            val end = (word.endMs ?: fallbackEnd).coerceAtLeast(start + 60L)
            LyricsWordSpan(range.first, range.last, start, end)
        }
    }

    val rawSpan = nextLineStartMs?.minus(lineStart)?.takeIf { it > 0L } ?: 3_200L
    val activeDuration = if (rawSpan < 800L) {
        rawSpan.coerceAtLeast(250L)
    } else {
        (rawSpan * 0.90).toLong().coerceIn(800L, 6_500L)
    }
    val weights = ranges.map { range ->
        val token = text.substring(range.first, range.last + 1)
        val pauseBonus = if (trailingPauseRegex.containsMatchIn(token)) 2 else 0
        token.length.coerceAtLeast(2) + pauseBonus
    }
    val totalWeight = weights.sum().coerceAtLeast(1)

    var cursorMs = lineStart
    var weightSoFar = 0
    return ranges.mapIndexed { index, range ->
        weightSoFar += weights[index]
        val targetEnd = if (index == ranges.lastIndex) {
            lineStart + activeDuration
        } else {
            lineStart + (activeDuration * weightSoFar) / totalWeight
        }
        val endMs = targetEnd.coerceAtLeast(cursorMs + 40L)
        LyricsWordSpan(range.first, range.last, cursorMs, endMs).also {
            cursorMs = endMs
        }
    }
}

internal fun wordSweepAt(spans: List<LyricsWordSpan>, positionMs: Long): WordSweep? {
    if (spans.isEmpty()) return null
    val first = spans.first()
    if (positionMs < first.startMs) return null
    val last = spans.last()
    if (positionMs >= last.endMs) {
        return WordSweep(last.startChar, last.endChar, 1f)
    }
    for (index in spans.indices) {
        val span = spans[index]
        if (positionMs in span.startMs..span.endMs) {
            val dur = (span.endMs - span.startMs).coerceAtLeast(1L)
            val fraction = ((positionMs - span.startMs).toFloat() / dur).coerceIn(0f, 1f)
            return WordSweep(span.startChar, span.endChar, fraction)
        }
        val next = spans.getOrNull(index + 1)
        if (next != null && positionMs > span.endMs && positionMs < next.startMs) {
            return WordSweep(span.startChar, span.endChar, 1f)
        }
    }
    return WordSweep(last.startChar, last.endChar, 1f)
}

package com.sipun.sonora.data.lyrics

internal object LyricsParser {
    private val lrcTimestamp = Regex("""\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?\]""")
    private val wordTimestamp = Regex("""<(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?>""")
    private val offsetMetadata =
        Regex("""^\s*\[offset\s*:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val metadata = Regex(
        """^\s*\[(?:(?:ti|ar|al|by|re|ve|length|offset|kana|la|au|tool|id|sign)\s*:.*|x-[^]]+)\]$""",
        RegexOption.IGNORE_CASE,
    )
    private val voicePrefix = Regex("""^v\d+\s*:""", RegexOption.IGNORE_CASE)
    private val sentenceEnding = Regex("""[.!?।॥]$""")
    private const val WORD_GAP_LINE_BREAK_MS = 1_800L

    fun parse(value: String): Lyrics {
        val sourceLines = value.lineSequence().toList()
        val offsetMs = sourceLines
            .firstNotNullOfOrNull { line ->
                offsetMetadata.matchEntire(line)?.groupValues?.get(1)?.toLongOrNull()
            } ?: 0L
        val lines = sourceLines.asSequence()
            .filterNot { metadata.matches(it) }
            .flatMap(::parseLine)
            .filter { it.text.isNotEmpty() }
            .map { line ->
                line.copy(
                    startMs = line.startMs?.let { (it + offsetMs).coerceAtLeast(0L) },
                    words = line.words.map { word ->
                        word.copy(
                            startMs = (word.startMs + offsetMs).coerceAtLeast(0L),
                            endMs = word.endMs?.let { (it + offsetMs).coerceAtLeast(0L) },
                        )
                    },
                )
            }
            .toList()
        val synced = lines.any { it.startMs != null }
        val ordered = if (synced) {
            lines.sortedBy { it.startMs ?: Long.MAX_VALUE }
        } else {
            lines
        }
        return Lyrics(ordered, synced)
    }

    private fun parseLine(line: String): Sequence<LyricsLine> {
        val wordMatches = wordTimestamp.findAll(line).toList()
        if (wordMatches.isNotEmpty()) {
            val segments = buildList {
                val leadingRaw = line.substring(0, wordMatches.first().range.first)
                val leadingTimestamp = lrcTimestamp.findAll(leadingRaw).lastOrNull()
                val leadingText = leadingRaw
                    .replace(lrcTimestamp, "")
                    .trim()
                    .replace(voicePrefix, "")
                    .trim()
                if (leadingText.isNotEmpty()) {
                    val startMs = leadingTimestamp?.let {
                        timestampToMs(it.groupValues[1], it.groupValues[2], it.groupValues[3])
                    } ?: timestampToMs(
                        wordMatches.first().groupValues[1],
                        wordMatches.first().groupValues[2],
                        wordMatches.first().groupValues[3],
                    )
                    add(LyricsLine(leadingText, startMs))
                }
                wordMatches.forEachIndexed { index, match ->
                    val nextStart = wordMatches.getOrNull(index + 1)?.range?.first ?: line.length
                    val text = line.substring(match.range.last + 1, nextStart)
                        .replace(wordTimestamp, "")
                        .replace(lrcTimestamp, "")
                        .trim()
                        .replace(voicePrefix, "")
                        .trim()
                    val startMs = timestampToMs(
                        match.groupValues[1],
                        match.groupValues[2],
                        match.groupValues[3],
                    )
                    if (text.isNotEmpty()) add(LyricsLine(text, startMs))
                }
            }
            if (segments.isEmpty()) return emptySequence()

            val grouped = mutableListOf<LyricsLine>()
            var currentText = StringBuilder()
            var currentStart: Long? = null
            var previousStart: Long? = null
            val currentWords = mutableListOf<LyricsWord>()

            fun flushGroup() {
                if (currentText.isEmpty()) return
                val timedWords = currentWords.mapIndexed { idx, word ->
                    val nextStart = currentWords.getOrNull(idx + 1)?.startMs
                    if (nextStart != null && nextStart > word.startMs) {
                        word.copy(endMs = nextStart)
                    } else {
                        word
                    }
                }
                grouped += LyricsLine(
                    text = currentText.toString().trim(),
                    startMs = currentStart,
                    words = timedWords,
                )
                currentText = StringBuilder()
                currentStart = null
                currentWords.clear()
            }

            for (segment in segments) {
                val start = segment.startMs
                val gap = if (start != null && previousStart != null) start - previousStart else 0L
                val shouldBreak = currentText.isNotEmpty() &&
                        (gap > WORD_GAP_LINE_BREAK_MS || sentenceEnding.containsMatchIn(currentText.toString()))
                if (shouldBreak) flushGroup()
                if (currentText.isNotEmpty()) currentText.append(' ')
                if (currentStart == null) currentStart = start
                currentText.append(segment.text)
                if (start != null) {
                    segment.text.split(Regex("\\s+")).filter(String::isNotBlank).forEach { token ->
                        currentWords += LyricsWord(text = token, startMs = start)
                    }
                }
                previousStart = start
            }
            flushGroup()
            return grouped.asSequence()
        }

        val matches = lrcTimestamp.findAll(line).toList()
        if (matches.isEmpty()) return sequenceOf(LyricsLine(line.trim()))
        val text = line.replace(lrcTimestamp, "")
            .trim()
            .replace(voicePrefix, "")
            .trim()
        return matches.map { match ->
            LyricsLine(
                text = text,
                startMs = timestampToMs(
                    match.groupValues[1],
                    match.groupValues[2],
                    match.groupValues[3],
                ),
            )
        }.asSequence()
    }

    private fun timestampToMs(minutes: String, seconds: String, fraction: String): Long =
        minutes.toLong() * 60_000 +
                seconds.toLong() * 1_000 +
                when (fraction.length) {
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    3 -> fraction.toLong()
                    else -> 0
                }
}

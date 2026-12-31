package com.sipun.sonora.data.lyrics

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale

import kotlin.math.abs
import kotlin.math.roundToInt

internal class LrcLibClient(
    private val httpGet: (String) -> String? = ::defaultHttpGet,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(
        title: String,
        artist: String,
        album: String,
        durationMs: Long = 0L,
    ): Lyrics? {
        val cleanArtist = sanitizeMeta(artist)
        val cleanAlbum = sanitizeAlbum(album)
        val durationSec = (durationMs / 1000.0).roundToInt().takeIf { it > 0 }
        val titles = titleVariants(title)
        val artists = artistVariants(cleanArtist)

        var best: Response? = null
        var bestScore = Int.MIN_VALUE

        fun consider(candidate: Response) {
            if (candidate.instrumental || !candidate.hasLyrics()) return
            val match = candidate.matchScore(title, cleanArtist, cleanAlbum, durationSec)
            if (match < MIN_MATCH_SCORE) return
            val total = match + candidate.preferenceScore()
            if (total > bestScore) {
                best = candidate
                bestScore = total
            }
        }

        if (title.isNotBlank()) {
            val exactParams = buildList {
                add("track_name=" + enc(title.trim()))
                if (cleanArtist.isNotBlank()) add("artist_name=" + enc(cleanArtist))
                if (cleanAlbum.isNotBlank()) add("album_name=" + enc(cleanAlbum))
                if (durationSec != null) add("duration=$durationSec")
            }.joinToString("&")
            requestExact("https://lrclib.net/api/get?$exactParams")?.let(::consider)

            if (best.isExactSyncedMatch(durationSec)) {
                return best?.toLyrics()
            }
        }

        val urls = linkedSetOf<String>()
        val primaryTitle = titles.firstOrNull()
        val cleanedTitle = titles.getOrNull(1) ?: primaryTitle
        val primaryArtist = artists.firstOrNull()

        if (primaryTitle != null && primaryArtist != null) {
            urls += searchUrl(primaryTitle, primaryArtist)
            urls += freeSearchUrl("$cleanedTitle $primaryArtist")
        }
        if (cleanedTitle != null && cleanedTitle != primaryTitle && primaryArtist != null) {
            urls += searchUrl(cleanedTitle, primaryArtist)
        }
        if (primaryTitle != null) {
            urls += searchUrl(primaryTitle, null)
        }
        if (cleanedTitle != null && cleanedTitle != primaryTitle) {
            urls += searchUrl(cleanedTitle, null)
        }
        titles.forEach { t ->
            artists.take(3).forEach { a -> urls += searchUrl(t, a) }
        }

        for (url in urls.take(MAX_SEARCHES)) {
            requestSearchResults(url).forEach(::consider)
            if (best.isExactSyncedMatch(durationSec)) break
        }
        return best?.toLyrics()
    }

    private fun Response?.isExactSyncedMatch(durationSec: Int?): Boolean {
        if (this == null || syncedLyrics.isNullOrBlank()) return false
        if (durationSec == null) return false
        val candidateDur = duration ?: return false
        return abs(candidateDur - durationSec) <= EXACT_DURATION_TOLERANCE_SEC
    }

    private fun requestExact(url: String): Response? = runCatching {
        val body = httpGet(url) ?: return null
        json.decodeFromString<Response>(body)
    }.getOrNull()

    private fun requestSearchResults(url: String): List<Response> = runCatching {
        val body = httpGet(url) ?: return emptyList()
        json.decodeFromString<List<Response>>(body)
    }.getOrDefault(emptyList())

    private fun searchUrl(title: String, artist: String?): String =
        "https://lrclib.net/api/search?track_name=" + enc(title) +
                (artist?.takeIf { it.isNotBlank() }?.let { "&artist_name=" + enc(it) } ?: "")

    private fun freeSearchUrl(query: String): String =
        "https://lrclib.net/api/search?q=" + enc(query.trim())

    private fun sanitizeMeta(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower in UNKNOWN_META_VALUES) return ""
        return trimmed
    }

    private fun sanitizeAlbum(value: String): String {
        val cleaned = sanitizeMeta(value)
        if (cleaned.lowercase(Locale.ROOT) in GENERIC_ALBUM_NAMES) return ""
        return cleaned
    }

    internal fun titleVariants(value: String): List<String> {
        val original = value.trim()
        val cleaned = original
            .replace(Regex("""^\d{1,3}\s*[.\-_]\s+"""), "")
            .replace(Regex("""\s*\|.*$"""), "")
            .replace(
                Regex("""\s*\((?i:(?:from|feat\.?|ft\.?|remaster(?:ed)?|official|slowed|reverb|lofi|live|radio\s+edit|lyrical|acoustic|video|full\s+video|audio|original\s+motion\s+picture|bonus\s+track|deluxe)[^)]*)\)\s*"""),
                " ",
            )
            .replace(
                Regex("""\s*\[(?i:(?:from|feat\.?|ft\.?|remaster(?:ed)?|official|slowed|reverb|lofi|live|radio\s+edit|lyrical|acoustic|video|full\s+video|audio|bonus\s+track|deluxe)[^]]*)\]\s*"""),
                " ",
            )
            .replace(
                Regex("""\s+-\s+(?i:(?:remaster(?:ed)?|official\s+audio|lyrics?\s+video|video\s+song|full\s+song|single|bonus\s+track|radio\s+edit|from\s+).*)$"""),
                " ",
            )
            .replace(Regex("""\s+(?i:feat\.?|ft\.?)\s+.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return listOf(original, cleaned)
            .filter { it.isNotBlank() }
            .distinctBy { it.normalized() }
    }

    private fun artistVariants(value: String): List<String> {
        val primaryArtists = value.split(
            Regex(
                """\s*(?:,|;|&|\band\b|\bfeat\.?\b|\bft\.?\b|\bx\b)\s*""",
                RegexOption.IGNORE_CASE,
            ),
        ).map(String::trim).filter(String::isNotBlank)
        return (listOf(value.trim()) + primaryArtists)
            .filter(String::isNotBlank)
            .distinctBy { it.normalized() }
    }

    private fun Response.hasLyrics(): Boolean =
        !plainLyrics.isNullOrBlank() || !syncedLyrics.isNullOrBlank()

    private fun Response.toLyrics(): Lyrics? {
        if (instrumental) return null
        val (selectedText, selectedSynced) = selectLyricsText() ?: return null
        if (selectedSynced) {
            val synced = LyricsParser.parse(selectedText)
            if (synced.lines.isNotEmpty()) return synced
        }
        val lines = selectedText.lines().filter(String::isNotBlank).map(::LyricsLine)
        return lines.takeIf { it.isNotEmpty() }?.let { Lyrics(it, false) }
    }

    private fun Response.preferenceScore(): Int {
        val selection = selectLyricsText() ?: return 0
        val (lyrics, synced) = selection
        return (if (synced) 4 else 0) + languageScore(lyrics)
    }

    private fun Response.selectLyricsText(): Pair<String, Boolean>? {
        val synced = syncedLyrics?.takeIf(String::isNotBlank)
        val plain = plainLyrics?.takeIf(String::isNotBlank)
        if (synced == null) return plain?.let { it to false }
        if (plain == null) return synced to true

        if (languageScore(plain) > languageScore(synced) + 4) {
            return plain to false
        }
        return synced to true
    }

    private fun languageScore(lyrics: String): Int {
        val devanagariCount = lyrics.count { it.code in 0x0900..0x097F }
        val latinCount = lyrics.count { it in 'a'..'z' || it in 'A'..'Z' }
        return when {
            devanagariCount >= 12 -> 30
            latinCount > 0 && hasRomanizedHindi(lyrics) -> 18
            latinCount > 0 -> 8
            else -> 0
        }
    }

    private fun hasRomanizedHindi(value: String): Boolean {
        val tokens = value.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z ]"), " ")
            .split(Regex("\\s+"))
            .toSet()
        val HindiWords = setOf(
            "hai", "hain", "ho", "hoon", "hu", "main", "mein", "tum", "tujh",
            "tera", "teri", "mere", "meri", "dil", "ishq", "pyaar", "pyar",
            "mohabbat", "aankhon", "saath", "kaise", "kyun", "kya", "chale",
            "jaane", "zindagi", "khuda", "sanam", "aaja", "aao", "chahun",
        )
        return tokens.intersect(HindiWords).size >= 2
    }

    private fun Response.matchScore(
        title: String,
        artist: String,
        album: String,
        durationSec: Int?,
    ): Int {
        val wantedTitles =
            titleVariants(title).map { it.normalized() }.filter(String::isNotBlank).toSet()
        val candidateTitle = trackName.normalized()
        if (wantedTitles.isEmpty() || candidateTitle.isBlank()) return Int.MIN_VALUE
        val titleExact = candidateTitle in wantedTitles
        val bestTitle = wantedTitles.maxByOrNull { candidate ->
            when {
                candidateTitle == candidate -> 100
                candidateTitle.contains(candidate) || candidate.contains(candidateTitle) -> 50
                else -> candidate.split(' ').intersect(candidateTitle.split(' ').toSet()).size
            }
        }.orEmpty()
        val wantedTokens = bestTitle.split(' ').filter(String::isNotBlank).toSet()
        val candidateTokens = candidateTitle.split(' ').filter(String::isNotBlank).toSet()
        val titleOverlap = wantedTokens.intersect(candidateTokens).size
        val titleClose = !titleExact &&
                (candidateTitle.contains(bestTitle) || bestTitle.contains(candidateTitle)) &&
                minOf(wantedTokens.size, candidateTokens.size) >= 2 &&
                titleOverlap >= minOf(2, wantedTokens.size)
        if (!titleExact && !titleClose) return Int.MIN_VALUE

        val wantedArtist = artist.normalized()
        val candidateArtist = artistName.normalized()
        val wantedAlbum = album.normalized()
        val candidateAlbum = albumName.normalized()
        var score = if (titleExact) 8 else 4
        if (wantedArtist.isNotBlank() && candidateArtist.isNotBlank()) {
            if (candidateArtist == wantedArtist) score += 6
            else {
                val wantedArtistTokens = wantedArtist.split(' ').filter(String::isNotBlank).toSet()
                val candidateArtistTokens = candidateArtist.split(' ').filter(String::isNotBlank).toSet()
                val overlap = wantedArtistTokens.intersect(candidateArtistTokens).size
                if (overlap > 0) score += minOf(4, overlap * 2)
            }
        }
        if (wantedAlbum.isNotBlank() && candidateAlbum == wantedAlbum) score += 2
        if (durationSec != null && duration != null) {
            val diff = abs(duration - durationSec)
            score += when {
                diff <= 2.0 -> 8
                diff <= 5.0 -> 4
                diff <= 10.0 -> 1
                diff > 25.0 -> -6
                else -> 0
            }
        }
        return score
    }

    private fun String?.normalized(): String = Normalizer
        .normalize(this.orEmpty().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace(Regex("""\([^)]*\)"""), " ")
        .replace(Regex("""[^a-z0-9]+"""), " ")
        .trim()
        .replace(Regex("""\s+"""), " ")

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    private companion object {
        const val CONNECT_TIMEOUT_MS = 4_000
        const val READ_TIMEOUT_MS = 5_000
        const val MAX_SEARCHES = 5
        const val MIN_MATCH_SCORE = 6
        const val EXACT_DURATION_TOLERANCE_SEC = 3.0
        const val USER_AGENT = "Sonora/1.0 (Android Music Player)"
        val UNKNOWN_META_VALUES = setOf("unknown", "<unknown>", "unknown artist", "unknown album")
        val GENERIC_ALBUM_NAMES = setOf("music", "download", "downloads", "audio", "songs")

        fun defaultHttpGet(url: String): String? {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            return try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}

@Serializable
private data class Response(
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    val instrumental: Boolean = false,
)

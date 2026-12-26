package com.glitchik.app.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricsResult(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLines: List<String> = emptyList()
) {
    val isEmpty: Boolean get() = syncedLines.isEmpty() && plainLines.isEmpty()
}

/**
 * Lyrics from the community LRCLIB database (https://lrclib.net).
 *
 * LRCLIB is a free, key-less lyrics API. The app sends only the track title
 * and artist the user is currently playing; no account or identifier leaves
 * the device. Synced (LRC) lyrics are preferred so the player can highlight
 * the current line.
 */
object LyricsApi {
    suspend fun fetch(artist: String, title: String): LyricsResult? = withContext(Dispatchers.IO) {
        runCatching {
            val query = encode("${artist.trim()} ${cleanTitle(title)}".trim())
            val connection = (URL("https://lrclib.net/api/search?q=$query").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Glitchik/0.21 (Android music player)")
            }
            try {
                val status = connection.responseCode
                if (status !in 200..299) return@runCatching null
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseSearchBody(body)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    internal fun parseSearchBody(body: String): LyricsResult? {
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return null
        var plainFallback: LyricsResult? = null
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val syncedRaw = item.optString("syncedLyrics", "")
            val plainRaw = item.optString("plainLyrics", "")
            val synced = LrcParser.parse(syncedRaw)
            if (synced.isNotEmpty()) {
                return LyricsResult(syncedLines = synced, plainLines = LrcParser.plainLines(plainRaw))
            }
            if (plainFallback == null) {
                val plain = LrcParser.plainLines(plainRaw)
                if (plain.isNotEmpty()) plainFallback = LyricsResult(plainLines = plain)
            }
        }
        return plainFallback
    }

    private fun cleanTitle(title: String): String =
        title.replace(Regex("\\s*\\(feat\\..*?\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[.*?]", RegexOption.DOT_MATCHES_ALL), "")
            .trim()

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
}

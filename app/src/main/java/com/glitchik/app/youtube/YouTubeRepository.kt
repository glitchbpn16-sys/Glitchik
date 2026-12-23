package com.glitchik.app.youtube

import com.glitchik.app.OnlineCatalogItem
import com.glitchik.app.YouTubeDataApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** One video row of the YouTube client surface. */
data class YouTubeVideo(
    val id: String,
    val title: String,
    val channelName: String,
    val channelId: String?,
    val durationSec: Long,
    val viewCount: Long?,
    val artworkUrl: String?,
    val isShort: Boolean
) {
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$id"
    val embedUrl: String get() = "https://www.youtube.com/embed/$id?playsinline=1"
}

data class YouTubeComment(
    val author: String,
    val text: String,
    val publishedText: String?
)

data class YouTubeChannel(
    val id: String,
    val name: String,
    val imageUrl: String?,
    val subscriberCount: Long?
)

data class YouTubeChannelVideo(
    val video: YouTubeVideo,
    val channelId: String?
)

/**
 * Repository of the standalone YouTube / YouTube Music client.
 *
 * Data sources, in order:
 * 1. Public Invidious instances (no API key, metadata + comments + trending).
 * 2. Official YouTube Data API v3 when the user configured a key (metadata).
 *
 * Playback never extracts media streams: videos open in the official
 * embed player (WebView) — the same player youtube.com uses — so nothing
 * DRM-protected is touched and no stream scraping happens.
 */
class YouTubeRepository(
    private val dataApiKey: () -> String,
    private val preferredInstance: () -> String?
) {
    companion object {
        val DEFAULT_INSTANCES = listOf(
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be",
            "https://invidious.f5.si"
        )
        private const val USER_AGENT = "Glitchik-Android/0.21 (YouTube client metadata)"
    }

    private val dataApi = YouTubeDataApi()

    private fun instances(): List<String> {
        val preferred = preferredInstance()?.trim()?.trimEnd('/')
        val list = mutableListOf<String>()
        if (!preferred.isNullOrEmpty() && preferred.startsWith("https://")) list.add(preferred)
        DEFAULT_INSTANCES.forEach { if (it !in list) list.add(it) }
        return list
    }

    /** GET with rotation over instances; returns null when all fail. */
    private suspend fun getWithFallback(path: String): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            var lastError: String? = null
            for (base in instances()) {
                val url = "$base$path"
                try {
                    val connection = URL(url).openConnection() as HttpURLConnection
                    connection.connectTimeout = 10_000
                    connection.readTimeout = 12_000
                    connection.setRequestProperty("User-Agent", USER_AGENT)
                    val code = connection.responseCode
                    if (code == 200) {
                        val body = connection.inputStream.bufferedReader().readText()
                        connection.disconnect()
                        return@withContext body to base
                    }
                    lastError = "HTTP $code"
                    connection.disconnect()
                } catch (e: Exception) {
                    lastError = e.message ?: e.javaClass.simpleName
                }
            }
            null
        }

    private suspend fun getFirstOk(path: String): String? = getWithFallback(path)?.first

    private fun parseArtwork(thumbs: org.json.JSONArray?): String? {
        if (thumbs == null) return null
        // Invidious returns best-first usually; pick the last high-res entry.
        for (i in thumbs.length() - 1 downTo 0) {
            val url = thumbs.optJSONObject(i)?.optString("url").orEmpty()
            if (url.isNotBlank()) return url
        }
        return null
    }

    private fun parseVideo(obj: JSONObject, fallbackChannel: String? = null): YouTubeVideo? {
        val id = obj.optString("videoId").ifBlank { obj.optString("id") }
        if (id.isBlank()) return null
        val title = obj.optString("title").ifBlank { return null }
        val channel = obj.optString("author").ifBlank {
            obj.optJSONObject("channel")?.optString("title") ?: fallbackChannel ?: "YouTube"
        }
        val channelId = obj.optString("authorId").ifBlank {
            obj.optJSONObject("channel")?.optString("id") ?: ""
        }.takeIf { it.isNotBlank() }
        val length = obj.optLong("lengthSeconds", obj.optLong("duration", -1L))
        val views = if (obj.has("viewCount")) obj.optLong("viewCount") else null
        val artwork = parseArtwork(obj.optJSONArray("videoThumbnails"))
            ?: obj.optJSONObject("thumbnail")?.optString("url")?.ifBlank { null }
        val isShort = (length in 1..180) || obj.optBoolean("isShort", false)
        return YouTubeVideo(
            id = id,
            title = title,
            channelName = channel,
            channelId = channelId,
            durationSec = length.coerceAtLeast(0L),
            viewCount = views,
            artworkUrl = artwork,
            isShort = isShort
        )
    }

    /** Search videos (metadata only). Returns error message alongside rows. */
    suspend fun search(query: String): Result<List<YouTubeVideo>> {
        val q = query.trim()
        if (q.isEmpty()) return Result.failure(IllegalArgumentException("Пустой запрос"))
        val encoded = java.net.URLEncoder.encode(q, "UTF-8")
        val body = getFirstOk("/api/v1/search?q=$encoded&type=video")
        if (body != null) {
            return try {
                val array = org.json.JSONArray(body)
                val videos = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        // Only video rows here; channels/playlists are handled separately.
                        if (obj.has("authorId") && !obj.has("videoId") && obj.has("subCount")) continue
                        parseVideo(obj)?.let { add(it) }
                    }
                }
                Result.success(videos)
            } catch (e: Exception) {
                Result.failure(Exception("Разбор ответа Invidious: ${e.message}"))
            }
        }
        // Fallback: official Data API (metadata only).
        val key = dataApiKey()
        if (key.isNotBlank()) {
            return try {
                val items: List<OnlineCatalogItem> = dataApi.searchVideos(q, key)
                Result.success(
                    items.mapNotNull { item ->
                        if (item.id.isBlank()) null else YouTubeVideo(
                            id = item.id,
                            title = item.title,
                            channelName = item.creator,
                            channelId = null,
                            durationSec = 0L,
                            viewCount = null,
                            artworkUrl = item.artworkUrl,
                            isShort = false
                        )
                    }
                )
            } catch (e: Exception) {
                Result.failure(
                    Exception(
                        "Invidious недоступен (${e.message}); Data API key не настроен или квота исчерпана"
                    )
                )
            }
        }
        return Result.failure(
            Exception("Ни Invidious, ни YouTube Data API недоступны — проверь сеть или добавь API key в настройках")
        )
    }

    /** Home / recommendations: trending as the public stand-in for the feed. */
    suspend fun trending(): Result<List<YouTubeVideo>> = withContext(Dispatchers.IO) {
        val body = getFirstOk("/api/v1/trending?region=US")
            ?: return@withContext Result.failure(
                Exception("Лента недоступна: ни один Invidious-инстанс не ответил")
            )
        try {
            val array = org.json.JSONArray(body)
            val videos = buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { parseVideo(it) }?.let { add(it) }
                }
            }
            Result.success(videos)
        } catch (e: Exception) {
            Result.failure(Exception("Разбор ленты: ${e.message}"))
        }
    }

    /** Shorts: short videos from search (no dedicated public endpoint). */
    suspend fun shorts(): Result<List<YouTubeVideo>> =
        search("shorts").map { list -> list.filter { it.isShort }.ifEmpty { list.take(20) } }

    /** Comments for a video (top). Empty list when instance has none. */
    suspend fun comments(videoId: String): Result<List<YouTubeComment>> {
        if (videoId.isBlank() || !videoId.all { it.isLetterOrDigit() || it == '-' || it == '_' }) {
            return Result.failure(IllegalArgumentException("Некорректный video id"))
        }
        val body = getFirstOk("/api/v1/comments/$videoId?sort_by=top")
            ?: return Result.failure(Exception("Комментарии недоступны: Invidious не ответил"))
        return try {
            val json = JSONObject(body)
            val array = json.optJSONArray("comments") ?: org.json.JSONArray()
            val comments = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        YouTubeComment(
                            author = obj.optString("author", "Пользователь"),
                            text = obj.optString("content"),
                            publishedText = obj.optString("publishedText").ifBlank { null }
                        )
                    )
                }
            }
            Result.success(comments)
        } catch (e: Exception) {
            Result.failure(Exception("Разбор комментариев: ${e.message}"))
        }
    }

    /** Channel metadata. */
    suspend fun channel(channelId: String): Result<YouTubeChannel> {
        val id = channelId.removePrefix("ytch:")
        val body = getFirstOk("/api/v1/channels/$id")
            ?: return Result.failure(Exception("Канал недоступен: Invidious не ответил"))
        return try {
            val json = JSONObject(body)
            val thumbs = json.optJSONArray("authorThumbnails")
            Result.success(
                YouTubeChannel(
                    id = id,
                    name = json.optString("author", "Канал"),
                    imageUrl = parseArtwork(thumbs),
                    subscriberCount = if (json.has("subCount")) json.optLong("subCount") else null
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("Разбор канала: ${e.message}"))
        }
    }

    /** Videos of a channel (latest). */
    suspend fun channelVideos(channelId: String): Result<List<YouTubeVideo>> {
        val id = channelId.removePrefix("ytch:")
        val body = getFirstOk("/api/v1/channels/$id/videos")
            ?: return Result.failure(Exception("Видео канала недоступны"))
        return try {
            val array = org.json.JSONArray(body)
            Result.success(
                buildList {
                    for (i in 0 until array.length()) {
                        array.optJSONObject(i)?.let { parseVideo(it) }?.let { add(it) }
                    }
                }
            )
        } catch (e: Exception) {
            Result.failure(Exception("Разбор видео канала: ${e.message}"))
        }
    }
}

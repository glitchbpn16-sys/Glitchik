package com.glitchik.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

enum class CatalogSource(val label: String) {
    SPOTIFY("Spotify"),
    YOUTUBE_MUSIC("YouTube Music"),
    YOUTUBE("YouTube"),
    SOUNDCLOUD("SoundCloud"),
    PEERTUBE("PeerTube"),
    BANDCAMP("Bandcamp"),
    MEDIA_CCC("media.ccc.de")
}

enum class CatalogItemKind {
    TRACK,
    VIDEO
}

/**
 * Metadata returned by a provider API. Search results never imply that media
 * bytes are available; playback is enabled only when the provider exposes an
 * explicitly permitted stream endpoint.
 */
data class OnlineCatalogItem(
    val source: CatalogSource,
    val kind: CatalogItemKind,
    val id: String,
    val title: String,
    val creator: String,
    val collection: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long? = null,
    val permalinkUrl: String,
    val playable: Boolean = false,
    val attribution: String? = null
)

data class OnlineSearchState(
    val query: String = "",
    val items: List<OnlineCatalogItem> = emptyList(),
    val loading: Boolean = false,
    val message: String = "",
    val spotifyMessage: String? = null,
    val youtubeMusicMessage: String? = null,
    val youtubeMessage: String? = null,
    val soundCloudMessage: String? = null,
    val peerTubeMessage: String? = null,
    val bandcampMessage: String? = null,
    val mediaCccMessage: String? = null
)

/**
 * Official YouTube Data API v3 adapter. It returns video metadata only.
 * The Data API does not return downloadable media files or audio streams.
 */
class YouTubeDataApi {
    suspend fun searchVideos(query: String, apiKey: String): List<OnlineCatalogItem> =
        searchVideosForSource(query, apiKey, CatalogSource.YOUTUBE)

    suspend fun searchMusicVideos(query: String, apiKey: String): List<OnlineCatalogItem> =
        searchVideosForSource(query, apiKey, CatalogSource.YOUTUBE_MUSIC)

    private suspend fun searchVideosForSource(
        query: String,
        apiKey: String,
        source: CatalogSource
    ): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
            require(query.isNotBlank()) { "Введи название трека или исполнителя." }
            require(apiKey.isNotBlank()) { "Добавь YouTube Data API key в Настройках." }

            val requestBuilder = Uri.parse("https://www.googleapis.com/youtube/v3/search").buildUpon()
                .appendQueryParameter("part", "snippet")
                .appendQueryParameter("type", "video")
                .appendQueryParameter("videoEmbeddable", "true")
                .appendQueryParameter("maxResults", "20")
                .appendQueryParameter("q", query.trim())
            if (source == CatalogSource.YOUTUBE_MUSIC) {
                requestBuilder.appendQueryParameter("videoCategoryId", "10")
            }
            val uri = requestBuilder.build()

            val json = getJson(uri.toString(), headers = mapOf("x-goog-api-key" to apiKey.trim()))
            val items = json.optJSONArray("items") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
                    val snippet = item.optJSONObject("snippet") ?: continue
                    val title = snippet.optString("title").takeIf(String::isNotBlank) ?: continue
                    if (id.isBlank()) continue
                    val thumbnails = snippet.optJSONObject("thumbnails")
                    val image = thumbnails?.optJSONObject("high")?.optString("url")
                        ?.takeIf(String::isNotBlank)
                        ?: thumbnails?.optJSONObject("medium")?.optString("url")
                    add(
                        OnlineCatalogItem(
                            source = source,
                            kind = CatalogItemKind.VIDEO,
                            id = id,
                            title = title,
                            creator = snippet.optString("channelTitle", "YouTube"),
                            artworkUrl = image,
                            permalinkUrl = "https://www.youtube.com/watch?v=$id",
                            playable = false,
                            attribution = if (source == CatalogSource.YOUTUBE_MUSIC) {
                                "YouTube Music · метаданные YouTube Data API · официальный встроенный плеер"
                            } else {
                                "YouTube · метаданные YouTube Data API · официальный встроенный плеер"
                            }
                        )
                    )
                }
            }
        }
}

/**
 * Native client for the Glitchik SoundCloud gateway.
 *
 * SoundCloud currently treats public API applications as confidential clients.
 * The Client Secret therefore belongs in the gateway's server-side secrets,
 * never in this Android APK.
 */
data class SoundCloudResolvedStream(val url: String, val mimeType: String)

class SoundCloudGatewayApi(baseUrl: String) {
    private val base = normalizeGatewayUrl(baseUrl)

    suspend fun searchTracks(query: String): List<OnlineCatalogItem> =
        withContext(Dispatchers.IO) {
            require(query.isNotBlank()) { "Введи название трека или исполнителя." }
            val request = Uri.parse("$base/api/soundcloud/search").buildUpon()
                .appendQueryParameter("q", query.trim())
                .build()
            val json = getJson(request.toString())
            val items = json.optJSONArray("items") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: continue
                    val title = item.optString("title").takeIf(String::isNotBlank) ?: continue
                    val artist = item.optString("artist").takeIf(String::isNotBlank) ?: "SoundCloud creator"
                    val duration = item.optLong("duration_ms", -1L).takeIf { it >= 0L }
                    add(
                        OnlineCatalogItem(
                            source = CatalogSource.SOUNDCLOUD,
                            kind = CatalogItemKind.TRACK,
                            id = id,
                            title = title,
                            creator = artist,
                            artworkUrl = item.optString("artwork_url").takeIf(String::isNotBlank),
                            durationMs = duration,
                            permalinkUrl = item.optString("permalink_url"),
                            playable = item.optBoolean("playable", false),
                            attribution = "SoundCloud · $artist"
                        )
                    )
                }
            }
        }

    /**
     * Resolves a short-lived, provider-approved stream URL on demand.
     * The gateway never returns a permanent cached media URL to the app.
     */
    suspend fun resolveStream(itemId: String): SoundCloudResolvedStream = withContext(Dispatchers.IO) {
        require(itemId.matches(Regex("soundcloud:tracks:[0-9]{1,24}"))) {
            "Некорректный идентификатор SoundCloud."
        }
        val json = getJson("$base/api/soundcloud/tracks/$itemId/stream")
        val streamUrl = json.optString("stream_url")
        require(streamUrl.startsWith("https://")) {
            "SoundCloud не вернул разрешённый поток для этого трека."
        }
        val mimeType = json.optString("mime_type").takeIf(String::isNotBlank)
            ?: "audio/*"
        SoundCloudResolvedStream(streamUrl, mimeType)
    }

    private fun normalizeGatewayUrl(value: String): String {
        val uri = Uri.parse(value.trim())
        require(uri.scheme == "https" && !uri.host.isNullOrBlank()) {
            "Для SoundCloud gateway нужен HTTPS-адрес."
        }
        return uri.toString().trimEnd('/')
    }
}

private const val MAX_PROVIDER_JSON_BYTES = 2 * 1024 * 1024

private fun readProviderJsonLimited(input: InputStream): String {
    val output = ByteArrayOutputStream(minOf(MAX_PROVIDER_JSON_BYTES, 8_192))
    val buffer = ByteArray(8_192)
    var total = 0

    while (true) {
        val readSize = minOf(buffer.size, MAX_PROVIDER_JSON_BYTES - total + 1)
        val count = input.read(buffer, 0, readSize)
        if (count < 0) break
        if (count == 0) continue
        total += count
        require(total <= MAX_PROVIDER_JSON_BYTES) {
            "Ответ музыкального источника превышает допустимый размер 2 MiB."
        }
        output.write(buffer, 0, count)
    }

    return String(output.toByteArray(), Charsets.UTF_8)
}

private fun getJson(
    rawUrl: String,
    headers: Map<String, String> = emptyMap()
): JSONObject {
    val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "Glitchik-Android/0.27")
        headers.forEach { (name, value) ->
            if (value.isNotBlank()) setRequestProperty(name, value)
        }
    }
    try {
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.use(::readProviderJsonLimited).orEmpty()
        if (status !in 200..299) {
            val detail = runCatching { JSONObject(body).optString("error_description") }.getOrNull()
                ?.takeIf(String::isNotBlank)
            throw IllegalStateException(detail ?: "Источник вернул HTTP $status.")
        }
        return JSONObject(body)
    } finally {
        connection.disconnect()
    }
}

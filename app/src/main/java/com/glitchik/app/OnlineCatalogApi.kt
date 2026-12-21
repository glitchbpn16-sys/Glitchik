package com.glitchik.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.glitchik.app.nativebridge.GlitchikNative

enum class CatalogSource(val label: String) {
    SPOTIFY("Spotify"),
    YOUTUBE("YouTube"),
    SOUNDCLOUD("SoundCloud")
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
    val youtubeMessage: String? = null,
    val soundCloudMessage: String? = null
)

private fun catalogData(raw: String): JSONObject {
    val result = JSONObject(raw)
    if (!result.optBoolean("ok")) {
        throw IllegalStateException(
            result.optString("error").takeIf { it.isNotBlank() && it != "null" }
                ?: "Не удалось выполнить запрос к музыкальному источнику."
        )
    }
    return result.optJSONObject("data") ?: JSONObject()
}

private fun JSONObject.stringOrNull(key: String): String? =
    optString(key).takeIf { it.isNotBlank() && it != "null" }

private fun catalogItems(raw: String): List<OnlineCatalogItem> {
    val data = catalogData(raw)
    val items = data.optJSONArray("items") ?: JSONArray()
    return buildList {
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val source = runCatching {
                CatalogSource.valueOf(item.optString("source"))
            }.getOrNull() ?: continue
            val kind = runCatching {
                CatalogItemKind.valueOf(item.optString("kind"))
            }.getOrNull() ?: continue
            val id = item.stringOrNull("id") ?: continue
            val title = item.stringOrNull("title") ?: continue
            add(
                OnlineCatalogItem(
                    source = source,
                    kind = kind,
                    id = id,
                    title = title,
                    creator = item.stringOrNull("creator") ?: "Unknown",
                    collection = item.stringOrNull("collection"),
                    artworkUrl = item.stringOrNull("artworkUrl"),
                    durationMs = if (item.isNull("durationMs")) null else item.optLong("durationMs"),
                    permalinkUrl = item.stringOrNull("permalinkUrl").orEmpty(),
                    playable = item.optBoolean("playable", false),
                    attribution = item.stringOrNull("attribution")
                )
            )
        }
    }
}

/**
 * Official YouTube Data API v3 adapter. Rust handles HTTP requests and JSON
 * normalization. The Data API returns video metadata only, not audio streams.
 */
class YouTubeDataApi {
    suspend fun searchVideos(query: String, apiKey: String): List<OnlineCatalogItem> =
        withContext(Dispatchers.IO) {
            catalogItems(GlitchikNative.nativeSearchYouTube(query, apiKey))
        }
}

/**
 * SoundCloud requests are sent through the official API gateway. Its Client
 * Secret remains in Cloudflare Secrets and is never bundled in this APK.
 */
data class SoundCloudResolvedStream(val url: String, val mimeType: String)

class SoundCloudGatewayApi(baseUrl: String) {
    private val base = baseUrl.trim().trimEnd('/')

    suspend fun searchTracks(query: String): List<OnlineCatalogItem> =
        withContext(Dispatchers.IO) {
            catalogItems(GlitchikNative.nativeSearchSoundCloud(query, base))
        }

    suspend fun resolveStream(itemId: String): SoundCloudResolvedStream =
        withContext(Dispatchers.IO) {
            val data = catalogData(
                GlitchikNative.nativeResolveSoundCloud(itemId, base)
            )
            val url = data.stringOrNull("url")
                ?: throw IllegalStateException(
                    "SoundCloud не вернул разрешённый поток для этого трека."
                )
            val mimeType = data.stringOrNull("mimeType") ?: "audio/*"
            SoundCloudResolvedStream(url, mimeType)
        }
}

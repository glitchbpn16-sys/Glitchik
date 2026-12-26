package com.glitchik.extractors

import java.text.NumberFormat
import java.util.Locale

/**
 * Audius public API adapter (https://docs.audius.co).
 *
 * Audius is a decentralized, open music catalog: discovery-provider nodes
 * serve a public REST API that needs no account and no API key (only the
 * `app_name` attribution parameter). Streaming a public track goes through
 * the official `/tracks/{id}/stream` endpoint; the returned audio is the
 * artist-published file served by the Audius content network. Downloads are
 * resolved only for tracks the API marks downloadable by their creator, and
 * the app keeps artist attribution visible for every Audius track.
 *
 * Parsing is pure and defensive: unknown/extra fields are ignored, so API
 * additions do not break older builds.
 */
class AudiusExtractor(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val appName: String = "Glitchik"
) {
    fun trendingTracks(limit: Int = 10, time: String? = null): List<ExtractorTrack> {
        val safeLimit = limit.coerceIn(1, 50)
        val timeParam = if (time.isNullOrBlank()) "" else "&time=${ExtractorHttp.encode(time)}"
        val json = ExtractorHttp.getText("$baseUrl/tracks/trending?limit=$safeLimit&offset=0$timeParam&app_name=${ExtractorHttp.encode(appName)}")
        return parseTracks(json)
    }

    fun searchTracks(query: String, limit: Int = 20): List<ExtractorTrack> {
        require(query.isNotBlank()) { "Введи название трека или исполнителя." }
        val safeLimit = limit.coerceIn(1, 50)
        val json = ExtractorHttp.getText(
            "$baseUrl/tracks/search?query=${ExtractorHttp.encode(query.trim())}&limit=$safeLimit&app_name=${ExtractorHttp.encode(appName)}"
        )
        return parseTracks(json)
    }

    fun trendingPlaylists(limit: Int = 10): List<ExtractorPlaylist> {
        val safeLimit = limit.coerceIn(1, 50)
        val json = ExtractorHttp.getText("$baseUrl/playlists/trending?limit=$safeLimit&offset=0&app_name=${ExtractorHttp.encode(appName)}")
        return parsePlaylists(json)
    }

    fun trackById(trackId: String): ExtractorTrack? {
        val json = ExtractorHttp.getText("$baseUrl/tracks/${ExtractorHttp.encode(trackId)}?app_name=${ExtractorHttp.encode(appName)}")
        val root = JsonParser.parse(json).asObjectOrNull() ?: return null
        val data = root.entries["data"] as? JsonObjectValue ?: return null
        return parseTrack(data)
    }

    /**
     * Returns a playable stream URL for a public Audius track. Prefers the
     * signed URL embedded by the API response; falls back to following the
     * official stream endpoint redirect. Throws when the track is not
     * streamable by the creator's settings.
     */
    fun resolveStreamUrl(trackId: String): String {
        val track = trackById(trackId)
        if (track != null && !track.playable) {
            throw IllegalStateException("Трек недоступен для воспроизведения по настройкам автора.")
        }
        track?.streamUrl?.takeIf { it.startsWith("https://") }?.let { return it }
        val finalUrl = ExtractorHttp.resolveRedirectFinalUrl(
            "$baseUrl/tracks/${ExtractorHttp.encode(trackId)}/stream?app_name=${ExtractorHttp.encode(appName)}"
        )
        require(finalUrl.startsWith("https://")) { "Audius не вернул поток для этого трека." }
        return finalUrl
    }

    /**
     * Returns a download URL only when the creator allows downloads
     * (`is_downloadable` and access.download in the API response).
     */
    fun resolveDownloadUrl(trackId: String): String {
        val track = trackById(trackId)
        if (track == null || !track.downloadable) {
            throw IllegalStateException("Автор запретил скачивание этого трека.")
        }
        track.downloadUrl?.takeIf { it.startsWith("https://") }?.let { return it }
        val finalUrl = ExtractorHttp.resolveRedirectFinalUrl(
            "$baseUrl/tracks/${ExtractorHttp.encode(trackId)}/download?app_name=${ExtractorHttp.encode(appName)}"
        )
        require(finalUrl.startsWith("https://")) { "Audius не вернул ссылку для скачивания." }
        return finalUrl
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://discoveryprovider.audius.co/v1"
        const val SOURCE_AUDIUS = "audius"

        fun parseTracks(jsonText: String): List<ExtractorTrack> {
            val root = JsonParser.parse(jsonText).asObjectOrNull() ?: return emptyList()
            val data = root.arr("data")
            return data.mapNotNull { item -> (item as? JsonObjectValue)?.let(::parseTrack) }
        }

        fun parsePlaylists(jsonText: String): List<ExtractorPlaylist> {
            val root = JsonParser.parse(jsonText).asObjectOrNull() ?: return emptyList()
            val data = root.arr("data")
            return data.mapNotNull { item ->
                val obj = item as? JsonObjectValue ?: return@mapNotNull null
                val id = obj.str("id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = obj.str("playlist_name") ?: obj.str("name") ?: obj.str("title")
                    ?: return@mapNotNull null
                val owner = obj.child("user")?.str("name") ?: "Audius"
                val artwork = obj.child("artwork")
                val artworkUrl = artwork.str("480x480") ?: artwork.str("150x150") ?: artwork.str("1000x1000")
                val permalink = permalinkUrl(obj.str("permalink"))
                val trackIds = mutableListOf<String>()
                obj.arr("track_ids").forEach { value ->
                    (value as? JsonStringValue)?.value?.takeIf { it.isNotBlank() }?.let(trackIds::add)
                }
                if (trackIds.isEmpty()) {
                    obj.child("playlist_contents")?.arr("track_ids")?.forEach { value ->
                        val entry = value as? JsonObjectValue ?: return@forEach
                        (entry.str("track_id") ?: entry.str("id"))?.takeIf { it.isNotBlank() }?.let(trackIds::add)
                    }
                }
                ExtractorPlaylist(
                    source = SOURCE_AUDIUS,
                    providerId = id,
                    title = title,
                    owner = owner,
                    artworkUrl = artworkUrl,
                    permalinkUrl = permalink,
                    trackIds = trackIds,
                    playCount = obj.long("total_play_count")
                )
            }
        }

        fun parseTrack(obj: JsonObjectValue): ExtractorTrack? {
            val id = obj.str("id")?.takeIf { it.isNotBlank() } ?: return null
            val title = obj.str("title")?.takeIf { it.isNotBlank() } ?: return null
            if (obj.bool("is_delete") == true) return null
            val user = obj.child("user")
            val artist = user?.str("name") ?: user?.str("handle") ?: "Неизвестный артист"
            val artwork = obj.child("artwork")
            val artworkUrl = artwork.str("480x480") ?: artwork.str("150x150") ?: artwork.str("1000x1000")
            val access = obj.child("access")
            val playable = obj.bool("is_streamable") == true || access?.bool("stream") == true
            val downloadable = obj.bool("is_downloadable") == true && access?.bool("download") != false
            val durationMs = obj.long("duration")?.takeIf { it > 0 }?.times(1000L)
            val playCount = obj.long("play_count")
            val badge = playCount?.let { count ->
                val formatted = NumberFormat.getNumberInstance(Locale("ru", "RU")).format(count)
                "Audius · $formatted прослушиваний"
            }
            return ExtractorTrack(
                source = SOURCE_AUDIUS,
                providerId = id,
                title = title,
                artist = artist,
                album = obj.child("album_backlink")?.str("title"),
                artworkUrl = artworkUrl,
                durationMs = durationMs,
                permalinkUrl = permalinkUrl(obj.str("permalink")),
                playable = playable,
                downloadable = downloadable,
                streamUrl = obj.child("stream")?.str("url"),
                downloadUrl = obj.child("download")?.str("url"),
                mimeType = "audio/mpeg",
                playCount = playCount,
                badge = badge
            )
        }

        private fun permalinkUrl(raw: String?): String {
            val value = raw?.trim().orEmpty()
            return when {
                value.startsWith("https://") -> value
                value.startsWith("/") -> "https://audius.co$value"
                value.isBlank() -> ""
                else -> "https://audius.co/$value"
            }
        }
    }
}

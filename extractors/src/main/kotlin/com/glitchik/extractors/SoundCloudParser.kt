package com.glitchik.extractors

/**
 * Pure parsers for the Glitchik SoundCloud gateway responses.
 *
 * The gateway (backend/soundcloud-gateway) keeps SoundCloud credentials on
 * the server and normalizes the official API into the small JSON shapes
 * parsed here:
 *  - search:  {"items":[{id,title,artist,artwork_url,duration_ms,permalink_url,playable}]}
 *  - stream:  {"stream_url":"https://…m3u8…","mime_type":"audio/…"}
 *
 * Only tracks the gateway marks playable (official API `access=playable`)
 * become playable here; everything else stays metadata-only.
 */
object SoundCloudGatewayParser {
    const val SOURCE_SOUNDCLOUD = "soundcloud"

    fun parseSearch(jsonText: String): List<ExtractorTrack> {
        val root = JsonParser.parse(jsonText).asObjectOrNull() ?: return emptyList()
        return root.arr("items").mapNotNull { item ->
            val obj = item as? JsonObjectValue ?: return@mapNotNull null
            val id = obj.str("id")?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val title = obj.str("title")?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val artist = obj.str("artist")?.takeIf(String::isNotBlank) ?: "SoundCloud creator"
            ExtractorTrack(
                source = SOURCE_SOUNDCLOUD,
                providerId = id,
                title = title,
                artist = artist,
                artworkUrl = obj.str("artwork_url")?.takeIf(String::isNotBlank),
                durationMs = obj.long("duration_ms")?.takeIf { it >= 0L },
                permalinkUrl = obj.str("permalink_url").orEmpty(),
                playable = obj.bool("playable") == true,
                downloadable = false,
                badge = "SoundCloud · $artist"
            )
        }
    }

    /** Returns stream URL to MIME type, or null when the gateway gave no HTTPS stream. */
    fun parseStream(jsonText: String): Pair<String, String>? {
        val root = JsonParser.parse(jsonText).asObjectOrNull() ?: return null
        val url = root.str("stream_url")?.takeIf { it.startsWith("https://") } ?: return null
        val mime = root.str("mime_type")?.takeIf(String::isNotBlank) ?: "audio/*"
        return url to mime
    }
}

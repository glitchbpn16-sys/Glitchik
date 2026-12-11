package com.glitchik.app.integration

import java.net.URI

/**
 * Converts trusted Spotify share links or URIs to the unmodified official
 * Spotify Embed URL. Arbitrary hosts, schemes and path shapes are rejected.
 */
internal fun spotifyEmbedUrlFromLink(input: String): String? {
    val value = input.trim()
    if (value.isEmpty() || value.length > 2_048) return null

    val contentTypes = setOf("track", "album", "playlist", "artist", "show", "episode")
    val spotifyUri = Regex("^spotify:([a-z]+):([A-Za-z0-9]{10,64})$").matchEntire(value)
    if (spotifyUri != null) {
        val type = spotifyUri.groupValues[1]
        val id = spotifyUri.groupValues[2]
        return if (type in contentTypes) "https://open.spotify.com/embed/$type/$id" else null
    }

    val uri = runCatching { URI(value) }.getOrNull() ?: return null
    if (
        uri.scheme != "https" ||
        uri.host != "open.spotify.com" ||
        uri.userInfo != null ||
        uri.port != -1
    ) return null

    val segments = uri.path.orEmpty().split('/').filter(String::isNotBlank).toMutableList()
    if (segments.firstOrNull()?.startsWith("intl-") == true) segments.removeAt(0)
    if (segments.firstOrNull() == "embed") segments.removeAt(0)
    if (segments.size != 2) return null

    val type = segments[0]
    val id = segments[1]
    if (type !in contentTypes || !id.matches(Regex("^[A-Za-z0-9]{10,64}$"))) return null
    return "https://open.spotify.com/embed/$type/$id"
}

package com.glitchik.app

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Resolves a video identifier from a YouTube URL or a bare Data API video ID.
 * Only YouTube-owned hosts and canonical 11-character video IDs are accepted.
 */
internal fun extractYouTubeVideoId(value: String): String? {
    val candidate = value.trim()
    if (candidate.matches(Regex("^[A-Za-z0-9_-]{11}$"))) return candidate
    if (candidate.length !in 1..2_048) return null

    val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.userInfo != null) return null
    val host = uri.host?.lowercase() ?: return null
    val allowedHost = host == "youtube.com" ||
        host == "www.youtube.com" ||
        host == "m.youtube.com" ||
        host == "music.youtube.com" ||
        host == "youtu.be" ||
        host == "www.youtube-nocookie.com"
    if (!allowedHost) return null

    val id = when {
        host == "youtu.be" -> uri.path.trim('/').substringBefore('/')
        uri.path == "/watch" -> {
            val query = uri.rawQuery ?: return null
            query.split('&').firstNotNullOfOrNull { part ->
                val key = part.substringBefore('=')
                if (key != "v") return@firstNotNullOfOrNull null
                val raw = part.substringAfter('=', "")
                runCatching { URLDecoder.decode(raw, StandardCharsets.UTF_8.name()) }.getOrNull()
            }
        }
        uri.path.startsWith("/embed/") ||
            uri.path.startsWith("/shorts/") ||
            uri.path.startsWith("/live/") -> uri.path.substringAfter('/').substringAfter('/').substringBefore('/')
        else -> null
    }
    return id?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{11}$")) }
}

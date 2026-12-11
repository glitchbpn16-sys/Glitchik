package com.glitchik.app.integration

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal data class SpotifyRedirectPayload(
    val code: String?,
    val state: String?,
    val error: String?
)

/**
 * Accepts only Glitchik's dedicated Spotify callback route.
 * The callback carries authorization data only; PKCE verification and token
 * exchange remain in SpotifyOAuthClient.
 */
internal fun parseSpotifyRedirectPayload(rawUri: String): SpotifyRedirectPayload? {
    if (rawUri.length !in 1..8_192) return null
    val uri = runCatching { URI(rawUri) }.getOrNull() ?: return null
    if (
        uri.scheme != "com.glitchik.app" ||
        uri.host != "spotify" ||
        uri.path != "/callback" ||
        uri.userInfo != null ||
        uri.fragment != null
    ) return null

    val params = linkedMapOf<String, String>()
    val query = uri.rawQuery ?: return null
    for (part in query.split('&')) {
        if (part.isBlank()) continue
        val separator = part.indexOf('=')
        val rawKey = if (separator >= 0) part.substring(0, separator) else part
        val rawValue = if (separator >= 0) part.substring(separator + 1) else ""
        val key = runCatching {
            URLDecoder.decode(rawKey, StandardCharsets.UTF_8.name())
        }.getOrNull() ?: return null
        val value = runCatching {
            URLDecoder.decode(rawValue, StandardCharsets.UTF_8.name())
        }.getOrNull() ?: return null
        if (key.isBlank() || params.containsKey(key)) return null
        params[key] = value
    }

    return SpotifyRedirectPayload(
        code = params["code"]?.takeIf(String::isNotBlank),
        state = params["state"]?.takeIf(String::isNotBlank),
        error = params["error"]?.takeIf(String::isNotBlank)
    ).takeIf { it.code != null || it.error != null }
}

internal fun spotifyOAuthStateMatches(expected: String, actual: String): Boolean {
    if (expected.isBlank() || actual.isBlank()) return false
    return MessageDigest.isEqual(
        expected.toByteArray(StandardCharsets.UTF_8),
        actual.toByteArray(StandardCharsets.UTF_8)
    )
}

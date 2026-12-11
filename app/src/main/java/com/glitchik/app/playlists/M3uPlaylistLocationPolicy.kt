package com.glitchik.app.playlists

import java.net.URI
import java.util.Locale

/**
 * Local playlist import must not silently turn a metadata list into remote
 * streaming. Only absolute Android content:// and file:// URIs are accepted.
 * The caller still checks whether each URI is readable by this installation.
 */
object M3uPlaylistLocationPolicy {
    fun isSupportedLocalUri(raw: String): Boolean {
        val value = raw.trim()
        if (value.isEmpty() || value.any(Char::isWhitespace)) return false

        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        if (!uri.isAbsolute || uri.isOpaque || uri.rawUserInfo != null || uri.rawFragment != null) {
            return false
        }

        return when (uri.scheme?.lowercase(Locale.ROOT)) {
            "content" -> !uri.rawAuthority.isNullOrBlank() && !uri.rawPath.isNullOrBlank()
            "file" -> uri.rawAuthority.isNullOrEmpty() &&
                !uri.rawPath.isNullOrBlank() &&
                uri.rawPath.split('/').none { it == ".." }
            else -> false
        }
    }
}

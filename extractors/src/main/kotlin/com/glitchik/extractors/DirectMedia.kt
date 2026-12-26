package com.glitchik.extractors

import java.net.URI
import java.util.Locale

/**
 * Classifies user-supplied direct media URLs.
 *
 * Explicit HLS playlists (.m3u8) and direct audio/video files are supported.
 * DASH manifests (.mpd) are recognized but reported separately: the app
 * currently ships the Media3 HLS module, not the DASH module, so callers can
 * explain that instead of failing inside the player.
 */
object DirectMedia {
    private val audioMimeTypes = mapOf(
        "mp3" to "audio/mpeg",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "wav" to "audio/wav",
        "flac" to "audio/flac",
        "ogg" to "audio/ogg",
        "oga" to "audio/ogg",
        "opus" to "audio/opus"
    )

    private val videoMimeTypes = mapOf(
        "mp4" to "video/mp4",
        "m4v" to "video/x-m4v",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "mov" to "video/quicktime",
        "avi" to "video/x-msvideo",
        "3gp" to "video/3gpp",
        "mpeg" to "video/mpeg",
        "mpg" to "video/mpeg"
    )

    fun classify(rawUrl: String): DirectMediaInfo? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (uri.host.isNullOrBlank()) return null
        val path = (uri.path ?: return null).lowercase(Locale.ROOT)
        val extension = path.substringAfterLast('.', "").substringBefore('/')

        return when {
            extension == "m3u8" -> DirectMediaInfo(trimmed, DirectMediaKind.HLS, extension, "application/x-mpegURL")
            extension == "mpd" -> DirectMediaInfo(trimmed, DirectMediaKind.DASH, extension, "application/dash+xml")
            extension in audioMimeTypes -> DirectMediaInfo(
                trimmed, DirectMediaKind.AUDIO, extension, audioMimeTypes.getValue(extension)
            )
            extension in videoMimeTypes -> DirectMediaInfo(
                trimmed, DirectMediaKind.VIDEO, extension, videoMimeTypes.getValue(extension)
            )
            else -> null
        }
    }

    fun isHls(rawUrl: String): Boolean = classify(rawUrl)?.kind == DirectMediaKind.HLS
}

package com.glitchik.extractors

/**
 * Normalized catalog models shared by every extractor.
 *
 * [source] is a stable provider key ("audius", "soundcloud", "direct").
 * [providerId] is unique inside that provider (Audius track id, or the
 * SoundCloud gateway URN such as "soundcloud:tracks:123").
 * [streamUrl] is the provider-signed playable URL when the API already
 * returned one; it may expire, so playback code should re-resolve lazily.
 */
data class ExtractorTrack(
    val source: String,
    val providerId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long? = null,
    val permalinkUrl: String = "",
    val playable: Boolean = false,
    val downloadable: Boolean = false,
    val streamUrl: String? = null,
    val downloadUrl: String? = null,
    val mimeType: String? = null,
    val playCount: Long? = null,
    val badge: String? = null
)

data class ExtractorPlaylist(
    val source: String,
    val providerId: String,
    val title: String,
    val owner: String,
    val artworkUrl: String? = null,
    val permalinkUrl: String = "",
    val trackIds: List<String> = emptyList(),
    val playCount: Long? = null
)

enum class DirectMediaKind {
    AUDIO,
    VIDEO,
    HLS,
    DASH
}

data class DirectMediaInfo(
    val url: String,
    val kind: DirectMediaKind,
    val extension: String,
    val mimeType: String
)

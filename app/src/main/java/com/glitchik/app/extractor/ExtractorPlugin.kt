package com.glitchik.app.extractor

import android.net.Uri

enum class ExtractorCapability {
    CATALOG_SEARCH,
    PUBLIC_AUDIO_STREAM
}

/**
 * Extension point for documented public endpoints and content the user may
 * access. It exposes no DRM-removal, private-endpoint or credential-scraping API.
 */
interface ExtractorPlugin {
    val id: String
    val displayName: String
    val capabilities: Set<ExtractorCapability>

    suspend fun search(query: String, limit: Int): List<ExtractorTrack>
    suspend fun resolve(track: ExtractorTrack): ResolvedAudioStream
}

data class ExtractorTrack(
    val id: String,
    val pluginId: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val artworkUrl: String?,
    val durationMs: Long?,
    val canonicalUrl: String?,
    val directStreamUrl: String?,
    val metadata: Map<String, String> = emptyMap()
)

data class ResolvedAudioStream(
    val pluginId: String,
    val trackId: String,
    val uri: Uri,
    val mimeType: String?,
    val codec: String?,
    val expiresAtEpochMs: Long? = null
) {
    init {
        require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
            "Плагин может возвращать только прямой HTTPS-поток"
        }
    }
}

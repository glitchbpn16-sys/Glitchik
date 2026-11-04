package com.glitchik.app.providers

/**
 * Stable identities for sources understood by Glitchik.
 *
 * UI names and branding are deliberately kept out of this domain model.
 */
enum class ProviderId {
    LOCAL,
    SPOTIFY,
    YOUTUBE,
    SOUNDCLOUD
}

/**
 * Capabilities are explicit. A provider must never imply that a feature is
 * available merely because another provider supports it.
 */
enum class ProviderCapability {
    SEARCH_CATALOG,
    READ_LIBRARY,
    MANAGE_PLAYLISTS,
    CONTROL_EXTERNAL_PLAYBACK,
    PROVIDE_AUDIO_STREAM,
    SAVE_OFFLINE
}

enum class ProviderConnectionState {
    NOT_CONFIGURED,
    SIGNED_OUT,
    CONNECTING,
    CONNECTED,
    NEEDS_REAUTHORIZATION,
    UNAVAILABLE
}

data class ProviderTrack(
    /** Provider-owned identifier; never assume IDs are globally unique. */
    val id: String,
    val provider: ProviderId,
    val title: String,
    val artist: String?,
    val album: String?,
    val artworkUrl: String?,
    val durationMs: Long?,
    /** A canonical page/share URL, not an extracted media stream URL. */
    val permalink: String?
)

sealed interface ProviderResult<out T> {
    data class Success<T>(val value: T) : ProviderResult<T>
    data class NeedsAuthentication(val provider: ProviderId) : ProviderResult<Nothing>
    data class Unsupported(val provider: ProviderId, val capability: ProviderCapability) :
        ProviderResult<Nothing>
    data class RateLimited(val retryAfterSeconds: Long? = null) : ProviderResult<Nothing>
    data class Failure(val message: String, val cause: Throwable? = null) :
        ProviderResult<Nothing>
}

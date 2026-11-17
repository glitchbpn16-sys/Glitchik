package com.glitchik.app.providers

/**
 * Stable identities for sources understood by Glitchik.
 * UI labels and third-party branding deliberately stay out of this domain model.
 */
enum class ProviderId {
    LOCAL,
    SPOTIFY,
    YOUTUBE,
    SOUNDCLOUD,
    PEERTUBE
}

/**
 * Capabilities are explicit and provider-specific. A capability must only be
 * advertised when the active account, API product, and provider terms permit it.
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
    /** Provider-owned identifier; IDs are not globally unique across services. */
    val id: String,
    val provider: ProviderId,
    val title: String,
    val artist: String?,
    val album: String?,
    val artworkUrl: String?,
    val durationMs: Long?,
    /** Canonical share URL, never an extracted media stream URL. */
    val permalink: String?
)

sealed interface ProviderResult<out T> {
    data class Success<T>(val value: T) : ProviderResult<T>
    data class NeedsAuthentication(val provider: ProviderId) : ProviderResult<Nothing>
    data class Unsupported(
        val provider: ProviderId,
        val capability: ProviderCapability
    ) : ProviderResult<Nothing>
    data class RateLimited(val retryAfterSeconds: Long? = null) : ProviderResult<Nothing>
    data class Failure(val message: String, val cause: Throwable? = null) : ProviderResult<Nothing>
}

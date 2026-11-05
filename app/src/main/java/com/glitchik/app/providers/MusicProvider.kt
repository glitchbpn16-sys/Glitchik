package com.glitchik.app.providers

/**
 * Clean-room boundary between Glitchik's UI/player and third-party services.
 * Implementations must use documented APIs and enforce each provider's actual
 * account, regional, subscription, and licensing restrictions.
 */
interface MusicProvider {
    val id: ProviderId
    val capabilities: Set<ProviderCapability>
    val connectionState: ProviderConnectionState

    suspend fun search(
        query: String,
        limit: Int = 25
    ): ProviderResult<List<ProviderTrack>>
}

/**
 * Optional control plane for an already-authorized first-party player.
 * This interface does not imply that provider audio can be sent to Media3.
 */
interface ExternalPlaybackController {
    val providerId: ProviderId

    suspend fun play(track: ProviderTrack): ProviderResult<Unit>
    suspend fun pause(): ProviderResult<Unit>
    suspend fun skipNext(): ProviderResult<Unit>
    suspend fun skipPrevious(): ProviderResult<Unit>
}

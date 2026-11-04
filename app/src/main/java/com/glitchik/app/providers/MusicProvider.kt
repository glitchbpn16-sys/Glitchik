package com.glitchik.app.providers

/**
 * Clean-room boundary between Glitchik's UI/player and third-party services.
 *
 * Implementations must use documented, permitted provider APIs. They must not
 * scrape private endpoints, extract protected streams, or claim unsupported
 * capabilities.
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
 * Optional contract for providers that can control an already-authorized
 * first-party playback client. This does not mean the provider supplies audio
 * to Glitchik's Media3 engine.
 */
interface ExternalPlaybackController {
    suspend fun play(track: ProviderTrack): ProviderResult<Unit>
    suspend fun pause(): ProviderResult<Unit>
    suspend fun skipNext(): ProviderResult<Unit>
    suspend fun skipPrevious(): ProviderResult<Unit>
}

package com.glitchik.app.providers

/**
 * Small registry used by the future Provider Hub screen and unified search.
 * Providers are injected explicitly; no provider is silently fabricated.
 */
class ProviderRegistry(providers: Collection<MusicProvider>) {
    private val providersById: Map<ProviderId, MusicProvider> =
        providers.associateBy { it.id }

    fun get(id: ProviderId): MusicProvider? = providersById[id]

    fun all(): List<MusicProvider> = providersById.values.toList()

    fun availableFor(capability: ProviderCapability): List<MusicProvider> =
        providersById.values.filter { capability in it.capabilities }
}

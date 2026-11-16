package com.glitchik.app.providers

/**
 * Small registry used by the provider hub and unified search.
 * Providers are injected explicitly; no provider is silently fabricated.
 */
class ProviderRegistry(providers: Collection<MusicProvider>) {
    private val providersById: Map<ProviderId, MusicProvider> =
        providers.associateBy { it.id }

    init {
        require(providers.size == providersById.size) {
            "Each provider ID must be registered at most once."
        }
    }

    fun get(id: ProviderId): MusicProvider? = providersById[id]

    fun all(): List<MusicProvider> = providersById.values.toList()

    fun availableFor(capability: ProviderCapability): List<MusicProvider> =
        providersById.values.filter { capability in it.capabilities }
}

package com.glitchik.app.providers

/**
 * Explicit registry for enabled provider adapters.
 * Duplicate IDs are rejected rather than silently replacing an adapter.
 */
class ProviderRegistry(providers: Collection<MusicProvider>) {
    private val providersById: Map<ProviderId, MusicProvider> =
        providers.associateBy { it.id }

    init {
        require(providersById.size == providers.size) {
            "В ProviderRegistry обнаружены повторяющиеся ProviderId"
        }
    }

    fun get(id: ProviderId): MusicProvider? = providersById[id]

    fun all(): List<MusicProvider> = providersById.values.sortedBy { it.id.name }

    fun availableFor(capability: ProviderCapability): List<MusicProvider> =
        providersById.values
            .filter { capability in it.capabilities }
            .sortedBy { it.id.name }
}

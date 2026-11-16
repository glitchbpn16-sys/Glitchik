package com.glitchik.app.providers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ProviderRegistryTest {
    private class FakeProvider(
        override val id: ProviderId,
        override val capabilities: Set<ProviderCapability>
    ) : MusicProvider {
        override val connectionState: ProviderConnectionState =
            ProviderConnectionState.CONNECTED

        override suspend fun search(
            query: String,
            limit: Int
        ): ProviderResult<List<ProviderTrack>> = ProviderResult.Success(emptyList())
    }

    @Test
    fun returnsTheProviderRegisteredForAnId() {
        val local = FakeProvider(
            ProviderId.LOCAL,
            setOf(ProviderCapability.PROVIDE_AUDIO_STREAM)
        )
        val registry = ProviderRegistry(listOf(local))

        assertEquals(local, registry.get(ProviderId.LOCAL))
    }

    @Test
    fun returnsNullForAnUnregisteredProvider() {
        val registry = ProviderRegistry(
            listOf(
                FakeProvider(
                    ProviderId.LOCAL,
                    setOf(ProviderCapability.PROVIDE_AUDIO_STREAM)
                )
            )
        )

        assertNull(registry.get(ProviderId.SPOTIFY))
    }

    @Test
    fun filtersOnlyProvidersWithTheRequestedCapability() {
        val local = FakeProvider(
            ProviderId.LOCAL,
            setOf(ProviderCapability.PROVIDE_AUDIO_STREAM)
        )
        val spotify = FakeProvider(
            ProviderId.SPOTIFY,
            setOf(ProviderCapability.SEARCH_CATALOG)
        )
        val registry = ProviderRegistry(listOf(local, spotify))

        assertEquals(
            listOf(ProviderId.SPOTIFY),
            registry.availableFor(ProviderCapability.SEARCH_CATALOG).map { it.id }
        )
        assertEquals(
            listOf(ProviderId.LOCAL),
            registry.availableFor(ProviderCapability.PROVIDE_AUDIO_STREAM).map { it.id }
        )
    }

    @Test
    fun rejectsDuplicateProviderIdsInsteadOfSilentlyReplacingOne() {
        val first = FakeProvider(ProviderId.LOCAL, emptySet())
        val second = FakeProvider(ProviderId.LOCAL, emptySet())

        assertThrows(IllegalArgumentException::class.java) {
            ProviderRegistry(listOf(first, second))
        }
    }
}

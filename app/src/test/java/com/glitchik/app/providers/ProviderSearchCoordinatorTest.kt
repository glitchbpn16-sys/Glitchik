package com.glitchik.app.providers

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderSearchCoordinatorTest {
    @Test
    fun blankQueryDoesNotCallProviders() = runBlocking {
        val provider = FakeProvider(ProviderId.SPOTIFY)
        val coordinator = coordinator(provider)

        val result = coordinator.search("   ")

        assertTrue(result.providers.isEmpty())
        assertTrue(provider.queries.isEmpty())
    }

    @Test
    fun providerFailureDoesNotHideOtherResults() = runBlocking {
        val working = FakeProvider(ProviderId.SPOTIFY)
        val failing = FakeProvider(ProviderId.PEERTUBE, fail = true)
        val result = coordinator(working, failing).search(" Boards of Canada ")

        assertEquals("Boards of Canada", result.query)
        assertEquals(2, result.providers.size)
        assertEquals(1, result.tracks.size)
        assertEquals(1, result.failedProviders.size)
        assertEquals("Boards of Canada", working.queries.single())
    }

    @Test
    fun slowProviderTimesOutIndependently() = runBlocking {
        val fast = FakeProvider(ProviderId.SPOTIFY)
        val slow = FakeProvider(ProviderId.PEERTUBE, delayMs = 1_500)
        val result = ProviderSearchCoordinator(
            ProviderRegistry(listOf(fast, slow)),
            perProviderTimeoutMs = ProviderSearchCoordinator.MIN_TIMEOUT_MS
        ).search("ambient")

        assertEquals(1, result.tracks.size)
        assertEquals(1, result.failedProviders.size)
    }

    private fun coordinator(vararg providers: MusicProvider) =
        ProviderSearchCoordinator(ProviderRegistry(providers.toList()))

    private class FakeProvider(
        override val id: ProviderId,
        private val fail: Boolean = false,
        private val delayMs: Long = 0
    ) : MusicProvider {
        override val capabilities = setOf(ProviderCapability.SEARCH_CATALOG)
        override val connectionState = ProviderConnectionState.CONNECTED
        val queries = mutableListOf<String>()

        override suspend fun search(query: String, limit: Int): ProviderResult<List<ProviderTrack>> {
            queries += query
            if (delayMs > 0) delay(delayMs)
            if (fail) error("test failure")
            return ProviderResult.Success(
                listOf(
                    ProviderTrack(
                        id = "track-1",
                        provider = id,
                        title = "Test track",
                        artist = "Test artist",
                        album = null,
                        artworkUrl = null,
                        durationMs = 120_000,
                        permalink = null
                    )
                ).take(limit)
            )
        }
    }
}

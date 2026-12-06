package com.glitchik.app.extractor

import android.net.Uri
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractorPluginRegistryTest {
    @Test
    fun slowSearchTimesOutWithoutDiscardingFastProviderResults() = runBlocking {
        val slow = FakePlugin("slow-plugin") { _, _ ->
            delay(1_500L)
            listOf(track("slow-track", "slow-plugin"))
        }
        val fast = FakePlugin("fast-plugin") { _, _ ->
            listOf(track("fast-track", "fast-plugin"))
        }

        val outcomes = ExtractorPluginRegistry(listOf(slow, fast))
            .search("ambient", timeoutMs = 1_000L)

        assertEquals(2, outcomes.size)
        assertTrue(outcomes.single { it.pluginId == "fast-plugin" }.tracks.isNotEmpty())
        assertTrue(outcomes.single { it.pluginId == "slow-plugin" }.tracks.isEmpty())
        assertTrue(outcomes.single { it.pluginId == "slow-plugin" }.errorMessage!!.contains("1"))
    }

    @Test
    fun rejectsPluginIdsThatWouldBeSilentlyNormalized() {
        assertThrows(IllegalArgumentException::class.java) {
            ExtractorPluginRegistry(listOf(FakePlugin(" Audio ")))
        }
    }

    @Test
    fun rejectsSearchRowsOwnedByAnotherPlugin() = runBlocking {
        val plugin = FakePlugin("audius") { _, _ ->
            listOf(track("foreign-track", "radio-browser"))
        }

        val outcome = ExtractorPluginRegistry(listOf(plugin))
            .search("ambient")
            .single()

        assertTrue(outcome.tracks.isEmpty())
        assertTrue(outcome.errorMessage!!.contains("Плагин", ignoreCase = true))
    }

    @Test
    fun callerCancellationIsNotConvertedIntoAProviderTimeout() {
        val plugin = FakePlugin("slow-plugin") { _, _ ->
            delay(5_000L)
            listOf(track("slow-track", "slow-plugin"))
        }

        assertThrows(TimeoutCancellationException::class.java) {
            runBlocking {
                withTimeout(100L) {
                    ExtractorPluginRegistry(listOf(plugin))
                        .search("ambient", timeoutMs = 5_000L)
                }
            }
        }
    }

    @Test
    fun resolveHasAnIndependentTimeout() = runBlocking {
        val plugin = FakePlugin(
            id = "audius",
            resolveBlock = {
                delay(1_500L)
                stream("audius", it.id)
            }
        )
        val track = track("track-1", "audius")

        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                ExtractorPluginRegistry(listOf(plugin))
                    .resolve(track, timeoutMs = 1_000L)
            }
        }

        assertTrue(error.message!!.contains("1"))
    }

    @Test
    fun rejectsResolvedStreamThatDoesNotMatchRequestedTrack() = runBlocking {
        val plugin = FakePlugin(
            id = "audius",
            resolveBlock = { stream("audius", "different-track") }
        )

        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                ExtractorPluginRegistry(listOf(plugin))
                    .resolve(track("track-1", "audius"))
            }
        }

        assertTrue(error.message!!.contains("трек", ignoreCase = true))
    }

    private class FakePlugin(
        override val id: String,
        private val searchBlock: suspend (String, Int) -> List<ExtractorTrack> = { _, _ -> emptyList() },
        private val resolveBlock: suspend (ExtractorTrack) -> ResolvedAudioStream = {
            stream(id, it.id)
        }
    ) : ExtractorPlugin {
        override val displayName: String = id
        override val capabilities = setOf(
            ExtractorCapability.CATALOG_SEARCH,
            ExtractorCapability.PUBLIC_AUDIO_STREAM
        )

        override suspend fun search(query: String, limit: Int): List<ExtractorTrack> =
            searchBlock(query, limit)

        override suspend fun resolve(track: ExtractorTrack): ResolvedAudioStream =
            resolveBlock(track)
    }

    private fun track(id: String, pluginId: String) = ExtractorTrack(
        id = id,
        pluginId = pluginId,
        title = "Track $id",
        artist = "Test artist",
        album = null,
        artworkUrl = null,
        durationMs = 180_000L,
        canonicalUrl = "https://example.com/$id",
        directStreamUrl = "https://cdn.example.com/$id.mp3"
    )

    private fun stream(pluginId: String, trackId: String) = ResolvedAudioStream(
        pluginId = pluginId,
        trackId = trackId,
        uri = Uri.parse("https://cdn.example.com/$trackId.mp3"),
        mimeType = "audio/mpeg",
        codec = "mp3"
    )
}

package com.glitchik.app.connect

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ConnectProtocolTest {
    @Test
    fun playTrackRoundTripWithSeparatorsInTitle() {
        val message = ConnectMessage.PlayTrack(
            title = "Дождь | часть 1; финал",
            artist = "Три дня дождя",
            uri = "https://example.org/stream.mp3?x=1&y=2",
            artworkUrl = null,
            positionMs = 42_000L,
            autoplay = true
        )
        val decoded = ConnectProtocol.decode(ConnectProtocol.encode(message))
        assertEquals(message, decoded)
    }

    @Test
    fun queueRoundTrip() {
        val message = ConnectMessage.SetQueue(
            items = listOf(
                ConnectQueueItem("One", "A", "content://media/1", "https://example.org/1.jpg", 1000L),
                ConnectQueueItem("Two", "B", "audius:xyz", null, null)
            ),
            autoplay = false
        )
        val decoded = ConnectProtocol.decode(ConnectProtocol.encode(message))
        assertEquals(message, decoded)
        assertTrue(decoded is ConnectMessage.SetQueue)
    }

    @Test
    fun controlAndStateRoundTrip() {
        val seek = ConnectMessage.Control("seek", 12_345L)
        assertEquals(seek, ConnectProtocol.decode(ConnectProtocol.encode(seek)))

        val state = ConnectMessage.State("T", "A", true, 1000L, 2000L, 3, 9)
        assertEquals(state, ConnectProtocol.decode(ConnectProtocol.encode(state)))

        val ping = ConnectMessage.Ping("deadbeef")
        assertEquals(ping, ConnectProtocol.decode(ConnectProtocol.encode(ping)))
    }

    @Test
    fun garbageDecodesToNull() {
        assertNull(ConnectProtocol.decode(""))
        assertNull(ConnectProtocol.decode("UNKNOWN|1|2"))
        assertNull(ConnectProtocol.decode("PLAY_TRACK|only-one-field"))
    }
}

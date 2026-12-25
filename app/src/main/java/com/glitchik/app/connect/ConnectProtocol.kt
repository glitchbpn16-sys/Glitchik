package com.glitchik.app.connect

import java.net.URLDecoder
import java.net.URLEncoder

/** One track inside a transferred queue. URI may be a local content URI or an https:// stream. */
data class ConnectQueueItem(
    val title: String,
    val artist: String,
    val uri: String,
    val artworkUrl: String? = null,
    val durationMs: Long? = null
)

/**
 * Commands/state exchanged between paired Glitchik devices.
 *
 * Wire format: one line per message, `TYPE|field|field…`, every field
 * URL-encoded (UTF-8) so separators inside titles/URIs cannot corrupt the
 * framing. Pure Kotlin — messages are encoded/decoded in unit tests before
 * the LAN transport encrypts complete lines with AES-GCM.
 */
sealed interface ConnectMessage {
    /** Ask the peer to load and (optionally) play a single track at a position. */
    data class PlayTrack(
        val title: String,
        val artist: String,
        val uri: String,
        val artworkUrl: String? = null,
        val positionMs: Long = 0L,
        val autoplay: Boolean = true
    ) : ConnectMessage

    /** Replace the peer queue with this list (paused at the first track unless [autoplay]). */
    data class SetQueue(
        val items: List<ConnectQueueItem>,
        val autoplay: Boolean = false
    ) : ConnectMessage

    /** Transport control: play | pause | next | previous | stop; seek uses [positionMs]. */
    data class Control(
        val action: String,
        val positionMs: Long = 0L
    ) : ConnectMessage

    /** Mirror of the sender's playback state, for status display / follow mode. */
    data class State(
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val index: Int,
        val queueSize: Int
    ) : ConnectMessage

    /** Liveness / auth probe exchanged right after pairing. */
    data class Ping(val nonce: String) : ConnectMessage

    data class Pong(val nonce: String) : ConnectMessage
}

object ConnectProtocol {
    private const val SEP = "|"
    private const val EMPTY = "-"

    fun encode(message: ConnectMessage): String = when (message) {
        is ConnectMessage.PlayTrack -> join(
            "PLAY_TRACK",
            message.title, message.artist, message.uri,
            message.artworkUrl ?: EMPTY,
            message.positionMs.toString(),
            if (message.autoplay) "1" else "0"
        )
        is ConnectMessage.SetQueue -> {
            val parts = mutableListOf("SET_QUEUE", message.items.size.toString(), if (message.autoplay) "1" else "0")
            for (item in message.items) {
                parts += item.title
                parts += item.artist
                parts += item.uri
                parts += item.artworkUrl ?: EMPTY
                parts += item.durationMs?.toString() ?: EMPTY
            }
            join(parts[0], *parts.drop(1).toTypedArray())
        }
        is ConnectMessage.Control -> join("CONTROL", message.action, message.positionMs.toString())
        is ConnectMessage.State -> join(
            "STATE", message.title, message.artist,
            if (message.isPlaying) "1" else "0",
            message.positionMs.toString(), message.durationMs.toString(),
            message.index.toString(), message.queueSize.toString()
        )
        is ConnectMessage.Ping -> join("PING", message.nonce)
        is ConnectMessage.Pong -> join("PONG", message.nonce)
    }

    fun decode(line: String): ConnectMessage? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null
        val rawParts = trimmed.split(SEP)
        if (rawParts.isEmpty()) return null
        val parts = rawParts.map { decodeField(it) }
        return when (parts[0]) {
            "PLAY_TRACK" -> {
                if (parts.size < 6) null else ConnectMessage.PlayTrack(
                    title = parts[1],
                    artist = parts[2],
                    uri = parts[3],
                    artworkUrl = parts[4].takeIf { it != EMPTY },
                    positionMs = parts[5].toLongOrNull() ?: 0L,
                    autoplay = parts.getOrNull(6) != "0"
                )
            }
            "SET_QUEUE" -> decodeQueue(parts)
            "CONTROL" -> {
                if (parts.size < 3) null else ConnectMessage.Control(
                    action = parts[1],
                    positionMs = parts[2].toLongOrNull() ?: 0L
                )
            }
            "STATE" -> {
                if (parts.size < 8) null else ConnectMessage.State(
                    title = parts[1],
                    artist = parts[2],
                    isPlaying = parts[3] == "1",
                    positionMs = parts[4].toLongOrNull() ?: 0L,
                    durationMs = parts[5].toLongOrNull() ?: 0L,
                    index = parts[6].toIntOrNull() ?: 0,
                    queueSize = parts[7].toIntOrNull() ?: 0
                )
            }
            "PING" -> parts.getOrNull(1)?.let(ConnectMessage::Ping)
            "PONG" -> parts.getOrNull(1)?.let(ConnectMessage::Pong)
            else -> null
        }
    }

    private fun decodeQueue(parts: List<String>): ConnectMessage.SetQueue? {
        val count = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (count < 0 || count > 10_000) return null
        val autoplay = parts.getOrNull(2) != "0"
        val items = mutableListOf<ConnectQueueItem>()
        var cursor = 3
        repeat(count) {
            val title = parts.getOrNull(cursor++) ?: ""
            val artist = parts.getOrNull(cursor++) ?: ""
            val uri = parts.getOrNull(cursor++) ?: ""
            val artwork = parts.getOrNull(cursor++)?.takeIf { it != EMPTY }
            val duration = parts.getOrNull(cursor++)?.takeIf { it != EMPTY }?.toLongOrNull()
            if (uri.isNotBlank()) {
                items += ConnectQueueItem(title, artist, uri, artwork, duration)
            }
        }
        return ConnectMessage.SetQueue(items, autoplay)
    }

    private fun join(type: String, vararg fields: String): String =
        (listOf(type) + fields.map(::encodeField)).joinToString(SEP)

    private fun encodeField(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun decodeField(value: String): String =
        runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)
}

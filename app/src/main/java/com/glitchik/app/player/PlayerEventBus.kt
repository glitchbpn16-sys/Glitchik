package com.glitchik.app.player

import java.util.concurrent.CopyOnWriteArraySet

enum class PlayerEventType {
    PLAY, PAUSE, BUFFERING, TRACK_CHANGE, SKIP, SPONSOR_SKIP, CACHE_COMPLETED
}

data class PlayerEvent(
    val type: PlayerEventType,
    val mediaId: String?,
    val positionMs: Long,
    val emittedAtMs: Long = System.currentTimeMillis()
)

/** In-process hooks for the UI, analytics and mascot reactions. */
class PlayerEventBus {
    private val listeners = CopyOnWriteArraySet<(PlayerEvent) -> Unit>()

    fun subscribe(listener: (PlayerEvent) -> Unit): AutoCloseable {
        listeners.add(listener)
        return AutoCloseable { listeners.remove(listener) }
    }

    fun publish(event: PlayerEvent) {
        listeners.forEach { listener -> runCatching { listener(event) } }
    }

    fun listenerCount(): Int = listeners.size
}

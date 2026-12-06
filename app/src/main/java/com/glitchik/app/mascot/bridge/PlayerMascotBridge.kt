package com.glitchik.app.mascot.bridge

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.glitchik.app.mascot.state.MascotEvent
import com.glitchik.app.mascot.state.MascotStateMachine
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.player.PlayerEvent
import com.glitchik.app.player.PlayerEventBus
import com.glitchik.app.player.PlayerEventType
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lifecycle bridge: player listener, process-local bus and connectivity callback.
 * Call close() when the player/UI owner is disposed; all registrations are removed.
 */
class PlayerMascotBridge(
    context: Context,
    private val player: Player?,
    private val machine: MascotStateMachine,
    private val eventBus: PlayerEventBus? = PlaybackService.eventBus,
    private val isCached: (MediaItem?) -> Boolean = { item ->
        val uri = item?.localConfiguration?.uri
        when (uri?.scheme?.lowercase()) {
            "content", "file" -> true
            "https" -> PlaybackService.isUriCached(uri)
            else -> false
        }
    }
) : Closeable {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val closed = AtomicBoolean(false)
    private val busSubscription: AutoCloseable?
    private var skipStreak = 0
    private var lastSkipAtMs = 0L
    @Volatile private var currentTrackIsFullyCached = false

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (closed.get() || mediaItem == null) return
            val metadata = mediaItem.mediaMetadata
            val id = mediaItem.mediaId.takeIf { it.isNotBlank() }
                ?: mediaItem.localConfiguration?.uri?.toString()
            val bitrate = metadata.extras?.takeIf { it.containsKey(EXTRA_BITRATE) }
                ?.getInt(EXTRA_BITRATE)
            currentTrackIsFullyCached = runCatching { isCached(mediaItem) }.getOrDefault(false)
            machine.dispatch(
                MascotEvent.TrackStarted(
                    trackId = id,
                    bitrate = bitrate,
                    isCached = currentTrackIsFullyCached,
                    genre = metadata.genre?.toString()
                )
            )
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!closed.get()) machine.dispatch(MascotEvent.PlaybackChanged(isPlaying, "media3"))
        }

        override fun onPlayerError(error: PlaybackException) {
            if (!closed.get()) machine.dispatch(
                MascotEvent.PlaybackError(error.errorCodeName.take(80))
            )
        }

        override fun onVolumeChanged(volume: Float) {
            if (!closed.get()) machine.dispatch(MascotEvent.VolumeChanged(volume))
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            dispatchNetworkState()
        }

        override fun onLost(network: Network) {
            dispatchNetworkState()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            dispatchNetworkState()
        }
    }

    init {
        player?.addListener(playerListener)
        busSubscription = eventBus?.subscribe(::onPlayerEvent)
        dispatchNetworkState()
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        }.onFailure {
            // Current state remains conservative; future explicit calls can refresh it.
        }
        player?.currentMediaItem?.let { mediaItem ->
            playerListener.onMediaItemTransition(mediaItem, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        }
        player?.let { machine.dispatch(MascotEvent.PlaybackChanged(it.isPlaying, "initial")) }
    }

    private fun onPlayerEvent(event: PlayerEvent) {
        if (closed.get()) return
        when (event.type) {
            PlayerEventType.CACHE_COMPLETED -> {
                machine.dispatch(MascotEvent.CacheCompleted)
                return
            }
            // Automatic sponsor-range seeks must never count as user skip behavior.
            PlayerEventType.SPONSOR_SKIP -> return
            PlayerEventType.SKIP -> Unit
            else -> return
        }
        if (event.type == PlayerEventType.SKIP) {
            val now = event.emittedAtMs
            val previousSkipAtMs = lastSkipAtMs
            if (previousSkipAtMs > 0L && now - previousSkipAtMs <= SKIP_WINDOW_MS) {
                skipStreak += 1
            } else {
                skipStreak = 1
            }
            lastSkipAtMs = now
            machine.dispatch(
                MascotEvent.TrackSkipped(
                    deltaMs = if (previousSkipAtMs > 0L) now - previousSkipAtMs else 0L,
                    streakCount = skipStreak
                )
            )
        }
    }

    fun onVolumeChanged(level: Float) {
        if (!closed.get()) machine.dispatch(MascotEvent.VolumeChanged(level))
    }

    fun onThemeApplied(themeName: String, accentColorArgb: Int, presetId: String?) {
        if (!closed.get()) machine.dispatch(
            MascotEvent.StyleApplied(themeName, accentColorArgb, presetId)
        )
    }

    fun onTrackLiked() {
        if (!closed.get()) machine.dispatch(MascotEvent.TrackLiked)
    }

    fun onCacheCompleted() {
        if (!closed.get()) machine.dispatch(MascotEvent.CacheCompleted)
    }

    fun onListeningPatternChanged() {
        if (!closed.get()) machine.dispatch(MascotEvent.ListeningPatternChanged)
    }

    fun onUserActivity() {
        if (!closed.get()) machine.dispatch(MascotEvent.UserActivity)
    }

    fun refreshNetworkState() {
        dispatchNetworkState()
    }

    private fun dispatchNetworkState() {
        if (closed.get()) return
        val network = runCatching { connectivityManager.activeNetwork }.getOrNull()
        val capabilities = network?.let {
            runCatching { connectivityManager.getNetworkCapabilities(it) }.getOrNull()
        }
        val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        // Network callbacks run on a ConnectivityManager thread. Never read Player state here.
        machine.dispatch(MascotEvent.NetworkChanged(online, currentTrackIsFullyCached))
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        player?.removeListener(playerListener)
        runCatching { busSubscription?.close() }
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
    }

    companion object {
        const val EXTRA_BITRATE = "bloobbyfy.audio_bitrate_bps"
        private const val SKIP_WINDOW_MS = 8_000L
    }
}

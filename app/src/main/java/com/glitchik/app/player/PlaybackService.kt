package com.glitchik.app.player

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import org.json.JSONArray
import org.json.JSONObject

/**
 * Owns the single playback engine and keeps the user's local queue durable.
 *
 * The saved queue is restored paused: reopening the app never starts audio
 * unexpectedly. SAF document permissions are persisted when files are picked.
 */
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private lateinit var historyStore: ListeningHistoryStore

    private val persistenceHandler = Handler(Looper.getMainLooper())
    private val persistenceRunnable = object : Runnable {
        override fun run() {
            persistPlaybackPosition()
            if (player?.isPlaying == true) {
                persistenceHandler.postDelayed(this, PERSIST_INTERVAL_MS)
            }
        }
    }

    private val persistenceListener = object : Player.Listener {
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            persistPlaybackState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            persistPlaybackState()
            if (player?.isPlaying == true) recordCurrentTrack()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            persistPlaybackState()
            if (isPlaying) recordCurrentTrack()
            persistenceHandler.removeCallbacks(persistenceRunnable)
            if (isPlaying) {
                persistenceHandler.postDelayed(persistenceRunnable, PERSIST_INTERVAL_MS)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            persistPlaybackState()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            persistPlaybackState()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            persistPlaybackState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        historyStore = ListeningHistoryStore(applicationContext)

        val exoPlayer = ExoPlayer.Builder(this)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
            }

        player = exoPlayer
        restorePlaybackState(exoPlayer)
        exoPlayer.addListener(persistenceListener)
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistPlaybackState()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        persistenceHandler.removeCallbacks(persistenceRunnable)
        persistPlaybackState()
        player?.removeListener(persistenceListener)
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun recordCurrentTrack() {
        val activePlayer = player ?: return
        val item = activePlayer.currentMediaItem ?: return
        val uri = item.localConfiguration?.uri ?: return
        historyStore.record(
            PlayedTrack(
                uri = uri.toString(),
                title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
                    ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл",
                artist = item.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Локальный файл",
                album = item.mediaMetadata.albumTitle?.toString(),
                artworkUri = item.mediaMetadata.artworkUri?.toString(),
                playedAt = System.currentTimeMillis()
            )
        )
    }

    private fun restorePlaybackState(target: ExoPlayer) {
        val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
        val serialized = preferences.getString(KEY_QUEUE, null) ?: return

        val restoredItems = runCatching {
            val json = JSONArray(serialized)
            buildList {
                for (index in 0 until json.length()) {
                    val entry = json.optJSONObject(index) ?: continue
                    val uriText = entry.optString(FIELD_URI).takeIf { it.isNotBlank() } ?: continue
                    val uri = runCatching { Uri.parse(uriText) }.getOrNull() ?: continue
                    val title = entry.optString(FIELD_TITLE).ifBlank { uri.lastPathSegment ?: "Аудиофайл" }
                    val artist = entry.optString(FIELD_ARTIST).ifBlank { "Локальный файл" }
                    val album = entry.optString(FIELD_ALBUM).takeIf { it.isNotBlank() }
                    val artwork = entry.optString(FIELD_ARTWORK).takeIf { it.isNotBlank() }?.let(Uri::parse)
                    add(
                        MediaItem.Builder()
                            .setMediaId(uri.toString())
                            .setUri(uri)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(title)
                                    .setArtist(artist)
                                    .setAlbumTitle(album)
                                    .setArtworkUri(artwork)
                                    .build()
                            )
                            .build()
                    )
                }
            }
        }.getOrElse { emptyList() }

        if (restoredItems.isEmpty()) {
            preferences.edit().remove(KEY_QUEUE).apply()
            return
        }

        val startIndex = preferences.getInt(KEY_CURRENT_INDEX, 0)
            .coerceIn(0, restoredItems.lastIndex)
        val startPosition = preferences.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L)
        val repeatMode = preferences.getInt(KEY_REPEAT_MODE, Player.REPEAT_MODE_OFF)
            .takeIf {
                it == Player.REPEAT_MODE_OFF ||
                    it == Player.REPEAT_MODE_ONE ||
                    it == Player.REPEAT_MODE_ALL
            } ?: Player.REPEAT_MODE_OFF

        target.shuffleModeEnabled = preferences.getBoolean(KEY_SHUFFLE, false)
        target.repeatMode = repeatMode
        target.setMediaItems(restoredItems, startIndex, startPosition)
        target.prepare()
    }

    /**
     * During playback only the moving position is checkpointed. The serialized queue
     * is written on structural/player events, not rebuilt every few seconds.
     */
    private fun persistPlaybackPosition() {
        val activePlayer = player ?: return
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .putInt(KEY_CURRENT_INDEX, activePlayer.currentMediaItemIndex.coerceAtLeast(0))
            .putLong(KEY_POSITION_MS, activePlayer.currentPosition.coerceAtLeast(0L))
            .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
            .putInt(KEY_REPEAT_MODE, activePlayer.repeatMode)
            .apply()
    }

    private fun persistPlaybackState() {
        val activePlayer = player ?: return
        val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
        val queue = JSONArray()

        for (index in 0 until activePlayer.mediaItemCount) {
            val item = activePlayer.getMediaItemAt(index)
            val uri = item.localConfiguration?.uri ?: continue
            queue.put(
                JSONObject()
                    .put(FIELD_URI, uri.toString())
                    .put(FIELD_TITLE, item.mediaMetadata.title?.toString().orEmpty())
                    .put(FIELD_ARTIST, item.mediaMetadata.artist?.toString().orEmpty())
                    .put(FIELD_ALBUM, item.mediaMetadata.albumTitle?.toString().orEmpty())
                    .put(FIELD_ARTWORK, item.mediaMetadata.artworkUri?.toString().orEmpty())
            )
        }

        val editor = preferences.edit()
            .putString(KEY_QUEUE, queue.toString())
            .putInt(KEY_CURRENT_INDEX, activePlayer.currentMediaItemIndex.coerceAtLeast(0))
            .putLong(KEY_POSITION_MS, activePlayer.currentPosition.coerceAtLeast(0L))
            .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
            .putInt(KEY_REPEAT_MODE, activePlayer.repeatMode)

        if (queue.length() == 0) {
            editor.putInt(KEY_CURRENT_INDEX, 0).putLong(KEY_POSITION_MS, 0L)
        }
        editor.apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_playback_state"
        const val KEY_QUEUE = "queue_json"
        const val KEY_CURRENT_INDEX = "current_index"
        const val KEY_POSITION_MS = "position_ms"
        const val KEY_SHUFFLE = "shuffle_enabled"
        const val KEY_REPEAT_MODE = "repeat_mode"

        const val FIELD_URI = "uri"
        const val FIELD_TITLE = "title"
        const val FIELD_ARTIST = "artist"
        const val FIELD_ALBUM = "album"
        const val FIELD_ARTWORK = "artwork"
        const val PERSIST_INTERVAL_MS = 15_000L
    }
}

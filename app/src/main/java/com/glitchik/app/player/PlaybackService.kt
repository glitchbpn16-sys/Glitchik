package com.glitchik.app.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.json.JSONArray
import org.json.JSONObject

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val checkpointHandler = Handler(Looper.getMainLooper())
    private var sleepTimerRunnable: Runnable? = null

    private val checkpointRunnable = object : Runnable {
        override fun run() {
            val activePlayer = player ?: return
            persistPlaybackState(activePlayer)
            if (activePlayer.isPlaying) checkpointHandler.postDelayed(this, CHECKPOINT_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val exoPlayer = ExoPlayer.Builder(this)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
                addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) {
                        persistPlaybackState(player)
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        checkpointHandler.removeCallbacks(checkpointRunnable)
                        if (isPlaying) {
                            checkpointHandler.postDelayed(checkpointRunnable, CHECKPOINT_INTERVAL_MS)
                        } else {
                            player?.let(::persistPlaybackState)
                        }
                    }
                })
            }

        player = exoPlayer
        restoreSleepTimer()
        val callback = object : MediaSession.Callback {
            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                isForPlayback: Boolean
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                val saved = readSavedPlaybackState(this@PlaybackService)
                val items = saved.mediaItems
                if (items.isEmpty()) {
                    return Futures.immediateFuture(
                        MediaSession.MediaItemsWithStartPosition(emptyList(), C.INDEX_UNSET, C.TIME_UNSET)
                    )
                }
                exoPlayer.shuffleModeEnabled = saved.shuffleEnabled
                exoPlayer.repeatMode = saved.repeatMode
                exoPlayer.setPlaybackSpeed(saved.playbackSpeed)
                val result = if (isForPlayback) {
                    MediaSession.MediaItemsWithStartPosition(
                        items,
                        saved.startIndex.coerceIn(items.indices),
                        saved.startPositionMs.coerceAtLeast(0L)
                    )
                } else {
                    val current = items[saved.startIndex.coerceIn(items.indices)]
                    MediaSession.MediaItemsWithStartPosition(listOf(current), 0, C.TIME_UNSET)
                }
                return Futures.immediateFuture(result)
            }
        }

        mediaSession = MediaSession.Builder(this, exoPlayer).setCallback(callback).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SET_SLEEP_TIMER) {
            setSleepTimer(intent.getIntExtra(EXTRA_SLEEP_TIMER_MINUTES, 0))
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun setSleepTimer(minutes: Int) {
        sleepTimerRunnable?.let(checkpointHandler::removeCallbacks)
        sleepTimerRunnable = null

        val preferences = getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        if (minutes <= 0) {
            preferences.edit().remove(KEY_SLEEP_TIMER_DEADLINE).apply()
            return
        }

        val safeMinutes = minutes.coerceIn(1, 240)
        val deadline = System.currentTimeMillis() + safeMinutes * 60_000L
        preferences.edit().putLong(KEY_SLEEP_TIMER_DEADLINE, deadline).apply()
        scheduleSleepTimer(deadline)
    }

    private fun restoreSleepTimer() {
        val deadline = getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_SLEEP_TIMER_DEADLINE, 0L)
        if (deadline > 0L) scheduleSleepTimer(deadline)
    }

    private fun scheduleSleepTimer(deadlineMillis: Long) {
        lateinit var runnable: Runnable
        runnable = Runnable {
            val remaining = deadlineMillis - System.currentTimeMillis()
            if (remaining > 0L) {
                checkpointHandler.postDelayed(runnable, remaining)
            } else {
                player?.pause()
                getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                    .edit().remove(KEY_SLEEP_TIMER_DEADLINE).apply()
                sleepTimerRunnable = null
            }
        }
        sleepTimerRunnable = runnable
        checkpointHandler.postDelayed(
            runnable,
            (deadlineMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        )
    }

    private fun persistPlaybackState(activePlayer: Player) {
        val queue = JSONArray()
        var allItemsAreLocal = true
        for (index in 0 until activePlayer.mediaItemCount) {
            val item = activePlayer.getMediaItemAt(index)
            val uri = item.localConfiguration?.uri
            val scheme = uri?.scheme?.lowercase()
            if (uri == null || (scheme != "content" && scheme != "file")) {
                allItemsAreLocal = false
                break
            }
            val metadata = item.mediaMetadata
            queue.put(
                JSONObject()
                    .put("uri", uri.toString())
                    .put("title", metadata.title?.toString().orEmpty().ifBlank { "Аудиофайл" })
                    .put("artist", metadata.artist?.toString().orEmpty().ifBlank { "Локальный файл" })
            )
        }

        val safeQueue = if (allItemsAreLocal) queue.toString() else "[]"
        getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE_JSON, safeQueue)
            .putInt(KEY_CURRENT_INDEX, activePlayer.currentMediaItemIndex.coerceAtLeast(0))
            .putLong(KEY_POSITION_MS, activePlayer.currentPosition.coerceAtLeast(0L))
            .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
            .putInt(KEY_REPEAT, activePlayer.repeatMode)
            .putFloat(KEY_PLAYBACK_SPEED, activePlayer.playbackParameters.speed)
            .apply()
    }

    override fun onDestroy() {
        checkpointHandler.removeCallbacks(checkpointRunnable)
        sleepTimerRunnable?.let(checkpointHandler::removeCallbacks)
        sleepTimerRunnable = null
        player?.let(::persistPlaybackState)
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    data class SavedPlaybackState(
        val mediaItems: List<MediaItem>,
        val startIndex: Int,
        val startPositionMs: Long,
        val shuffleEnabled: Boolean,
        val repeatMode: Int,
        val playbackSpeed: Float
    )

    companion object {
        const val PREFERENCES_NAME = "glitchik_playback_state"
        const val KEY_QUEUE_JSON = "queue_json"
        const val KEY_CURRENT_INDEX = "current_index"
        const val KEY_POSITION_MS = "position_ms"
        const val KEY_SHUFFLE = "shuffle_enabled"
        const val KEY_REPEAT = "repeat_mode"
        const val KEY_PLAYBACK_SPEED = "playback_speed"
        const val ACTION_SET_SLEEP_TIMER = "com.glitchik.app.action.SET_SLEEP_TIMER"
        const val EXTRA_SLEEP_TIMER_MINUTES = "sleep_timer_minutes"
        const val KEY_SLEEP_TIMER_DEADLINE = "sleep_timer_deadline"
        private const val CHECKPOINT_INTERVAL_MS = 5_000L
        private const val MAX_RESTORED_ITEMS = 2_000

        fun readSavedPlaybackState(context: Context): SavedPlaybackState {
            val prefs = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_QUEUE_JSON, null).orEmpty()
            val restoredItems = runCatching {
                val json = JSONArray(raw)
                buildList {
                    val end = minOf(json.length(), MAX_RESTORED_ITEMS)
                    for (index in 0 until end) {
                        val entry = json.optJSONObject(index) ?: continue
                        val uri = runCatching { Uri.parse(entry.optString("uri")) }.getOrNull() ?: continue
                        val scheme = uri.scheme?.lowercase()
                        if (scheme != "content" && scheme != "file") continue
                        val title = entry.optString("title").ifBlank { "Аудиофайл" }
                        val artist = entry.optString("artist").ifBlank { "Локальный файл" }
                        add(
                            MediaItem.Builder()
                                .setMediaId(uri.toString())
                                .setUri(uri)
                                .setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(title).setArtist(artist).build()
                                )
                                .build()
                        )
                    }
                }
            }.getOrDefault(emptyList())
            val requestedIndex = prefs.getInt(KEY_CURRENT_INDEX, 0)
            val safeIndex = if (restoredItems.isEmpty()) 0 else requestedIndex.coerceIn(restoredItems.indices)
            val repeat = prefs.getInt(KEY_REPEAT, Player.REPEAT_MODE_OFF)
                .takeIf { it in Player.REPEAT_MODE_OFF..Player.REPEAT_MODE_ALL }
                ?: Player.REPEAT_MODE_OFF
            return SavedPlaybackState(
                mediaItems = restoredItems,
                startIndex = safeIndex,
                startPositionMs = prefs.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L),
                shuffleEnabled = prefs.getBoolean(KEY_SHUFFLE, false),
                repeatMode = repeat,
                playbackSpeed = prefs.getFloat(KEY_PLAYBACK_SPEED, 1f)
                    .takeIf { it in 0.5f..2f && it.isFinite() } ?: 1f
            )
        }
    }
}
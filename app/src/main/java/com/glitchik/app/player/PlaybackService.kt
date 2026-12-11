package com.glitchik.app.player

import android.content.Intent
import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.equalizer.EqualizerSettingsStore
import androidx.media3.common.util.UnstableApi
import org.json.JSONArray
import org.json.JSONObject

/**
 * Owns the single playback engine and keeps the user's local queue durable.
 *
 * The saved queue is restored paused: reopening the app never starts audio
 * unexpectedly. SAF document permissions are persisted when files are picked.
 */
@UnstableApi
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var cacheManager: CacheManager? = null
    private var mediaSession: MediaSession? = null
    private lateinit var historyStore: ListeningHistoryStore
    private lateinit var equalizerSettings: EqualizerSettingsStore
    private var equalizer: Equalizer? = null
    private var equalizerAudioSessionId: Int = 0

    private val equalizerPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == EqualizerSettingsStore.KEY_ENABLED || key == EqualizerSettingsStore.KEY_BAND_LEVELS) {
            applyEqualizerSettings()
        }
    }

    private val persistenceHandler = Handler(Looper.getMainLooper())
    private val sleepTimerRunnable = Runnable {
        player?.pause()
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .remove(KEY_SLEEP_TIMER_DEADLINE_MS)
            .apply()
    }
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

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            connectEqualizerToSession(audioSessionId)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            sharedPlaybackActive = isPlaying
            persistPlaybackState()
            if (isPlaying) {
                recordCurrentTrack()
                player?.let { connectEqualizerToSession(it.audioSessionId) }
            }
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
        equalizerSettings = EqualizerSettingsStore(applicationContext)
        equalizerSettings.preferences.registerOnSharedPreferenceChangeListener(equalizerPreferenceListener)

        val audioOffloadPreferences = TrackSelectionParameters.AudioOffloadPreferences.Builder()
            .setAudioOffloadMode(
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
            )
            .build()

        val audioCache = CacheManager(applicationContext)
        cacheManager = audioCache
        sharedCacheManager = audioCache

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(audioCache.playbackDataSourceFactory))
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setAudioOffloadPreferences(audioOffloadPreferences)
                    .build()
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true
                )
            }

        player = exoPlayer
        sharedPlaybackActive = exoPlayer.isPlaying
        restorePlaybackState(exoPlayer)
        exoPlayer.addListener(persistenceListener)
        connectEqualizerToSession(exoPlayer.audioSessionId)
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
        restoreSleepTimer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SLEEP_TIMER -> {
                val minutes = intent.getIntExtra(EXTRA_SLEEP_TIMER_MINUTES, 0)
                runCatching { startSleepTimer(minutes) }
            }
            ACTION_CANCEL_SLEEP_TIMER -> cancelSleepTimer()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistPlaybackState()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        persistenceHandler.removeCallbacks(persistenceRunnable)
        persistenceHandler.removeCallbacks(sleepTimerRunnable)
        persistPlaybackState()
        releaseEqualizer()
        equalizerSettings.publishStatus("Включи музыку, чтобы подключить системный эквалайзер", available = false)
        equalizerSettings.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        player?.removeListener(persistenceListener)
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        sharedPlaybackActive = false
        cacheManager?.close()
        if (sharedCacheManager === cacheManager) sharedCacheManager = null
        cacheManager = null
        super.onDestroy()
    }

    private fun startSleepTimer(minutes: Int) {
        val delayMillis = SleepTimerPolicy.durationMillis(minutes)
        val deadline = System.currentTimeMillis() + delayMillis
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .putLong(KEY_SLEEP_TIMER_DEADLINE_MS, deadline)
            .apply()
        scheduleSleepTimer(deadline)
    }

    private fun restoreSleepTimer() {
        val deadline = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getLong(KEY_SLEEP_TIMER_DEADLINE_MS, 0L)
        if (deadline > 0L) scheduleSleepTimer(deadline)
    }

    private fun scheduleSleepTimer(deadline: Long) {
        persistenceHandler.removeCallbacks(sleepTimerRunnable)
        val remaining = SleepTimerPolicy.remainingMillis(deadline, System.currentTimeMillis())
        if (remaining == 0L) {
            sleepTimerRunnable.run()
        } else {
            persistenceHandler.postDelayed(sleepTimerRunnable, remaining)
        }
    }

    private fun cancelSleepTimer() {
        persistenceHandler.removeCallbacks(sleepTimerRunnable)
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .remove(KEY_SLEEP_TIMER_DEADLINE_MS)
            .apply()
    }

    private fun connectEqualizerToSession(sessionId: Int) {
        if (sessionId <= 0) {
            equalizerAudioSessionId = 0
            releaseEqualizer()
            equalizerSettings.publishStatus(
                "Включи музыку, чтобы подключить системный эквалайзер",
                available = false
            )
            return
        }

        if (sessionId == equalizerAudioSessionId && equalizer != null) {
            applyEqualizerSettings()
            return
        }

        releaseEqualizer()
        equalizerAudioSessionId = sessionId
        try {
            val effect = Equalizer(0, sessionId)
            if (!effect.hasControl()) {
                effect.release()
                equalizerSettings.publishStatus(
                    "Системный эквалайзер занят другим аудиоэффектом",
                    available = false
                )
                return
            }

            val bandCount = effect.numberOfBands.toInt().coerceIn(0, MAX_EQUALIZER_BANDS)
            val levelRange = effect.bandLevelRange
            if (bandCount <= 0 || levelRange.size < 2 || levelRange[0] >= levelRange[1]) {
                effect.release()
                equalizerSettings.publishStatus(
                    "Системный эквалайзер не предоставил доступные полосы",
                    available = false
                )
                return
            }

            equalizer = effect
            val centerFrequenciesHz = (0 until bandCount).map { index ->
                effect.getCenterFreq(index.toShort()) / 1_000
            }
            equalizerSettings.publishCapabilities(
                centerFrequenciesHz = centerFrequenciesHz,
                minLevelMb = levelRange[0].toInt(),
                maxLevelMb = levelRange[1].toInt()
            )
            val defaults = (0 until bandCount).map { index ->
                effect.getBandLevel(index.toShort()).toInt()
            }
            equalizerSettings.ensureBandLevels(defaults)
            applyEqualizerSettings()
        } catch (_: Exception) {
            releaseEqualizer()
            equalizerSettings.publishStatus(
                "Системный эквалайзер недоступен на этом аудиовыходе",
                available = false
            )
        }
    }

    private fun applyEqualizerSettings() {
        val effect = equalizer
        if (effect == null) {
            equalizerSettings.publishStatus(
                if (equalizerAudioSessionId > 0) {
                    "Подключение эквалайзера к аудиосессии…"
                } else {
                    "Включи музыку, чтобы подключить системный эквалайзер"
                },
                available = false
            )
            return
        }

        try {
            val count = effect.numberOfBands.toInt().coerceIn(0, MAX_EQUALIZER_BANDS)
            val range = effect.bandLevelRange
            val defaults = (0 until count).map { index ->
                effect.getBandLevel(index.toShort()).toInt()
            }
            val levels = equalizerSettings.readBandLevels(defaults)
            for (index in 0 until count) {
                val level = levels[index].coerceIn(range[0].toInt(), range[1].toInt())
                if (effect.getBandLevel(index.toShort()).toInt() != level) {
                    effect.setBandLevel(index.toShort(), level.toShort())
                }
            }
            val enabled = equalizerSettings.isEnabled()
            if (effect.enabled != enabled) effect.enabled = enabled
            equalizerSettings.publishStatus(
                if (enabled) "Системный эквалайзер включён" else "Системный эквалайзер готов · выключен",
                available = true
            )
        } catch (_: Exception) {
            releaseEqualizer()
            equalizerSettings.publishStatus(
                "Не удалось применить настройки системного эквалайзера",
                available = false
            )
        }
    }

    private fun releaseEqualizer() {
        runCatching { equalizer?.enabled = false }
        runCatching { equalizer?.release() }
        equalizer = null
    }

    private fun recordCurrentTrack() {
        val activePlayer = player ?: return
        val item = activePlayer.currentMediaItem ?: return
        if (item.mediaId.startsWith("extractor:")) return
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
                    // Discard temporary remote stream URLs left by older versions.
                    if (uri.scheme != "content" && uri.scheme != "file") continue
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
        val currentIsPersistable = activePlayer.currentMediaItem?.let(::isPersistableQueueItem) == true
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .putInt(KEY_CURRENT_INDEX, persistedIndexFor(activePlayer))
            .putLong(KEY_POSITION_MS, if (currentIsPersistable) activePlayer.currentPosition.coerceAtLeast(0L) else 0L)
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
            // Provider streams expire; only durable local URIs belong in saved state.
            if (!isPersistableQueueItem(item)) continue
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

        val currentIsPersistable = activePlayer.currentMediaItem?.let(::isPersistableQueueItem) == true
        val editor = preferences.edit()
            .putString(KEY_QUEUE, queue.toString())
            .putInt(KEY_CURRENT_INDEX, persistedIndexFor(activePlayer))
            .putLong(KEY_POSITION_MS, if (currentIsPersistable) activePlayer.currentPosition.coerceAtLeast(0L) else 0L)
            .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
            .putInt(KEY_REPEAT_MODE, activePlayer.repeatMode)

        if (queue.length() == 0) {
            editor.putInt(KEY_CURRENT_INDEX, 0).putLong(KEY_POSITION_MS, 0L)
        }
        editor.apply()
    }

    private fun isPersistableQueueItem(item: MediaItem): Boolean {
        if (item.mediaId.startsWith("extractor:") || item.mediaId.startsWith("soundcloud:")) return false
        val uri = item.localConfiguration?.uri ?: return false
        return uri.scheme == "content" || uri.scheme == "file"
    }

    /** Map the live mixed queue index to the filtered local-only queue. */
    private fun persistedIndexFor(activePlayer: ExoPlayer): Int {
        val currentIndex = activePlayer.currentMediaItemIndex.coerceAtLeast(0)
        var retainedBefore = 0
        var firstRetainedAfter: Int? = null

        for (index in 0 until activePlayer.mediaItemCount) {
            if (!isPersistableQueueItem(activePlayer.getMediaItemAt(index))) continue
            if (index < currentIndex) retainedBefore++
            else if (index > currentIndex && firstRetainedAfter == null) {
                firstRetainedAfter = retainedBefore
            }
        }

        return if (activePlayer.currentMediaItem?.let(::isPersistableQueueItem) == true) {
            retainedBefore
        } else {
            firstRetainedAfter ?: (retainedBefore - 1).coerceAtLeast(0)
        }
    }

    companion object {
        const val PREFERENCES_NAME = "glitchik_playback_state"
        const val KEY_QUEUE = "queue_json"
        const val KEY_CURRENT_INDEX = "current_index"
        const val KEY_POSITION_MS = "position_ms"
        const val KEY_SHUFFLE = "shuffle_enabled"
        const val KEY_REPEAT_MODE = "repeat_mode"
        const val KEY_SLEEP_TIMER_DEADLINE_MS = "sleep_timer_deadline_ms"
        const val ACTION_START_SLEEP_TIMER = "com.glitchik.action.START_SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.glitchik.action.CANCEL_SLEEP_TIMER"
        const val EXTRA_SLEEP_TIMER_MINUTES = "sleep_timer_minutes"

        const val FIELD_URI = "uri"
        const val FIELD_TITLE = "title"
        const val FIELD_ARTIST = "artist"
        const val FIELD_ALBUM = "album"
        const val FIELD_ARTWORK = "artwork"
        const val PERSIST_INTERVAL_MS = 15_000L
        const val MAX_EQUALIZER_BANDS = 32

        @Volatile
        private var sharedCacheManager: CacheManager? = null

        @Volatile
        private var sharedPlaybackActive: Boolean = false

        fun isPlaybackActive(): Boolean = sharedPlaybackActive

        /**
         * Clears only the bounded streaming cache. Call from a worker thread.
         * The action is rejected while playback is active to avoid disrupting reads.
         */
        fun clearCache(): Long? {
            check(!sharedPlaybackActive) { "Поставь воспроизведение на паузу перед очисткой кэша." }
            return sharedCacheManager?.clearCache()
        }

        /** True only when the complete HTTPS resource is present in the bounded disk cache. */
        fun isUriCached(uri: Uri): Boolean =
            sharedCacheManager?.isFullyCached(uri) == true

        fun cacheSnapshot(): CacheManager.CacheSnapshot? =
            sharedCacheManager?.snapshot()
    }

}

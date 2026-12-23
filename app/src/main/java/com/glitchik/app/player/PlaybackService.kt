package com.glitchik.app.player

import android.content.Intent
import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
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
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private lateinit var historyStore: ListeningHistoryStore
    private lateinit var equalizerSettings: EqualizerSettingsStore
    private var equalizer: Equalizer? = null
    private var equalizerAudioSessionId: Int = 0
    private var lastPersistedQueueSignature: String? = null

    private val equalizerPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == EqualizerSettingsStore.KEY_ENABLED || key == EqualizerSettingsStore.KEY_BAND_LEVELS) {
            applyEqualizerSettings()
        }
    }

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

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            connectEqualizerToSession(audioSessionId)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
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
        connectEqualizerToSession(exoPlayer.audioSessionId)
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistPlaybackState(syncToDisk = true)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        persistenceHandler.removeCallbacks(persistenceRunnable)
        persistPlaybackState(syncToDisk = true)
        releaseEqualizer()
        equalizerSettings.publishStatus("Включи музыку, чтобы подключить системный эквалайзер", available = false)
        equalizerSettings.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        player?.removeListener(persistenceListener)
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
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
        // SoundCloud stream URLs are short-lived; never store them in history.
        if (item.mediaId.startsWith("soundcloud:")) return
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
                    val artwork = entry.optString(FIELD_ARTWORK).takeIf { it.isNotBlank() }
                        ?.let { text -> runCatching { Uri.parse(text) }.getOrNull() }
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
        }.getOrElse { error ->
            Log.w(TAG, "Stored playback queue is unreadable; starting with an empty queue", error)
            emptyList()
        }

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
        val persistedFlags = persistedFlagsOf(activePlayer)
        val current = activePlayer.currentMediaItemIndex.coerceAtLeast(0)
        val currentPersisted = persistedFlags.getOrElse(current) { false }
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .putInt(
                KEY_CURRENT_INDEX,
                PlaybackQueueMath.persistedCurrentIndex(current, persistedFlags)
            )
            .putLong(
                KEY_POSITION_MS,
                PlaybackQueueMath.persistedPositionMs(activePlayer.currentPosition, currentPersisted)
            )
            .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
            .putInt(KEY_REPEAT_MODE, activePlayer.repeatMode)
            .apply()
    }

    /** Flags telling which queue items end up in the persisted (restorable) queue. */
    private fun persistedFlagsOf(activePlayer: ExoPlayer): List<Boolean> =
        (0 until activePlayer.mediaItemCount).map { index ->
            val item = activePlayer.getMediaItemAt(index)
            !item.mediaId.startsWith("soundcloud:") && item.localConfiguration?.uri != null
        }

    private fun persistPlaybackState(syncToDisk: Boolean = false) {
        val activePlayer = player ?: return
        val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)

        // Cheap signature first: timeline/isPlaying callbacks fire often, and
        // rebuilding the whole queue JSON on every event is wasted main-thread work.
        val signature = buildString {
            append(activePlayer.shuffleModeEnabled)
            append('|')
            append(activePlayer.repeatMode)
            append('|')
            for (index in 0 until activePlayer.mediaItemCount) {
                append(activePlayer.getMediaItemAt(index).mediaId)
                append('\n')
            }
        }
        if (signature == lastPersistedQueueSignature && !syncToDisk) {
            // Queue structure did not change; only the lightweight fields may have.
            val persistedFlags = persistedFlagsOf(activePlayer)
            val current = activePlayer.currentMediaItemIndex.coerceAtLeast(0)
            val currentPersisted = persistedFlags.getOrElse(current) { false }
            preferences.edit()
                .putInt(KEY_CURRENT_INDEX, PlaybackQueueMath.persistedCurrentIndex(current, persistedFlags))
                .putLong(
                    KEY_POSITION_MS,
                    PlaybackQueueMath.persistedPositionMs(activePlayer.currentPosition, currentPersisted)
                )
                .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
                .putInt(KEY_REPEAT_MODE, activePlayer.repeatMode)
                .apply()
            return
        }
        lastPersistedQueueSignature = signature

        val queue = JSONArray()
        val persistedFlags = mutableListOf<Boolean>()

        for (index in 0 until activePlayer.mediaItemCount) {
            val item = activePlayer.getMediaItemAt(index)
            // SoundCloud stream URLs are short-lived. Never persist them as a
            // local/offline queue; the catalog item can be searched again later.
            val uri = item.localConfiguration?.uri
            val persisted = !item.mediaId.startsWith("soundcloud:") && uri != null
            persistedFlags += persisted
            if (!persisted) continue
            queue.put(
                JSONObject()
                    .put(FIELD_URI, uri.toString())
                    .put(FIELD_TITLE, item.mediaMetadata.title?.toString().orEmpty())
                    .put(FIELD_ARTIST, item.mediaMetadata.artist?.toString().orEmpty())
                    .put(FIELD_ALBUM, item.mediaMetadata.albumTitle?.toString().orEmpty())
                    .put(FIELD_ARTWORK, item.mediaMetadata.artworkUri?.toString().orEmpty())
            )
        }

        val current = activePlayer.currentMediaItemIndex.coerceAtLeast(0)
        val currentPersisted = persistedFlags.getOrElse(current) { false }
        val editor = preferences.edit()
            .putString(KEY_QUEUE, queue.toString())
            .putInt(
                KEY_CURRENT_INDEX,
                PlaybackQueueMath.persistedCurrentIndex(current, persistedFlags)
            )
            .putLong(
                KEY_POSITION_MS,
                PlaybackQueueMath.persistedPositionMs(activePlayer.currentPosition, currentPersisted)
            )
            .putBoolean(KEY_SHUFFLE, activePlayer.shuffleModeEnabled)
            .putInt(KEY_REPEAT_MODE, activePlayer.repeatMode)

        if (queue.length() == 0) {
            editor.putInt(KEY_CURRENT_INDEX, 0).putLong(KEY_POSITION_MS, 0L)
        }
        // apply() is async and can lose the queue when the process is killed right
        // after onDestroy/onTaskRemoved; commit() there guarantees the write.
        if (syncToDisk) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    private companion object {
        const val TAG = "GlitchikPlayback"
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
        const val MAX_EQUALIZER_BANDS = 32
    }
}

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
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.glitchik.app.extractor.ExtractorPluginRegistry
import com.glitchik.app.extractor.OpenCatalogExtractorPlugins
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.equalizer.EqualizerSettingsStore
import com.glitchik.app.storage.GlitchikDatabase
import com.glitchik.app.storage.PlaybackQueueEntity
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private var cacheManager: CacheManager? = null
    internal val playerEventBus = PlayerEventBus()
    private lateinit var extractorPlugins: ExtractorPluginRegistry
    private val sponsorBlockSkipController = SponsorBlockSkipController()
    private var mediaSession: MediaSession? = null
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistenceMutex = Mutex()
    private val database by lazy { GlitchikDatabase.get(applicationContext) }
    @Volatile
    private var lastQueueSnapshotJson: String = "[]"
    private var queueRestoreFinished = false
    private var applyingRestoredQueue = false
    private var userChangedQueueDuringRestore = false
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
    private val sponsorSkipHandler = Handler(Looper.getMainLooper())
    private val sponsorSkipRunnable = object : Runnable {
        override fun run() {
            val activePlayer = player ?: return
            val seekTarget = sponsorBlockSkipController.targetAt(activePlayer.currentPosition)
            if (seekTarget != null) {
                activePlayer.seekTo(seekTarget)
                publishPlayerEvent(PlayerEventType.SPONSOR_SKIP)
            }
            if (activePlayer.isPlaying && sponsorBlockSkipController.hasSegments) {
                sponsorSkipHandler.postDelayed(this, SPONSOR_POLL_INTERVAL_MS)
            }
        }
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
            persistOrTrackQueueChange()
            scheduleNextCachePreload()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_BUFFERING) {
                publishPlayerEvent(PlayerEventType.BUFFERING)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            persistPlaybackState()
            if (player?.isPlaying == true) recordCurrentTrack()
            sponsorBlockSkipController.setFromJson(
                mediaItem?.mediaMetadata?.extras?.getString(SponsorBlockSkipController.EXTRA_SEGMENTS_JSON)
            )
            refreshSponsorSkipTicker()
            scheduleNextCachePreload()
            publishPlayerEvent(PlayerEventType.TRACK_CHANGE)
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                publishPlayerEvent(PlayerEventType.SKIP)
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            connectEqualizerToSession(audioSessionId)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            publishPlayerEvent(if (playWhenReady) PlayerEventType.PLAY else PlayerEventType.PAUSE)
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
            refreshSponsorSkipTicker()
            if (isPlaying) scheduleNextCachePreload() else cacheManager?.cancelPreload()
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

        val activeCacheManager = CacheManager(
            applicationContext,
            onPreloadCompleted = {
                // The callback runs on CacheManager's worker thread; never read ExoPlayer here.
                playerEventBus.publish(
                    PlayerEvent(
                        type = PlayerEventType.CACHE_COMPLETED,
                        mediaId = null,
                        positionMs = 0L
                    )
                )
            }
        )
        cacheManager = activeCacheManager
        cacheManagerForMascot = activeCacheManager
        extractorPlugins = OpenCatalogExtractorPlugins.createRegistry()
        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(activeCacheManager.cacheDataSourceFactory))
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setPreloadConfiguration(activeCacheManager.preloadConfiguration)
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
        eventBus = playerEventBus
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistPlaybackState()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        persistenceHandler.removeCallbacks(persistenceRunnable)
        sponsorSkipHandler.removeCallbacks(sponsorSkipRunnable)
        sponsorBlockSkipController.clear()
        cacheManager?.cancelPreload()
        if (queueRestoreFinished || userChangedQueueDuringRestore) {
            persistPlaybackState()
        }
        releaseEqualizer()
        equalizerSettings.publishStatus("Включи музыку, чтобы подключить системный эквалайзер", available = false)
        equalizerSettings.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        player?.removeListener(persistenceListener)
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        cacheManager?.close()
        if (cacheManagerForMascot === cacheManager) cacheManagerForMascot = null
        cacheManager = null
        eventBus = null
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

    /**
     * Do not let a slow Room restore overwrite a queue the user has already
     * changed from the connected Activity. The first timeline change is enough
     * to mark the in-memory player state as authoritative.
     */
    private fun persistOrTrackQueueChange() {
        if (applyingRestoredQueue) return
        if (!queueRestoreFinished) {
            userChangedQueueDuringRestore = true
        } else {
            persistPlaybackState()
        }
    }

    private fun recordCurrentTrack() {
        val activePlayer = player ?: return
        val item = activePlayer.currentMediaItem ?: return
        val uri = item.localConfiguration?.uri ?: return
        val playedTrack = PlayedTrack(
            uri = uri.toString(),
            title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл",
            artist = item.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
                ?: "Локальный файл",
            album = item.mediaMetadata.albumTitle?.toString(),
            artworkUri = item.mediaMetadata.artworkUri?.toString(),
            playedAt = System.currentTimeMillis()
        )
        persistenceScope.launch {
            runCatching { historyStore.record(playedTrack) }
        }
    }

    private fun restorePlaybackState(target: ExoPlayer) {
        persistenceScope.launch {
            runCatching {
                database.importLegacyData(applicationContext)
                val saved = database.playbackQueue().get()
                if (saved == null) {
                    withContext(Dispatchers.Main.immediate) {
                        queueRestoreFinished = true
                        if (userChangedQueueDuringRestore) persistPlaybackState()
                    }
                    return@launch
                }
                val restoredItems = runCatching {
                    val json = JSONArray(saved.itemsJson)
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

                lastQueueSnapshotJson = saved.itemsJson
                if (restoredItems.isEmpty()) {
                    withContext(Dispatchers.Main.immediate) {
                        queueRestoreFinished = true
                        if (userChangedQueueDuringRestore) persistPlaybackState()
                    }
                    return@launch
                }

                val startIndex = saved.currentIndex.coerceIn(0, restoredItems.lastIndex)
                val startPosition = saved.positionMs.coerceAtLeast(0L)
                val repeatMode = saved.repeatMode.takeIf {
                    it == Player.REPEAT_MODE_OFF ||
                        it == Player.REPEAT_MODE_ONE ||
                        it == Player.REPEAT_MODE_ALL
                } ?: Player.REPEAT_MODE_OFF

                withContext(Dispatchers.Main.immediate) {
                    if (player !== target) {
                        queueRestoreFinished = true
                        return@withContext
                    }
                    if (userChangedQueueDuringRestore) {
                        queueRestoreFinished = true
                        persistPlaybackState()
                        return@withContext
                    }
                    applyingRestoredQueue = true
                    target.shuffleModeEnabled = saved.shuffleEnabled
                    target.repeatMode = repeatMode
                    target.setMediaItems(restoredItems, startIndex, startPosition)
                    target.prepare()
                    applyingRestoredQueue = false
                    queueRestoreFinished = true
                }
            }.onFailure {
                withContext(Dispatchers.Main.immediate) {
                    queueRestoreFinished = true
                    if (userChangedQueueDuringRestore) persistPlaybackState()
                }
            }
        }
    }

    /**
     * During playback only the moving position is checkpointed. The queue JSON
     * is rebuilt only on structural/player events, preserving the original
     * battery-saving behavior while storing snapshots in Room.
     */
    private fun persistPlaybackPosition() {
        val activePlayer = player ?: return
        savePlaybackSnapshot(lastQueueSnapshotJson, activePlayer)
    }

    private fun persistPlaybackState() {
        val activePlayer = player ?: return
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

        lastQueueSnapshotJson = queue.toString()
        savePlaybackSnapshot(lastQueueSnapshotJson, activePlayer)
    }

    private fun savePlaybackSnapshot(itemsJson: String, activePlayer: ExoPlayer) {
        val snapshot = PlaybackQueueEntity(
            itemsJson = itemsJson,
            currentIndex = activePlayer.currentMediaItemIndex.coerceAtLeast(0),
            positionMs = activePlayer.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = activePlayer.shuffleModeEnabled,
            repeatMode = activePlayer.repeatMode,
            updatedAtMs = System.currentTimeMillis()
        )
        persistenceScope.launch {
            persistenceMutex.withLock {
                runCatching { database.playbackQueue().save(snapshot) }
            }
        }
    }


    private fun publishPlayerEvent(type: PlayerEventType) {
        val activePlayer = player
        playerEventBus.publish(
            PlayerEvent(
                type = type,
                mediaId = activePlayer?.currentMediaItem?.mediaId,
                positionMs = activePlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
            )
        )
    }

    private fun refreshSponsorSkipTicker() {
        sponsorSkipHandler.removeCallbacks(sponsorSkipRunnable)
        val activePlayer = player
        if (activePlayer?.isPlaying == true && sponsorBlockSkipController.hasSegments) {
            sponsorSkipHandler.postDelayed(sponsorSkipRunnable, SPONSOR_POLL_INTERVAL_MS)
        }
    }

    private fun scheduleNextCachePreload() {
        val activePlayer = player ?: return
        if (!activePlayer.playWhenReady) {
            cacheManager?.cancelPreload()
            return
        }
        val nextIndex = activePlayer.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex !in 0 until activePlayer.mediaItemCount) {
            cacheManager?.cancelPreload()
            return
        }
        val nextUri = activePlayer.getMediaItemAt(nextIndex).localConfiguration?.uri
        if (nextUri == null) {
            cacheManager?.cancelPreload()
            return
        }
        cacheManager?.preloadNext(nextUri)
    }

    companion object {
        const val FIELD_URI = "uri"
        const val FIELD_TITLE = "title"
        const val FIELD_ARTIST = "artist"
        const val FIELD_ALBUM = "album"
        const val FIELD_ARTWORK = "artwork"
        const val PERSIST_INTERVAL_MS = 15_000L
        const val SPONSOR_POLL_INTERVAL_MS = 300L
        @Volatile internal var eventBus: PlayerEventBus? = null
        @Volatile private var cacheManagerForMascot: CacheManager? = null

        internal fun isUriCached(uri: Uri?): Boolean =
            uri != null && runCatching { cacheManagerForMascot?.isFullyCached(uri) == true }.getOrDefault(false)

        const val MAX_EQUALIZER_BANDS = 32
    }
}

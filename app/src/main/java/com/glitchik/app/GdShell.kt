package com.glitchik.app

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.glitchik.app.design.GdActions
import com.glitchik.app.ai.AiOperatorCommand
import com.glitchik.app.ai.AiOperatorSnapshot
import com.glitchik.app.lyrics.LrcLineUi
import com.glitchik.app.design.GdApp
import com.glitchik.app.design.GdDownload
import com.glitchik.app.design.GdCover
import com.glitchik.app.design.GdSettings
import com.glitchik.app.design.GdTheme
import com.glitchik.app.design.GdLibrary
import com.glitchik.app.design.GdPlayer
import com.glitchik.app.design.GdPlaylist
import com.glitchik.app.design.GdRepeat
import com.glitchik.app.design.GdNavKind
import com.glitchik.app.design.GdSource
import com.glitchik.app.design.GdTrack
import com.glitchik.app.design.rememberGdSettings
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.history.PlayedTrack
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune

/**
 * Adapter between the existing Media3/Room/provider state and the independent
 * design-kit UI. Provider entries keep their original service URL; they are
 * never converted into Media3 items or presented as playable local audio.
 */
@Composable
internal fun GlitchikGdShell(
    player: Player?,
    queue: List<TrackEntry>,
    library: List<TrackEntry>,
    playlists: List<StoredPlaylist>,
    history: List<PlayedTrack>,
    services: ServiceUiState,
    onExit: () -> Unit,
    onPlay: (GdTrack, List<GdTrack>) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSearch: (String, GdSource?) -> Unit,
    onDownload: (String, Boolean) -> Unit,
    onStop: () -> Unit,
    onSetRepeat: (GdRepeat) -> Unit,
    onMascotSpeak: () -> Unit,
    uiBuilderConfig: UiBuilderConfig,
    onUiBuilderChange: (UiBuilderConfig) -> Unit,
) {
    val context = LocalContext.current
    var playbackPulse by remember(player) { mutableLongStateOf(0L) }
    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                playbackPulse++
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                playbackPulse++
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    // Position polling is active only during playback and runs once per second.
    LaunchedEffect(player, isPlaying) {
        while (isPlaying && player != null) {
            delay(1_000L)
            playbackPulse++
        }
    }

    val localTracks = remember(library) { library.map(TrackEntry::toGdTrack) }
    val onlineTracks = remember(services) {
        buildList {
            services.spotifyResults.forEach { result ->
                add(
                    GdTrack(
                        id = "spotify-search-${result.id}",
                        title = result.title,
                        artist = result.artist,
                        album = result.album,
                        artwork = result.artworkUrl,
                        source = GdSource.SPOTIFY,
                        permalink = result.spotifyUrl
                    )
                )
            }
            services.spotifySavedTracks.forEach { result ->
                add(
                    GdTrack(
                        id = "spotify-saved-${result.id}",
                        title = result.title,
                        artist = result.artist,
                        album = result.album,
                        artwork = result.artworkUrl,
                        source = GdSource.SPOTIFY,
                        permalink = result.spotifyUrl
                    )
                )
            }
            services.youtubeResults.forEach { result ->
                add(
                    GdTrack(
                        id = "youtube-${result.videoId}",
                        title = result.title,
                        artist = result.channelTitle.ifBlank { "YouTube" },
                        artwork = result.thumbnailUrl,
                        source = GdSource.YOUTUBE,
                        permalink = result.watchUrl
                    )
                )
            }
            services.peerTubeResults.forEach { result ->
                add(
                    GdTrack(
                        id = "peertube-${result.id}",
                        title = result.title,
                        artist = "PeerTube · ${result.licence.ifBlank { "лицензия не указана" }}",
                        source = GdSource.PEERTUBE,
                        permalink = result.watchUrl,
                        downloadUrl = result.downloadUrl
                    )
                )
            }
        }.distinctBy { it.id }
    }

    val storedPlaylists = remember(playlists, localTracks) {
        playlists.map { playlist ->
            GdPlaylist(
                id = playlist.id,
                name = playlist.name,
                tracks = playlist.tracks.map { track ->
                    GdTrack(
                        id = track.uri,
                        title = track.title,
                        artist = track.artist,
                        album = track.album.orEmpty(),
                        artwork = track.artworkUri?.let(Uri::parse)
                    )
                }
            )
        }
    }
    val historyTracks = remember(history) {
        history.map { item ->
            GdTrack(
                id = item.uri,
                title = item.title,
                artist = item.artist,
                album = item.album.orEmpty(),
                artwork = item.artworkUri?.let(Uri::parse)
            )
        }
    }

    val currentUri = player?.currentMediaItem?.localConfiguration?.uri?.toString()
    val currentTrack = currentUri?.let { uri ->
        (queue + library).firstOrNull { it.uri.toString() == uri }?.toGdTrack()
    } ?: player?.currentMediaItem?.let { item ->
        val uri = item.localConfiguration?.uri
        if (uri == null) null else GdTrack(
            id = uri.toString(),
            title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Аудиофайл",
            artist = item.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Локальный файл",
            album = item.mediaMetadata.albumTitle?.toString().orEmpty(),
            artwork = item.mediaMetadata.artworkUri
        )
    }

    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var lyrics by remember(currentTrack?.id) { mutableStateOf(emptyList<LrcLineUi>()) }

    val currentIndex = player?.currentMediaItemIndex?.coerceAtLeast(0) ?: 0
    val nextQueue = remember(queue, currentIndex) {
        queue.drop((currentIndex + 1).coerceIn(0, queue.size)).map(TrackEntry::toGdTrack)
    }
    val duration = player?.duration?.takeIf { it > 0L } ?: 0L
    val position = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
    val repeat = when (player?.repeatMode) {
        Player.REPEAT_MODE_ONE -> GdRepeat.ONE
        Player.REPEAT_MODE_ALL -> GdRepeat.ALL
        else -> GdRepeat.OFF
    }

    val favoritesPrefs = remember(context) {
        context.getSharedPreferences("glitchik_gd_favorites", android.content.Context.MODE_PRIVATE)
    }
    var favoriteIds by remember(favoritesPrefs) {
        mutableStateOf(favoritesPrefs.getStringSet("ids", emptySet()).orEmpty().toSet())
    }
    var pendingDownload by remember { mutableStateOf<GdTrack?>(null) }

    val observedPositionTick = playbackPulse
    val positionSnapshot = remember(player, observedPositionTick) {
        player?.currentPosition?.coerceAtLeast(0L) ?: 0L
    }

    val gdPlayer = GdPlayer(
        track = currentTrack,
        playing = isPlaying,
        positionMs = positionSnapshot,
        durationMs = duration,
        shuffle = player?.shuffleModeEnabled == true,
        repeat = repeat,
        liked = currentTrack?.id?.let(favoriteIds::contains) == true,
        queue = nextQueue
    )
    val gdLibrary = GdLibrary(
        recent = localTracks.take(8),
        tracks = localTracks,
        playlists = storedPlaylists,
        history = historyTracks,
        downloads = localTracks.filter { it.download == GdDownload.DONE },
        online = onlineTracks
    )
    val actions = GdActions(
        playPause = onPlayPause,
        next = onNext,
        previous = onPrevious,
        seekTo = onSeek,
        shuffle = onShuffle,
        repeat = onRepeat,
        like = {
            val id = currentTrack?.id
            if (id != null) {
                val updated = favoriteIds.toMutableSet().apply {
                    if (!add(id)) remove(id)
                }
                favoritesPrefs.edit().putStringSet("ids", updated).apply()
                favoriteIds = updated
            }
        },
        play = onPlay,
        download = { track ->
            if (track.downloadUrl.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    "Этот источник не предоставляет разрешённый прямой файл для загрузки",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                pendingDownload = track
            }
        },
        search = onSearch
    )

    val (storedGdSettings, persistGdSettings) = rememberGdSettings()
    val gdSettings = storedGdSettings.copy(
        corners = (uiBuilderConfig.cornerRadiusDp / 24f).coerceIn(0.4f, 1.6f),
        density = uiBuilderConfig.densityScale.coerceIn(0.85f, 1.2f),
        cover = when (uiBuilderConfig.artworkShape) {
            UiArtworkShape.ROUNDED -> GdCover.ROUNDED
            UiArtworkShape.CIRCLE -> GdCover.CIRCLE
            UiArtworkShape.SQUARE -> GdCover.SQUARE
        },
        compactMini = uiBuilderConfig.compactMiniPlayer,
        navOverride = when (uiBuilderConfig.navigationStyle) {
            UiNavigationStyle.MATERIAL_BAR -> GdNavKind.BAR
            UiNavigationStyle.FLOATING_DOCK -> GdNavKind.DOCK
            UiNavigationStyle.MINIMAL -> GdNavKind.PILL
        }
    )
    val updateGdSettings: (GdSettings) -> Unit = { next ->
        persistGdSettings(next)
        onUiBuilderChange(
            uiBuilderConfig.copy(
                cornerRadiusDp = (next.corners * 24f).coerceIn(8f, 36f),
                densityScale = next.density.coerceIn(0.82f, 1.22f),
                artworkShape = when (next.cover) {
                    GdCover.CIRCLE -> UiArtworkShape.CIRCLE
                    GdCover.SQUARE -> UiArtworkShape.SQUARE
                    else -> UiArtworkShape.ROUNDED
                },
                compactMiniPlayer = next.compactMini,
                navigationStyle = when (next.navOverride) {
                    GdNavKind.BAR -> UiNavigationStyle.MATERIAL_BAR
                    GdNavKind.DOCK -> UiNavigationStyle.FLOATING_DOCK
                    GdNavKind.PILL -> UiNavigationStyle.MINIMAL
                    null -> uiBuilderConfig.navigationStyle
                }
            )
        )
    }
    val operatorSnapshot = AiOperatorSnapshot(
        isPlaying = isPlaying,
        currentTitle = currentTrack?.title,
        currentArtist = currentTrack?.artist,
        positionMs = positionSnapshot,
        durationMs = duration,
        shuffle = player?.shuffleModeEnabled == true,
        repeatMode = repeat.name,
        playbackToken = currentUri ?: player?.currentMediaItem?.mediaId
    )

    val executeOperatorCommand: (AiOperatorCommand) -> String = { command ->
        val activePlayer = player
        when (command.type) {
            "play" -> {
                if (activePlayer == null || currentTrack == null) {
                    "Сначала выбери композицию"
                } else {
                    when (activePlayer.playbackState) {
                        Player.STATE_IDLE -> activePlayer.prepare()
                        Player.STATE_ENDED -> activePlayer.seekToDefaultPosition()
                    }
                    activePlayer.play()
                    "Воспроизведение запущено"
                }
            }
            "pause" -> {
                if (activePlayer == null) "Плеер недоступен"
                else {
                    activePlayer.pause()
                    "Пауза"
                }
            }
            "toggle" -> {
                if (activePlayer == null || currentTrack == null) {
                    "Сначала выбери композицию"
                } else if (activePlayer.isPlaying) {
                    activePlayer.pause()
                    "Пауза"
                } else {
                    when (activePlayer.playbackState) {
                        Player.STATE_IDLE -> activePlayer.prepare()
                        Player.STATE_ENDED -> activePlayer.seekToDefaultPosition()
                    }
                    activePlayer.play()
                    "Воспроизведение продолжено"
                }
            }
            "stop" -> {
                if (activePlayer == null) "Плеер недоступен"
                else {
                    onStop()
                    "Воспроизведение остановлено"
                }
            }
            "next" -> {
                if (activePlayer == null || !activePlayer.hasNextMediaItem()) {
                    "Следующего трека нет"
                } else {
                    onNext()
                    when (activePlayer.playbackState) {
                        Player.STATE_IDLE -> activePlayer.prepare()
                        Player.STATE_ENDED -> activePlayer.seekToDefaultPosition()
                    }
                    activePlayer.play()
                    "Следующий трек"
                }
            }
            "previous" -> {
                if (activePlayer == null || activePlayer.mediaItemCount == 0) {
                    "Очередь пуста"
                } else {
                    val hadPrevious = activePlayer.hasPreviousMediaItem()
                    if (hadPrevious) onPrevious()
                    else activePlayer.seekTo(0L)
                    when (activePlayer.playbackState) {
                        Player.STATE_IDLE -> activePlayer.prepare()
                        Player.STATE_ENDED -> activePlayer.seekToDefaultPosition()
                    }
                    activePlayer.play()
                    if (hadPrevious) "Предыдущий трек"
                    else "Начало текущего трека"
                }
            }
            "seek_ms" -> {
                if (activePlayer == null || duration <= 0L) {
                    "Плеер или длительность трека недоступны"
                } else {
                    val target = command.positionMs.coerceIn(0L, duration)
                    onSeek(target)
                    "Перемотка на " + (target / 1000L) + " сек."
                }
            }
            "seek_percent" -> {
                if (activePlayer == null || duration <= 0L) {
                    "Плеер или длительность трека недоступны"
                } else {
                    val target = (duration * command.percent / 100f).toLong()
                        .coerceIn(0L, duration)
                    onSeek(target)
                    "Перемотка на " + command.percent.toInt() + "%"
                }
            }
            "seek_relative_ms" -> {
                if (activePlayer == null || duration <= 0L) {
                    "Длительность трека неизвестна"
                } else {
                    val target = (activePlayer.currentPosition + command.deltaMs)
                        .coerceIn(0L, duration)
                    onSeek(target)
                    val direction = if (command.deltaMs > 0L) "вперёд" else "назад"
                    "Перемотка " + direction + " на " +
                        (kotlin.math.abs(command.deltaMs) / 1000L) + " сек."
                }
            }
            "restart" -> {
                if (activePlayer == null || currentTrack == null) {
                    "Сначала выбери композицию"
                } else {
                    activePlayer.seekTo(0L)
                    if (activePlayer.playbackState == Player.STATE_IDLE) activePlayer.prepare()
                    activePlayer.play()
                    "Трек начат сначала"
                }
            }
            "shuffle" -> {
                if (activePlayer == null) {
                    "Плеер недоступен"
                } else {
                    if (activePlayer.shuffleModeEnabled != command.enabled) onShuffle()
                    if (command.enabled == true) "Случайное воспроизведение включено"
                    else "Случайное воспроизведение выключено"
                }
            }
            "repeat" -> {
                if (activePlayer == null) {
                    "Плеер недоступен"
                } else {
                    onSetRepeat(
                        when (command.mode) {
                            "ONE" -> GdRepeat.ONE
                            "ALL" -> GdRepeat.ALL
                            else -> GdRepeat.OFF
                        }
                    )
                    when (command.mode) {
                        "ONE" -> "Повтор текущего трека включён"
                        "ALL" -> "Повтор очереди включён"
                        else -> "Повтор выключен"
                    }
                }
            }
            else -> "Команда не поддерживается"
        }
    }
    CompositionLocalProvider(LocalUiBuilderConfig provides uiBuilderConfig) {
    Box(Modifier.fillMaxSize()) {
        GdApp(
            player = gdPlayer,
            library = gdLibrary,
            settings = gdSettings,
            onSettings = updateGdSettings,
            actions = actions,
            mascot = if (uiBuilderConfig.showMascot) {
                { BlobbyMascot(size = 62.dp, onTap = onMascotSpeak) }
            } else null,
            onExit = onExit
        )

        FloatingActionButton(
            onClick = { toolsOpen = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 94.dp)
        ) {
            Icon(Icons.Rounded.Tune, contentDescription = "Инструменты Глитчика")
        }

        if (toolsOpen) {
            GdTheme(gdSettings) {
                ModalBottomSheet(onDismissRequest = { toolsOpen = false }) {
                    GdShellToolsSheet(
                        uiBuilderConfig = uiBuilderConfig,
                        onUiBuilderChange = onUiBuilderChange,
                        currentTrackTitle = currentTrack?.title ?: "Нет активного трека",
                        currentArtist = currentTrack?.artist.orEmpty(),
                        trackKey = currentTrack?.id ?: "no-active-track",
                        lyrics = lyrics,
                        onLyricsChange = { lyrics = it },
                        currentPositionMs = positionSnapshot,
                        onSeekTo = onSeek,
                        operatorSnapshot = operatorSnapshot,
                        onOperatorCommand = executeOperatorCommand
                    )
                }
            }
        }
    }

    pendingDownload?.let { track ->
        AlertDialog(
            onDismissRequest = { pendingDownload = null },
            title = { Text("Загрузить файл PeerTube?") },
            text = {
                Text(
                    "Сохраняй только материалы, на которые у тебя есть право. " +
                        "Плеер скачает прямой файл, опубликованный самим PeerTube-инстансом."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = track.downloadUrl
                        pendingDownload = null
                        if (!url.isNullOrBlank()) onDownload(url, true)
                    }
                ) { Text("Загрузить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDownload = null }) { Text("Отмена") }
            }
        )
    }
    }
}

private fun TrackEntry.toGdTrack(): GdTrack = GdTrack(
    id = uri.toString(),
    title = title,
    artist = artist,
    album = album.orEmpty(),
    artwork = artworkUri,
    download = if (isDownloaded) GdDownload.DONE else GdDownload.NONE
)

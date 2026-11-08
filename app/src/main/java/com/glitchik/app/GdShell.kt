package com.glitchik.app

import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.glitchik.app.design.GdActions
import com.glitchik.app.design.GdApp
import com.glitchik.app.design.GdDownload
import com.glitchik.app.design.GdLibrary
import com.glitchik.app.design.GdPlayer
import com.glitchik.app.design.GdPlaylist
import com.glitchik.app.design.GdRepeat
import com.glitchik.app.design.GdSource
import com.glitchik.app.design.GdTrack
import com.glitchik.app.design.rememberGdSettings
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.history.PlayedTrack
import kotlinx.coroutines.delay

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

    val (gdSettings, updateGdSettings) = rememberGdSettings()
    GdApp(
        player = gdPlayer,
        library = gdLibrary,
        settings = gdSettings,
        onSettings = updateGdSettings,
        actions = actions,
        onExit = onExit
    )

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

private fun TrackEntry.toGdTrack(): GdTrack = GdTrack(
    id = uri.toString(),
    title = title,
    artist = artist,
    album = album.orEmpty(),
    artwork = artworkUri,
    download = if (isDownloaded) GdDownload.DONE else GdDownload.NONE
)

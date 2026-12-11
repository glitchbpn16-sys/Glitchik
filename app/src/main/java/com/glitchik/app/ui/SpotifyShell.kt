package com.glitchik.app.ui

import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.glitchik.app.integration.SpotifyAccount
import com.glitchik.app.integration.spotifyEmbedUrlFromLink
import com.glitchik.app.integration.SpotifyPlaylistTrack
import com.glitchik.app.integration.SpotifyRemotePlaybackState
import com.glitchik.app.integration.SpotifyRecentlyPlayedTrack
import com.glitchik.app.integration.SpotifyTimeFinderResult
import com.glitchik.app.integration.SpotifySavedAlbum
import com.glitchik.app.integration.SpotifySavedTrack
import com.glitchik.app.integration.SpotifyUserPlaylist
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

internal enum class SpotifyShellPage {
    HOME, SEARCH, TIME_FINDER, TOP_TRACKS, SPOTIFY_EMBED, LIKED_SONGS, ALBUMS, PLAYLISTS, PLAYLIST_DETAIL, ALBUM_DETAIL
}

internal data class SpotifyLocalPlaybackUiState(
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val isShuffle: Boolean,
    val repeatMode: Int,
    val volumePercent: Int
)

internal object SpotifyShellLayoutPolicy {
    fun usesDesktopNavigation(widthDp: Int): Boolean = widthDp >= 840
    fun showsAlbumColumn(widthDp: Int): Boolean = widthDp >= 920
    fun showsDurationColumn(widthDp: Int): Boolean = widthDp >= 360
    fun useRemotePlayerDock(remoteSelected: Boolean, hasLocalPlayback: Boolean): Boolean =
        remoteSelected || !hasLocalPlayback

    fun formatDuration(milliseconds: Long): String {
        val totalSeconds = milliseconds.coerceAtLeast(0L) / 1_000L
        val seconds = totalSeconds % 60L
        val minutes = (totalSeconds / 60L) % 60L
        val hours = totalSeconds / 3_600L
        return if (hours > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60L, seconds)
        }
    }

    fun clampProgress(positionMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return positionMs.coerceIn(0L, durationMs)
    }
}

private val SpotifyBackground = Color(0xFF121212)
private val SpotifySidebar = Color(0xFF000000)
private val SpotifyRaised = Color(0xFF181818)
private val SpotifyHover = Color(0xFF282828)
private val SpotifyGreen = Color(0xFF1DB954)
private val SpotifyText = Color(0xFFFFFFFF)
private val SpotifySubtle = Color(0xFFB3B3B3)
private val SpotifyLine = Color(0xFF3A3A3A)

@Composable
internal fun SpotifyShell(
    modifier: Modifier = Modifier,
    profile: SpotifyAccount?,
    isConnected: Boolean,
    tracks: List<SpotifySavedTrack>,
    albums: List<SpotifySavedAlbum>,
    playlists: List<SpotifyUserPlaylist>,
    playlistTracks: List<SpotifyPlaylistTrack>,
    albumTracks: List<SpotifyPlaylistTrack>,
    selectedPlaylist: SpotifyUserPlaylist?,
    selectedAlbum: SpotifySavedAlbum?,
    remotePlayback: SpotifyRemotePlaybackState?,
    spotifyPlaybackSelected: Boolean,
    localPlayback: SpotifyLocalPlaybackUiState?,
    recentlyPlayed: List<SpotifyRecentlyPlayedTrack>,
    topTracks: List<SpotifyPlaylistTrack>,
    topTracksLoading: Boolean,
    topTracksError: String?,
    topTracksRange: String,
    timeSearchResult: SpotifyTimeFinderResult?,
    timeSearchLoading: Boolean,
    timeSearchError: String?,
    page: SpotifyShellPage,
    searchQuery: String,
    searchResults: List<SpotifyPlaylistTrack>,
    loading: Boolean,
    searchLoading: Boolean,
    syncProgress: String?,
    errorMessage: String?,
    volumeError: String?,
    onPageChange: (SpotifyShellPage) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFindPlaysAtTime: (Int, Int) -> Unit,
    onLoadTopTracks: (String) -> Unit,
    onCreatePlaylist: (String, String, Boolean, List<String>) -> Unit,
    onOpenSpotifyLink: (String) -> Unit,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onSelectPlaylist: (SpotifyUserPlaylist) -> Unit,
    onSelectAlbum: (SpotifySavedAlbum) -> Unit,
    onPlayTrack: (String) -> Unit,
    onPlayTrackList: (List<String>) -> Unit,
    onPlayContext: (String, String?) -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolume: (Int) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: (String) -> Unit,
    onLocalTogglePlay: () -> Unit,
    onLocalPrevious: () -> Unit,
    onLocalNext: () -> Unit,
    onLocalSeek: (Long) -> Unit,
    onLocalShuffle: (Boolean) -> Unit,
    onLocalRepeat: (Int) -> Unit,
    onLocalVolume: (Int) -> Unit,
    onOpenLocalLibrary: () -> Unit,
    onOpenOtherSources: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenBloobby: () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SpotifyBackground)
            .statusBarsPadding()
    ) {
        val containerWidthDp = maxWidth.value.toInt()
        val desktop = SpotifyShellLayoutPolicy.usesDesktopNavigation(containerWidthDp)

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (desktop) 8.dp else 0.dp)
            ) {
                if (desktop) {
                    SpotifySidebar(
                        modifier = Modifier.width(236.dp).fillMaxHeight(),
                        page = page,
                        playlists = playlists,
                        selectedPlaylist = selectedPlaylist,
                        onPageChange = onPageChange,
                        onSelectPlaylist = onSelectPlaylist,
                        onOpenLocalLibrary = onOpenLocalLibrary,
                        onOpenOtherSources = onOpenOtherSources,
                        onOpenQueue = onOpenQueue,
                        onOpenSettings = onOpenSettings,
                        onOpenEqualizer = onOpenEqualizer,
                        onOpenBloobby = onOpenBloobby
                    )
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .clip(if (desktop) RoundedCornerShape(8.dp) else RoundedCornerShape(0.dp))
                        .background(SpotifyBackground)
                ) {
                    SpotifyTopBar(
                        desktop = desktop,
                        profile = profile,
                        isConnected = isConnected,
                        onRefresh = onRefresh,
                        onConnect = onConnect,
                        onOpenSettings = onOpenSettings,
                        onOpenQueue = onOpenQueue,
                        onOpenBloobby = onOpenBloobby
                    )

                    when (page) {
                        SpotifyShellPage.HOME -> SpotifyHomeContent(
                            modifier = Modifier.weight(1f),
                            widthDp = containerWidthDp,
                            profile = profile,
                            tracks = tracks,
                            albums = albums,
                            playlists = playlists,
                            recentlyPlayed = recentlyPlayed,
                            loading = loading,
                            syncProgress = syncProgress,
                            errorMessage = errorMessage,
                            onRefresh = onRefresh,
                            onPageChange = onPageChange,
                            onSelectAlbum = onSelectAlbum,
                            onSelectPlaylist = onSelectPlaylist,
                            onPlayTrack = onPlayTrack,
                            onConnect = onConnect
                        )
                        SpotifyShellPage.SEARCH -> SpotifySearchContent(
                            modifier = Modifier.weight(1f),
                            query = searchQuery,
                            results = searchResults,
                            loading = searchLoading,
                            errorMessage = errorMessage,
                            onQueryChange = onSearchQueryChange,
                            onSearch = onSearch,
                            onPlayTrack = onPlayTrack
                        )
                        SpotifyShellPage.TIME_FINDER -> SpotifyListeningTimeContent(
                            modifier = Modifier.weight(1f),
                            isConnected = isConnected,
                            result = timeSearchResult,
                            loading = timeSearchLoading,
                            errorMessage = timeSearchError,
                            onConnect = onConnect,
                            onFindPlaysAtTime = onFindPlaysAtTime,
                            onPlayTrack = onPlayTrack,
                            onOpenSpotifyLink = onOpenSpotifyLink
                        )
                        SpotifyShellPage.TOP_TRACKS -> SpotifyTopTracksContent(
                            modifier = Modifier.weight(1f),
                            isConnected = isConnected,
                            onConnect = onConnect,
                            tracks = topTracks,
                            loading = topTracksLoading,
                            errorMessage = topTracksError,
                            selectedRange = topTracksRange,
                            onLoadTopTracks = onLoadTopTracks,
                            onPlayTrack = onPlayTrack,
                            onOpenSpotifyLink = onOpenSpotifyLink,
                            onCreatePlaylist = onCreatePlaylist
                        )
                        SpotifyShellPage.SPOTIFY_EMBED -> SpotifyEmbedContent(
                            modifier = Modifier.weight(1f)
                        )
                        SpotifyShellPage.LIKED_SONGS -> SpotifyTrackLibraryContent(
                            modifier = Modifier.weight(1f),
                            title = "Любимые треки",
                            subtitle = tracks.size.toString() + " сохранённых треков",
                            tracks = tracks.map { it.toSpotifyPlaylistTrack() },
                            loading = loading,
                            errorMessage = errorMessage,
                            widthDp = containerWidthDp,
                            onRefresh = onRefresh,
                            onPlayTrack = onPlayTrack,
                            onPlayAll = {
                                onPlayTrackList(tracks.map { it.spotifyUri }.take(100))
                            }
                        )
                        SpotifyShellPage.ALBUMS -> SpotifyAlbumLibraryContent(
                            modifier = Modifier.weight(1f),
                            albums = albums,
                            loading = loading,
                            errorMessage = errorMessage,
                            onSelectAlbum = onSelectAlbum
                        )
                        SpotifyShellPage.PLAYLISTS -> SpotifyPlaylistLibraryContent(
                            modifier = Modifier.weight(1f),
                            isConnected = isConnected,
                            onConnect = onConnect,
                            playlists = playlists,
                            loading = loading,
                            errorMessage = errorMessage,
                            onSelectPlaylist = onSelectPlaylist,
                            onCreatePlaylist = onCreatePlaylist
                        )
                        SpotifyShellPage.PLAYLIST_DETAIL -> SpotifyCollectionDetail(
                            modifier = Modifier.weight(1f),
                            title = selectedPlaylist?.name ?: "Плейлист",
                            subtitle = selectedPlaylist?.ownerName.orEmpty(),
                            artworkUrl = selectedPlaylist?.artworkUrl,
                            tracks = playlistTracks,
                            loading = loading,
                            widthDp = containerWidthDp,
                            errorMessage = errorMessage,
                            onBack = { onPageChange(SpotifyShellPage.PLAYLISTS) },
                            onPlayTrack = onPlayTrack,
                            onPlayAll = {
                                selectedPlaylist?.let { onPlayContext("spotify:playlist:" + it.id, null) }
                            }
                        )
                        SpotifyShellPage.ALBUM_DETAIL -> SpotifyCollectionDetail(
                            modifier = Modifier.weight(1f),
                            title = selectedAlbum?.name ?: "Альбом",
                            subtitle = selectedAlbum?.artists.orEmpty(),
                            artworkUrl = selectedAlbum?.artworkUrl,
                            tracks = albumTracks,
                            loading = loading,
                            widthDp = containerWidthDp,
                            errorMessage = errorMessage,
                            onBack = { onPageChange(SpotifyShellPage.ALBUMS) },
                            onPlayTrack = onPlayTrack,
                            onPlayAll = {
                                selectedAlbum?.let { onPlayContext("spotify:album:" + it.id, null) }
                            }
                        )
                    }
                }
            }

            if (
                SpotifyShellLayoutPolicy.useRemotePlayerDock(
                    remoteSelected = spotifyPlaybackSelected,
                    hasLocalPlayback = localPlayback != null
                ) || localPlayback == null
            ) {
                SpotifyPlayerDock(
                    playback = remotePlayback,
                isConnected = isConnected,
                volumeError = volumeError,
                onConnect = onConnect,
                onTogglePlay = onTogglePlay,
                onPrevious = onPrevious,
                onNext = onNext,
                onSeek = onSeek,
                onVolume = onVolume,
                onShuffle = onShuffle,
                onRepeat = onRepeat,
                    onOpenConnectDevices = onConnect
                )
            } else {
                SpotifyLocalPlayerDock(
                    playback = localPlayback,
                    onTogglePlay = onLocalTogglePlay,
                    onPrevious = onLocalPrevious,
                    onNext = onLocalNext,
                    onSeek = onLocalSeek,
                    onShuffle = onLocalShuffle,
                    onRepeat = onLocalRepeat,
                    onVolume = onLocalVolume
                )
            }

            if (!desktop) {
                SpotifyMobileNavigation(
                    page = page,
                    onPageChange = onPageChange,
                    onOpenLocalLibrary = onOpenLocalLibrary,
                    onOpenOtherSources = onOpenOtherSources
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotifyListeningTimeContent(
    modifier: Modifier,
    isConnected: Boolean,
    result: SpotifyTimeFinderResult?,
    loading: Boolean,
    errorMessage: String?,
    onConnect: () -> Unit,
    onFindPlaysAtTime: (Int, Int) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenSpotifyLink: (String) -> Unit
) {
    val currentLocale = LocalConfiguration.current.locales[0]
    val nowAtEntry = remember { LocalTime.now() }
    val initialTime = remember {
        if (nowAtEntry.hour == 0) LocalTime.MIDNIGHT else nowAtEntry.minusHours(1)
    }
    var selectedHour by remember { mutableIntStateOf(initialTime.hour) }
    var selectedMinute by remember { mutableIntStateOf(initialTime.minute) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val pickerState = rememberTimePickerState(
        initialHour = selectedHour,
        initialMinute = selectedMinute,
        is24Hour = true
    )

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ЧТО ЭТО БЫЛА ЗА ПЕСНЯ?", color = SpotifyGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("Найти по времени", color = SpotifyText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Вспомни, когда она играла. Мы найдём ближайшие прослушивания.", color = SpotifySubtle, fontSize = 12.sp)
            }
            Icon(Icons.Filled.AccessTime, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(32.dp))
        }

        Spacer(Modifier.height(22.dp))
        Surface(color = SpotifyRaised, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("СЕГОДНЯ", color = SpotifySubtle, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(String.format(currentLocale, "%02d:%02d", selectedHour, selectedMinute), color = SpotifyText, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showTimePicker = true },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyHover, contentColor = SpotifyText),
                    shape = CircleShape
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Выбрать время")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val zone = ZoneId.systemDefault()
                val target = LocalDate.now(zone).atTime(selectedHour, selectedMinute).atZone(zone).toInstant()
                if (target.isAfter(Instant.now())) {
                    validationError = "Выбери время, которое уже прошло."
                } else {
                    validationError = null
                    onFindPlaysAtTime(selectedHour, selectedMinute)
                }
            },
            enabled = isConnected && !loading,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
            shape = CircleShape
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                Spacer(Modifier.width(9.dp))
            } else {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
            }
            Text(if (loading) "Ищем в истории…" else "Найти трек")
        }

        validationError?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
        errorMessage?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }

        Spacer(Modifier.height(22.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("БЛИЖАЙШИЕ ПРОСЛУШИВАНИЯ", color = SpotifySubtle, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("до 5 треков", color = SpotifySubtle.copy(alpha = 0.72f), fontSize = 10.sp)
        }

        when {
            !isConnected -> {
                SpotifyEmptyLine("Подключи Spotify, чтобы искать по истории прослушиваний.")
                Button(onClick = onConnect, colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black)) {
                    Text("Подключить Spotify")
                }
            }
            loading -> CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp), color = SpotifyGreen)
            errorMessage != null -> {
                SpotifyEmptyLine("Не удалось получить историю. Исправь подключение и повтори поиск.")
                if (
                    errorMessage.contains("переподключи", ignoreCase = true) ||
                    errorMessage.contains("подключи аккаунт заново", ignoreCase = true)
                ) {
                    Button(
                        onClick = onConnect,
                        colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black)
                    ) {
                        Text("Переподключить Spotify")
                    }
                }
            }
            result == null -> SpotifyEmptyLine("Выбери примерное время и нажми «Найти трек».")
            result is SpotifyTimeFinderResult.Empty -> SpotifyEmptyLine("Spotify пока не вернул недавних прослушиваний.")
            result is SpotifyTimeFinderResult.TooFarBack -> {
                val oldest = runCatching {
                    DateTimeFormatter.ofPattern("H:mm", currentLocale)
                        .format(Instant.parse(result.oldestPlayedAt).atZone(ZoneId.systemDefault()))
                }.getOrDefault("неизвестное время")
                SpotifyEmptyLine("Это время раньше истории, которую отдаёт Spotify. Самое раннее доступное прослушивание: " + oldest + ".")
            }
            result is SpotifyTimeFinderResult.Found -> {
                if (result.plays.isEmpty()) {
                    SpotifyEmptyLine("Подходящие прослушивания не найдены.")
                } else {
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(result.plays, key = { index, play -> play.track.spotifyUri + play.playedAt + index }) { _, play ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SpotifyRaised)
                                    .clickable { onPlayTrack(play.track.spotifyUri) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpotifyArtwork(play.track.artworkUrl, 56.dp, "Обложка " + play.track.title)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(play.track.title, color = SpotifyText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(play.track.artists, color = SpotifySubtle, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        DateTimeFormatter.ofPattern("H:mm", currentLocale)
                                            .format(runCatching { Instant.parse(play.playedAt).atZone(ZoneId.systemDefault()) }.getOrDefault(Instant.EPOCH.atZone(ZoneId.systemDefault()))),
                                        color = SpotifySubtle.copy(alpha = 0.85f),
                                        fontSize = 10.sp
                                    )
                                }
                                play.track.spotifyUrl?.let { url ->
                                    TextButton(onClick = { onOpenSpotifyLink(url) }) {
                                        Text("Spotify", color = SpotifyGreen, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "История загружается заново при каждом поиске и не сохраняется в медиатеку Glitchik. Подкасты в recently played не входят; Spotify отдаёт не более 50 последних прослушиваний.",
            color = SpotifySubtle.copy(alpha = 0.72f),
            fontSize = 10.sp,
            lineHeight = 14.sp
        )
    }

    if (showTimePicker) {
        TimePickerDialog(
            title = { Text("Во сколько звучала песня?") },
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedHour = pickerState.hour
                    selectedMinute = pickerState.minute
                    validationError = null
                    showTimePicker = false
                }) { Text("Готово", color = SpotifyGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Отмена", color = SpotifySubtle) }
            },
            modeToggleButton = {}
        ) {
            TimePicker(state = pickerState)
        }
    }
}

@Composable
private fun SpotifySidebar(
    modifier: Modifier,
    page: SpotifyShellPage,
    playlists: List<SpotifyUserPlaylist>,
    selectedPlaylist: SpotifyUserPlaylist?,
    onPageChange: (SpotifyShellPage) -> Unit,
    onSelectPlaylist: (SpotifyUserPlaylist) -> Unit,
    onOpenLocalLibrary: () -> Unit,
    onOpenOtherSources: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenBloobby: () -> Unit
) {
    Column(modifier.background(SpotifySidebar).padding(horizontal = 12.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text("GLITCHIK", color = SpotifyText, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(18.dp))
        SpotifyNavItem("Главная", Icons.Filled.Home, page == SpotifyShellPage.HOME) { onPageChange(SpotifyShellPage.HOME) }
        SpotifyNavItem("Поиск", Icons.Filled.Search, page == SpotifyShellPage.SEARCH) { onPageChange(SpotifyShellPage.SEARCH) }
        SpotifyNavItem("Найти по времени", Icons.Filled.AccessTime, page == SpotifyShellPage.TIME_FINDER) { onPageChange(SpotifyShellPage.TIME_FINDER) }
        SpotifyNavItem("Топ треки", Icons.Filled.MusicNote, page == SpotifyShellPage.TOP_TRACKS) { onPageChange(SpotifyShellPage.TOP_TRACKS) }
        SpotifyNavItem("Spotify Embed", Icons.Filled.QueueMusic, page == SpotifyShellPage.SPOTIFY_EMBED) { onPageChange(SpotifyShellPage.SPOTIFY_EMBED) }
        SpotifyNavItem(
            "Медиатека",
            Icons.Filled.LibraryMusic,
            page in setOf(SpotifyShellPage.LIKED_SONGS, SpotifyShellPage.ALBUMS, SpotifyShellPage.PLAYLISTS, SpotifyShellPage.PLAYLIST_DETAIL, SpotifyShellPage.ALBUM_DETAIL)
        ) { onPageChange(SpotifyShellPage.LIKED_SONGS) }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ТВОЯ МЕДИАТЕКА", color = SpotifySubtle, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { onPageChange(SpotifyShellPage.PLAYLISTS) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.PlaylistPlay, contentDescription = "Плейлисты", tint = SpotifySubtle, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    val selected = selectedPlaylist?.id == playlist.id && page == SpotifyShellPage.PLAYLIST_DETAIL
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) SpotifyHover else Color.Transparent)
                            .clickable { onSelectPlaylist(playlist) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpotifyArtwork(playlist.artworkUrl, 34.dp, "Обложка плейлиста")
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(playlist.name, color = if (selected) SpotifyText else SpotifySubtle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(playlist.trackCount.toString() + " треков", color = SpotifySubtle.copy(alpha = 0.72f), fontSize = 10.sp)
                        }
                    }
                }
                if (playlists.isEmpty()) {
                    item { Text("Здесь появятся твои плейлисты после подключения Spotify.", color = SpotifySubtle, fontSize = 11.sp, modifier = Modifier.padding(8.dp)) }
                }
            }
        }
        Surface(color = SpotifyRaised, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onOpenLocalLibrary, modifier = Modifier.fillMaxWidth()) { Text("Локальная музыка", color = SpotifySubtle) }
                TextButton(onClick = onOpenOtherSources, modifier = Modifier.fillMaxWidth()) { Text("Другие источники", color = SpotifySubtle) }
                TextButton(onClick = onOpenQueue, modifier = Modifier.fillMaxWidth()) { Text("Очередь Glitchik", color = SpotifySubtle) }
                TextButton(onClick = onOpenBloobby, modifier = Modifier.fillMaxWidth()) { Text("Bloobby", color = SpotifySubtle) }
                TextButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Настройки Glitchik", color = SpotifySubtle) }
                TextButton(onClick = onOpenEqualizer, modifier = Modifier.fillMaxWidth()) { Text("Эквалайзер", color = SpotifySubtle) }
            }
        }
    }
}

@Composable
private fun SpotifyNavItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
            .background(if (selected) SpotifyHover else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) SpotifyText else SpotifySubtle, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(13.dp))
        Text(title, color = if (selected) SpotifyText else SpotifySubtle, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun SpotifyTopBar(
    desktop: Boolean,
    profile: SpotifyAccount?,
    isConnected: Boolean,
    onRefresh: () -> Unit,
    onConnect: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenBloobby: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = if (desktop) 26.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!desktop) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = SpotifyGreen, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(9.dp))
            Text("Spotify", color = SpotifyText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (isConnected) {
            Text(profile?.displayName ?: "Spotify", color = SpotifySubtle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onRefresh) { Text("Обновить", color = SpotifySubtle) }
        } else {
            Button(
                onClick = onConnect,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyText, contentColor = Color.Black),
                shape = CircleShape
            ) { Text("Войти в Spotify", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
        if (!desktop) {
            IconButton(onClick = onOpenQueue) {
                Icon(Icons.Filled.QueueMusic, contentDescription = "Очередь Glitchik", tint = SpotifySubtle)
            }
            IconButton(onClick = onOpenBloobby) {
                Icon(Icons.Filled.GraphicEq, contentDescription = "Bloobby", tint = SpotifySubtle)
            }
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = SpotifySubtle)
        }
    }
}

@Composable
private fun SpotifyMobileNavigation(
    page: SpotifyShellPage,
    onPageChange: (SpotifyShellPage) -> Unit,
    onOpenLocalLibrary: () -> Unit,
    onOpenOtherSources: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().background(SpotifyRaised).navigationBarsPadding()
            .horizontalScroll(rememberScrollState()).padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        SpotifyMobileNavButton("Главная", Icons.Filled.Home, page == SpotifyShellPage.HOME, Modifier.width(64.dp)) { onPageChange(SpotifyShellPage.HOME) }
        SpotifyMobileNavButton("Поиск", Icons.Filled.Search, page == SpotifyShellPage.SEARCH, Modifier.width(64.dp)) { onPageChange(SpotifyShellPage.SEARCH) }
        SpotifyMobileNavButton("Время", Icons.Filled.AccessTime, page == SpotifyShellPage.TIME_FINDER, Modifier.width(64.dp)) { onPageChange(SpotifyShellPage.TIME_FINDER) }
        SpotifyMobileNavButton("Топ", Icons.Filled.MusicNote, page == SpotifyShellPage.TOP_TRACKS, Modifier.width(64.dp)) { onPageChange(SpotifyShellPage.TOP_TRACKS) }
        SpotifyMobileNavButton("Embed", Icons.Filled.QueueMusic, page == SpotifyShellPage.SPOTIFY_EMBED, Modifier.width(64.dp)) { onPageChange(SpotifyShellPage.SPOTIFY_EMBED) }
        SpotifyMobileNavButton("Медиатека", Icons.Filled.LibraryMusic, page in setOf(SpotifyShellPage.LIKED_SONGS, SpotifyShellPage.ALBUMS, SpotifyShellPage.PLAYLISTS, SpotifyShellPage.PLAYLIST_DETAIL, SpotifyShellPage.ALBUM_DETAIL), Modifier.width(64.dp)) { onPageChange(SpotifyShellPage.LIKED_SONGS) }
        SpotifyMobileNavButton("Локально", Icons.Filled.LibraryMusic, false, Modifier.width(64.dp), onOpenLocalLibrary)
        SpotifyMobileNavButton("Источники", Icons.Filled.GraphicEq, false, Modifier.width(64.dp), onOpenOtherSources)
    }
}

@Composable
private fun SpotifyMobileNavButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) SpotifyGreen else SpotifySubtle, modifier = Modifier.size(21.dp))
        Text(label, color = if (selected) SpotifyText else SpotifySubtle, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SpotifyHomeContent(
    modifier: Modifier,
    widthDp: Int,
    profile: SpotifyAccount?,
    tracks: List<SpotifySavedTrack>,
    albums: List<SpotifySavedAlbum>,
    playlists: List<SpotifyUserPlaylist>,
    recentlyPlayed: List<SpotifyRecentlyPlayedTrack>,
    loading: Boolean,
    syncProgress: String?,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onPageChange: (SpotifyShellPage) -> Unit,
    onSelectAlbum: (SpotifySavedAlbum) -> Unit,
    onSelectPlaylist: (SpotifyUserPlaylist) -> Unit,
    onPlayTrack: (String) -> Unit,
    onConnect: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 26.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Главная", color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    profile?.let { account -> account.email?.takeIf(String::isNotBlank) ?: account.displayName } ?: "Твои музыка и плейлисты",
                    color = SpotifySubtle,
                    fontSize = 13.sp
                )
            }
        }
        if (loading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SpotifyGreen, strokeWidth = 2.dp)
                    Text(syncProgress ?: "Синхронизация медиатеки Spotify…", color = SpotifySubtle, fontSize = 12.sp)
                }
            }
        }
        errorMessage?.let { message ->
            item {
                Surface(color = SpotifyRaised, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(message, color = Color(0xFFFFB4AB), fontSize = 11.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = onRefresh) { Text("Повторить", color = SpotifyText, fontSize = 10.sp) }
                    }
                }
            }
        }
        if (profile == null) {
            item {
                Surface(color = SpotifyRaised, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Подключи свой Spotify", color = SpotifyText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Здесь появятся твои сохранённые треки, альбомы и плейлисты. Данные не подменяются демонстрационными.", color = SpotifySubtle, fontSize = 13.sp)
                        Button(onClick = onConnect, colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black)) {
                            Text("Войти через Spotify")
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpotifySectionHeading("Быстрый доступ", action = "Любимые треки") { onPageChange(SpotifyShellPage.LIKED_SONGS) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpotifyQuickTile(
                            modifier = Modifier.weight(1f),
                            title = "Любимые треки",
                            subtitle = tracks.size.toString() + " композиций",
                            artworkUrl = tracks.firstOrNull()?.artworkUrl,
                            onClick = { onPageChange(SpotifyShellPage.LIKED_SONGS) }
                        )
                        SpotifyQuickTile(
                            modifier = Modifier.weight(1f),
                            title = "Альбомы",
                            subtitle = albums.size.toString() + " сохранено",
                            artworkUrl = albums.firstOrNull()?.artworkUrl,
                            onClick = { onPageChange(SpotifyShellPage.ALBUMS) }
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpotifySectionHeading("Твои плейлисты", action = "Показать все") { onPageChange(SpotifyShellPage.PLAYLISTS) }
                    if (playlists.isEmpty()) SpotifyEmptyLine("В аккаунте пока нет доступных плейлистов.")
                    else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        playlists.take(if (widthDp >= 700) 4 else 2).forEach { playlist ->
                            SpotifyArtworkTile(
                                modifier = Modifier.weight(1f),
                                title = playlist.name,
                                subtitle = playlist.trackCount.toString() + " треков",
                                artworkUrl = playlist.artworkUrl,
                                onClick = { onSelectPlaylist(playlist) }
                            )
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpotifySectionHeading("Недавно слушали", action = "Найти по времени") { onPageChange(SpotifyShellPage.TIME_FINDER) }
                    recentlyPlayed.take(5).forEachIndexed { index, entry ->
                        SpotifyTrackRow(
                            index = index + 1,
                            track = entry.track,
                            widthDp = widthDp,
                            onClick = { onPlayTrack(entry.track.spotifyUri) }
                        )
                    }
                    if (recentlyPlayed.isEmpty() && !loading) SpotifyEmptyLine("Недавние прослушивания не найдены.")
                }
            }
        }
    }
}

@Composable
private fun SpotifySearchContent(
    modifier: Modifier,
    query: String,
    results: List<SpotifyPlaylistTrack>,
    loading: Boolean,
    errorMessage: String?,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPlayTrack: (String) -> Unit
) {
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Text("Поиск", color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Что хочешь послушать?", color = SpotifySubtle) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SpotifyText,
                unfocusedTextColor = SpotifyText,
                focusedBorderColor = SpotifyGreen,
                unfocusedBorderColor = SpotifyLine,
                cursorColor = SpotifyGreen,
                focusedContainerColor = SpotifyHover,
                unfocusedContainerColor = SpotifyRaised
            )
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = onSearch, enabled = query.isNotBlank() && !loading, colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black)) {
            Text("Найти")
        }
        errorMessage?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp)) }
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.padding(16.dp).size(22.dp), color = SpotifyGreen)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            itemsIndexed(results, key = { _, track -> track.spotifyUri }) { index, track ->
                SpotifyTrackRow(
                    index = index + 1,
                    track = track,
                    widthDp = 400,
                    onClick = { onPlayTrack(track.spotifyUri) }
                )
            }
        }
    }
}

@Composable
private fun SpotifyTrackLibraryContent(
    modifier: Modifier,
    title: String,
    subtitle: String,
    tracks: List<SpotifyPlaylistTrack>,
    loading: Boolean,
    errorMessage: String?,
    widthDp: Int,
    onRefresh: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onPlayAll: () -> Unit
) {
    Column(modifier.fillMaxSize().padding(horizontal = if (widthDp >= 840) 28.dp else 16.dp, vertical = 12.dp)) {
        Text(title, color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = SpotifySubtle, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onPlayAll, enabled = tracks.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black), shape = CircleShape) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text("Воспроизвести")
            }
            TextButton(onClick = onRefresh) { Text("Обновить", color = SpotifySubtle) }
            if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SpotifyGreen, strokeWidth = 2.dp)
        }
        errorMessage?.let { Text(it, color = Color(0xFFFF8C8C), fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp)) }
        SpotifyTrackTableHeader(widthDp)
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(tracks, key = { _, track -> track.spotifyUri }) { index, track ->
                SpotifyTrackRow(index = index + 1, track = track, widthDp = widthDp) { onPlayTrack(track.spotifyUri) }
            }
        }
        if (tracks.isEmpty() && !loading) SpotifyEmptyLine("В этом разделе пока нет сохранённых композиций.")
    }
}

@Composable
private fun SpotifyAlbumLibraryContent(
    modifier: Modifier,
    albums: List<SpotifySavedAlbum>,
    loading: Boolean,
    errorMessage: String?,
    onSelectAlbum: (SpotifySavedAlbum) -> Unit
) {
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Альбомы", color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(albums.size.toString() + " сохранённых альбомов", color = SpotifySubtle, fontSize = 12.sp)
        errorMessage?.let { message ->
            Text(message, color = Color(0xFFFF8C8C), fontSize = 12.sp)
            if (isConnected && message.contains("переподключи", ignoreCase = true)) {
                TextButton(onClick = onConnect) {
                    Text("Обновить разрешения Spotify", color = SpotifyGreen)
                }
            }
        }
        if (loading) CircularProgressIndicator(color = SpotifyGreen, modifier = Modifier.padding(16.dp).size(22.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(albums, key = { it.id }) { album ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { onSelectAlbum(album) }.padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpotifyArtwork(album.artworkUrl, 56.dp, "Обложка альбома")
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(album.name, color = SpotifyText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(album.artists, color = SpotifySubtle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(album.releaseDate, color = SpotifySubtle.copy(alpha = 0.75f), fontSize = 10.sp)
                    }
                }
            }
        }
        if (albums.isEmpty() && !loading) SpotifyEmptyLine("Сохранённых альбомов нет.")
    }
}

@Composable
private fun SpotifyPlaylistLibraryContent(
    modifier: Modifier,
    isConnected: Boolean,
    onConnect: () -> Unit,
    playlists: List<SpotifyUserPlaylist>,
    loading: Boolean,
    errorMessage: String?,
    onSelectPlaylist: (SpotifyUserPlaylist) -> Unit,
    onCreatePlaylist: (String, String, Boolean, List<String>) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(20.dp)) {
        Text("Плейлисты", color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(playlists.size.toString() + " плейлистов", color = SpotifySubtle, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { showCreateDialog = true },
                enabled = isConnected && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                shape = CircleShape
            ) {
                Text("Создать плейлист")
            }
            if (!isConnected) {
                TextButton(onClick = onConnect) { Text("Подключить Spotify", color = SpotifyGreen) }
            }
        }
        errorMessage?.let { Text(it, color = Color(0xFFFF8C8C), fontSize = 12.sp) }
        if (loading) CircularProgressIndicator(color = SpotifyGreen, modifier = Modifier.padding(16.dp).size(22.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(playlists, key = { it.id }) { playlist ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { onSelectPlaylist(playlist) }.padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpotifyArtwork(playlist.artworkUrl, 56.dp, "Обложка плейлиста")
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(playlist.name, color = SpotifyText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(playlist.ownerName.orEmpty() + " · " + playlist.trackCount + " треков", color = SpotifySubtle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (playlists.isEmpty() && !loading) SpotifyEmptyLine("Доступных плейлистов нет.")
    }
    if (showCreateDialog) {
        SpotifyCreatePlaylistDialog(
            suggestedTrackUris = emptyList(),
            onDismiss = { showCreateDialog = false },
            onCreate = { name, description, isPublic, uris ->
                showCreateDialog = false
                onCreatePlaylist(name, description, isPublic, uris)
            }
        )
    }
}

@Composable
private fun SpotifyCollectionDetail(
    modifier: Modifier,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    tracks: List<SpotifyPlaylistTrack>,
    loading: Boolean,
    widthDp: Int,
    errorMessage: String?,
    onBack: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onPlayAll: () -> Unit
) {
    Column(modifier.fillMaxSize().padding(horizontal = if (widthDp >= 840) 28.dp else 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = SpotifySubtle) }
            Text("Назад", color = SpotifySubtle, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(vertical = 14.dp)) {
            SpotifyArtwork(artworkUrl, if (widthDp >= 840) 150.dp else 104.dp, "Обложка коллекции")
            Column(Modifier.weight(1f)) {
                Text(title, color = SpotifyText, fontSize = if (widthDp >= 840) 26.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = SpotifySubtle, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(tracks.size.toString() + " треков", color = SpotifySubtle, fontSize = 11.sp)
                Button(onClick = onPlayAll, enabled = tracks.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black), shape = CircleShape) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("Воспроизвести")
                }
            }
        }
        errorMessage?.let { Text(it, color = Color(0xFFFF8C8C), fontSize = 12.sp) }
        SpotifyTrackTableHeader(widthDp)
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(tracks, key = { _, track -> track.spotifyUri }) { index, track ->
                SpotifyTrackRow(index = index + 1, track = track, widthDp = widthDp) { onPlayTrack(track.spotifyUri) }
            }
        }
        if (loading) CircularProgressIndicator(color = SpotifyGreen, modifier = Modifier.padding(12.dp).size(22.dp))
        if (tracks.isEmpty() && !loading) SpotifyEmptyLine("В этой коллекции нет доступных треков.")
    }
}

@Composable
private fun SpotifySectionHeading(title: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = SpotifyText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(action, color = SpotifySubtle, fontSize = 11.sp) }
    }
}

@Composable
private fun SpotifyQuickTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    onClick: () -> Unit
) {
    Row(
        modifier.clip(RoundedCornerShape(5.dp)).background(SpotifyHover).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpotifyArtwork(artworkUrl, 62.dp, "Обложка")
        Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(title, color = SpotifyText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = SpotifySubtle, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SpotifyArtworkTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    onClick: () -> Unit
) {
    Column(modifier.clip(RoundedCornerShape(5.dp)).clickable(onClick = onClick).padding(5.dp)) {
        SpotifyArtwork(artworkUrl, Modifier.fillMaxWidth(), 1f, "Обложка")
        Spacer(Modifier.height(8.dp))
        Text(title, color = SpotifyText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = SpotifySubtle, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun SpotifyTrackTableHeader(widthDp: Int) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("#", color = SpotifySubtle, fontSize = 11.sp, modifier = Modifier.width(24.dp))
        Text("Название", color = SpotifySubtle, fontSize = 11.sp, modifier = Modifier.weight(1.7f))
        if (SpotifyShellLayoutPolicy.showsAlbumColumn(widthDp)) Text("Альбом", color = SpotifySubtle, fontSize = 11.sp, modifier = Modifier.weight(1f))
        if (SpotifyShellLayoutPolicy.showsDurationColumn(widthDp)) {
            Text("Длительность", color = SpotifySubtle, fontSize = 11.sp, modifier = Modifier.width(80.dp))
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(SpotifyLine))
}

@Composable
private fun SpotifyTrackRow(
    index: Int?,
    track: SpotifyPlaylistTrack,
    widthDp: Int,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (hovered) SpotifyHover else Color.Transparent)
            .hoverable(interaction)
            .clickable(enabled = track.isPlayable, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            if (hovered) {
                IconButton(onClick = onClick, enabled = track.isPlayable, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести ${track.title}", tint = SpotifyGreen, modifier = Modifier.size(18.dp))
                }
            } else {
                Text(index?.toString() ?: "♪", color = SpotifySubtle, fontSize = 11.sp)
            }
        }
        SpotifyArtwork(track.artworkUrl, 42.dp, "Обложка трека")
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1.7f)) {
            Text(track.title, color = SpotifyText, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artists, color = SpotifySubtle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (SpotifyShellLayoutPolicy.showsAlbumColumn(widthDp)) {
            Text(track.album, color = SpotifySubtle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        if (SpotifyShellLayoutPolicy.showsDurationColumn(widthDp)) {
            Text(SpotifyShellLayoutPolicy.formatDuration(track.durationMs), color = SpotifySubtle, fontSize = 10.sp, modifier = Modifier.width(80.dp))
        }
    }
}

@Composable
private fun SpotifyPlayerDock(
    playback: SpotifyRemotePlaybackState?,
    isConnected: Boolean,
    volumeError: String?,
    onConnect: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolume: (Int) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: (String) -> Unit,
    onOpenConnectDevices: () -> Unit
) {
    val track = playback?.track
    val hasPlayback = playback != null && (track != null || playback.device != null || playback.isPlaying)
    val duration = track?.durationMs ?: 0L
    val progress = SpotifyShellLayoutPolicy.clampProgress(playback?.progressMs ?: 0L, duration)
    val device = playback?.device
    var isScrubbing by remember(track?.spotifyUri) { mutableStateOf(false) }
    var scrubPosition by remember(track?.spotifyUri) { mutableFloatStateOf(progress.toFloat()) }
    var displayedProgress by remember(track?.spotifyUri) { mutableLongStateOf(progress) }
    var isVolumeScrubbing by remember(device?.id) { mutableStateOf(false) }
    var volumePosition by remember(device?.id) { mutableFloatStateOf((device?.volumePercent ?: 0).toFloat()) }

    LaunchedEffect(track?.spotifyUri, progress, playback?.isPlaying, isScrubbing) {
        displayedProgress = progress
        if (!isScrubbing && playback?.isPlaying == true && duration > 0L) {
            while (displayedProgress < duration) {
                delay(500L)
                displayedProgress = (displayedProgress + 500L).coerceAtMost(duration)
            }
        }
    }
    LaunchedEffect(track?.spotifyUri, progress) {
        if (!isScrubbing) scrubPosition = progress.toFloat()
    }
    LaunchedEffect(device?.id, device?.volumePercent) {
        if (!isVolumeScrubbing) volumePosition = (device?.volumePercent ?: 0).toFloat()
    }

    val shownPosition = if (isScrubbing) scrubPosition.toLong().coerceIn(0L, duration.coerceAtLeast(0L)) else displayedProgress
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 640

    Column(Modifier.fillMaxWidth().background(SpotifyRaised)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(SpotifyLine))
        if (compact) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpotifyArtwork(track?.artworkUrl, 42.dp, "Обложка текущего трека")
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            track?.title ?: if (playback?.isPlaying == true) "Воспроизводится другой тип контента" else if (isConnected) "Spotify не воспроизводит" else "Spotify не подключён",
                            color = SpotifyText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track?.artists ?: playback?.device?.name ?: "Подключи аккаунт или запусти Spotify на устройстве",
                            color = SpotifySubtle, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePlay, enabled = hasPlayback, modifier = Modifier.size(36.dp)) {
                        Icon(
                            if (playback?.isPlaying == true) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback?.isPlaying == true) "Пауза" else "Воспроизвести",
                            tint = if (hasPlayback) SpotifyText else SpotifySubtle
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onPrevious, enabled = hasPlayback, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = SpotifyText)
                    }
                    IconButton(onClick = onNext, enabled = hasPlayback, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = SpotifyText)
                    }
                    Text(SpotifyShellLayoutPolicy.formatDuration(shownPosition), color = SpotifySubtle, fontSize = 8.sp)
                    Slider(
                        value = shownPosition.toFloat(),
                        onValueChange = { isScrubbing = true; scrubPosition = it },
                        onValueChangeFinished = {
                            onSeek(scrubPosition.toLong().coerceIn(0L, duration.coerceAtLeast(0L)))
                            isScrubbing = false
                        },
                        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                        enabled = hasPlayback && duration > 0L,
                        modifier = Modifier.weight(1f).height(22.dp)
                    )
                    Text(SpotifyShellLayoutPolicy.formatDuration(duration), color = SpotifySubtle, fontSize = 8.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onShuffle(!(playback?.shuffleEnabled ?: false)) },
                        enabled = hasPlayback,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать", tint = if (playback?.shuffleEnabled == true) SpotifyGreen else SpotifySubtle, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = {
                            val next = when (playback?.repeatMode) {
                                "off" -> "context"
                                "context" -> "track"
                                else -> "off"
                            }
                            onRepeat(next)
                        },
                        enabled = hasPlayback,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Filled.Repeat, contentDescription = "Повтор", tint = if (playback?.repeatMode != "off") SpotifyGreen else SpotifySubtle, modifier = Modifier.size(16.dp))
                    }
                    Icon(Icons.Filled.VolumeDown, contentDescription = "Громкость", tint = SpotifySubtle, modifier = Modifier.size(16.dp))
                    Slider(
                        value = volumePosition.coerceIn(0f, 100f),
                        onValueChange = { isVolumeScrubbing = true; volumePosition = it },
                        onValueChangeFinished = {
                            onVolume(volumePosition.toInt().coerceIn(0, 100))
                            isVolumeScrubbing = false
                        },
                        valueRange = 0f..100f,
                        enabled = device?.volumePercent != null && volumeError == null,
                        modifier = Modifier.weight(1f).height(22.dp)
                    )
                    TextButton(onClick = onOpenConnectDevices) {
                        Text(if (isConnected) "Устройства" else "Войти", color = SpotifySubtle, fontSize = 9.sp)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(86.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.weight(1.05f), verticalAlignment = Alignment.CenterVertically) {
                    SpotifyArtwork(track?.artworkUrl, 54.dp, "Обложка текущего трека")
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track?.title ?: if (isConnected) "Spotify не воспроизводит" else "Spotify не подключён", color = SpotifyText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track?.artists ?: "Подключи аккаунт или запусти Spotify на устройстве", color = SpotifySubtle, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(Modifier.weight(1.5f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { onShuffle(!(playback?.shuffleEnabled ?: false)) }, enabled = hasPlayback, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать", tint = if (playback?.shuffleEnabled == true) SpotifyGreen else SpotifySubtle, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onPrevious, enabled = hasPlayback, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = SpotifyText)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (hasPlayback) SpotifyText else SpotifyHover,
                            modifier = Modifier.size(36.dp).clickable(enabled = hasPlayback, onClick = onTogglePlay)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(if (playback?.isPlaying == true) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (playback?.isPlaying == true) "Пауза" else "Воспроизвести", tint = if (hasPlayback) Color.Black else SpotifySubtle)
                            }
                        }
                        IconButton(onClick = onNext, enabled = hasPlayback, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = SpotifyText)
                        }
                        IconButton(
                            onClick = {
                                val next = when (playback?.repeatMode) {
                                    "off" -> "context"
                                    "context" -> "track"
                                    else -> "off"
                                }
                                onRepeat(next)
                            },
                            enabled = hasPlayback,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.Repeat, contentDescription = "Повтор", tint = if (playback?.repeatMode != "off") SpotifyGreen else SpotifySubtle, modifier = Modifier.size(17.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(SpotifyShellLayoutPolicy.formatDuration(shownPosition), color = SpotifySubtle, fontSize = 9.sp)
                        Slider(
                            value = shownPosition.toFloat(),
                            onValueChange = { isScrubbing = true; scrubPosition = it },
                            onValueChangeFinished = {
                                onSeek(scrubPosition.toLong().coerceIn(0L, duration.coerceAtLeast(0L)))
                                isScrubbing = false
                            },
                            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                            enabled = hasPlayback && duration > 0L,
                            modifier = Modifier.weight(1f).height(22.dp)
                        )
                        Text(SpotifyShellLayoutPolicy.formatDuration(duration), color = SpotifySubtle, fontSize = 9.sp)
                    }
                }
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                    Icon(Icons.Filled.VolumeDown, contentDescription = "Громкость", tint = SpotifySubtle, modifier = Modifier.size(18.dp))
                    Slider(
                        value = volumePosition.coerceIn(0f, 100f),
                        onValueChange = { isVolumeScrubbing = true; volumePosition = it },
                        onValueChangeFinished = {
                            onVolume(volumePosition.toInt().coerceIn(0, 100))
                            isVolumeScrubbing = false
                        },
                        valueRange = 0f..100f,
                        enabled = device?.volumePercent != null && volumeError == null,
                        modifier = Modifier.width(88.dp)
                    )
                    TextButton(onClick = onOpenConnectDevices) {
                        Text(if (isConnected) "Устройства" else "Войти", color = SpotifySubtle, fontSize = 10.sp)
                    }
                }
            }
        }
        if (volumeError != null) {
            Text(volumeError, color = SpotifySubtle, fontSize = 9.sp, modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
        }
    }
}

@Composable
private fun SpotifyLocalPlayerDock(
    playback: SpotifyLocalPlaybackUiState,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: (Int) -> Unit,
    onVolume: (Int) -> Unit
) {
    var seeking by remember(playback.title, playback.artist) { mutableStateOf(false) }
    var seekPosition by remember(playback.title, playback.artist) {
        mutableFloatStateOf(playback.positionMs.toFloat())
    }
    var volumeScrubbing by remember { mutableStateOf(false) }
    var volumePosition by remember(playback.volumePercent) {
        mutableFloatStateOf(playback.volumePercent.toFloat())
    }
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 640

    LaunchedEffect(playback.positionMs, seeking) {
        if (!seeking) seekPosition = playback.positionMs.toFloat()
    }
    LaunchedEffect(playback.volumePercent, volumeScrubbing) {
        if (!volumeScrubbing) volumePosition = playback.volumePercent.toFloat()
    }

    val progressSlider: @Composable (Modifier) -> Unit = { modifier ->
        Slider(
            value = seekPosition.coerceIn(0f, playback.durationMs.coerceAtLeast(1L).toFloat()),
            onValueChange = { seeking = true; seekPosition = it },
            onValueChangeFinished = {
                onSeek(seekPosition.toLong().coerceIn(0L, playback.durationMs.coerceAtLeast(0L)))
                seeking = false
            },
            valueRange = 0f..playback.durationMs.coerceAtLeast(1L).toFloat(),
            enabled = playback.durationMs > 0L,
            modifier = modifier.height(22.dp)
        )
    }
    val volumeSlider: @Composable (Modifier) -> Unit = { modifier ->
        Slider(
            value = volumePosition.coerceIn(0f, 100f),
            onValueChange = { volumeScrubbing = true; volumePosition = it },
            onValueChangeFinished = {
                onVolume(volumePosition.toInt().coerceIn(0, 100))
                volumeScrubbing = false
            },
            valueRange = 0f..100f,
            modifier = modifier.height(22.dp)
        )
    }
    val repeatNext = when (playback.repeatMode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }

    Column(Modifier.fillMaxWidth().background(SpotifyRaised)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(SpotifyLine))
        if (compact) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpotifyArtwork(playback.artworkUrl, 42.dp, "Обложка текущего трека")
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            playback.title,
                            color = SpotifyText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            playback.artist,
                            color = SpotifySubtle,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                        Icon(
                            if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Пауза" else "Продолжить",
                            tint = SpotifyText
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onShuffle(!playback.isShuffle) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = "Перемешать локальную очередь",
                            tint = if (playback.isShuffle) SpotifyGreen else SpotifySubtle,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = SpotifyText)
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = SpotifyText)
                    }
                    IconButton(onClick = { onRepeat(repeatNext) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Filled.Repeat,
                            contentDescription = "Режим повтора",
                            tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) SpotifyGreen else SpotifySubtle,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        SpotifyShellLayoutPolicy.formatDuration(seekPosition.toLong()),
                        color = SpotifySubtle,
                        fontSize = 8.sp
                    )
                    progressSlider(Modifier.weight(1f))
                    Text(
                        SpotifyShellLayoutPolicy.formatDuration(playback.durationMs),
                        color = SpotifySubtle,
                        fontSize = 8.sp
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Filled.VolumeDown, contentDescription = "Громкость", tint = SpotifySubtle, modifier = Modifier.size(15.dp))
                    volumeSlider(Modifier.width(70.dp))
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpotifyArtwork(playback.artworkUrl, 52.dp, "Обложка текущего трека")
                Column(Modifier.weight(1f)) {
                    Text(
                        playback.title,
                        color = SpotifyText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        playback.artist,
                        color = SpotifySubtle,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onShuffle(!playback.isShuffle) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "Перемешать локальную очередь",
                        tint = if (playback.isShuffle) SpotifyGreen else SpotifySubtle
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = SpotifyText)
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Пауза" else "Продолжить",
                        tint = SpotifyText
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = SpotifyText)
                }
                IconButton(onClick = { onRepeat(repeatNext) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.Repeat,
                        contentDescription = "Режим повтора",
                        tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) SpotifyGreen else SpotifySubtle
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    SpotifyShellLayoutPolicy.formatDuration(seekPosition.toLong()),
                    color = SpotifySubtle,
                    fontSize = 9.sp
                )
                progressSlider(Modifier.weight(1f))
                Text(
                    SpotifyShellLayoutPolicy.formatDuration(playback.durationMs),
                    color = SpotifySubtle,
                    fontSize = 9.sp
                )
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Filled.VolumeDown, contentDescription = "Громкость", tint = SpotifySubtle)
                volumeSlider(Modifier.width(104.dp))
            }
        }
    }
}

@Composable
private fun SpotifyArtwork(url: String?, size: androidx.compose.ui.unit.Dp, description: String) {
    SpotifyArtwork(url, Modifier.size(size), 1f, description)
}

@Composable
private fun SpotifyArtwork(url: String?, modifier: Modifier, aspect: Float, description: String) {
    Box(
        modifier.aspectRatio(aspect).clip(RoundedCornerShape(4.dp)).background(SpotifyHover),
        contentAlignment = Alignment.Center
    ) {
        val supportedArtworkUri = url?.let {
            it.startsWith("https://") ||
                it.startsWith("content://") ||
                it.startsWith("file://") ||
                it.startsWith("android.resource://")
        } == true
        if (supportedArtworkUri) {
            AsyncImage(model = url, contentDescription = description, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = SpotifySubtle.copy(alpha = 0.45f), modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SpotifyEmptyLine(text: String) {
    Text(text, color = SpotifySubtle, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
}

private fun SpotifySavedTrack.toSpotifyPlaylistTrack() = SpotifyPlaylistTrack(
    id = id,
    title = title,
    artists = artists,
    album = album,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    spotifyUri = spotifyUri,
    spotifyUrl = spotifyUrl,
    isPlayable = isPlayable
)


@Composable
private fun SpotifyTopTracksContent(
    modifier: Modifier,
    isConnected: Boolean,
    onConnect: () -> Unit,
    tracks: List<SpotifyPlaylistTrack>,
    loading: Boolean,
    errorMessage: String?,
    selectedRange: String,
    onLoadTopTracks: (String) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenSpotifyLink: (String) -> Unit,
    onCreatePlaylist: (String, String, Boolean, List<String>) -> Unit
) {
    var range by remember { mutableStateOf(selectedRange) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isConnected) {
        if (isConnected) onLoadTopTracks(range)
    }

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text("Твои Top Tracks", color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Музыка, которую ты чаще всего слушаешь в Spotify.", color = SpotifySubtle, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "short_term" to "4 недели",
                "medium_term" to "6 месяцев",
                "long_term" to "Долгий срок"
            ).forEach { (key, label) ->
                TextButton(
                    onClick = {
                        range = key
                        onLoadTopTracks(key)
                    },
                    enabled = isConnected && !loading
                ) {
                    Text(label, color = if (range == key) SpotifyGreen else SpotifySubtle, fontSize = 11.sp)
                }
            }
        }
        if (!isConnected) {
            SpotifyEmptyLine("Подключи Spotify, чтобы загрузить персональный рейтинг треков.")
            Button(
                onClick = onConnect,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                shape = CircleShape
            ) { Text("Подключить Spotify") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { onLoadTopTracks(range) },
                enabled = isConnected && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyHover, contentColor = SpotifyText),
                shape = CircleShape
            ) { Text("Обновить") }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { showCreateDialog = true },
                enabled = tracks.any { it.isPlayable } && isConnected && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                shape = CircleShape
            ) { Text("Создать плейлист из Top Tracks") }
            if (loading) {
                Spacer(Modifier.width(10.dp))
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SpotifyGreen, strokeWidth = 2.dp)
            }
        }
        errorMessage?.let { message ->
            Text(message, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
            if (isConnected && message.contains("переподключи", ignoreCase = true)) {
                TextButton(onClick = onConnect) {
                    Text("Обновить разрешения Spotify", color = SpotifyGreen)
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            itemsIndexed(tracks, key = { _, track -> track.spotifyUri }) { index, track ->
                SpotifyTrackRow(
                    index = index + 1,
                    track = track,
                    widthDp = LocalConfiguration.current.screenWidthDp,
                    onClick = { onPlayTrack(track.spotifyUri) }
                )
                track.spotifyUrl?.let { url ->
                    TextButton(onClick = { onOpenSpotifyLink(url) }) {
                        Text("Открыть в Spotify", color = SpotifyGreen, fontSize = 10.sp)
                    }
                }
            }
        }
        if (tracks.isEmpty() && !loading && errorMessage == null) {
            SpotifyEmptyLine("Spotify пока не вернул персональный список Top Tracks.")
        }
    }

    if (showCreateDialog) {
        SpotifyCreatePlaylistDialog(
            suggestedTrackUris = tracks.filter { it.isPlayable }.map { it.spotifyUri },
            onDismiss = { showCreateDialog = false },
            onCreate = { name, description, isPublic, uris ->
                showCreateDialog = false
                onCreatePlaylist(name, description, isPublic, uris)
            }
        )
    }
}

@Composable
private fun SpotifyCreatePlaylistDialog(
    suggestedTrackUris: List<String>,
    onDismiss: () -> Unit,
    onCreate: (String, String, Boolean, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(if (suggestedTrackUris.isEmpty()) "" else "Мои Top Tracks") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyRaised,
        title = { Text("Новый плейлист", color = SpotifyText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    singleLine = true,
                    label = { Text("Название") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SpotifyText,
                        unfocusedTextColor = SpotifyText,
                        focusedBorderColor = SpotifyGreen,
                        unfocusedBorderColor = SpotifyLine,
                        cursorColor = SpotifyGreen
                    )
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("Описание") },
                    minLines = 2,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SpotifyText,
                        unfocusedTextColor = SpotifyText,
                        focusedBorderColor = SpotifyGreen,
                        unfocusedBorderColor = SpotifyLine,
                        cursorColor = SpotifyGreen
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPublic, onCheckedChange = { isPublic = it })
                    Text(if (isPublic) "Публичный плейлист" else "Приватный плейлист", color = SpotifySubtle, fontSize = 12.sp)
                }
                if (suggestedTrackUris.isNotEmpty()) {
                    Text("После создания будет добавлено треков: ${suggestedTrackUris.size}", color = SpotifySubtle, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name.trim(), description.trim(), isPublic, suggestedTrackUris) },
                enabled = name.isNotBlank()
            ) { Text("Создать", color = SpotifyGreen) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = SpotifySubtle) }
        }
    )
}

@Composable
private fun SpotifyEmbedContent(modifier: Modifier) {
    var sourceLink by remember { mutableStateOf("") }
    var embedUrl by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webView?.let { view ->
                view.stopLoading()
                view.loadUrl("about:blank")
                view.destroy()
            }
            webView = null
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text("Spotify Embed", color = SpotifyText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "Вставь официальную ссылку Spotify на трек, альбом, плейлист или исполнителя.",
            color = SpotifySubtle,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = sourceLink,
            onValueChange = { sourceLink = it; validationError = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("https://open.spotify.com/track/…", color = SpotifySubtle) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SpotifyText,
                unfocusedTextColor = SpotifyText,
                focusedBorderColor = SpotifyGreen,
                unfocusedBorderColor = SpotifyLine,
                cursorColor = SpotifyGreen,
                focusedContainerColor = SpotifyRaised,
                unfocusedContainerColor = SpotifyRaised
            )
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                embedUrl = spotifyEmbedUrlFromLink(sourceLink)
                validationError = if (embedUrl == null) {
                    "Нужна корректная HTTPS-ссылка или Spotify URI поддерживаемого типа."
                } else null
            },
            enabled = sourceLink.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
            shape = CircleShape
        ) { Text("Показать Embed") }
        validationError?.let {
            Text(it, color = Color(0xFFFFB4AB), fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
        embedUrl?.let { url ->
            Text("Официальный плеер Spotify", color = SpotifySubtle, fontSize = 10.sp, modifier = Modifier.padding(vertical = 8.dp))
            AndroidView(
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val uri = request.url
                                if (uri.scheme == "https" && uri.host == "open.spotify.com") return false
                                if (uri.scheme == "spotify" || uri.scheme == "market") {
                                    runCatching { viewContext.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                }
                                return true
                            }
                        }
                    }.also { webView = it }
                },
                update = { view ->
                    if (view.tag != url) {
                        view.tag = url
                        view.loadUrl(url)
                    }
                },
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp))
            )
        }
    }
}

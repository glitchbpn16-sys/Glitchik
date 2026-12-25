package com.glitchik.app

import android.Manifest
import android.app.DownloadManager
import android.content.ContentUris
import android.content.pm.PackageManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.provider.OpenableColumns
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import coil3.compose.AsyncImage
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.playlists.LocalPlaylistStore
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.playlists.StoredPlaylistTrack
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.equalizer.EqualizerSettingsStore
import com.glitchik.app.equalizer.EqualizerUiState
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executor
import kotlin.math.roundToInt
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.media.MediaScannerConnection
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.input.pointer.pointerInput
import com.glitchik.app.connect.ConnectLanService
import com.glitchik.app.connect.ConnectMessage
import com.glitchik.app.connect.ConnectPeer
import com.glitchik.app.connect.ConnectQueueItem
import com.glitchik.app.design.DesignPresetCodec
import com.glitchik.app.design.DesignSettingsSnapshot
import com.glitchik.app.design.PlayerControlShape
import com.glitchik.app.design.PlayerProgressStyle
import com.glitchik.app.design.PlayerStyle
import com.glitchik.app.download.Id3Tagger
import com.glitchik.app.favorites.FavoriteStore
import com.glitchik.app.favorites.FavoriteTrack
import com.glitchik.app.lyrics.LyricsApi
import com.glitchik.app.lyrics.LyricsResult
import com.glitchik.app.lyrics.LrcParser
import com.glitchik.app.mascot.MascotBrain
import com.glitchik.app.mascot.MascotEvent
import com.glitchik.app.mascot.MascotMood
import com.glitchik.app.search.SearchHistoryStore
import com.glitchik.app.search.SearchIntelligence
import com.glitchik.app.search.SearchableTrack
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.graphics.vector.ImageVector
import com.glitchik.extractors.AudiusExtractor
import com.glitchik.extractors.ExtractorPlaylist
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

private data class TrackEntry(
    val uri: Uri,
    val title: String,
    val artist: String = "Локальный файл",
    val album: String? = null,
    val artworkUri: Uri? = null,
    val sourceId: String? = null,
    val playbackMimeType: String? = null
) {
    fun toMediaItem(): MediaItem {
        val builder = MediaItem.Builder()
            .setMediaId(sourceId ?: uri.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artworkUri)
                    .build()
            )
        playbackMimeType?.let(builder::setMimeType)
        return builder.build()
    }
}

private enum class VisualPreset(val title: String, val description: String) {
    LIQUID_GLASS(
        title = "Liquid Glass",
        description = "Светопреломление, стеклянные слои и мягкая глубина"
    ),
    MATERIAL3_EXPRESSIVE(
        title = "Material 3 Expressive",
        description = "Пружинящие переходы, адаптивные формы и выразительная геометрия"
    )
}

// These are independent design tokens, not copies of any third-party service interface.
private enum class AccentChoice(val title: String, val primary: Color, val secondary: Color) {
    ROSE("Розовый", Color(0xFFFF9BC5), Color(0xFF9CE9DC)),
    VIOLET("Фиолетовый", Color(0xFFC3A5FF), Color(0xFF8DD8E8)),
    MINT("Мятный", Color(0xFF80D9BC), Color(0xFFB9D9FF)),
    AMBER("Янтарный", Color(0xFFFFBD72), Color(0xFFFF8FB0)),
    BLUE("Синий", Color(0xFF8DBBFF), Color(0xFFB7A2FF))
}

private enum class SurfaceTreatment(val title: String) {
    GLASS("Стекло"),
    SOFT("Мягкая матовая"),
    SOLID("Плотная")
}

private enum class MiniPlayerPlacement(val title: String, val description: String) {
    TOP("Сверху", "Под шапкой приложения"),
    BOTTOM("Снизу", "Над нижней навигацией"),
    LEFT("Слева", "Узкая боковая панель"),
    RIGHT("Справа", "Узкая боковая панель")
}

private data class GlitchPalette(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val coverStart: Color,
    val coverMiddle: Color,
    val coverEnd: Color,
    val nav: Color
)

private fun paletteFor(preset: VisualPreset) = when (preset) {
    VisualPreset.LIQUID_GLASS -> GlitchPalette(
        backgroundTop = Color(0xFF171A2A),
        backgroundBottom = Color(0xFF080A11),
        surface = Color(0x18FFFFFF),
        surfaceStrong = Color(0x25FFFFFF),
        primary = Color(0xFFFF9BC5),
        onPrimary = Color(0xFF28131F),
        secondary = Color(0xFF9CE9DC),
        text = Color(0xFFF8F5FC),
        muted = Color(0xFFBEB9CB),
        border = Color(0x35FFFFFF),
        coverStart = Color(0xFF794C79),
        coverMiddle = Color(0xFF356C78),
        coverEnd = Color(0xFF292D50),
        nav = Color(0xD910121B)
    )
    VisualPreset.MATERIAL3_EXPRESSIVE -> GlitchPalette(
        backgroundTop = Color(0xFF211A34),
        backgroundBottom = Color(0xFF100F1B),
        surface = Color(0xFF29243B),
        surfaceStrong = Color(0xFF342C4B),
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF2D1B4B),
        secondary = Color(0xFFB5E7C8),
        text = Color(0xFFF7F1FF),
        muted = Color(0xFFC4B9D8),
        border = Color(0xFF514568),
        coverStart = Color(0xFF8058B5),
        coverMiddle = Color(0xFF486C9C),
        coverEnd = Color(0xFF3E8D83),
        nav = Color(0xFF241F34)
    )
}

private fun applyDesignTokens(
    base: GlitchPalette,
    accent: AccentChoice,
    surfaceTreatment: SurfaceTreatment,
    surfaceAlphaFactor: Float = 1f
): GlitchPalette {
    fun scaled(color: Color, factor: Float): Color =
        color.copy(alpha = (color.alpha * factor).coerceIn(0.02f, 0.97f))
    val rawSurfaces = when (surfaceTreatment) {
        SurfaceTreatment.GLASS -> Triple(
            Color.White.copy(alpha = 0.075f),
            Color.White.copy(alpha = 0.15f),
            Color.White.copy(alpha = 0.23f)
        )
        SurfaceTreatment.SOFT -> Triple(
            base.surfaceStrong.copy(alpha = 0.62f),
            base.surfaceStrong.copy(alpha = 0.84f),
            base.border.copy(alpha = 0.65f)
        )
        SurfaceTreatment.SOLID -> Triple(
            base.surfaceStrong.copy(alpha = 0.96f),
            base.surfaceStrong,
            base.border.copy(alpha = 0.95f)
        )
    }
    val surfaces = Triple(
        scaled(rawSurfaces.first, surfaceAlphaFactor),
        scaled(rawSurfaces.second, surfaceAlphaFactor),
        scaled(rawSurfaces.third, surfaceAlphaFactor)
    )
    return base.copy(
        primary = accent.primary,
        secondary = accent.secondary,
        surface = surfaces.first,
        surfaceStrong = surfaces.second,
        border = surfaces.third,
        coverStart = accent.primary.copy(alpha = 0.82f),
        coverMiddle = accent.secondary.copy(alpha = 0.72f)
    )
}

private enum class AppTab(val title: String) {
    HOME("Главная"),
    NOW_PLAYING("Сейчас играет"),
    SEARCH("Поиск"),
    LIBRARY("Медиатека"),
    QUEUE("Очередь"),
    SETTINGS("Настройки"),
    EQUALIZER("Эквалайзер"),
    CONNECT("Connect")
}

private enum class LibrarySection {
    TRACKS, PLAYLISTS, HISTORY, FAVORITES
}

class MainActivity : ComponentActivity() {
    private val controllerState = mutableStateOf<MediaController?>(null)
    private val queueState = mutableStateOf<List<TrackEntry>>(emptyList())
    private val libraryState = mutableStateOf<List<TrackEntry>>(emptyList())
    private val playlistsState = mutableStateOf<List<StoredPlaylist>>(emptyList())
    private val historyState = mutableStateOf<List<PlayedTrack>>(emptyList())
    private val onlineSearchState = mutableStateOf(OnlineSearchState())
    private val youtubeApiKeyState = mutableStateOf("")
    private val soundCloudGatewayUrlState = mutableStateOf("")
    private val onlineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var spotifyOAuthClient: com.glitchik.app.integration.SpotifyOAuthClient
    private lateinit var playlistStore: LocalPlaylistStore
    private lateinit var historyStore: ListeningHistoryStore
    private lateinit var equalizerSettingsStore: EqualizerSettingsStore
    private val equalizerUiState = mutableStateOf(EqualizerUiState())
    private val equalizerPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runOnUiThread { refreshEqualizerUiState() }
    }
    private val visualPresetState = mutableStateOf(VisualPreset.MATERIAL3_EXPRESSIVE)
    private val accentChoiceState = mutableStateOf(AccentChoice.ROSE)
    private val surfaceTreatmentState = mutableStateOf(SurfaceTreatment.SOFT)
    private val miniPlayerPlacementState = mutableStateOf(MiniPlayerPlacement.BOTTOM)
    private val playerStyleState = mutableStateOf(PlayerStyle.LIQUID_WAVE)
    private val cornerFactorState = mutableFloatStateOf(1f)
    private val surfaceAlphaState = mutableFloatStateOf(1f)
    private val mascotEnabledState = mutableStateOf(true)
    private val mascotVolumeState = mutableFloatStateOf(0.9f)
    private val mascotChattinessState = mutableFloatStateOf(0.6f)
    private val favoritesState = mutableStateOf<List<FavoriteTrack>>(emptyList())
    private val searchHistoryState = mutableStateOf<List<String>>(emptyList())
    private val audiusTrendingState = mutableStateOf<List<OnlineCatalogItem>>(emptyList())
    private val audiusLegendsState = mutableStateOf<List<OnlineCatalogItem>>(emptyList())
    private val audiusPlaylistsState = mutableStateOf<List<ExtractorPlaylist>>(emptyList())
    private val connectPeersState = mutableStateOf<List<ConnectPeer>>(emptyList())
    private val connectStatusState = mutableStateOf("Connect не запущен")
    private val connectHostingState = mutableStateOf(false)
    private val connectPinState = mutableStateOf("")
    private val connectPairedState = mutableStateOf(false)
    private val connectRemoteState = mutableStateOf("")
    private var lastDesignSnapshotAtMs = 0L
    private lateinit var favoriteStore: FavoriteStore
    private lateinit var searchHistoryStore: SearchHistoryStore
    private lateinit var connectService: ConnectLanService
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingTracks: List<TrackEntry> = emptyList()
    private var mascotTts: TextToSpeech? = null
    private var libraryScanThread: Thread? = null

    private val requestAudioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scanLocalAudio()
        else Toast.makeText(this, "Разрешение на доступ к музыке не выдано", Toast.LENGTH_LONG).show()
    }

    private val openAudio = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) addTracks(uris.map(::trackFromUri))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playlistStore = LocalPlaylistStore(applicationContext)
        spotifyOAuthClient = com.glitchik.app.integration.SpotifyOAuthClient(applicationContext)
        playlistsState.value = playlistStore.loadAll()
        historyStore = ListeningHistoryStore(applicationContext)
        refreshListeningHistory()
        equalizerSettingsStore = EqualizerSettingsStore(applicationContext)
        equalizerUiState.value = equalizerSettingsStore.readUiState()
        favoriteStore = FavoriteStore(applicationContext)
        favoritesState.value = favoriteStore.loadAll()
        searchHistoryStore = SearchHistoryStore(applicationContext)
        searchHistoryState.value = searchHistoryStore.load()
        connectService = ConnectLanService(
            context = applicationContext,
            deviceName = connectDeviceName(),
            onPeersChanged = { peers -> connectPeersState.value = peers },
            onStatus = { message -> connectStatusState.value = message },
            onMessage = { message -> applyConnectMessage(message) },
            onPairedChanged = { paired ->
                connectPairedState.value = paired
                if (!paired) connectRemoteState.value = ""
            }
        )
        loadAudiusTrending()
        loadAudiusLegends()
        loadAudiusPlaylists()
        equalizerSettingsStore.preferences.registerOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        mascotTts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                mascotTts?.language = Locale("ru", "RU")
            }
        }
        val savedPreset = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .getString("visual_preset", VisualPreset.MATERIAL3_EXPRESSIVE.name)
        visualPresetState.value = VisualPreset.entries.firstOrNull { it.name == savedPreset }
            ?: VisualPreset.MATERIAL3_EXPRESSIVE
        val prefs = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
        youtubeApiKeyState.value = prefs.getString("youtube_data_api_key", "").orEmpty()
        soundCloudGatewayUrlState.value = prefs.getString("soundcloud_gateway_url", "").orEmpty()
        accentChoiceState.value = AccentChoice.entries.firstOrNull {
            it.name == prefs.getString("accent_choice", AccentChoice.ROSE.name)
        } ?: AccentChoice.ROSE
        surfaceTreatmentState.value = SurfaceTreatment.entries.firstOrNull {
            it.name == prefs.getString("surface_treatment", SurfaceTreatment.SOFT.name)
        } ?: SurfaceTreatment.SOFT
        miniPlayerPlacementState.value = MiniPlayerPlacement.entries.firstOrNull {
            it.name == prefs.getString("mini_player_placement", MiniPlayerPlacement.BOTTOM.name)
        } ?: MiniPlayerPlacement.BOTTOM
        playerStyleState.value = PlayerStyle.entries.firstOrNull {
            it.name == prefs.getString("player_style", PlayerStyle.LIQUID_WAVE.name)
        } ?: PlayerStyle.LIQUID_WAVE
        cornerFactorState.floatValue = prefs.getFloat("corner_factor", 1f).coerceIn(0.4f, 2f)
        surfaceAlphaState.floatValue = prefs.getFloat("surface_alpha", 1f).coerceIn(0.2f, 2f)
        mascotEnabledState.value = prefs.getBoolean("mascot_enabled", true)
        mascotVolumeState.floatValue = prefs.getFloat("mascot_volume", 0.9f).coerceIn(0f, 1f)
        mascotChattinessState.floatValue = prefs.getFloat("mascot_chattiness", 0.6f).coerceIn(0f, 1f)

        setContent {
            GlitchikApp(
                player = controllerState.value,
                queue = queueState.value,
                library = libraryState.value,
                playlists = playlistsState.value,
                listeningHistory = historyState.value,
                onlineSearch = onlineSearchState.value,
                youtubeApiKey = youtubeApiKeyState.value,
                soundCloudGatewayUrl = soundCloudGatewayUrlState.value,
                visualPreset = visualPresetState.value,
                accentChoice = accentChoiceState.value,
                surfaceTreatment = surfaceTreatmentState.value,
                miniPlayerPlacement = miniPlayerPlacementState.value,
                playerStyle = playerStyleState.value,
                cornerFactor = cornerFactorState.floatValue,
                surfaceAlpha = surfaceAlphaState.floatValue,
                mascotEnabled = mascotEnabledState.value,
                mascotVolume = mascotVolumeState.floatValue,
                mascotChattiness = mascotChattinessState.floatValue,
                favorites = favoritesState.value,
                searchHistory = searchHistoryState.value,
                audiusTrending = audiusTrendingState.value,
                audiusLegends = audiusLegendsState.value,
                audiusPlaylists = audiusPlaylistsState.value,
                onPlayAudiusQueue = { items, start -> playAudiusItems(items, start) },
                onOpenAudiusPlaylist = { playlist -> playAudiusPlaylist(playlist) },
                connectPeers = connectPeersState.value,
                connectStatus = connectStatusState.value,
                connectHosting = connectHostingState.value,
                connectPin = connectPinState.value,
                connectPaired = connectPairedState.value,
                connectRemoteState = connectRemoteState.value,
                onVisualPresetChange = ::saveVisualPreset,
                onAccentChoiceChange = ::saveAccentChoice,
                onSurfaceTreatmentChange = ::saveSurfaceTreatment,
                onMiniPlayerPlacementChange = ::saveMiniPlayerPlacement,
                onPlayerStyleChange = ::savePlayerStyle,
                onCornerFactorChange = ::saveCornerFactor,
                onSurfaceAlphaChange = ::saveSurfaceAlpha,
                onMascotEnabledChange = ::saveMascotEnabled,
                onMascotVolumeChange = ::saveMascotVolume,
                onMascotChattinessChange = ::saveMascotChattiness,
                onResetDesign = ::resetDesignSettings,
                onUndoDesign = ::undoDesignSettings,
                onExportDesign = ::exportDesignPreset,
                onImportDesign = ::importDesignPreset,
                onToggleFavoriteCurrent = ::toggleCurrentFavorite,
                onPlayFavorite = ::playFavoriteTrack,
                onDownloadCatalogItem = ::downloadAudiusItem,
                onDownloadUrl = ::downloadAuthorizedMedia,
                onSaveOnlineSettings = ::saveOnlineSettings,
                onSearchOnline = ::searchOnline,
                onPlayCatalogItem = ::playCatalogItem,
                onOpenProviderLink = ::openProviderLink,
                onPickAudio = { openAudio.launch(arrayOf("audio/*")) },
                onPlayQueueItem = ::playQueueItem,
                onPlayLibraryItem = ::playLibraryItem,
                onCreatePlaylist = ::createPlaylistFromQueue,
                onPlayPlaylist = ::playSavedPlaylist,
                onAddQueueToPlaylist = ::addQueueToPlaylist,
                onDeletePlaylist = ::deletePlaylist,
                onPlayHistoryItem = ::playHistoryItem,
                onClearHistory = ::clearListeningHistory,
                equalizerUiState = equalizerUiState.value,
                onEqualizerEnabledChange = ::setEqualizerEnabled,
                onEqualizerBandLevelChange = ::setEqualizerBandLevel,
                onRecordPlayback = ::recordPlaybackHistory,
                onScanLibrary = ::requestLibraryScan,
                onAddAudio = { openAudio.launch(arrayOf("audio/*")) },
                onClearQueue = ::clearQueue,
                onOpenYoutubeSearch = ::openYoutubeSearch,
                onMascotSpeak = { speakMascotEvent(MascotEvent.TAP) },
                onMascotEvent = ::speakMascotEvent,
                onPlaySingleTrack = ::playSingleTrack,
                onConnectHostingChange = ::setConnectHosting,
                onConnectToPeer = ::connectToPeer,
                onConnectSend = ::sendConnectMessage,
                onConnectDisconnect = ::disconnectConnect
            )
        }
    }

    override fun onStart() {
        super.onStart()
        refreshListeningHistory()
        connectController()
        if (hasAudioPermission()) scanLocalAudio()
    }

    override fun onDestroy() {
        libraryScanThread?.interrupt()
        libraryScanThread = null
        if (::connectService.isInitialized) connectService.shutdown()
        onlineScope.cancel()
        mascotTts?.stop()
        mascotTts?.shutdown()
        mascotTts = null
        equalizerSettingsStore.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        super.onDestroy()
    }

    /**
     * Блобби speaks through Android TextToSpeech (no bundled voice files).
     * Volume comes from the Design Studio mascot slider and is passed per
     * utterance; chattiness gates how often he comments on his own.
     * Tap/greeting always answer when the mascot voice is enabled.
     */
    private fun speakMascotEvent(event: MascotEvent) {
        if (!mascotEnabledState.value) return
        val seed = (System.nanoTime() and 0x7FFFFFFFL).toInt()
        if (!MascotBrain.shouldSpeak(event, mascotChattinessState.floatValue, seed)) return
        val tts = mascotTts ?: return
        val phrase = MascotBrain.phrase(event, seed)
        tts.setPitch(if (event == MascotEvent.PLAY || event == MascotEvent.DOWNLOAD_DONE) 1.62f else 1.5f)
        tts.setSpeechRate(1.02f)
        val params = android.os.Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, mascotVolumeState.floatValue.coerceIn(0f, 1f))
        }
        tts.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, "blobby-$event")
    }

    private fun currentDesignSnapshot(): DesignSettingsSnapshot = DesignSettingsSnapshot(
        visualPreset = visualPresetState.value.name,
        accent = accentChoiceState.value.name,
        surface = surfaceTreatmentState.value.name,
        miniPlacement = miniPlayerPlacementState.value.name,
        playerStyle = playerStyleState.value.name,
        cornerFactor = cornerFactorState.floatValue,
        surfaceAlpha = surfaceAlphaState.floatValue,
        mascotEnabled = mascotEnabledState.value,
        mascotVolume = mascotVolumeState.floatValue,
        mascotChattiness = mascotChattinessState.floatValue
    )

    private fun defaultDesignSnapshot(): DesignSettingsSnapshot = DesignSettingsSnapshot(
        visualPreset = VisualPreset.MATERIAL3_EXPRESSIVE.name,
        accent = AccentChoice.ROSE.name,
        surface = SurfaceTreatment.SOFT.name,
        miniPlacement = MiniPlayerPlacement.BOTTOM.name,
        playerStyle = PlayerStyle.GLITCHIK.name,
        cornerFactor = 1f,
        surfaceAlpha = 1f,
        mascotEnabled = true,
        mascotVolume = 0.9f,
        mascotChattiness = 0.6f
    )

    /** Records the pre-change design for the Studio undo button (throttled for sliders). */
    private fun snapshotDesignForUndo() {
        val now = System.currentTimeMillis()
        if (now - lastDesignSnapshotAtMs < 1_200L) return
        lastDesignSnapshotAtMs = now
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putString("design_undo_snapshot", DesignPresetCodec.encode(currentDesignSnapshot()))
            .apply()
    }

    private fun applyDesignSnapshot(snapshot: DesignSettingsSnapshot, persist: Boolean = true) {
        visualPresetState.value = VisualPreset.entries.firstOrNull { it.name == snapshot.visualPreset }
            ?: VisualPreset.MATERIAL3_EXPRESSIVE
        accentChoiceState.value = AccentChoice.entries.firstOrNull { it.name == snapshot.accent }
            ?: AccentChoice.ROSE
        surfaceTreatmentState.value = SurfaceTreatment.entries.firstOrNull { it.name == snapshot.surface }
            ?: SurfaceTreatment.SOFT
        miniPlayerPlacementState.value = MiniPlayerPlacement.entries.firstOrNull { it.name == snapshot.miniPlacement }
            ?: MiniPlayerPlacement.BOTTOM
        playerStyleState.value = PlayerStyle.entries.firstOrNull { it.name == snapshot.playerStyle }
            ?: PlayerStyle.LIQUID_WAVE
        cornerFactorState.floatValue = snapshot.cornerFactor.coerceIn(0.4f, 2f)
        surfaceAlphaState.floatValue = snapshot.surfaceAlpha.coerceIn(0.2f, 2f)
        mascotEnabledState.value = snapshot.mascotEnabled
        mascotVolumeState.floatValue = snapshot.mascotVolume.coerceIn(0f, 1f)
        mascotChattinessState.floatValue = snapshot.mascotChattiness.coerceIn(0f, 1f)
        if (persist) {
            getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
                .putString("visual_preset", visualPresetState.value.name)
                .putString("accent_choice", accentChoiceState.value.name)
                .putString("surface_treatment", surfaceTreatmentState.value.name)
                .putString("mini_player_placement", miniPlayerPlacementState.value.name)
                .putString("player_style", playerStyleState.value.name)
                .putFloat("corner_factor", cornerFactorState.floatValue)
                .putFloat("surface_alpha", surfaceAlphaState.floatValue)
                .putBoolean("mascot_enabled", mascotEnabledState.value)
                .putFloat("mascot_volume", mascotVolumeState.floatValue)
                .putFloat("mascot_chattiness", mascotChattinessState.floatValue)
                .apply()
        }
    }

    private fun savePlayerStyle(style: PlayerStyle) {
        snapshotDesignForUndo()
        playerStyleState.value = style
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putString("player_style", style.name).apply()
    }

    private fun saveCornerFactor(value: Float) {
        snapshotDesignForUndo()
        cornerFactorState.floatValue = value.coerceIn(0.4f, 2f)
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putFloat("corner_factor", cornerFactorState.floatValue).apply()
    }

    private fun saveSurfaceAlpha(value: Float) {
        snapshotDesignForUndo()
        surfaceAlphaState.floatValue = value.coerceIn(0.2f, 2f)
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putFloat("surface_alpha", surfaceAlphaState.floatValue).apply()
    }

    private fun saveMascotEnabled(enabled: Boolean) {
        snapshotDesignForUndo()
        mascotEnabledState.value = enabled
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putBoolean("mascot_enabled", enabled).apply()
        if (enabled) speakMascotEvent(MascotEvent.GREETING)
    }

    private fun saveMascotVolume(value: Float) {
        snapshotDesignForUndo()
        mascotVolumeState.floatValue = value.coerceIn(0f, 1f)
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putFloat("mascot_volume", mascotVolumeState.floatValue).apply()
    }

    private fun saveMascotChattiness(value: Float) {
        snapshotDesignForUndo()
        mascotChattinessState.floatValue = value.coerceIn(0f, 1f)
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putFloat("mascot_chattiness", mascotChattinessState.floatValue).apply()
    }

    private fun resetDesignSettings() {
        snapshotDesignForUndo()
        applyDesignSnapshot(defaultDesignSnapshot())
        Toast.makeText(this, "Дизайн сброшен к значениям по умолчанию", Toast.LENGTH_SHORT).show()
    }

    private fun undoDesignSettings() {
        val snapshotText = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .getString("design_undo_snapshot", null)
        if (snapshotText.isNullOrBlank()) {
            Toast.makeText(this, "Нечего отменять", Toast.LENGTH_SHORT).show()
            return
        }
        val restored = DesignPresetCodec.snapshotFrom(
            DesignPresetCodec.decode(snapshotText),
            defaultDesignSnapshot()
        )
        applyDesignSnapshot(restored)
        Toast.makeText(this, "Дизайн откачен на шаг назад", Toast.LENGTH_SHORT).show()
    }

    private fun exportDesignPreset(): String = DesignPresetCodec.encode(currentDesignSnapshot())

    private fun importDesignPreset(encoded: String): Boolean {
        val decoded = DesignPresetCodec.decode(encoded)
        if (decoded.isEmpty()) return false
        snapshotDesignForUndo()
        applyDesignSnapshot(DesignPresetCodec.snapshotFrom(decoded, currentDesignSnapshot()))
        return true
    }

    private fun loadAudiusTrending() {
        onlineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    AudiusExtractor().trendingTracks(limit = 24).map { track -> track.toCatalogItem() }
                }
            }.onSuccess { items -> audiusTrendingState.value = items }
                .onFailure { /* Home section simply stays hidden offline. */ }
        }
    }

    private fun loadAudiusLegends() {
        onlineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    AudiusExtractor().trendingTracks(limit = 20, time = "allTime").map { track -> track.toCatalogItem() }
                }
            }.onSuccess { items -> audiusLegendsState.value = items }
                .onFailure { /* Section simply stays hidden offline. */ }
        }
    }

    private fun loadAudiusPlaylists() {
        onlineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { AudiusExtractor().trendingPlaylists(limit = 12) }
            }.onSuccess { playlists -> audiusPlaylistsState.value = playlists }
                .onFailure { /* Section simply stays hidden offline. */ }
        }
    }

    private fun connectDeviceName(): String {
        val model = Build.MODEL?.trim().orEmpty()
        return if (model.isBlank()) "Glitchik" else "Glitchik · $model"
    }

    private fun setConnectHosting(enabled: Boolean) {
        if (!::connectService.isInitialized) return
        if (enabled) {
            val pin = com.glitchik.app.connect.ConnectCrypto.newPairCode()
            connectPinState.value = pin
            connectService.startDiscovery()
            connectService.startHosting(pin)
            connectHostingState.value = true
        } else {
            connectService.stopHosting()
            connectHostingState.value = false
            connectPinState.value = ""
        }
    }

    private fun connectToPeer(peer: ConnectPeer, pin: String) {
        if (!::connectService.isInitialized) return
        connectService.startDiscovery()
        connectStatusState.value = "Подключаюсь к ${peer.name}…"
        connectService.connectTo(peer, pin.trim()) { success, message ->
            connectStatusState.value = if (success) "Сопряжено с ${peer.name}" else message
            if (!success) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun sendConnectMessage(message: ConnectMessage) {
        if (!::connectService.isInitialized) return
        connectService.send(message)
    }

    private fun disconnectConnect() {
        if (!::connectService.isInitialized) return
        connectService.disconnectSession()
        connectStatusState.value = "Сопряжение разорвано."
    }

    private fun applyConnectMessage(message: ConnectMessage) {
        val controller = controllerState.value ?: run {
            connectStatusState.value = "Плеер ещё подключается, команду от другого устройства применить нельзя."
            return
        }
        when (message) {
            is ConnectMessage.PlayTrack -> {
                val track = TrackEntry(
                    uri = Uri.parse(message.uri),
                    title = message.title,
                    artist = message.artist,
                    artworkUri = message.artworkUrl?.let { runCatching { Uri.parse(it) }.getOrNull() }
                )
                queueState.value = listOf(track)
                controller.setMediaItems(listOf(track.toMediaItem()), 0, message.positionMs.coerceAtLeast(0L))
                controller.prepare()
                if (message.autoplay) controller.play()
                connectStatusState.value = "Получен трек: ${message.title}"
            }
            is ConnectMessage.SetQueue -> {
                val tracks = message.items.mapNotNull { item ->
                    runCatching {
                        TrackEntry(
                            uri = Uri.parse(item.uri),
                            title = item.title,
                            artist = item.artist,
                            artworkUri = item.artworkUrl?.let { runCatching { Uri.parse(it) }.getOrNull() }
                        )
                    }.getOrNull()
                }
                if (tracks.isEmpty()) {
                    connectStatusState.value = "Другое устройство прислало пустую очередь."
                    return
                }
                queueState.value = tracks
                controller.setMediaItems(tracks.map(TrackEntry::toMediaItem), 0, 0L)
                controller.prepare()
                if (message.autoplay) controller.play()
                connectStatusState.value = "Получена очередь: ${tracks.size} трек(ов)."
            }
            is ConnectMessage.Control -> when (message.action) {
                "play" -> controller.play()
                "pause" -> controller.pause()
                "next" -> controller.seekToNextMediaItem()
                "previous" -> controller.seekToPreviousMediaItem()
                "seek" -> controller.seekTo(message.positionMs.coerceAtLeast(0L))
                "stop" -> controller.pause()
            }
            is ConnectMessage.State -> {
                connectRemoteState.value =
                    "${message.title} — ${message.artist} · " +
                        (if (message.isPlaying) "играет" else "пауза") +
                        " · ${formatTime(message.positionMs.toFloat())} / ${formatTime(message.durationMs.toFloat())}"
            }
            is ConnectMessage.Ping, is ConnectMessage.Pong -> Unit
        }
    }

    private fun playSingleTrack(track: TrackEntry) {
        val controller = controllerState.value ?: run {
            pendingTracks = listOf(track)
            return
        }
        queueState.value = listOf(track)
        controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
        controller.prepare()
        controller.play()
    }

    private fun currentTrackEntry(): TrackEntry? {
        val item = controllerState.value?.currentMediaItem ?: return null
        val mediaId = item.mediaId
        val metadata = item.mediaMetadata
        if (mediaId.startsWith("audius:")) {
            return TrackEntry(
                uri = Uri.parse(mediaId),
                title = metadata.title?.toString().orEmpty(),
                artist = metadata.artist?.toString().orEmpty(),
                artworkUri = metadata.artworkUri,
                sourceId = mediaId
            )
        }
        val uri = item.localConfiguration?.uri ?: return null
        return TrackEntry(
            uri = uri,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString(),
            artworkUri = metadata.artworkUri,
            sourceId = mediaId.takeIf { it.startsWith("soundcloud:") }
        )
    }

    private fun isFavoriteTrack(track: TrackEntry?): Boolean {
        if (track == null || !::favoriteStore.isInitialized) return false
        val key = favoriteKey(track)
        return favoritesState.value.any { it.uri == key }
    }

    private fun favoriteKey(track: TrackEntry): String =
        track.sourceId?.takeIf { it.startsWith("audius:") } ?: track.uri.toString()

    private fun toggleCurrentFavorite() {
        val track = currentTrackEntry() ?: run {
            Toast.makeText(this, "Сначала включи музыку", Toast.LENGTH_SHORT).show()
            return
        }
        toggleFavoriteFor(track)
    }

    private fun toggleFavoriteFor(track: TrackEntry) {
        if (!::favoriteStore.isInitialized) return
        val key = favoriteKey(track)
        val current = favoritesState.value
        val updated = if (current.any { it.uri == key }) {
            current.filterNot { it.uri == key }
        } else {
            listOf(
                FavoriteTrack(
                    uri = key,
                    title = track.title.ifBlank { "Без названия" },
                    artist = track.artist.ifBlank { "Неизвестный исполнитель" },
                    album = track.album,
                    artworkUri = track.artworkUri?.toString()
                )
            ) + current
        }
        favoritesState.value = updated
        favoriteStore.saveAll(updated)
        Toast.makeText(
            this,
            if (updated.any { it.uri == key }) "Добавлено в избранное" else "Убрано из избранного",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun playFavoriteTrack(favorite: FavoriteTrack) {
        if (favorite.uri.startsWith("audius:")) {
            val trackId = favorite.uri.removePrefix("audius:")
            onlineScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { AudiusExtractor().resolveStreamUrl(trackId) }
                }.onSuccess { streamUrl ->
                    playSingleTrack(
                        TrackEntry(
                            uri = Uri.parse(streamUrl),
                            title = favorite.title,
                            artist = favorite.artist,
                            album = favorite.album,
                            artworkUri = favorite.artworkUri?.let { runCatching { Uri.parse(it) }.getOrNull() },
                            sourceId = favorite.uri,
                            playbackMimeType = "audio/mpeg"
                        )
                    )
                }.onFailure { error ->
                    Toast.makeText(this@MainActivity, error.message ?: "Не удалось открыть Audius-трек.", Toast.LENGTH_LONG).show()
                }
            }
            return
        }
        val libraryIndex = libraryState.value.indexOfFirst { it.uri.toString() == favorite.uri }
        if (libraryIndex >= 0) {
            playLibraryItem(libraryIndex)
        } else {
            playSingleTrack(
                TrackEntry(
                    uri = Uri.parse(favorite.uri),
                    title = favorite.title,
                    artist = favorite.artist,
                    album = favorite.album,
                    artworkUri = favorite.artworkUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                )
            )
        }
    }

    /**
     * Downloads an Audius track the creator marked downloadable: resolves the
     * official download URL, writes ID3 title/artist/album + cover art into
     * the MP3, saves it to Music/Glitchik and rescans the library.
     */
    private fun downloadAudiusItem(item: OnlineCatalogItem) {
        if (!item.downloadable) {
            Toast.makeText(this, "Автор запретил скачивание этого трека.", Toast.LENGTH_LONG).show()
            return
        }
        speakMascotEvent(MascotEvent.DOWNLOAD_START)
        onlineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val extractor = AudiusExtractor()
                    val downloadUrl = extractor.resolveDownloadUrl(item.id)
                    val bytes = downloadBytes(downloadUrl)
                    val artworkBytes = item.artworkUrl?.let { url ->
                        runCatching { downloadBytes(url) }.getOrNull()
                    }
                    val tagged = Id3Tagger.tagMp3(bytes, item.title, item.creator, item.collection, artworkBytes)
                    val fileName = sanitizeFileName("${item.creator} - ${item.title}") + ".mp3"
                    saveAudioToMusicLibrary(tagged, fileName)
                    fileName
                }
            }.onSuccess { fileName ->
                speakMascotEvent(MascotEvent.DOWNLOAD_DONE)
                Toast.makeText(this@MainActivity, "Скачано в Music/Glitchik: $fileName", Toast.LENGTH_LONG).show()
                scanLocalAudio()
            }.onFailure { error ->
                speakMascotEvent(MascotEvent.ERROR)
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось скачать трек Audius.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun downloadBytes(url: String): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 120_000
            setRequestProperty("User-Agent", "Glitchik-Android/0.21")
        }
        try {
            val status = connection.responseCode
            require(status in 200..299) { "Источник вернул HTTP $status." }
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[\\\\/:*?\"<>|]"), " ").replace(Regex("\\s+"), " ").trim().take(80)
            .ifBlank { "audius-track" }

    private fun saveAudioToMusicLibrary(bytes: ByteArray, fileName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Glitchik")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Не удалось создать файл в Music/Glitchik.")
            contentResolver.openOutputStream(uri)?.use { output -> output.write(bytes) }
                ?: throw IllegalStateException("Не удалось записать файл.")
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            contentResolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val directory = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Glitchik")
            directory.mkdirs()
            val file = File(directory, fileName)
            file.writeBytes(bytes)
            MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), arrayOf("audio/mpeg"), null)
        }
    }

    private fun openYoutubeSearch(query: String) {
        val target = if (query.isBlank()) {
            "https://www.youtube.com/"
        } else {
            "https://www.youtube.com/results?search_query=${Uri.encode(query.trim())}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть YouTube. Проверь браузер или приложение YouTube.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onStop() {
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        controllerState.value = null
        super.onStop()
    }

    private fun refreshEqualizerUiState() {
        if (::equalizerSettingsStore.isInitialized) {
            equalizerUiState.value = equalizerSettingsStore.readUiState()
        }
    }

    private fun setEqualizerEnabled(enabled: Boolean) {
        equalizerSettingsStore.setEnabled(enabled)
        refreshEqualizerUiState()
    }

    private fun setEqualizerBandLevel(index: Int, levelMb: Int) {
        equalizerSettingsStore.setBandLevel(index, levelMb)
        refreshEqualizerUiState()
    }

    private fun saveVisualPreset(preset: VisualPreset) {
        snapshotDesignForUndo()
        visualPresetState.value = preset
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit()
            .putString("visual_preset", preset.name)
            .apply()
    }

    private fun saveAccentChoice(choice: AccentChoice) {
        snapshotDesignForUndo()
        accentChoiceState.value = choice
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit().putString("accent_choice", choice.name).apply()
    }

    private fun saveSurfaceTreatment(treatment: SurfaceTreatment) {
        snapshotDesignForUndo()
        surfaceTreatmentState.value = treatment
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit().putString("surface_treatment", treatment.name).apply()
    }

    private fun saveMiniPlayerPlacement(placement: MiniPlayerPlacement) {
        snapshotDesignForUndo()
        miniPlayerPlacementState.value = placement
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit().putString("mini_player_placement", placement.name).apply()
    }

    /**
     * Downloads a direct HTTPS audio/video file supplied by the user.
     * The app saves the original file bytes; it does not transcode, extract streams,
     * bypass DRM, or download content from streaming-service pages.
     */
    private fun saveOnlineSettings(youtubeApiKey: String, soundCloudGatewayUrl: String) {
        val normalizedKey = youtubeApiKey.trim()
        val normalizedGateway = soundCloudGatewayUrl.trim().trimEnd('/')
        if (normalizedGateway.isNotBlank()) {
            val gatewayUri = runCatching { Uri.parse(normalizedGateway) }.getOrNull()
            if (gatewayUri?.scheme != "https" || gatewayUri.host.isNullOrBlank()) {
                Toast.makeText(this, "SoundCloud gateway должен быть HTTPS-адресом", Toast.LENGTH_LONG).show()
                return
            }
        }

        youtubeApiKeyState.value = normalizedKey
        soundCloudGatewayUrlState.value = normalizedGateway
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putString("youtube_data_api_key", normalizedKey)
            .putString("soundcloud_gateway_url", normalizedGateway)
            .apply()
        Toast.makeText(this, "Настройки онлайн-источников сохранены", Toast.LENGTH_SHORT).show()
    }

    private fun searchOnline(query: String) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) {
            Toast.makeText(this, "Введи название трека или исполнителя", Toast.LENGTH_SHORT).show()
            return
        }

        onlineSearchState.value = OnlineSearchState(
            query = normalizedQuery,
            loading = true,
            message = "Запрашиваю каталоги источников…"
        )

        if (::searchHistoryStore.isInitialized) {
            searchHistoryStore.record(normalizedQuery)
            searchHistoryState.value = searchHistoryStore.load()
        }
        speakMascotEvent(MascotEvent.SEARCH)

        onlineScope.launch {
            val results = mutableListOf<OnlineCatalogItem>()
            var spotifyMessage: String? = null
            var youtubeMessage: String? = null
            var soundCloudMessage: String? = null
            var audiusMessage: String? = null

            runCatching { spotifyOAuthClient.searchCatalogTracks(normalizedQuery) }
                .onSuccess { results.addAll(it) }
                .onFailure { spotifyMessage = it.message ?: "Spotify search недоступен." }

            val youtubeKey = youtubeApiKeyState.value
            if (youtubeKey.isBlank()) {
                youtubeMessage = "Добавь YouTube Data API key в Настройках."
            } else {
                runCatching { YouTubeDataApi().searchVideos(normalizedQuery, youtubeKey) }
                    .onSuccess { results.addAll(it) }
                    .onFailure { youtubeMessage = it.message ?: "YouTube Data API недоступен." }
            }

            val gatewayUrl = soundCloudGatewayUrlState.value
            if (gatewayUrl.isBlank()) {
                soundCloudMessage = "Gateway не настроен. В APK нельзя помещать секрет SoundCloud API."
            } else {
                runCatching { SoundCloudGatewayApi(gatewayUrl).searchTracks(normalizedQuery) }
                    .onSuccess { results.addAll(it) }
                    .onFailure { soundCloudMessage = it.message ?: "SoundCloud API gateway недоступен." }
            }

            // Audius public API: no key or account needed, playable streams.
            runCatching {
                withContext(Dispatchers.IO) {
                    AudiusExtractor().searchTracks(normalizedQuery).map { track -> track.toCatalogItem() }
                }
            }.onSuccess { results.addAll(it) }
                .onFailure { audiusMessage = it.message ?: "Audius API недоступен." }

            if (results.isEmpty()) speakMascotEvent(MascotEvent.SEARCH_EMPTY)

            onlineSearchState.value = OnlineSearchState(
                query = normalizedQuery,
                items = results,
                loading = false,
                message = if (results.isEmpty()) "По этому запросу пока нет результатов." else "Получено результатов: ${results.size}",
                spotifyMessage = spotifyMessage,
                youtubeMessage = youtubeMessage,
                soundCloudMessage = soundCloudMessage,
                audiusMessage = audiusMessage
            )
        }
    }

    private fun playCatalogItem(item: OnlineCatalogItem) {
        when (item.source) {
            CatalogSource.SPOTIFY -> {
                val expectedTitle = normalizeTrackText(item.title)
                val artistNames = item.creator.split(",").map(::normalizeTrackText).filter(String::isNotBlank)
                val matchIndex = libraryState.value.indexOfFirst { local ->
                    normalizeTrackText(local.title) == expectedTitle &&
                        artistNames.any { artist ->
                            val localArtist = normalizeTrackText(local.artist)
                            localArtist == artist || localArtist.contains(artist) || artist.contains(localArtist)
                        }
                }
                if (matchIndex >= 0) {
                    playLibraryItem(matchIndex)
                    Toast.makeText(this, "Найден локальный файл: ${item.title}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        this,
                        "Spotify API вернул сведения о треке, но не аудиопоток. Локального совпадения не найдено.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            CatalogSource.YOUTUBE -> openProviderLink(item.permalinkUrl)
            CatalogSource.AUDIUS -> {
                if (!item.playable) {
                    Toast.makeText(this, "Этот трек недоступен для воспроизведения по настройкам автора.", Toast.LENGTH_LONG).show()
                    return
                }
                val controller = controllerState.value
                if (controller == null) {
                    Toast.makeText(this, "Плеер ещё подключается.", Toast.LENGTH_LONG).show()
                    return
                }
                onlineScope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) { AudiusExtractor().resolveStreamUrl(item.id) }
                    }.onSuccess { streamUrl ->
                        val track = TrackEntry(
                            uri = Uri.parse(streamUrl),
                            title = item.title,
                            artist = "${item.creator} · Audius",
                            album = item.collection,
                            artworkUri = item.artworkUrl?.let(Uri::parse),
                            sourceId = "audius:${item.id}",
                            playbackMimeType = "audio/mpeg"
                        )
                        queueState.value = listOf(track)
                        controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                        controller.prepare()
                        controller.play()
                        speakMascotEvent(MascotEvent.PLAY)
                    }.onFailure { error ->
                        speakMascotEvent(MascotEvent.ERROR)
                        Toast.makeText(
                            this@MainActivity,
                            error.message ?: "Не удалось получить поток Audius.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            CatalogSource.SOUNDCLOUD -> {
                if (!item.playable) {
                    Toast.makeText(this, "Этот трек недоступен для внешнего воспроизведения.", Toast.LENGTH_LONG).show()
                    return
                }
                val gatewayUrl = soundCloudGatewayUrlState.value
                val controller = controllerState.value
                if (gatewayUrl.isBlank() || controller == null) {
                    Toast.makeText(this, "Настрой SoundCloud gateway и дождись подключения плеера.", Toast.LENGTH_LONG).show()
                    return
                }

                onlineScope.launch {
                    runCatching { SoundCloudGatewayApi(gatewayUrl).resolveStream(item.id) }
                        .onSuccess { stream ->
                            val track = TrackEntry(
                                uri = Uri.parse(stream.url),
                                title = item.title,
                                artist = "${item.creator} · SoundCloud",
                                album = item.permalinkUrl,
                                artworkUri = item.artworkUrl?.let(Uri::parse),
                                sourceId = item.id,
                                playbackMimeType = stream.mimeType
                            )
                            queueState.value = listOf(track)
                            controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                            controller.prepare()
                            controller.play()
                        }
                        .onFailure { error ->
                            Toast.makeText(
                                this@MainActivity,
                                error.message ?: "Не удалось получить поток SoundCloud.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        }
    }

    private fun playAudiusItems(items: List<OnlineCatalogItem>, startItem: OnlineCatalogItem) {
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается.", Toast.LENGTH_LONG).show()
            return
        }
        val playable = items.filter { it.playable }
        if (playable.isEmpty()) {
            Toast.makeText(this, "Эти треки недоступны для воспроизведения по настройкам авторов.", Toast.LENGTH_LONG).show()
            return
        }
        onlineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val extractor = AudiusExtractor()
                    playable.mapNotNull { item ->
                        runCatching { extractor.resolveStreamUrl(item.id) }.getOrNull()?.let { streamUrl ->
                            TrackEntry(
                                uri = Uri.parse(streamUrl),
                                title = item.title,
                                artist = "${item.creator} · Audius",
                                album = item.collection,
                                artworkUri = item.artworkUrl?.let(Uri::parse),
                                sourceId = "audius:${item.id}",
                                playbackMimeType = "audio/mpeg"
                            )
                        }
                    }
                }
            }.onSuccess { tracks ->
                if (tracks.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Не удалось получить потоки Audius.", Toast.LENGTH_LONG).show()
                    return@onSuccess
                }
                val startIndex = tracks.indexOfFirst { it.sourceId == "audius:${startItem.id}" }.coerceAtLeast(0)
                queueState.value = tracks
                controller.setMediaItems(tracks.map(TrackEntry::toMediaItem), startIndex, 0L)
                controller.prepare()
                controller.play()
                speakMascotEvent(MascotEvent.PLAY)
            }.onFailure { error ->
                speakMascotEvent(MascotEvent.ERROR)
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось получить потоки Audius.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun playAudiusPlaylist(playlist: ExtractorPlaylist) {
        if (playlist.trackIds.isEmpty()) {
            Toast.makeText(this, "Плейлист пуст или ещё не загрузился.", Toast.LENGTH_LONG).show()
            return
        }
        if (controllerState.value == null) {
            Toast.makeText(this, "Плеер ещё подключается.", Toast.LENGTH_LONG).show()
            return
        }
        onlineScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val extractor = AudiusExtractor()
                    playlist.trackIds.take(20)
                        .mapNotNull { id -> runCatching { extractor.trackById(id) }.getOrNull() }
                        .map { track -> track.toCatalogItem() }
                }
            }.onSuccess { items ->
                if (items.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Не удалось загрузить треки плейлиста.", Toast.LENGTH_LONG).show()
                } else {
                    playAudiusItems(items, items.first())
                }
            }.onFailure { error ->
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось загрузить плейлист Audius.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun openProviderLink(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT).orEmpty()
        val allowedHost = host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtu.be" || host == "soundcloud.com" || host.endsWith(".soundcloud.com") ||
            host == "open.spotify.com" || host == "audius.co" || host.endsWith(".audius.co")
        if (uri?.scheme != "https" || !allowedHost) {
            Toast.makeText(this, "Ссылка на музыкальный источник отклонена.", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
        }.onFailure {
            Toast.makeText(this, "Не удалось открыть официальный плеер YouTube.", Toast.LENGTH_LONG).show()
        }
    }

    private fun normalizeTrackText(value: String): String =
        value.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"), "")
    
    private fun downloadAuthorizedMedia(rawUrl: String, wifiOnly: Boolean) {
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Нужна прямая HTTPS-ссылка на медиафайл", Toast.LENGTH_LONG).show()
            return
        }

        val host = uri.host!!.lowercase(Locale.ROOT)
        val streamingHosts = listOf(
            "spotify.com", "youtube.com", "youtu.be", "soundcloud.com",
            "music.yandex.ru", "yandex.ru", "vk.com", "vk.ru"
        )
        if (streamingHosts.any { host == it || host.endsWith(".$it") }) {
            Toast.makeText(
                this,
                "Ссылки на страницы стриминговых сервисов и их потоки не скачиваются",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val pathName = uri.lastPathSegment.orEmpty()
        val extension = pathName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val audioMimeTypes = mapOf(
            "mp3" to "audio/mpeg",
            "m4a" to "audio/mp4",
            "aac" to "audio/aac",
            "wav" to "audio/wav",
            "flac" to "audio/flac",
            "ogg" to "audio/ogg",
            "opus" to "audio/opus"
        )
        val videoMimeTypes = mapOf(
            "mp4" to "video/mp4",
            "m4v" to "video/x-m4v",
            "mkv" to "video/x-matroska",
            "webm" to "video/webm",
            "mov" to "video/quicktime",
            "avi" to "video/x-msvideo",
            "3gp" to "video/3gpp",
            "mpeg" to "video/mpeg",
            "mpg" to "video/mpeg"
        )
        val isAudio = extension in audioMimeTypes
        val isVideo = extension in videoMimeTypes
        if (!isAudio && !isVideo) {
            Toast.makeText(
                this,
                "Формат не распознан. Аудио: MP3, M4A, AAC, WAV, FLAC, OGG, OPUS. Видео: MP4, M4V, MKV, WEBM, MOV, AVI, 3GP, MPEG.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val safeBase = pathName.substringBeforeLast('.')
            .replace(Regex("[^A-Za-zА-Яа-я0-9._ -]"), "_")
            .trim().take(70).ifBlank { if (isVideo) "video" else "audio" }
        val fileName = "${safeBase}_${UUID.randomUUID().toString().take(8)}.$extension"
        val mimeType = audioMimeTypes[extension] ?: videoMimeTypes[extension]!!
        val mediaTypeName = if (isVideo) "видеофайла" else "аудиофайла"
        val publicDirectory = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC

        try {
            val request = DownloadManager.Request(uri)
                .setTitle(fileName)
                .setDescription("Глитчик · загрузка исходного $mediaTypeName без перекодирования")
                .setMimeType(mimeType)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(!wifiOnly)
                .setAllowedOverRoaming(false)

            // No app-imposed file-size cap or quality reduction. The file is saved
            // as provided by the direct download URL, subject to free storage/network.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                request.setDestinationInExternalPublicDir(publicDirectory, "Glitchik/$fileName")
            } else {
                request.setDestinationInExternalFilesDir(this, publicDirectory, "Glitchik/$fileName")
            }

            val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = manager.enqueue(request)
            if (downloadId == -1L) {
                Toast.makeText(this, "Android не принял загрузку. Проверь свободное место и ссылку.", Toast.LENGTH_LONG).show()
            } else {
                val location = if (isVideo) "Movies/Glitchik" else "Music/Glitchik"
                val networkMode = if (wifiOnly) "Только Wi-Fi" else "Wi-Fi и мобильная сеть"
                Toast.makeText(
                    this,
                    "Загрузка добавлена · $location · $networkMode",
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось начать загрузку. Проверь ссылку, свободное место и доступ к файлу.", Toast.LENGTH_LONG).show()
        }
    }

    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    controllerState.value = controller
                    syncQueueFromController(controller)
                    if (pendingTracks.isNotEmpty()) {
                        val waiting = pendingTracks
                        pendingTracks = emptyList()
                        addTracks(waiting)
                    }
                } catch (_: Exception) {
                    controllerState.value = null
                }
            },
            Executor { command -> this@MainActivity.runOnUiThread(command) }
        )
    }

    /**
     * Mirrors the service-owned queue into Compose after the MediaController connects.
     * This also repopulates the UI after an Activity/process recreation.
     */
    private fun syncQueueFromController(controller: MediaController) {
        val restored = (0 until controller.mediaItemCount).mapNotNull { index ->
            val item = controller.getMediaItemAt(index)
            val uri = item.localConfiguration?.uri ?: return@mapNotNull null
            val title = item.mediaMetadata.title?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Аудиофайл"
            val artist = item.mediaMetadata.artist?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: "Локальный файл"
            TrackEntry(
                uri = uri,
                title = title,
                artist = artist,
                album = item.mediaMetadata.albumTitle?.toString(),
                artworkUri = item.mediaMetadata.artworkUri,
                sourceId = item.mediaId.takeIf { it.startsWith("soundcloud:") || it.startsWith("audius:") },
                playbackMimeType = item.localConfiguration?.mimeType
            )
        }
        queueState.value = restored
        val restoredLocalTracks = restored.filterNot {
            it.sourceId?.startsWith("soundcloud:") == true || it.sourceId?.startsWith("audius:") == true
        }
        if (libraryState.value.isEmpty() && restoredLocalTracks.isNotEmpty()) {
            libraryState.value = restoredLocalTracks
        }
    }

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasAudioPermission(): Boolean =
        checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED

    private fun requestLibraryScan() {
        if (hasAudioPermission()) scanLocalAudio()
        else requestAudioPermission.launch(audioPermission())
    }

    /**
     * Reads the shared Android audio catalogue off the main thread.
     * SAF imports remain available independently of this optional permission.
     */
    private fun scanLocalAudio() {
        libraryScanThread?.interrupt()
        libraryScanThread = Thread({
            val scanned = runCatching {
                val projection = arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.ALBUM_ID
                )
                contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                    null,
                    "${MediaStore.Audio.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    buildList {
                        while (!Thread.currentThread().isInterrupted && cursor.moveToNext()) {
                            val id = cursor.getLong(idColumn)
                            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                            val albumId = cursor.getLong(albumIdColumn)
                            val art = if (albumId > 0L) {
                                Uri.parse("content://media/external/audio/albumart/$albumId")
                            } else null
                            add(
                                TrackEntry(
                                    uri = uri,
                                    title = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() } ?: "Без названия",
                                    artist = cursor.getString(artistColumn)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Неизвестный исполнитель",
                                    album = cursor.getString(albumColumn)?.takeIf { it.isNotBlank() && it != "<unknown>" },
                                    artworkUri = art
                                )
                            )
                        }
                    }
                }.orEmpty()
            }.getOrElse { emptyList() }

            if (!Thread.currentThread().isInterrupted) {
                runOnUiThread {
                    libraryState.value = (scanned + libraryState.value).distinctBy { it.uri.toString() }
                    Toast.makeText(
                        this,
                        if (scanned.isEmpty()) "Музыка на устройстве не найдена" else "Найдено композиций: ${scanned.size}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }, "Glitchik-MediaStore-Scan").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun playLibraryItem(index: Int) {
        val controller = controllerState.value ?: return
        val tracks = libraryState.value
        if (index !in tracks.indices) return
        queueState.value = tracks
        controller.setMediaItems(tracks.map(TrackEntry::toMediaItem), index, 0L)
        controller.prepare()
        controller.play()
    }

    private fun trackFromUri(uri: Uri): TrackEntry {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Some document providers grant temporary access only.
        }

        val displayName = contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0) cursor.getString(column) else null
            } else null
        }
        val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл"
        val rawName = displayName?.takeIf { it.isNotBlank() } ?: fallback
        val title = rawName.substringBeforeLast('.', rawName).ifBlank { "Аудиофайл" }
        return TrackEntry(uri = uri, title = title)
    }

    private fun addTracks(tracks: List<TrackEntry>) {
        libraryState.value = (libraryState.value + tracks).distinctBy { it.uri.toString() }
        val controller = controllerState.value
        if (controller == null) {
            pendingTracks = pendingTracks + tracks
            return
        }

        val newItems = tracks.map(TrackEntry::toMediaItem)
        if (controller.mediaItemCount > 0) {
            controller.addMediaItems(newItems)
            queueState.value = queueState.value + tracks
        } else {
            controller.setMediaItems(newItems, 0, 0L)
            controller.prepare()
            controller.play()
            queueState.value = tracks
        }
    }

    private fun savePlaylists(updated: List<StoredPlaylist>) {
        playlistStore.saveAll(updated)
        playlistsState.value = updated
    }

    private fun createPlaylistFromQueue(rawName: String) {
        val name = rawName.trim().take(60)
        val tracks = queueState.value
            .filterNot {
                it.sourceId?.startsWith("soundcloud:") == true || it.sourceId?.startsWith("audius:") == true
            }
            .distinctBy { it.uri.toString() }
        if (name.isBlank() || tracks.isEmpty()) {
            Toast.makeText(this, "Сначала добавь треки в очередь и укажи название", Toast.LENGTH_SHORT).show()
            return
        }
        val playlist = StoredPlaylist(
            id = UUID.randomUUID().toString(),
            name = name,
            tracks = tracks.map { track ->
                StoredPlaylistTrack(
                    uri = track.uri.toString(),
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUri = track.artworkUri?.toString()
                )
            }
        )
        savePlaylists(playlistsState.value + playlist)
        Toast.makeText(this, "Плейлист «$name» сохранён", Toast.LENGTH_SHORT).show()
    }

    private fun playSavedPlaylist(id: String) {
        val playlist = playlistsState.value.firstOrNull { it.id == id } ?: return
        val tracks = playlist.tracks.mapNotNull { stored ->
            runCatching {
                TrackEntry(
                    uri = Uri.parse(stored.uri),
                    title = stored.title,
                    artist = stored.artist,
                    album = stored.album,
                    artworkUri = stored.artworkUri?.let { Uri.parse(it) }
                )
            }.getOrNull()
        }.distinctBy { it.uri.toString() }
        if (tracks.isEmpty()) {
            Toast.makeText(this, "В этом плейлисте нет доступных треков", Toast.LENGTH_SHORT).show()
            return
        }
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается", Toast.LENGTH_SHORT).show()
            return
        }
        queueState.value = tracks
        controller.setMediaItems(tracks.map(TrackEntry::toMediaItem), 0, 0L)
        controller.prepare()
        controller.play()
    }

    private fun addQueueToPlaylist(id: String) {
        val queue = queueState.value
        if (queue.isEmpty()) return
        val playlist = playlistsState.value.firstOrNull { it.id == id } ?: return
        val additions = queue.map { track ->
            StoredPlaylistTrack(
                uri = track.uri.toString(),
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUri = track.artworkUri?.toString()
            )
        }
        val mergedTracks = (playlist.tracks + additions).distinctBy { it.uri }
        if (mergedTracks.size == playlist.tracks.size) {
            Toast.makeText(this, "В очереди нет новых треков для этого плейлиста", Toast.LENGTH_SHORT).show()
            return
        }
        savePlaylists(playlistsState.value.map {
            if (it.id == id) it.copy(tracks = mergedTracks) else it
        })
        Toast.makeText(this, "Плейлист обновлён", Toast.LENGTH_SHORT).show()
    }

    private fun deletePlaylist(id: String) {
        val updated = playlistsState.value.filterNot { it.id == id }
        if (updated.size != playlistsState.value.size) {
            savePlaylists(updated)
            Toast.makeText(this, "Плейлист удалён", Toast.LENGTH_SHORT).show()
        }
    }

    private fun recordPlaybackHistory(activePlayer: Player) {
        if (!::historyStore.isInitialized || !activePlayer.isPlaying) return
        val item = activePlayer.currentMediaItem ?: return
        if (item.mediaId.startsWith("soundcloud:") || item.mediaId.startsWith("audius:")) return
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
        refreshListeningHistory()
    }

    private fun refreshListeningHistory() {
        if (::historyStore.isInitialized) {
            historyState.value = historyStore.loadRecent()
        }
    }

    private fun clearListeningHistory() {
        if (!::historyStore.isInitialized) return
        historyStore.clear()
        refreshListeningHistory()
        Toast.makeText(this, "История прослушивания очищена", Toast.LENGTH_SHORT).show()
    }

    private fun playHistoryItem(item: PlayedTrack) {
        val controller = controllerState.value ?: return
        val track = TrackEntry(
            uri = Uri.parse(item.uri),
            title = item.title,
            artist = item.artist,
            album = item.album,
            artworkUri = item.artworkUri?.let { Uri.parse(it) }
        )
        queueState.value = listOf(track)
        controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
        controller.prepare()
        controller.play()
    }

    private fun playQueueItem(index: Int) {
        val controller = controllerState.value ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    private fun clearQueue() {
        controllerState.value?.clearMediaItems()
        queueState.value = emptyList()
    }
}

@Composable
private fun GlitchikApp(
    player: Player?,
    queue: List<TrackEntry>,
    library: List<TrackEntry>,
    playlists: List<StoredPlaylist>,
    listeningHistory: List<PlayedTrack>,
    onlineSearch: OnlineSearchState,
    youtubeApiKey: String,
    soundCloudGatewayUrl: String,
    equalizerUiState: EqualizerUiState,
    visualPreset: VisualPreset,
    accentChoice: AccentChoice,
    surfaceTreatment: SurfaceTreatment,
    miniPlayerPlacement: MiniPlayerPlacement,
    playerStyle: PlayerStyle,
    cornerFactor: Float,
    surfaceAlpha: Float,
    mascotEnabled: Boolean,
    mascotVolume: Float,
    mascotChattiness: Float,
    favorites: List<FavoriteTrack>,
    searchHistory: List<String>,
    audiusTrending: List<OnlineCatalogItem>,
    audiusLegends: List<OnlineCatalogItem>,
    audiusPlaylists: List<ExtractorPlaylist>,
    onPlayAudiusQueue: (List<OnlineCatalogItem>, OnlineCatalogItem) -> Unit,
    onOpenAudiusPlaylist: (ExtractorPlaylist) -> Unit,
    connectPeers: List<ConnectPeer>,
    connectStatus: String,
    connectHosting: Boolean,
    connectPin: String,
    connectPaired: Boolean,
    connectRemoteState: String,
    onVisualPresetChange: (VisualPreset) -> Unit,
    onAccentChoiceChange: (AccentChoice) -> Unit,
    onSurfaceTreatmentChange: (SurfaceTreatment) -> Unit,
    onMiniPlayerPlacementChange: (MiniPlayerPlacement) -> Unit,
    onPlayerStyleChange: (PlayerStyle) -> Unit,
    onCornerFactorChange: (Float) -> Unit,
    onSurfaceAlphaChange: (Float) -> Unit,
    onMascotEnabledChange: (Boolean) -> Unit,
    onMascotVolumeChange: (Float) -> Unit,
    onMascotChattinessChange: (Float) -> Unit,
    onResetDesign: () -> Unit,
    onUndoDesign: () -> Unit,
    onExportDesign: () -> String,
    onImportDesign: (String) -> Boolean,
    onToggleFavoriteCurrent: () -> Unit,
    onPlayFavorite: (FavoriteTrack) -> Unit,
    onDownloadCatalogItem: (OnlineCatalogItem) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    onSaveOnlineSettings: (String, String) -> Unit,
    onSearchOnline: (String) -> Unit,
    onPlayCatalogItem: (OnlineCatalogItem) -> Unit,
    onOpenProviderLink: (String) -> Unit,
    onPickAudio: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onPlayLibraryItem: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit,
    onRecordPlayback: (Player) -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onEqualizerBandLevelChange: (Int, Int) -> Unit,
    onScanLibrary: () -> Unit,
    onAddAudio: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenYoutubeSearch: (String) -> Unit,
    onMascotSpeak: () -> Unit,
    onMascotEvent: (MascotEvent) -> Unit,
    onPlaySingleTrack: (TrackEntry) -> Unit,
    onConnectHostingChange: (Boolean) -> Unit,
    onConnectToPeer: (ConnectPeer, String) -> Unit,
    onConnectSend: (ConnectMessage) -> Unit,
    onConnectDisconnect: () -> Unit
) {
    val context = LocalContext.current
    val baseColors = remember(visualPreset, context) {
        val base = paletteFor(visualPreset)
        if (visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wallpaper = dynamicDarkColorScheme(context)
            base.copy(
                backgroundTop = wallpaper.surface,
                backgroundBottom = wallpaper.surfaceVariant,
                surface = wallpaper.surfaceVariant.copy(alpha = 0.34f),
                surfaceStrong = wallpaper.surfaceVariant.copy(alpha = 0.78f),
                onPrimary = wallpaper.onPrimary,
                text = wallpaper.onSurface,
                muted = wallpaper.onSurfaceVariant,
                border = wallpaper.outlineVariant,
                coverEnd = wallpaper.tertiaryContainer,
                nav = wallpaper.surface.copy(alpha = 0.96f)
            )
        } else base
    }
    val colors = remember(baseColors, accentChoice, surfaceTreatment, surfaceAlpha, playerStyle) {
        val themed = applyDesignTokens(baseColors, accentChoice, surfaceTreatment, surfaceAlpha)
        if (!playerStyle.overridesPalette) {
            themed
        } else {
            val tokens = playerStyle.tokens
            themed.copy(
                backgroundTop = tokens.backgroundTop,
                backgroundBottom = tokens.backgroundBottom,
                surface = tokens.surface,
                surfaceStrong = tokens.surface,
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                secondary = tokens.accent2,
                text = tokens.text,
                muted = tokens.muted,
                border = tokens.border,
                coverStart = tokens.accent,
                coverMiddle = tokens.accent2,
                coverEnd = tokens.backgroundBottom,
                nav = tokens.surface.copy(alpha = 0.96f)
            )
        }
    }
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    val launchSpotifyLibrary: () -> Unit = {
        context.startActivity(
            Intent(context, com.glitchik.app.integration.SpotifyConnectActivity::class.java)
        )
    }

    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var isShuffle by remember(player) { mutableStateOf(player?.shuffleModeEnabled == true) }
    var repeatMode by remember(player) { mutableIntStateOf(player?.repeatMode ?: Player.REPEAT_MODE_OFF) }
    var trackTitle by remember(player) {
        mutableStateOf(player?.currentMediaItem?.mediaMetadata?.title?.toString() ?: "Выбери музыку")
    }
    var trackArtist by remember(player) {
        mutableStateOf(player?.currentMediaItem?.mediaMetadata?.artist?.toString() ?: "Твоя музыка — без подписки")
    }
    var artworkUri by remember(player) { mutableStateOf(player?.mediaMetadata?.artworkUri) }
    var positionMs by remember(player) { mutableFloatStateOf(0f) }
    var durationMs by remember(player) { mutableFloatStateOf(0f) }
    var currentIndex by remember(player) { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }
    var sleepDeadlineMs by remember { mutableLongStateOf(0L) }
    val currentIsFavorite = remember(currentIndex, favorites, player) {
        val item = player?.currentMediaItem
        val key = when {
            item == null -> null
            item.mediaId.startsWith("audius:") -> item.mediaId
            else -> item.localConfiguration?.uri?.toString()
        }
        key != null && favorites.any { it.uri == key }
    }
    val hasTrack = (player?.mediaItemCount ?: 0) > 0
    val libraryCurrentIndex = library.indexOfFirst { it.uri == player?.currentMediaItem?.localConfiguration?.uri }

    fun syncPlayerDetails() {
        val activePlayer = player ?: return
        currentIndex = activePlayer.currentMediaItemIndex.coerceAtLeast(0)
        trackTitle = activePlayer.currentMediaItem?.mediaMetadata?.title?.toString()
            ?: queue.getOrNull(currentIndex)?.title
            ?: "Выбери музыку"
        trackArtist = activePlayer.currentMediaItem?.mediaMetadata?.artist?.toString()
            ?: queue.getOrNull(currentIndex)?.artist
            ?: "Твоя музыка — без подписки"
        artworkUri = activePlayer.mediaMetadata.artworkUri
        durationMs = activePlayer.duration.takeIf { it > 0L }?.toFloat() ?: 0f
        if (!isScrubbing) positionMs = activePlayer.currentPosition.coerceAtLeast(0L).toFloat()
        isPlaying = activePlayer.isPlaying
        isShuffle = activePlayer.shuffleModeEnabled
        repeatMode = activePlayer.repeatMode
    }

    DisposableEffect(player, queue) {
        val activePlayer = player
        if (activePlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) onRecordPlayback(activePlayer)
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    syncPlayerDetails()
                    if (activePlayer.isPlaying) {
                        onRecordPlayback(activePlayer)
                        onMascotEvent(MascotEvent.TRACK_CHANGE)
                    }
                }
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { artworkUri = mediaMetadata.artworkUri }
                override fun onPlaybackStateChanged(playbackState: Int) { syncPlayerDetails() }
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { isShuffle = shuffleModeEnabled }
                override fun onRepeatModeChanged(newRepeatMode: Int) { repeatMode = newRepeatMode }
            }
            activePlayer.addListener(listener)
            syncPlayerDetails()
            onDispose { activePlayer.removeListener(listener) }
        }
    }

    // Poll position only while actively playing; the paused state does not wake the UI timer.
    LaunchedEffect(player, isPlaying, isScrubbing) {
        val activePlayer = player ?: return@LaunchedEffect
        syncPlayerDetails()
        while (isPlaying && !isScrubbing) {
            positionMs = activePlayer.currentPosition.coerceAtLeast(0L).toFloat()
            delay(1_000)
        }
    }

    // Sleep timer: pause once when the deadline passes.
    LaunchedEffect(sleepDeadlineMs) {
        if (sleepDeadlineMs > 0L) {
            val remaining = sleepDeadlineMs - System.currentTimeMillis()
            if (remaining > 0L) delay(remaining)
            player?.pause()
            onMascotEvent(MascotEvent.PAUSE)
            sleepDeadlineMs = 0L
        }
    }

    // Connect: mirror playback state to the paired device every 5 seconds while playing.
    LaunchedEffect(connectPaired) {
        if (!connectPaired) return@LaunchedEffect
        while (true) {
            delay(5_000)
            if (player?.isPlaying == true) {
                onConnectSend(
                    ConnectMessage.State(
                        title = trackTitle,
                        artist = trackArtist,
                        isPlaying = true,
                        positionMs = positionMs.toLong(),
                        durationMs = durationMs.toLong(),
                        index = currentIndex,
                        queueSize = queue.size
                    )
                )
            }
        }
    }

    GlitchikTheme(colors = colors, expressive = visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        ) {
            if (visualPreset == VisualPreset.LIQUID_GLASS) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 118.dp, y = (-85).dp).size(300.dp)
                        .background(Brush.radialGradient(listOf(Color(0x667D5B9B), Color(0x2275C8C4), Color.Transparent)), CircleShape)
                )
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (-115).dp, y = 65.dp).size(280.dp)
                        .background(Brush.radialGradient(listOf(Color(0x4463458F), Color.Transparent)), CircleShape)
                )
            } else {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 105.dp, y = (-105).dp).size(260.dp)
                        .background(Brush.radialGradient(listOf(Color(0x557653B4), Color.Transparent)), CircleShape)
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    Column {
                        if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.BOTTOM) MiniPlayerBar(
                            title = trackTitle,
                            artist = trackArtist,
                            isPlaying = isPlaying,
                            hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors,
                            preset = visualPreset,
                            cornerFactor = cornerFactor,
                            artworkUri = artworkUri,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) { player?.pause(); onMascotEvent(MascotEvent.PAUSE) } else { player?.play(); onMascotEvent(MascotEvent.PLAY) } } }
                        )
                        NavigationBar(
                            containerColor = colors.nav,
                            contentColor = colors.text,
                            tonalElevation = 0.dp
                        ) {
                            listOf(AppTab.HOME, AppTab.SEARCH, AppTab.LIBRARY).forEach { tab ->
                                NavigationBarItem(
                                    selected = selectedTab == tab ||
                                        (selectedTab == AppTab.NOW_PLAYING && tab == AppTab.HOME) ||
                                        (selectedTab == AppTab.QUEUE && tab == AppTab.LIBRARY) ||
                                        (selectedTab == AppTab.EQUALIZER && tab == AppTab.HOME) ||
                                        (selectedTab == AppTab.CONNECT && tab == AppTab.HOME),
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            when (tab) {
                                                AppTab.HOME -> Icons.Filled.MusicNote
                                                AppTab.NOW_PLAYING -> Icons.Filled.Album
                                                AppTab.SEARCH -> Icons.Filled.Search
                                                AppTab.LIBRARY -> Icons.Filled.LibraryMusic
                                                AppTab.QUEUE -> Icons.Filled.QueueMusic
                                                AppTab.SETTINGS -> Icons.Filled.Settings
                                                AppTab.EQUALIZER -> Icons.Filled.GraphicEq
                                                AppTab.CONNECT -> Icons.Filled.Cast
                                            },
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { Text(tab.title) },
                                    alwaysShowLabel = true
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.LEFT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) { player?.pause(); onMascotEvent(MascotEvent.PAUSE) } else { player?.play(); onMascotEvent(MascotEvent.PLAY) } } }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 18.dp)
                    ) {
                    Header(
                        colors = colors,
                        preset = visualPreset,
                        queueCount = queue.size,
                        onQueueClick = { selectedTab = AppTab.QUEUE },
                        isSettings = selectedTab == AppTab.SETTINGS,
                        isEqualizer = selectedTab == AppTab.EQUALIZER,
                        isConnect = selectedTab == AppTab.CONNECT,
                        onConnectClick = {
                            selectedTab = if (selectedTab == AppTab.CONNECT) AppTab.HOME else AppTab.CONNECT
                        },
                        onEqualizerClick = {
                            selectedTab = if (selectedTab == AppTab.EQUALIZER) AppTab.HOME else AppTab.EQUALIZER
                        },
                        onSettingsClick = {
                            selectedTab = if (selectedTab == AppTab.SETTINGS) AppTab.HOME else AppTab.SETTINGS
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.TOP) {
                        MiniPlayerBar(
                            title = trackTitle,
                            artist = trackArtist,
                            isPlaying = isPlaying,
                            hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            artworkUri = artworkUri,
                            colors = colors,
                            preset = visualPreset,
                            cornerFactor = cornerFactor,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) { player?.pause(); onMascotEvent(MascotEvent.PAUSE) } else { player?.play(); onMascotEvent(MascotEvent.PLAY) } } }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    when (selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            modifier = Modifier.weight(1f), colors = colors, preset = visualPreset,
                            greeting = greetingByTime(),
                            trending = audiusTrending,
                            legends = audiusLegends,
                            playlists = audiusPlaylists,
                            isPlaying = isPlaying,
                            mascotEnabled = mascotEnabled,
                            onOpenSearch = { selectedTab = AppTab.SEARCH },
                            onOpenLibrary = { selectedTab = AppTab.LIBRARY },
                            onOpenSpotify = launchSpotifyLibrary,
                            onPlayQueue = onPlayAudiusQueue,
                            onOpenPlaylist = onOpenAudiusPlaylist,
                            onMascotSpeak = onMascotSpeak
                        )
                        AppTab.NOW_PLAYING -> PlayerScreen(
                            modifier = Modifier.weight(1f), player = player,
                            queue = queue, currentIndex = currentIndex,
                            onQueueItemSelected = onPlayQueueItem,
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri, isPlaying = isPlaying,
                            isShuffle = isShuffle, repeatMode = repeatMode,
                            positionMs = positionMs, durationMs = durationMs,
                            isScrubbing = isScrubbing, scrubPosition = scrubPosition,
                            colors = colors, preset = visualPreset, hasTrack = hasTrack,
                            onScrubStart = { isScrubbing = true; scrubPosition = positionMs },
                            onScrub = { scrubPosition = it },
                            onScrubEnd = { player?.seekTo(scrubPosition.toLong()); positionMs = scrubPosition; isScrubbing = false },
                            onTogglePlay = { if (isPlaying) { player?.pause(); onMascotEvent(MascotEvent.PAUSE) } else { player?.play(); onMascotEvent(MascotEvent.PLAY) } },
                            onPrevious = { player?.seekToPreviousMediaItem() },
                            onNext = { player?.seekToNextMediaItem() },
                            onToggleShuffle = { player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } },
                            onToggleRepeat = { player?.let { it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL } },
                            onPickAudio = onPickAudio,
                            onOpenSourceLink = onOpenProviderLink,
                            onMascotSpeak = onMascotSpeak,
                            playerStyle = playerStyle,
                            cornerFactor = cornerFactor,
                            mascotEnabled = mascotEnabled,
                            isFavorite = currentIsFavorite,
                            onToggleFavorite = onToggleFavoriteCurrent,
                            sleepDeadlineMs = sleepDeadlineMs,
                            onSleepTimerSelected = { minutes ->
                                sleepDeadlineMs = if (minutes <= 0) 0L else System.currentTimeMillis() + minutes * 60_000L
                            }
                        )
                        AppTab.SEARCH -> SearchScreen(
                            modifier = Modifier.weight(1f),
                            query = searchQuery, onQueryChange = { searchQuery = it },
                            colors = colors, preset = visualPreset,
                            state = onlineSearch,
                            library = library,
                            searchHistory = searchHistory,
                            onSearch = onSearchOnline,
                            onOpenSpotify = launchSpotifyLibrary,
                            onPlayItem = onPlayCatalogItem,
                            onOpenProviderLink = onOpenProviderLink,
                            onPlayLocalTrack = onPlaySingleTrack,
                            onDownloadItem = onDownloadCatalogItem
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            modifier = Modifier.weight(1f), tracks = library,
                            currentUri = player?.currentMediaItem?.localConfiguration?.uri,
                            colors = colors, preset = visualPreset,
                            playlists = playlists, queueCount = queue.size,
                            favorites = favorites,
                            onPlayFavorite = onPlayFavorite,
                            listeningHistory = listeningHistory,
                            onPlay = onPlayLibraryItem, onAdd = onAddAudio, onScan = onScanLibrary,
                            onCreatePlaylist = onCreatePlaylist, onPlayPlaylist = onPlayPlaylist,
                            onAddQueueToPlaylist = onAddQueueToPlaylist, onDeletePlaylist = onDeletePlaylist,
                            onPlayHistoryItem = onPlayHistoryItem, onClearHistory = onClearHistory
                        )
                        AppTab.EQUALIZER -> EqualizerScreen(
                            modifier = Modifier.weight(1f),
                            colors = colors,
                            state = equalizerUiState,
                            preset = visualPreset,
                            onEnabledChange = onEqualizerEnabledChange,
                            onBandLevelChange = onEqualizerBandLevelChange
                        )
                        AppTab.QUEUE -> QueueScreen(
                            modifier = Modifier.weight(1f), queue = queue,
                            currentIndex = currentIndex, colors = colors, preset = visualPreset,
                            onPlay = onPlayQueueItem, onAdd = onAddAudio, onClear = onClearQueue,
                            title = "Очередь воспроизведения"
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            modifier = Modifier.weight(1f), colors = colors,
                            selectedPreset = visualPreset, onPresetSelected = onVisualPresetChange,
                            accentChoice = accentChoice, onAccentChoiceSelected = onAccentChoiceChange,
                            surfaceTreatment = surfaceTreatment, onSurfaceTreatmentSelected = onSurfaceTreatmentChange,
                            miniPlayerPlacement = miniPlayerPlacement,
                            onMiniPlayerPlacementSelected = onMiniPlayerPlacementChange,
                            youtubeApiKey = youtubeApiKey,
                            soundCloudGatewayUrl = soundCloudGatewayUrl,
                            onSaveOnlineSettings = onSaveOnlineSettings,
                            onOpenSpotify = launchSpotifyLibrary,
                            onDownloadUrl = onDownloadUrl,
                            playerStyle = playerStyle,
                            onPlayerStyleChange = onPlayerStyleChange,
                            cornerFactor = cornerFactor,
                            onCornerFactorChange = onCornerFactorChange,
                            surfaceAlpha = surfaceAlpha,
                            onSurfaceAlphaChange = onSurfaceAlphaChange,
                            mascotEnabled = mascotEnabled,
                            onMascotEnabledChange = onMascotEnabledChange,
                            mascotVolume = mascotVolume,
                            onMascotVolumeChange = onMascotVolumeChange,
                            mascotChattiness = mascotChattiness,
                            onMascotChattinessChange = onMascotChattinessChange,
                            onResetDesign = onResetDesign,
                            onUndoDesign = onUndoDesign,
                            onExportDesign = onExportDesign,
                            onImportDesign = onImportDesign,
                            onOpenConnect = { selectedTab = AppTab.CONNECT }
                        )
                        AppTab.CONNECT -> ConnectScreen(
                            modifier = Modifier.weight(1f),
                            colors = colors,
                            preset = visualPreset,
                            peers = connectPeers,
                            status = connectStatus,
                            hosting = connectHosting,
                            pin = connectPin,
                            paired = connectPaired,
                            remoteState = connectRemoteState,
                            currentTitle = trackTitle,
                            currentArtist = trackArtist,
                            currentUri = queue.getOrNull(currentIndex)?.uri?.toString().orEmpty(),
                            currentArtwork = queue.getOrNull(currentIndex)?.artworkUri?.toString(),
                            currentPositionMs = positionMs.toLong(),
                            currentDurationMs = durationMs.toLong(),
                            queueItems = queue.map { entry ->
                                ConnectQueueItem(
                                    title = entry.title,
                                    artist = entry.artist,
                                    uri = entry.uri.toString(),
                                    artworkUrl = entry.artworkUri?.toString()
                                )
                            },
                            onHostingChange = onConnectHostingChange,
                            onConnectToPeer = onConnectToPeer,
                            onSend = onConnectSend,
                            onDisconnect = onConnectDisconnect
                        )
                    }
                    }
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.RIGHT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) { player?.pause(); onMascotEvent(MascotEvent.PAUSE) } else { player?.play(); onMascotEvent(MascotEvent.PLAY) } } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlitchikTheme(
    colors: GlitchPalette,
    expressive: Boolean,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        secondary = colors.secondary,
        background = colors.backgroundBottom,
        surface = colors.surfaceStrong,
        onSurface = colors.text,
        onSurfaceVariant = colors.muted
    )
    if (expressive) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(14.dp),
                medium = RoundedCornerShape(20.dp),
                large = RoundedCornerShape(28.dp),
                extraLarge = RoundedCornerShape(36.dp)
            ),
            content = content
        )
    } else {
        MaterialTheme(
            colorScheme = scheme,
            shapes = Shapes(),
            content = content
        )
    }
}

@Composable
private fun GlitchPanel(
    modifier: Modifier = Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    shape: androidx.compose.ui.graphics.Shape,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    content: @Composable () -> Unit
) {
    val isLiquid = preset == VisualPreset.LIQUID_GLASS
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (isLiquid) {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.15f),
                            colors.surface.copy(alpha = 0.78f),
                            Color(0xFF7C70A8).copy(alpha = 0.10f)
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface))
                }
            )
            .border(1.dp, colors.border, shape),
    ) {
        if (isLiquid) {
            // A restrained specular sheen creates a glass impression without an
            // always-on blur pass, keeping the player lighter on battery.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.62f), Color.Transparent)))
                    .align(Alignment.TopCenter)
            )
            Box(
                Modifier
                    .fillMaxWidth(0.48f)
                    .height(72.dp)
                    .align(Alignment.TopEnd)
                    .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) { content() }
    }
}

@Composable
private fun Header(
    colors: GlitchPalette,
    preset: VisualPreset,
    queueCount: Int,
    onQueueClick: () -> Unit,
    isSettings: Boolean,
    isEqualizer: Boolean,
    isConnect: Boolean = false,
    onConnectClick: () -> Unit = {},
    onEqualizerClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(15.dp),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text("ГЛИТЧИК", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.25.sp)
            Text(
                when {
                    isSettings -> "НАСТРОЙКИ ПРИЛОЖЕНИЯ"
                    isEqualizer -> "НАСТРОЙКА ЗВУКА"
                    isConnect -> "CONNECT · УСТРОЙСТВА РЯДОМ"
                    else -> "ТВОЯ МУЗЫКА · ТВОИ ПРАВИЛА"
                },
                color = colors.muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.65.sp
            )
        }
        IconButton(onClick = onQueueClick, modifier = Modifier.size(44.dp)) {
            Box {
                Icon(Icons.Filled.QueueMusic, contentDescription = "Очередь воспроизведения", tint = colors.text)
                if (queueCount > 0) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-2).dp),
                        shape = CircleShape,
                        color = colors.primary
                    ) {
                        Text(
                            queueCount.coerceAtMost(99).toString(),
                            color = colors.onPrimary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
        IconButton(onClick = onConnectClick, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Filled.Cast,
                contentDescription = "Connect: устройства рядом",
                tint = if (isConnect) colors.primary else colors.text
            )
        }
        IconButton(onClick = onEqualizerClick, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Filled.GraphicEq,
                contentDescription = "Эквалайзер",
                tint = if (isEqualizer) colors.primary else colors.text
            )
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.size(44.dp)) {
            Icon(
                if (isSettings) Icons.Filled.ArrowBack else Icons.Filled.Settings,
                contentDescription = if (isSettings) "Назад" else "Настройки",
                tint = colors.primary
            )
        }
    }
}

@Composable
private fun BlobbyMascot(
    size: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit = {},
    mood: MascotMood = MascotMood.HAPPY,
    modifier: Modifier = Modifier
) {
    val bobDuration = when (mood) {
        MascotMood.DANCING -> 520
        MascotMood.EXCITED -> 700
        MascotMood.SLEEPY -> 2600
        MascotMood.THINKING, MascotMood.HAPPY -> 1700
    }
    val motion = rememberInfiniteTransition(label = "blobby-idle-$mood")
    val bob by motion.animateFloat(
        initialValue = if (mood == MascotMood.DANCING) -3.2f else -1.5f,
        targetValue = if (mood == MascotMood.DANCING) 3.4f else 2.0f,
        animationSpec = infiniteRepeatable(animation = tween(bobDuration), repeatMode = RepeatMode.Reverse),
        label = "blobby-bob"
    )
    val breathe by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = if (mood == MascotMood.EXCITED) 1.07f else 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (mood == MascotMood.SLEEPY) 2600 else 2100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blobby-breathe"
    )
    val sway by motion.animateFloat(
        initialValue = if (mood == MascotMood.DANCING) -4f else 0f,
        targetValue = if (mood == MascotMood.DANCING) 4f else 0f,
        animationSpec = infiniteRepeatable(animation = tween(650), repeatMode = RepeatMode.Reverse),
        label = "blobby-sway"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = bob; scaleX = breathe; scaleY = breathe; rotationZ = sway }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE6F3), Color(0xFFFFA7D0), Color(0xFFD96BA8), Color(0x887B477E)),
                    center = Offset(0.31f, 0.22f),
                    radius = size.value * 1.25f
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.58f), CircleShape)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.align(Alignment.TopStart).padding(start = size * 0.19f, top = size * 0.14f)
                .size(size * 0.24f).background(Color.White.copy(alpha = 0.62f), CircleShape)
        )
        if (mood == MascotMood.SLEEPY) {
            // Eyes closed: the blob really is napping on pause.
            Row(
                modifier = Modifier.offset(y = size * 0.035f),
                horizontalArrangement = Arrangement.spacedBy(size * 0.15f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(width = size * 0.115f, height = size * 0.03f).background(Color(0xFF4B284A), RoundedCornerShape(50)))
                Box(Modifier.size(width = size * 0.115f, height = size * 0.03f).background(Color(0xFF4B284A), RoundedCornerShape(50)))
            }
            Text(
                "Z",
                color = Color(0xFF4B284A).copy(alpha = 0.75f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = size * 0.10f, end = size * 0.16f)
            )
        } else {
            Row(
                modifier = Modifier.offset(y = size * 0.035f),
                horizontalArrangement = Arrangement.spacedBy(size * 0.18f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
                Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
            }
        }
        Box(
            Modifier.offset(y = size * 0.17f).size(width = size * 0.16f, height = size * 0.075f)
                .background(Color(0xFF8B385D), RoundedCornerShape(50))
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = size * 0.13f, bottom = size * 0.23f)
                .size(size * 0.12f).background(Color.White.copy(alpha = 0.28f), CircleShape)
        )
    }
}
@Composable
private fun TrackArtwork(track: TrackEntry, size: androidx.compose.ui.unit.Dp, colors: GlitchPalette) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
        contentAlignment = Alignment.Center
    ) {
        if (track.artworkUri != null) {
            AsyncImage(
                model = track.artworkUri,
                contentDescription = "Обложка альбома",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(size * 0.46f))
        }
    }
}

@Composable
private fun TrackRow(
    track: TrackEntry,
    index: Int,
    selected: Boolean,
    colors: GlitchPalette,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth()
                .semantics {
                    role = Role.Button
                    contentDescription = "Воспроизвести ${track.title}, ${track.artist}"
                }
                .clickable(onClick = onClick)
                .padding(vertical = 9.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(track, 48.dp, colors)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    track.title,
                    color = if (selected) colors.primary else colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                )
                Text(
                    listOfNotNull(track.artist, track.album).joinToString(" · "),
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                )
            }
            if (trailing != null) trailing()
            else if (selected) Icon(Icons.Filled.GraphicEq, contentDescription = "Сейчас играет", tint = colors.primary)
            else Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести", tint = colors.muted)
        }
        DividerLine(colors = colors)
    }
}

@Composable
private fun DividerLine(colors: GlitchPalette) {
    Box(
        Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp)
            .background(colors.border.copy(alpha = 0.50f))
    )
}

private val coverTintCache = mutableMapOf<String, Color>()

private fun darken(color: Color, factor: Float): Color =
    Color(color.red * factor, color.green * factor, color.blue * factor, color.alpha)

/** Average non-extreme color of an artwork URL, or null when unavailable. */
private fun dominantColor(url: String): Color? = runCatching {
    val conn = URL(url).openConnection() as? HttpURLConnection ?: return null
    conn.connectTimeout = 8_000
    conn.readTimeout = 8_000
    conn.instanceFollowRedirects = true
    conn.inputStream.use { input ->
        val bmp = BitmapFactory.decodeStream(input) ?: return null
        val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        for (x in 0 until small.width) {
            for (y in 0 until small.height) {
                val px = small.getPixel(x, y)
                val cr = android.graphics.Color.red(px)
                val cg = android.graphics.Color.green(px)
                val cb = android.graphics.Color.blue(px)
                val mx = maxOf(cr, cg, cb)
                if (mx < 40 || mx > 235) continue
                rSum += cr
                gSum += cg
                bSum += cb
                count++
            }
        }
        if (count == 0L) null
        else Color((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
    }
}.getOrNull()

@Composable
private fun rememberCoverTint(url: String?): Color? {
    if (url.isNullOrBlank()) return null
    var tint by remember(url) { mutableStateOf(coverTintCache[url]) }
    LaunchedEffect(url) {
        if (tint == null) {
            val computed = withContext(Dispatchers.IO) { dominantColor(url) }
            if (computed != null) {
                coverTintCache[url] = computed
                tint = computed
            }
        }
    }
    return tint
}

@Composable
private fun SectionHeader(title: String, subtitle: String, colors: GlitchPalette) {
    Column {
        Text(title, color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = colors.muted, fontSize = 11.sp)
    }
}

@Composable
private fun CoverImage(url: String?, colors: GlitchPalette, cornerRadiusDp: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun HeroCard(item: OnlineCatalogItem, colors: GlitchPalette, onClick: () -> Unit) {
    val tint = rememberCoverTint(item.artworkUrl)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd)))
    ) {
        if (!item.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.artworkUrl,
                contentDescription = "Обложка: ${item.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.Center).size(72.dp)
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.82f))
                )
            )
        )
        if (tint != null) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(tint.copy(alpha = 0.30f), Color.Transparent))
                )
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = colors.primary,
            modifier = Modifier.align(Alignment.TopStart).padding(14.dp)
        ) {
            Text(
                "№1 В ТРЕНДЕ",
                color = colors.onPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp).fillMaxWidth(0.78f)
        ) {
            Text(
                item.title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                item.creator,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            item.badge?.let { badge ->
                Spacer(Modifier.height(6.dp))
                Text(badge, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1)
            }
        }
        Surface(
            shape = CircleShape,
            color = colors.primary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Слушать ${item.title}",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickAction(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    colors: GlitchPalette,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ChartRow(rank: Int, item: OnlineCatalogItem, colors: GlitchPalette, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "№$rank",
                color = colors.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(36.dp)
            )
            CoverImage(item.artworkUrl, colors, 12f, Modifier.size(52.dp))
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    color = colors.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    item.creator,
                    color = colors.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.badge?.let { badge ->
                    Text(badge, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Слушать ${item.title}",
                tint = colors.primary
            )
        }
    }
}

@Composable
private fun CoverCard(item: OnlineCatalogItem, colors: GlitchPalette, onClick: () -> Unit) {
    Column(modifier = Modifier.width(132.dp).clickable(onClick = onClick)) {
        CoverImage(item.artworkUrl, colors, 18f, Modifier.size(132.dp))
        Spacer(Modifier.height(7.dp))
        Text(
            item.title,
            color = colors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            item.creator,
            color = colors.muted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        item.badge?.let { badge ->
            Text(badge, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CoverGridCell(modifier: Modifier, item: OnlineCatalogItem, colors: GlitchPalette, onClick: () -> Unit) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        CoverImage(item.artworkUrl, colors, 16f, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(6.dp))
        Text(
            item.title,
            color = colors.text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            item.creator,
            color = colors.muted,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlaylistCard(playlist: ExtractorPlaylist, colors: GlitchPalette, onClick: () -> Unit) {
    Column(modifier = Modifier.width(148.dp).clickable(onClick = onClick)) {
        CoverImage(playlist.artworkUrl, colors, 18f, Modifier.size(148.dp))
        Spacer(Modifier.height(7.dp))
        Text(
            playlist.title,
            color = colors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            playlist.owner,
            color = colors.muted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (playlist.trackIds.isNotEmpty()) {
            Text("${playlist.trackIds.size} треков", color = colors.muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SourceRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    colors: GlitchPalette,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surface,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = colors.muted, fontSize = 11.sp)
            }
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.primary)
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    greeting: String,
    trending: List<OnlineCatalogItem>,
    legends: List<OnlineCatalogItem>,
    playlists: List<ExtractorPlaylist>,
    isPlaying: Boolean,
    mascotEnabled: Boolean,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSpotify: () -> Unit,
    onPlayQueue: (List<OnlineCatalogItem>, OnlineCatalogItem) -> Unit,
    onOpenPlaylist: (ExtractorPlaylist) -> Unit,
    onMascotSpeak: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (mascotEnabled) {
                BlobbyMascot(
                    size = 58.dp,
                    onTap = onMascotSpeak,
                    mood = MascotBrain.moodFor(isPlaying = isPlaying)
                )
            } else {
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = colors.surfaceStrong,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
                    }
                }
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(greeting, color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Миллионы треков независимых артистов из каталога Audius. Включайте — цвета подстроятся под обложку.",
                    color = colors.muted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        if (trending.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceStrong,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Каталог Audius недоступен", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Нет сети или каталог пуст. Локальная музыка и скачанное доступны в медиатеке.",
                        color = colors.muted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(13.dp))
                    Button(onClick = onOpenLibrary, shape = RoundedCornerShape(15.dp)) {
                        Icon(Icons.Filled.LibraryMusic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Открыть медиатеку")
                    }
                }
            }
        } else {
            val hero = trending.first()
            HeroCard(hero, colors) { onPlayQueue(trending, hero) }

            SectionHeader("Быстрый старт", "Популярное прямо сейчас", colors)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Modifier.weight(1f), Icons.Filled.Search, "Поиск", colors) { onOpenSearch() }
                QuickAction(Modifier.weight(1f), Icons.Filled.LibraryMusic, "Медиатека", colors) { onOpenLibrary() }
                QuickAction(Modifier.weight(1f), Icons.Filled.Shuffle, "Случайное", colors) {
                    onPlayQueue(trending, trending.random())
                }
                QuickAction(Modifier.weight(1f), Icons.Filled.GraphicEq, "Spotify", colors) { onOpenSpotify() }
            }

            SectionHeader("В тренде на этой неделе", "Свежий чарт открытой платформы Audius", colors)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                trending.drop(1).take(6).forEachIndexed { index, item ->
                    ChartRow(rank = index + 2, item = item, colors = colors) { onPlayQueue(trending, item) }
                }
            }

            val carousel = trending.drop(7).take(8)
            if (carousel.isNotEmpty()) {
                SectionHeader("Что слушает Audius", "Популярное прямо сейчас", colors)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(carousel) { item ->
                        CoverCard(item, colors) { onPlayQueue(trending, item) }
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            SectionHeader("Плейлисты недели", "Подборки от артистов и кураторов", colors)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(playlists) { playlist ->
                    PlaylistCard(playlist, colors) { onOpenPlaylist(playlist) }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLibrary),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Офлайн-студия", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Скачанное и локальное — играет без сети",
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Открыть медиатеку", tint = colors.primary)
            }
        }

        if (trending.size > 15) {
            val fresh = trending.drop(15).take(9)
            SectionHeader("Свежий андеграунд", "Открытия, о которых ещё не знают", colors)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                fresh.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { item ->
                            CoverGridCell(Modifier.weight(1f), item, colors) { onPlayQueue(trending, item) }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (legends.isNotEmpty()) {
            SectionHeader("Хиты всех времён", "Самые популярные треки за всю историю Audius", colors)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(legends) { item ->
                    CoverCard(item, colors) { onPlayQueue(legends, item) }
                }
            }
        }

        SectionHeader("Музыкальные источники", "Онлайн и локальная музыка", colors)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SourceRow(
                icon = Icons.Filled.PlayCircle,
                tint = Color(0xFFFF4545),
                title = "YouTube",
                subtitle = "Поиск видео и музыкальных выступлений",
                colors = colors
            ) { onOpenSearch() }
            SourceRow(
                icon = Icons.Filled.GraphicEq,
                tint = Color(0xFF4DE28B),
                title = "Spotify",
                subtitle = "Сохранённые треки и Web Player",
                colors = colors
            ) { onOpenSpotify() }
            SourceRow(
                icon = Icons.Filled.LibraryMusic,
                tint = colors.secondary,
                title = "Локальная музыка",
                subtitle = "Файлы, альбомы, плейлисты и загрузки",
                colors = colors
            ) { onOpenLibrary() }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LibraryScreen(
    modifier: Modifier,
    tracks: List<TrackEntry>,
    currentUri: Uri?,
    colors: GlitchPalette,
    preset: VisualPreset,
    playlists: List<StoredPlaylist>,
    queueCount: Int,
    favorites: List<FavoriteTrack>,
    onPlayFavorite: (FavoriteTrack) -> Unit,
    listeningHistory: List<PlayedTrack>,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit
) {
    var librarySection by remember { mutableStateOf(LibrarySection.TRACKS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Медиатека", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("${tracks.size} ${trackWord(tracks.size)} · локальные файлы", color = colors.muted, fontSize = 11.sp)
            }
            IconButton(onClick = onScan) {
                Icon(Icons.Filled.FolderOpen, contentDescription = "Просканировать устройство", tint = colors.primary)
            }
            IconButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = "Добавить файлы", tint = colors.primary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                LibrarySection.TRACKS to "Треки",
                LibrarySection.PLAYLISTS to "Плейлисты",
                LibrarySection.FAVORITES to "Избранное",
                LibrarySection.HISTORY to "История"
            ).forEach { (section, label) ->
                Button(
                    onClick = { librarySection = section },
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (librarySection == section) colors.primary else colors.surfaceStrong,
                        contentColor = if (librarySection == section) colors.onPrimary else colors.text
                    )
                ) { Text(label, maxLines = 1, fontSize = 11.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (librarySection == LibrarySection.PLAYLISTS) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Твои подборки", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(playlists.size.toString() + " плейлист(ов) · " + queueCount + " трек(ов) в очереди", color = colors.muted, fontSize = 11.sp)
                }
                Button(
                    onClick = { playlistName = ""; showCreateDialog = true },
                    enabled = queueCount > 0
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Из очереди")
                }
            }
            Spacer(Modifier.height(8.dp))
            if (playlists.isEmpty()) {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Плейлистов пока нет", color = colors.text, fontWeight = FontWeight.Bold)
                        Text(
                            if (queueCount == 0) "Добавь музыку в очередь, затем сохрани её как плейлист." else "Сохрани текущую очередь — подборка останется на устройстве.",
                            color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { playlistName = ""; showCreateDialog = true }, enabled = queueCount > 0) {
                            Text("Создать из очереди")
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).clickable { onPlayPlaylist(playlist.id) }.padding(vertical = 5.dp)
                                ) {
                                    Text(playlist.name, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(playlist.tracks.size.toString() + " " + trackWord(playlist.tracks.size) + " · нажми, чтобы слушать", color = colors.muted, fontSize = 11.sp)
                                }
                                IconButton(onClick = { onPlayPlaylist(playlist.id) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести " + playlist.name, tint = colors.primary)
                                }
                                IconButton(onClick = { onAddQueueToPlaylist(playlist.id) }, enabled = queueCount > 0) {
                                    Icon(Icons.Filled.Add, contentDescription = "Добавить очередь в " + playlist.name, tint = colors.text)
                                }
                                IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить " + playlist.name, tint = colors.muted)
                                }
                            }
                        }
                    }
                }
            }
        } else if (librarySection == LibrarySection.HISTORY) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Недавно прослушано", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${listeningHistory.size} записей · только на этом устройстве", color = colors.muted, fontSize = 11.sp)
                }
                IconButton(onClick = onClearHistory, enabled = listeningHistory.isNotEmpty()) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Очистить историю", tint = if (listeningHistory.isNotEmpty()) colors.primary else colors.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (listeningHistory.isEmpty()) {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("История пока пуста", color = colors.text, fontWeight = FontWeight.Bold)
                        Text("Запущенные композиции появятся здесь автоматически — даже если приложение свёрнуто.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(listeningHistory, key = { it.uri + "#" + it.playedAt }) { entry ->
                        TrackRow(
                            track = TrackEntry(
                                uri = Uri.parse(entry.uri),
                                title = entry.title,
                                artist = entry.artist,
                                album = entry.album,
                                artworkUri = entry.artworkUri?.let { Uri.parse(it) }
                            ),
                            index = 0,
                            selected = entry.uri == currentUri?.toString(),
                            colors = colors,
                            onClick = { onPlayHistoryItem(entry) },
                            trailing = {
                                Text(
                                    formatHistoryTime(entry.playedAt),
                                    color = colors.muted,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(start = 5.dp)
                                )
                            }
                        )
                    }
                }
            }
        } else if (librarySection == LibrarySection.FAVORITES) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Избранное", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${favorites.size} трек(ов) · сердечко в плеере добавляет сюда", color = colors.muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (favorites.isEmpty()) {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.FavoriteBorder, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Пока пусто", color = colors.text, fontWeight = FontWeight.Bold)
                        Text("Открой плеер и нажми сердечко у трека — он останется здесь, даже после перезапуска.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(favorites, key = { it.uri }) { favorite ->
                        TrackRow(
                            track = TrackEntry(
                                uri = Uri.parse(favorite.uri),
                                title = favorite.title,
                                artist = favorite.artist,
                                album = favorite.album,
                                artworkUri = favorite.artworkUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                            ),
                            index = 0,
                            selected = favorite.uri == currentUri?.toString(),
                            colors = colors,
                            onClick = { onPlayFavorite(favorite) },
                            trailing = {
                                Icon(Icons.Filled.Favorite, contentDescription = "В избранном", tint = colors.primary, modifier = Modifier.size(20.dp))
                            }
                        )
                    }
                }
            }
        } else if (tracks.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                preset = preset,
                shape = RoundedCornerShape(24.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Пока нет композиций", color = colors.text, fontWeight = FontWeight.Bold)
                    Text("Медиатека автоматически собирается из локальных аудиофайлов. Дай доступ к музыке или выбери нужные файлы вручную.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Сканировать устройство") }
                    Button(
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
                    ) { Text("Выбрать файлы вручную") }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                itemsIndexed(tracks, key = { _, track -> track.uri.toString() }) { index, track ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = track.uri == currentUri,
                        colors = colors,
                        onClick = { onPlay(index) }
                    )
                }
            }
        }
    }
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Новый плейлист") },
            text = {
                Column {
                    Text("Сохраним текущую очередь в локальную подборку.", color = colors.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it.take(60) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Название плейлиста") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(playlistName)
                        showCreateDialog = false
                        playlistName = ""
                    },
                    enabled = playlistName.isNotBlank() && queueCount > 0
                ) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PlayerScreen(
    modifier: Modifier,
    player: Player?,
    title: String,
    artist: String,
    artworkUri: Uri?,
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    positionMs: Float,
    durationMs: Float,
    isScrubbing: Boolean,
    scrubPosition: Float,
    colors: GlitchPalette,
    preset: VisualPreset,
    hasTrack: Boolean,
    queue: List<TrackEntry>,
    currentIndex: Int,
    onQueueItemSelected: (Int) -> Unit,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onPickAudio: () -> Unit,
    onOpenSourceLink: (String) -> Unit,
    onMascotSpeak: () -> Unit,
    playerStyle: PlayerStyle,
    cornerFactor: Float,
    mascotEnabled: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    sleepDeadlineMs: Long,
    onSleepTimerSelected: (Long) -> Unit
) {
    val styleTokens = playerStyle.tokens
    val isSoundCloudTrack = player?.currentMediaItem?.mediaId?.startsWith("soundcloud:") == true
    val isAudiusTrack = player?.currentMediaItem?.mediaId?.startsWith("audius:") == true
    val soundCloudPermalink = player?.currentMediaItem
        ?.takeIf { it.mediaId.startsWith("soundcloud:") }
        ?.mediaMetadata?.albumTitle?.toString()
        ?.takeIf { it.startsWith("https://soundcloud.com/") }
    val isExpressive = preset == VisualPreset.MATERIAL3_EXPRESSIVE
    val playMotion = if (isExpressive) {
        MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    } else {
        spring<Float>(dampingRatio = 0.78f, stiffness = 520f)
    }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.04f else 1f,
        animationSpec = playMotion,
        label = "play-button-spring"
    )
    var swipeAccumPx by remember { mutableFloatStateOf(0f) }
    var showLyrics by remember { mutableStateOf(false) }
    var lyricsResult by remember(title, artist) { mutableStateOf<LyricsResult?>(null) }
    var lyricsLoading by remember(title, artist) { mutableStateOf(false) }
    var sleepNowMs by remember(sleepDeadlineMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepDeadlineMs) {
        while (sleepDeadlineMs > 0L) {
            sleepNowMs = System.currentTimeMillis()
            delay(1_000)
        }
    }
    LaunchedEffect(showLyrics, title, artist) {
        if (showLyrics && lyricsResult == null && !lyricsLoading) {
            lyricsLoading = true
            lyricsResult = LyricsApi.fetch(
                artist = artist.substringBefore(" ·").trim(),
                title = title
            )
            lyricsLoading = false
        }
    }

    val coverTint = if (playerStyle == PlayerStyle.LIQUID_WAVE) {
        rememberCoverTint(artworkUri?.toString())
    } else {
        null
    }
    val screenBrush: Brush? = when (playerStyle) {
        PlayerStyle.LIQUID_WAVE -> Brush.verticalGradient(
            listOf(darken(coverTint ?: styleTokens.backgroundTop, 0.55f), styleTokens.backgroundTop, styleTokens.backgroundBottom)
        )
        PlayerStyle.AURA -> Brush.verticalGradient(listOf(styleTokens.backgroundTop, styleTokens.backgroundBottom))
        else -> null
    }
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .then(if (screenBrush != null) Modifier.background(screenBrush) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlitchPanel(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            colors = colors,
            preset = preset,
            shape = if (isExpressive) RoundedCornerShape(38.dp, 28.dp, 38.dp, 28.dp) else RoundedCornerShape(34.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(if (isExpressive) 17.dp else 20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((LocalConfiguration.current.screenHeightDp.dp * 0.30f).coerceIn(185.dp, 278.dp))
                        .pointerInput(player, hasTrack) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (hasTrack) {
                                        if (swipeAccumPx < -140f) onNext()
                                        else if (swipeAccumPx > 140f) onPrevious()
                                    }
                                    swipeAccumPx = 0f
                                },
                                onDragCancel = { swipeAccumPx = 0f }
                            ) { change, dragAmount ->
                                change.consume()
                                swipeAccumPx += dragAmount
                            }
                        }
                        .clip(RoundedCornerShape((styleTokens.artRadiusDp * cornerFactor).dp))
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkUri != null) {
                        AsyncImage(
                            model = artworkUri,
                            contentDescription = "Обложка альбома",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (artworkUri == null) {
                        if (mascotEnabled) {
                            BlobbyMascot(
                                size = if (isExpressive) 78.dp else 70.dp,
                                onTap = onMascotSpeak,
                                mood = MascotBrain.moodFor(isPlaying = isPlaying)
                            )
                        } else {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(64.dp))
                        }
                    } else if (mascotEnabled && isPlaying) {
                        BlobbyMascot(
                            size = 38.dp,
                            onTap = onMascotSpeak,
                            mood = MascotMood.DANCING,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier.align(if (isExpressive) Alignment.TopStart else Alignment.TopEnd).padding(13.dp),
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text(
                            if (playerStyle == PlayerStyle.GLITCHIK) "NOW PLAYING" else playerStyle.title.uppercase(Locale.ROOT),
                            color = Color.White.copy(alpha = 0.86f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.0.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                    Text(
                        "GLITCHIK",
                        modifier = Modifier.align(Alignment.BottomStart).padding(17.dp),
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp
                    )
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    title,
                    color = colors.text,
                    fontSize = if (isExpressive) 23.sp else 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(artist, color = colors.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))

                val currentPositionForBar = if (isScrubbing) scrubPosition else positionMs
                val progressFraction = if (durationMs > 0f) (currentPositionForBar / durationMs).coerceIn(0f, 1f) else 0f
                val seekToFraction: (Float) -> Unit = { fraction ->
                    if (hasTrack && player != null && durationMs > 0f) {
                        if (!isScrubbing) onScrubStart()
                        onScrub(fraction.coerceIn(0f, 1f) * durationMs)
                        onScrubEnd()
                    }
                }
                when (styleTokens.progress) {
                    PlayerProgressStyle.WAVEFORM -> WaveformProgressBar(
                        fraction = progressFraction,
                        accent = styleTokens.accent,
                        inactive = colors.border,
                        enabled = hasTrack && player != null && durationMs > 0f,
                        onSeekFraction = seekToFraction
                    )
                    PlayerProgressStyle.THICK -> ThickProgressBar(
                        fraction = progressFraction,
                        accent = styleTokens.accent,
                        accent2 = styleTokens.accent2,
                        inactive = colors.border,
                        enabled = hasTrack && player != null && durationMs > 0f,
                        onSeekFraction = seekToFraction
                    )
                    PlayerProgressStyle.LINEAR -> Slider(
                        value = currentPositionForBar.coerceIn(0f, durationMs.coerceAtLeast(1f)),
                        onValueChange = {
                            if (!isScrubbing) onScrubStart()
                            onScrub(it)
                        },
                        onValueChangeFinished = onScrubEnd,
                        valueRange = 0f..durationMs.coerceAtLeast(1f),
                        enabled = hasTrack && player != null && durationMs > 0f,
                        colors = SliderDefaults.colors(
                            thumbColor = styleTokens.accent,
                            activeTrackColor = styleTokens.accent,
                            inactiveTrackColor = colors.border
                        )
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(if (isScrubbing) scrubPosition else positionMs), color = colors.muted, fontSize = 11.sp)
                    Text(formatTime(durationMs), color = colors.muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, enabled = hasTrack) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать", tint = if (isShuffle) colors.primary else colors.muted)
                    }
                    IconButton(onClick = onPrevious, enabled = hasTrack) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = colors.text, modifier = Modifier.size(31.dp))
                    }
                    Surface(
                        shape = when (styleTokens.controlShape) {
                            PlayerControlShape.PILL -> RoundedCornerShape(50)
                            PlayerControlShape.ROUNDED -> RoundedCornerShape(24.dp, 35.dp, 24.dp, 35.dp)
                            PlayerControlShape.CIRCLE -> CircleShape
                        },
                        color = colors.primary,
                        modifier = Modifier
                            .then(
                                if (styleTokens.controlShape == PlayerControlShape.PILL) {
                                    Modifier.width(100.dp).height(62.dp)
                                } else {
                                    Modifier.size(if (isExpressive) 76.dp else 70.dp)
                                }
                            )
                            .graphicsLayer { scaleX = playScale; scaleY = playScale }
                            .clickable(enabled = hasTrack, onClick = onTogglePlay)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(39.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, enabled = hasTrack) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = colors.text, modifier = Modifier.size(31.dp))
                    }
                    IconButton(onClick = onToggleRepeat, enabled = hasTrack) {
                        Icon(Icons.Filled.Repeat, contentDescription = "Повторять очередь", tint = if (repeatMode == Player.REPEAT_MODE_ALL) colors.primary else colors.muted)
                    }
                }
                Text(
                    when {
                        !hasTrack -> "Выбери трек"
                        isPlaying -> "Нажми, чтобы поставить на паузу"
                        else -> "Нажми, чтобы продолжить"
                    },
                    color = colors.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleFavorite, enabled = hasTrack) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                            tint = if (isFavorite) colors.primary else colors.muted,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    TextButton(onClick = { showLyrics = !showLyrics }, enabled = hasTrack) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (showLyrics) "Скрыть текст" else "Текст песни", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = colors.muted, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Сон", color = colors.muted, fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0L to "Выкл", 15L to "15 мин", 30L to "30 мин", 60L to "60 мин").forEach { (minutes, label) ->
                        val selected = if (minutes == 0L) sleepDeadlineMs == 0L else sleepDeadlineMs > System.currentTimeMillis()
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) colors.primary.copy(alpha = 0.22f) else colors.surfaceStrong,
                            border = BorderStroke(1.dp, if (selected) colors.primary else colors.border),
                            modifier = Modifier.clickable { onSleepTimerSelected(minutes) }
                        ) {
                            Text(
                                label,
                                color = if (selected) colors.primary else colors.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (sleepDeadlineMs > 0L) {
                        val remainingSec = ((sleepDeadlineMs - sleepNowMs).coerceAtLeast(0L) / 1000L).toInt()
                        Text(
                            "Осталось ${remainingSec / 60}:${(remainingSec % 60).toString().padStart(2, '0')}",
                            color = colors.primary,
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.CenterVertically).padding(start = 4.dp)
                        )
                    }
                }
                if (showLyrics) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp).padding(14.dp)) {
                            val result = lyricsResult
                            when {
                                lyricsLoading -> Text("Ищу текст песни…", color = colors.muted, fontSize = 12.sp)
                                result == null || result.isEmpty -> Text(
                                    "Текст для этого трека не нашёлся в базе LRCLIB.",
                                    color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp
                                )
                                result.syncedLines.isNotEmpty() -> {
                                    val activeIndex = LrcParser.indexAt(
                                        result.syncedLines,
                                        (if (isScrubbing) scrubPosition else positionMs).toLong()
                                    )
                                    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                                        result.syncedLines.forEachIndexed { index, line ->
                                            val isActive = index == activeIndex
                                            Text(
                                                line.text,
                                                color = if (isActive) colors.primary else colors.muted,
                                                fontSize = if (isActive) 15.sp else 13.sp,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                                lineHeight = 20.sp,
                                                modifier = Modifier.padding(vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                else -> Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                                    result.plainLines.forEach { line ->
                                        Text(line, color = colors.muted, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(15.dp))
        Button(
            onClick = onPickAudio,
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text),
            border = BorderStroke(1.dp, colors.border),
            shape = if (isExpressive) RoundedCornerShape(22.dp, 30.dp, 22.dp, 30.dp) else RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Добавить аудиофайлы", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(13.dp))
        Text(
            when {
                isSoundCloudTrack -> "SoundCloud · онлайн-поток через Media3"
                isAudiusTrack -> "Audius · онлайн-поток через Media3 · автор указан выше"
                hasTrack -> "Локальная очередь · Media3"
                else -> "Выбери композицию в медиатеке"
            },
            color = colors.muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        soundCloudPermalink?.let { permalink ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenSourceLink(permalink) }
                    .padding(vertical = 9.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = "SoundCloud", tint = Color(0xFFFF6A22))
                Spacer(Modifier.width(8.dp))
                Text(
                    "SoundCloud · оригинал трека и автор",
                    color = colors.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Text("Открыть", color = colors.primary, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Далее в очереди", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${queue.size} композиций в текущем списке", color = colors.muted, fontSize = 11.sp)
            }
            TextButton(onClick = onPickAudio) { Text("Добавить") }
        }
        val upcoming = queue.indices.filter { it > currentIndex }.take(4)
        if (upcoming.isEmpty()) {
            Text(
                if (queue.isEmpty()) "Очередь пока пуста." else "Это последний трек в очереди. Добавь музыку, чтобы продолжить.",
                color = colors.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            upcoming.forEach { index ->
                TrackRow(
                    track = queue[index], index = index, selected = false,
                    colors = colors, onClick = { onQueueItemSelected(index) }
                )
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun WaveformProgressBar(
    fraction: Float,
    accent: Color,
    inactive: Color,
    enabled: Boolean,
    onSeekFraction: (Float) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val barCount = 44
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .then(
                if (enabled) {
                    Modifier.pointerInput(widthPx) {
                        detectTapGestures { offset ->
                            onSeekFraction((offset.x / widthPx).coerceIn(0f, 1f))
                        }
                    }
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until barCount) {
                val wave = ((index * 37 + 11) % 13) / 12f
                val isPlayed = (index + 0.5f) / barCount <= fraction
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((10f + wave * 30f).dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isPlayed) accent else inactive.copy(alpha = 0.55f))
                )
            }
        }
    }
}

@Composable
private fun ThickProgressBar(
    fraction: Float,
    accent: Color,
    accent2: Color,
    inactive: Color,
    enabled: Boolean,
    onSeekFraction: (Float) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .then(
                if (enabled) {
                    Modifier.pointerInput(widthPx) {
                        detectTapGestures { offset ->
                            onSeekFraction((offset.x / widthPx).coerceIn(0f, 1f))
                        }
                    }
                } else Modifier
            )
            .then(
                if (enabled) {
                    Modifier.pointerInput(widthPx) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            onSeekFraction((change.position.x / widthPx).coerceIn(0f, 1f))
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(inactive.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(accent, accent2)))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(28.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            )
        }
    }
}

@Composable
private fun MiniPlayerBar(
    title: String,
    artist: String,
    isPlaying: Boolean,
    hasTrack: Boolean,
    progressFraction: Float,
    artworkUri: Uri?,
    colors: GlitchPalette,
    preset: VisualPreset,
    cornerFactor: Float = 1f,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val shape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) RoundedCornerShape(22.dp, 28.dp, 22.dp, 28.dp) else RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = shape,
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border),
        tonalElevation = 2.dp
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().height(66.dp).padding(start = 9.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape((12f * cornerFactor).dp))
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkUri != null) {
                        AsyncImage(
                            model = artworkUri,
                            contentDescription = "Обложка текущего трека",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(11.dp))
                Column(
                    modifier = Modifier.weight(1f).fillMaxSize().clickable(onClick = onOpen),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onOpen, enabled = hasTrack, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.Album, contentDescription = "Открыть плеер", tint = colors.muted, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onTogglePlay, enabled = hasTrack, modifier = Modifier.size(42.dp)) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                        tint = colors.primary,
                        modifier = Modifier.size(27.dp)
                    )
                }
            }
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp)
                    .background(colors.border.copy(alpha = 0.45f))
            ) {
                Box(
                    Modifier.fillMaxWidth(progressFraction.coerceIn(0f, 1f)).fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(colors.secondary, colors.primary)))
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerRail(
    title: String,
    artist: String,
    artworkUri: Uri?,
    isPlaying: Boolean,
    hasTrack: Boolean,
    progressFraction: Float,
    colors: GlitchPalette,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit
) {
    Surface(
        modifier = Modifier.width(72.dp).fillMaxHeight().padding(vertical = 8.dp, horizontal = 5.dp),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("NOW", color = colors.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd)))
                    .clickable(onClick = onOpen),
                contentAlignment = Alignment.Center
            ) {
                if (artworkUri != null) {
                    AsyncImage(
                        model = artworkUri,
                        contentDescription = "Обложка текущего трека",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(top = 10.dp)) {
                Text(title, color = colors.text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Spacer(Modifier.height(3.dp))
                Text(artist, color = colors.muted, fontSize = 8.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
            Box(
                Modifier.width(3.dp).height(64.dp).clip(CircleShape).background(colors.border.copy(alpha = 0.55f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    Modifier.fillMaxWidth().fillMaxHeight(progressFraction.coerceIn(0f, 1f)).clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(colors.secondary, colors.primary)))
                )
            }
            IconButton(onClick = onTogglePlay, enabled = hasTrack, modifier = Modifier.size(42.dp)) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                    tint = colors.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchScreen(
    modifier: Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
    colors: GlitchPalette,
    preset: VisualPreset,
    state: OnlineSearchState,
    library: List<TrackEntry>,
    searchHistory: List<String>,
    onSearch: (String) -> Unit,
    onOpenSpotify: () -> Unit,
    onPlayItem: (OnlineCatalogItem) -> Unit,
    onOpenProviderLink: (String) -> Unit,
    onPlayLocalTrack: (TrackEntry) -> Unit,
    onDownloadItem: (OnlineCatalogItem) -> Unit
) {
    val localMatches = remember(query, library) {
        if (query.isBlank()) {
            emptyList()
        } else {
            library.map { track ->
                track to SearchIntelligence.scoreTrack(
                    query,
                    SearchableTrack(title = track.title, artist = track.artist, album = track.album)
                )
            }.filter { (_, score) -> score > 0f }
                .sortedByDescending { (_, score) -> score }
                .take(8)
        }
    }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Поиск", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Один запрос · локальная музыка и четыре каталога · понимает опечатки и неверную раскладку", color = colors.muted, fontSize = 12.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Название трека, исполнителя или видео") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearch(query) }),
            shape = RoundedCornerShape(if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) 22.dp else 18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                cursorColor = colors.primary,
                focusedLeadingIconColor = colors.primary,
                unfocusedLeadingIconColor = colors.muted
            )
        )
        Spacer(Modifier.height(9.dp))
        Button(
            onClick = { onSearch(query) },
            enabled = query.isNotBlank() && !state.loading,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (state.loading) "Ищу в источниках…" else "Искать везде")
        }
        if (query.isNotBlank()) {
            SearchIntelligence.suggestion(query)?.let { suggestion ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clickable { onQueryChange(suggestion) },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(
                        "Имели в виду: $suggestion",
                        color = colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        } else if (searchHistory.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Недавние запросы", color = colors.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            searchHistory.take(5).forEach { past ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onQueryChange(past) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(9.dp))
                    Text(past, color = colors.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenSpotify,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp)
        ) { Text("Подключить или проверить Spotify") }

        if (state.loading) {
            Text("Отправляю запросы к API…", color = colors.primary, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
        } else if (state.query.isNotBlank()) {
            Text(state.message, color = colors.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
        }

        state.spotifyMessage?.let {
            ProviderStatusLine("Spotify", it, colors)
        }
        state.youtubeMessage?.let {
            ProviderStatusLine("YouTube", it, colors)
        }
        state.soundCloudMessage?.let {
            ProviderStatusLine("SoundCloud", it, colors)
        }
        state.audiusMessage?.let {
            ProviderStatusLine("Audius", it, colors)
        }

        if (query.isNotBlank() && localMatches.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
                Text("На устройстве", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                localMatches.forEach { (track, _) ->
                    TrackRow(
                        track = track,
                        index = 0,
                        selected = false,
                        colors = colors,
                        onClick = { onPlayLocalTrack(track) }
                    )
                }
        }

        if (state.items.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Результаты", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            state.items.forEach { item ->
                CatalogResultCard(
                    item = item,
                    colors = colors,
                    onPlay = { onPlayItem(item) },
                    onOpenOriginal = { onOpenProviderLink(item.permalinkUrl) },
                    onDownload = if (item.source == CatalogSource.AUDIUS && item.downloadable) {
                        { onDownloadItem(item) }
                    } else null
                )
            }
        } else if (state.query.isNotBlank() && !state.loading && state.spotifyMessage == null &&
            state.youtubeMessage == null && state.soundCloudMessage == null
        ) {
            Text("Источники не вернули результатов.", color = colors.muted, fontSize = 12.sp)
        }

        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ProviderStatusLine(
    provider: String,
    message: String,
    colors: GlitchPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(provider, color = colors.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(82.dp))
        Text(message, color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CatalogResultCard(
    item: OnlineCatalogItem,
    colors: GlitchPalette,
    onPlay: () -> Unit,
    onOpenOriginal: () -> Unit,
    onDownload: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.artworkUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.artworkUrl,
                            contentDescription = "Обложка: ${item.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            if (item.kind == CatalogItemKind.VIDEO) Icons.Filled.PlayCircle else Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.source.label, color = colors.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        item.title,
                        color = colors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.creator,
                        color = colors.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.collection?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            item.attribution?.let {
                Text(it, color = colors.muted, fontSize = 9.sp, lineHeight = 13.sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                item.durationMs?.let {
                    Text(formatTime(it.toFloat()), color = colors.muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                } ?: Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenOriginal, enabled = item.permalinkUrl.isNotBlank()) {
                    Text("Источник")
                }
                if (onDownload != null) {
                    TextButton(onClick = onDownload) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Скачать")
                    }
                }
                Button(
                    onClick = onPlay,
                    enabled = when (item.source) {
                        CatalogSource.SPOTIFY, CatalogSource.YOUTUBE -> true
                        CatalogSource.SOUNDCLOUD, CatalogSource.AUDIUS -> item.playable
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        when (item.source) {
                            CatalogSource.SPOTIFY -> "Локальный файл"
                            CatalogSource.YOUTUBE -> "Смотреть"
                            CatalogSource.SOUNDCLOUD -> if (item.playable) "Играть" else "Недоступно"
                            CatalogSource.AUDIUS -> if (item.playable) "Играть" else "Недоступно"
                        },
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun EqualizerScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    state: EqualizerUiState,
    preset: VisualPreset,
    onEnabledChange: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())
    ) {
        Text("Эквалайзер", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            "Системный аудиоэффект Android для текущей аудиосессии Глитчика.",
            color = colors.muted,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(14.dp))

        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Системный эквалайзер", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(state.status, color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
                }
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                    enabled = state.available
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        if (!state.available || state.bands.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                preset = preset,
                shape = RoundedCornerShape(22.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(9.dp))
                    Text(
                        if (
                            state.status.contains("недоступен", ignoreCase = true) ||
                            state.status.contains("занят", ignoreCase = true)
                        ) "Эффект недоступен" else "Ожидается аудиосессия",
                        color = colors.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Запусти локальную композицию. Глитчик запросит параметры системного эквалайзера; число полос и диапазон регулировки определяет Android на этом устройстве.",
                        color = colors.muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }
        } else {
            Text(
                state.bands.size.toString() + " полос · диапазон " +
                    (state.minLevelMb / 100f).toInt() + "… " +
                    (state.maxLevelMb / 100f).toInt() + " dB",
                color = colors.muted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(5.dp))
            state.bands.forEach { band ->
                val frequencyLabel = if (band.centerFrequencyHz >= 1_000) {
                    String.format(Locale.getDefault(), "%.1f kHz", band.centerFrequencyHz / 1_000f)
                } else {
                    band.centerFrequencyHz.toString() + " Hz"
                }
                val gainLabel = String.format(Locale.getDefault(), "%+.1f dB", band.levelMb / 100f)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            frequencyLabel,
                            modifier = Modifier.weight(1f),
                            color = colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(gainLabel, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = band.levelMb.toFloat().coerceIn(
                            state.minLevelMb.toFloat(),
                            state.maxLevelMb.toFloat()
                        ),
                        onValueChange = { value ->
                            onBandLevelChange(band.index, value.roundToInt())
                        },
                        valueRange = state.minLevelMb.toFloat()..state.maxLevelMb.toFloat(),
                        enabled = state.available
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Ползунки управляют реальными полосами системного эффекта. Значения сохраняются на устройстве и применяются к текущей аудиосессии.",
                color = colors.muted,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun QueueScreen(
    modifier: Modifier,
    queue: List<TrackEntry>,
    currentIndex: Int,
    colors: GlitchPalette,
    preset: VisualPreset,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onClear: () -> Unit,
    title: String = "Очередь"
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${queue.size} ${trackWord(queue.size)}", color = colors.muted, fontSize = 12.sp)
            }
            IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Добавить", tint = colors.text) }
            IconButton(onClick = onClear, enabled = queue.isNotEmpty()) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Очистить очередь", tint = colors.primary) }
        }
        Spacer(Modifier.height(10.dp))
        if (queue.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Здесь пока тихо", color = colors.text, fontWeight = FontWeight.SemiBold)
                    Text("Добавь аудиофайлы, чтобы собрать очередь", color = colors.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAdd) { Text("Выбрать музыку") }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                itemsIndexed(queue, key = { index, track -> "${track.uri}#${index}" }) { index, track ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = index == currentIndex,
                        colors = colors,
                        onClick = { onPlay(index) },
                        trailing = {
                            Text(
                                "${index + 1}",
                                color = if (index == currentIndex) colors.primary else colors.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    selectedPreset: VisualPreset,
    onPresetSelected: (VisualPreset) -> Unit,
    accentChoice: AccentChoice,
    onAccentChoiceSelected: (AccentChoice) -> Unit,
    surfaceTreatment: SurfaceTreatment,
    onSurfaceTreatmentSelected: (SurfaceTreatment) -> Unit,
    miniPlayerPlacement: MiniPlayerPlacement,
    onMiniPlayerPlacementSelected: (MiniPlayerPlacement) -> Unit,
    youtubeApiKey: String,
    soundCloudGatewayUrl: String,
    onSaveOnlineSettings: (String, String) -> Unit,
    onOpenSpotify: () -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    playerStyle: PlayerStyle,
    onPlayerStyleChange: (PlayerStyle) -> Unit,
    cornerFactor: Float,
    onCornerFactorChange: (Float) -> Unit,
    surfaceAlpha: Float,
    onSurfaceAlphaChange: (Float) -> Unit,
    mascotEnabled: Boolean,
    onMascotEnabledChange: (Boolean) -> Unit,
    mascotVolume: Float,
    onMascotVolumeChange: (Float) -> Unit,
    mascotChattiness: Float,
    onMascotChattinessChange: (Float) -> Unit,
    onResetDesign: () -> Unit,
    onUndoDesign: () -> Unit,
    onExportDesign: () -> String,
    onImportDesign: (String) -> Boolean,
    onOpenConnect: () -> Unit
) {
    var youtubeKeyInput by remember(youtubeApiKey) { mutableStateOf(youtubeApiKey) }
    var soundCloudGatewayInput by remember(soundCloudGatewayUrl) { mutableStateOf(soundCloudGatewayUrl) }
    var directMediaUrl by remember { mutableStateOf("") }
    var confirmsRights by remember { mutableStateOf(false) }
    var wifiOnly by remember { mutableStateOf(true) }
    var designImportText by remember { mutableStateOf("") }
    val settingsContext = LocalContext.current
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Design Studio", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("Собирай собственный стиль из независимых элементов", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))

        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = selectedPreset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Text("Подключение Spotify", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                "Вход через официальный экран Spotify. После подключения Глитчик сможет получать профиль и данные медиатеки в пределах выданных разрешений.",
                color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
            )
            Spacer(Modifier.height(11.dp))
            Button(
                onClick = onOpenSpotify,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("Настроить подключение")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Это не включает воспроизведение защищённых Spotify-потоков внутри Глитчика.",
                color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
            )
        }

        Spacer(Modifier.height(15.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = selectedPreset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Text("Glitchik Connect", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                "Устройства с Глитчиком в одной локальной сети: передача трека, очереди и позиции, управление с телефона на телефон. Сопряжение по PIN-коду, канал шифруется AES-GCM и ключом из PBKDF2.",
                color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
            )
            Spacer(Modifier.height(11.dp))
            Button(
                onClick = onOpenConnect,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Icon(Icons.Filled.Cast, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Открыть Connect")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Audius в поиске работает без ключей. SoundCloud по-прежнему требует ваш gateway с секретом на сервере.",
                color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
            )
        }

        Spacer(Modifier.height(15.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = selectedPreset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Text("Онлайн-источники", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                "API-ответы отображаются в нативном поиске Глитчика. Секреты сторонних сервисов не хранятся в APK.",
                color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = youtubeKeyInput,
                onValueChange = { youtubeKeyInput = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("YouTube Data API v3 key") },
                placeholder = { Text("AIza…") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.primary,
                    unfocusedLabelColor = colors.muted
                )
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = soundCloudGatewayInput,
                onValueChange = { soundCloudGatewayInput = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("SoundCloud gateway HTTPS URL") },
                placeholder = { Text("https://…workers.dev") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.primary,
                    unfocusedLabelColor = colors.muted
                )
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onSaveOnlineSettings(youtubeKeyInput, soundCloudGatewayInput) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить источники") }
            Spacer(Modifier.height(5.dp))
            Text(
                "YouTube Data API v3 ищет видео категории «Музыка» и возвращает метаданные/ID, но не аудиофайлы. Отдельного публичного YouTube Music API для стороннего Android-плеера нет; просмотр остаётся в официальном YouTube player. Для SoundCloud нужен API-доступ (создание нового приложения сейчас может требовать Artist Pro) и отдельный HTTPS gateway: Client Secret хранится только на сервере, никогда не в APK.",
                color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = colors.primary)
            Spacer(Modifier.width(9.dp))
            Text("Основа интерфейса", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Это не готовые копии музыкальных сервисов: это два независимых движка оформления, поверх которых можно менять отдельные элементы.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(11.dp))
        VisualPreset.entries.forEach { preset ->
            PresetCard(preset = preset, selected = selectedPreset == preset, onClick = { onPresetSelected(preset) })
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(10.dp))
        Text("Акцентный цвет", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        AccentChoice.entries.forEach { choice ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .clickable { onAccentChoiceSelected(choice) }
                    .padding(vertical = 9.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(25.dp).clip(CircleShape).background(Brush.linearGradient(listOf(choice.primary, choice.secondary))))
                Spacer(Modifier.width(11.dp))
                Text(choice.title, color = colors.text, modifier = Modifier.weight(1f), fontSize = 14.sp)
                if (choice == accentChoice) Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Материал поверхностей", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        SurfaceTreatment.entries.forEach { treatment ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .clickable { onSurfaceTreatmentSelected(treatment) }
                    .padding(vertical = 10.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(treatment.title, color = colors.text, modifier = Modifier.weight(1f), fontSize = 14.sp)
                if (treatment == surfaceTreatment) Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Положение мини-плеера", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Выбери, где панель управления будет находиться на главных экранах.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(8.dp))
        MiniPlayerPlacement.entries.forEach { placement ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp)
                    .clickable { onMiniPlayerPlacementSelected(placement) },
                shape = RoundedCornerShape(17.dp),
                color = if (placement == miniPlayerPlacement) colors.primary.copy(alpha = 0.13f) else colors.surface,
                border = BorderStroke(1.dp, if (placement == miniPlayerPlacement) colors.primary.copy(alpha = 0.55f) else colors.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(placement.title, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(placement.description, color = colors.muted, fontSize = 10.sp)
                    }
                    if (placement == miniPlayerPlacement) {
                        Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Стиль плеера", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Собственная геометрия экрана «Сейчас играет»: форма обложки и кнопок, ползунок, акценты всей темы. На старых Android стеклянные эффекты заменены градиентными бликами.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(9.dp))
        PlayerStyle.entries.forEach { style ->
            val tokens = style.tokens
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .clickable { onPlayerStyleChange(style) }
                    .padding(vertical = 8.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(tokens.artRadiusDp.coerceIn(2f, 22f).dp))
                        .background(Brush.linearGradient(listOf(tokens.accent, tokens.accent2, tokens.backgroundBottom))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(18.dp)
                            .clip(if (tokens.controlShape == PlayerControlShape.CIRCLE) CircleShape else RoundedCornerShape(7.dp))
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(style.title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(style.description, color = colors.muted, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (style == playerStyle) Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Скругление обложек", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Множитель ×${String.format(Locale.getDefault(), "%.2f", cornerFactor)} — действует на плеер и мини-плеер.", color = colors.muted, fontSize = 11.sp)
        Slider(
            value = cornerFactor,
            onValueChange = onCornerFactorChange,
            valueRange = 0.4f..2f,
            colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary)
        )
        Text("Прозрачность поверхностей", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Множитель ×${String.format(Locale.getDefault(), "%.2f", surfaceAlpha)} — чем ниже, тем прозрачнее стекло.", color = colors.muted, fontSize = 11.sp)
        Slider(
            value = surfaceAlpha,
            onValueChange = onSurfaceAlphaChange,
            valueRange = 0.2f..2f,
            colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary)
        )

        Spacer(Modifier.height(10.dp))
        Text("Пресеты студии", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Экспорт копирует весь дизайн одной строкой в буфер обмена — пришлите её себе на другое устройство или сохраните. Импорт применяет такую же строку.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onUndoDesign, modifier = Modifier.weight(1f)) { Text("Отменить", fontSize = 11.sp) }
            OutlinedButton(onClick = onResetDesign, modifier = Modifier.weight(1f)) { Text("Сбросить", fontSize = 11.sp) }
        }
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val exported = onExportDesign()
                    val clipboard = settingsContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("glitchik-design", exported))
                    Toast.makeText(settingsContext, "Пресет дизайна скопирован в буфер обмена", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            ) { Text("Экспорт", fontSize = 11.sp) }
            OutlinedButton(
                onClick = {
                    val clipboard = settingsContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clipText = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.coerceToText(settingsContext)?.toString().orEmpty()
                    if (clipText.isNotBlank()) designImportText = clipText
                },
                modifier = Modifier.weight(1f)
            ) { Text("Вставить", fontSize = 11.sp) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = designImportText,
            onValueChange = { designImportText = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Строка пресета для импорта") },
            singleLine = false,
            minLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.muted
            )
        )
        Spacer(Modifier.height(7.dp))
        Button(
            onClick = {
                val imported = onImportDesign(designImportText)
                Toast.makeText(
                    settingsContext,
                    if (imported) "Пресет дизайна применён" else "Не удалось прочитать строку пресета",
                    Toast.LENGTH_SHORT
                ).show()
            },
            enabled = designImportText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Импортировать пресет") }

        Spacer(Modifier.height(20.dp))
        Text("Блобби — маскот", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Круглый розовый шарик: танцует под музыку, спит на паузе, думает в поиске и радуется скачиваниям. Говорит по-русски голосом Android TTS.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (mascotEnabled) {
                BlobbyMascot(size = 54.dp, mood = MascotMood.HAPPY)
            } else {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.muted, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Блобби", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Нажми на Блобби в приложении — он поздоровается.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
            Switch(checked = mascotEnabled, onCheckedChange = onMascotEnabledChange)
        }
        if (mascotEnabled) {
            Spacer(Modifier.height(10.dp))
            Text("Громкость голоса · ${(mascotVolume * 100).toInt()}%", color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = mascotVolume,
                onValueChange = onMascotVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary)
            )
            Text("Болтливость · ${(mascotChattiness * 100).toInt()}%", color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = mascotChattiness,
                onValueChange = onMascotChattinessChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary)
            )
            Text("0% — Блобби молчит сам, но отвечает на касания. 100% — комментирует почти всё.", color = colors.muted, fontSize = 10.sp)
        }

        Spacer(Modifier.height(17.dp))
        Text("Загрузка аудио и видео", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Вставь прямую HTTPS-ссылку именно на файл, который разрешено сохранять. Глитчик скачивает исходные байты без перекодирования и искусственного ограничения размера. Доступное качество определяется самим файлом по ссылке.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Аудио: MP3, M4A, AAC, WAV, FLAC, OGG, OPUS. Видео: MP4, M4V, MKV, WEBM, MOV, AVI, 3GP, MPEG.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = directMediaUrl,
            onValueChange = { directMediaUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Прямая HTTPS-ссылка на аудио или видео") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.muted
            )
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
            Column(modifier = Modifier.weight(1f)) {
                Text("Только Wi-Fi", color = colors.text, fontSize = 12.sp)
                Text("Рекомендуется для больших файлов", color = colors.muted, fontSize = 10.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = confirmsRights, onCheckedChange = { confirmsRights = it })
            Text("У меня есть право скачать и хранить этот файл", color = colors.muted, fontSize = 11.sp)
        }
        Button(
            onClick = { onDownloadUrl(directMediaUrl.trim(), wifiOnly) },
            enabled = confirmsRights && directMediaUrl.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("Скачать оригинальный файл")
        }
        Text(
            "Spotify, YouTube, SoundCloud, Яндекс Музыка и VK: нельзя скачивать защищённые потоки или извлекать из них медиа. Официальные офлайн-функции сервиса остаются внутри самого сервиса.",
            color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
        )

        Spacer(Modifier.height(17.dp))
        Text("Что дальше", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        InfoTile("Локальное воспроизведение", "Media3 · фоновая сессия · Play/Pause · очередь", Icons.Filled.GraphicEq, colors)
        InfoTile("Сервисы", "Подключения будут добавляться отдельными адаптерами с проверкой разрешённых функций", Icons.Filled.FolderOpen, colors)
        InfoTile("YouTube", "Поиск и просмотр открываются в официальном приложении или браузере; фон и скачивание не обходятся", Icons.Filled.PlayCircle, colors)
        Spacer(Modifier.height(12.dp))
        Text(
            "Оформление сохраняется на устройстве. Названия и логотипы сторонних сервисов не копируются; будущие подключения будут обозначаться как независимые интеграции. Скачивание сервисных потоков и обход ограничений не выполняются.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun ConnectScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    peers: List<ConnectPeer>,
    status: String,
    hosting: Boolean,
    pin: String,
    paired: Boolean,
    remoteState: String,
    currentTitle: String,
    currentArtist: String,
    currentUri: String,
    currentArtwork: String?,
    currentPositionMs: Long,
    currentDurationMs: Long,
    queueItems: List<ConnectQueueItem>,
    onHostingChange: (Boolean) -> Unit,
    onConnectToPeer: (ConnectPeer, String) -> Unit,
    onSend: (ConnectMessage) -> Unit,
    onDisconnect: () -> Unit
) {
    var pendingPeer by remember { mutableStateOf<ConnectPeer?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var seekMs by remember(currentPositionMs, currentDurationMs) { mutableFloatStateOf(currentPositionMs.toFloat()) }
    val ownName = "Glitchik · ${Build.MODEL.orEmpty().ifBlank { "это устройство" }}"

    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Connect", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Это устройство: $ownName", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Принимать сопряжения", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (hosting) "Видимость включена: другие устройства Глитчика увидят тебя в сети."
                        else "Включи, чтобы показать 6-значный PIN другому устройству.",
                        color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp
                    )
                }
                Switch(checked = hosting, onCheckedChange = onHostingChange)
            }
            if (hosting && pin.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("PIN-код для сопряжения", color = colors.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    pin.chunked(3).joinToString(" "),
                    color = colors.primary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
                Text("Введи этот код на другом устройстве. Код действует, пока включён хост.", color = colors.muted, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(12.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Text("Состояние", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(status, color = colors.muted, fontSize = 12.sp, lineHeight = 16.sp)
            if (paired) {
                Text("Сопряжено · канал AES-GCM", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (remoteState.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("Другое устройство: $remoteState", color = colors.text, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }

        if (paired) {
            Spacer(Modifier.height(14.dp))
            Text("Управление сопряжённым устройством", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { onSend(ConnectMessage.Control("play")) }, modifier = Modifier.weight(1f)) { Text("Играть", fontSize = 12.sp) }
                OutlinedButton(onClick = { onSend(ConnectMessage.Control("pause")) }, modifier = Modifier.weight(1f)) { Text("Пауза", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onSend(ConnectMessage.Control("previous")) }, modifier = Modifier.weight(1f)) { Text("Назад", fontSize = 12.sp) }
                OutlinedButton(onClick = { onSend(ConnectMessage.Control("next")) }, modifier = Modifier.weight(1f)) { Text("Вперёд", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(10.dp))
            Text("Передать на другое устройство", color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Сейчас играет здесь: $currentTitle — $currentArtist. Позиция ${formatTime(currentPositionMs.toFloat())} из ${formatTime(currentDurationMs.toFloat())}.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onSend(
                            ConnectMessage.PlayTrack(
                                title = currentTitle,
                                artist = currentArtist,
                                uri = currentUri,
                                artworkUrl = currentArtwork,
                                positionMs = currentPositionMs,
                                autoplay = true
                            )
                        )
                    },
                    enabled = currentUri.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("Текущий трек", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { onSend(ConnectMessage.SetQueue(queueItems, autoplay = false)) },
                    enabled = queueItems.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { Text("Очередь (${queueItems.size})", fontSize = 12.sp) }
            }
            if (currentDurationMs > 0L) {
                Spacer(Modifier.height(10.dp))
                Text("Перемотать там: ${formatTime(seekMs)}", color = colors.muted, fontSize = 11.sp)
                Slider(
                    value = seekMs.coerceIn(0f, currentDurationMs.toFloat()),
                    onValueChange = { seekMs = it },
                    onValueChangeFinished = { onSend(ConnectMessage.Control("seek", seekMs.toLong())) },
                    valueRange = 0f..currentDurationMs.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary)
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
                Text("Разорвать сопряжение", color = colors.primary)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Устройства рядом", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Включи хост на другом телефоне с Глитчиком, затем нажми «Сопряжить» и введи его PIN. Оба устройства должны быть в одной сети Wi-Fi/LAN.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(9.dp))
        if (peers.isEmpty()) {
            Text("Пока никого не видно. Идёт поиск по локальной сети…", color = colors.muted, fontSize = 12.sp)
        } else {
            peers.forEach { peer ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceStrong,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peer.name, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (peer.port > 0) "${peer.address} · принимает сопряжения" else "${peer.address} · хост выключен",
                                color = colors.muted, fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = { pinInput = ""; pendingPeer = peer },
                            enabled = !paired
                        ) { Text("Сопряжить", fontSize = 12.sp) }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Безопасность: дискавери в локальной сети открыто (как mDNS), но управление доступно только после PIN-сопряжения. Все команды дальше идут по AES-256-GCM с ключом из PBKDF2 (210 000 итераций) и случайной солью сессии. PIN из 6 цифр защищает от случайного перехвата в домашней сети; не используй Connect в недоверенных сетях.",
            color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
        )
        Spacer(Modifier.height(20.dp))
    }

    pendingPeer?.let { peer ->
        AlertDialog(
            onDismissRequest = { pendingPeer = null },
            title = { Text("Сопряжение с ${peer.name}") },
            text = {
                Column {
                    Text("Введи 6-значный PIN, который показывает другое устройство.", color = colors.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("PIN из 6 цифр") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val entered = pinInput
                        pendingPeer = null
                        if (entered.length == 6) onConnectToPeer(peer, entered)
                    },
                    enabled = pinInput.length == 6
                ) { Text("Сопряжить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPeer = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PresetCard(preset: VisualPreset, selected: Boolean, onClick: () -> Unit) {
    val isLiquid = preset == VisualPreset.LIQUID_GLASS
    val preview = if (isLiquid) {
        listOf(Color(0xFF604E83), Color(0xFF326B78), Color(0xFF1C2038))
    } else {
        listOf(Color(0xFF8C68C4), Color(0xFF587FA8), Color(0xFF61A58F))
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>(),
        label = "preset-card-motion"
    )
    Surface(
        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clickable(onClick = onClick).animateContentSize(),
        shape = if (isLiquid) RoundedCornerShape(25.dp) else RoundedCornerShape(19.dp, 29.dp, 19.dp, 29.dp),
        color = if (selected) Color(0x263EBAA0) else Color(0x14FFFFFF),
        border = BorderStroke(1.dp, if (selected) Color(0xFF9CE9DC) else Color(0x30FFFFFF))
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(width = 68.dp, height = 68.dp).clip(if (isLiquid) RoundedCornerShape(21.dp) else RoundedCornerShape(17.dp, 25.dp, 17.dp, 25.dp)).background(Brush.linearGradient(preview)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(33.dp),
                    shape = if (isLiquid) CircleShape else RoundedCornerShape(12.dp, 19.dp, 12.dp, 19.dp),
                    color = Color.White.copy(alpha = if (isLiquid) 0.24f else 0.30f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) { }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(preset.description, color = Color(0xFFC4BED0), fontSize = 11.sp, lineHeight = 15.sp)
                if (selected) {
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF9CE9DC), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Выбрано", color = Color(0xFF9CE9DC), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: GlitchPalette
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(13.dp))
            Column {
                Text(title, color = colors.text, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = colors.muted, fontSize = 11.sp)
            }
        }
    }
}

private fun greetingByTime(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 0..4 -> "Доброй ночи"
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        else -> "Добрый вечер"
    }
}

private fun formatHistoryTime(timestamp: Long): String =
    java.text.SimpleDateFormat("dd.MM · HH:mm", Locale.getDefault()).format(java.util.Date(timestamp))

private fun formatTime(milliseconds: Float): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0f) / 1000f).toLong()
    return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
}

private fun trackWord(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "трек"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "трека"
    else -> "треков"
}
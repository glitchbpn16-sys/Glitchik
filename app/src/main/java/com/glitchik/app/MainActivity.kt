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
import android.provider.OpenableColumns
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import com.glitchik.app.player.PlaybackTuningPolicy
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.ui.PlaybackToolsRow
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.security.SecureValueStore
import com.glitchik.app.playlists.LocalPlaylistStore
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.playlists.StoredPlaylistTrack
import com.glitchik.app.playlists.M3uPlaylistCodec
import com.glitchik.app.playlists.M3uPlaylistEntry
import com.glitchik.app.playlists.M3uPlaylistLocationPolicy
import com.glitchik.app.playlists.SmartPlaylistEngine
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.equalizer.EqualizerSettingsStore
import com.glitchik.app.ui.FloatingPlaybackPanel
import com.glitchik.app.ui.SpotifyNowPlayingScreen
import com.glitchik.app.ui.SpotifyShell
import com.glitchik.app.ui.SpotifyShellPage
import com.glitchik.app.ui.SpotifyLocalPlaybackUiState
import com.glitchik.app.ui.design.MetrolistCardItem
import com.glitchik.app.ui.design.MetrolistCardsGroup
import com.glitchik.app.ui.design.MetrolistFloatingTopAppBar
import com.glitchik.app.ui.design.MetrolistTopBarIconButton
import com.glitchik.app.equalizer.EqualizerUiState
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executor
import kotlin.math.roundToInt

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

private data class CatalogSearchSourceResult(
    val source: CatalogSource,
    val items: List<OnlineCatalogItem>,
    val error: String? = null
)

private suspend fun captureCatalogSource(
    source: CatalogSource,
    fallbackMessage: String,
    request: suspend () -> List<OnlineCatalogItem>
): CatalogSearchSourceResult = try {
    CatalogSearchSourceResult(source = source, items = request())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    CatalogSearchSourceResult(
        source = source,
        items = emptyList(),
        error = error.message?.takeIf(String::isNotBlank) ?: fallbackMessage
    )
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

private enum class MiniPlayerPlacement(val title: String, val description: String) {
    TOP("Сверху", "Под шапкой приложения"),
    BOTTOM("Снизу", "Над нижней навигацией"),
    LEFT("Слева", "Узкая боковая панель"),
    RIGHT("Справа", "Узкая боковая панель"),
    FLOATING("Плавающий", "Перетаскиваемая панель на любом экране")
}

private enum class VisualPreset(val designPreset: DesignVisualPreset) {
    LIQUID_GLASS(DesignVisualPreset.LIQUID_GLASS),
    MATERIAL3_EXPRESSIVE(DesignVisualPreset.MATERIAL3_EXPRESSIVE),
    NEO_BRUTALISM(DesignVisualPreset.NEO_BRUTALISM),
    SOFT_MINIMAL(DesignVisualPreset.SOFT_MINIMAL),
    Y2K(DesignVisualPreset.Y2K),
    NEUMORPHISM(DesignVisualPreset.NEUMORPHISM),
    AURORA(DesignVisualPreset.AURORA),
    OCEANIC(DesignVisualPreset.OCEANIC),
    SUNSET(DesignVisualPreset.SUNSET),
    FOREST(DesignVisualPreset.FOREST),
    MONOCHROME(DesignVisualPreset.MONOCHROME),
    PAPER(DesignVisualPreset.PAPER),
    GLASSMORPHISM(DesignVisualPreset.GLASSMORPHISM),
    FLAT_DESIGN(DesignVisualPreset.FLAT_DESIGN),
    RETRO_ARCADE(DesignVisualPreset.RETRO_ARCADE),
    INDUSTRIAL(DesignVisualPreset.INDUSTRIAL),
    PASTEL(DesignVisualPreset.PASTEL),
    HIGH_CONTRAST(DesignVisualPreset.HIGH_CONTRAST),
    SCANDI(DesignVisualPreset.SCANDI),
    HOLOGRAPHIC(DesignVisualPreset.HOLOGRAPHIC),
    DASHBOARD_PRO(DesignVisualPreset.DASHBOARD_PRO),
    ONE_UI_9(DesignVisualPreset.ONE_UI_9),
    YOUTUBE_MUSIC(DesignVisualPreset.YOUTUBE_MUSIC),
    YOUTUBE(DesignVisualPreset.YOUTUBE),
    SPOTIFY(DesignVisualPreset.SPOTIFY),
    MYSPOTI(DesignVisualPreset.MYSPOTI),
    SOUNDCLOUD(DesignVisualPreset.SOUNDCLOUD),
    WINDOWS_FLUENT(DesignVisualPreset.WINDOWS_FLUENT),
    LINUX_ADWAITA(DesignVisualPreset.LINUX_ADWAITA),
    OLED_MINT(DesignVisualPreset.OLED_MINT),
    SOFT_BLUE(DesignVisualPreset.SOFT_BLUE),
    EDGE_CYAN(DesignVisualPreset.EDGE_CYAN),
    RETRO_EMBER(DesignVisualPreset.RETRO_EMBER),
    SYMPHONY_VIOLET(DesignVisualPreset.SYMPHONY_VIOLET),
    CARBON_INDIGO(DesignVisualPreset.CARBON_INDIGO),
    PIXEL_LAVENDER(DesignVisualPreset.PIXEL_LAVENDER),
    MONO_TYPE(DesignVisualPreset.MONO_TYPE),
    TEAL_MINIMAL(DesignVisualPreset.TEAL_MINIMAL),
    SQUARE_AMBER(DesignVisualPreset.SQUARE_AMBER),
    PORCELAIN_DAY(DesignVisualPreset.PORCELAIN_DAY),
    SAKURA_PAPER(DesignVisualPreset.SAKURA_PAPER),
    CREAM_PAPER(DesignVisualPreset.CREAM_PAPER),
    ARCTIC_LIGHT(DesignVisualPreset.ARCTIC_LIGHT),
    MIST_BLUE(DesignVisualPreset.MIST_BLUE),
    CHALK_WHITE(DesignVisualPreset.CHALK_WHITE),
    MATCHA_GARDEN(DesignVisualPreset.MATCHA_GARDEN),
    FOREST_CANOPY(DesignVisualPreset.FOREST_CANOPY),
    DEEP_FOREST(DesignVisualPreset.DEEP_FOREST),
    SEA_GLASS(DesignVisualPreset.SEA_GLASS),
    OCEAN_DEPTH(DesignVisualPreset.OCEAN_DEPTH),
    DESERT_SAGE(DesignVisualPreset.DESERT_SAGE),
    STUDIO_GRAPHITE(DesignVisualPreset.STUDIO_GRAPHITE),
    HIFI_COPPER(DesignVisualPreset.HIFI_COPPER),
    WAVEFORM_AZURE(DesignVisualPreset.WAVEFORM_AZURE),
    VINYL_WARM(DesignVisualPreset.VINYL_WARM),
    CASSETTE_CHROME(DesignVisualPreset.CASSETTE_CHROME),
    MIXER_AMBER(DesignVisualPreset.MIXER_AMBER),
    PHONO_BURGUNDY(DesignVisualPreset.PHONO_BURGUNDY),
    CRT_PHOSPHOR(DesignVisualPreset.CRT_PHOSPHOR),
    DOS_AMBER(DesignVisualPreset.DOS_AMBER),
    TERMINAL_VIOLET(DesignVisualPreset.TERMINAL_VIOLET),
    VAPOR_DUSK(DesignVisualPreset.VAPOR_DUSK),
    RUBY_NIGHT(DesignVisualPreset.RUBY_NIGHT),
    LAVENDER_FOG(DesignVisualPreset.LAVENDER_FOG),
    AURORA_POLAR(DesignVisualPreset.AURORA_POLAR),
    SUNSET_PEACH(DesignVisualPreset.SUNSET_PEACH),
    COBALT_NOIR(DesignVisualPreset.COBALT_NOIR),;

    val title: String get() = designPreset.title
    val description: String get() = designPreset.description
    val expressive: Boolean get() = designPreset.isExpressive
    val cornerRadiusDp: Int get() = designPreset.radiusDp
    val palette: GlitchPalette get() = paletteFor(this)
}

private fun paletteFor(preset: VisualPreset): GlitchPalette {
    val source = designPaletteFor(preset.designPreset)
    return GlitchPalette(
        backgroundTop = source.backgroundTop,
        backgroundBottom = source.backgroundBottom,
        surface = source.surface,
        surfaceStrong = source.surfaceStrong,
        primary = source.primary,
        onPrimary = source.onPrimary,
        secondary = source.secondary,
        text = source.text,
        muted = source.muted,
        border = source.border,
        coverStart = source.primary,
        coverMiddle = source.secondary,
        coverEnd = source.surfaceStrong,
        nav = source.backgroundBottom.copy(alpha = 0.96f)
    )
}

private enum class AppTab(val title: String) {
    HOME("Главная"),
    NOW_PLAYING("Сейчас играет"),
    SEARCH("Поиск"),
    LIBRARY("Медиатека"),
    QUEUE("Очередь"),
    SETTINGS("Настройки"),
    EQUALIZER("Эквалайзер")
}

private enum class LibrarySection {
    TRACKS, PLAYLISTS, HISTORY, SMART_MIXES, SPOTIFY
}

private enum class SettingsSection(val title: String) {
    APPEARANCE("Внешний вид"),
    CONNECTIONS("Подключения"),
    STORAGE("Хранилище"),
    DOWNLOADS("Загрузки")
}

@UnstableApi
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
    private val catalogSearchRequestGate = CatalogSearchRequestGate()
    private var onlineSearchJob: Job? = null
    private lateinit var spotifyOAuthClient: com.glitchik.app.integration.SpotifyOAuthClient
    private lateinit var playlistStore: LocalPlaylistStore
    private lateinit var historyStore: ListeningHistoryStore
    private lateinit var equalizerSettingsStore: EqualizerSettingsStore
    private lateinit var secureValueStore: SecureValueStore
    private lateinit var providerLibraryStore: com.glitchik.app.integration.ProviderLibraryStore
    private val equalizerUiState = mutableStateOf(EqualizerUiState())
    private val spotifySavedTracksState = mutableStateOf<List<com.glitchik.app.integration.SpotifySavedTrack>>(emptyList())
    private val spotifyAccountState = mutableStateOf<com.glitchik.app.integration.SpotifyAccount?>(null)
    private val spotifySavedAlbumsState = mutableStateOf<List<com.glitchik.app.integration.SpotifySavedAlbum>>(emptyList())
    private val spotifyUserPlaylistsState = mutableStateOf<List<com.glitchik.app.integration.SpotifyUserPlaylist>>(emptyList())
    private val spotifyRemotePlaybackState = mutableStateOf<com.glitchik.app.integration.SpotifyRemotePlaybackState?>(null)
    private val spotifyPlaybackSelectedState = mutableStateOf(false)
    private val spotifyRecentlyPlayedState = mutableStateOf<List<com.glitchik.app.integration.SpotifyRecentlyPlayedTrack>>(emptyList())
    private val spotifyPlaylistTracksState = mutableStateOf<List<com.glitchik.app.integration.SpotifyPlaylistTrack>>(emptyList())
    private val spotifyAlbumTracksState = mutableStateOf<List<com.glitchik.app.integration.SpotifyPlaylistTrack>>(emptyList())
    private val spotifySelectedPlaylistState = mutableStateOf<com.glitchik.app.integration.SpotifyUserPlaylist?>(null)
    private val spotifySelectedAlbumState = mutableStateOf<com.glitchik.app.integration.SpotifySavedAlbum?>(null)
    private val spotifyLibraryLoadingState = mutableStateOf(false)
    private val spotifySyncProgressState = mutableStateOf<String?>(null)
    private val spotifyLibraryErrorState = mutableStateOf<String?>(null)
    private val spotifyVolumeErrorState = mutableStateOf<String?>(null)
    private var spotifySyncJob: Job? = null
    private var spotifyPlaybackPollingJob: Job? = null
    private val equalizerPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runOnUiThread { refreshEqualizerUiState() }
    }
    private val visualPresetState = mutableStateOf(VisualPreset.SPOTIFY)
    private val miniPlayerPlacementState = mutableStateOf(MiniPlayerPlacement.FLOATING)
    private val floatingPanelPositionState = mutableStateOf(FloatingPanelPosition(0.86f, 0.76f))
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingTracks: List<TrackEntry> = emptyList()
    private var libraryScanThread: Thread? = null
    private var pendingM3uExportPlaylistId: String? = null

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

    private val openM3uPlaylist = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(::importM3uPlaylist)
    }

    private val createM3uPlaylist = registerForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val playlistId = pendingM3uExportPlaylistId
        pendingM3uExportPlaylistId = null
        if (uri != null && playlistId != null) exportM3uPlaylist(playlistId, uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NewPipeExtractorClient.initialize()
        playlistStore = LocalPlaylistStore(applicationContext)
        spotifyOAuthClient = com.glitchik.app.integration.SpotifyOAuthClient(applicationContext)
        providerLibraryStore = com.glitchik.app.integration.ProviderLibraryStore(applicationContext)
        spotifySavedTracksState.value = providerLibraryStore.loadSpotifyTracks()
        spotifySavedAlbumsState.value = providerLibraryStore.loadSpotifyAlbums()
        spotifyUserPlaylistsState.value = providerLibraryStore.loadSpotifyPlaylists()
        playlistsState.value = playlistStore.loadAll()
        historyStore = ListeningHistoryStore(applicationContext)
        refreshListeningHistory()
        equalizerSettingsStore = EqualizerSettingsStore(applicationContext)
        equalizerUiState.value = equalizerSettingsStore.readUiState()
        equalizerSettingsStore.preferences.registerOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        secureValueStore = SecureValueStore(applicationContext)

        // Move non-secret UI options into their own backup-safe preferences file.
        // The legacy file may contain an old plaintext YouTube API key.
        val legacyPrefs = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
        val prefs = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
        if (!prefs.contains("visual_preset") && legacyPrefs.contains("visual_preset")) {
            prefs.edit().putString("visual_preset", legacyPrefs.getString("visual_preset", null)).apply()
        }
        if (!prefs.contains("mini_player_placement") && legacyPrefs.contains("mini_player_placement")) {
            prefs.edit().putString("mini_player_placement", legacyPrefs.getString("mini_player_placement", null)).apply()
        }
        if (!prefs.contains("soundcloud_gateway_url") && legacyPrefs.contains("soundcloud_gateway_url")) {
            prefs.edit().putString("soundcloud_gateway_url", legacyPrefs.getString("soundcloud_gateway_url", null)).apply()
        }

        // Migrate old plaintext API credentials only after encrypted storage can read them back.
        val legacyYoutubeKey = legacyPrefs.getString("youtube_data_api_key", "").orEmpty()
        var secureYoutubeKey = runCatching {
            secureValueStore.get(YOUTUBE_API_KEY_NAME)
        }.getOrNull()
        if (secureYoutubeKey.isNullOrBlank() && legacyYoutubeKey.isNotBlank()) {
            val migrated = runCatching {
                secureValueStore.put(YOUTUBE_API_KEY_NAME, legacyYoutubeKey)
                secureValueStore.get(YOUTUBE_API_KEY_NAME) == legacyYoutubeKey
            }.getOrDefault(false)
            if (migrated) {
                legacyPrefs.edit().remove("youtube_data_api_key").commit()
                secureYoutubeKey = legacyYoutubeKey
            } else {
                Toast.makeText(
                    this,
                    "Не удалось перенести YouTube API key в Android Keystore. Старое значение сохранено для повторной попытки.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else if (!secureYoutubeKey.isNullOrBlank() && legacyYoutubeKey.isNotBlank()) {
            // Recover from an interrupted previous migration: keep only the encrypted copy.
            legacyPrefs.edit().remove("youtube_data_api_key").commit()
        }

        val savedPreset = prefs
            .getString("visual_preset", VisualPreset.SPOTIFY.name)
        val migratedPreset = when (savedPreset) {
            "MUSIC_AXS_GRAYSCALE" -> VisualPreset.MONOCHROME.name
            "MUSIC_AXS_CYAN" -> VisualPreset.OCEANIC.name
            "MUSIC_AXS_EMBER" -> VisualPreset.SUNSET.name
            "MUSIC_AXS_AETHER" -> VisualPreset.AURORA.name
            "MUSIC_AXS_PHOSPHOR" -> VisualPreset.FOREST.name
            "MUSIC_AXS_CHALK" -> VisualPreset.SOFT_MINIMAL.name
            "MUSIC_AXS_SOLEIL" -> VisualPreset.Y2K.name
            "MUSIC_AXS_BORDO" -> VisualPreset.NEO_BRUTALISM.name
            "MUSIC_AXS_VOID" -> VisualPreset.STUDIO_GRAPHITE.name
            else -> savedPreset
        }
        visualPresetState.value = VisualPreset.entries.firstOrNull { it.name == migratedPreset }
            ?: VisualPreset.SPOTIFY
        youtubeApiKeyState.value = secureYoutubeKey
            ?: legacyYoutubeKey.takeIf { it.isNotBlank() }.orEmpty()
        soundCloudGatewayUrlState.value = prefs.getString("soundcloud_gateway_url", "").orEmpty()
        miniPlayerPlacementState.value = MiniPlayerPlacement.entries.firstOrNull {
            it.name == prefs.getString("mini_player_placement", MiniPlayerPlacement.FLOATING.name)
        } ?: MiniPlayerPlacement.FLOATING
        floatingPanelPositionState.value = normalizeFloatingPanelPosition(
            prefs.getFloat("floating_panel_x", 0.86f),
            prefs.getFloat("floating_panel_y", 0.76f)
        )

        setContent {
            GlitchikApp(
                player = controllerState.value,
                queue = queueState.value,
                library = libraryState.value,
                playlists = playlistsState.value,
                listeningHistory = historyState.value,
                spotifySavedTracks = spotifySavedTracksState.value,
                spotifyAccount = spotifyAccountState.value,
                spotifySavedAlbums = spotifySavedAlbumsState.value,
                spotifyUserPlaylists = spotifyUserPlaylistsState.value,
                spotifyRemotePlayback = spotifyRemotePlaybackState.value,
                spotifyPlaybackSelected = spotifyPlaybackSelectedState.value,
                spotifyRecentlyPlayed = spotifyRecentlyPlayedState.value,
                spotifyPlaylistTracks = spotifyPlaylistTracksState.value,
                spotifyAlbumTracks = spotifyAlbumTracksState.value,
                spotifySelectedPlaylist = spotifySelectedPlaylistState.value,
                spotifySelectedAlbum = spotifySelectedAlbumState.value,
                spotifyLibraryLoading = spotifyLibraryLoadingState.value,
                spotifySyncProgress = spotifySyncProgressState.value,
                spotifyLibraryError = spotifyLibraryErrorState.value,
                spotifyVolumeError = spotifyVolumeErrorState.value,
                onSpotifyRefresh = { refreshSpotifySessionAndLibrary(force = true) },
                onSpotifySelectPlaylist = ::openSpotifyPlaylist,
                onSpotifySelectAlbum = ::openSpotifyAlbum,
                onSpotifyPlayTrackUri = ::playSpotifyRemoteTrack,
                onSpotifyPlayTrackList = ::playSpotifyRemoteTracks,
                onSpotifyPlayContext = ::playSpotifyRemoteContext,
                onSpotifyTogglePlayback = ::toggleSpotifyPlayback,
                onSpotifyPrevious = ::spotifyPrevious,
                onSpotifyNext = ::spotifyNext,
                onSpotifySeek = ::spotifySeek,
                onSpotifyVolume = ::spotifyVolume,
                onSpotifyShuffle = ::spotifyShuffle,
                onSpotifyRepeat = ::spotifyRepeat,
                onlineSearch = onlineSearchState.value,
                youtubeApiKey = youtubeApiKeyState.value,
                soundCloudGatewayUrl = soundCloudGatewayUrlState.value,
                visualPreset = visualPresetState.value,
                miniPlayerPlacement = miniPlayerPlacementState.value,
                floatingPanelPosition = floatingPanelPositionState.value,
                onFloatingPanelPositionChange = ::saveFloatingPanelPosition,
                onVisualPresetChange = ::saveVisualPreset,
                onMiniPlayerPlacementChange = ::saveMiniPlayerPlacement,
                onDownloadUrl = { url, wifiOnly -> downloadAuthorizedMedia(url, wifiOnly) },
                onDownloadCatalogItem = ::downloadCatalogItem,
                onSaveOnlineSettings = ::saveOnlineSettings,
                onSearchOnline = ::searchOnline,
                onPlayCatalogItem = ::playCatalogItem,
                onPlaySpotifyTrack = ::playSavedSpotifyTrack,
                onOpenProviderLink = ::openProviderLink,
                onPickAudio = { openAudio.launch(arrayOf("audio/*")) },
                onPlayQueueItem = ::playQueueItem,
                onPlayLibraryItem = ::playLibraryItem,
                onCreatePlaylist = ::createPlaylistFromQueue,
                onImportPlaylistM3u = ::launchM3uImport,
                onExportPlaylistM3u = ::launchM3uExport,
                onPlayPlaylist = ::playSavedPlaylist,
                onAddQueueToPlaylist = ::addQueueToPlaylist,
                onDeletePlaylist = ::deletePlaylist,
                onPlayHistoryItem = ::playHistoryItem,
                onClearHistory = ::clearListeningHistory,
                equalizerUiState = equalizerUiState.value,
                onEqualizerEnabledChange = ::setEqualizerEnabled,
                onEqualizerBandLevelChange = ::setEqualizerBandLevel,
                onRecordPlayback = ::recordPlaybackHistory,
                onLocalPlaybackSelected = { spotifyPlaybackSelectedState.value = false },
                onScanLibrary = ::requestLibraryScan,
                onAddAudio = { openAudio.launch(arrayOf("audio/*")) },
                onClearQueue = ::clearQueue,
                onRemoveQueueItem = ::removeQueueItem,
                onOpenYoutubeSearch = ::openYoutubeSearch,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        if (::providerLibraryStore.isInitialized) {
            spotifySavedTracksState.value = providerLibraryStore.loadSpotifyTracks()
        }
        refreshListeningHistory()
        connectController()
        if (hasAudioPermission()) scanLocalAudio()
    }
    override fun onResume() {
        super.onResume()
        refreshSpotifySessionAndLibrary()
        startSpotifyPlaybackPolling()
    }

    override fun onPause() {
        spotifyPlaybackPollingJob?.cancel()
        spotifyPlaybackPollingJob = null
        super.onPause()
    }

    override fun onDestroy() {
        spotifySyncJob?.cancel()
        spotifyPlaybackPollingJob?.cancel()
        libraryScanThread?.interrupt()
        libraryScanThread = null
        onlineScope.cancel()
        equalizerSettingsStore.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        super.onDestroy()
    }

    private suspend fun <T> syncSpotifySection(
        name: String,
        failures: MutableList<String>,
        request: suspend () -> T,
        onSuccess: (T) -> Unit
    ) {
        try {
            onSuccess(request())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            failures += "$name: " + (error.message ?: "ошибка синхронизации")
        }
    }

    private fun refreshSpotifySessionAndLibrary(force: Boolean = false) {
        if (spotifySyncJob?.isActive == true) {
            if (!force) return
            spotifySyncJob?.cancel()
        }
        spotifySyncJob = onlineScope.launch {
            spotifyLibraryLoadingState.value = true
            spotifyLibraryErrorState.value = null
            spotifySyncProgressState.value = "Проверка аккаунта Spotify…"
            val failures = mutableListOf<String>()
            try {
                val account = spotifyOAuthClient.getStoredAccount()
                spotifyAccountState.value = account
                if (account == null) {
                    spotifyPlaybackSelectedState.value = false
                    spotifyRemotePlaybackState.value = null
                    spotifyRecentlyPlayedState.value = emptyList()
                    spotifySavedTracksState.value = emptyList()
                    spotifySavedAlbumsState.value = emptyList()
                    spotifyUserPlaylistsState.value = emptyList()
                    spotifyPlaylistTracksState.value = emptyList()
                    spotifyAlbumTracksState.value = emptyList()
                    spotifySelectedPlaylistState.value = null
                    spotifySelectedAlbumState.value = null
                    spotifyVolumeErrorState.value = null
                    spotifyLibraryErrorState.value = null
                    providerLibraryStore.clearSpotifyTracks()
                    providerLibraryStore.clearSpotifyAlbums()
                    providerLibraryStore.clearSpotifyPlaylists()
                    return@launch
                }

                spotifySyncProgressState.value = "Синхронизация любимых треков…"
                syncSpotifySection("Треки", failures, {
                    spotifyOAuthClient.getSavedTracks { loaded, total ->
                        spotifySyncProgressState.value = "Треки: $loaded из $total"
                    }
                }) { values ->
                    spotifySavedTracksState.value = values
                    providerLibraryStore.saveSpotifyTracks(values)
                }

                spotifySyncProgressState.value = "Загрузка альбомов…"
                syncSpotifySection("Альбомы", failures, {
                    spotifyOAuthClient.getSavedAlbums { loaded, total ->
                        spotifySyncProgressState.value = "Альбомы: $loaded из $total"
                    }
                }) { values ->
                    spotifySavedAlbumsState.value = values
                    providerLibraryStore.saveSpotifyAlbums(values)
                }

                spotifySyncProgressState.value = "Загрузка плейлистов…"
                syncSpotifySection("Плейлисты", failures, {
                    spotifyOAuthClient.getCurrentUserPlaylists { loaded, total ->
                        spotifySyncProgressState.value = "Плейлисты: $loaded из $total"
                    }
                }) { values ->
                    spotifyUserPlaylistsState.value = values
                    providerLibraryStore.saveSpotifyPlaylists(values)
                }

                syncSpotifySection("История", failures, { spotifyOAuthClient.getRecentlyPlayed() }) {
                    spotifyRecentlyPlayedState.value = it
                }
                syncSpotifySection("Плеер", failures, { spotifyOAuthClient.getPlaybackState() }) {
                    spotifyRemotePlaybackState.value = it
                }
                spotifyLibraryErrorState.value = failures.takeIf { it.isNotEmpty() }?.joinToString("\n")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                spotifyLibraryErrorState.value = error.message ?: "Не удалось проверить подключение Spotify."
            } finally {
                spotifyLibraryLoadingState.value = false
                spotifySyncProgressState.value = null
            }
        }
    }

    private fun startSpotifyPlaybackPolling() {
        if (spotifyPlaybackPollingJob?.isActive == true) return
        spotifyPlaybackPollingJob = onlineScope.launch {
            while (true) {
                if (spotifyAccountState.value != null) {
                    try {
                        val remoteState = spotifyOAuthClient.getPlaybackState()
                        spotifyRemotePlaybackState.value = remoteState
                        if (remoteState?.isPlaying == true && controllerState.value?.isPlaying != true) {
                            spotifyPlaybackSelectedState.value = true
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        spotifyLibraryErrorState.value = error.message ?: "Не удалось обновить состояние Spotify Connect."
                    }
                }
                delay(5_000L)
            }
        }
    }

    private fun withSpotifyCommand(showAsVolumeError: Boolean = false, action: suspend () -> Unit) {
        onlineScope.launch {
            runCatching { action() }
                .onSuccess {
                    runCatching { spotifyOAuthClient.getPlaybackState() }
                        .onSuccess { spotifyRemotePlaybackState.value = it }
                }
                .onFailure { error ->
                    val message = error.message ?: "Spotify не выполнил команду."
                    if (showAsVolumeError && message.contains("Premium", ignoreCase = true)) {
                        spotifyVolumeErrorState.value = message
                    } else {
                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
        }
    }

    private fun openSpotifyPlaylist(playlist: com.glitchik.app.integration.SpotifyUserPlaylist) {
        spotifySelectedPlaylistState.value = playlist
        spotifyPlaylistTracksState.value = emptyList()
        spotifyLibraryLoadingState.value = true
        spotifyLibraryErrorState.value = null
        onlineScope.launch {
            try {
                spotifyPlaylistTracksState.value = spotifyOAuthClient.getPlaylistItems(playlist.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                spotifyLibraryErrorState.value = error.message ?: "Не удалось открыть плейлист Spotify."
            } finally {
                spotifyLibraryLoadingState.value = false
            }
        }
    }

    private fun openSpotifyAlbum(album: com.glitchik.app.integration.SpotifySavedAlbum) {
        spotifySelectedAlbumState.value = album
        spotifyAlbumTracksState.value = emptyList()
        spotifyLibraryLoadingState.value = true
        spotifyLibraryErrorState.value = null
        onlineScope.launch {
            try {
                spotifyAlbumTracksState.value = spotifyOAuthClient.getAlbumTracks(album.id, album.name, album.artworkUrl)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                spotifyLibraryErrorState.value = error.message ?: "Не удалось открыть альбом Spotify."
            } finally {
                spotifyLibraryLoadingState.value = false
            }
        }
    }

    private fun playSpotifyRemoteTrack(uri: String) {
        spotifyPlaybackSelectedState.value = true
        controllerState.value?.pause()
        withSpotifyCommand { spotifyOAuthClient.playTrack(uri, spotifyRemotePlaybackState.value?.device?.id) }
    }

    private fun playSpotifyRemoteContext(contextUri: String, offsetUri: String?) {
        spotifyPlaybackSelectedState.value = true
        controllerState.value?.pause()
        withSpotifyCommand { spotifyOAuthClient.playContext(contextUri, offsetUri, spotifyRemotePlaybackState.value?.device?.id) }
    }
    private fun playSpotifyRemoteTracks(trackUris: List<String>) {
        spotifyPlaybackSelectedState.value = true
        controllerState.value?.pause()
        withSpotifyCommand { spotifyOAuthClient.playTracks(trackUris, spotifyRemotePlaybackState.value?.device?.id) }
    }

    private fun toggleSpotifyPlayback() {
        spotifyPlaybackSelectedState.value = true
        val wasPlaying = spotifyRemotePlaybackState.value?.isPlaying == true
        withSpotifyCommand {
            if (wasPlaying) spotifyOAuthClient.pausePlayback() else spotifyOAuthClient.resumePlayback()
        }
    }

    private fun spotifyPrevious() = withSpotifyCommand { spotifyOAuthClient.skipToPrevious() }
    private fun spotifyNext() = withSpotifyCommand { spotifyOAuthClient.skipToNext() }
    private fun spotifySeek(positionMs: Long) = withSpotifyCommand {
        spotifyOAuthClient.seekTo(positionMs, spotifyRemotePlaybackState.value?.device?.id)
    }
    private fun spotifyVolume(percent: Int) {
        spotifyVolumeErrorState.value = null
        withSpotifyCommand(showAsVolumeError = true) { spotifyOAuthClient.setVolume(percent, spotifyRemotePlaybackState.value?.device?.id) }
    }
    private fun spotifyShuffle(enabled: Boolean) = withSpotifyCommand {
        spotifyOAuthClient.setShuffle(enabled, spotifyRemotePlaybackState.value?.device?.id)
    }
    private fun spotifyRepeat(mode: String) = withSpotifyCommand {
        spotifyOAuthClient.setRepeat(mode, spotifyRemotePlaybackState.value?.device?.id)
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
        visualPresetState.value = preset
        getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .edit()
            .putString("visual_preset", preset.name)
            .apply()
    }

    private fun saveMiniPlayerPlacement(placement: MiniPlayerPlacement) {
        miniPlayerPlacementState.value = placement
        getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .edit().putString("mini_player_placement", placement.name).apply()
    }

    private fun saveFloatingPanelPosition(position: FloatingPanelPosition) {
        val safePosition = normalizeFloatingPanelPosition(position.xFraction, position.yFraction)
        floatingPanelPositionState.value = safePosition
        getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .edit()
            .putFloat("floating_panel_x", safePosition.xFraction)
            .putFloat("floating_panel_y", safePosition.yFraction)
            .apply()
    }

    /**
     * Downloads a direct HTTPS audio/video file supplied by the user.
     * The app saves the original file bytes; it does not transcode, extract streams,
     * bypass DRM, or download content from streaming-service pages.
     */
    private fun saveOnlineSettings(youtubeApiKey: String, soundCloudGatewayUrl: String) {
        val normalizedKey = youtubeApiKey.trim()
        val normalizedGateway = soundCloudGatewayUrl.trim().trimEnd('/')
        if (normalizedGateway.length > 2_048) {
            Toast.makeText(this, "SoundCloud gateway URL слишком длинный", Toast.LENGTH_LONG).show()
            return
        }
        if (normalizedGateway.isNotBlank()) {
            val gatewayUri = runCatching { Uri.parse(normalizedGateway) }.getOrNull()
            if (gatewayUri?.scheme != "https" ||
                gatewayUri.host.isNullOrBlank() ||
                gatewayUri.userInfo != null ||
                gatewayUri.encodedQuery != null ||
                gatewayUri.encodedFragment != null
            ) {
                Toast.makeText(
                    this,
                    "Gateway должен быть чистым HTTPS URL без логина, query-параметров и фрагмента",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val credentialSaved = runCatching {
            if (normalizedKey.isBlank()) {
                secureValueStore.remove(YOUTUBE_API_KEY_NAME)
            } else {
                secureValueStore.put(YOUTUBE_API_KEY_NAME, normalizedKey)
            }
            secureValueStore.get(YOUTUBE_API_KEY_NAME) == normalizedKey.takeIf { it.isNotBlank() }
        }.getOrDefault(false)
        if (!credentialSaved) {
            Toast.makeText(
                this,
                "Не удалось сохранить YouTube API key через Android Keystore. Настройки не изменены.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val settingsSaved = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .edit()
            .putString("soundcloud_gateway_url", normalizedGateway)
            .commit()
        if (!settingsSaved) {
            Toast.makeText(this, "Не удалось сохранить настройки источников", Toast.LENGTH_LONG).show()
            return
        }
        youtubeApiKeyState.value = normalizedKey
        soundCloudGatewayUrlState.value = normalizedGateway
        Toast.makeText(this, "Настройки онлайн-источников сохранены", Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val YOUTUBE_API_KEY_NAME = "youtube_data_api_key"
    }

    private fun searchOnline(query: String, selectedSources: Set<CatalogSource>) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isBlank()) {
            Toast.makeText(this, "Введи название трека или исполнителя", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedSources.isEmpty()) {
            Toast.makeText(this, "Выбери хотя бы один музыкальный источник", Toast.LENGTH_SHORT).show()
            return
        }

        val requestId = catalogSearchRequestGate.begin()
        onlineSearchJob?.cancel()

        val sourceNames = selectedSources.sortedBy { it.ordinal }.joinToString(" + ") { it.label }
        onlineSearchState.value = OnlineSearchState(
            query = normalizedQuery,
            loading = true,
            message = "Ищу параллельно: $sourceNames…"
        )

        onlineSearchJob = onlineScope.launch {
            val spotifyTask = if (CatalogSource.SPOTIFY in selectedSources) {
                async {
                    captureCatalogSource(CatalogSource.SPOTIFY, "Spotify search недоступен.") {
                        spotifyOAuthClient.searchCatalogTracks(normalizedQuery)
                    }
                }
            } else null

            val youtubeMusicTask = if (CatalogSource.YOUTUBE_MUSIC in selectedSources) {
                val configuredApiKey = youtubeApiKeyState.value.trim()
                async {
                    captureCatalogSource(
                        CatalogSource.YOUTUBE_MUSIC,
                        "Поиск YouTube Music недоступен."
                    ) {
                        if (configuredApiKey.isNotBlank()) {
                            YouTubeDataApi().searchMusicVideos(normalizedQuery, configuredApiKey)
                        } else {
                            NewPipeExtractorClient.searchYoutubeMusic(normalizedQuery)
                        }
                    }
                }
            } else null

            val youtubeTask = if (CatalogSource.YOUTUBE in selectedSources) {
                val configuredApiKey = youtubeApiKeyState.value.trim()
                async {
                    captureCatalogSource(CatalogSource.YOUTUBE, "YouTube search недоступен.") {
                        if (configuredApiKey.isNotBlank()) {
                            YouTubeDataApi().searchVideos(normalizedQuery, configuredApiKey)
                        } else {
                            NewPipeExtractorClient.searchYoutubeVideos(normalizedQuery).take(20)
                        }
                    }
                }
            } else null

            val soundCloudTask = if (CatalogSource.SOUNDCLOUD in selectedSources) {
                val configuredGateway = soundCloudGatewayUrlState.value.trim()
                async {
                    captureCatalogSource(CatalogSource.SOUNDCLOUD, "SoundCloud search недоступен.") {
                        require(configuredGateway.isNotBlank()) {
                            "Сначала настрой SoundCloud HTTPS gateway в разделе «Подключения»."
                        }
                        SoundCloudGatewayApi(configuredGateway).searchTracks(normalizedQuery)
                    }
                }
            } else null

            val peerTubeTask = if (CatalogSource.PEERTUBE in selectedSources) {
                async {
                    captureCatalogSource(CatalogSource.PEERTUBE, "PeerTube search недоступен.") {
                        NewPipeExtractorClient.searchPeerTube(normalizedQuery)
                    }
                }
            } else null

            val bandcampTask = if (CatalogSource.BANDCAMP in selectedSources) {
                async {
                    captureCatalogSource(CatalogSource.BANDCAMP, "Bandcamp search недоступен.") {
                        NewPipeExtractorClient.searchBandcamp(normalizedQuery)
                    }
                }
            } else null

            val mediaCccTask = if (CatalogSource.MEDIA_CCC in selectedSources) {
                async {
                    captureCatalogSource(CatalogSource.MEDIA_CCC, "media.ccc.de search недоступен.") {
                        NewPipeExtractorClient.searchMediaCcc(normalizedQuery)
                    }
                }
            } else null

            // All selected sources start before the first await, so the slowest
            // provider no longer makes every other request wait in sequence.
            val sourceResults = listOfNotNull(
                spotifyTask?.await(),
                youtubeMusicTask?.await(),
                youtubeTask?.await(),
                soundCloudTask?.await(),
                peerTubeTask?.await(),
                bandcampTask?.await(),
                mediaCccTask?.await()
            )
            if (!catalogSearchRequestGate.isCurrent(requestId)) return@launch

            val items = sourceResults.flatMap { it.items }
                .distinctBy { it.source.name + ":" + it.permalinkUrl }
            val failures = sourceResults.count { it.error != null }

            onlineSearchState.value = OnlineSearchState(
                query = normalizedQuery,
                items = items,
                loading = false,
                message = when {
                    items.isNotEmpty() && failures > 0 ->
                        "Частичная выдача: " + items.size + " результатов. Один или несколько источников недоступны."
                    items.isNotEmpty() -> "Получено результатов: " + items.size
                    failures == sourceResults.size -> "Не удалось получить данные ни от одного выбранного источника."
                    else -> "По выбранным источникам результатов нет."
                },
                spotifyMessage = sourceResults.firstOrNull { it.error != null && it.source == CatalogSource.SPOTIFY }?.error,
                youtubeMusicMessage = sourceResults.firstOrNull {
                    it.error != null && it.source == CatalogSource.YOUTUBE_MUSIC
                }?.error,
                youtubeMessage = sourceResults.firstOrNull {
                    it.error != null && it.source == CatalogSource.YOUTUBE
                }?.error,
                soundCloudMessage = sourceResults.firstOrNull {
                    it.error != null && it.source == CatalogSource.SOUNDCLOUD
                }?.error,
                peerTubeMessage = sourceResults.firstOrNull {
                    it.error != null && it.source == CatalogSource.PEERTUBE
                }?.error,
                bandcampMessage = sourceResults.firstOrNull {
                    it.error != null && it.source == CatalogSource.BANDCAMP
                }?.error,
                mediaCccMessage = sourceResults.firstOrNull {
                    it.error != null && it.source == CatalogSource.MEDIA_CCC
                }?.error
            )
        }
    }

    private fun playSavedSpotifyTrack(track: com.glitchik.app.integration.SpotifySavedTrack) {
        playSpotifyTrack(track.id)
    }

    private fun playSpotifyTrack(trackId: String) {
        spotifyPlaybackSelectedState.value = true
        controllerState.value?.pause()
        onlineScope.launch {
            runCatching {
                spotifyOAuthClient.playTrack("spotify:track:$trackId", spotifyRemotePlaybackState.value?.device?.id)
            }.onSuccess {
                Toast.makeText(
                    this@MainActivity,
                    "Запущено в Spotify на активном устройстве",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { error ->
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось запустить трек в Spotify.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

private fun playCatalogItem(item: OnlineCatalogItem) {
        when (item.source) {
            CatalogSource.SPOTIFY -> playSpotifyTrack(item.id)
            CatalogSource.YOUTUBE_MUSIC,
            CatalogSource.YOUTUBE -> playYouTubeItem(item)
            CatalogSource.SOUNDCLOUD -> playSoundCloudItem(item)
            CatalogSource.PEERTUBE,
            CatalogSource.BANDCAMP,
            CatalogSource.MEDIA_CCC -> playOpenSourceItem(item)
        }
    }

    private fun playYouTubeItem(item: OnlineCatalogItem) {
        val videoId = extractYouTubeVideoId(item.id)
            ?: extractYouTubeVideoId(item.permalinkUrl)
        if (videoId == null) {
            Toast.makeText(
                this,
                "Не удалось распознать идентификатор видео YouTube.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        controllerState.value?.pause()
        startActivity(
            Intent(this, YouTubeEmbeddedPlayerActivity::class.java)
                .putExtra(YouTubeEmbeddedPlayerActivity.EXTRA_VIDEO_ID, videoId)
                .putExtra(YouTubeEmbeddedPlayerActivity.EXTRA_TITLE, item.title)
                .putExtra(YouTubeEmbeddedPlayerActivity.EXTRA_CREATOR, item.creator)
                .putExtra(
                    YouTubeEmbeddedPlayerActivity.EXTRA_PROVIDER_LABEL,
                    item.source.label.uppercase(Locale.ROOT)
                )
        )
    }

private fun playSoundCloudItem(item: OnlineCatalogItem) {
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается. Повтори нажатие через секунду.", Toast.LENGTH_SHORT).show()
            return
        }
        val configuredGateway = soundCloudGatewayUrlState.value.trim()
        if (configuredGateway.isBlank()) {
            Toast.makeText(
                this,
                "Для воспроизведения SoundCloud сначала настрой HTTPS gateway в разделе «Подключения».",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        onlineScope.launch {
            runCatching {
                SoundCloudGatewayApi(configuredGateway).resolveStream(item.id)
            }.onSuccess { stream ->
                val track = TrackEntry(
                    uri = Uri.parse(stream.url),
                    title = item.title,
                    artist = item.creator + " · SoundCloud",
                    album = item.permalinkUrl,
                    artworkUri = item.artworkUrl?.let(Uri::parse),
                    sourceId = "soundcloud:" + item.id,
                    playbackMimeType = stream.mimeType
                )
                queueState.value = listOf(track)
                controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                controller.prepare()
                controller.play()
            }.onFailure { error ->
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось получить разрешённый SoundCloud-поток.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun playOpenSourceItem(item: OnlineCatalogItem) {
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается. Повтори нажатие через секунду.", Toast.LENGTH_SHORT).show()
            return
        }

        onlineScope.launch {
            runCatching {
                NewPipeExtractorClient.extractOpenSourceAudio(item.permalinkUrl, item.source)
            }.onSuccess { stream ->
                val track = TrackEntry(
                    uri = Uri.parse(stream.url),
                    title = item.title,
                    artist = item.creator + " · " + item.source.label,
                    album = item.permalinkUrl,
                    artworkUri = item.artworkUrl?.let(Uri::parse),
                    sourceId = item.source.name.lowercase(Locale.ROOT) + ":" + item.id,
                    playbackMimeType = stream.mimeType
                )
                queueState.value = listOf(track)
                controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                controller.prepare()
                controller.play()
            }.onFailure { error ->
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Источник не предоставил доступный аудиопоток.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun downloadCatalogItem(item: OnlineCatalogItem) {
        if (item.source != CatalogSource.PEERTUBE) {
            Toast.makeText(this, "Для этого источника нет подтверждённой загрузки.", Toast.LENGTH_SHORT).show()
            return
        }

        onlineScope.launch {
            runCatching {
                NewPipeExtractorClient.resolvePermittedPeerTubeAudioDownload(item.permalinkUrl)
            }.onSuccess { stream ->
                val extension = stream.fileExtension ?: return@onSuccess
                val suggestedName = item.title
                    .replace(Regex("[^A-Za-zА-Яа-я0-9._ -]"), "_")
                    .trim()
                    .take(70)
                    .ifBlank { "peertube-audio" } + "." + extension
                downloadAuthorizedMedia(
                    rawUrl = stream.url,
                    wifiOnly = true,
                    suggestedFileName = suggestedName,
                    suggestedMimeType = stream.mimeType
                )
            }.onFailure { error ->
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Скачивание не разрешено источником.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun openProviderLink(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT).orEmpty()
        val isPeerTubePath = uri?.path.orEmpty().matches(
            Regex(".*/(?:videos/(?:watch|embed)|w)/[A-Za-z0-9_-]{8,64}/?.*")
        )
        val allowedHost = host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtu.be" || host == "soundcloud.com" || host.endsWith(".soundcloud.com") ||
            host == "open.spotify.com" || host == "bandcamp.com" || host.endsWith(".bandcamp.com") ||
            host == "media.ccc.de" || isPeerTubePath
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
    
    private fun downloadAuthorizedMedia(
        rawUrl: String,
        wifiOnly: Boolean,
        suggestedFileName: String? = null,
        suggestedMimeType: String? = null
    ) {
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

        val pathName = suggestedFileName?.takeIf(String::isNotBlank)
            ?: uri.lastPathSegment.orEmpty()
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
        val isAudio = suggestedMimeType?.startsWith("audio/") == true || extension in audioMimeTypes
        val isVideo = !isAudio && extension in videoMimeTypes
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
        val mimeType = suggestedMimeType
            ?.takeIf { it.startsWith("audio/") && it != "audio/*" }
            ?: audioMimeTypes[extension]
            ?: videoMimeTypes[extension]!!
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

    @UnstableApi
    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                // A released future may finish after a replacement connection has started.
                if (controllerFuture === future && !isFinishing && !isDestroyed) {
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
                        if (controllerFuture === future) controllerState.value = null
                    }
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
                sourceId = item.mediaId.takeIf {
                    it.startsWith("soundcloud:") || it.startsWith("extractor:")
                },
                playbackMimeType = item.localConfiguration?.mimeType
            )
        }
        queueState.value = restored
        val restoredLocalTracks = restored.filterNot {
            it.sourceId?.startsWith("soundcloud:") == true ||
                it.sourceId?.startsWith("extractor:") == true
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
        spotifyPlaybackSelectedState.value = false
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

    private fun launchM3uImport() {
        openM3uPlaylist.launch(
            arrayOf(
                "audio/x-mpegurl",
                "application/vnd.apple.mpegurl",
                "text/plain",
                "application/octet-stream"
            )
        )
    }

    private fun launchM3uExport(playlistId: String) {
        val playlist = playlistsState.value.firstOrNull { it.id == playlistId } ?: return
        pendingM3uExportPlaylistId = playlistId
        val safeName = playlist.name
            .replace(Regex("[^A-Za-zА-Яа-я0-9._ -]"), "_")
            .trim()
            .take(64)
            .ifBlank { "Glitchik-playlist" }
        createM3uPlaylist.launch("$safeName.m3u8")
    }

    private fun importM3uPlaylist(documentUri: Uri) {
        onlineScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val sourceText = readM3uDocument(documentUri)
                    val parsedEntries = M3uPlaylistCodec.parse(sourceText)
                    val imported = ArrayList<StoredPlaylistTrack>()
                    var skipped = 0

                    parsedEntries.forEach { entry ->
                        if (!M3uPlaylistLocationPolicy.isSupportedLocalUri(entry.location)) {
                            skipped++
                            return@forEach
                        }

                        val trackUri = runCatching { Uri.parse(entry.location) }.getOrNull()
                        if (trackUri == null || !isReadableLocalPlaylistUri(trackUri)) {
                            skipped++
                            return@forEach
                        }

                        imported += StoredPlaylistTrack(
                            uri = trackUri.toString(),
                            title = entry.displayName?.takeIf { it.isNotBlank() }
                                ?: trackUri.lastPathSegment?.substringAfterLast('/')
                                    ?.substringBeforeLast('.')
                                    ?.takeIf { it.isNotBlank() }
                                ?: "Аудиофайл",
                            artist = "Импортированный плейлист"
                        )
                    }

                    Triple(parsedEntries.size, skipped, imported.distinctBy { it.uri })
                }

                val importedTracks = result.third
                if (importedTracks.isEmpty()) {
                    Toast.makeText(
                        this@MainActivity,
                        "В M3U не найдено доступных локальных файлов. Относительные пути и сетевые потоки не импортируются.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val sourceName = queryDisplayName(documentUri)
                    ?.substringBeforeLast('.')
                    ?.take(60)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Импортированный плейлист"
                val importedPlaylist = StoredPlaylist(
                    id = UUID.randomUUID().toString(),
                    name = sourceName,
                    tracks = importedTracks
                )
                savePlaylists(playlistsState.value + importedPlaylist)
                Toast.makeText(
                    this@MainActivity,
                    "Импортировано: ${importedTracks.size} · пропущено: ${result.second}",
                    Toast.LENGTH_LONG
                ).show()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось импортировать M3U.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun exportM3uPlaylist(playlistId: String, documentUri: Uri) {
        val playlist = playlistsState.value.firstOrNull { it.id == playlistId } ?: return
        onlineScope.launch {
            try {
                val encoded = withContext(Dispatchers.Default) {
                    M3uPlaylistCodec.encode(
                        playlist.tracks.map { track ->
                            M3uPlaylistEntry(
                                location = track.uri,
                                displayName = listOf(track.artist, track.title)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" - ")
                            )
                        }
                    )
                }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(documentUri, "wt")?.use { stream ->
                        stream.write(encoded.toByteArray(StandardCharsets.UTF_8))
                        stream.flush()
                    } ?: throw IllegalStateException("Не удалось создать файл M3U.")
                }
                Toast.makeText(this@MainActivity, "Экспортировано: ${playlist.name}", Toast.LENGTH_SHORT).show()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    error.message ?: "Не удалось экспортировать M3U.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun readM3uDocument(uri: Uri): String {
        val input = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Не удалось открыть выбранный M3U-файл.")
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        input.use { stream ->
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                require(total <= M3uPlaylistCodec.MAX_INPUT_CHARS) {
                    "M3U-файл превышает лимит 1 MiB."
                }
                output.write(buffer, 0, read)
            }
        }
        return String(output.toByteArray(), StandardCharsets.UTF_8)
    }

    private fun isReadableLocalPlaylistUri(uri: Uri): Boolean = when (uri.scheme?.lowercase(Locale.ROOT)) {
        "content" -> runCatching {
            contentResolver.openFileDescriptor(uri, "r")?.use { } ?: return@runCatching false
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            true
        }.getOrDefault(false)
        "file" -> runCatching { File(uri.path ?: return@runCatching false).canRead() }.getOrDefault(false)
        else -> false
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        }
    }.getOrNull()

    private fun createPlaylistFromQueue(rawName: String) {
        val name = rawName.trim().take(60)
        val tracks = queueState.value
            .filterNot {
                it.sourceId?.startsWith("soundcloud:") == true ||
                    it.sourceId?.startsWith("extractor:") == true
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
        spotifyPlaybackSelectedState.value = false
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
        val queue = queueState.value.filterNot {
            it.sourceId?.startsWith("soundcloud:") == true ||
                it.sourceId?.startsWith("extractor:") == true
        }
        if (queue.isEmpty()) {
            Toast.makeText(this, "В очереди нет локальных файлов для сохранения", Toast.LENGTH_SHORT).show()
            return
        }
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
        if (item.mediaId.startsWith("soundcloud:") || item.mediaId.startsWith("extractor:")) return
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
        spotifyPlaybackSelectedState.value = false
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
        spotifyPlaybackSelectedState.value = false
        val controller = controllerState.value ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    private fun removeQueueItem(index: Int) {
        val controller = controllerState.value ?: return
        val currentQueue = queueState.value
        if (index !in currentQueue.indices || index >= controller.mediaItemCount) return

        controller.removeMediaItem(index)
        queueState.value = currentQueue.toMutableList().apply { removeAt(index) }
    }

    private fun clearQueue() {
        controllerState.value?.clearMediaItems()
        queueState.value = emptyList()
    }
}

@UnstableApi
@Composable
private fun GlitchikApp(
    player: Player?,
    queue: List<TrackEntry>,
    library: List<TrackEntry>,
    playlists: List<StoredPlaylist>,
    listeningHistory: List<PlayedTrack>,
    spotifySavedTracks: List<com.glitchik.app.integration.SpotifySavedTrack>,
    spotifyAccount: com.glitchik.app.integration.SpotifyAccount?,
    spotifySavedAlbums: List<com.glitchik.app.integration.SpotifySavedAlbum>,
    spotifyUserPlaylists: List<com.glitchik.app.integration.SpotifyUserPlaylist>,
    spotifyRemotePlayback: com.glitchik.app.integration.SpotifyRemotePlaybackState?,
    spotifyPlaybackSelected: Boolean,
    spotifyRecentlyPlayed: List<com.glitchik.app.integration.SpotifyRecentlyPlayedTrack>,
    spotifyPlaylistTracks: List<com.glitchik.app.integration.SpotifyPlaylistTrack>,
    spotifyAlbumTracks: List<com.glitchik.app.integration.SpotifyPlaylistTrack>,
    spotifySelectedPlaylist: com.glitchik.app.integration.SpotifyUserPlaylist?,
    spotifySelectedAlbum: com.glitchik.app.integration.SpotifySavedAlbum?,
    spotifyLibraryLoading: Boolean,
    spotifySyncProgress: String?,
    spotifyLibraryError: String?,
    spotifyVolumeError: String?,
    onSpotifyRefresh: () -> Unit,
    onSpotifySelectPlaylist: (com.glitchik.app.integration.SpotifyUserPlaylist) -> Unit,
    onSpotifySelectAlbum: (com.glitchik.app.integration.SpotifySavedAlbum) -> Unit,
    onSpotifyPlayTrackUri: (String) -> Unit,
    onSpotifyPlayTrackList: (List<String>) -> Unit,
    onSpotifyPlayContext: (String, String?) -> Unit,
    onSpotifyTogglePlayback: () -> Unit,
    onSpotifyPrevious: () -> Unit,
    onSpotifyNext: () -> Unit,
    onSpotifySeek: (Long) -> Unit,
    onSpotifyVolume: (Int) -> Unit,
    onSpotifyShuffle: (Boolean) -> Unit,
    onSpotifyRepeat: (String) -> Unit,
    onlineSearch: OnlineSearchState,
    youtubeApiKey: String,
    soundCloudGatewayUrl: String,
    equalizerUiState: EqualizerUiState,
    visualPreset: VisualPreset,
    miniPlayerPlacement: MiniPlayerPlacement,
    floatingPanelPosition: FloatingPanelPosition,
    onFloatingPanelPositionChange: (FloatingPanelPosition) -> Unit,
    onVisualPresetChange: (VisualPreset) -> Unit,
    onMiniPlayerPlacementChange: (MiniPlayerPlacement) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    onDownloadCatalogItem: (OnlineCatalogItem) -> Unit,
    onSaveOnlineSettings: (String, String) -> Unit,
    onSearchOnline: (String, Set<CatalogSource>) -> Unit,
    onPlayCatalogItem: (OnlineCatalogItem) -> Unit,
    onPlaySpotifyTrack: (com.glitchik.app.integration.SpotifySavedTrack) -> Unit,
    onOpenProviderLink: (String) -> Unit,
    onPickAudio: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onPlayLibraryItem: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onImportPlaylistM3u: () -> Unit,
    onExportPlaylistM3u: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit,
    onRecordPlayback: (Player) -> Unit,
    onLocalPlaybackSelected: () -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onEqualizerBandLevelChange: (Int, Int) -> Unit,
    onScanLibrary: () -> Unit,
    onAddAudio: () -> Unit,
    onClearQueue: () -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onOpenYoutubeSearch: (String) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val systemDarkTheme = isSystemInDarkTheme()
    val baseColors = remember(visualPreset, context, systemDarkTheme) {
        val base = paletteFor(visualPreset)
        if (visualPreset.expressive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wallpaper = if (systemDarkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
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
    val colors = baseColors
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showLegacyScreens by rememberSaveable { mutableStateOf(false) }
    var spotifyShellPage by rememberSaveable { mutableStateOf(SpotifyShellPage.HOME) }
    val spotifyNowPlaying = shouldUseSpotifyNowPlayingShell(
        visualPreset.designPreset,
        isNowPlaying = selectedTab == AppTab.NOW_PLAYING
    )
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = showLegacyScreens || selectedTab != AppTab.HOME) {
        if (showLegacyScreens) {
            showLegacyScreens = false
            selectedTab = AppTab.HOME
        } else {
            selectedTab = AppTab.HOME
        }
    }
    val launchSpotifyLibrary: () -> Unit = {
        context.startActivity(
            Intent(context, com.glitchik.app.integration.SpotifyConnectActivity::class.java)
        )
    }
    val launchSoundCloudLibrary: () -> Unit = {
        context.startActivity(
            Intent(context, com.glitchik.app.integration.SoundCloudConnectActivity::class.java)
                .putExtra(
                    com.glitchik.app.integration.SoundCloudConnectActivity.EXTRA_GATEWAY_URL,
                    soundCloudGatewayUrl
                )
        )
    }

    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var isShuffle by remember(player) { mutableStateOf(player?.shuffleModeEnabled == true) }
    var repeatMode by remember(player) { mutableIntStateOf(player?.repeatMode ?: Player.REPEAT_MODE_OFF) }
    var localVolumePercent by remember(player) {
        mutableIntStateOf(
            if (player?.isCommandAvailable(Player.COMMAND_GET_VOLUME) == true) {
                (player.volume * 100f).roundToInt().coerceIn(0, 100)
            } else 100
        )
    }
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
    val hasTrack = (player?.mediaItemCount ?: 0) > 0
    val localPlaybackUi = if (hasTrack) SpotifyLocalPlaybackUiState(
        title = trackTitle,
        artist = trackArtist,
        artworkUrl = artworkUri?.toString(),
        isPlaying = isPlaying,
        positionMs = positionMs.toLong().coerceAtLeast(0L),
        durationMs = durationMs.toLong().coerceAtLeast(0L),
        isShuffle = isShuffle,
        repeatMode = repeatMode,
        volumePercent = localVolumePercent
    ) else null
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
        if (activePlayer.isCommandAvailable(Player.COMMAND_GET_VOLUME)) {
            localVolumePercent = (activePlayer.volume * 100f).roundToInt().coerceIn(0, 100)
        }
    }

    DisposableEffect(player, queue, onLocalPlaybackSelected) {
        val activePlayer = player
        if (activePlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) {
                        onLocalPlaybackSelected()
                        onRecordPlayback(activePlayer)
                    }
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    syncPlayerDetails()
                    if (activePlayer.isPlaying) {
                        onLocalPlaybackSelected()
                        onRecordPlayback(activePlayer)
                    }
                }
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { artworkUri = mediaMetadata.artworkUri }
                override fun onPlaybackStateChanged(playbackState: Int) { syncPlayerDetails() }
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { isShuffle = shuffleModeEnabled }
                override fun onRepeatModeChanged(newRepeatMode: Int) { repeatMode = newRepeatMode }
                override fun onVolumeChanged(volume: Float) {
                    localVolumePercent = (volume * 100f).roundToInt().coerceIn(0, 100)
                }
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

    GlitchikTheme(
        colors = colors,
        expressive = visualPreset.expressive,
        cornerRadiusDp = visualPreset.cornerRadiusDp,
        isSpotify = visualPreset.designPreset == DesignVisualPreset.SPOTIFY
    ) {
        if (visualPreset.designPreset == DesignVisualPreset.SPOTIFY && !showLegacyScreens) {
            val spotifySearchTracks = onlineSearch.items
                .filter { it.source == CatalogSource.SPOTIFY && it.kind == CatalogItemKind.TRACK }
                .map { item ->
                    com.glitchik.app.integration.SpotifyPlaylistTrack(
                        id = item.id,
                        title = item.title,
                        artists = item.creator,
                        album = item.collection.orEmpty(),
                        durationMs = item.durationMs ?: 0L,
                        artworkUrl = item.artworkUrl,
                        spotifyUri = "spotify:track:" + item.id,
                        spotifyUrl = item.permalinkUrl,
                        isPlayable = item.playable
                    )
                }
            SpotifyShell(
                profile = spotifyAccount,
                isConnected = spotifyAccount != null,
                tracks = spotifySavedTracks,
                albums = spotifySavedAlbums,
                playlists = spotifyUserPlaylists,
                playlistTracks = spotifyPlaylistTracks,
                albumTracks = spotifyAlbumTracks,
                selectedPlaylist = spotifySelectedPlaylist,
                selectedAlbum = spotifySelectedAlbum,
                remotePlayback = spotifyRemotePlayback,
                spotifyPlaybackSelected = spotifyPlaybackSelected,
                localPlayback = localPlaybackUi,
                recentlyPlayed = spotifyRecentlyPlayed,
                page = spotifyShellPage,
                searchQuery = searchQuery,
                searchResults = spotifySearchTracks,
                loading = spotifyLibraryLoading,
                searchLoading = onlineSearch.loading,
                syncProgress = spotifySyncProgress,
                errorMessage = spotifyLibraryError ?: onlineSearch.spotifyMessage,
                volumeError = spotifyVolumeError,
                onPageChange = { spotifyShellPage = it },
                onSearchQueryChange = { searchQuery = it },
                onSearch = { onSearchOnline(searchQuery, setOf(CatalogSource.SPOTIFY)) },
                onConnect = launchSpotifyLibrary,
                onRefresh = onSpotifyRefresh,
                onSelectPlaylist = { onSpotifySelectPlaylist(it); spotifyShellPage = SpotifyShellPage.PLAYLIST_DETAIL },
                onSelectAlbum = { onSpotifySelectAlbum(it); spotifyShellPage = SpotifyShellPage.ALBUM_DETAIL },
                onPlayTrack = onSpotifyPlayTrackUri,
                onPlayTrackList = onSpotifyPlayTrackList,
                onPlayContext = onSpotifyPlayContext,
                onTogglePlay = onSpotifyTogglePlayback,
                onPrevious = onSpotifyPrevious,
                onNext = onSpotifyNext,
                onSeek = onSpotifySeek,
                onVolume = onSpotifyVolume,
                onShuffle = onSpotifyShuffle,
                onRepeat = onSpotifyRepeat,
                onLocalTogglePlay = { if (isPlaying) player?.pause() else player?.play() },
                onLocalPrevious = { player?.seekToPreviousMediaItem() },
                onLocalNext = { player?.seekToNextMediaItem() },
                onLocalSeek = { position -> player?.seekTo(position) },
                onLocalShuffle = { enabled -> player?.shuffleModeEnabled = enabled },
                onLocalRepeat = { mode -> player?.repeatMode = mode },
                onLocalVolume = { percent ->
                    val normalized = percent.coerceIn(0, 100)
                    if (player?.isCommandAvailable(Player.COMMAND_SET_VOLUME) == true) {
                        player.volume = normalized / 100f
                        localVolumePercent = normalized
                    }
                },
                onOpenLocalLibrary = { showLegacyScreens = true; selectedTab = AppTab.LIBRARY },
                onOpenOtherSources = { showLegacyScreens = true; selectedTab = AppTab.SEARCH },
                onOpenQueue = { showLegacyScreens = true; selectedTab = AppTab.QUEUE },
                onOpenSettings = { showLegacyScreens = true; selectedTab = AppTab.SETTINGS },
                onOpenEqualizer = { showLegacyScreens = true; selectedTab = AppTab.EQUALIZER },
                onOpenBloobby = { context.startActivity(Intent(context, com.glitchik.app.mascot.MascotActivity::class.java)) }
            )
        } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    if (!isLandscape && !spotifyNowPlaying) Column {
                        if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.BOTTOM) MiniPlayerBar(
                            title = trackTitle,
                            artist = trackArtist,
                            isPlaying = isPlaying,
                            hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors,
                            preset = visualPreset,
                            artworkUri = artworkUri,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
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
                                        (selectedTab == AppTab.EQUALIZER && tab == AppTab.HOME),
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            when (tab) {
                                                AppTab.HOME -> Icons.Filled.Home
                                                AppTab.NOW_PLAYING -> Icons.Filled.Album
                                                AppTab.SEARCH -> Icons.Filled.Search
                                                AppTab.LIBRARY -> Icons.Filled.LibraryMusic
                                                AppTab.QUEUE -> Icons.Filled.QueueMusic
                                                AppTab.SETTINGS -> Icons.Filled.Settings
                                                AppTab.EQUALIZER -> Icons.Filled.GraphicEq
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
                    if (isLandscape && !spotifyNowPlaying) {
                        NavigationRail(
                            containerColor = colors.nav,
                            contentColor = colors.text
                        ) {
                            listOf(AppTab.HOME, AppTab.SEARCH, AppTab.LIBRARY).forEach { tab ->
                                NavigationRailItem(
                                    selected = selectedTab == tab ||
                                        (selectedTab == AppTab.NOW_PLAYING && tab == AppTab.HOME) ||
                                        (selectedTab == AppTab.QUEUE && tab == AppTab.LIBRARY) ||
                                        (selectedTab == AppTab.EQUALIZER && tab == AppTab.HOME),
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            when (tab) {
                                                AppTab.HOME -> Icons.Filled.Home
                                                AppTab.SEARCH -> Icons.Filled.Search
                                                AppTab.LIBRARY -> Icons.Filled.LibraryMusic
                                                else -> Icons.Filled.MusicNote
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
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.LEFT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (spotifyNowPlaying) 0.dp else 18.dp)
                    ) {
                    if (!spotifyNowPlaying && !(selectedTab == AppTab.HOME && visualPreset.designPreset == DesignVisualPreset.SPOTIFY)) {
                        Header(
                            colors = colors,
                            preset = visualPreset,
                            queueCount = queue.size,
                            onQueueClick = { selectedTab = AppTab.QUEUE },
                            isSettings = selectedTab == AppTab.SETTINGS,
                            isEqualizer = selectedTab == AppTab.EQUALIZER,
                            onEqualizerClick = {
                                selectedTab = if (selectedTab == AppTab.EQUALIZER) AppTab.HOME else AppTab.EQUALIZER
                            },
                            onSettingsClick = {
                                selectedTab = if (selectedTab == AppTab.SETTINGS) AppTab.HOME else AppTab.SETTINGS
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                    }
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
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    when (selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            modifier = Modifier.weight(1f), colors = colors, preset = visualPreset,
                            library = library,
                            playlists = playlists,
                            listeningHistory = listeningHistory,
                            spotifySavedTracks = spotifySavedTracks,
                            onOpenSearch = { selectedTab = AppTab.SEARCH },
                            onOpenLibrary = { selectedTab = AppTab.LIBRARY },
                            onOpenSpotify = launchSpotifyLibrary,
                            onOpenSoundCloud = launchSoundCloudLibrary,
                            onPlayLocal = onPlayLibraryItem,
                            onPlayPlaylist = onPlayPlaylist,
                            onPlayHistoryItem = onPlayHistoryItem,
                            onOpenSettings = { selectedTab = AppTab.SETTINGS },
                            onOpenQueue = { selectedTab = AppTab.QUEUE },
                            onOpenMascot = {
                                context.startActivity(
                                    Intent(context, com.glitchik.app.mascot.MascotActivity::class.java)
                                )
                            }
                        )
                        AppTab.NOW_PLAYING -> PlayerScreen(
                            modifier = Modifier.weight(1f), player = player,
                            queue = queue, currentIndex = currentIndex,
                            onQueueItemSelected = onPlayQueueItem,
                            onRemoveQueueItem = onRemoveQueueItem,
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri, isPlaying = isPlaying,
                            isShuffle = isShuffle, repeatMode = repeatMode,
                            positionMs = positionMs, durationMs = durationMs,
                            isScrubbing = isScrubbing, scrubPosition = scrubPosition,
                            colors = colors, preset = visualPreset, hasTrack = hasTrack,
                            playbackToolsEnabled = !spotifyPlaybackSelected && player?.currentMediaItem != null,
                            onScrubStart = { isScrubbing = true; scrubPosition = positionMs },
                            onScrub = { scrubPosition = it },
                            onScrubEnd = { player?.seekTo(scrubPosition.toLong()); positionMs = scrubPosition; isScrubbing = false },
                            onTogglePlay = { if (isPlaying) player?.pause() else player?.play() },
                            onPrevious = { player?.seekToPreviousMediaItem() },
                            onNext = { player?.seekToNextMediaItem() },
                            onToggleShuffle = { player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } },
                            onToggleRepeat = { player?.let { it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL } },
                            onPickAudio = onPickAudio,
                            onOpenLyrics = {
                                context.startActivity(
                                    Intent(context, com.glitchik.app.lyrics.LyricsActivity::class.java)
                                )
                            },
                            onOpenSourceLink = onOpenProviderLink,
                            onClosePlayer = { selectedTab = AppTab.HOME },
                            onOpenQueue = { selectedTab = AppTab.QUEUE }
                        )
                        AppTab.SEARCH -> SearchScreen(
                            modifier = Modifier.weight(1f),
                            query = searchQuery, onQueryChange = { searchQuery = it },
                            colors = colors, preset = visualPreset,
                            state = onlineSearch,
                            onSearch = onSearchOnline,
                            onOpenSpotify = launchSpotifyLibrary,
                            onOpenSoundCloud = launchSoundCloudLibrary,
                            onPlayItem = onPlayCatalogItem,
                            onOpenProviderLink = onOpenProviderLink,
                            onDownloadCatalogItem = onDownloadCatalogItem
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            modifier = Modifier.weight(1f), tracks = library,
                            currentUri = player?.currentMediaItem?.localConfiguration?.uri,
                            colors = colors, preset = visualPreset,
                            playlists = playlists, queueCount = queue.size,
                            listeningHistory = listeningHistory,
                            spotifySavedTracks = spotifySavedTracks,
                            onOpenSpotify = launchSpotifyLibrary,
                            onPlaySpotifyTrack = onPlaySpotifyTrack,
                            onPlay = onPlayLibraryItem, onAdd = onAddAudio, onScan = onScanLibrary,
                            onCreatePlaylist = onCreatePlaylist,
                            onImportPlaylistM3u = onImportPlaylistM3u,
                            onExportPlaylistM3u = onExportPlaylistM3u,
                            onPlayPlaylist = onPlayPlaylist,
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
                            onPlay = onPlayQueueItem,
                            onAdd = onAddAudio,
                            onClear = onClearQueue,
                            onRemove = onRemoveQueueItem,
                            title = "Очередь воспроизведения"
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            modifier = Modifier.weight(1f), colors = colors,
                            selectedPreset = visualPreset, onPresetSelected = onVisualPresetChange,
                            miniPlayerPlacement = miniPlayerPlacement,
                            onMiniPlayerPlacementSelected = onMiniPlayerPlacementChange,
                            youtubeApiKey = youtubeApiKey,
                            soundCloudGatewayUrl = soundCloudGatewayUrl,
                            onSaveOnlineSettings = onSaveOnlineSettings,
                            onOpenSpotify = launchSpotifyLibrary,
                            onOpenSoundCloud = launchSoundCloudLibrary,
                            onDownloadUrl = onDownloadUrl
                        )
                    }
                    if (isLandscape && hasTrack && selectedTab != AppTab.NOW_PLAYING &&
                        miniPlayerPlacement == MiniPlayerPlacement.BOTTOM
                    ) {
                        MiniPlayerBar(
                            title = trackTitle,
                            artist = trackArtist,
                            isPlaying = isPlaying,
                            hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors,
                            preset = visualPreset,
                            artworkUri = artworkUri,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (isPlaying) player?.pause() else player?.play() }
                        )
                    }
                    }
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.RIGHT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                    }
                }
                if (
                    hasTrack &&
                    selectedTab != AppTab.NOW_PLAYING &&
                    miniPlayerPlacement == MiniPlayerPlacement.FLOATING
                ) {
                    FloatingPlaybackPanel(
                        title = trackTitle,
                        artist = trackArtist,
                        artworkUri = artworkUri,
                        isPlaying = isPlaying,
                        progressFraction = if (durationMs > 0f) {
                            (positionMs / durationMs).coerceIn(0f, 1f)
                        } else 0f,
                        initialPosition = floatingPanelPosition,
                        onPositionChanged = onFloatingPanelPositionChange,
                        onOpenPlayer = { selectedTab = AppTab.NOW_PLAYING },
                        onPrevious = { player?.seekToPreviousMediaItem() },
                        onTogglePlay = { if (isPlaying) player?.pause() else player?.play() },
                        onNext = { player?.seekToNextMediaItem() },
                        modifier = Modifier.fillMaxSize()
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
    cornerRadiusDp: Int,
    isSpotify: Boolean,
    content: @Composable () -> Unit
) {
    val radius = cornerRadiusDp.dp
    val componentShapes = Shapes(
        extraSmall = RoundedCornerShape(radius * 0.35f),
        small = RoundedCornerShape(radius * 0.55f),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape(radius * 1.15f),
        extraLarge = RoundedCornerShape(radius * 1.3f)
    )
    val lightSurface = isLightSurface(colors.backgroundBottom.toArgb().toLong())
    val scheme = if (lightSurface) {
        lightColorScheme(
            primary = if (isSpotify) Color.White else colors.primary,
            onPrimary = if (isSpotify) Color.Black else colors.onPrimary,
            secondary = if (isSpotify) colors.muted else colors.secondary,
            background = colors.backgroundBottom,
            surface = colors.surfaceStrong,
            onSurface = colors.text,
            onSurfaceVariant = colors.muted,
            outline = colors.border,
            surfaceVariant = colors.surface
        )
    } else {
        darkColorScheme(
            primary = if (isSpotify) Color.White else colors.primary,
            onPrimary = if (isSpotify) Color.Black else colors.onPrimary,
            secondary = if (isSpotify) colors.muted else colors.secondary,
            background = colors.backgroundBottom,
            surface = colors.surfaceStrong,
            onSurface = colors.text,
            onSurfaceVariant = colors.muted,
            outline = colors.border,
            surfaceVariant = colors.surface
        )
    }
    if (expressive) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = componentShapes,
            content = content
        )
    } else {
        MaterialTheme(colorScheme = scheme, shapes = componentShapes, content = content)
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
    val style = preset.designPreset.surfaceStyle
    val panelShape = when (style) {
        DesignSurfaceStyle.BRUTAL -> RoundedCornerShape(5.dp)
        DesignSurfaceStyle.PIXEL -> RoundedCornerShape(2.dp)
        DesignSurfaceStyle.INDUSTRIAL -> RoundedCornerShape(7.dp)
        DesignSurfaceStyle.OUTLINE -> RoundedCornerShape(10.dp)
        DesignSurfaceStyle.EXPRESSIVE -> shape
        else -> RoundedCornerShape(preset.cornerRadiusDp.dp)
    }
    val panelColor = when (style) {
        DesignSurfaceStyle.OUTLINE -> Color.Transparent
        DesignSurfaceStyle.GLASS, DesignSurfaceStyle.AURORA,
        DesignSurfaceStyle.HOLOGRAPHIC -> colors.surface
        else -> colors.surfaceStrong
    }
    val panelBrush = when (style) {
        DesignSurfaceStyle.GLASS -> Brush.linearGradient(
            listOf(colors.surfaceStrong.copy(alpha = 0.72f), colors.surface.copy(alpha = 0.52f), colors.surfaceStrong.copy(alpha = 0.82f))
        )
        DesignSurfaceStyle.AURORA -> Brush.linearGradient(
            listOf(colors.surfaceStrong, colors.coverEnd.copy(alpha = 0.30f), colors.surfaceStrong)
        )
        DesignSurfaceStyle.HOLOGRAPHIC -> Brush.linearGradient(
            listOf(colors.surfaceStrong, colors.primary.copy(alpha = 0.20f), colors.secondary.copy(alpha = 0.13f), colors.surfaceStrong)
        )
        DesignSurfaceStyle.GRADIENT -> Brush.verticalGradient(
            listOf(colors.surfaceStrong, colors.surface, colors.backgroundBottom.copy(alpha = 0.55f))
        )
        DesignSurfaceStyle.NEON -> Brush.verticalGradient(
            listOf(colors.surfaceStrong, colors.surfaceStrong.copy(alpha = 0.90f))
        )
        DesignSurfaceStyle.PASTEL -> Brush.linearGradient(
            listOf(colors.surfaceStrong, colors.secondary.copy(alpha = 0.12f), colors.surfaceStrong)
        )
        else -> Brush.linearGradient(listOf(panelColor, panelColor))
    }
    val borderWidth = when (style) {
        DesignSurfaceStyle.FLAT -> 0.dp
        DesignSurfaceStyle.BRUTAL, DesignSurfaceStyle.PIXEL,
        DesignSurfaceStyle.OUTLINE -> 2.dp
        DesignSurfaceStyle.NEON, DesignSurfaceStyle.HOLOGRAPHIC -> 1.5.dp
        DesignSurfaceStyle.INDUSTRIAL -> 1.5.dp
        else -> 1.dp
    }
    val borderColor = when (style) {
        DesignSurfaceStyle.BRUTAL, DesignSurfaceStyle.PIXEL -> colors.text
        DesignSurfaceStyle.NEON -> colors.primary.copy(alpha = 0.82f)
        DesignSurfaceStyle.HOLOGRAPHIC, DesignSurfaceStyle.AURORA -> colors.secondary.copy(alpha = 0.65f)
        else -> colors.border
    }
    val shadow = when (style) {
        DesignSurfaceStyle.NEUMORPHIC -> 6.dp
        DesignSurfaceStyle.NEON -> 5.dp
        DesignSurfaceStyle.HOLOGRAPHIC -> 3.dp
        DesignSurfaceStyle.GRADIENT, DesignSurfaceStyle.AURORA -> 2.dp
        DesignSurfaceStyle.BRUTAL -> 3.dp
        else -> 0.dp
    }
    val hasAccentRail = style == DesignSurfaceStyle.INDUSTRIAL || style == DesignSurfaceStyle.NEON
    Surface(
        modifier = modifier,
        shape = panelShape,
        color = if (style == DesignSurfaceStyle.OUTLINE) Color.Transparent else panelColor,
        border = if (borderWidth == 0.dp) null else BorderStroke(borderWidth, borderColor),
        shadowElevation = shadow,
        tonalElevation = if (style == DesignSurfaceStyle.EXPRESSIVE) 2.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(panelBrush)
        ) {
            if (hasAccentRail) {
                Box(
                    Modifier.fillMaxWidth().height(if (style == DesignSurfaceStyle.NEON) 2.dp else 3.dp)
                        .background(
                            if (style == DesignSurfaceStyle.NEON) {
                                Brush.horizontalGradient(listOf(colors.primary.copy(alpha = 0.25f), colors.primary, colors.secondary))
                            } else {
                                Brush.horizontalGradient(listOf(colors.primary, colors.secondary))
                            }
                        )
                )
            }
            Column(modifier = Modifier.fillMaxWidth().padding(contentPadding)) {
                content()
            }
        }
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
    onEqualizerClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    MetrolistFloatingTopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(
                        "ГЛИТЧИК",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        when {
                            isSettings -> "Настройки"
                            isEqualizer -> "Эквалайзер"
                            else -> "Музыкальный плеер"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        actions = {
            MetrolistTopBarIconButton(onClick = onQueueClick) {
                Box {
                    Icon(Icons.Filled.QueueMusic, contentDescription = "Очередь воспроизведения")
                    if (queueCount > 0) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-2).dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                queueCount.coerceAtMost(99).toString(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
            MetrolistTopBarIconButton(onClick = onEqualizerClick) {
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = "Эквалайзер",
                    tint = if (isEqualizer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MetrolistTopBarIconButton(onClick = onSettingsClick) {
                Icon(
                    if (isSettings) Icons.Filled.ArrowBack else Icons.Filled.Settings,
                    contentDescription = if (isSettings) "Назад" else "Настройки"
                )
            }
        }
    )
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

@Composable
private fun BlobbyMascot(
    size: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "bloobby-home-idle")
    val bob by motion.animateFloat(
        initialValue = -1.5f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bloobby-home-bob"
    )
    val breathe by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bloobby-home-breathe"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                translationY = bob
                scaleX = breathe
                scaleY = breathe
            }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE6F3),
                        Color(0xFFFFA7D0),
                        Color(0xFFD96BA8),
                        Color(0x887B477E)
                    ),
                    center = Offset(0.31f, 0.22f),
                    radius = size.value * 1.25f
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.58f), CircleShape)
            .semantics {
                contentDescription = "Bloobby — открыть маскота и голосовые настройки"
                role = Role.Button
            }
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = size * 0.19f, top = size * 0.14f)
                .size(size * 0.24f)
                .background(Color.White.copy(alpha = 0.62f), CircleShape)
        )
        Row(
            modifier = Modifier.offset(y = size * 0.035f),
            horizontalArrangement = Arrangement.spacedBy(size * 0.18f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
            Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
        }
        Box(
            Modifier
                .offset(y = size * 0.17f)
                .size(width = size * 0.16f, height = size * 0.075f)
                .background(Color(0xFF8B385D), RoundedCornerShape(50))
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = size * 0.13f, bottom = size * 0.23f)
                .size(size * 0.12f)
                .background(Color.White.copy(alpha = 0.28f), CircleShape)
        )
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    library: List<TrackEntry>,
    playlists: List<StoredPlaylist>,
    listeningHistory: List<PlayedTrack>,
    spotifySavedTracks: List<com.glitchik.app.integration.SpotifySavedTrack>,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenSoundCloud: () -> Unit,
    onPlayLocal: (Int) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenMascot: () -> Unit
) {
    val spotifyGreen = Color(0xFF1DB954)
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BlobbyMascot(size = 54.dp, onTap = onOpenMascot)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Добрый вечер", color = colors.text, fontSize = 29.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp)
                Text("Твоя музыка и подключённые сервисы", color = colors.muted, fontSize = 12.sp)
            }
            IconButton(onClick = onOpenQueue) {
                Icon(Icons.Filled.QueueMusic, contentDescription = "Очередь", tint = colors.text)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = colors.text)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = colors.text) {
                Text("Все", color = Color(0xFF121212), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
            }
            Surface(shape = CircleShape, color = colors.surfaceStrong, modifier = Modifier.clickable(onClick = onOpenLibrary)) {
                Text("Музыка", color = colors.text, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
            }
            Surface(shape = CircleShape, color = colors.surfaceStrong, modifier = Modifier.clickable(onClick = onOpenSearch)) {
                Text("Поиск", color = colors.text, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
            }
        }

        val shortcuts = buildList {
            if (spotifySavedTracks.isNotEmpty()) {
                add(Triple("Любимые треки", "Spotify · ${spotifySavedTracks.size}", spotifySavedTracks.firstOrNull()?.artworkUrl) to onOpenSpotify)
            }
            playlists.take(3).forEach { playlist ->
                add(Triple(playlist.name, "Плейлист · ${playlist.tracks.size}", null) to { onPlayPlaylist(playlist.id) })
            }
            library.take(3).forEachIndexed { index, track ->
                add(Triple(track.title, track.artist, track.artworkUri?.toString()) to { onPlayLocal(index) })
            }
        }.take(6)

        if (shortcuts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shortcuts.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (item, action) ->
                            Surface(
                                modifier = Modifier.weight(1f).height(66.dp).clickable(onClick = action),
                                shape = RoundedCornerShape(6.dp),
                                color = colors.surfaceStrong
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(66.dp).background(Color(0xFF292929)), contentAlignment = Alignment.Center) {
                                        if (!item.third.isNullOrBlank()) {
                                            AsyncImage(model = item.third, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = spotifyGreen, modifier = Modifier.size(25.dp))
                                        }
                                    }
                                    Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
                                        Text(item.first, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(item.second, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), color = colors.surfaceStrong) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = spotifyGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Медиатека пока пуста", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Добавь локальные треки или подключи Spotify.", color = colors.muted, fontSize = 11.sp)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Недавно слушали", color = colors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenLibrary) { Text("Показать всё", color = spotifyGreen, fontSize = 11.sp) }
        }
        if (listeningHistory.isEmpty()) {
            Text("История появится здесь после воспроизведения музыки.", color = colors.muted, fontSize = 12.sp)
        } else {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                listeningHistory.take(10).forEach { entry ->
                    Column(Modifier.width(132.dp).clickable { onPlayHistoryItem(entry) }) {
                        Box(Modifier.size(132.dp).clip(RoundedCornerShape(5.dp)).background(colors.surfaceStrong), contentAlignment = Alignment.Center) {
                            val cover = entry.artworkUri
                            if (!cover.isNullOrBlank()) AsyncImage(model = cover, contentDescription = "Обложка ${entry.title}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.muted, modifier = Modifier.size(38.dp))
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(entry.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(entry.artist, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Text("Твои источники", color = colors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSpotify), shape = RoundedCornerShape(8.dp), color = Color(0xFF1D3325)) {
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(spotifyGreen), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color.Black, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("Spotify Connect", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        if (spotifySavedTracks.isEmpty()) "Подключи аккаунт и синхронизируй Liked Songs" else "${spotifySavedTracks.size} любимых треков синхронизировано",
                        color = Color(0xFFC5DCCB), fontSize = 11.sp
                    )
                }
                Icon(Icons.Filled.ArrowBack, contentDescription = "Открыть Spotify Connect", tint = spotifyGreen, modifier = Modifier.graphicsLayer { rotationZ = 180f })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeSourceTile(
                modifier = Modifier.weight(1f), title = "SoundCloud", subtitle = "Лайки и доступные потоки",
                icon = Icons.Filled.MusicNote, colors = colors, onClick = onOpenSoundCloud
            )
            HomeSourceTile(
                modifier = Modifier.weight(1f), title = "Локальная музыка", subtitle = "Файлы и плейлисты",
                icon = Icons.Filled.FolderOpen, colors = colors, onClick = onOpenLibrary
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HomeSourceTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: GlitchPalette,
    onClick: () -> Unit,
    horizontal: Boolean = false
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        if (horizontal) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(43.dp).clip(RoundedCornerShape(13.dp))
                        .background(colors.surfaceStrong),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp)
                }
                Icon(Icons.Filled.ArrowBack, contentDescription = "Открыть", tint = colors.primary,
                    modifier = Modifier.graphicsLayer { rotationZ = 180f })
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceStrong),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                }
                Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp, minLines = 2)
            }
        }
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
    listeningHistory: List<PlayedTrack>,
    spotifySavedTracks: List<com.glitchik.app.integration.SpotifySavedTrack>,
    onOpenSpotify: () -> Unit,
    onPlaySpotifyTrack: (com.glitchik.app.integration.SpotifySavedTrack) -> Unit,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onImportPlaylistM3u: () -> Unit,
    onExportPlaylistM3u: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit
) {
    var librarySection by rememberSaveable { mutableStateOf(LibrarySection.TRACKS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var pendingDeletePlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClearHistory by rememberSaveable { mutableStateOf(false) }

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
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            listOf(
                LibrarySection.TRACKS to "Треки",
                LibrarySection.PLAYLISTS to "Плейлисты",
                LibrarySection.HISTORY to "История",
                LibrarySection.SMART_MIXES to "Миксы",
                LibrarySection.SPOTIFY to "Spotify"
            ).forEach { (section, label) ->
                FilterChip(
                    selected = librarySection == section,
                    onClick = { librarySection = section },
                    label = { Text(label, maxLines = 1, fontSize = 12.sp) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (librarySection == LibrarySection.PLAYLISTS) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Твои подборки", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(playlists.size.toString() + " плейлист(ов) · " + queueCount + " трек(ов) в очереди", color = colors.muted, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = onImportPlaylistM3u) { Text("Импорт M3U") }
                    Button(
                        onClick = { playlistName = ""; showCreateDialog = true },
                        enabled = queueCount > 0
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Из очереди")
                    }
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
                                TextButton(onClick = { onExportPlaylistM3u(playlist.id) }) {
                                    Text("M3U")
                                }
                                IconButton(onClick = { onPlayPlaylist(playlist.id) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести " + playlist.name, tint = colors.primary)
                                }
                                IconButton(onClick = { onAddQueueToPlaylist(playlist.id) }, enabled = queueCount > 0) {
                                    Icon(Icons.Filled.Add, contentDescription = "Добавить очередь в " + playlist.name, tint = colors.text)
                                }
                                IconButton(onClick = { pendingDeletePlaylistId = playlist.id }) {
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
                IconButton(onClick = { confirmClearHistory = true }, enabled = listeningHistory.isNotEmpty()) {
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
        } else if (librarySection == LibrarySection.SMART_MIXES) {
            val smartTracks = remember(listeningHistory) {
                SmartPlaylistEngine.mostPlayed(
                    history = listeningHistory,
                    nowMillis = System.currentTimeMillis(),
                    windowDays = 30,
                    limit = 30
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Часто слушаю", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Твои повторы за последние 30 дней · только на устройстве", color = colors.muted, fontSize = 11.sp)
                }
                Text(smartTracks.size.toString(), color = colors.primary, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            if (smartTracks.isEmpty()) {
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
                        Text("Микс появится после прослушиваний", color = colors.text, fontWeight = FontWeight.Bold)
                        Text("Glitchik соберёт подборку по твоей локальной истории. Никакие данные не отправляются в сеть.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(smartTracks, key = { it.uri }) { track ->
                        TrackRow(
                            track = TrackEntry(
                                uri = Uri.parse(track.uri),
                                title = track.title,
                                artist = track.artist,
                                album = track.album,
                                artworkUri = track.artworkUri?.let(Uri::parse)
                            ),
                            index = 0,
                            selected = track.uri == currentUri?.toString(),
                            colors = colors,
                            onClick = {
                                onPlayHistoryItem(
                                    PlayedTrack(
                                        uri = track.uri,
                                        title = track.title,
                                        artist = track.artist,
                                        album = track.album,
                                        artworkUri = track.artworkUri,
                                        playedAt = track.lastPlayedAt
                                    )
                                )
                            },
                            trailing = {
                                Text(
                                    "${track.playCount}×",
                                    color = colors.primary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        )
                    }
                }
            }
        } else if (librarySection == LibrarySection.SPOTIFY) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spotify · Liked Songs", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${spotifySavedTracks.size} сохранённых композиций · данные Spotify",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
                TextButton(onClick = onOpenSpotify) {
                    Text("Синхронизировать", color = Color(0xFF1DB954), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (spotifySavedTracks.isEmpty()) {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color(0xFF1DB954),
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Подключи Spotify", color = colors.text, fontWeight = FontWeight.Bold)
                        Text(
                            "После авторизации синхронизируй Liked Songs. Список и обложки появятся здесь.",
                            color = colors.muted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onOpenSpotify, modifier = Modifier.fillMaxWidth()) {
                            Text("Подключить Spotify")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(spotifySavedTracks, key = { it.id }) { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Воспроизвести ${track.title} в Spotify"
                                }
                                .clickable { onPlaySpotifyTrack(track) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceStrong),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!track.artworkUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = track.artworkUrl,
                                        contentDescription = "Обложка ${track.album}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = Color(0xFF1DB954),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    color = colors.text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    listOf(track.artists, track.album)
                                        .filter(String::isNotBlank)
                                        .joinToString(" · "),
                                    color = colors.muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onPlaySpotifyTrack(track) }) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = "Воспроизвести ${track.title}",
                                    tint = Color(0xFF1DB954)
                                )
                            }
                        }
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
    val pendingPlaylist = playlists.firstOrNull { it.id == pendingDeletePlaylistId }
    if (pendingDeletePlaylistId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePlaylistId = null },
            title = { Text("Удалить плейлист?") },
            text = {
                Text(
                    "Плейлист «" + (pendingPlaylist?.name ?: "без названия") +
                        "» будет удалён из локальной медиатеки. Файлы и музыка на устройстве не затрагиваются.",
                    color = colors.muted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletePlaylistId?.let(onDeletePlaylist)
                        pendingDeletePlaylistId = null
                    }
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePlaylistId = null }) { Text("Отмена") }
            }
        )
    }
    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("Очистить историю?") },
            text = {
                Text("Будут удалены только записи истории прослушивания. Музыкальные файлы, плейлисты и очередь останутся без изменений.",
                    color = colors.muted)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        confirmClearHistory = false
                    }
                ) { Text("Очистить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PlayerScreen(
    modifier: Modifier, player: Player?, title: String, artist: String, artworkUri: Uri?,
    isPlaying: Boolean, isShuffle: Boolean, repeatMode: Int, positionMs: Float, durationMs: Float,
    isScrubbing: Boolean, scrubPosition: Float, colors: GlitchPalette, preset: VisualPreset,
    hasTrack: Boolean, playbackToolsEnabled: Boolean, queue: List<TrackEntry>, currentIndex: Int,
    onQueueItemSelected: (Int) -> Unit, onRemoveQueueItem: (Int) -> Unit,
    onScrubStart: () -> Unit, onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit, onTogglePlay: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit,
    onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit, onPickAudio: () -> Unit,
    onOpenLyrics: () -> Unit, onOpenSourceLink: (String) -> Unit,
    onClosePlayer: () -> Unit, onOpenQueue: () -> Unit
) {
    val context = LocalContext.current
    var playbackSpeed by remember(player) { mutableStateOf(player?.playbackParameters?.speed ?: 1.0f) }
    var playbackPitch by remember(player) { mutableStateOf(player?.playbackParameters?.pitch ?: 1.0f) }
    val onPlaybackSpeedChange: (Float) -> Unit = { requested ->
        val normalized = PlaybackTuningPolicy.normalizeSpeed(requested)
        val currentPitch = player?.playbackParameters?.pitch ?: playbackPitch
        player?.setPlaybackParameters(PlaybackParameters(normalized, currentPitch))
        playbackSpeed = normalized
    }
    val onPlaybackPitchChange: (Float) -> Unit = { requested ->
        val normalized = PlaybackTuningPolicy.normalizePitch(requested)
        val currentSpeed = player?.playbackParameters?.speed ?: playbackSpeed
        player?.setPlaybackParameters(PlaybackParameters(currentSpeed, normalized))
        playbackPitch = normalized
    }
    val onStartSleepTimer: (Int) -> Unit = { minutes ->
        context.startService(Intent(context, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_START_SLEEP_TIMER
            putExtra(PlaybackService.EXTRA_SLEEP_TIMER_MINUTES, minutes)
        })
    }
    val onCancelSleepTimer: () -> Unit = {
        context.startService(Intent(context, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_CANCEL_SLEEP_TIMER
        })
    }
    val configuration = LocalConfiguration.current
    val layoutMode = resolvePlayerLayoutMode(configuration.screenWidthDp, configuration.screenHeightDp)
    val position = if (isScrubbing) scrubPosition else positionMs
    val compactLandscape = layoutMode == PlayerLayoutMode.COMPACT_LANDSCAPE
    val expandedLandscape = layoutMode == PlayerLayoutMode.EXPANDED_LANDSCAPE
    val upcoming = queue.indices.filter { it > currentIndex }.take(12)
    val soundCloudLink = player?.currentMediaItem
        ?.takeIf { it.mediaId.startsWith("soundcloud:") || it.mediaId.startsWith("extractor:SOUNDCLOUD:") }
        ?.mediaMetadata?.albumTitle?.toString()?.takeIf { it.startsWith("https://soundcloud.com/") }

    if (shouldUseSpotifyNowPlayingShell(preset.designPreset, isNowPlaying = true)) {
        SpotifyNowPlayingScreen(
            modifier = modifier,
            title = title,
            artist = artist,
            artworkUri = artworkUri,
            isPlaying = isPlaying,
            isShuffle = isShuffle,
            repeatMode = repeatMode,
            positionMs = positionMs,
            durationMs = durationMs,
            isScrubbing = isScrubbing,
            scrubPosition = scrubPosition,
            hasTrack = hasTrack,
            queueCount = queue.size,
            sourceUrl = soundCloudLink,
            onClosePlayer = onClosePlayer,
            onOpenQueue = onOpenQueue,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
            onTogglePlay = onTogglePlay,
            onPrevious = onPrevious,
            onNext = onNext,
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat,
            playbackSpeed = playbackSpeed,
            onPlaybackSpeedChange = onPlaybackSpeedChange,
            playbackPitch = playbackPitch,
            onPlaybackPitchChange = onPlaybackPitchChange,
            playbackToolsEnabled = playbackToolsEnabled,
            onStartSleepTimer = onStartSleepTimer,
            onCancelSleepTimer = onCancelSleepTimer,
            onPickAudio = onPickAudio,
            onOpenLyrics = onOpenLyrics,
            onOpenSourceLink = onOpenSourceLink
        )
        return
    }

    if (layoutMode == PlayerLayoutMode.PORTRAIT) {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
                    shape = RoundedCornerShape(if (preset.expressive) 34.dp else 24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                ) {
                    PlayerArtwork(
                        artworkUri, colors,
                        Modifier.fillMaxWidth().height((configuration.screenWidthDp.dp * 0.72f).coerceIn(220.dp, 330.dp))
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(title, color = colors.text, fontSize = 23.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = colors.muted, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(9.dp))
                    PlayerProgress(position, durationMs, hasTrack && player != null && durationMs > 0f,
                        isScrubbing, colors, onScrubStart, onScrub, onScrubEnd)
                    PlayerTransport(isPlaying, isShuffle, repeatMode, hasTrack, preset.expressive, colors,
                        onTogglePlay, onPrevious, onNext, onToggleShuffle, onToggleRepeat, compact = false)
                    Text(
                        when {
                            !hasTrack -> "Выбери композицию в медиатеке"
                            isPlaying -> "Сейчас воспроизводится"
                            else -> "Воспроизведение приостановлено"
                        },
                        color = colors.muted, fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                    )
                }
            }
            item { PlayerActions(hasTrack, onPickAudio, onOpenLyrics) }
            item {
                PlaybackToolsRow(
                    speed = playbackSpeed,
                    pitch = playbackPitch,
                    enabled = playbackToolsEnabled,
                    onSpeedChange = onPlaybackSpeedChange,
                    onPitchChange = onPlaybackPitchChange,
                    onStartSleepTimer = onStartSleepTimer,
                    onCancelSleepTimer = onCancelSleepTimer
                )
            }
            item {
                soundCloudLink?.let { link ->
                    TextButton(onClick = { onOpenSourceLink(link) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Открыть оригинал SoundCloud и страницу автора")
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Далее в очереди", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("${queue.size} композиций · ${upcoming.size} следующих", color = colors.muted, fontSize = 11.sp)
                    }
                    TextButton(onClick = onPickAudio) { Text("Добавить") }
                }
            }
            if (upcoming.isEmpty()) {
                item {
                    Text(if (queue.isEmpty()) "Очередь пока пуста." else "Это последний трек в очереди.",
                        color = colors.muted, fontSize = 12.sp)
                }
            } else {
                items(upcoming, key = { index -> "$index:${queue[index].uri}" }) { index ->
                    TrackRow(
                        track = queue[index],
                        index = index,
                        selected = false,
                        colors = colors,
                        onClick = { onQueueItemSelected(index) },
                        trailing = {
                            IconButton(
                                onClick = { onRemoveQueueItem(index) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Убрать " + queue[index].title + " из очереди",
                                    tint = colors.muted
                                )
                            }
                        }
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(if (expandedLandscape) 1.08f else 0.95f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerArtwork(artworkUri, colors, Modifier.weight(1f).fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(title, color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.width(1.dp).fillMaxHeight(0.82f).background(colors.border))
            Column(
                modifier = Modifier.weight(if (expandedLandscape) 0.98f else 1.05f).fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Text("СЕЙЧАС ИГРАЕТ", color = colors.muted, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(title, color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                PlayerProgress(position, durationMs, hasTrack && player != null && durationMs > 0f,
                    isScrubbing, colors, onScrubStart, onScrub, onScrubEnd)
                PlayerTransport(isPlaying, isShuffle, repeatMode, hasTrack, preset.expressive, colors,
                    onTogglePlay, onPrevious, onNext, onToggleShuffle, onToggleRepeat, compact = compactLandscape)
                PlayerActions(hasTrack, onPickAudio, onOpenLyrics)
                PlaybackToolsRow(
                    speed = playbackSpeed,
                    pitch = playbackPitch,
                    enabled = playbackToolsEnabled,
                    onSpeedChange = onPlaybackSpeedChange,
                    onPitchChange = onPlaybackPitchChange,
                    onStartSleepTimer = onStartSleepTimer,
                    onCancelSleepTimer = onCancelSleepTimer
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Далее", color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    Text("${queue.size} в очереди", color = colors.muted, fontSize = 10.sp)
                    soundCloudLink?.let { link -> TextButton(onClick = { onOpenSourceLink(link) }) { Text("Источник") } }
                }
                if (upcoming.isEmpty()) {
                    Text(if (queue.isEmpty()) "Добавь музыку, чтобы начать." else "Очередь закончилась.",
                        color = colors.muted, fontSize = 11.sp)
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        items(upcoming, key = { index -> "$index:${queue[index].uri}" }) { index ->
                            TrackRow(
                                track = queue[index],
                                index = index,
                                selected = false,
                                colors = colors,
                                onClick = { onQueueItemSelected(index) },
                                trailing = {
                                    IconButton(
                                        onClick = { onRemoveQueueItem(index) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Убрать " + queue[index].title + " из очереди",
                                            tint = colors.muted
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerArtwork(artworkUri: Uri?, colors: GlitchPalette, modifier: Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
        contentAlignment = Alignment.Center
    ) {
        if (artworkUri != null) {
            AsyncImage(model = artworkUri, contentDescription = "Обложка альбома",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.MusicNote, contentDescription = "Обложка отсутствует",
                tint = Color.White, modifier = Modifier.size(66.dp))
        }
        Surface(modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.30f)) {
            Text("NOW PLAYING", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
        }
    }
}

@Composable
private fun PlayerProgress(
    position: Float, duration: Float, enabled: Boolean, isScrubbing: Boolean, colors: GlitchPalette,
    onStart: () -> Unit, onChange: (Float) -> Unit, onFinished: () -> Unit
) {
    Slider(
        value = position.coerceIn(0f, duration.coerceAtLeast(1f)),
        onValueChange = { if (!isScrubbing) onStart(); onChange(it) },
        onValueChangeFinished = onFinished,
        valueRange = 0f..duration.coerceAtLeast(1f),
        enabled = enabled
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTime(position), color = colors.muted, fontSize = 10.sp)
        Text(formatTime(duration), color = colors.muted, fontSize = 10.sp)
    }
}

@Composable
private fun PlayerTransport(
    isPlaying: Boolean, isShuffle: Boolean, repeatMode: Int, hasTrack: Boolean,
    expressive: Boolean, colors: GlitchPalette,
    onTogglePlay: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit,
    onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit, compact: Boolean
) {
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.04f else 1f,
        animationSpec = spring<Float>(dampingRatio = 0.78f, stiffness = 520f),
        label = "player-transport-scale"
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onToggleShuffle, enabled = hasTrack) {
            Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать",
                tint = if (isShuffle) colors.primary else colors.muted)
        }
        IconButton(onClick = onPrevious, enabled = hasTrack) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = colors.text, modifier = Modifier.size(29.dp))
        }
        Surface(
            shape = if (expressive) RoundedCornerShape(22.dp, 32.dp, 22.dp, 32.dp) else CircleShape,
            color = colors.primary,
            modifier = Modifier.size(if (compact) 60.dp else 74.dp)
                .graphicsLayer { scaleX = playScale; scaleY = playScale }
                .clickable(enabled = hasTrack, onClick = onTogglePlay)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                    tint = colors.onPrimary, modifier = Modifier.size(if (compact) 31.dp else 38.dp))
            }
        }
        IconButton(onClick = onNext, enabled = hasTrack) {
            Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = colors.text, modifier = Modifier.size(29.dp))
        }
        IconButton(onClick = onToggleRepeat, enabled = hasTrack) {
            Icon(Icons.Filled.Repeat, contentDescription = "Повторять очередь",
                tint = if (repeatMode == Player.REPEAT_MODE_ALL) colors.primary else colors.muted)
        }
    }
}

@Composable
private fun PlayerActions(
    hasTrack: Boolean, onPickAudio: () -> Unit, onOpenLyrics: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPickAudio, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Файлы")
        }
        OutlinedButton(onClick = onOpenLyrics, enabled = hasTrack, modifier = Modifier.weight(1f)) {
            Icon(Icons.Filled.LibraryMusic, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Текст песни")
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
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val shape = if (preset.expressive) RoundedCornerShape(22.dp, 28.dp, 22.dp, 28.dp) else RoundedCornerShape(preset.cornerRadiusDp.dp)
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
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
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
    onSearch: (String, Set<CatalogSource>) -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenSoundCloud: () -> Unit,
    onPlayItem: (OnlineCatalogItem) -> Unit,
    onOpenProviderLink: (String) -> Unit,
    onDownloadCatalogItem: (OnlineCatalogItem) -> Unit
) {
    var selectedSourceNames by rememberSaveable {
        mutableStateOf(CatalogSource.entries.joinToString(",") { it.name })
    }
    val selectedSources = selectedSourceNames
        .split(",")
        .mapNotNull { name -> CatalogSource.entries.firstOrNull { it.name == name } }
        .toSet()
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Поиск музыки", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Одна выдача с понятным статусом каждого источника", color = colors.muted, fontSize = 12.sp)
            }
        }
        item {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
                shape = RoundedCornerShape(22.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(13.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Трек, исполнитель или видео") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    shape = RoundedCornerShape(if (preset.expressive) 22.dp else 14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank() && selectedSources.isNotEmpty()) {
                                onSearch(query.trim(), selectedSources)
                            }
                        }
                    )
                )
                Spacer(Modifier.height(12.dp))
                Text("Искать в", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CatalogSource.entries.forEach { source ->
                        FilterChip(
                            selected = source in selectedSources,
                            onClick = {
                                selectedSourceNames = (if (source in selectedSources) selectedSources - source
                                    else selectedSources + source)
                                    .sortedBy { it.ordinal }
                                    .joinToString(",") { it.name }
                            },
                            label = { Text(source.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onSearch(query.trim(), selectedSources) },
                    enabled = query.isNotBlank() && selectedSources.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(if (preset.expressive) 18.dp else 13.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            state.loading -> "Повторить поиск"
                            selectedSources.size == CatalogSource.entries.size -> "Искать во всех источниках"
                            else -> "Искать в выбранных источниках"
                        }
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenSpotify, modifier = Modifier.weight(1f)) { Text("Spotify") }
                OutlinedButton(onClick = onOpenSoundCloud, modifier = Modifier.weight(1f)) { Text("SoundCloud") }
            }
        }
        if (state.query.isNotBlank() && state.query != query.trim()) {
            item {
                Text(
                    "Показана предыдущая выдача для: " + state.query + ". Нажми поиск, чтобы обновить её.",
                    color = colors.muted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
        if (state.loading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Запрашиваем подключённые каталоги…", color = colors.muted, fontSize = 12.sp)
                }
            }
        } else if (state.query.isNotBlank()) {
            item { Text(state.message, color = colors.muted, fontSize = 12.sp) }
        }
        state.spotifyMessage?.let { message -> item { ProviderStatusLine("Spotify", message, colors) } }
        state.youtubeMusicMessage?.let { message ->
            item { ProviderStatusLine("YouTube Music", message, colors) }
        }
        state.youtubeMessage?.let { message -> item { ProviderStatusLine("YouTube", message, colors) } }
        state.soundCloudMessage?.let { message -> item { ProviderStatusLine("SoundCloud", message, colors) } }
        state.peerTubeMessage?.let { message -> item { ProviderStatusLine("PeerTube", message, colors) } }
        state.bandcampMessage?.let { message -> item { ProviderStatusLine("Bandcamp", message, colors) } }
        state.mediaCccMessage?.let { message -> item { ProviderStatusLine("media.ccc.de", message, colors) } }
        if (state.items.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Результаты", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(state.items.size.toString(), color = colors.muted, fontSize = 11.sp)
                }
            }
            items(state.items, key = { item -> item.source.name + ":" + item.id }) { item ->
                CatalogResultCard(
                    item = item, colors = colors,
                    onPlay = { onPlayItem(item) },
                    onOpenOriginal = { onOpenProviderLink(item.permalinkUrl) },
                    onDownload = if (item.source == CatalogSource.PEERTUBE) {
                        { onDownloadCatalogItem(item) }
                    } else null
                )
            }
        } else if (state.query.isNotBlank() && state.query == query.trim() && !state.loading) {
            item {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
                ) {
                    Text("Результатов пока нет", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Проверь выбранные источники и их подключение. Ошибки каждого сервиса показаны выше.",
                        color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp
                    )
                }
            }
        }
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
    onDownload: (() -> Unit)?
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
                if (onDownload != null) {
                    TextButton(onClick = onDownload) {
                        Text("Проверить загрузку")
                    }
                }
                if (item.source != CatalogSource.YOUTUBE_MUSIC && item.source != CatalogSource.YOUTUBE) {
                    TextButton(onClick = onOpenOriginal, enabled = item.permalinkUrl.isNotBlank()) {
                        Text("Источник")
                    }
                }
                Button(
                    onClick = onPlay,
                    enabled = item.source != CatalogSource.SOUNDCLOUD || item.playable,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        when (item.source) {
                            CatalogSource.SPOTIFY -> "Воспроизвести через Spotify"
                            CatalogSource.YOUTUBE_MUSIC -> "Играть здесь"
                            CatalogSource.YOUTUBE -> "Играть здесь"
                            CatalogSource.SOUNDCLOUD -> if (item.playable) "Играть" else "Недоступно"
                            CatalogSource.PEERTUBE,
                            CatalogSource.BANDCAMP,
                            CatalogSource.MEDIA_CCC -> if (item.playable) "Играть" else "Недоступно"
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
    val locale = LocalLocale.current.platformLocale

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
                    String.format(locale, "%.1f kHz", band.centerFrequencyHz / 1_000f)
                } else {
                    band.centerFrequencyHz.toString() + " Hz"
                }
                val gainLabel = String.format(locale, "%+.1f dB", band.levelMb / 100f)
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
    onRemove: (Int) -> Unit,
    title: String = "Очередь"
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${queue.size} ${trackWord(queue.size)}", color = colors.muted, fontSize = 12.sp)
            }
            IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Добавить", tint = colors.text) }
            IconButton(onClick = { confirmClear = true }, enabled = queue.isNotEmpty()) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Очистить очередь", tint = colors.primary) }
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    (index + 1).toString(),
                                    color = if (index == currentIndex) colors.primary else colors.muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp)
                                )
                                IconButton(
                                    onClick = { onRemove(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Убрать " + track.title + " из очереди",
                                        tint = colors.muted
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Очистить очередь?") },
            text = {
                Text("Все элементы будут удалены из текущей очереди. Сами музыкальные файлы и сохранённые плейлисты не изменятся.",
                    color = colors.muted)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClear()
                        confirmClear = false
                    }
                ) { Text("Очистить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Отмена") }
            }
        )
    }
}

@UnstableApi
@Composable
private fun SettingsScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    selectedPreset: VisualPreset,
    onPresetSelected: (VisualPreset) -> Unit,
    miniPlayerPlacement: MiniPlayerPlacement,
    onMiniPlayerPlacementSelected: (MiniPlayerPlacement) -> Unit,
    youtubeApiKey: String,
    soundCloudGatewayUrl: String,
    onSaveOnlineSettings: (String, String) -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenSoundCloud: () -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit
) {
    var section by rememberSaveable { mutableStateOf(SettingsSection.APPEARANCE) }
    var themeQuery by rememberSaveable { mutableStateOf("") }
    var selectedStyle by rememberSaveable { mutableStateOf<DesignSurfaceStyle?>(null) }
    var youtubeKeyInput by remember(youtubeApiKey) { mutableStateOf(youtubeApiKey) }
    var gatewayInput by remember(soundCloudGatewayUrl) { mutableStateOf(soundCloudGatewayUrl) }
    var showYoutubeKey by remember { mutableStateOf(false) }
    var directUrl by remember { mutableStateOf("") }
    var confirmsRights by remember { mutableStateOf(false) }
    var wifiOnly by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val visiblePresets = remember(themeQuery, selectedStyle) {
        VisualPreset.entries.filter { preset ->
            (selectedStyle == null || preset.designPreset.surfaceStyle == selectedStyle) &&
                (themeQuery.isBlank() || preset.title.contains(themeQuery.trim(), ignoreCase = true) ||
                    preset.description.contains(themeQuery.trim(), ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item {
            Column {
                Text("Настройки", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Внешний вид, подключения и управление данными", color = colors.muted, fontSize = 12.sp)
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SettingsSection.entries.forEach { tab ->
                    FilterChip(selected = section == tab, onClick = { section = tab }, label = { Text(tab.title) })
                }
            }
        }
        when (section) {
            SettingsSection.APPEARANCE -> {
                item {
                    GlitchPanel(
                        modifier = Modifier.fillMaxWidth(), colors = colors, preset = selectedPreset,
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
                    ) {
                        Text("Активное оформление", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(selectedPreset.title, color = colors.primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(selectedPreset.description, color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(colors.primary, colors.secondary, colors.surfaceStrong, colors.backgroundBottom).forEach { sample ->
                                Box(
                                    Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp))
                                        .background(sample).border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = themeQuery, onValueChange = { themeQuery = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Найти оформление") },
                        placeholder = { Text("One UI, OLED, Paper…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedStyle == null,
                            onClick = { selectedStyle = null },
                            label = { Text("Все стили") }
                        )
                        DesignSurfaceStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = if (selectedStyle == style) null else style },
                                label = { Text(style.name.lowercase().replace('_', ' ')) }
                            )
                        }
                    }
                }
                item { Text(visiblePresets.size.toString() + " вариантов", color = colors.muted, fontSize = 11.sp) }
                items(visiblePresets, key = { it.name }) { preset ->
                    PresetCard(preset, selectedPreset == preset, onClick = { onPresetSelected(preset) })
                }
                item {
                    GlitchPanel(
                        modifier = Modifier.fillMaxWidth(), colors = colors, preset = selectedPreset,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                    ) {
                        Text("Положение мини-плеера", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Настраивается независимо от основной компоновки.", color = colors.muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        MiniPlayerPlacement.entries.forEach { placement ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable {
                                    onMiniPlayerPlacementSelected(placement)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (placement == miniPlayerPlacement) colors.primary.copy(alpha = 0.14f) else colors.surface,
                                border = BorderStroke(1.dp, if (placement == miniPlayerPlacement) colors.primary else colors.border)
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(placement.title, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(placement.description, color = colors.muted, fontSize = 10.sp)
                                    }
                                    if (placement == miniPlayerPlacement) Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
                                }
                            }
                        }
                    }
                }
            }
            SettingsSection.CONNECTIONS -> {
                item {
                    SettingsActionPanel(
                        "Glitchik AI Hub",
                        "OpenAI-compatible, Anthropic, Gemini и локальные Ollama/LM Studio. Ключи хранятся через Android Keystore.",
                        "Открыть AI Hub", colors, selectedPreset
                    ) { context.startActivity(Intent(context, com.glitchik.app.ai.AiHubActivity::class.java)) }
                }
                item {
                    SettingsActionPanel(
                        "Bloobby",
                        "Музыкальный компаньон с реакциями, анимациями и управлением звуковыми сигналами.",
                        "Открыть Bloobby", colors, selectedPreset
                    ) { context.startActivity(Intent(context, com.glitchik.app.mascot.MascotActivity::class.java)) }
                }
                item {
                    SettingsActionPanel(
                        "Spotify Connect",
                        "Официальная авторизация и команды на активном Spotify-устройстве. Сам аудиопоток остаётся в Spotify.",
                        "Подключить Spotify", colors, selectedPreset, onOpenSpotify
                    )
                }
                item {
                    SettingsActionPanel(
                        "SoundCloud",
                        "OAuth 2.1 + PKCE, личные лайки и доступные автором потоки. Нужен ваш HTTPS gateway и credentials на сервере.",
                        "Подключить SoundCloud", colors, selectedPreset, onOpenSoundCloud
                    )
                }
                item {
                    Text(
                        "Glitchik не вставляет собственную рекламу и не требует подписки на приложение. Реклама и офлайн-ограничения внутри Spotify, YouTube и SoundCloud управляются самими сервисами и не обходятся.",
                        color = colors.muted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
                item {
                    GlitchPanel(
                        modifier = Modifier.fillMaxWidth(), colors = colors, preset = selectedPreset,
                        shape = RoundedCornerShape(21.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                    ) {
                        Text("Параметры источников", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        OutlinedTextField(
                            value = youtubeKeyInput, onValueChange = { youtubeKeyInput = it.trim() },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            visualTransformation = if (showYoutubeKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { showYoutubeKey = !showYoutubeKey }) {
                                    Text(if (showYoutubeKey) "Скрыть" else "Показать")
                                }
                            },
                            label = { Text("YouTube Data API v3 key") },
                            placeholder = { Text("Ключ хранится зашифрованно") }
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = gatewayInput, onValueChange = { gatewayInput = it.trim() },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("SoundCloud gateway HTTPS URL") },
                            placeholder = { Text("https://…workers.dev") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                        Spacer(Modifier.height(9.dp))
                        Button(onClick = { onSaveOnlineSettings(youtubeKeyInput, gatewayInput) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Сохранить параметры")
                        }
                        Text(
                            "YouTube Data API возвращает метаданные, а не аудиофайл. Client Secret SoundCloud хранится только на сервере.",
                            color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
                        )
                    }
                }
            }
            SettingsSection.STORAGE -> {
                item {
                    SettingsActionPanel(
                        "Кэш Media3",
                        "Временный HTTPS-кэш с ограничением 512 MiB. Локальные файлы и скачанные материалы хранятся отдельно.",
                        "Управление кэшем", colors, selectedPreset
                    ) {
                        context.startActivity(Intent(context, com.glitchik.app.cache.CacheManagementActivity::class.java))
                    }
                }
                item {
                    SettingsActionPanel(
                        "Загрузки",
                        "Системные загрузки Glitchik: прогресс, открытие готовых файлов и отмена незавершённых задач.",
                        "Открыть загрузки", colors, selectedPreset
                    ) {
                        context.startActivity(Intent(context, com.glitchik.app.downloads.DownloadsActivity::class.java))
                    }
                }
                item {
                    Text(
                        "Очистка кэша отделена от медиатеки, истории и скачанных файлов. Данные пользователя не очищаются автоматически.",
                        color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
                    )
                }
            }
            SettingsSection.DOWNLOADS -> {
                item {
                    GlitchPanel(
                        modifier = Modifier.fillMaxWidth(), colors = colors, preset = selectedPreset,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
                    ) {
                        Text("Загрузка прямого файла", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Укажи прямую HTTPS-ссылку на файл, который имеешь право сохранять. Системный DownloadManager выполняет загрузку в фоне.",
                            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = directUrl, onValueChange = { directUrl = it.trim() },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Прямая HTTPS-ссылка") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
                            Column(Modifier.weight(1f)) {
                                Text("Только Wi-Fi", color = colors.text, fontSize = 12.sp)
                                Text("Для больших файлов", color = colors.muted, fontSize = 10.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = confirmsRights, onCheckedChange = { confirmsRights = it })
                            Text("Подтверждаю право сохранить этот файл", color = colors.muted, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onDownloadUrl(directUrl, wifiOnly) },
                            enabled = confirmsRights && directUrl.startsWith("https://", ignoreCase = true),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(7.dp))
                            Text("Начать загрузку")
                        }
                    }
                }
                item {
                    Text(
                        "Страницы Spotify, YouTube и других сервисов не подменяются прямыми файлами. Защищённые потоки и обход ограничений не поддерживаются.",
                        color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsActionPanel(
    title: String,
    description: String,
    actionLabel: String,
    colors: GlitchPalette,
    preset: VisualPreset,
    onClick: () -> Unit
) {
    GlitchPanel(
        modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
        shape = RoundedCornerShape(21.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
    ) {
        Text(title, color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(description, color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(11.dp))
        Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(actionLabel) }
    }
}

@Composable
private fun PresetCard(preset: VisualPreset, selected: Boolean, onClick: () -> Unit) {
    val colors = preset.palette
    val style = preset.designPreset.surfaceStyle
    val cardShape = when (style) {
        DesignSurfaceStyle.BRUTAL -> RoundedCornerShape(6.dp)
        DesignSurfaceStyle.PIXEL -> RoundedCornerShape(3.dp)
        DesignSurfaceStyle.INDUSTRIAL -> RoundedCornerShape(8.dp)
        else -> RoundedCornerShape(preset.cornerRadiusDp.dp)
    }
    val swatchShape = when (style) {
        DesignSurfaceStyle.PIXEL -> RoundedCornerShape(2.dp)
        DesignSurfaceStyle.BRUTAL -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape((preset.cornerRadiusDp / 2).coerceAtLeast(6).dp)
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.99f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>(),
        label = "preset-card-motion"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(onClick = onClick)
            .animateContentSize(),
        shape = cardShape,
        color = if (selected) colors.surfaceStrong else colors.surface,
        border = BorderStroke(
            if (style == DesignSurfaceStyle.BRUTAL || style == DesignSurfaceStyle.OUTLINE) 2.dp else 1.dp,
            if (selected) colors.primary else colors.border
        ),
        shadowElevation = when (style) {
            DesignSurfaceStyle.NEUMORPHIC, DesignSurfaceStyle.NEON, DesignSurfaceStyle.HOLOGRAPHIC -> 3.dp
            else -> 0.dp
        },
        tonalElevation = if (selected && style == DesignSurfaceStyle.EXPRESSIVE) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(swatchShape)
                    .background(Brush.linearGradient(listOf(
                        colors.coverStart,
                        colors.coverMiddle,
                        colors.coverEnd
                    )))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.title, color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(preset.description, color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary, modifier = Modifier.size(19.dp))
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
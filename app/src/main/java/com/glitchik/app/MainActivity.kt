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
import org.json.JSONArray
import org.json.JSONObject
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
import androidx.compose.material.icons.filled.Code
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
import androidx.compose.material.icons.filled.RepeatOne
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
import androidx.compose.material3.SliderDefaults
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
import com.glitchik.app.youtube.YouTubeScreen
import com.glitchik.app.rust.GlitchikRustBridge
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

internal enum class VisualPreset(val title: String, val description: String) {
    MATERIAL1(
        title = "Material 1",
        description = "Классический Material Design: чёткие тени, плотные формы, FAB-геометрия"
    ),
    MATERIAL2(
        title = "Material 2",
        description = "Округлые поверхности, тональные цвета и мягкая иерархия"
    ),
    MATERIAL3(
        title = "Material 3",
        description = "Тональные палитры, рольевая типографика и чистые состояния"
    ),
    MATERIAL_YOU(
        title = "Material You",
        description = "Динамические цвета из обоев устройства и живые акценты"
    ),
    MATERIAL3_EXPRESSIVE(
        title = "Material 3 Expressive",
        description = "Пружинящие переходы, адаптивные формы и выразительная геометрия"
    ),
    LIQUID_GLASS(
        title = "Liquid Glass",
        description = "Светопреломление, стеклянные слои и мягкая глубина"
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

internal data class GlitchPalette(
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
    VisualPreset.MATERIAL1 -> GlitchPalette(
        backgroundTop = Color(0xFF263238),
        backgroundBottom = Color(0xFF171A1C),
        surface = Color(0xFF37474F),
        surfaceStrong = Color(0xFF455A64),
        primary = Color(0xFF40C4FF),
        onPrimary = Color(0xFF00202E),
        secondary = Color(0xFFFFAB40),
        text = Color(0xFFF5F5F5),
        muted = Color(0xFFB0BEC5),
        border = Color(0xFF546E7A),
        coverStart = Color(0xFF0277BD),
        coverMiddle = Color(0xFF00838F),
        coverEnd = Color(0xFF2E7D32),
        nav = Color(0xE6263238)
    )
    VisualPreset.MATERIAL2 -> GlitchPalette(
        backgroundTop = Color(0xFF1E2025),
        backgroundBottom = Color(0xFF121316),
        surface = Color(0xFF2A2C31),
        surfaceStrong = Color(0xFF35373D),
        primary = Color(0xFF6200EE),
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF03DAC6),
        text = Color(0xFFFFFFFF),
        muted = Color(0xFFB3B6BD),
        border = Color(0xFF46484F),
        coverStart = Color(0xFF7C4DFF),
        coverMiddle = Color(0xFF536DFE),
        coverEnd = Color(0xFF00BCD4),
        nav = Color(0xF21E2025)
    )
    VisualPreset.MATERIAL3 -> GlitchPalette(
        backgroundTop = Color(0xFF1B1B1F),
        backgroundBottom = Color(0xFF121214),
        surface = Color(0xFF2B2B2F),
        surfaceStrong = Color(0xFF36363A),
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        secondary = Color(0xFFEFB8C8),
        text = Color(0xFFE6E0E9),
        muted = Color(0xFFCAC4D0),
        border = Color(0xFF49454F),
        coverStart = Color(0xFF6750A4),
        coverMiddle = Color(0xFF7D5260),
        coverEnd = Color(0xFF5B5B60),
        nav = Color(0xFF1B1B1F)
    )
    VisualPreset.MATERIAL_YOU -> GlitchPalette(
        backgroundTop = Color(0xFF1C1B1F),
        backgroundBottom = Color(0xFF141216),
        surface = Color(0xFF2B2930),
        surfaceStrong = Color(0xFF36343B),
        primary = Color(0xFFCFBCFF),
        onPrimary = Color(0xFF382C56),
        secondary = Color(0xFFCBC2DC),
        text = Color(0xFFE6E0E9),
        muted = Color(0xFFCAC4D0),
        border = Color(0xFF49454F),
        coverStart = Color(0xFF9B7CFF),
        coverMiddle = Color(0xFF6CA5FF),
        coverEnd = Color(0xFF80CBC4),
        nav = Color(0xFF1C1B1F)
    )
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
    surfaceTreatment: SurfaceTreatment
): GlitchPalette {
    val surfaces = when (surfaceTreatment) {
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
    YOUTUBE("YouTube")
}

private enum class LibrarySection {
    TRACKS, PLAYLISTS, HISTORY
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
    private val cobaltBaseUrlState = mutableStateOf("")
    private val cobaltApiKeyState = mutableStateOf("")
    private val spotifyConnectedState = mutableStateOf<Boolean?>(null)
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
    private val youtubePresetState = mutableStateOf(VisualPreset.MATERIAL3)
    private val accentChoiceState = mutableStateOf(AccentChoice.ROSE)
    private val surfaceTreatmentState = mutableStateOf(SurfaceTreatment.SOFT)
    private val miniPlayerPlacementState = mutableStateOf(MiniPlayerPlacement.BOTTOM)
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
        spotifyOAuthClient.pushSessionToCore()
        refreshSpotifyStatus()
        playlistsState.value = playlistStore.loadAll()
        historyStore = ListeningHistoryStore(applicationContext)
        refreshListeningHistory()
        equalizerSettingsStore = EqualizerSettingsStore(applicationContext)
        equalizerUiState.value = equalizerSettingsStore.readUiState()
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
        val savedYoutubePreset = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .getString("youtube_visual_preset", VisualPreset.MATERIAL3.name)
        youtubePresetState.value = VisualPreset.entries.firstOrNull { it.name == savedYoutubePreset }
            ?: VisualPreset.MATERIAL3
        val prefs = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
        youtubeApiKeyState.value = prefs.getString("youtube_data_api_key", "").orEmpty()
        soundCloudGatewayUrlState.value = prefs.getString("soundcloud_gateway_url", "").orEmpty()
        val savedCobaltUrl = prefs.getString("cobalt_base_url", "").orEmpty()
        val savedCobaltKey = prefs.getString("cobalt_api_key", "").orEmpty()
        cobaltBaseUrlState.value = savedCobaltUrl
        cobaltApiKeyState.value = savedCobaltKey
        if (savedCobaltUrl.isNotBlank() && GlitchikRustBridge.isAvailable) {
            // Re-apply the stored cobalt instance to the Rust core on startup.
            runCatching {
                GlitchikRustBridge.coreCommand(
                    JSONObject()
                        .put("op", "cobalt.configure")
                        .put("base_url", savedCobaltUrl)
                        .put("api_key", savedCobaltKey)
                        .toString()
                )
            }
        }
        accentChoiceState.value = AccentChoice.entries.firstOrNull {
            it.name == prefs.getString("accent_choice", AccentChoice.ROSE.name)
        } ?: AccentChoice.ROSE
        surfaceTreatmentState.value = SurfaceTreatment.entries.firstOrNull {
            it.name == prefs.getString("surface_treatment", SurfaceTreatment.SOFT.name)
        } ?: SurfaceTreatment.SOFT
        miniPlayerPlacementState.value = MiniPlayerPlacement.entries.firstOrNull {
            it.name == prefs.getString("mini_player_placement", MiniPlayerPlacement.BOTTOM.name)
        } ?: MiniPlayerPlacement.BOTTOM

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
                cobaltBaseUrl = cobaltBaseUrlState.value,
                cobaltApiKey = cobaltApiKeyState.value,
                visualPreset = visualPresetState.value,
                youtubeVisualPreset = youtubePresetState.value,
                accentChoice = accentChoiceState.value,
                surfaceTreatment = surfaceTreatmentState.value,
                miniPlayerPlacement = miniPlayerPlacementState.value,
                onVisualPresetChange = ::saveVisualPreset,
                onYoutubeVisualPresetChange = ::saveYoutubeVisualPreset,
                onAccentChoiceChange = ::saveAccentChoice,
                onSurfaceTreatmentChange = ::saveSurfaceTreatment,
                onMiniPlayerPlacementChange = ::saveMiniPlayerPlacement,
                onDownloadUrl = ::downloadAuthorizedMedia,
                onSaveOnlineSettings = ::saveOnlineSettings,
                onSearchOnline = ::searchOnline,
                onLoadSpotifyCollection = ::loadSpotifyCollection,
                spotifyConnected = spotifyConnectedState.value,
                onDisconnectSpotify = ::disconnectSpotify,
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
                onMascotSpeak = ::speakMascot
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
        onlineScope.cancel()
        mascotTts?.stop()
        mascotTts?.shutdown()
        mascotTts = null
        equalizerSettingsStore.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        super.onDestroy()
    }

    private fun speakMascot() {
        val tts = mascotTts
        if (tts == null) {
            Toast.makeText(this, "Голосовой движок Android ещё запускается", Toast.LENGTH_SHORT).show()
            return
        }
        tts.setPitch(1.58f)
        tts.setSpeechRate(1.02f)
        tts.speak("Привет! Я Блобби! Давай включим что-нибудь классное!", TextToSpeech.QUEUE_FLUSH, null, "blobby-greeting")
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
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit()
            .putString("visual_preset", preset.name)
            .apply()
    }

    private fun saveYoutubeVisualPreset(preset: VisualPreset) {
        youtubePresetState.value = preset
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit()
            .putString("youtube_visual_preset", preset.name)
            .apply()
    }

    private fun saveAccentChoice(choice: AccentChoice) {
        accentChoiceState.value = choice
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit().putString("accent_choice", choice.name).apply()
    }

    private fun saveSurfaceTreatment(treatment: SurfaceTreatment) {
        surfaceTreatmentState.value = treatment
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit().putString("surface_treatment", treatment.name).apply()
    }

    private fun saveMiniPlayerPlacement(placement: MiniPlayerPlacement) {
        miniPlayerPlacementState.value = placement
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit().putString("mini_player_placement", placement.name).apply()
    }

    /**
     * Downloads a direct HTTPS audio/video file supplied by the user.
     * The app saves the original file bytes; it does not transcode, extract streams,
     * bypass DRM, or download content from streaming-service pages.
     */
    private fun saveOnlineSettings(
        youtubeApiKey: String,
        soundCloudGatewayUrl: String,
        cobaltBaseUrl: String,
        cobaltApiKey: String
    ) {
        val normalizedKey = youtubeApiKey.trim()
        val normalizedGateway = soundCloudGatewayUrl.trim().trimEnd('/')
        if (normalizedGateway.isNotBlank()) {
            val gatewayUri = runCatching { Uri.parse(normalizedGateway) }.getOrNull()
            if (gatewayUri?.scheme != "https" || gatewayUri.host.isNullOrBlank()) {
                Toast.makeText(this, "SoundCloud gateway должен быть HTTPS-адресом", Toast.LENGTH_LONG).show()
                return
            }
        }

        val normalizedCobalt = cobaltBaseUrl.trim().trimEnd('/')
        val normalizedCobaltKey = cobaltApiKey.trim()
        if (GlitchikRustBridge.isAvailable) {
            // The Rust core validates the instance (https rules for API keys,
            // honest error messages) — persist only what it accepted.
            val command = JSONObject()
                .put("op", "cobalt.configure")
                .put("base_url", normalizedCobalt)
                .put("api_key", normalizedCobaltKey)
                .toString()
            val response = runCatching { JSONObject(GlitchikRustBridge.coreCommand(command)) }.getOrNull()
            if (response == null || !response.optBoolean("ok")) {
                Toast.makeText(
                    this,
                    response?.optString("error") ?: "Не удалось применить настройки cobalt",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        youtubeApiKeyState.value = normalizedKey
        soundCloudGatewayUrlState.value = normalizedGateway
        cobaltBaseUrlState.value = normalizedCobalt
        cobaltApiKeyState.value = normalizedCobaltKey
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putString("youtube_data_api_key", normalizedKey)
            .putString("soundcloud_gateway_url", normalizedGateway)
            .putString("cobalt_base_url", normalizedCobalt)
            .putString("cobalt_api_key", normalizedCobaltKey)
            .apply()
        Toast.makeText(this, "Настройки онлайн-источников сохранены", Toast.LENGTH_SHORT).show()
    }

    /**
     * Load a Spotify collection (library / playlists / top / recently played)
     * through the Rust core and render it in the search results area.
     */
    private fun loadSpotifyCollection(op: String, title: String) {
        if (!GlitchikRustBridge.isAvailable) {
            Toast.makeText(this, "Rust core недоступен в этой сборке", Toast.LENGTH_LONG).show()
            return
        }
        onlineScope.launch {
            spotifyOAuthClient.pushSessionToCore()
            val command = JSONObject().put("op", op).put("limit", 30).toString()
            val response = runCatching {
                JSONObject(GlitchikRustBridge.coreCommand(command))
            }.getOrNull()
            if (response == null || !response.optBoolean("ok")) {
                Toast.makeText(
                    this@MainActivity,
                    response?.optString("error") ?: "Spotify недоступен: подключите аккаунт в Настройках.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val data = response.opt("data")
            val items = mutableListOf<OnlineCatalogItem>()
            if (op == "spotify.playlists" && data is JSONArray) {
                for (i in 0 until data.length()) {
                    val p = data.optJSONObject(i) ?: continue
                    val id = p.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val total = p.optInt("tracks_total")
                    items.add(
                        OnlineCatalogItem(
                            source = CatalogSource.SPOTIFY,
                            kind = CatalogItemKind.TRACK,
                            id = id,
                            title = p.optString("name").ifBlank { "Плейлист" },
                            creator = "$total треков",
                            collection = "Плейлист Spotify",
                            artworkUrl = p.optString("image").takeIf { it.isNotBlank() },
                            permalinkUrl = "https://open.spotify.com/playlist/$id",
                            playable = true,
                            attribution = "Spotify · плейлист",
                            isCollection = true
                        )
                    )
                }
            } else if (data is JSONArray) {
                items.addAll(mapSpotifyMediaItems(data))
            }
            onlineSearchState.value = OnlineSearchState(
                query = title,
                items = items,
                loading = false,
                message = if (items.isEmpty()) {
                    "Пусто — возможно, нужно войти в Spotify заново."
                } else {
                    "Получено: ${items.size}. Нажми, чтобы играть (официальное превью) или открыть плейлист."
                }
            )
        }
    }

    /** Map Rust-core MediaItem JSON into search result cards. */
    private fun mapSpotifyMediaItems(arr: JSONArray): List<OnlineCatalogItem> {
        val out = mutableListOf<OnlineCatalogItem>()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val rawId = m.optString("id").takeIf { it.isNotBlank() } ?: continue
            val bareId = rawId.removePrefix("sp:")
            out.add(
                OnlineCatalogItem(
                    source = CatalogSource.SPOTIFY,
                    kind = CatalogItemKind.TRACK,
                    id = bareId,
                    title = m.optString("title").ifBlank { "Без названия" },
                    creator = m.optString("artist").ifBlank { "Spotify" },
                    collection = m.optString("album").takeIf { it.isNotBlank() },
                    artworkUrl = m.optString("artwork_url").takeIf { it.isNotBlank() },
                    durationMs = m.optLong("duration_ms").takeIf { it > 0L },
                    permalinkUrl = m.optString("permalink")
                        .ifBlank { "https://open.spotify.com/track/$bareId" },
                    playable = true,
                    attribution = "Spotify · превью"
                )
            )
        }
        return out
    }

    override fun onResume() {
        super.onResume()
        refreshSpotifyStatus()
    }

    private fun refreshSpotifyStatus() {
        spotifyConnectedState.value = spotifyOAuthClient.hasStoredSession()
    }

    private fun disconnectSpotify() {
        spotifyOAuthClient.disconnect()
        refreshSpotifyStatus()
        Toast.makeText(this, "Аккаунт Spotify отключён", Toast.LENGTH_SHORT).show()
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

        onlineScope.launch {
            val results = mutableListOf<OnlineCatalogItem>()
            var spotifyMessage: String? = null
            var youtubeMessage: String? = null
            var soundCloudMessage: String? = null
            var cobaltMessage: String? = null
            var tuneinMessage: String? = null

            val isDirectUrl =
                normalizedQuery.startsWith("http://") || normalizedQuery.startsWith("https://")
            if (isDirectUrl) {
                // A pasted link is resolved by the user's own cobalt instance;
                // provider search makes no sense for a direct URL.
                val configResponse = runCatching {
                    JSONObject(GlitchikRustBridge.coreCommand("""{"op":"cobalt.config"}"""))
                }.getOrNull()
                val configured = configResponse != null && configResponse.optBoolean("ok") == true &&
                    !configResponse.getJSONObject("data").getJSONObject("config").isNull("base_url")
                if (configured) {
                    val parsed = runCatching { Uri.parse(normalizedQuery) }.getOrNull()
                    results.add(
                        OnlineCatalogItem(
                            source = CatalogSource.COBALT,
                            kind = CatalogItemKind.TRACK,
                            id = normalizedQuery,
                            title = parsed?.lastPathSegment?.takeIf { it.isNotBlank() }
                                ?: parsed?.host
                                ?: normalizedQuery,
                            creator = "Cobalt",
                            permalinkUrl = normalizedQuery,
                            playable = true,
                            attribution = "через cobalt instance"
                        )
                    )
                } else {
                    cobaltMessage =
                        "Cobalt не настроен: укажи адрес своего инстанса в Настройках → Онлайн-источники."
                }
            } else {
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

                // TuneIn (ported from tizonia's connector): free internet radio,
                // resolved through the public RadioTime API — no key, no account.
                val tuneinResponse = runCatching {
                    JSONObject(
                        GlitchikRustBridge.coreCommand(
                            JSONObject().put("op", "tunein.search").put("query", normalizedQuery).toString()
                        )
                    )
                }.getOrNull()
                if (tuneinResponse == null || !tuneinResponse.optBoolean("ok")) {
                    tuneinMessage = tuneinResponse?.optString("error") ?: "TuneIn недоступен."
                } else {
                    val stations = tuneinResponse.getJSONObject("data").getJSONArray("stations")
                    for (i in 0 until minOf(stations.length(), 6)) {
                        val s = stations.getJSONObject(i)
                        val guideId = s.getString("guide_id")
                        results.add(
                            OnlineCatalogItem(
                                source = CatalogSource.TUNEIN,
                                kind = CatalogItemKind.TRACK,
                                id = guideId,
                                title = s.getString("name"),
                                creator = s.optString("description").ifBlank { "TuneIn Radio" },
                                collection = "TuneIn",
                                artworkUrl = s.optString("image").takeIf { it.isNotEmpty() },
                                permalinkUrl = "https://www.tunein.com/radio/?guideId=$guideId",
                                playable = true,
                                attribution = "TuneIn"
                            )
                        )
                    }
                }
            }

            onlineSearchState.value = OnlineSearchState(
                query = normalizedQuery,
                items = results,
                loading = false,
                message = if (results.isEmpty()) "По этому запросу пока нет результатов." else "Получено результатов: ${results.size}",
                spotifyMessage = spotifyMessage,
                youtubeMessage = youtubeMessage,
                soundCloudMessage = soundCloudMessage,
                cobaltMessage = cobaltMessage,
                tuneinMessage = tuneinMessage
            )
        }
    }

    private fun playCatalogItem(item: OnlineCatalogItem) {
        when (item.source) {
            CatalogSource.SPOTIFY -> {
                if (item.isCollection) {
                    onlineScope.launch {
                        val command = JSONObject()
                            .put("op", "spotify.playlist_tracks")
                            .put("id", item.id)
                            .put("limit", 50)
                            .toString()
                        val response = runCatching {
                            JSONObject(GlitchikRustBridge.coreCommand(command))
                        }.getOrNull()
                        if (response == null || !response.optBoolean("ok")) {
                            Toast.makeText(
                                this@MainActivity,
                                response?.optString("error") ?: "Не удалось открыть плейлист.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@launch
                        }
                        val data = response.opt("data")
                        val tracks =
                            if (data is JSONArray) mapSpotifyMediaItems(data) else emptyList()
                        onlineSearchState.value = OnlineSearchState(
                            query = item.title,
                            items = tracks,
                            loading = false,
                            message = if (tracks.isEmpty()) {
                                "Плейлист пуст."
                            } else {
                                "Треки плейлиста: ${tracks.size}. Нажми, чтобы играть."
                            }
                        )
                        Toast.makeText(
                            this@MainActivity,
                            "Открыт плейлист: ${item.title}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return
                }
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
                    // Official 30-second preview through the Rust core — free, no Premium.
                    val controller = controllerState.value
                    if (controller != null) {
                        val command = JSONObject()
                            .put("op", "spotify.resolve")
                            .put("id", "sp:${item.id}")
                            .toString()
                        val response = runCatching {
                            JSONObject(GlitchikRustBridge.coreCommand(command))
                        }.getOrNull()
                        if (response != null && response.optBoolean("ok")) {
                            val data = response.getJSONObject("data")
                            val track = TrackEntry(
                                uri = Uri.parse(data.getString("url")),
                                title = item.title,
                                artist = item.creator,
                                album = item.collection ?: "Spotify",
                                artworkUri = item.artworkUrl?.let(Uri::parse),
                                sourceId = item.id,
                                playbackMimeType = "audio/mpeg"
                            )
                            queueState.value = listOf(track)
                            controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                            controller.prepare()
                            controller.play()
                            Toast.makeText(
                                this,
                                "Играет официальное превью Spotify · 30 сек",
                                Toast.LENGTH_SHORT
                            ).show()
                            return
                        }
                        Toast.makeText(
                            this,
                            response?.optString("error") ?: "Превью недоступно для этого трека.",
                            Toast.LENGTH_LONG
                        ).show()
                        return
                    }
                    Toast.makeText(
                        this,
                        "Spotify API вернул сведения о треке, но не аудиопоток. Локального совпадения не найдено.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            CatalogSource.YOUTUBE -> openProviderLink(item.permalinkUrl)
            CatalogSource.COBALT -> {
                val controller = controllerState.value
                if (controller == null) {
                    Toast.makeText(this, "Дождись подключения плеера.", Toast.LENGTH_LONG).show()
                    return
                }
                onlineScope.launch {
                    val command = JSONObject().put("op", "cobalt.resolve").put("url", item.id).toString()
                    val response = runCatching {
                        JSONObject(GlitchikRustBridge.coreCommand(command))
                    }.getOrNull()
                    if (response == null || !response.optBoolean("ok")) {
                        Toast.makeText(
                            this@MainActivity,
                            response?.optString("error") ?: "Rust core недоступен в этой сборке",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }
                    val data = response.getJSONObject("data")
                    val track = TrackEntry(
                        uri = Uri.parse(data.getString("url")),
                        title = item.title,
                        artist = "${item.creator} · Cobalt",
                        album = item.permalinkUrl,
                        artworkUri = item.artworkUrl?.let(Uri::parse),
                        sourceId = item.id
                    )
                    queueState.value = listOf(track)
                    controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                    controller.prepare()
                    controller.play()
                }
            }
            CatalogSource.TUNEIN -> {
                val controller = controllerState.value
                if (controller == null) {
                    Toast.makeText(this, "Дождись подключения плеера.", Toast.LENGTH_LONG).show()
                    return
                }
                onlineScope.launch {
                    val command = JSONObject().put("op", "tunein.resolve").put("id", item.id).toString()
                    val response = runCatching {
                        JSONObject(GlitchikRustBridge.coreCommand(command))
                    }.getOrNull()
                    if (response == null || !response.optBoolean("ok")) {
                        Toast.makeText(
                            this@MainActivity,
                            response?.optString("error") ?: "Не удалось получить поток TuneIn.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }
                    val data = response.getJSONObject("data")
                    val track = TrackEntry(
                        uri = Uri.parse(data.getString("url")),
                        title = item.title,
                        artist = item.creator,
                        album = "TuneIn · ${item.id}",
                        artworkUri = item.artworkUrl?.let(Uri::parse),
                        sourceId = item.id
                    )
                    queueState.value = listOf(track)
                    controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
                    controller.prepare()
                    controller.play()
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

    private fun openProviderLink(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT).orEmpty()
        val allowedHost = host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtu.be" || host == "soundcloud.com" || host.endsWith(".soundcloud.com") ||
            host == "open.spotify.com"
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
                sourceId = item.mediaId.takeIf { it.startsWith("soundcloud:") },
                playbackMimeType = item.localConfiguration?.mimeType
            )
        }
        queueState.value = restored
        val restoredLocalTracks = restored.filterNot { it.sourceId?.startsWith("soundcloud:") == true }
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
            .filterNot { it.sourceId?.startsWith("soundcloud:") == true }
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
    cobaltBaseUrl: String,
    cobaltApiKey: String,
    equalizerUiState: EqualizerUiState,
    visualPreset: VisualPreset,
    youtubeVisualPreset: VisualPreset,
    accentChoice: AccentChoice,
    surfaceTreatment: SurfaceTreatment,
    miniPlayerPlacement: MiniPlayerPlacement,
    onVisualPresetChange: (VisualPreset) -> Unit,
    onYoutubeVisualPresetChange: (VisualPreset) -> Unit,
    onAccentChoiceChange: (AccentChoice) -> Unit,
    onSurfaceTreatmentChange: (SurfaceTreatment) -> Unit,
    onMiniPlayerPlacementChange: (MiniPlayerPlacement) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    onSaveOnlineSettings: (String, String, String, String) -> Unit,
    onSearchOnline: (String) -> Unit,
    onLoadSpotifyCollection: (String, String) -> Unit,
    spotifyConnected: Boolean?,
    onDisconnectSpotify: () -> Unit,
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
    onMascotSpeak: () -> Unit
) {
    val context = LocalContext.current
    val baseColors = remember(visualPreset, context) {
        val base = paletteFor(visualPreset)
        // Material You pulls the wallpaper palette; other styles stay fixed.
        if (visualPreset == VisualPreset.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
    val colors = remember(baseColors, accentChoice, surfaceTreatment) {
        applyDesignTokens(baseColors, accentChoice, surfaceTreatment)
    }
    // The YouTube client keeps its own independent style tokens.
    val youtubeColors = remember(youtubeVisualPreset, accentChoice, surfaceTreatment) {
        val ytBase = paletteFor(youtubeVisualPreset)
        val withWallpaper = if (
            youtubeVisualPreset == VisualPreset.MATERIAL_YOU &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {
            val wallpaper = dynamicDarkColorScheme(context)
            ytBase.copy(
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
        } else ytBase
        applyDesignTokens(withWallpaper, accentChoice, surfaceTreatment)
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
                    if (activePlayer.isPlaying) onRecordPlayback(activePlayer)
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

    GlitchikTheme(
        colors = colors,
        preset = visualPreset,
        expressive = visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE
    ) {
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
                            artworkUri = artworkUri,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        NavigationBar(
                            containerColor = colors.nav,
                            contentColor = colors.text,
                            tonalElevation = 0.dp
                        ) {
                            listOf(AppTab.HOME, AppTab.YOUTUBE, AppTab.SEARCH, AppTab.LIBRARY).forEach { tab ->
                                NavigationBarItem(
                                    selected = selectedTab == tab ||
                                        (selectedTab == AppTab.NOW_PLAYING && tab == AppTab.HOME) ||
                                        (selectedTab == AppTab.QUEUE && tab == AppTab.LIBRARY) ||
                                        (selectedTab == AppTab.EQUALIZER && tab == AppTab.HOME),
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
                                                AppTab.YOUTUBE -> Icons.Filled.PlayCircle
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
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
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
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    when (selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            modifier = Modifier.weight(1f), colors = colors, preset = visualPreset,
                            onOpenSearch = { selectedTab = AppTab.SEARCH },
                            onOpenLibrary = { selectedTab = AppTab.LIBRARY },
                            onOpenSpotify = launchSpotifyLibrary,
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
                            onTogglePlay = { if (isPlaying) player?.pause() else player?.play() },
                            onPrevious = { player?.seekToPreviousMediaItem() },
                            onNext = { player?.seekToNextMediaItem() },
                            onToggleShuffle = { player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } },
                            onToggleRepeat = { player?.let { p -> p.repeatMode = when (p.repeatMode) {
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
                                else -> Player.REPEAT_MODE_ALL
                            } } },
                            onPickAudio = onPickAudio,
                            onOpenSourceLink = onOpenProviderLink,
                            onMascotSpeak = onMascotSpeak
                        )
                        AppTab.SEARCH -> SearchScreen(
                            modifier = Modifier.weight(1f),
                            query = searchQuery, onQueryChange = { searchQuery = it },
                            colors = colors, preset = visualPreset,
                            state = onlineSearch,
                            onSearch = onSearchOnline,
                            onOpenSpotify = launchSpotifyLibrary,
                            onPlayItem = onPlayCatalogItem,
                            onOpenProviderLink = onOpenProviderLink,
                            onLoadSpotifyCollection = onLoadSpotifyCollection
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            modifier = Modifier.weight(1f), tracks = library,
                            currentUri = player?.currentMediaItem?.localConfiguration?.uri,
                            colors = colors, preset = visualPreset,
                            playlists = playlists, queueCount = queue.size,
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
                            cobaltBaseUrl = cobaltBaseUrl,
                            cobaltApiKey = cobaltApiKey,
                            spotifyConnected = spotifyConnected,
                            onDisconnectSpotify = onDisconnectSpotify,
                            onSaveOnlineSettings = onSaveOnlineSettings,
                            onOpenSpotify = launchSpotifyLibrary,
                            onDownloadUrl = onDownloadUrl,
                            youtubePreset = youtubeVisualPreset,
                            onYoutubePresetSelected = onYoutubeVisualPresetChange
                        )
                        AppTab.YOUTUBE -> YouTubeScreen(
                            modifier = Modifier.weight(1f),
                            colors = youtubeColors,
                            preset = youtubeVisualPreset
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
            }
        }
    }
}

@Composable
private fun GlitchikTheme(
    colors: GlitchPalette,
    preset: VisualPreset,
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
        // Each style has its own shape language (forms differ, not just colors).
        val styleShapes = when (preset) {
            VisualPreset.MATERIAL1 -> Shapes(
                extraSmall = RoundedCornerShape(1.dp),
                small = RoundedCornerShape(3.dp),
                medium = RoundedCornerShape(4.dp),
                large = RoundedCornerShape(6.dp),
                extraLarge = RoundedCornerShape(10.dp)
            )
            VisualPreset.MATERIAL2 -> Shapes(
                extraSmall = RoundedCornerShape(6.dp),
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(14.dp),
                large = RoundedCornerShape(20.dp),
                extraLarge = RoundedCornerShape(28.dp)
            )
            VisualPreset.MATERIAL3 -> Shapes(
                extraSmall = RoundedCornerShape(4.dp),
                small = RoundedCornerShape(8.dp),
                medium = RoundedCornerShape(12.dp),
                large = RoundedCornerShape(16.dp),
                extraLarge = RoundedCornerShape(28.dp)
            )
            VisualPreset.MATERIAL_YOU -> Shapes(
                extraSmall = RoundedCornerShape(10.dp),
                small = RoundedCornerShape(14.dp),
                medium = RoundedCornerShape(18.dp),
                large = RoundedCornerShape(24.dp),
                extraLarge = RoundedCornerShape(30.dp)
            )
            VisualPreset.MATERIAL3_EXPRESSIVE,
            VisualPreset.LIQUID_GLASS -> Shapes()
        }
        MaterialTheme(
            colorScheme = scheme,
            shapes = styleShapes,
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
    onTap: () -> Unit = {}
) {
    val motion = rememberInfiniteTransition(label = "blobby-idle")
    val bob by motion.animateFloat(
        initialValue = -1.5f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(animation = tween(1700), repeatMode = RepeatMode.Reverse),
        label = "blobby-bob"
    )
    val breathe by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(animation = tween(2100), repeatMode = RepeatMode.Reverse),
        label = "blobby-breathe"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { translationY = bob; scaleX = breathe; scaleY = breathe }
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
        Row(            modifier = Modifier.offset(y = size * 0.035f),
            horizontalArrangement = Arrangement.spacedBy(size * 0.18f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
            Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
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

@Composable
private fun HomeScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSpotify: () -> Unit,
    onMascotSpeak: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BlobbyMascot(size = 58.dp, onTap = onMascotSpeak)
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Главная", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Онлайн-музыка и твои источники", color = colors.muted, fontSize = 12.sp)
            }
        }
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(24.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
        ) {
            Text("Найди, что послушать", color = colors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Открывай онлайн-источники через поиск. Локальные файлы, плейлисты и история находятся отдельно в медиатеке.",
                color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(13.dp))
            Button(
                onClick = onOpenSearch,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Перейти к поиску")
            }
        }
        Text("Музыкальные источники", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSearch).padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242424), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color(0xFFFF4545), modifier = Modifier.size(29.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("YouTube", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Поиск видео и музыкальных выступлений", color = colors.muted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.Search, contentDescription = "Искать на YouTube", tint = colors.primary)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSpotify).padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF173B2A), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color(0xFF4DE28B), modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spotify", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Сохранённые треки и управление через Spotify Web Player", color = colors.muted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Открыть Spotify", tint = colors.primary)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surface.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.75f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLibrary).padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Локальная музыка", color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Отдельная библиотека файлов, альбомов и плейлистов", color = colors.muted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Открыть медиатеку", tint = colors.primary)
            }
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
                ) { Text(label, maxLines = 1, fontSize = 12.sp) }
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
    onMascotSpeak: () -> Unit
) {
    val isSoundCloudTrack = player?.currentMediaItem?.mediaId?.startsWith("soundcloud:") == true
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

    Box(modifier = modifier.fillMaxWidth()) {
        // Immersive backdrop: album art (or palette gradient) under a dark
        // scrim — content floats above it, like modern players.
        if (artworkUri != null) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Box(
                modifier = Modifier.matchParentSize().background(
                    Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))
                )
            )
        }
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.55f),
                        Color.Black.copy(alpha = 0.30f),
                        Color.Black.copy(alpha = 0.82f)
                    )
                )
            )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "СЕЙЧАС ИГРАЕТ",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)
            )
                val artworkSize = (LocalConfiguration.current.screenWidthDp.dp - 64.dp)
                    .coerceAtMost(340.dp)
                    .coerceAtLeast(210.dp)
                Box(
                    modifier = Modifier
                        .size(artworkSize)
                        .clip(RoundedCornerShape(28.dp))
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
                        BlobbyMascot(size = if (isExpressive) 84.dp else 74.dp, onTap = onMascotSpeak)
                    }
                    if (isPlaying && hasTrack) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Icon(
                                Icons.Filled.GraphicEq,
                                contentDescription = "Играет",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp).padding(4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    title,
                    color = Color.White,
                    fontSize = if (isExpressive) 25.sp else 23.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))

                Slider(
                    value = (if (isScrubbing) scrubPosition else positionMs).coerceIn(0f, durationMs.coerceAtLeast(1f)),
                    onValueChange = {
                        if (!isScrubbing) onScrubStart()
                        onScrub(it)
                    },
                    onValueChangeFinished = onScrubEnd,
                    valueRange = 0f..durationMs.coerceAtLeast(1f),
                    enabled = hasTrack && player != null && durationMs > 0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                        disabledThumbColor = Color.White.copy(alpha = 0.55f),
                        disabledActiveTrackColor = Color.White.copy(alpha = 0.55f),
                        disabledInactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        formatTime(if (isScrubbing) scrubPosition else positionMs),
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp
                    )
                    Text(
                        "-" + formatTime((durationMs - (if (isScrubbing) scrubPosition else positionMs)).coerceAtLeast(0f)),
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, enabled = hasTrack) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = "Перемешать",
                            tint = if (isShuffle) colors.primary else Color.White.copy(alpha = 0.68f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onPrevious, enabled = hasTrack) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Предыдущий трек",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Surface(
                        shape = if (isExpressive) RoundedCornerShape(24.dp, 35.dp, 24.dp, 35.dp) else CircleShape,
                        color = colors.primary,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(if (isExpressive) 80.dp else 74.dp)
                            .graphicsLayer { scaleX = playScale; scaleY = playScale }
                            .clickable(enabled = hasTrack, onClick = onTogglePlay)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, enabled = hasTrack) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Следующий трек",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(onClick = onToggleRepeat, enabled = hasTrack) {
                        when (repeatMode) {
                            Player.REPEAT_MODE_ONE -> Icon(
                                Icons.Filled.RepeatOne,
                                contentDescription = "Повторять один трек",
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Player.REPEAT_MODE_ALL -> Icon(
                                Icons.Filled.Repeat,
                                contentDescription = "Повторять очередь",
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            else -> Icon(
                                Icons.Filled.Repeat,
                                contentDescription = "Повтор выключен",
                                tint = Color.White.copy(alpha = 0.68f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        !hasTrack -> "Выбери трек в медиатеке или поиске"
                        isSoundCloudTrack -> "SoundCloud · поток через Media3"
                        else -> "Media3 · локальная очередь"
                    },
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onPickAudio,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    shape = if (isExpressive) RoundedCornerShape(18.dp, 26.dp, 18.dp, 26.dp) else RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Добавить аудиофайлы", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                soundCloudPermalink?.let { permalink ->
                    Spacer(Modifier.height(9.dp))
                    OutlinedButton(
                        onClick = { onOpenSourceLink(permalink) },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "SoundCloud", tint = Color(0xFFFF6A22), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("SoundCloud · открыть оригинал трека", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = if (isExpressive) RoundedCornerShape(26.dp, 34.dp, 26.dp, 34.dp) else RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(if (isExpressive) 14.dp else 16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Далее в очереди", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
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
                }
                Spacer(Modifier.height(20.dp))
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
    onSearch: (String) -> Unit,
    onOpenSpotify: () -> Unit,
    onPlayItem: (OnlineCatalogItem) -> Unit,
    onOpenProviderLink: (String) -> Unit,
    onLoadSpotifyCollection: (String, String) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Поиск", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Один запрос · все каталоги · результаты внутри Глитчика", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Название трека, исполнителя или видео") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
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
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenSpotify,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp)
        ) { Text("Подключить или проверить Spotify") }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { onLoadSpotifyCollection("spotify.saved_tracks", "Spotify · Моя медиатека") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Медиатека", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { onLoadSpotifyCollection("spotify.playlists", "Spotify · Плейлисты") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Плейлисты", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { onLoadSpotifyCollection("spotify.top_tracks", "Spotify · Мой топ") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Топ", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { onLoadSpotifyCollection("spotify.recently_played", "Spotify · Недавние") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Недавние", fontSize = 11.sp) }
        }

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
        state.cobaltMessage?.let {
            ProviderStatusLine("Cobalt", it, colors)
        }
        state.tuneinMessage?.let {
            ProviderStatusLine("TuneIn", it, colors)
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
                    onOpenOriginal = { onOpenProviderLink(item.permalinkUrl) }
                )
            }
        } else if (state.query.isNotBlank() && !state.loading && state.spotifyMessage == null &&
            state.youtubeMessage == null && state.soundCloudMessage == null &&
            state.cobaltMessage == null && state.tuneinMessage == null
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
    onOpenOriginal: () -> Unit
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
                Button(
                    onClick = onPlay,
                    enabled = item.source != CatalogSource.SOUNDCLOUD || item.playable,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        when (item.source) {
                            CatalogSource.SPOTIFY -> "Локальный файл"
                            CatalogSource.YOUTUBE -> "Смотреть"
                            CatalogSource.COBALT -> "Играть"
                            CatalogSource.TUNEIN -> "Слушать"
                            CatalogSource.SOUNDCLOUD -> if (item.playable) "Играть" else "Недоступно"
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
private fun SourceStatusRow(label: String, configured: Boolean, colors: GlitchPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(if (configured) colors.primary else colors.muted, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = colors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (configured) "подключено" else "не настроено",
            color = if (configured) colors.primary else colors.muted,
            fontSize = 11.sp
        )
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
    cobaltBaseUrl: String,
    cobaltApiKey: String,
    spotifyConnected: Boolean?,
    onDisconnectSpotify: () -> Unit,
    onSaveOnlineSettings: (String, String, String, String) -> Unit,
    onOpenSpotify: () -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    youtubePreset: VisualPreset,
    onYoutubePresetSelected: (VisualPreset) -> Unit
) {
    var youtubeKeyInput by remember(youtubeApiKey) { mutableStateOf(youtubeApiKey) }
    var soundCloudGatewayInput by remember(soundCloudGatewayUrl) { mutableStateOf(soundCloudGatewayUrl) }
    var cobaltBaseUrlInput by remember(cobaltBaseUrl) { mutableStateOf(cobaltBaseUrl) }
    var cobaltApiKeyInput by remember(cobaltApiKey) { mutableStateOf(cobaltApiKey) }
    var directMediaUrl by remember { mutableStateOf("") }
    var confirmsRights by remember { mutableStateOf(false) }
    var wifiOnly by remember { mutableStateOf(true) }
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
            Text("Аккаунт Spotify", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(
                            when (spotifyConnected) {
                                true -> colors.primary
                                false -> colors.muted
                                null -> colors.border
                            },
                            CircleShape
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when (spotifyConnected) {
                        true -> "Подключён — поиск, медиатека, плейлисты и превью"
                        false -> "Не подключён"
                        null -> "Проверяю статус…"
                    },
                    color = if (spotifyConnected == true) colors.text else colors.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onOpenSpotify,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    Text(if (spotifyConnected == true) "Открыть" else "Подключить", fontSize = 13.sp)
                }
                if (spotifyConnected == true) {
                    OutlinedButton(
                        onClick = onDisconnectSpotify,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, colors.border),
                        shape = RoundedCornerShape(if (selectedPreset == VisualPreset.MATERIAL3_EXPRESSIVE) 18.dp else 14.dp)
                    ) {
                        Text("Отключить", fontSize = 13.sp, color = colors.text)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Вход через официальный экран Spotify (PKCE, без секрета в APK). Доступно без Premium: поиск, медиатека, плейлисты, топ и официальные 30-секундные превью. Полные потоки API не предоставляет — их играет локальный файл или официальное приложение.",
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
            Spacer(Modifier.height(8.dp))
            SourceStatusRow(label = "YouTube Data API", configured = youtubeApiKey.isNotBlank(), colors = colors)
            SourceStatusRow(label = "SoundCloud gateway", configured = soundCloudGatewayUrl.isNotBlank(), colors = colors)
            SourceStatusRow(label = "Cobalt instance", configured = cobaltBaseUrl.isNotBlank(), colors = colors)
            Spacer(Modifier.height(6.dp))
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
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = cobaltBaseUrlInput,
                onValueChange = { cobaltBaseUrlInput = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Cobalt instance URL") },
                placeholder = { Text("https://cobalt.example.com") },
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
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = cobaltApiKeyInput,
                onValueChange = { cobaltApiKeyInput = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Cobalt API key (опционально)") },
                placeholder = { Text("только для HTTPS-инстанса") },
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
                onClick = { onSaveOnlineSettings(youtubeKeyInput, soundCloudGatewayInput, cobaltBaseUrlInput, cobaltApiKeyInput) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить источники") }
            Spacer(Modifier.height(4.dp))
            Text(
                "Cobalt — пользовательская инстанция cobalt.tools: Глитчик ничего не извлекает сам — ссылка уходит твоей инстанции, и играется выданый ею поток. Без инстанции cobalt в поиске отключён.",
                color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
            )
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

        Spacer(Modifier.height(6.dp))
        Text("Стиль YouTube-клиента", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Оформление видео-раздела выбирается отдельно от музыкального плеера.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp
        )
        Spacer(Modifier.height(9.dp))
        VisualPreset.entries.forEach { preset ->
            PresetCard(
                preset = preset,
                selected = youtubePreset == preset,
                onClick = { onYoutubePresetSelected(preset) }
            )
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
        InfoTile(
            "YouTube",
            "Встроенный клиент: поиск, Shorts, подписки, комментарии и официальный embed-плеер с PiP; " +
                "SponsorBlock пропускает сегменты сообщества, ничего не скачивая",
            Icons.Filled.PlayCircle,
            colors
        )
        InfoTile(
            "Rust-ядро",
            if (GlitchikRustBridge.isAvailable) "Версия нативного ядра: ${GlitchikRustBridge.version()}"
            else "Ядро не загружено в этой сборке — функции хранения и синхронизации вернутся с нативным ядром",
            Icons.Filled.Code,
            colors
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Оформление сохраняется на устройстве. Названия и логотипы сторонних сервисов не копируются; будущие подключения будут обозначаться как независимые интеграции. Скачивание сервисных потоков и обход ограничений не выполняются.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(22.dp))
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
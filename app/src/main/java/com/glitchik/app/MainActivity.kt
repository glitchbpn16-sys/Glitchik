package com.glitchik.app

import androidx.compose.ui.draw.drawBehind
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.NavigationBarDefaults
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Psychology
import com.glitchik.app.assistant.AssistantAction
import com.glitchik.app.assistant.AssistantKeyStore
import com.glitchik.app.assistant.GlitchikAiScreen
import com.glitchik.app.assistant.RepeatMode as AssistantRepeatMode
import com.glitchik.app.core.equalizer.EqualizerBandMode
import com.glitchik.app.core.equalizer.EqualizerPreset
import com.glitchik.app.core.equalizer.EqualizerPresetEngine
import com.glitchik.app.core.search.SearchHit
import com.glitchik.app.core.search.TrackSearchEngine
import com.glitchik.app.rust.GlitchikRustBridge
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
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
import android.os.Handler
import android.os.Looper
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.provider.OpenableColumns
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.playlists.LocalPlaylistStore
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.playlists.StoredPlaylistTrack
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.model.TrackEntry
import com.glitchik.app.ui.theme.AccentChoice
import com.glitchik.app.ui.theme.GlitchPalette
import com.glitchik.app.ui.theme.MiniPlayerPlacement
import com.glitchik.app.ui.theme.SurfaceTreatment
import com.glitchik.app.ui.theme.VisualPreset
import com.glitchik.app.ui.theme.applyDesignTokens
import com.glitchik.app.ui.theme.paletteFor
import com.glitchik.app.ui.theme.materialYouPalette
import com.glitchik.app.mascot.AudioFeatures
import com.glitchik.app.mascot.GlitchikMascotHost
import com.glitchik.app.mascot.GlitchikVoiceEngine
import com.glitchik.app.mascot.MascotHabitat
import com.glitchik.app.mascot.MascotVoiceSettings
import com.glitchik.app.mascot.VoicePreset
import androidx.compose.ui.graphics.luminance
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

private enum class AppTab(val title: String) {
    HOME("Главная"),
    NOW_PLAYING("Сейчас играет"),
    SEARCH("Поиск"),
    LIBRARY("Медиатека"),
    QUEUE("Очередь"),
    SETTINGS("Настройки"),
    EQUALIZER("Эквалайзер"),
    ASSISTANT("Глитчик AI")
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
    private var searchJob: Job? = null
    private var playJob: Job? = null
    private val onlineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var spotifyOAuthClient: com.glitchik.app.integration.SpotifyOAuthClient
    private lateinit var playlistStore: LocalPlaylistStore
    private lateinit var historyStore: ListeningHistoryStore
    private lateinit var equalizerSettingsStore: EqualizerSettingsStore
    private val equalizerUiState = mutableStateOf(EqualizerUiState())
    private val equalizerPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runOnUiThread { refreshEqualizerUiState() }
    }
    private val visualPresetState = mutableStateOf(VisualPreset.LIQUID_GLASS)
    private val accentChoiceState = mutableStateOf(AccentChoice.ROSE)
    private val surfaceTreatmentState = mutableStateOf(SurfaceTreatment.SOFT)
    private val miniPlayerPlacementState = mutableStateOf(MiniPlayerPlacement.BOTTOM)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingTracks: List<TrackEntry> = emptyList()
    private var mascotTts: TextToSpeech? = null
    private var mascotTtsReady = false
    private val assistantApiKeyState = mutableStateOf("")
    private lateinit var assistantKeyStore: AssistantKeyStore
    private val pendingSearchQueryState = mutableStateOf<String?>(null)
    private val sleepHandler = Handler(Looper.getMainLooper())
    private var sleepRunnable: Runnable? = null
    private val sleepTimerMinutesState = mutableStateOf<Int?>(null)
    private var libraryScanThread: Thread? = null

    // Пусть UI-список очереди всегда повторяет реальную очередь контроллера:
    // работает для добавления треков, автоматических пропусков и внешних изменений.
    private val controllerQueueListener = object : Player.Listener {
        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            val controller = controllerState.value ?: return
            val uris = (0 until controller.mediaItemCount).mapNotNull { index ->
                controller.getMediaItemAt(index).localConfiguration?.uri?.toString()
            }
            if (uris != queueState.value.map(TrackEntry::uri).map(Uri::toString)) {
                syncQueueFromController(controller)
            }
        }
    }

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
        equalizerSettingsStore.preferences.registerOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        assistantKeyStore = AssistantKeyStore(applicationContext)
        assistantApiKeyState.value = assistantKeyStore.read()
        mascotTts = TextToSpeech(this) { status ->
            val tts = mascotTts
            mascotTtsReady = status == TextToSpeech.SUCCESS && tts != null
            if (mascotTtsReady && tts != null) {
                // Голос-подсказка: звучит поверх музыки и не забирает у плеера аудиофокус.
                tts.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                tts.setPitch(1.28f)
                tts.setSpeechRate(0.95f)
            }
        }
        val savedPreset = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .getString("visual_preset", VisualPreset.LIQUID_GLASS.name)
        visualPresetState.value = VisualPreset.entries.firstOrNull { it.name == savedPreset }
            ?: VisualPreset.LIQUID_GLASS
        val prefs = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
        MascotVoiceSettings.load(
            prefs.getString("mascot_voice_preset", null),
            prefs.getFloat("mascot_voice_volume", GlitchikVoiceEngine.DEFAULT_VOLUME)
        )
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
                onVisualPresetChange = ::saveVisualPreset,
                onAccentChoiceChange = ::saveAccentChoice,
                onSurfaceTreatmentChange = ::saveSurfaceTreatment,
                onMiniPlayerPlacementChange = ::saveMiniPlayerPlacement,
                onDownloadUrl = ::downloadAuthorizedMedia,
                onSaveOnlineSettings = ::saveOnlineSettings,
                onSearchOnline = ::searchOnline,
                onPlayCatalogItem = ::playCatalogItem,
                onAddCatalogToQueue = ::addCatalogToQueue,
                onPlayLink = ::playFromLink,
                onOpenProviderLink = ::openProviderLink,
                onPickAudio = { openAudio.launch(arrayOf("audio/*")) },
                onPlayQueueItem = ::playQueueItem,
                onRemoveQueueItem = ::removeQueueItem,
                onMoveQueueItem = ::moveQueueItem,
                onPlayLibraryItem = ::playLibraryItem,
                onCreatePlaylist = ::createPlaylistFromQueue,
                onPlayPlaylist = ::playSavedPlaylist,
                onAddQueueToPlaylist = ::addQueueToPlaylist,
                onDeletePlaylist = ::deletePlaylist,
                onRenamePlaylist = ::renamePlaylist,
                onRemovePlaylistTrack = ::removePlaylistTrack,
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
                onMascotSpeak = ::speakMascot,
                assistantApiKey = assistantApiKeyState.value,
                onSaveAssistantApiKey = ::saveAssistantApiKey,
                onAssistantAction = ::executeAssistantAction,
                onApplyEqualizerPreset = ::applyEqualizerPreset,
                pendingSearchQuery = pendingSearchQueryState.value,
                onConsumePendingSearch = { pendingSearchQueryState.value = null },
                onSleepTimer = ::setSleepTimer,
                sleepTimerMinutes = sleepTimerMinutesState.value
            )
        }
    }

    override fun onStart() {
        super.onStart()
        refreshListeningHistory()
        connectController()
        if (hasAudioPermission()) scanLocalAudio(silent = true)
    }

    override fun onDestroy() {
        libraryScanThread?.interrupt()
        libraryScanThread = null
        onlineScope.cancel()
        sleepRunnable?.let(sleepHandler::removeCallbacks)
        sleepRunnable = null
        mascotTts?.stop()
        mascotTts?.shutdown()
        mascotTts = null
        mascotTtsReady = false
        equalizerSettingsStore.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        super.onDestroy()
    }

    // Возвращает true, только если TTS реально начал фразу; иначе маскот говорит процедурным голосом.
    private fun speakMascot(phrase: String): Boolean {
        val tts = mascotTts ?: return false
        if (!mascotTtsReady) return false
        val language = tts.setLanguage(Locale("ru", "RU"))
        if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED) return false
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.85f) }
        return tts.speak(phrase.ifBlank { "Привет! Я Блобби!" }, TextToSpeech.QUEUE_FLUSH, params, "blobby-greeting") == TextToSpeech.SUCCESS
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

    /** Применяет пресет эквалайзера к реальным полосам устройства. */
    private fun applyEqualizerPreset(preset: EqualizerPreset) {
        val current = equalizerUiState.value
        if (!current.available || current.bands.isEmpty()) {
            Toast.makeText(
                this,
                "Сначала запусти музыку, чтобы подключить системный эквалайзер",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val levels = EqualizerPresetEngine.applyTo(
            centerFrequenciesHz = current.bands.map { it.centerFrequencyHz },
            preset = preset,
            mode = EqualizerBandMode.TEN,
            minMb = current.minLevelMb,
            maxMb = current.maxLevelMb
        )
        levels.forEachIndexed { index, levelMb ->
            if (index in current.bands.indices) {
                equalizerSettingsStore.setBandLevel(index, levelMb)
            }
        }
        refreshEqualizerUiState()
        Toast.makeText(this, "Пресет «${preset.title}» применён", Toast.LENGTH_SHORT).show()
    }

    private fun saveAssistantApiKey(key: String) {
        assistantKeyStore.write(key)
        assistantApiKeyState.value = assistantKeyStore.read()
    }

    private fun setSleepTimer(minutes: Int?) {
        sleepRunnable?.let(sleepHandler::removeCallbacks)
        sleepRunnable = null
        sleepTimerMinutesState.value = minutes
        if (minutes == null) {
            Toast.makeText(this, "Таймер сна выключен", Toast.LENGTH_SHORT).show()
            return
        }
        val runnable = Runnable {
            controllerState.value?.pause()
            sleepRunnable = null
            sleepTimerMinutesState.value = null
            Toast.makeText(this, "Таймер сна: воспроизведение остановлено", Toast.LENGTH_LONG).show()
        }
        sleepRunnable = runnable
        sleepHandler.postDelayed(runnable, minutes * 60_000L)
        Toast.makeText(this, "Таймер сна установлен на $minutes мин", Toast.LENGTH_SHORT).show()
    }

    private fun saveMascotVoice(presetId: String, volume: Float?) {
        val preset = VoicePreset.byId(presetId)
        MascotVoiceSettings.preset = preset
        if (volume != null) {
            MascotVoiceSettings.volume = volume.coerceIn(
                MascotVoiceSettings.MIN_VOLUME,
                MascotVoiceSettings.MAX_VOLUME
            )
        }
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE).edit()
            .putString("mascot_voice_preset", preset.id)
            .putFloat("mascot_voice_volume", MascotVoiceSettings.volume)
            .apply()
    }

    private fun applyAssistantTheme(presetId: String) {
        val normalized = presetId.replace('.', '_').uppercase(Locale.ROOT)
        val preset = VisualPreset.entries.firstOrNull { it.name == normalized }
        if (preset != null) saveVisualPreset(preset)
    }

    /**
     * Выполняет типизированную команду Glitchik AI. Только реальные действия
     * приложения; неподдерживаемые команды честно сообщают об этом.
     */
    private fun executeAssistantAction(action: AssistantAction) {
        val controller = controllerState.value
        when (action) {
            is AssistantAction.Play -> controller?.play()
            is AssistantAction.Pause -> controller?.pause()
            is AssistantAction.TogglePlay -> controller?.let { if (it.isPlaying) it.pause() else it.play() }
            is AssistantAction.NextTrack -> controller?.seekToNextMediaItem()
            is AssistantAction.PreviousTrack -> controller?.seekToPreviousMediaItem()
            is AssistantAction.Stop -> {
                controller?.pause()
                controller?.seekTo(0L)
            }
            is AssistantAction.Seek -> controller?.seekTo(action.positionMs)
            is AssistantAction.SetVolume -> controller?.setVolume(action.volume.coerceIn(0f, 1f))
            is AssistantAction.SetShuffle -> controller?.shuffleModeEnabled = action.enabled
            is AssistantAction.SetRepeat -> controller?.repeatMode = when (action.mode) {
                AssistantRepeatMode.OFF -> Player.REPEAT_MODE_OFF
                AssistantRepeatMode.ONE -> Player.REPEAT_MODE_ONE
                AssistantRepeatMode.ALL -> Player.REPEAT_MODE_ALL
            }
            is AssistantAction.SetTheme -> applyAssistantTheme(action.presetId)
            is AssistantAction.RestoreTheme -> applyAssistantTheme(action.presetId)
            is AssistantAction.SetAccent -> AccentChoice.entries.firstOrNull {
                it.name.equals(action.accentId, ignoreCase = true)
            }?.let(::saveAccentChoice)
            is AssistantAction.SetMascotVoice -> saveMascotVoice(action.presetId, action.volume)
            is AssistantAction.SetSleepTimer -> setSleepTimer(action.minutes)
            is AssistantAction.CreatePlaylist -> createPlaylistFromQueue(action.name)
            is AssistantAction.SearchLibrary -> pendingSearchQueryState.value = action.query
            is AssistantAction.SetMascotStyle,
            is AssistantAction.SetMascotMood,
            is AssistantAction.SetMascotHabitat,
            is AssistantAction.UpdateComponent,
            is AssistantAction.SetGlassParameters -> Toast.makeText(
                this,
                "Эта команда для текущего маскота и оформления пока не поддерживается",
                Toast.LENGTH_SHORT
            ).show()
            is AssistantAction.Unknown -> Unit
        }
    }

    private fun saveVisualPreset(preset: VisualPreset) {
        visualPresetState.value = preset
        getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
            .edit()
            .putString("visual_preset", preset.name)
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

        searchJob?.cancel()
        val youtubeKey = youtubeApiKeyState.value
        val gatewayUrl = soundCloudGatewayUrlState.value
        searchJob = onlineScope.launch {
            val spotify = async { attempt { spotifyOAuthClient.searchCatalogTracks(normalizedQuery) } }
            val youtube = async {
                // сначала официальный API, если есть ключ, иначе NewPipe
                val official = if (youtubeKey.isBlank()) null
                else attempt { YouTubeDataApi().searchVideos(normalizedQuery, youtubeKey) }.getOrNull()
                if (official != null) Result.success(official.map { it.copy(playable = true) })
                else attempt { YouTubeExtractorApi().searchVideos(normalizedQuery) }
            }
            val soundCloud = async {
                val official = if (gatewayUrl.isBlank()) null
                else attempt { SoundCloudGatewayApi(gatewayUrl).searchTracks(normalizedQuery) }.getOrNull()
                if (official != null) Result.success(official)
                else attempt { YouTubeExtractorApi().searchSoundCloud(normalizedQuery) }
            }
            val tuneIn = async { attempt { TuneInRadioApi().searchStations(normalizedQuery) } }
            val somaFm = async { attempt { SomaFmApi().searchChannels(normalizedQuery) } }
            val answers = listOf(
                spotify.await(), youtube.await(), soundCloud.await(), tuneIn.await(), somaFm.await()
            )
            val results = answers.flatMap { it.getOrDefault(emptyList()) }
            onlineSearchState.value = OnlineSearchState(
                query = normalizedQuery,
                items = results,
                loading = false,
                message = if (results.isEmpty()) "По этому запросу пока нет результатов." else "Получено результатов: ${results.size}",
                spotifyMessage = answers[0].exceptionOrNull()?.message,
                youtubeMessage = answers[1].exceptionOrNull()?.message,
                soundCloudMessage = answers[2].exceptionOrNull()?.message,
                tuneInMessage = answers[3].exceptionOrNull()?.message,
                somaFmMessage = answers[4].exceptionOrNull()?.message
            )
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun resolveTrack(item: OnlineCatalogItem): TrackEntry {
        val api = YouTubeExtractorApi()
        val (url, mime) = when (item.source) {
            CatalogSource.YOUTUBE -> attempt { api.resolveAudio(item.permalinkUrl) }.getOrElse { error ->
                val cobalt = getSharedPreferences("glitchik_preferences", MODE_PRIVATE)
                    .getString("cobalt_url", "").orEmpty()
                if (cobalt.startsWith("https://")) api.resolveWithCobalt(cobalt, item.permalinkUrl) else throw error
            }
            CatalogSource.SOUNDCLOUD -> if (item.id.startsWith("http")) {
                api.resolveSoundCloud(item.permalinkUrl)
            } else {
                SoundCloudGatewayApi(soundCloudGatewayUrlState.value).resolveStream(item.id)
                    .let { it.url to it.mimeType }
            }
            CatalogSource.TUNEIN -> TuneInRadioApi().resolveStream(item.id)
            CatalogSource.SOMAFM -> SomaFmApi().resolveStream(item.id)
            CatalogSource.SPOTIFY -> error("Spotify не выдаёт аудиопоток для встроенного плеера.")
        }
        val sourceLabel = when (item.source) {
            CatalogSource.YOUTUBE -> "YouTube"
            CatalogSource.SOUNDCLOUD -> "SoundCloud"
            CatalogSource.TUNEIN -> "TuneIn"
            CatalogSource.SOMAFM -> "SomaFM"
            CatalogSource.SPOTIFY -> "Spotify"
        }
        val sourceId = when (item.source) {
            CatalogSource.YOUTUBE -> "youtube:${item.permalinkUrl}"
            CatalogSource.SOUNDCLOUD -> "soundcloud:${item.id}"
            CatalogSource.TUNEIN -> "tunein:${item.id}"
            CatalogSource.SOMAFM -> "somafm:${item.id}"
            CatalogSource.SPOTIFY -> "spotify:${item.id}"
        }
        return TrackEntry(
            uri = Uri.parse(url),
            title = item.title,
            artist = "${item.creator} · $sourceLabel",
            album = item.permalinkUrl,
            artworkUri = item.artworkUrl?.let(Uri::parse),
            sourceId = sourceId,
            playbackMimeType = mime
        )
    }

    /**
     * Добавляет трек из онлайн-каталога в конец очереди, не прерывая текущее
     * воспроизведение. Если очередь пуста, трек сразу начинает играть.
     */
    private fun addCatalogToQueue(item: OnlineCatalogItem) {
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Дождись подключения плеера.", Toast.LENGTH_SHORT).show()
            return
        }
        onlineScope.launch {
            val track = attempt { resolveTrack(item) }.getOrElse {
                Toast.makeText(
                    this@MainActivity,
                    "Не удалось получить поток: ${it.message ?: "источник недоступен"}",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val mediaItem = track.toMediaItem()
            val queued = runCatching {
                if (controller.mediaItemCount == 0) {
                    controller.setMediaItems(listOf(mediaItem), 0, 0L)
                    controller.prepare()
                    controller.play()
                    listOf(track)
                } else {
                    controller.addMediaItem(mediaItem)
                    null // список очереди обновит controllerQueueListener
                }
            }.getOrElse {
                Toast.makeText(
                    this@MainActivity,
                    "Плеер переподключается — попробуй добавить трек ещё раз",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            if (queued != null) queueState.value = queued
            Toast.makeText(this@MainActivity, "В очереди: ${track.title}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playOnline(item: OnlineCatalogItem) {
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Дождись подключения плеера.", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "Загружаю «${item.title}»…", Toast.LENGTH_SHORT).show()
        playJob?.cancel()
        val following = onlineSearchState.value.items
            .filter { it.source == item.source }
            .dropWhile { it.id != item.id }.drop(1).take(5)
        playJob = onlineScope.launch {
            val first = attempt { resolveTrack(item) }.getOrElse {
                Toast.makeText(this@MainActivity, it.message ?: "Не удалось получить поток.", Toast.LENGTH_LONG).show()
                return@launch
            }
            queueState.value = listOf(first)
            controller.setMediaItems(listOf(first.toMediaItem()), 0, 0L)
            controller.prepare()
            controller.play()
            // догружаем следующие результаты, чтобы работала кнопка «вперёд»
            for (next in following) {
                val track = attempt { resolveTrack(next) }.getOrNull() ?: continue
                queueState.value = queueState.value + track
                controller.addMediaItem(track.toMediaItem())
            }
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
            CatalogSource.YOUTUBE, CatalogSource.SOUNDCLOUD,
            CatalogSource.TUNEIN, CatalogSource.SOMAFM -> playOnline(item)
        }
    }

    private fun openProviderLink(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT).orEmpty()
        val allowedHost = host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtu.be" || host == "soundcloud.com" || host.endsWith(".soundcloud.com") ||
            host == "open.spotify.com" || host == "tunein.com" || host.endsWith(".tunein.com") ||
            host == "somafm.com" || host.endsWith(".somafm.com")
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
                // На Android 9 и ниже системная папка недоступна: файл попадает
                // в приватную папку приложения, и сообщение не должно обманывать.
                val location = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    if (isVideo) "Movies/Glitchik" else "Music/Glitchik"
                } else {
                    "папка приложения (Android/" + packageName + "/files)"
                }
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
                    controller.addListener(controllerQueueListener)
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
                sourceId = item.mediaId.takeIf { it.startsWith("soundcloud:") || it.startsWith("youtube:") },
                playbackMimeType = item.localConfiguration?.mimeType
            )
        }
        queueState.value = restored
        val restoredLocalTracks = restored.filterNot { it.sourceId?.startsWith("soundcloud:") == true || it.sourceId?.startsWith("youtube:") == true }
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
     *
     * Автоматический скан (при возврате в приложение) проходит тихо: тост
     * появляется только если состав треков изменился, а записи MediaStore
     * заменяются свежими — удалённые файлы исчезают из списка сразу.
     */
    private fun scanLocalAudio(silent: Boolean = false) {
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
                    val mediaStorePrefix = "content://media/external/audio/media/"
                    val previousLibrary = libraryState.value
                    val previousMediaStoreCount = previousLibrary.count { it.uri.toString().startsWith(mediaStorePrefix) }
                    // Свежий скан заменяет записи MediaStore (удалённые файлы исчезают),
                    // но сохраняет треки, добавленные вручную через SAF.
                    libraryState.value = (scanned + previousLibrary.filterNot {
                        it.uri.toString().startsWith(mediaStorePrefix)
                    }).distinctBy { it.uri.toString() }
                    if (!silent || scanned.size != previousMediaStoreCount) {
                        Toast.makeText(
                            this,
                            if (scanned.isEmpty()) "Музыка на устройстве не найдена" else "Найдено композиций: ${scanned.size}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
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
            .filterNot { it.sourceId?.startsWith("soundcloud:") == true || it.sourceId?.startsWith("youtube:") == true }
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
        val additions = queue.filterNot {
            it.sourceId?.startsWith("soundcloud:") == true || it.sourceId?.startsWith("youtube:") == true
        }.map { track ->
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
        if (item.mediaId.startsWith("soundcloud:") || item.mediaId.startsWith("youtube:")) return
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

    private fun removeQueueItem(index: Int) {
        val controller = controllerState.value ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(index)
        }
    }

    private fun moveQueueItem(from: Int, to: Int) {
        val controller = controllerState.value ?: return
        if (from in 0 until controller.mediaItemCount) {
            controller.moveMediaItem(from, to)
        }
    }

    private fun renamePlaylist(id: String, rawName: String) {
        val name = rawName.trim().take(60)
        if (name.isBlank()) return
        savePlaylists(playlistsState.value.map { if (it.id == id) it.copy(name = name) else it })
        Toast.makeText(this, "Плейлист переименован", Toast.LENGTH_SHORT).show()
    }

    private fun removePlaylistTrack(id: String, index: Int) {
        val playlist = playlistsState.value.firstOrNull { it.id == id } ?: return
        if (index !in playlist.tracks.indices) return
        val updated = playlist.tracks.toMutableList().apply { removeAt(index) }
        savePlaylists(playlistsState.value.map { if (it.id == id) it.copy(tracks = updated) else it })
        Toast.makeText(this, "Трек удалён из плейлиста", Toast.LENGTH_SHORT).show()
    }

    /**
     * Проигрывает публичную ссылку YouTube/SoundCloud тем же разрешённым
     * потоком, что и поиск: общедоступный аудиострим без обхода ограничений.
     */
    private fun playFromLink(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT).orEmpty()
        val isYouTube = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
        val isSoundCloud = host == "soundcloud.com" || host.endsWith(".soundcloud.com")
        if (uri?.scheme != "https" || (!isYouTube && !isSoundCloud)) {
            Toast.makeText(this, "Поддерживаются публичные ссылки YouTube и SoundCloud", Toast.LENGTH_LONG).show()
            return
        }
        playCatalogItem(
            OnlineCatalogItem(
                source = if (isYouTube) CatalogSource.YOUTUBE else CatalogSource.SOUNDCLOUD,
                kind = CatalogItemKind.VIDEO,
                id = uri.toString(),
                title = "Ссылка",
                creator = if (isYouTube) "YouTube" else "SoundCloud",
                permalinkUrl = uri.toString(),
                playable = true
            )
        )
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
    onVisualPresetChange: (VisualPreset) -> Unit,
    onAccentChoiceChange: (AccentChoice) -> Unit,
    onSurfaceTreatmentChange: (SurfaceTreatment) -> Unit,
    onMiniPlayerPlacementChange: (MiniPlayerPlacement) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    onSaveOnlineSettings: (String, String) -> Unit,
    onSearchOnline: (String) -> Unit,
    onPlayCatalogItem: (OnlineCatalogItem) -> Unit,
    onAddCatalogToQueue: (OnlineCatalogItem) -> Unit,
    onPlayLink: (String) -> Unit,
    onOpenProviderLink: (String) -> Unit,
    onPickAudio: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onPlayLibraryItem: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onRemovePlaylistTrack: (String, Int) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit,
    onRecordPlayback: (Player) -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onEqualizerBandLevelChange: (Int, Int) -> Unit,
    onScanLibrary: () -> Unit,
    onAddAudio: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenYoutubeSearch: (String) -> Unit,
    onMascotSpeak: (String) -> Boolean,
    assistantApiKey: String,
    onSaveAssistantApiKey: (String) -> Unit,
    onAssistantAction: (AssistantAction) -> Unit,
    onApplyEqualizerPreset: (EqualizerPreset) -> Unit,
    pendingSearchQuery: String?,
    onConsumePendingSearch: () -> Unit,
    onSleepTimer: (Int?) -> Unit,
    sleepTimerMinutes: Int?
) {
    val context = LocalContext.current
    val baseColors = remember(visualPreset, context) {
        val base = paletteFor(visualPreset)
        if (visualPreset == VisualPreset.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wallpaper = dynamicDarkColorScheme(context)
            materialYouPalette(
                primary = wallpaper.primary,
                onPrimary = wallpaper.onPrimary,
                secondary = wallpaper.secondary,
                onSecondary = wallpaper.onSecondary,
                background = wallpaper.background,
                surface = wallpaper.surface,
                surfaceVariant = wallpaper.surfaceVariant,
                onSurface = wallpaper.onSurface,
                onSurfaceVariant = wallpaper.onSurfaceVariant,
                outlineVariant = wallpaper.outlineVariant,
                tertiaryContainer = wallpaper.tertiaryContainer
            )
        } else base
    }
    val colors = remember(visualPreset, baseColors, accentChoice, surfaceTreatment) {
        if (visualPreset.fixedColors) baseColors
        else applyDesignTokens(baseColors, accentChoice, surfaceTreatment)
    }
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(pendingSearchQuery) {
        val pending = pendingSearchQuery ?: return@LaunchedEffect
        searchQuery = pending
        selectedTab = AppTab.SEARCH
        onConsumePendingSearch()
    }
    // Системная «Назад» возвращает на главную вместо закрытия приложения.
    BackHandler(enabled = selectedTab != AppTab.HOME) { selectedTab = AppTab.HOME }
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

    val glassBackdrop = rememberLayerBackdrop {
        drawRect(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        drawCircle(colors.primary.copy(alpha = 0.35f), size.width * 0.5f, Offset(size.width, size.height * 0.15f))
        drawCircle(colors.secondary.copy(alpha = 0.3f), size.width * 0.55f, Offset(0f, size.height * 0.85f))
        drawContent()
    }
    val cardBackdrop = rememberLayerBackdrop()
    val glassTheme = visualPreset == VisualPreset.LIQUID_GLASS || visualPreset == VisualPreset.FROSTED_GLASS
    val glass = if (glassTheme) glassBackdrop else null
    GlitchikTheme(colors = colors, expressive = visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE, corner = visualPreset.corner) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        ) {
            if (glass != null) {
                Box(Modifier.matchParentSize().layerBackdrop(cardBackdrop).drawBehind {
                    drawRect(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
                    drawCircle(colors.primary.copy(alpha = 0.45f), size.width * 0.55f, Offset(size.width, size.height * 0.12f))
                    drawCircle(colors.secondary.copy(alpha = 0.35f), size.width * 0.6f, Offset(0f, size.height * 0.55f))
                    drawCircle(colors.coverMiddle.copy(alpha = 0.35f), size.width * 0.5f, Offset(size.width * 0.8f, size.height * 0.9f))
                })
            }
            if (glassTheme) {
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
                    CompositionLocalProvider(LocalGlass provides glass) {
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
                            onMascotSpeak = onMascotSpeak,
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        NavigationBar(
                            modifier = if (glass != null) Modifier.navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .liquidGlass(glass, RoundedCornerShape(36.dp), colors.surface) else Modifier,
                            windowInsets = if (glass != null) WindowInsets(0, 0, 0, 0) else NavigationBarDefaults.windowInsets,
                            containerColor = if (glass != null) Color.Transparent else colors.nav,
                            contentColor = colors.text,
                            tonalElevation = 0.dp
                        ) {
                            listOf(AppTab.HOME, AppTab.SEARCH, AppTab.LIBRARY, AppTab.ASSISTANT).forEach { tab ->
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
                                                AppTab.ASSISTANT -> Icons.Filled.Psychology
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
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier.fillMaxSize().then(if (glass != null) Modifier.layerBackdrop(glass) else Modifier)
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            bottom = if (glass != null) 0.dp else innerPadding.calculateBottomPadding()
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.LEFT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING }, onMascotSpeak = onMascotSpeak,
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
                            onMascotSpeak = onMascotSpeak,
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    CompositionLocalProvider(
                        LocalBottomInset provides if (glass != null) innerPadding.calculateBottomPadding() else 0.dp,
                        LocalCardGlass provides if (glass != null) cardBackdrop else null
                    ) {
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
                            onToggleRepeat = { player?.let { it.repeatMode = when (it.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            } } },
                            onPickAudio = onPickAudio,
                            onOpenSourceLink = onOpenProviderLink,
                            onMascotSpeak = onMascotSpeak
                        )
                        AppTab.SEARCH -> SearchScreen(
                            modifier = Modifier.weight(1f),
                            query = searchQuery, onQueryChange = { searchQuery = it },
                            library = library, onPlayLocal = onPlayLibraryItem,
                            colors = colors, preset = visualPreset,
                            state = onlineSearch,
                            onSearch = onSearchOnline,
                            onOpenSpotify = launchSpotifyLibrary,
                            onPlayItem = onPlayCatalogItem,
                            onAddToQueue = onAddCatalogToQueue,
                            onPlayLink = onPlayLink,
                            onOpenProviderLink = onOpenProviderLink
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
                            onRenamePlaylist = onRenamePlaylist, onRemovePlaylistTrack = onRemovePlaylistTrack,
                            onPlayHistoryItem = onPlayHistoryItem, onClearHistory = onClearHistory
                        )
                        AppTab.ASSISTANT -> GlitchikAiScreen(
                            modifier = Modifier.weight(1f),
                            apiKey = assistantApiKey,
                            onSaveApiKey = onSaveAssistantApiKey,
                            onAction = onAssistantAction,
                            onPickAudio = onPickAudio
                        )
                        AppTab.EQUALIZER -> EqualizerScreen(
                            modifier = Modifier.weight(1f),
                            colors = colors,
                            state = equalizerUiState,
                            preset = visualPreset,
                            onApplyPreset = onApplyEqualizerPreset,
                            onEnabledChange = onEqualizerEnabledChange,
                            onBandLevelChange = onEqualizerBandLevelChange
                        )
                        AppTab.QUEUE -> QueueScreen(
                            modifier = Modifier.weight(1f), queue = queue,
                            currentIndex = currentIndex, colors = colors, preset = visualPreset,
                            onPlay = onPlayQueueItem, onAdd = onAddAudio, onClear = onClearQueue,
                            onRemove = onRemoveQueueItem, onMove = onMoveQueueItem,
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
                            onMascotSpeak = onMascotSpeak,
                            onSleepTimer = onSleepTimer,
                            sleepTimerMinutes = sleepTimerMinutes
                        )
                    }
                    }
                    }
                    if (hasTrack && selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.RIGHT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING }, onMascotSpeak = onMascotSpeak,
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
    expressive: Boolean,
    corner: Int,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.primary.copy(alpha = 0.24f),
        onPrimaryContainer = colors.text,
        secondary = colors.secondary,
        onSecondary = if (colors.secondary.luminance() > 0.45f) Color(0xFF101010) else Color.White,
        secondaryContainer = colors.secondary.copy(alpha = 0.26f),
        onSecondaryContainer = colors.text,
        tertiary = colors.secondary,
        onTertiary = colors.onPrimary,
        background = colors.backgroundBottom,
        onBackground = colors.text,
        surface = colors.surfaceStrong,
        onSurface = colors.text,
        surfaceVariant = colors.surfaceStrong,
        onSurfaceVariant = colors.muted,
        outline = colors.border,
        outlineVariant = colors.border.copy(alpha = 0.55f),
        error = Color(0xFFFF6B7A),
        onError = Color(0xFF2A0A0E)
    )
    val typography = Typography().let { t -> t.copy(
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    ) }
    if (expressive) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            typography = typography,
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
            typography = typography,
            shapes = Shapes(
                extraSmall = RoundedCornerShape((corner / 2).coerceAtLeast(0).dp),
                small = RoundedCornerShape(corner.dp),
                medium = RoundedCornerShape((corner + 2).dp),
                large = RoundedCornerShape((corner + 8).dp),
                extraLarge = RoundedCornerShape((corner + 16).dp)
            ),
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
    val isLiquid = preset == VisualPreset.LIQUID_GLASS || preset == VisualPreset.FROSTED_GLASS
    val panelShape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE || isLiquid) shape
        else RoundedCornerShape(preset.corner.dp)
    Box(
        modifier = modifier
            .clip(panelShape)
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
            .border(1.dp, colors.border, panelShape),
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
        AppSurface(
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
                    AppSurface(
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
private fun BlobbyMascotLive(
    size: androidx.compose.ui.unit.Dp,
    habitat: MascotHabitat,
    audio: AudioFeatures = AudioFeatures(),
    onSpeak: ((String) -> Boolean)?
) {
    GlitchikMascotHost(
        modifier = Modifier,
        size = size,
        voicePreset = MascotVoiceSettings.preset,
        voiceVolume = MascotVoiceSettings.volume,
        habitat = habitat,
        audio = audio,
        onSpeak = onSpeak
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
private fun HomeScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSpotify: () -> Unit,
    onMascotSpeak: (String) -> Boolean
) {
    val radius = preset.corner.coerceIn(0, 32)
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Что\nслушаем?", color = colors.text, fontSize = 44.sp, lineHeight = 46.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            BlobbyMascotLive(size = 72.dp, habitat = MascotHabitat.HOME, onSpeak = onMascotSpeak)
        }
        AppSurface(onClick = onOpenSearch, modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape((radius * 2 + 8).dp), color = colors.surfaceStrong) {
            Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Text("Трек, артист или альбом", color = colors.muted, fontSize = 17.sp)
            }
        }
        AppSurface(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth().height(190.dp),
            shape = RoundedCornerShape((radius + 16).dp), color = colors.primary) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.Bottom) {
                Icon(Icons.Filled.LibraryMusic, null, tint = colors.onPrimary, modifier = Modifier.size(56.dp))
                Spacer(Modifier.weight(1f))
                Text("Моя музыка", color = colors.onPrimary, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                Text("Треки, плейлисты, история", color = colors.onPrimary, fontSize = 14.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HomeTile("YouTube", Icons.Filled.PlayCircle, Color(0xFFFF4545), colors,
                RoundedCornerShape((radius + 2).dp), Modifier.weight(1f), onOpenSearch)
            HomeTile("Spotify", Icons.Filled.GraphicEq, Color(0xFF4DE28B), colors,
                RoundedCornerShape((radius + 2).dp), Modifier.weight(1f), onOpenSpotify)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HomeTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    colors: GlitchPalette,
    shape: RoundedCornerShape,
    modifier: Modifier,
    onClick: () -> Unit
) {
    AppSurface(onClick = onClick, modifier = modifier.height(148.dp), shape = shape, color = colors.surfaceStrong) {
        Column(Modifier.padding(22.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(48.dp))
            Spacer(Modifier.weight(1f))
            Text(title, color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onRemovePlaylistTrack: (String, Int) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit
) {
    var librarySection by remember { mutableStateOf(LibrarySection.TRACKS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var libraryQuery by rememberSaveable { mutableStateOf("") }
    var renameTargetId by remember { mutableStateOf<String?>(null) }
    var renameName by remember { mutableStateOf("") }
    var manageTargetId by remember { mutableStateOf<String?>(null) }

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
        if (librarySection == LibrarySection.TRACKS && tracks.isNotEmpty()) {
            OutlinedTextField(
                value = libraryQuery,
                onValueChange = { libraryQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Найти в медиатеке: трек, исполнитель") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp),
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
            Spacer(Modifier.height(8.dp))
        }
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
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LocalBottomInset.current)) {
                    items(playlists, key = { it.id }) { playlist ->
                        AppSurface(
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
                                IconButton(onClick = { renameTargetId = playlist.id; renameName = playlist.name }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Переименовать " + playlist.name, tint = colors.text)
                                }
                                IconButton(onClick = { manageTargetId = playlist.id }) {
                                    Icon(Icons.Filled.QueueMusic, contentDescription = "Треки плейлиста " + playlist.name, tint = colors.text)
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
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LocalBottomInset.current)) {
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
            val visibleTracks = remember(libraryQuery, tracks) {
                if (libraryQuery.isBlank()) {
                    tracks.mapIndexed { index, track -> index to track }
                } else {
                    TrackSearchEngine.search(libraryQuery, tracks) { track ->
                        listOf(track.title, track.artist, track.album.orEmpty())
                    }.mapNotNull { hit ->
                        val index = tracks.indexOfFirst { it.uri == hit.item.uri }
                        if (index >= 0) index to hit.item else null
                    }
                }
            }
            if (visibleTracks.isEmpty()) {
                Text("Ничего не нашлось по «$libraryQuery»", color = colors.muted, fontSize = 12.sp)
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LocalBottomInset.current)) {
                itemsIndexed(visibleTracks, key = { _, pair -> pair.second.uri.toString() }) { _, pair ->
                    TrackRow(
                        track = pair.second,
                        index = pair.first,
                        selected = pair.second.uri == currentUri,
                        colors = colors,
                        onClick = { onPlay(pair.first) }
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
    if (renameTargetId != null) {
        AlertDialog(
            onDismissRequest = { renameTargetId = null },
            title = { Text("Переименовать плейлист") },
            text = {
                OutlinedTextField(
                    value = renameName,
                    onValueChange = { renameName = it.take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Новое название") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenamePlaylist(renameTargetId!!, renameName)
                        renameTargetId = null
                    },
                    enabled = renameName.isNotBlank()
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetId = null }) { Text("Отмена") }
            }
        )
    }
    if (manageTargetId != null) {
        val playlist = playlists.firstOrNull { it.id == manageTargetId }
        if (playlist != null) {
            AlertDialog(
                onDismissRequest = { manageTargetId = null },
                title = { Text("Треки: ${playlist.name}") },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(playlist.tracks) { trackIndex, track ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, color = colors.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onRemovePlaylistTrack(playlist.id, trackIndex) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Удалить ${track.title} из плейлиста",
                                        tint = colors.muted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { manageTargetId = null }) { Text("Готово") }
                }
            )
        }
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
    onMascotSpeak: (String) -> Boolean
) {
    val soundCloudPermalink = player?.currentMediaItem
        ?.takeIf { it.mediaId.startsWith("soundcloud:") }
        ?.mediaMetadata?.albumTitle?.toString()
        ?.takeIf { it.startsWith("https://soundcloud.com/") }
    val bouncy = spring<Dp>(dampingRatio = 0.55f, stiffness = 380f)
    val artCorner by animateDpAsState(if (isPlaying) 48.dp else 24.dp, bouncy, label = "art")
    val playCorner by animateDpAsState(if (isPlaying) 28.dp else 48.dp, bouncy, label = "play")
    val artScale by animateFloatAsState(if (isPlaying) 1f else 0.9f, spring(0.6f, 300f), label = "scale")
    val position = if (isScrubbing) scrubPosition else positionMs
    // обложка ограничена по высоте, чтобы кнопки помещались без прокрутки
    val artSize = (LocalConfiguration.current.screenHeightDp.dp * 0.34f).coerceIn(160.dp, 360.dp)
    var buffering by remember(player) { mutableStateOf(player?.playbackState == Player.STATE_BUFFERING) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    var volume by remember(player) { mutableFloatStateOf(player?.volume?.coerceIn(0f, 1f) ?: 1f) }

    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current)) {
        Box(
            modifier = Modifier.align(Alignment.CenterHorizontally)
                .sizeIn(maxWidth = artSize, maxHeight = artSize).aspectRatio(1f)
                .pointerInput(hasTrack) {
                    var dragged = 0f
                    if (hasTrack) detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = {
                            if (dragged < -80.dp.toPx()) next() else if (dragged > 80.dp.toPx()) previous()
                        }
                    ) { _, amount -> dragged += amount }
                }
                .graphicsLayer { scaleX = artScale; scaleY = artScale }
                .clip(RoundedCornerShape(artCorner))
                .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
            contentAlignment = Alignment.Center
        ) {
            if (artworkUri != null) {
                AsyncImage(artworkUri, "Обложка альбома", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                BlobbyMascotLive(size = 96.dp, habitat = MascotHabitat.PLAYER, audio = AudioFeatures(playing = isPlaying), onSpeak = onMascotSpeak)
            }
            if (buffering) CircularProgressIndicator(color = colors.primary)
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(artist, color = colors.muted, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            BlobbyMascotLive(size = 44.dp, habitat = MascotHabitat.PLAYER, audio = AudioFeatures(playing = isPlaying), onSpeak = onMascotSpeak)
        }
        Spacer(Modifier.height(16.dp))
        WavySeekBar(
            position = position, duration = durationMs, playing = isPlaying,
            enabled = hasTrack && player != null && durationMs > 0f, colors = colors,
            onStart = onScrubStart, onScrub = onScrub, onEnd = onScrubEnd
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(position), color = colors.muted, fontSize = 12.sp)
            Text(formatTime(durationMs), color = colors.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun RowScope.Control(icon: ImageVector, label: String, weight: Float, corner: Dp, main: Boolean, action: () -> Unit) {
                AppSurface(
                    onClick = action, enabled = hasTrack,
                    shape = RoundedCornerShape(corner),
                    color = if (main) colors.primary else colors.surfaceStrong,
                    modifier = Modifier.weight(weight).height(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, label, tint = if (main) colors.onPrimary else colors.text,
                            modifier = Modifier.size(if (main) 48.dp else 32.dp))
                    }
                }
            }
            Control(Icons.Filled.SkipPrevious, "Предыдущий трек", 1f, 48.dp, false, onPrevious)
            Control(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                if (isPlaying) "Пауза" else "Воспроизвести", 1.7f, playCorner, true, onTogglePlay)
            Control(Icons.Filled.SkipNext, "Следующий трек", 1f, 48.dp, false, onNext)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable
            fun RowScope.Toggle(icon: ImageVector, label: String, on: Boolean, action: () -> Unit) {
                AppSurface(
                    onClick = action, enabled = hasTrack,
                    shape = RoundedCornerShape(if (on) 26.dp else 12.dp),
                    color = if (on) colors.secondary else colors.surfaceStrong,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, label, tint = if (on) colors.onPrimary else colors.text)
                    }
                }
            }
            Toggle(Icons.Filled.Shuffle, "Перемешать", isShuffle, onToggleShuffle)
            Toggle(if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                "Повтор", repeatMode != Player.REPEAT_MODE_OFF, onToggleRepeat)
            Toggle(Icons.Filled.FolderOpen, "Добавить файлы", false, onPickAudio)
        }
        // Громкость сессии: удобно, когда системные кнопки заняты чем-то другим.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                when {
                    volume <= 0.01f -> Icons.Filled.VolumeMute
                    volume < 0.5f -> Icons.Filled.VolumeDown
                    else -> Icons.Filled.VolumeUp
                },
                contentDescription = "Громкость",
                tint = colors.muted,
                modifier = Modifier.size(22.dp)
            )
            Slider(
                value = volume,
                onValueChange = {
                    volume = it.coerceIn(0f, 1f)
                    player?.volume = volume
                },
                enabled = hasTrack && player != null,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.surfaceStrong,
                    thumbColor = colors.primary
                ),
                modifier = Modifier.weight(1f)
            )
        }
        soundCloudPermalink?.let { link ->
            TextButton(onClick = { onOpenSourceLink(link) }) { Text("Открыть оригинал в SoundCloud") }
        }
        val upcoming = queue.indices.filter { it > currentIndex }.take(30)
        if (upcoming.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text("Далее", color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            upcoming.forEach { index ->
                TrackRow(queue[index], index, false, colors, { onQueueItemSelected(index) })
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun WavySeekBar(
    position: Float,
    duration: Float,
    playing: Boolean,
    enabled: Boolean,
    colors: GlitchPalette,
    onStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onEnd: () -> Unit
) {
    val start by rememberUpdatedState(onStart)
    val scrub by rememberUpdatedState(onScrub)
    val end by rememberUpdatedState(onEnd)
    val amplitude by animateDpAsState(if (playing) 5.dp else 0.dp, label = "amplitude")
    val fraction = if (duration > 0f) (position / duration).coerceIn(0f, 1f) else 0f
    Canvas(
        Modifier.fillMaxWidth().height(36.dp)
            .pointerInput(enabled, duration) {
                if (enabled) detectTapGestures { start(); scrub((it.x / size.width).coerceIn(0f, 1f) * duration); end() }
            }
            .pointerInput(enabled, duration) {
                if (enabled) detectHorizontalDragGestures(
                    onDragStart = { start() }, onDragEnd = { end() }, onDragCancel = { end() }
                ) { change, _ -> scrub((change.position.x / size.width).coerceIn(0f, 1f) * duration) }
            }
    ) {
        val x = size.width * fraction
        val middle = size.height / 2
        val wave = Path().apply {
            moveTo(0f, middle)
            var px = 0f
            while (px < x) {
                lineTo(px, middle + amplitude.toPx() * kotlin.math.sin(px / 40.dp.toPx() * 6.2832f))
                px += 3f
            }
        }
        val width = 6.dp.toPx()
        drawLine(colors.surfaceStrong, Offset(x, middle), Offset(size.width, middle), width, StrokeCap.Round)
        drawPath(wave, colors.primary, style = Stroke(width, cap = StrokeCap.Round))
        drawLine(colors.primary, Offset(x, middle - 14.dp.toPx()), Offset(x, middle + 14.dp.toPx()), width, StrokeCap.Round)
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
    onTogglePlay: () -> Unit,
    onMascotSpeak: (String) -> Boolean = { false }
) {
    val shape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) RoundedCornerShape(22.dp, 28.dp, 22.dp, 28.dp) else RoundedCornerShape(preset.corner.coerceIn(4, 32).dp)
    val glass = LocalGlass.current
    AppSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .then(if (glass != null) Modifier.liquidGlass(glass, shape, colors.surfaceStrong) else Modifier),
        shape = shape,
        color = if (glass != null) Color.Transparent else colors.surfaceStrong,
        border = if (glass != null) null else BorderStroke(1.dp, colors.border),
        tonalElevation = if (glass != null) 0.dp else 2.dp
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
                        BlobbyMascotLive(size = 38.dp, habitat = MascotHabitat.MINI_PLAYER, onSpeak = onMascotSpeak)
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
    onTogglePlay: () -> Unit,
    onMascotSpeak: (String) -> Boolean = { false }
) {
    AppSurface(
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
                    BlobbyMascotLive(size = 38.dp, habitat = MascotHabitat.MINI_PLAYER, onSpeak = onMascotSpeak)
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
    library: List<TrackEntry>,
    onPlayLocal: (Int) -> Unit,
    colors: GlitchPalette,
    preset: VisualPreset,
    state: OnlineSearchState,
    onSearch: (String) -> Unit,
    onOpenSpotify: () -> Unit,
    onPlayItem: (OnlineCatalogItem) -> Unit,
    onAddToQueue: (OnlineCatalogItem) -> Unit,
    onPlayLink: (String) -> Unit,
    onOpenProviderLink: (String) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current)) {
        Text("Поиск", color = colors.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Один запрос · три каталога · результаты внутри Глитчика", color = colors.muted, fontSize = 12.sp)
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
        val localHits = remember(query, library) {
            TrackSearchEngine.search(query, library) { track ->
                listOf(track.title, track.artist, track.album.orEmpty())
            }
        }
        if (localHits.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Локальная медиатека", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                "${localHits.size} ${trackWord(localHits.size)} · поиск без учёта регистра, кириллица и латиница",
                color = colors.muted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(4.dp))
            localHits.take(12).forEach { hit: SearchHit<TrackEntry> ->
                val index = library.indexOfFirst { it.uri == hit.item.uri }
                if (index >= 0) TrackRow(hit.item, index, false, colors, { onPlayLocal(index) })
            }
        } else if (query.isNotBlank()) {
            Text(
                TrackSearchEngine.emptyHint(query),
                color = colors.muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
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
            onClick = { onPlayLink(query) },
            enabled = query.trim().startsWith("https://") && !state.loading,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp)
        ) { Text("Слушать по ссылке (YouTube / SoundCloud)") }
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
        state.tuneInMessage?.let {
            ProviderStatusLine("TuneIn", it, colors)
        }
        state.somaFmMessage?.let {
            ProviderStatusLine("SomaFM", it, colors)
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
                    onAddToQueue = { onAddToQueue(item) },
                    onOpenOriginal = { onOpenProviderLink(item.permalinkUrl) }
                )
            }
        } else if (state.query.isNotBlank() && !state.loading && state.spotifyMessage == null &&
            state.youtubeMessage == null && state.soundCloudMessage == null
        ) {
            Text("Источники не вернули результатов.", color = colors.muted, fontSize = 12.sp)
        }

        if (!state.loading && state.query.isNotBlank() && state.items.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onSearch(state.query) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp)
            ) { Text("Повторить поиск") }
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
    onAddToQueue: () -> Unit,
    onOpenOriginal: () -> Unit
) {
    AppSurface(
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
                if (item.source != CatalogSource.SPOTIFY) {
                    TextButton(onClick = onAddToQueue) {
                        Icon(
                            Icons.Filled.PlaylistAdd,
                            contentDescription = "Добавить в очередь",
                            modifier = Modifier.size(17.dp)
                        )
                        Text("В очередь", fontSize = 11.sp)
                    }
                }
                Button(
                    onClick = onPlay,
                    enabled = (item.source != CatalogSource.SOUNDCLOUD && item.source != CatalogSource.TUNEIN && item.source != CatalogSource.SOMAFM) || item.playable,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        when (item.source) {
                            CatalogSource.SPOTIFY -> "Локальный файл"
                            CatalogSource.YOUTUBE -> "Смотреть"
                            CatalogSource.SOUNDCLOUD -> if (item.playable) "Играть" else "Недоступно"
                            CatalogSource.TUNEIN, CatalogSource.SOMAFM -> if (item.playable) "Слушать" else "Недоступно"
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
    onApplyPreset: (EqualizerPreset) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current)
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

        if (state.available && state.bands.isNotEmpty()) {
            Text("Пресеты", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                EqualizerPreset.entries.filterNot { it == EqualizerPreset.CUSTOM }.forEach { presetItem ->
                    OutlinedButton(onClick = { onApplyPreset(presetItem) }) {
                        Text(presetItem.title, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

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
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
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
            AppSurface(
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
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = LocalBottomInset.current)) {
                itemsIndexed(queue, key = { index, track -> "${track.uri}#${index}" }) { index, track ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = index == currentIndex,
                        colors = colors,
                        onClick = { onPlay(index) },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMove(index, index - 1) },
                                    enabled = index > 0,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Поднять трек",
                                        tint = if (index > 0) colors.text else colors.muted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMove(index, index + 1) },
                                    enabled = index < queue.lastIndex,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Опустить трек",
                                        tint = if (index < queue.lastIndex) colors.text else colors.muted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(30.dp)) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Убрать из очереди",
                                        tint = colors.muted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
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
    onMascotSpeak: (String) -> Boolean = { false },
    onSleepTimer: (Int?) -> Unit = {},
    sleepTimerMinutes: Int? = null
) {
    var youtubeKeyInput by remember(youtubeApiKey) { mutableStateOf(youtubeApiKey) }
    var soundCloudGatewayInput by remember(soundCloudGatewayUrl) { mutableStateOf(soundCloudGatewayUrl) }
    val context = LocalContext.current
    val voicePrefs = remember {
        context.getSharedPreferences("glitchik_preferences", android.content.Context.MODE_PRIVATE)
    }
    val fallbackVoice = remember { GlitchikVoiceEngine() }
    DisposableEffect(Unit) { onDispose { fallbackVoice.release() } }
    var directMediaUrl by remember { mutableStateOf("") }
    var confirmsRights by remember { mutableStateOf(false) }
    var wifiOnly by remember { mutableStateOf(true) }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current)) {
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
            CobaltField()
            Button(
                onClick = { onSaveOnlineSettings(youtubeKeyInput, soundCloudGatewayInput) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить источники") }
            Spacer(Modifier.height(5.dp))
            Text(
                "YouTube и SoundCloud воспроизводятся внутри приложения через NewPipeExtractor. Ключ YouTube Data API, шлюз SoundCloud и cobalt необязательны.",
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
        if (!selectedPreset.fixedColors) {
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
        }

        Spacer(Modifier.height(18.dp))
        Text("Положение мини-плеера", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Выбери, где панель управления будет находиться на главных экранах.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(8.dp))
        MiniPlayerPlacement.entries.forEach { placement ->
            AppSurface(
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

        Spacer(Modifier.height(18.dp))
        Text("Таймер сна", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            if (sleepTimerMinutes != null) "Воспроизведение остановится через $sleepTimerMinutes мин."
            else "Остановит воспроизведение через выбранное время.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf(15, 30, 60).forEach { minutes ->
                OutlinedButton(onClick = { onSleepTimer(minutes) }) { Text("$minutes мин") }
            }
            OutlinedButton(onClick = { onSleepTimer(null) }, enabled = sleepTimerMinutes != null) {
                Text("Выключить")
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Голос Блобби", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            "Основной голос — системный синтез речи (TTS) на русском. Если он недоступен, говорит запасной процедурный голос. Параметры ниже меняют только запасной голос.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(10.dp))
        VoicePreset.entries.forEach { voicePreset ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .clickable {
                        MascotVoiceSettings.preset = voicePreset
                        voicePrefs.edit().putString("mascot_voice_preset", voicePreset.id).apply()
                    }
                    .padding(vertical = 9.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(voicePreset.title, color = colors.text, modifier = Modifier.weight(1f), fontSize = 14.sp)
                if (MascotVoiceSettings.preset == voicePreset) {
                    Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Громкость", color = colors.text, modifier = Modifier.weight(1f), fontSize = 14.sp)
            Text("${(MascotVoiceSettings.volume * 100).toInt()}%", color = colors.muted, fontSize = 12.sp)
        }
        Slider(
            value = MascotVoiceSettings.volume,
            onValueChange = {
                MascotVoiceSettings.volume = it
                voicePrefs.edit().putFloat("mascot_voice_volume", it).apply()
            },
            valueRange = MascotVoiceSettings.MIN_VOLUME..MascotVoiceSettings.MAX_VOLUME,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.border
            )
        )
        Button(
            onClick = {
                val phrase = "Привет! Я Блобби!"
                if (!onMascotSpeak(phrase)) {
                    fallbackVoice.speak(phrase, MascotVoiceSettings.preset, MascotVoiceSettings.volume)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("Проверить голос")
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
            "Скачивание из онлайн-сервисов не поддерживается: YouTube и SoundCloud доступны только для прослушивания.",
            color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
        )

        Spacer(Modifier.height(17.dp))
        Text("Что дальше", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        InfoTile("Локальное воспроизведение", "Media3 · фоновая сессия · Play/Pause · очередь", Icons.Filled.GraphicEq, colors)
        InfoTile("Радио", "TuneIn и SomaFM · публичные интернет-потоки без API-ключей", Icons.Filled.GraphicEq, colors)
        InfoTile(
            "Rust-ядро",
            if (GlitchikRustBridge.isAvailable) "JNI-библиотека загружена · версия ${GlitchikRustBridge.version()}"
            else "JNI-библиотека не собрана в этой сборке · приложение работает на Kotlin",
            Icons.Filled.GraphicEq,
            colors
        )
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
private fun PresetCard(preset: VisualPreset, selected: Boolean, onClick: () -> Unit) {
    val isLiquid = preset == VisualPreset.LIQUID_GLASS
    val previewPalette = paletteFor(preset)
    val preview = listOf(previewPalette.coverStart, previewPalette.coverMiddle, previewPalette.coverEnd)
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>(),
        label = "preset-card-motion"
    )
    AppSurface(
        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clickable(onClick = onClick).animateContentSize(),
        shape = if (isLiquid) RoundedCornerShape(25.dp) else RoundedCornerShape(preset.corner.coerceIn(0, 32).dp),
        color = if (selected) Color(0x263EBAA0) else Color(0x14FFFFFF),
        border = BorderStroke(1.dp, if (selected) Color(0xFF9CE9DC) else Color(0x30FFFFFF))
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(width = 68.dp, height = 68.dp).clip(if (isLiquid) RoundedCornerShape(21.dp) else RoundedCornerShape(preset.corner.coerceIn(0, 32).dp)).background(Brush.linearGradient(preview)),
                contentAlignment = Alignment.Center
            ) {
                AppSurface(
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
    AppSurface(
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
@Composable
private fun CobaltField() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("glitchik_preferences", android.content.Context.MODE_PRIVATE) }
    var url by remember { mutableStateOf(prefs.getString("cobalt_url", "").orEmpty()) }
    OutlinedTextField(
        value = url,
        onValueChange = {
            url = it.trim()
            prefs.edit().putString("cobalt_url", url).apply()
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("Свой cobalt (HTTPS), необязательно") }
    )
}



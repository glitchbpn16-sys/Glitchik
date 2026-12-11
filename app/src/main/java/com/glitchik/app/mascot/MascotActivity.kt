package com.glitchik.app.mascot

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import com.glitchik.app.mascot.renderer.FullscreenMascotView
import com.glitchik.app.mascot.renderer.MascotVoiceControl
import com.glitchik.app.mascot.renderer.LocalBloobbyMascotMachine
import com.glitchik.app.mascot.renderer.LocalBloobbyVoiceEngine
import com.glitchik.app.mascot.state.MascotEvent
import com.glitchik.app.mascot.state.MascotStateMachine
import com.glitchik.app.mascot.voice.BloobbyVoiceEngine
import com.glitchik.app.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

/**
 * Bloobby companion, driven by the active Media3 session. All listeners and
 * audio resources are owned by this Activity and released with its lifecycle.
 */
@UnstableApi
@OptIn(ExperimentalMaterial3Api::class)
class MascotActivity : ComponentActivity() {
    private val machine = MascotStateMachine()
    private val trackLabelState = mutableStateOf("Ожидает воспроизведения")
    private val playbackState = mutableStateOf("Плеер ещё не подключён")
    private lateinit var voiceEngine: BloobbyVoiceEngine
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem == null) {
                trackLabelState.value = "Нет активной композиции"
                return
            }
            val metadata = mediaItem.mediaMetadata
            val title = metadata.title?.toString()?.takeIf(String::isNotBlank) ?: "Без названия"
            val artist = metadata.artist?.toString()?.takeIf(String::isNotBlank)
            trackLabelState.value = if (artist == null) title else "$title · $artist"
            val uri = mediaItem.localConfiguration?.uri
            val isLocal = uri?.scheme == "content" || uri?.scheme == "file"
            machine.dispatch(
                MascotEvent.TrackStarted(
                    trackId = mediaItem.mediaId.takeIf(String::isNotBlank)
                        ?: uri?.toString(),
                    bitrate = null,
                    isCached = isLocal,
                    genre = metadata.genre?.toString()
                )
            )
        }

        override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
            val title = mediaMetadata.title?.toString()?.takeIf(String::isNotBlank) ?: "Без названия"
            val artist = mediaMetadata.artist?.toString()?.takeIf(String::isNotBlank)
            trackLabelState.value = if (artist == null) title else "$title · $artist"
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playbackState.value = if (isPlaying) "Сейчас играет" else "Воспроизведение остановлено"
            machine.dispatch(MascotEvent.PlaybackChanged(isPlaying, "media3"))
        }

        override fun onPlayerError(error: PlaybackException) {
            playbackState.value = "Ошибка воспроизведения"
            machine.dispatch(MascotEvent.PlaybackError(error.errorCodeName))
        }

        override fun onVolumeChanged(volume: Float) {
            machine.dispatch(MascotEvent.VolumeChanged(volume))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        voiceEngine = BloobbyVoiceEngine()

        val preferences = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
        val savedPresetName = preferences.getString(
            "visual_preset",
            DesignVisualPreset.MATERIAL3_EXPRESSIVE.name
        )
        val preset = DesignVisualPreset.entries.firstOrNull { it.name == savedPresetName }
            ?: DesignVisualPreset.MATERIAL3_EXPRESSIVE
        val colors = preset.colors
        val background = Color(colors.backgroundBottom)
        val scheme = if (background.luminance() >= 0.45f) {
            lightColorScheme(
                primary = Color(colors.primary),
                onPrimary = Color(colors.onPrimary),
                secondary = Color(colors.secondary),
                background = background,
                surface = Color(colors.surfaceStrong),
                onSurface = Color(colors.text),
                onSurfaceVariant = Color(colors.muted),
                outline = Color(colors.border)
            )
        } else {
            darkColorScheme(
                primary = Color(colors.primary),
                onPrimary = Color(colors.onPrimary),
                secondary = Color(colors.secondary),
                background = background,
                surface = Color(colors.surfaceStrong),
                onSurface = Color(colors.text),
                onSurfaceVariant = Color(colors.muted),
                outline = Color(colors.border)
            )
        }

        machine.dispatch(
            MascotEvent.StyleApplied(
                themeName = preset.title,
                accentColorArgb = colors.primary.toInt(),
                presetId = preset.name
            )
        )

        lifecycleScope.launch {
            launch {
                machine.voiceCues.collect { cue -> voiceEngine.play(cue) }
            }
            launch {
                machine.state.collect { snapshot -> voiceEngine.setMuted(snapshot.isMuted) }
            }
        }

        setContent {
            CompositionLocalProvider(
                LocalBloobbyMascotMachine provides machine,
                LocalBloobbyVoiceEngine provides voiceEngine
            ) {
                GlitchikMaterialTheme(preset = preset, colorScheme = scheme) {
                    Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                androidx.compose.foundation.layout.Column {
                                    Text("Bloobby", fontWeight = FontWeight.Bold)
                                    Text(
                                        "МУЗЫКАЛЬНЫЙ СПУТНИК",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            navigationIcon = {
                                TextButton(onClick = ::finish) { Text("Назад") }
                            }
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            trackLabelState.value,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            maxLines = 2
                        )
                        Text(
                            playbackState.value,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        FullscreenMascotView(
                            machine = machine,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            size = 208.dp
                        )
                        MascotVoiceControl(
                            machine = machine,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Bloobby реагирует на смену трека, воспроизведение, ошибки, тему оформления и касания. Звуки синтезируются на устройстве.",
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connectPlaybackSession()
    }

    override fun onStop() {
        controller?.removeListener(playerListener)
        controller = null
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        super.onStop()
    }

    override fun onDestroy() {
        voiceEngine.close()
        machine.close()
        super.onDestroy()
    }

    @UnstableApi
    private fun connectPlaybackSession() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                if (isFinishing || isDestroyed) return@addListener
                runCatching { future.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(playerListener)
                        mediaController.currentMediaItem?.let {
                            playerListener.onMediaItemTransition(it, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
                        }
                        playerListener.onIsPlayingChanged(mediaController.isPlaying)
                        playbackState.value = "Подключено к Media3"
                    }
                    .onFailure {
                        playbackState.value = "Не удалось подключиться к музыкальному плееру"
                    }
            },
            Executor { command -> runOnUiThread(command) }
        )
    }
}

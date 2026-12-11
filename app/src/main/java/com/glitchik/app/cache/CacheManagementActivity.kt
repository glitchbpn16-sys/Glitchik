package com.glitchik.app.cache

import android.content.ComponentName
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.common.util.UnstableApi
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import com.glitchik.app.player.CacheManager
import com.glitchik.app.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executor

@UnstableApi
@OptIn(ExperimentalMaterial3Api::class)
class CacheManagementActivity : ComponentActivity() {
    private val snapshotState = mutableStateOf<CacheManager.CacheSnapshot?>(null)
    private val playbackActiveState = mutableStateOf(false)
    private val busyState = mutableStateOf(false)
    private val statusState = mutableStateOf("Подключаюсь к службе воспроизведения…")
    private val confirmClearState = mutableStateOf(false)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val mainExecutor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playbackActiveState.value = isPlaying
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val savedPresetName = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .getString("visual_preset", DesignVisualPreset.MATERIAL3_EXPRESSIVE.name)
        val preset = DesignVisualPreset.entries.firstOrNull { it.name == savedPresetName }
            ?: DesignVisualPreset.MATERIAL3_EXPRESSIVE
        val colors = preset.colors
        val background = Color(colors.backgroundBottom)
        val primary = Color(colors.primary)
        val onPrimary = Color(colors.onPrimary)
        val surface = Color(colors.surfaceStrong)
        val foreground = Color(colors.text)
        val secondary = Color(colors.secondary)
        val muted = Color(colors.muted)
        val outline = Color(colors.border)

        val scheme = if (background.luminance() >= 0.45f) {
            lightColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                secondary = secondary,
                background = background,
                surface = surface,
                onSurface = foreground,
                onSurfaceVariant = muted,
                outline = outline
            )
        } else {
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                secondary = secondary,
                background = background,
                surface = surface,
                onSurface = foreground,
                onSurfaceVariant = muted,
                outline = outline
            )
        }

        setContent {
            GlitchikMaterialTheme(preset = preset, colorScheme = scheme) {
                CacheManagementScreen(
                    snapshot = snapshotState.value,
                    playbackActive = playbackActiveState.value,
                    busy = busyState.value,
                    status = statusState.value,
                    confirmClear = confirmClearState.value,
                    onBack = { finish() },
                    onRefresh = ::refreshSnapshot,
                    onRequestClear = { confirmClearState.value = true },
                    onDismissClear = { confirmClearState.value = false },
                    onConfirmClear = ::clearCache
                )
            }
        }

        connectPlaybackService()
    }

    private fun connectPlaybackService() {
        val token = SessionToken(
            this,
            ComponentName(this, PlaybackService::class.java)
        )
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }
                .onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    playbackActiveState.value = mediaController.isPlaying
                    statusState.value = "Кэш плеера подключён."
                    refreshSnapshot()
                }
                .onFailure { error ->
                    statusState.value = "Не удалось подключить службу плеера: " +
                        (error.message ?: "ошибка подключения")
                }
        }, mainExecutor)
    }

    private fun refreshSnapshot() {
        lifecycleScope.launch {
            val current = withContext(Dispatchers.IO) {
                PlaybackService.cacheSnapshot()
            }
            snapshotState.value = current
            if (current == null && !busyState.value) {
                statusState.value = "Кэш пока недоступен. Открой экран плеера и повтори обновление."
            } else if (current != null) {
                statusState.value = "Статистика обновлена."
            }
        }
    }

    private fun clearCache() {
        confirmClearState.value = false
        if (PlaybackService.isPlaybackActive()) {
            playbackActiveState.value = true
            statusState.value = "Сначала поставь воспроизведение на паузу."
            return
        }

        lifecycleScope.launch {
            busyState.value = true
            statusState.value = "Очищаю потоковый кэш…"
            try {
                val freedBytes = withContext(Dispatchers.IO) {
                    PlaybackService.clearCache() ?: 0L
                }
                refreshSnapshot()
                statusState.value = "Очищено: ${formatBytes(freedBytes)}."
            } catch (error: Exception) {
                statusState.value = error.message ?: "Не удалось очистить кэш."
            } finally {
                busyState.value = false
            }
        }
    }

    override fun onDestroy() {
        controller?.removeListener(playerListener)
        controller = null
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        super.onDestroy()
    }
}

@UnstableApi
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CacheManagementScreen(
    snapshot: CacheManager.CacheSnapshot?,
    playbackActive: Boolean,
    busy: Boolean,
    status: String,
    confirmClear: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRequestClear: () -> Unit,
    onDismissClear: () -> Unit,
    onConfirmClear: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Кэш плеера", fontWeight = FontWeight.Bold)
                        Text(
                            "Media3 · локальное хранилище потока",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Назад") }
                },
                actions = {
                    TextButton(onClick = onRefresh, enabled = !busy) {
                        Text("Обновить")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Использование", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        snapshot?.let { formatBytes(it.usedBytes) } ?: "Недоступно",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        snapshot?.let { "из ${formatBytes(it.maximumBytes)}" }
                            ?: "Служба воспроизведения ещё не подключилась",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ресурсов в кэше", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            snapshot?.resourceCount?.toString() ?: "—",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Лимит", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("512 MiB", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("Как работает кэш", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "Glitchik временно сохраняет части сетевых HTTPS-потоков, чтобы уменьшить повторную загрузку и ускорить продолжение воспроизведения. Локальные файлы из медиатеки в этот кэш не копируются.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        "Очистка не удаляет загруженные пользователем файлы из Music/Glitchik, плейлисты, историю или исходную медиатеку.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            if (playbackActive) {
                Text(
                    "Воспроизведение активно. Поставь трек на паузу перед очисткой кэша.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = onRequestClear,
                enabled = !busy && !playbackActive && (snapshot?.usedBytes ?: 0L) > 0L,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (busy) "Очистка…" else "Очистить потоковый кэш")
            }

            OutlinedButton(
                onClick = onRefresh,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Обновить статистику")
            }

            Spacer(Modifier.height(2.dp))
            Text(
                status,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = onDismissClear,
            title = { Text("Очистить потоковый кэш?") },
            text = {
                Text(
                    "Будут удалены только временные сетевые данные Glitchik. Скачанные файлы, локальная музыка и плейлисты останутся на месте."
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmClear) { Text("Очистить") }
            },
            dismissButton = {
                TextButton(onClick = onDismissClear) { Text("Отмена") }
            }
        )
    }
}

private fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L).toDouble()
    return when {
        safe < 1_024.0 -> "${safe.toLong()} B"
        safe < 1_048_576.0 -> String.format(Locale.ROOT, "%.1f KiB", safe / 1_024.0)
        else -> String.format(Locale.ROOT, "%.1f MiB", safe / 1_048_576.0)
    }
}

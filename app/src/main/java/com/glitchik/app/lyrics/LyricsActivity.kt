package com.glitchik.app.lyrics

import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.lifecycle.lifecycleScope
import com.google.common.util.concurrent.ListenableFuture
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import com.glitchik.app.player.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executor

class LyricsActivity : ComponentActivity() {
    private val controllerState = mutableStateOf<MediaController?>(null)
    private val lyricsRevision = mutableIntStateOf(0)
    private val store by lazy { LyricsStore(applicationContext) }
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingTrackId: String? = null

    private val openLyricsDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) importLyrics(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val themeName = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .getString("visual_preset", DesignVisualPreset.MATERIAL3_EXPRESSIVE.name)
        val preset = DesignVisualPreset.entries.firstOrNull { it.name == themeName }
            ?: DesignVisualPreset.MATERIAL3_EXPRESSIVE
        val colors = preset.colors
        val background = Color(colors.backgroundBottom)
        val primary = Color(colors.primary)
        val foreground = Color(colors.text)
        val secondary = Color(colors.secondary)
        val muted = Color(colors.muted)
        val surface = Color(colors.surfaceStrong)
        val onPrimary = Color(colors.onPrimary)
        val outline = Color(colors.border)
        val scheme = if (background.luminance() >= 0.45f) {
            lightColorScheme(
                primary = primary, onPrimary = onPrimary, secondary = secondary,
                background = background, surface = surface, onSurface = foreground,
                onSurfaceVariant = muted, outline = outline
            )
        } else {
            darkColorScheme(
                primary = primary, onPrimary = onPrimary, secondary = secondary,
                background = background, surface = surface, onSurface = foreground,
                onSurfaceVariant = muted, outline = outline
            )
        }

        setContent {
            GlitchikMaterialTheme(preset = preset, colorScheme = scheme) {
                LyricsScreen(
                    controller = controllerState.value,
                    store = store,
                    revision = lyricsRevision.intValue,
                    onImport = ::pickLyrics,
                    onDelete = { mediaId ->
                        store.delete(mediaId)
                        lyricsRevision.intValue++
                    },
                    onBack = ::finish
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connectController()
    }

    override fun onStop() {
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        controllerState.value = null
        super.onStop()
    }

    @OptIn(UnstableApi::class)
    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                if (!isFinishing && !isDestroyed) {
                    runCatching { future.get() }
                        .onSuccess { controllerState.value = it }
                        .onFailure {
                            Toast.makeText(
                                this,
                                "Не удалось подключиться к музыкальному плееру.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            },
            Executor { command -> runOnUiThread(command) }
        )
    }

    private fun pickLyrics() {
        val trackId = currentTrackId(controllerState.value?.currentMediaItem)
        if (trackId == null) {
            Toast.makeText(this, "Сначала выбери композицию.", Toast.LENGTH_SHORT).show()
            return
        }
        pendingTrackId = trackId
        openLyricsDocument.launch(arrayOf("text/plain", "application/octet-stream"))
    }

    private fun importLyrics(uri: Uri) {
        val trackId = pendingTrackId
        pendingTrackId = null
        if (trackId.isNullOrBlank()) {
            Toast.makeText(this, "Не удалось определить текущую композицию.", Toast.LENGTH_LONG).show()
            return
        }

        lifecycleScope.launch {
            try {
                val stored = withContext(Dispatchers.IO) {
                    val bytes = contentResolver.openInputStream(uri)?.use(::readBounded)
                        ?: throw IllegalStateException("Не удалось открыть выбранный файл.")
                    val text = String(bytes, StandardCharsets.UTF_8)
                    val fileName = queryDisplayName(uri)
                    LrcParser.parse(text).also { parsed ->
                        require(parsed.lines.isNotEmpty()) {
                            "В выбранном файле не найдены корректные LRC-метки времени."
                        }
                    }
                    store.save(trackId, fileName, text)
                    fileName
                }
                lyricsRevision.intValue++
                Toast.makeText(this@LyricsActivity, "Текст песни сохранён: $stored", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(
                    this@LyricsActivity,
                    error.message ?: "Не удалось импортировать LRC.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)?.takeIf(String::isNotBlank) ?: "Lyrics.lrc"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf(String::isNotBlank) ?: "Lyrics.lrc"
    }

    private fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= MAX_LRC_BYTES) { "LRC-файл превышает лимит 1 МБ." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private companion object {
        const val MAX_LRC_BYTES = 1 * 1_024 * 1_024
    }
}

private fun currentTrackId(item: MediaItem?): String? =
    item?.mediaId?.takeIf(String::isNotBlank)
        ?: item?.localConfiguration?.uri?.toString()?.takeIf(String::isNotBlank)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsScreen(
    controller: MediaController?,
    store: LyricsStore,
    revision: Int,
    onImport: () -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    var mediaId by remember(controller) {
        mutableStateOf(currentTrackId(controller?.currentMediaItem))
    }
    var positionMs by remember { mutableLongStateOf(controller?.currentPosition ?: 0L) }
    var confirmDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(controller) {
        while (isActive) {
            val currentItem = controller?.currentMediaItem
            val nextId = currentTrackId(currentItem)
            if (nextId != mediaId) mediaId = nextId
            positionMs = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
            delay(if (controller?.isPlaying == true) 350L else 1_000L)
        }
    }

    val stored = remember(mediaId, revision) { mediaId?.let(store::load) }
    val document = remember(stored) { stored?.let { LrcParser.parse(it.sourceText) } }
    val activeIndex = document?.lineIndexAt(positionMs) ?: -1

    LaunchedEffect(activeIndex, document?.lines?.size) {
        if (activeIndex >= 0 && document != null) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    val title = controller?.currentMediaItem?.mediaMetadata?.title?.toString()
        ?.takeIf(String::isNotBlank) ?: "Текст песни"
    val artist = controller?.currentMediaItem?.mediaMetadata?.artist?.toString().orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Слова песни", fontWeight = FontWeight.Bold)
                        Text(
                            if (artist.isBlank()) title else "$title · $artist",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Назад") }
                },
                actions = {
                    TextButton(
                        onClick = onImport,
                        enabled = mediaId != null
                    ) { Text("Импорт LRC") }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (stored != null && mediaId != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stored.fileName,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    TextButton(onClick = { confirmDelete = true }) { Text("Удалить") }
                }
            }

            if (document == null || document.lines.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Для этой композиции ещё нет текста песни.",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Импортируй свой .lrc-файл. Строки будут синхронизироваться с позицией воспроизведения.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onImport, enabled = mediaId != null) {
                        Text("Выбрать LRC-файл")
                    }
                }
            } else {
                document.title?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                document.artist?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Text(
                        text = document.lineAt(positionMs)?.text ?: "♪",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 31.sp
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    itemsIndexed(
                        items = document.lines,
                        key = { index, line -> "$index-${line.timeMs}" }
                    ) { index, line ->
                        val active = index == activeIndex
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                controller?.seekTo(line.timeMs)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            }
                        ) {
                            Text(
                                text = line.text.ifBlank { "♪" },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontSize = if (active) 17.sp else 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить текст песни?") },
            text = {
                Text(
                    "Будет удалён только импортированный LRC-файл для текущей композиции. Аудиофайл и другие тексты песен не затрагиваются."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mediaId?.let(onDelete)
                        confirmDelete = false
                    }
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }

}

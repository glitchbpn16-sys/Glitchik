package com.glitchik.app.lyrics

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

data class LrcLineUi(
    val timeMs: Long,
    val text: String
)

@Composable
fun SynchronizedLyricsScreen(
    trackTitle: String,
    artistName: String,
    lines: List<LrcLineUi>,
    currentPositionMs: Long,
    onSeekTo: (Long) -> Unit,
    trackKey: String = "$trackTitle|$artistName",
    onLinesChanged: (List<LrcLineUi>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var status by remember(trackKey) { mutableStateOf("Выбери файл .lrc для этой композиции.") }
    var busy by remember(trackKey) { mutableStateOf(false) }

    LaunchedEffect(trackKey) {
        if (lines.isEmpty()) {
            val storedText = withContext(Dispatchers.IO) {
                runCatching { LrcTextStore.read(context, trackKey) }.getOrNull()
            }
            if (!storedText.isNullOrBlank()) {
                val restored = LrcParser.parse(storedText).lines.map { LrcLineUi(it.timeMs, it.text) }
                if (restored.isNotEmpty()) {
                    onLinesChanged(restored)
                    status = "Текст восстановлен из локального хранилища."
                }
            }
        }
    }

    val activeIndex = remember(lines, currentPositionMs) {
        findActiveLine(lines, currentPositionMs)
    }

    LaunchedEffect(activeIndex, lines.size) {
        if (activeIndex >= 0 && activeIndex < lines.size) {
            listState.animateScrollToItem(activeIndex)
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                status = "Читаю LRC-файл…"
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val text = context.contentResolver.openInputStream(uri)?.use(::readUtf8Limited)
                            ?: error("Не удалось открыть выбранный файл")
                        val parsed = LrcParser.parse(text)
                        require(parsed.lines.isNotEmpty()) {
                            "В файле не найдены строки с временными метками LRC"
                        }
                        LrcTextStore.write(context, trackKey, text)
                        parsed.lines.map { LrcLineUi(it.timeMs, it.text) }
                    }
                }
                result.onSuccess { imported ->
                    onLinesChanged(imported)
                    status = "Загружено ${imported.size} строк. Нажимай на строку для перемотки."
                }
                result.onFailure {
                    status = it.message ?: "Не удалось прочитать LRC-файл"
                }
                busy = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Синхронизированный текст", style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                trackTitle.ifBlank { "Композиция не выбрана" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                artistName.ifBlank { " " },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Button(
            onClick = { picker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Загрузка…" else "Импортировать файл LRC")
        }
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (lines.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Для этой композиции пока нет синхронизированного текста.\n\nИмпортируй локальный файл .lrc. Он сохранится в закрытом хранилище приложения.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${lines.size} строк", style = MaterialTheme.typography.labelMedium)
                Text(
                    "Нажми на строку для перехода",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                itemsIndexed(
                    items = lines,
                    key = { index, line -> "$index-${line.timeMs}" }
                ) { index, line ->
                    val active = index == activeIndex
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onSeekTo(line.timeMs) },
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        shape = MaterialTheme.shapes.large
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                formatLrcTime(line.timeMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                line.text.ifBlank { "…" },
                                modifier = Modifier.weight(1f),
                                style = if (active) MaterialTheme.typography.titleMedium
                                else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun findActiveLine(lines: List<LrcLineUi>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var low = 0
    var high = lines.lastIndex
    var result = -1
    val position = positionMs.coerceAtLeast(0L)
    while (low <= high) {
        val middle = (low + high) ushr 1
        if (lines[middle].timeMs <= position) {
            result = middle
            low = middle + 1
        } else {
            high = middle - 1
        }
    }
    return result
}

private fun formatLrcTime(timeMs: Long): String {
    val seconds = timeMs.coerceAtLeast(0L) / 1_000L
    return "%d:%02d".format(seconds / 60L, seconds % 60L)
}

private fun readUtf8Limited(input: java.io.InputStream): String {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        require(output.size() + count <= LrcTextStore.MAX_BYTES) {
            "LRC-файл слишком большой (максимум 1 МБ)"
        }
        output.write(buffer, 0, count)
    }
    return String(output.toByteArray(), Charsets.UTF_8)
}

private object LrcTextStore {
    const val MAX_BYTES = 1_048_576

    fun read(context: android.content.Context, trackKey: String): String? {
        val file = fileFor(context, trackKey)
        if (!file.isFile || file.length() > MAX_BYTES) return null
        return file.readText(Charsets.UTF_8)
    }

    fun write(context: android.content.Context, trackKey: String, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "LRC-файл слишком большой (максимум 1 МБ)" }
        val target = fileFor(context, trackKey)
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, "${target.name}.tmp")
        temporary.writeBytes(bytes)
        if (!temporary.renameTo(target)) {
            target.writeBytes(bytes)
            temporary.delete()
        }
    }

    private fun fileFor(context: android.content.Context, trackKey: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trackKey.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
        return File(File(context.filesDir, "lyrics"), "$digest.lrc")
    }
}

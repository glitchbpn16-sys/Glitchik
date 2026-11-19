package com.glitch.jellybridge

import android.Manifest
import android.content.ContentResolver
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.media.MediaMetadataRetriever
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.SecureRandom
import android.util.Base64

@UnstableApi
class MainActivity : ComponentActivity() {
    private var activeTransformer: Transformer? = null
    private var activeTempFile: File? = null
    private var completedExportUri by mutableStateOf<Uri?>(null)
    private var exporting by mutableStateOf(false)
    private var progressPercent by mutableIntStateOf(0)
    private var exportStatus by mutableStateOf("Выбери видео для начала.")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JellyBridgeScreen() }
    }

    override fun onStop() {
        super.onStop()
        if (exporting) {
            activeTransformer?.cancel()
            exporting = false
            exportStatus = "Экспорт остановлен: приложение ушло в фон."
            activeTempFile?.delete()
            activeTempFile = null
            activeTransformer = null
        }
    }

    @Composable
    private fun JellyBridgeScreen() {
        val scope = rememberCoroutineScope()
        val clipboardManager = LocalClipboardManager.current
        var sourceUri by remember { mutableStateOf<Uri?>(null) }
        var destinationUri by remember { mutableStateOf<Uri?>(null) }
        var durationMs by remember { mutableLongStateOf(0L) }
        var startText by remember { mutableStateOf("0") }
        var endText by remember { mutableStateOf("") }
        val mcpEnabled = EditorMcpRuntime.running
        val mcpStarting = EditorMcpRuntime.starting
        val mcpToken = EditorMcpRuntime.token
        val proposalMessageState = remember { mutableStateOf("") }
        var proposalMessage by proposalMessageState

        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                runCatching {
                    EditorMcpService.start(this@MainActivity, EditorMcpRuntime.token)
                }.onFailure {
                    EditorMcpRuntime.starting = false
                    EditorMcpRuntime.token = ""
                    EditorMcpRuntime.status =
                        "Не удалось запустить MCP: " + (it.message ?: "ошибка")
                }
            } else {
                EditorMcpRuntime.starting = false
                EditorMcpRuntime.token = ""
                EditorMcpRuntime.status =
                    "MCP не запущен: нужно разрешить уведомления, чтобы показывать активную службу и кнопку остановки."
            }
        }

        fun startMcpWithVisibleNotification() {
            val token = createToken()
            EditorMcpRuntime.token = token
            EditorMcpRuntime.starting = true
            EditorMcpRuntime.status = "Запуск MCP-сервера…"
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                runCatching {
                    EditorMcpService.start(this@MainActivity, token)
                }.onFailure {
                    EditorMcpRuntime.starting = false
                    EditorMcpRuntime.token = ""
                    EditorMcpRuntime.status =
                        "Не удалось запустить MCP: " + (it.message ?: "ошибка")
                }
            }
        }

        val sourcePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                sourceUri = uri
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                completedExportUri = null
                scope.launch {
                    val (duration, displayName) = withContext(Dispatchers.IO) {
                        readDurationMs(contentResolver, uri) to readDisplayName(uri)
                    }
                    durationMs = duration
                    startText = "0"
                    endText = duration.toString()
                    EditorSession.sourceName = displayName
                    EditorSession.durationMs = duration
                    EditorSession.sourceReady = duration > 0
                    EditorSession.proposal = null
                    exportStatus = if (duration > 0) {
                        "Видео готово. Длительность: " + duration + " ms."
                    } else {
                        "Не удалось прочитать длительность видео."
                    }
                }
            }
        }
        val destinationPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("video/mp4")
        ) { uri ->
            destinationUri = uri
            val source = sourceUri
            val start = startText.toLongOrNull()
            val end = endText.toLongOrNull()
            if (uri != null && source != null && start != null && end != null) {
                startExport(source, uri, start, end)
            } else if (uri != null) {
                exportStatus = "Проверь диапазон обрезки."
            }
        }

        LaunchedEffect(exporting) {
            if (exporting) {
                val holder = ProgressHolder()
                while (exporting) {
                    val transformer = activeTransformer
                    if (transformer != null) {
                        val state = runCatching { transformer.getProgress(holder) }.getOrDefault(Transformer.PROGRESS_STATE_NOT_STARTED)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            progressPercent = holder.progress
                        }
                    }
                    delay(1_000)
                }
            }
        }

        LaunchedEffect(EditorSession.proposal) {
            EditorSession.proposal?.let {
                proposalMessage = "AI предлагает: " + it.startMs + "–" + it.endMs + " ms. " + it.note
            }
        }

        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Jelly Bridge", style = MaterialTheme.typography.headlineMedium)
                        Text("Локальный видеомонтаж • MCP для ИИ-агентов • без фонового сканирования")
                    }
                    item {
                        HorizontalDivider()
                        Text("Проект монтажа", style = MaterialTheme.typography.titleLarge)
                        Button(enabled = !exporting, onClick = { sourcePicker.launch(arrayOf("video/*")) }) {
                            Text("Выбрать видео")
                        }
                        Text(EditorSession.sourceName)
                        Text("Длительность: " + durationMs + " ms")
                        OutlinedTextField(
                            value = startText,
                            onValueChange = { startText = it.filter(Char::isDigit).take(12) },
                            label = { Text("Начало, мс") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = endText,
                            onValueChange = { endText = it.filter(Char::isDigit).take(12) },
                            label = { Text("Конец, мс") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = sourceUri != null && !exporting &&
                                    EditorSession.proposal == null &&
                                    TrimRangeValidator.isValid(
                                        durationMs,
                                        startText.toLongOrNull() ?: -1L,
                                        endText.toLongOrNull() ?: -1L
                                    ),
                                onClick = { destinationPicker.launch("JellyBridge-export.mp4") }
                            ) { Text("Экспортировать копию") }
                            Button(
                                enabled = exporting,
                                onClick = {
                                    activeTransformer?.cancel()
                                    exporting = false
                                    exportStatus = "Экспорт отменён."
                                    activeTempFile?.delete()
                                    activeTempFile = null
                                    activeTransformer = null
                                }
                            ) { Text("Отмена") }
                        }
                        Text(exportStatus)
                        if (completedExportUri != null) {
                            Button(onClick = { shareExport() }) {
                                Text("Передать видео в редактор / приложение")
                            }
                        }
                        if (exporting) {
                            Slider(
                                value = progressPercent.coerceIn(0, 100).toFloat(),
                                onValueChange = {},
                                valueRange = 0f..100f,
                                enabled = false
                            )
                            Text("Экспорт: " + progressPercent + "%")
                        }
                        EditorSession.proposal?.let { proposal ->
                            HorizontalDivider()
                            Text("Предложение ИИ", style = MaterialTheme.typography.titleMedium)
                            Text(proposalMessage)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    startText = proposal.startMs.toString()
                                    endText = proposal.endMs.toString()
                                    EditorSession.proposal = null
                                    proposalMessage = "Предложение принято в редактор. Нажми «Экспортировать копию», чтобы начать."
                                }) { Text("Принять диапазон") }
                                Button(onClick = {
                                    EditorSession.proposal = null
                                    proposalMessage = "Предложение отклонено."
                                }) { Text("Отклонить") }
                            }
                        }
                        Text("Оригинал не перезаписывается: результат сохраняется в новый файл через системный диалог.")
                    }
                    item {
                        HorizontalDivider()
                        Text("MCP Connect для монтажных агентов", style = MaterialTheme.typography.titleLarge)
                        Text("Сервер доступен только на этом телефоне (127.0.0.1). При включении остаётся активным при переключении в Agent Connect; Android показывает постоянное уведомление с кнопкой остановки.")
                        if (!mcpEnabled && !mcpStarting) {
                            Button(onClick = { startMcpWithVisibleNotification() }) {
                                Text("Включить MCP Connect")
                            }
                        } else if (mcpStarting) {
                            Text("Запускается MCP-сервер…")
                        }
                        if (mcpEnabled) {
                            Text("Endpoint: http://127.0.0.1:" + EditorMcpServer.PORT + "/mcp")
                            Text("Bearer token скрыт. Нажми «Скопировать токен» и вставь его в Agent Connect.")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    clipboardManager.setText(AnnotatedString(mcpToken))
                                }) { Text("Скопировать токен") }
                                Button(onClick = { EditorMcpService.stop(this@MainActivity) }) {
                                    Text("Отключить MCP")
                                }
                            }
                        }
                        Text(EditorMcpRuntime.status)
                        Text("Инструменты: get_editor_status (read-only), propose_trim (только предлагает диапазон). Экспорт запускается только вручную в приложении.")
                    }
                    item {
                        HorizontalDivider()
                        Text("Профиль слабого устройства", style = MaterialTheme.typography.titleLarge)
                        Text("В MVP нет фонового декодирования превью или генерации миниатюр. Экспорт — один за раз; прогресс проверяется раз в секунду только во время активного экспорта.")
                        Text("Постоянные wake lock и фоновые очереди не используются. MCP работает только после ручного включения; отдельная служба показывает уведомление и не запускает периодические задачи. При уходе приложения в фон экспорт отменяется.")
                    }
                }
            }
        }
    }

    @UnstableApi
    private fun startExport(source: Uri, destination: Uri, startMs: Long, endMs: Long) {
        if (exporting) return
        if (source == destination) {
            exportStatus = "Нельзя перезаписывать исходный видеофайл. Выбери другое место или имя."
            return
        }
        if (!TrimRangeValidator.isValid(EditorSession.durationMs, startMs, endMs)) {
            exportStatus = "Диапазон обрезки некорректен."
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thermal = getSystemService(PowerManager::class.java).currentThermalStatus
            if (thermal >= PowerManager.THERMAL_STATUS_SEVERE) {
                exportStatus = "Экспорт остановлен: телефон сильно нагрет. Дай ему остыть и повтори."
                return
            }
        }

        val temp = File(cacheDir, "jelly-export-" + System.nanoTime() + ".mp4")
        val clipping = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(startMs)
            .setEndPositionMs(endMs)
            .build()
        val mediaItem = MediaItem.Builder()
            .setUri(source)
            .setClippingConfiguration(clipping)
            .build()
        val editedItem = EditedMediaItem.Builder(mediaItem).build()

        completedExportUri = null
        activeTempFile = temp
        progressPercent = 0
        exportStatus = "Экспорт начат…"
        exporting = true

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                lifecycleScope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val output = contentResolver.openOutputStream(destination, "w")
                                ?: error("Не удалось открыть файл назначения.")
                            output.use { stream ->
                                temp.inputStream().use { input -> input.copyTo(stream) }
                            }
                        }
                    }
                    exporting = false
                    activeTransformer = null
                    temp.delete()
                    activeTempFile = null
                    exportStatus = if (result.isSuccess) {
                        completedExportUri = destination
                        progressPercent = 100
                        "Экспорт завершён. Сохранена новая копия."
                    } else {
                        completedExportUri = null
                        "Экспорт собран, но сохранение не удалось: " +
                            (result.exceptionOrNull()?.message ?: "ошибка записи")
                    }
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                exporting = false
                activeTransformer = null
                temp.delete()
                activeTempFile = null
                completedExportUri = null
                exportStatus = "Ошибка экспорта: " + (exportException.message ?: "неизвестная ошибка")
            }
        }

        runCatching {
            val transformer = Transformer.Builder(this)
                .addListener(listener)
                .build()
            activeTransformer = transformer
            transformer.start(editedItem, temp.absolutePath)
        }.onFailure {
            exporting = false
            activeTransformer = null
            temp.delete()
            activeTempFile = null
            completedExportUri = null
            exportStatus = "Не удалось начать экспорт: " + (it.message ?: "ошибка")
        }
    }

    private fun shareExport() {
        val uri = completedExportUri ?: return
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newUri(
                    contentResolver,
                    "Jelly Bridge export",
                    uri
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "Передать видео"))
        }.onFailure {
            exportStatus = "Не удалось открыть меню передачи: " + (it.message ?: "ошибка")
        }
    }

    private fun readDisplayName(uri: Uri): String {
        val name = contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
        return name?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: "Selected video"
    }

    private suspend fun readDurationMs(resolver: ContentResolver, uri: Uri): Long =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this@MainActivity, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                runCatching { retriever.release() }
            }
        }

    private fun createToken(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
    }
}

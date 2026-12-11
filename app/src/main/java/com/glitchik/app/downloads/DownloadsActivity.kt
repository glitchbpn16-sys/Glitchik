package com.glitchik.app.downloads

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class DownloadRowData(
    val id: Long, val title: String, val description: String,
    val status: Int, val reason: Int, val downloaded: Long, val total: Long
) {
    val active: Boolean get() = status == DownloadManager.STATUS_PENDING ||
        status == DownloadManager.STATUS_RUNNING || status == DownloadManager.STATUS_PAUSED
    val complete: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL
}

@OptIn(ExperimentalMaterial3Api::class)
class DownloadsActivity : ComponentActivity() {
    private val rows = mutableStateOf<List<DownloadRowData>>(emptyList())
    private val busy = mutableStateOf(false)
    private val status = mutableStateOf("Загружаю список задач…")
    private val confirmId = mutableStateOf<Long?>(null)
    private val manager by lazy { getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager }
    private var refreshJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val presetName = getSharedPreferences("glitchik_ui_preferences", MODE_PRIVATE)
            .getString("visual_preset", DesignVisualPreset.MATERIAL3_EXPRESSIVE.name)
        val preset = DesignVisualPreset.entries.firstOrNull { it.name == presetName }
            ?: DesignVisualPreset.MATERIAL3_EXPRESSIVE
        val colors = preset.colors
        val background = Color(colors.backgroundBottom)
        val foreground = Color(colors.text)
        val surface = Color(colors.surfaceStrong)
        val primary = Color(colors.primary)
        val onPrimary = Color(colors.onPrimary)
        val secondary = Color(colors.secondary)
        val muted = Color(colors.muted)
        val scheme = if (background.luminance() >= 0.45f) lightColorScheme(
            primary = primary, onPrimary = onPrimary, secondary = secondary,
            background = background, surface = surface, onSurface = foreground,
            onSurfaceVariant = muted
        ) else darkColorScheme(
            primary = primary, onPrimary = onPrimary, secondary = secondary,
            background = background, surface = surface, onSurface = foreground,
            onSurfaceVariant = muted
        )

        setContent {
            GlitchikMaterialTheme(preset = preset, colorScheme = scheme) {
                DownloadsScreen(
                    rows = rows.value, busy = busy.value, status = status.value,
                    confirmId = confirmId.value, onBack = { finish() },
                    onRefresh = { requestRefresh() }, onOpen = { openFile(it) },
                    onCancelRequest = { confirmId.value = it },
                    onCancelDismiss = { confirmId.value = null },
                    onCancelConfirm = { cancel(it) }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            while (isActive) { refresh(); delay(2_000L) }
        }
    }

    override fun onStop() {
        refreshJob?.cancel()
        refreshJob = null
        super.onStop()
    }

    private fun requestRefresh() {
        lifecycleScope.launch { refresh() }
    }

    private suspend fun refresh() {
        val result = withContext(Dispatchers.IO) {
            val query = DownloadManager.Query().setFilterByStatus(
                DownloadManager.STATUS_PENDING or DownloadManager.STATUS_RUNNING or
                    DownloadManager.STATUS_PAUSED or DownloadManager.STATUS_SUCCESSFUL or
                    DownloadManager.STATUS_FAILED
            )
            val cursor = manager.query(query) ?: return@withContext emptyList()
            cursor.use { c ->
                val id = c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
                val title = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
                val description = c.getColumnIndexOrThrow(DownloadManager.COLUMN_DESCRIPTION)
                val state = c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                val reason = c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                val bytes = c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val total = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                buildList {
                    while (c.moveToNext()) {
                        val desc = c.getString(description).orEmpty()
                        if (!desc.startsWith(APP_MARKER, ignoreCase = true)) continue
                        add(DownloadRowData(
                            id = c.getLong(id),
                            title = c.getString(title).orEmpty().ifBlank { "Медиафайл" },
                            description = desc, status = c.getInt(state), reason = c.getInt(reason),
                            downloaded = c.getLong(bytes).coerceAtLeast(0L), total = c.getLong(total)
                        ))
                    }
                }.sortedByDescending { it.id }
            }
        }
        rows.value = result
        val active = result.count { it.active }
        val finished = result.count { it.complete }
        status.value = if (result.isEmpty()) "Загрузок Glitchik пока нет."
            else active.toString() + " активных · " + finished + " завершённых · " + result.size + " всего"
    }

    private fun openFile(id: Long) {
        val uri = manager.getUriForDownloadedFile(id)
        if (uri == null) { status.value = "Android не вернул адрес готового файла."; return }
        val mime = manager.getMimeTypeForDownloadedFile(id) ?: "application/octet-stream"
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }.onFailure { status.value = "Не найдено приложение для открытия этого типа файла." }
    }

    private fun cancel(id: Long) {
        confirmId.value = null
        val row = rows.value.firstOrNull { it.id == id } ?: return
        if (!row.active) { status.value = "Завершённые загрузки из этого экрана не удаляются."; return }
        lifecycleScope.launch {
            busy.value = true
            try {
                val removed = withContext(Dispatchers.IO) {
                    val cursor = manager.query(DownloadManager.Query().setFilterById(id))
                        ?: return@withContext 0
                    val currentStatus = cursor.use { c ->
                        if (c.moveToFirst()) {
                            c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        } else {
                            -1
                        }
                    }
                    val stillActive = currentStatus == DownloadManager.STATUS_PENDING ||
                        currentStatus == DownloadManager.STATUS_RUNNING ||
                        currentStatus == DownloadManager.STATUS_PAUSED
                    if (stillActive) manager.remove(id) else 0
                }
                refresh()
                status.value = if (removed > 0) "Незавершённая загрузка отменена."
                    else "Задача уже завершена или отсутствует; готовый файл оставлен на месте."
            } catch (error: Exception) {
                status.value = error.message ?: "Не удалось отменить загрузку."
            } finally {
                busy.value = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadsScreen(
    rows: List<DownloadRowData>, busy: Boolean, status: String, confirmId: Long?,
    onBack: () -> Unit, onRefresh: () -> Unit, onOpen: (Long) -> Unit,
    onCancelRequest: (Long) -> Unit, onCancelDismiss: () -> Unit, onCancelConfirm: (Long) -> Unit
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Column {
                Text("Загрузки", fontWeight = FontWeight.Bold)
                Text("Системный DownloadManager", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } },
            navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } },
            actions = { TextButton(onClick = onRefresh, enabled = !busy) { Text("Обновить") } }
        )
    }) { padding ->
        if (rows.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text("Нет загрузок", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onRefresh, enabled = !busy) { Text("Обновить список") }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp)) }
                items(rows, key = { it.id }) { row ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = row.complete) { onOpen(row.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(row.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(statusText(row.status, row.reason),
                                color = if (row.complete) MaterialTheme.colorScheme.primary
                                    else if (row.status == DownloadManager.STATUS_FAILED) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp)
                            val sizeText = if (row.total > 0L) {
                                formatBytes(row.downloaded) + " / " + formatBytes(row.total) +
                                    " · " + ((row.downloaded.toDouble() / row.total.toDouble()) * 100.0).toInt() + "%"
                            } else formatBytes(row.downloaded) + " · размер неизвестен"
                            Text(sizeText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            if (row.active) OutlinedButton(onClick = { onCancelRequest(row.id) },
                                modifier = Modifier.fillMaxWidth()) { Text("Отменить") }
                            else if (row.complete) Text("Нажми на карточку, чтобы открыть файл",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
    val target = rows.firstOrNull { it.id == confirmId }
    if (target != null) AlertDialog(
        onDismissRequest = onCancelDismiss,
        title = { Text("Отменить загрузку?") },
        text = { Text("Будет отменена только эта незавершённая задача. Готовые файлы не затрагиваются.") },
        confirmButton = { TextButton(onClick = { onCancelConfirm(target.id) }) { Text("Отменить") } },
        dismissButton = { TextButton(onClick = onCancelDismiss) { Text("Назад") } }
    )
}

private fun statusText(status: Int, reason: Int): String = when (status) {
    DownloadManager.STATUS_PENDING -> "Ожидает очереди"
    DownloadManager.STATUS_RUNNING -> "Загружается"
    DownloadManager.STATUS_PAUSED -> "Приостановлена · код " + reason
    DownloadManager.STATUS_SUCCESSFUL -> "Готово"
    DownloadManager.STATUS_FAILED -> "Ошибка загрузки · код " + reason
    else -> "Неизвестный статус"
}

private fun formatBytes(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L).toDouble()
    return when {
        value < 1_024.0 -> value.toLong().toString() + " B"
        value < 1_048_576.0 -> String.format(Locale.ROOT, "%.1f KiB", value / 1_024.0)
        else -> String.format(Locale.ROOT, "%.1f MiB", value / 1_048_576.0)
    }
}

private const val APP_MARKER = "Глитчик ·"
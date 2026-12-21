package com.glitchik.app.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Нативный экран чата Glitchik AI.
 * Настоящая потоковая генерация SSE, история на устройстве, типизированные команды.
 * Ответы не имитируются: если модель недоступна, показывается реальная ошибка.
 */
@Composable
fun GlitchikAiScreen(
    modifier: Modifier = Modifier,
    apiKey: String,
    onSaveApiKey: (String) -> Unit,
    onAction: (AssistantAction) -> Unit,
    onPickAudio: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { ChatHistoryStore(context) }
    var history by remember { mutableStateOf(store.load()) }
    var draft by remember { mutableStateOf("") }
    var streaming by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var showKeyDialog by remember { mutableStateOf(false) }
    var pendingActions by remember { mutableStateOf<List<AssistantAction>>(emptyList()) }
    var streamingJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val api = remember { OpenRouterChatApi() }
    val listState = rememberLazyListState()

    fun persist(messages: List<ChatMessage>) {
        history = messages
        store.save(messages)
    }

    fun appendAssistant(text: String, createdAt: Long = System.currentTimeMillis()) {
        persist(history + ChatMessage(ChatRoles.ASSISTANT, text, createdAt))
    }

    fun stopStreaming() {
        streamingJob?.cancel()
        streamingJob = null
        streaming = false
        status = ""
    }

    fun send(preset: String? = null) {
        val question = (preset ?: draft).trim()
        if (question.isEmpty() || streaming) return
        if (apiKey.isBlank()) {
            showKeyDialog = true
            return
        }
        if (preset == null) draft = ""
        val withUser = history + ChatMessage(ChatRoles.USER, question)
        persist(withUser)
        streaming = true
        status = "Глитчик думает…"
        pendingActions = emptyList()

        val request = listOf(ChatMessage(ChatRoles.SYSTEM, GLITCHIK_SYSTEM_PROMPT)) + withUser
        var accumulator = StringBuilder()

        streamingJob = scope.launch {
            try {
                api.streamChat(apiKey, request).collect { delta ->
                    accumulator.append(delta)
                    val snapshot = accumulator.toString()
                    persist(withUser + ChatMessage(ChatRoles.ASSISTANT, snapshot))
                }
                val answer = accumulator.toString().trim()
                if (answer.isEmpty()) {
                    appendAssistant(
                        "Модель вернула пустой ответ. Попробуй переформулировать запрос " +
                            "или выбрать другую доступную модель."
                    )
                }
                pendingActions = ActionRegistry.parse(question).filter { it !is AssistantAction.Unknown }
                status = ""
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                appendAssistant(
                    "Не удалось получить ответ: ${error.message ?: "неизвестная ошибка сети"}"
                )
                status = ""
            } finally {
                streaming = false
                streamingJob = null
            }
        }
    }

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.animateScrollToItem(history.size - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Psychology,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Glitchik AI", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (apiKey.isBlank()) "Нужен личный API-ключ OpenRouter"
                    else "Модель: ${OpenRouterChatApi.DEFAULT_MODEL}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { showKeyDialog = true }) {
                Icon(Icons.Filled.Settings, contentDescription = "Настройки Glitchik AI")
            }
        }

        if (apiKey.isBlank() && !showKeyDialog) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Ключ не задан", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Введи личный API-ключ OpenRouter. Общий ключ не хранится в APK и не передаётся третьим лицам.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { showKeyDialog = true }) { Text("Добавить ключ") }
                }
            }
        }

        if (pendingActions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pendingActions.take(2).forEach { action ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        onClick = { onAction(action) }
                    ) {
                        Text(
                            ActionRegistry.describe(action),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (history.isEmpty()) {
                item {
                    Text(
                        "Спроси Глитчика о музыке, оформлении или попроси что-нибудь изменить в приложении.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                }
            }
            itemsIndexed(history) { _, message ->
                val fromUser = message.role == ChatRoles.USER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (fromUser) 18.dp else 4.dp,
                            bottomEnd = if (fromUser) 4.dp else 18.dp
                        ),
                        color = if (fromUser) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        }
                    ) {
                        Text(
                            message.content,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = if (fromUser) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (streaming) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(status, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1_000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Сообщение Глитчику") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            Spacer(Modifier.width(8.dp))
            if (streaming) {
                IconButton(onClick = { stopStreaming() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Остановить ответ")
                }
            } else {
                IconButton(onClick = { send() }, enabled = draft.isNotBlank()) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Отправить",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { send("Включи случайную музыку") }, enabled = !streaming) {
                Text("Включи музыку", fontSize = 12.sp)
            }
            Button(onClick = { send("Сделай Глитчика пиксельным") }, enabled = !streaming) {
                Text("Пиксельный Глитчик", fontSize = 12.sp)
            }
            IconButton(onClick = onPickAudio) {
                Icon(
                    Icons.Filled.KeyboardVoice,
                    contentDescription = "Добавить аудиофайлы",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showKeyDialog) {
        var keyInput by remember { mutableStateOf(apiKey) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("API-ключ OpenRouter") },
            text = {
                Column {
                    Text(
                        "Ключ хранится только на этом устройстве и не передаётся никуда, кроме OpenRouter.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it.trim() },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("sk-or-…") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveApiKey(keyInput)
                        showKeyDialog = false
                    },
                    enabled = keyInput.isNotBlank()
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text("Отмена") }
            }
        )
    }
}

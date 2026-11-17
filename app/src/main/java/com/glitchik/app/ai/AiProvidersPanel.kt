package com.glitchik.app.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation

/**
 * Provider-agnostic AI connection panel. It stores user-provided credentials
 * encrypted and performs an explicit test request only when the user taps Test.
 */
@Composable
fun AiProvidersPanel() {
    val context = LocalContext.current
    val store = remember(context) { AiProviderStore(context) }
    val saved = remember(store) { store.load() }
    var selected by remember {
        mutableStateOf(
            AiProviderCatalog.presets.firstOrNull { preset ->
                preset.protocol == saved?.protocol && preset.name == saved?.name
            } ?: AiProviderCatalog.presets.first()
        )
    }
    var name by remember { mutableStateOf(saved?.name ?: selected.name) }
    var baseUrl by remember { mutableStateOf(saved?.baseUrl ?: selected.baseUrl) }
    var model by remember { mutableStateOf(saved?.model ?: selected.model) }
    var apiKey by remember { mutableStateOf(saved?.apiKey.orEmpty()) }
    var menuExpanded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (saved == null) "AI-провайдер не настроен" else "Сохранено: ${saved.name} · ${saved.model}") }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text("AI HUB · Подключение моделей", style = MaterialTheme.typography.titleLarge)
        Text(
            "Подключай облачные и локальные модели. Поддерживаются OpenAI-compatible API, Anthropic Messages API и Google Gemini API. Для неизвестного сервиса выбери совместимый протокол и укажи его endpoint, модель и собственный ключ.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = { menuExpanded = true }) {
            Text("Провайдер: ${selected.name} ▾")
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            AiProviderCatalog.presets.forEach { preset ->
                DropdownMenuItem(
                    text = { Text(preset.name) },
                    onClick = {
                        selected = preset
                        name = preset.name
                        baseUrl = preset.baseUrl
                        model = preset.model
                        apiKey = ""
                        menuExpanded = false
                    }
                )
            }
        }
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Название подключения") }
        )
        OutlinedTextField(
            value = baseUrl, onValueChange = { baseUrl = it.trim() },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("API Base URL / Endpoint") }
        )
        OutlinedTextField(
            value = model, onValueChange = { model = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("ID модели") }
        )
        OutlinedTextField(
            value = apiKey, onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            label = { Text("API key (хранится зашифрованно)") }
        )
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 6,
            label = { Text("Сообщение выбранной модели") }
        )
        if (answer.isNotBlank()) {
            Text(answer, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !busy && prompt.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank(),
                onClick = {
                    val config = AiProviderConfig(name.trim(), baseUrl.trim(), model.trim(), apiKey, selected.protocol)
                    val message = prompt.trim()
                    busy = true
                    status = "Модель отвечает…"
                    Thread {
                        val result = runCatching { AiProviderClient(config).complete(message) }
                        android.os.Handler(context.mainLooper).post {
                            busy = false
                            result.onSuccess { answer = it }
                            status = result.fold({ "Ответ получен" }, { "Ошибка: ${it.message ?: "неизвестная ошибка"}" })
                        }
                    }.apply { isDaemon = true; start() }
                }
            ) { Text(if (busy) "Обработка…" else "Отправить модели") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !busy && name.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank(),
                onClick = {
                    val config = AiProviderConfig(name.trim(), baseUrl.trim(), model.trim(), apiKey, selected.protocol)
                    runCatching { store.save(config) }
                        .onSuccess { status = "Подключение сохранено на устройстве"; }
                        .onFailure { status = it.message ?: "Не удалось сохранить подключение" }
                }
            ) { Text("Сохранить") }
            Button(
                enabled = !busy && baseUrl.isNotBlank() && model.isNotBlank(),
                onClick = {
                    val config = AiProviderConfig(name.trim(), baseUrl.trim(), model.trim(), apiKey, selected.protocol)
                    busy = true
                    status = "Проверяю подключение…"
                    Thread {
                        val result = runCatching {
                            AiProviderClient(config).complete("Ответь одним коротким предложением: соединение с Глитчиком работает.")
                        }
                        android.os.Handler(context.mainLooper).post {
                            busy = false
                            status = result.fold(
                                { "Успешно: ${it.take(220)}" },
                                { "Ошибка: ${it.message ?: "неизвестная ошибка"}" }
                            )
                        }
                    }.start()
                }
            ) { Text(if (busy) "Проверка…" else "Проверить") }
            TextButton(
                enabled = !busy,
                onClick = {
                    store.clear()
                    apiKey = ""
                    status = "Сохранённые данные подключения удалены"
                }
            ) { Text("Удалить") }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Ключи не встроены в APK и не загружаются из чужих репозиториев. Пользователь вводит свой ключ от выбранного провайдера. Доступность, цены, лимиты и поддерживаемые модели определяет сам провайдер. Для локальных серверов используй localhost; удалённые адреса должны работать по HTTPS.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

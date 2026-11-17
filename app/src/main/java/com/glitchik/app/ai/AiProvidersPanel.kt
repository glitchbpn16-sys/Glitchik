package com.glitchik.app.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Provider-agnostic AI connection panel.
 *
 * The caller may share the store and receive changes so other tools use the
 * exact same active configuration. Secrets remain inside AiProviderStore.
 */
@Composable
fun AiProvidersPanel(
    store: AiProviderStore? = null,
    initialConfig: AiProviderConfig? = null,
    onConfigChanged: (AiProviderConfig?) -> Unit = {}
) {
    val context = LocalContext.current
    val providerStore = remember(context, store) {
        store ?: AiProviderStore(context.applicationContext)
    }
    val scope = rememberCoroutineScope()
    val storedConfig = remember(providerStore) {
        runCatching { providerStore.load() }.getOrNull()
    }
    val initial = initialConfig ?: storedConfig
    val matchingPreset = remember(initial) {
        initial?.let { config ->
            AiProviderCatalog.presets.firstOrNull {
                it.name == config.name && it.protocol == config.protocol
            } ?: AiProviderPreset(
                name = config.name,
                baseUrl = config.baseUrl,
                model = config.model,
                protocol = config.protocol,
                needsKey = config.apiKey.isNotBlank()
            )
        }
    }
    var selected by remember(providerStore) {
        mutableStateOf(
            matchingPreset ?: AiProviderCatalog.presets.first()
        )
    }
    var name by remember(providerStore) { mutableStateOf(initial?.name ?: selected.name) }
    var baseUrl by remember(providerStore) { mutableStateOf(initial?.baseUrl ?: selected.baseUrl) }
    var model by remember(providerStore) { mutableStateOf(initial?.model ?: selected.model) }
    var apiKey by remember(providerStore) { mutableStateOf(initial?.apiKey.orEmpty()) }
    var menuExpanded by remember { mutableStateOf(false) }
    var status by remember(providerStore) {
        mutableStateOf(
            if (initial == null) "AI-провайдер не настроен"
            else "Сохранено: ${initial.name} · ${initial.model}"
        )
    }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    // A parent may refresh the shared config after another panel saves or clears it.
    LaunchedEffect(initialConfig) {
        initialConfig?.let { config ->
            val preset = AiProviderCatalog.presets.firstOrNull {
                it.name == config.name && it.protocol == config.protocol
            } ?: AiProviderPreset(
                config.name,
                config.baseUrl,
                config.model,
                config.protocol,
                config.apiKey.isNotBlank()
            )
            selected = preset
            name = config.name
            baseUrl = config.baseUrl
            model = config.model
            apiKey = config.apiKey
            status = "Подключение: ${config.name} · ${config.model}"
        }
    }

    fun buildConfig(): AiProviderConfig = AiProviderConfig(
        name = name.trim(),
        baseUrl = baseUrl.trim(),
        model = model.trim(),
        apiKey = apiKey,
        protocol = selected.protocol
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text("AI HUB · Подключение моделей", style = MaterialTheme.typography.titleLarge)
        Text(
            "Подключай облачные и локальные модели. Поддерживаются OpenAI-compatible API, Anthropic Messages API и Google Gemini API. Для неизвестного сервиса укажи совместимый протокол, endpoint, модель и собственный ключ.",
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
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Название подключения") }
        )
        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("API Base URL / Endpoint") }
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("ID модели") }
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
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
        Button(
            enabled = !busy && prompt.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val config = buildConfig()
                val message = prompt.trim()
                scope.launch {
                    busy = true
                    status = "Модель отвечает…"
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            AiProviderClient(config).complete(message)
                        }
                    }
                    result.onSuccess { answer = it }
                    status = result.fold(
                        { "Ответ получен" },
                        { "Ошибка: ${it.message ?: "неизвестная ошибка"}" }
                    )
                    busy = false
                }
            }
        ) { Text(if (busy) "Обработка…" else "Отправить модели") }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !busy && name.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank(),
                modifier = Modifier.weight(1f),
                onClick = {
                    val config = buildConfig()
                    scope.launch {
                        busy = true
                        status = "Сохраняю подключение…"
                        val result = runCatching {
                            withContext(Dispatchers.IO) { providerStore.save(config) }
                        }
                        result.onSuccess {
                            onConfigChanged(config)
                            status = "Подключение сохранено на устройстве"
                        }
                        result.onFailure {
                            status = it.message ?: "Не удалось сохранить подключение"
                        }
                        busy = false
                    }
                }
            ) { Text("Сохранить") }
            Button(
                enabled = !busy && baseUrl.isNotBlank() && model.isNotBlank(),
                modifier = Modifier.weight(1f),
                onClick = {
                    val config = buildConfig()
                    scope.launch {
                        busy = true
                        status = "Проверяю подключение…"
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                AiProviderClient(config).complete(
                                    "Ответь одним коротким предложением: соединение с Глитчиком работает."
                                )
                            }
                        }
                        status = result.fold(
                            { "Успешно: ${it.take(220)}" },
                            { "Ошибка: ${it.message ?: "неизвестная ошибка"}" }
                        )
                        busy = false
                    }
                }
            ) { Text(if (busy) "Проверка…" else "Проверить") }
        }

        TextButton(
            enabled = !busy,
            onClick = {
                scope.launch {
                    busy = true
                    val result = runCatching {
                        withContext(Dispatchers.IO) { providerStore.clear() }
                    }
                    result.onSuccess {
                        name = selected.name
                        baseUrl = selected.baseUrl
                        model = selected.model
                        apiKey = ""
                        answer = ""
                        onConfigChanged(null)
                        status = "Сохранённые данные подключения удалены"
                    }
                    result.onFailure {
                        status = it.message ?: "Не удалось удалить подключение"
                    }
                    busy = false
                }
            }
        ) { Text("Удалить сохранённое подключение") }

        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Ключи не встроены в APK и не загружаются из чужих репозиториев. Вводи собственный ключ. Цены, лимиты и список моделей определяет провайдер. Удалённые адреса должны работать по HTTPS; для локальных моделей используй loopback-адрес.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

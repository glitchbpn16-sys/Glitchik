package com.glitchik.app.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
 * The caller may share the encrypted store and receive the active config.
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

    var storedConfig by remember(providerStore) { mutableStateOf<AiProviderConfig?>(null) }
    var loading by remember(providerStore) { mutableStateOf(true) }
    LaunchedEffect(providerStore) {
        storedConfig = withContext(Dispatchers.IO) {
            runCatching { providerStore.load() }.getOrNull()
        }
        loading = false
        if (initialConfig == null) onConfigChanged(storedConfig)
    }

    val activeInitial = initialConfig ?: storedConfig
    var selected by remember(providerStore) {
        mutableStateOf(AiProviderCatalog.presets.first())
    }
    var name by remember(providerStore) { mutableStateOf(AiProviderCatalog.presets.first().name) }
    var baseUrl by remember(providerStore) { mutableStateOf(AiProviderCatalog.presets.first().baseUrl) }
    var model by remember(providerStore) { mutableStateOf(AiProviderCatalog.presets.first().model) }
    var apiKey by remember(providerStore) { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var discoveredModels by remember(providerStore) { mutableStateOf<List<String>>(emptyList()) }
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var status by remember(providerStore) { mutableStateOf("Загрузка конфигурации AI…") }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(activeInitial, loading) {
        if (activeInitial != null) {
            val preset = AiProviderCatalog.presets.firstOrNull {
                it.name == activeInitial.name && it.protocol == activeInitial.protocol
            } ?: AiProviderPreset(
                name = activeInitial.name,
                baseUrl = activeInitial.baseUrl,
                model = activeInitial.model,
                protocol = activeInitial.protocol,
                needsKey = activeInitial.apiKey.isNotBlank()
            )
            selected = preset
            name = activeInitial.name
            baseUrl = activeInitial.baseUrl
            model = activeInitial.model
            apiKey = activeInitial.apiKey
            status = "Подключено: ${activeInitial.name} · ${activeInitial.model}"
        } else if (!loading) {
            selected = AiProviderCatalog.presets.first()
            name = selected.name
            baseUrl = selected.baseUrl
            model = selected.model
            apiKey = ""
            status = "AI-провайдер не настроен"
        }
    }

    fun buildConfig() = AiProviderConfig(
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
            "Подключай облачные и локальные модели. Поддерживаются OpenAI Responses API, OpenAI-compatible Chat Completions, Anthropic Messages API и Google Gemini API. Для неизвестного сервиса укажи совместимый протокол, endpoint, модель и собственный ключ.",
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
                        discoveredModels = emptyList()
                        modelMenuExpanded = false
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
            onValueChange = {
                baseUrl = it
                discoveredModels = emptyList()
                modelMenuExpanded = false
            },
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

        Box(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                enabled = !busy && baseUrl.isNotBlank() &&
                    (!selected.needsKey || apiKey.isNotBlank()),
                onClick = {
                    val config = buildConfig()
                    scope.launch {
                        busy = true
                        status = "Запрашиваю список моделей у провайдера…"
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                AiProviderClient(config).listModels()
                            }
                        }
                        result.onSuccess { models ->
                            discoveredModels = models
                            modelMenuExpanded = models.isNotEmpty()
                            status = if (models.isEmpty()) {
                                "Провайдер не вернул доступные модели. Введи ID вручную."
                            } else {
                                "Найдено моделей: ${models.size}"
                            }
                        }
                        result.onFailure {
                            status = "Не удалось загрузить модели: ${it.message ?: "ошибка API"}. Можно ввести ID вручную."
                        }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Загрузить доступные модели")
            }
            DropdownMenu(
                expanded = modelMenuExpanded,
                onDismissRequest = { modelMenuExpanded = false }
            ) {
                discoveredModels.forEach { modelId ->
                    DropdownMenuItem(
                        text = { Text(modelId) },
                        onClick = {
                            model = modelId
                            modelMenuExpanded = false
                        }
                    )
                }
            }
        }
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
            enabled = !busy && prompt.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank() &&
                (!selected.needsKey || apiKey.isNotBlank()),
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
                enabled = !busy && name.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank() &&
                    (!selected.needsKey || apiKey.isNotBlank()),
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
                            storedConfig = config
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
                enabled = !busy && baseUrl.isNotBlank() && model.isNotBlank() &&
                    (!selected.needsKey || apiKey.isNotBlank()),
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
                        storedConfig = null
                        onConfigChanged(null)
                        answer = ""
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

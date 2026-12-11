package com.glitchik.app.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glitchik.app.DesignVisualPreset
import com.glitchik.app.ui.GlitchikMaterialTheme
import kotlinx.coroutines.launch

class AiHubActivity : ComponentActivity() {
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
                AiHubScreen(
                    store = AiProviderStore(applicationContext),
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiHubScreen(
    store: AiProviderStore,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val saved = remember(store) { store.load() }
    val initialPreset = AiProviderCatalog.presets.firstOrNull {
        it.name == saved?.name || it.id == saved?.name
    } ?: AiProviderCatalog.presets.first()

    var selectedPreset by remember { mutableStateOf(initialPreset) }
    var protocol by remember { mutableStateOf(saved?.protocol ?: initialPreset.protocol) }
    var providerName by remember { mutableStateOf(saved?.name ?: initialPreset.name) }
    var baseUrl by remember { mutableStateOf(saved?.baseUrl ?: initialPreset.baseUrl) }
    var model by remember { mutableStateOf(saved?.model.orEmpty()) }
    var apiKey by remember { mutableStateOf(saved?.apiKey.orEmpty()) }
    var systemPrompt by remember {
        mutableStateOf(AiProviderClient.DEFAULT_SYSTEM_PROMPT)
    }
    var prompt by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(emptyList<AiChatMessage>()) }
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var revealKey by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf(
            if (saved == null) "Подключение не настроено. Выбери провайдера и введи свои параметры."
            else "Загружено зашифрованное подключение: " + saved.name
        )
    }
    var confirmDelete by remember { mutableStateOf(false) }

    fun currentConfig(): AiProviderConfig = AiProviderConfig(
        name = providerName.trim(),
        baseUrl = AiEndpointPolicy.normalizeBaseUrl(baseUrl),
        model = model.trim(),
        apiKey = apiKey,
        protocol = protocol
    )

    fun saveConfig(): AiProviderConfig? {
        return runCatching {
            currentConfig().also(store::save)
        }.onSuccess {
            status = "Подключение сохранено в Android Keystore."
        }.onFailure {
            status = it.message ?: "Не удалось сохранить подключение."
        }.getOrNull()
    }

    fun runRequest(testOnly: Boolean) {
        if (busy) return
        val config = runCatching { currentConfig() }.getOrElse {
            status = it.message ?: "Проверь настройки подключения."
            return
        }
        if (config.model.isBlank()) {
            status = "Укажи ID модели, который поддерживает выбранный провайдер."
            return
        }

        val userText = if (testOnly) {
            "Ответь одним коротким словом: OK"
        } else {
            prompt.trim()
        }
        if (userText.isBlank()) return

        val outgoing = if (testOnly) {
            listOf(AiChatMessage(role = "user", content = userText))
        } else {
            (messages + AiChatMessage(role = "user", content = userText)).takeLast(40)
        }

        if (!testOnly) {
            messages = outgoing
            prompt = ""
        }
        busy = true
        status = if (testOnly) "Проверяю API…" else "Модель генерирует ответ…"

        scope.launch {
            try {
                val answer = AiProviderClient(config).complete(outgoing, systemPrompt)
                if (testOnly) {
                    status = "API отвечает: " + answer.take(180)
                } else {
                    messages = (outgoing + AiChatMessage(role = "assistant", content = answer)).takeLast(40)
                    status = "Ответ получен."
                }
            } catch (error: Exception) {
                status = "Ошибка: " + (error.message ?: "неизвестная ошибка")
            } finally {
                busy = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Glitchik AI", fontWeight = FontWeight.Bold)
                        Text(
                            "AI HUB · подключение моделей",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Назад") }
                },
                actions = {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            messages = emptyList()
                            status = "Начат новый диалог."
                        }
                    ) { Text("Новый чат") }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Один интерфейс для облачных и локальных моделей. Укажи собственный API key: ключи не встроены в APK и хранятся зашифрованно на устройстве.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text("Провайдер", fontWeight = FontWeight.Bold)
                        Box {
                            OutlinedButton(
                                onClick = { providerMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(providerName.ifBlank { "Выбрать провайдера" })
                            }
                            DropdownMenu(
                                expanded = providerMenuExpanded,
                                onDismissRequest = { providerMenuExpanded = false }
                            ) {
                                AiProviderCatalog.presets.forEach { presetOption ->
                                    DropdownMenuItem(
                                        text = { Text(presetOption.name) },
                                        onClick = {
                                            selectedPreset = presetOption
                                            providerName = presetOption.name
                                            baseUrl = presetOption.baseUrl
                                            model = presetOption.defaultModel
                                            apiKey = ""
                                            protocol = presetOption.protocol
                                            providerMenuExpanded = false
                                            status = "Настрой провайдера и сохрани подключение."
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = providerName,
                            onValueChange = { providerName = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Название подключения") }
                        )
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it.trim() },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            label = { Text("API Base URL") },
                            placeholder = { Text("https://…") }
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it.trim() },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("ID модели") },
                            placeholder = { Text("Укажи модель из каталога провайдера") }
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (revealKey) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            label = { Text("API key") },
                            trailingIcon = {
                                TextButton(onClick = { revealKey = !revealKey }) {
                                    Text(if (revealKey) "Скрыть" else "Показать")
                                }
                            }
                        )
                        OutlinedTextField(
                            value = systemPrompt,
                            onValueChange = { systemPrompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 5,
                            label = { Text("Системная инструкция") }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { saveConfig() },
                                enabled = !busy && providerName.isNotBlank() && model.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Сохранить")
                            }
                            OutlinedButton(
                                onClick = { runRequest(testOnly = true) },
                                enabled = !busy && model.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (busy) "Ожидание…" else "Проверить API")
                            }
                        }
                        TextButton(
                            enabled = !busy,
                            onClick = { confirmDelete = true }
                        ) {
                            Text("Удалить сохранённое подключение")
                        }
                        Text(
                            status,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Диалог",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${messages.size}/40",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }

            if (messages.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            "Сообщения появятся здесь. Настрой API, затем отправь запрос модели.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            itemsIndexed(
                items = messages,
                key = { index, message -> "$index-\${message.role}" }
            ) { _, message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = if (message.role == "user") {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = if (message.role == "assistant") 1.dp else 0.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            if (message.role == "user") "Вы" else providerName,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            message.content,
                            color = if (message.role == "user") {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 6,
                            enabled = !busy,
                            label = { Text("Сообщение модели") },
                            placeholder = { Text("Напиши запрос…") }
                        )
                        Button(
                            onClick = { runRequest(testOnly = false) },
                            enabled = !busy && prompt.isNotBlank() && model.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Обработка…" else "Отправить")
                        }
                    }
                }
            }

            item {
                Text(
                    "Протоколы: OpenAI-compatible, Anthropic Messages и Gemini generateContent. Локальные HTTP endpoint разрешены только на localhost/127.0.0.1; удалённые серверы обязаны использовать HTTPS. Бесплатные лимиты, модели и цены устанавливает сам провайдер.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить подключение?") },
            text = { Text("Зашифрованные настройки и API key будут удалены с этого устройства.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.clear()
                        apiKey = ""
                        confirmDelete = false
                        status = "Сохранённое подключение удалено."
                    }
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }
}

package com.glitch.agentconnect

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import rikka.shizuku.Shizuku
import java.security.SecureRandom
import android.util.Base64

class MainActivity : ComponentActivity() {
    private val requestCode = 7462
    private val mcpConnection = McpConnection()
    private lateinit var secrets: SecureSecretStore
    private lateinit var localMcpServer: AgentConnectMcpServer
    private var shizukuState by mutableStateOf("Проверка не выполнялась")
    private var localMcpActive by mutableStateOf(false)
    private var localMcpToken by mutableStateOf("")
    private var preserveMcpForSpeech = false

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == requestCode) {
            runOnUiThread {
                shizukuState = if (result == PackageManager.PERMISSION_GRANTED) {
                    "Разрешение Shizuku выдано. Доступ ограничен полномочиями ADB/root."
                } else {
                    "Разрешение Shizuku не выдано."
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        secrets = SecureSecretStore(this)
        localMcpServer = AgentConnectMcpServer(this)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        setContent { AgentConnectScreen() }
    }

    override fun onStop() {
        super.onStop()
        // Android's one-shot speech recognizer is an external Activity. Keep
        // the user-approved MCP session alive only for that short round trip.
        if (!preserveMcpForSpeech) {
            lifecycleScope.launch { mcpConnection.disconnect() }
            localMcpServer.stop()
            localMcpActive = false
            localMcpToken = ""
            AgentDeviceSession.pendingSettings = null
            AgentDeviceSession.pendingLaunch = null
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        localMcpServer.stop()
        super.onDestroy()
    }

    private fun refreshShizuku() {
        shizukuState = runCatching {
            if (!Shizuku.pingBinder()) {
                "Shizuku не запущен."
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                val uid = Shizuku.getUid()
                val identity = if (uid == 0) "root" else "ADB/shell"
                "Подключён: UID " + uid + " (" + identity + "). Возможности зависят от Android."
            } else {
                "Shizuku запущен, но разрешение этому приложению не выдано."
            }
        }.getOrElse { "Shizuku недоступен: " + (it.message ?: "ошибка проверки") }
    }

    @Composable
    private fun AgentConnectScreen() {
        val scope = rememberCoroutineScope()
        val clipboardManager = LocalClipboardManager.current
        val uriHandler = LocalUriHandler.current
        var endpoint by remember { mutableStateOf("http://127.0.0.1:8765/mcp") }
        var token by remember { mutableStateOf("") }
        var providerName by remember { mutableStateOf("Custom OpenAI-compatible") }
        var providerProtocol by remember { mutableStateOf("openai-compatible") }
        var providerUrl by remember { mutableStateOf("http://127.0.0.1:11434/v1") }
        var model by remember { mutableStateOf("local-model") }
        var apiKey by remember { mutableStateOf("") }
        var providerPrompt by remember { mutableStateOf("Привет. Кратко представься.") }
        var providerResult by remember { mutableStateOf("") }
        var providerBusy by remember { mutableStateOf(false) }
        var providerProfileId by remember { mutableStateOf("openrouter-free") }
        var providerMenuExpanded by remember { mutableStateOf(false) }
        var availableModels by remember { mutableStateOf<List<String>>(emptyList()) }
        var pendingAgentProposal by remember { mutableStateOf<ProviderToolProposal?>(null) }
        var agentToolApproved by remember { mutableStateOf(false) }
        var agentAnswer by remember { mutableStateOf("") }
        var agentBusy by remember { mutableStateOf(false) }
        var openCodeUrl by remember { mutableStateOf("") }
        var openCodeUsername by remember { mutableStateOf("opencode") }
        var openCodePassword by remember { mutableStateOf("") }
        var openCodeTask by remember { mutableStateOf("") }
        var openCodeSessionId by remember { mutableStateOf("") }
        var openCodeStatus by remember { mutableStateOf("OpenCode не подключён") }
        var openCodeMessages by remember { mutableStateOf("") }
        var openCodeBusy by remember { mutableStateOf(false) }
        var selectedTool by remember { mutableStateOf("") }
        var arguments by remember { mutableStateOf("{}") }
        var remoteToolApproved by remember { mutableStateOf(false) }
        var connectionState by remember { mutableStateOf("Не подключено") }
        var resultText by remember { mutableStateOf("") }
        var report by remember { mutableStateOf<DeviceReport?>(null) }
        var busy by remember { mutableStateOf(false) }
        val tools = remember { mutableStateListOf<McpToolInfo>() }
        fun clearAgentProposal() {
            pendingAgentProposal = null
            agentToolApproved = false
            remoteToolApproved = false
            agentAnswer = ""
            // Any change to the prompt/provider invalidates proposals created
            // by the previous request, including a pending device-side launch.
            AgentDeviceSession.pendingSettings = null
            AgentDeviceSession.pendingLaunch = null
        }

        val speechRecognitionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { speechResult ->
            preserveMcpForSpeech = false
            if (speechResult.resultCode == Activity.RESULT_OK) {
                val recognized = speechResult.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    ?.trim()
                if (!recognized.isNullOrBlank()) {
                    providerPrompt = recognized.take(8_000)
                    clearAgentProposal()
                    if (
                        providerProtocol.lowercase() in setOf("openai-responses", "openai-compatible", "anthropic", "gemini", "yandex-ai-studio") &&
                        tools.isNotEmpty() &&
                        mcpConnection.isConnected &&
                        !agentBusy &&
                        !busy
                    ) {
                        agentBusy = true
                        resultText = "Голосовой запрос распознан. Помощник анализирует доступные инструменты…"
                        scope.launch {
                            try {
                                val result = ProviderClient().requestMcpTool(
                                    providerProtocol, providerUrl, model, apiKey, providerPrompt, tools.toList()
                                )
                                pendingAgentProposal = result.proposal
                                agentAnswer = result.text.orEmpty()
                                if (result.proposal != null) {
                                    agentAnswer = "Помощник предложил действие. Проверь цель и аргументы; без твоего подтверждения ничего не запускается."
                                }
                            } catch (error: Throwable) {
                                agentAnswer = "Не удалось обработать голосовой запрос: " +
                                    (error.message ?: "ошибка провайдера")
                            } finally {
                                agentBusy = false
                            }
                        }
                    } else {
                        resultText = "Запрос распознан и помещён в поле. Подключи MCP и выбери поддерживаемый протокол, либо отправь текстовый запрос."
                    }
                }
            }
        }
        val microphonePermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                val voiceIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажи команду или вопрос")
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }
                preserveMcpForSpeech = true
                runCatching { speechRecognitionLauncher.launch(voiceIntent) }
                    .onFailure {
                        preserveMcpForSpeech = false
                        resultText = "Голосовой ввод недоступен: " + (it.message ?: "ошибка")
                    }
            } else {
                resultText = "Разрешение микрофона не выдано. Можно продолжить вводить запрос текстом."
            }
        }


        fun profileAlias(id: String, field: String): String = "ai_${id}_${field}"

        fun loadProviderProfile(id: String, preset: ProviderPreset? = ProviderPresetCatalog.find(id)) {
            val safeId = id.takeIf { it.matches(Regex("[a-zA-Z0-9_.-]{1,32}")) } ?: "custom"
            providerProfileId = safeId
            providerName = secrets.read(profileAlias(safeId, "name")) ?: preset?.name ?: "Custom endpoint"
            providerProtocol = secrets.read(profileAlias(safeId, "protocol")) ?: preset?.protocol ?: "openai-compatible"
            providerUrl = secrets.read(profileAlias(safeId, "url")) ?: preset?.baseUrl ?: "https://"
            model = secrets.read(profileAlias(safeId, "model")) ?: preset?.model.orEmpty()
            apiKey = secrets.read(profileAlias(safeId, "key")) ?: ""
            availableModels = emptyList()
            clearAgentProposal()
        }

        fun saveProviderProfile() {
            val safeId = providerProfileId.takeIf { it.matches(Regex("[a-zA-Z0-9_.-]{1,32}")) } ?: "custom"
            providerProfileId = safeId
            secrets.save(profileAlias(safeId, "name"), providerName.take(64))
            secrets.save(profileAlias(safeId, "protocol"), providerProtocol.trim().lowercase().take(40))
            secrets.save(profileAlias(safeId, "url"), providerUrl.trim().take(512))
            secrets.save(profileAlias(safeId, "model"), model.trim().take(160))
            secrets.save(profileAlias(safeId, "key"), apiKey)
            secrets.save("active_ai_profile_id", safeId)

            // Keep legacy fields current for downgrade compatibility.
            secrets.save("provider_name", providerName.take(64))
            secrets.save("provider_protocol", providerProtocol.trim().lowercase().take(40))
            secrets.save("provider_url", providerUrl.trim().take(512))
            secrets.save("provider_model", model.trim().take(160))
            secrets.save("provider_key", apiKey)
        }

        LaunchedEffect(Unit) {
            val activeProfile = secrets.read("active_ai_profile_id")
            if (!activeProfile.isNullOrBlank()) {
                loadProviderProfile(activeProfile)
            } else {
                // Migrate the original single-provider settings without deleting them.
                val legacyProtocol = secrets.read("provider_protocol")
                if (legacyProtocol != null) {
                    providerProfileId = "custom"
                    providerName = secrets.read("provider_name") ?: "Migrated provider"
                    providerProtocol = legacyProtocol
                    providerUrl = secrets.read("provider_url") ?: ""
                    model = secrets.read("provider_model") ?: ""
                    apiKey = secrets.read("provider_key") ?: ""
                    saveProviderProfile()
                } else {
                    loadProviderProfile("openrouter-free")
                }
            }
            token = secrets.read("mcp_token") ?: ""
            openCodeUrl = secrets.read("opencode_url") ?: ""
            openCodeUsername = secrets.read("opencode_username") ?: "opencode"
            openCodePassword = secrets.read("opencode_password") ?: ""
        }

        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Glitch Agent Connect", style = MaterialTheme.typography.headlineMedium)
                        Text("Провайдеры ИИ • MCP Connect • Shizuku • диагностика")
                        Text("Подключение запускается вручную и отключается при уходе приложения в фон.")
                    }

                    item {
                        HorizontalDivider()
                        Text("AI provider profile", style = MaterialTheme.typography.titleLarge)
                        Button(
                            enabled = !agentBusy && !busy && !providerBusy,
                            onClick = { providerMenuExpanded = true }
                        ) { Text("Выбрать провайдера / профиль") }
                        DropdownMenu(
                            expanded = providerMenuExpanded,
                            onDismissRequest = { providerMenuExpanded = false }
                        ) {
                            ProviderPresetCatalog.presets.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.name) },
                                    onClick = {
                                        val saveResult = runCatching { saveProviderProfile() }
                                        if (saveResult.isSuccess) {
                                            loadProviderProfile(preset.id, preset)
                                            providerMenuExpanded = false
                                        } else {
                                            resultText = "Не удалось сохранить текущий профиль: " +
                                                (saveResult.exceptionOrNull()?.message ?: "ошибка Android Keystore")
                                        }
                                    }
                                )
                            }
                        }
                        Text(
                            ProviderPresetCatalog.find(providerProfileId)?.note
                                ?: "Пользовательский профиль. Проверь URL и Model ID у провайдера."
                        )
                        ProviderPresetCatalog.find(providerProfileId)?.docsUrl
                            ?.takeIf { it.startsWith("https://") }
                            ?.let { docsUrl ->
                                Text(
                                    text = "Открыть официальную документацию провайдера ↗",
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching { uriHandler.openUri(docsUrl) }
                                                .onFailure {
                                                    resultText = "Не удалось открыть документацию: " +
                                                        (it.message ?: "ошибка")
                                                }
                                        }
                                        .padding(vertical = 6.dp)
                                )
                            }
                        OutlinedTextField(
                            value = providerName,
                            onValueChange = { providerName = it },
                            label = { Text("Название профиля") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = providerProtocol,
                            enabled = !agentBusy && !busy && !providerBusy,
                            onValueChange = { providerProtocol = it.trim().lowercase().take(40); clearAgentProposal() },
                            label = { Text("Protocol: openai-responses / openai-compatible / anthropic / cohere / gemini / yandex-ai-studio") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = providerUrl,
                            enabled = !agentBusy && !busy && !providerBusy,
                            onValueChange = { providerUrl = it; clearAgentProposal() },
                            label = { Text("Provider base URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = model,
                            enabled = !agentBusy && !busy && !providerBusy,
                            onValueChange = { model = it; clearAgentProposal() },
                            label = { Text(if (providerProtocol.equals("yandex-ai-studio", true)) "Model URI: gpt://<folder-id>/yandexgpt/latest" else "Model ID") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = !providerBusy && !agentBusy && !busy && providerUrl.isNotBlank() &&
                                providerProtocol.lowercase() !in setOf("cohere", "yandex-ai-studio"),
                            onClick = {
                                providerBusy = true
                                scope.launch {
                                    try {
                                        availableModels = ProviderClient().listModels(
                                            providerProtocol, providerUrl, apiKey
                                        )
                                        providerResult = "Моделей загружено: " + availableModels.size
                                    } catch (error: Throwable) {
                                        availableModels = emptyList()
                                        providerResult = "Не удалось загрузить модели: " +
                                            (error.message ?: "ошибка API")
                                    } finally {
                                        providerBusy = false
                                    }
                                }
                            }
                        ) { Text(if (providerBusy) "Загрузка…" else "Загрузить список моделей") }
                        if (availableModels.isNotEmpty()) {
                            Text("Нажми на модель, чтобы выбрать её:")
                            availableModels.take(40).forEach { modelId ->
                                Text(
                                    text = modelId,
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable {
                                            model = modelId
                                            availableModels = emptyList()
                                            clearAgentProposal()
                                        }
                                        .padding(vertical = 5.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        OutlinedTextField(
                            value = apiKey,
                            enabled = !agentBusy && !busy && !providerBusy,
                            onValueChange = { apiKey = it; clearAgentProposal() },
                            label = { Text("API key (encrypted)") },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                        )
                        Button(enabled = !agentBusy && !busy && !providerBusy, onClick = {
                            runCatching {
                                require(
                                    providerUrl.startsWith("https://") ||
                                        providerUrl.startsWith("http://127.0.0.1") ||
                                        providerUrl.startsWith("http://localhost")
                                ) { "Удалённые API должны использовать HTTPS." }
                                saveProviderProfile()
                                resultText = "Профиль «" + providerName + "» сохранён отдельно и зашифрован Android Keystore."
                            }.onFailure {
                                resultText = it.message ?: "Ошибка сохранения профиля."
                            }
                        }) { Text("Сохранить профиль") }
                        OutlinedTextField(
                            value = providerPrompt,
                            enabled = !agentBusy && !busy && !providerBusy,
                            onValueChange = { providerPrompt = it.take(8_000); clearAgentProposal() },
                            label = { Text("Тестовый запрос") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Button(
                            enabled = !providerBusy && !agentBusy && !busy,
                            onClick = { microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        ) { Text("Сказать запрос") }
                        Button(enabled = !providerBusy && !agentBusy && !busy, onClick = {
                            providerBusy = true
                            scope.launch {
                                try {
                                    saveProviderProfile()
                                    providerResult = ProviderClient().complete(
                                        providerProtocol, providerUrl, model, apiKey, providerPrompt
                                    )
                                } catch (error: Throwable) {
                                    providerResult = "Ошибка: " + (error.message ?: "запрос к API")
                                } finally {
                                    providerBusy = false
                                }
                            }
                        }) { Text(if (providerBusy) "Запрос…" else "Проверить провайдера") }
                        Text(providerResult)

                        HorizontalDivider()
                        Text("ИИ + подключённые MCP-инструменты", style = MaterialTheme.typography.titleLarge)
                        Text("Режим MCP-инструментов поддерживает OpenAI Responses, OpenAI-совместимые API (включая Yandex AI Studio), Anthropic Messages и Gemini function calling. Cohere в этой версии доступен только для обычных текстовых запросов. Модель может предложить только один инструмент; выполнение возможно после просмотра точных аргументов и отдельного подтверждения.")
                        Button(
                            enabled = !agentBusy && !busy && providerProtocol.lowercase() in setOf("openai-responses", "openai-compatible", "anthropic", "gemini", "yandex-ai-studio") &&
                                providerPrompt.isNotBlank() && tools.isNotEmpty() && mcpConnection.isConnected,
                            onClick = {
                                pendingAgentProposal = null
                                agentToolApproved = false
                                agentAnswer = ""
                                agentBusy = true
                                scope.launch {
                                    try {
                                        val result = ProviderClient().requestMcpTool(
                                            providerProtocol, providerUrl, model, apiKey, providerPrompt, tools.toList()
                                        )
                                        pendingAgentProposal = result.proposal
                                        agentAnswer = result.text.orEmpty()
                                        if (result.proposal != null) {
                                            agentAnswer = "Модель предложила инструмент. Проверь его описание и аргументы ниже."
                                        }
                                    } catch (error: Throwable) {
                                        agentAnswer = "Ошибка запроса к ИИ: " + (error.message ?: "неизвестная ошибка")
                                    } finally {
                                        agentBusy = false
                                    }
                                }
                            }
                        ) { Text(if (agentBusy) "ИИ анализирует…" else "Спросить ИИ с MCP") }
                        pendingAgentProposal?.let { proposal ->
                            Text("Предложенный инструмент: " + proposal.toolName)
                            Text("Описание: " + proposal.description)
                            Text("Схема: " + proposal.inputSchema)
                            OutlinedTextField(
                                value = proposal.argumentsJson,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Аргументы, предложенные моделью") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = agentToolApproved,
                                    enabled = !agentBusy && !busy,
                                    onCheckedChange = { agentToolApproved = it }
                                )
                                Text("Проверил адрес сервера, инструмент, схему и аргументы. Разрешаю один вызов.")
                            }
                            Button(
                                enabled = !agentBusy && !busy && agentToolApproved && mcpConnection.isConnected &&
                                    tools.any { it.name == proposal.toolName },
                                onClick = {
                                    agentToolApproved = false
                                    agentBusy = true
                                    scope.launch {
                                        try {
                                            val args = JSONObject(proposal.argumentsJson)
                                            val toolOutput = mcpConnection.callTool(
                                                proposal.toolName,
                                                jsonObjectToMap(args)
                                            )
                                            val followUp = ProviderClient().completeAfterMcpTool(
                                                providerProtocol,
                                                providerUrl,
                                                model,
                                                apiKey,
                                                providerPrompt,
                                                proposal,
                                                toolOutput
                                            )
                                            agentAnswer = "Результат инструмента:\n" + toolOutput +
                                                "\n\nОтвет модели:\n" + followUp
                                            pendingAgentProposal = null
                                            agentToolApproved = false
                                        } catch (error: Throwable) {
                                            agentAnswer = "Вызов не завершён: " + (error.message ?: "неизвестная ошибка")
                                        } finally {
                                            agentBusy = false
                                        }
                                    }
                                }
                            ) { Text(if (agentBusy) "Выполняется…" else "Подтвердить и вызвать инструмент") }
                        }
                        Text(agentAnswer)

                        HorizontalDivider()
                        Text("OpenCode Cloud — задачи для кодирующего агента", style = MaterialTheme.typography.titleLarge)
                        Text("Подключение к собственному OpenCode Server / Codespace. Удалённый сервер должен использовать HTTPS и Basic Auth.")
                        OutlinedTextField(
                            value = openCodeUrl,
                            onValueChange = { openCodeUrl = it },
                            label = { Text("OpenCode Server URL (порт 4096)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = openCodeUsername,
                            onValueChange = { openCodeUsername = it },
                            label = { Text("Username (обычно opencode)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = openCodePassword,
                            onValueChange = { openCodePassword = it },
                            label = { Text("OpenCode Server password") },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                        )
                        Button(enabled = !openCodeBusy, onClick = {
                            openCodeBusy = true
                            scope.launch {
                                try {
                                    secrets.save("opencode_url", openCodeUrl)
                                    secrets.save("opencode_username", openCodeUsername)
                                    secrets.save("opencode_password", openCodePassword)
                                    openCodeStatus = "Проверка: " +
                                        OpenCodeClient().checkServer(openCodeUrl, openCodeUsername, openCodePassword)
                                } catch (error: Throwable) {
                                    openCodeStatus = "Подключение не выполнено: " +
                                        (error.message ?: "ошибка OpenCode API")
                                } finally {
                                    openCodeBusy = false
                                }
                            }
                        }) { Text(if (openCodeBusy) "Проверка…" else "Проверить OpenCode") }
                        OutlinedTextField(
                            value = openCodeTask,
                            onValueChange = { openCodeTask = it.take(OpenCodeClient.MAX_PROMPT_CHARS) },
                            label = { Text("Задача для кодирующего агента") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Button(enabled = !openCodeBusy && openCodeTask.isNotBlank(), onClick = {
                            openCodeBusy = true
                            scope.launch {
                                try {
                                    secrets.save("opencode_url", openCodeUrl)
                                    secrets.save("opencode_username", openCodeUsername)
                                    secrets.save("opencode_password", openCodePassword)
                                    val session = OpenCodeClient().submitTask(
                                        openCodeUrl,
                                        openCodeUsername,
                                        openCodePassword,
                                        openCodeTask,
                                        openCodeSessionId.takeIf { it.isNotBlank() }
                                    )
                                    openCodeSessionId = session.id
                                    openCodeStatus = "Задача принята сервером. Session ID: " + session.id
                                } catch (error: Throwable) {
                                    openCodeStatus = "Задача не отправлена: " +
                                        (error.message ?: "ошибка OpenCode API")
                                } finally {
                                    openCodeBusy = false
                                }
                            }
                        }) { Text(if (openCodeBusy) "Отправка…" else "Отправить задачу кодирующему агенту") }
                        Button(enabled = !openCodeBusy && openCodeSessionId.isNotBlank(), onClick = {
                            openCodeBusy = true
                            scope.launch {
                                try {
                                    val messages = OpenCodeClient().readRecentMessages(
                                        openCodeUrl, openCodeUsername, openCodePassword, openCodeSessionId
                                    )
                                    openCodeMessages = messages.joinToString("\n\n").ifBlank {
                                        "Ответов пока нет. Агент может ещё работать."
                                    }
                                } catch (error: Throwable) {
                                    openCodeMessages = "Не удалось прочитать результат: " +
                                        (error.message ?: "ошибка API")
                                } finally {
                                    openCodeBusy = false
                                }
                            }
                        }) { Text("Проверить результат задачи") }
                        Text(openCodeStatus)
                        Text(openCodeMessages)
                        Text(
                            "Запросы запускаются только после нажатия кнопки. OpenCode работает в удалённой рабочей папке сервера; проверь разрешения и изменения агента там. Agent Connect не вызывает отдельные shell-команды OpenCode."
                        )
                        Text(
                            "Поддерживаемые протоколы: OpenAI Chat Completions-compatible " +
                                "(OpenRouter, xAI и локальные серверы), Anthropic Messages и Gemini generateContent. " +
                                "Другие провайдеры можно подключить через совместимый endpoint или MCP."
                        )
                    }

                    item {
                        HorizontalDivider()
                        Text("MCP Connect — подключиться к ИИ-инструментам", style = MaterialTheme.typography.titleLarge)
                        Text("Для связки с Jelly Bridge на этом телефоне: включи там MCP-сервер (уведомление останется в фоне), затем оставь этот адрес и вставь его Bearer token. Для других серверов укажи их адрес вручную.")
                        Text("Remote MCP должен поддерживать Streamable HTTP. Удалённым серверам нужен HTTPS; HTTP разрешён только на localhost.")
                        OutlinedTextField(
                            value = endpoint,
                            enabled = !agentBusy && !busy,
                            onValueChange = { endpoint = it; clearAgentProposal() },
                            label = { Text("MCP endpoint URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = token,
                            enabled = !agentBusy && !busy,
                            onValueChange = { token = it; clearAgentProposal() },
                            label = { Text("Bearer token") },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(enabled = !busy && !agentBusy, onClick = {
                                tools.clear()
                                selectedTool = ""
                                remoteToolApproved = false
                                clearAgentProposal()
                                busy = true
                                scope.launch {
                                    try {
                                        secrets.save("mcp_token", token)
                                        val found = mcpConnection.connect(endpoint, token)
                                        tools.clear()
                                        tools.addAll(found)
                                        selectedTool = found.firstOrNull()?.name.orEmpty()
                                        remoteToolApproved = false
                                        connectionState = "Подключено. Инструментов: " + found.size
                                    } catch (error: Throwable) {
                                        connectionState = "Ошибка: " + (error.message ?: "подключение")
                                    } finally {
                                        busy = false
                                    }
                                }
                            }) { Text(if (busy) "Подключение…" else "Подключить") }
                            Button(enabled = !busy && !agentBusy, onClick = {
                                scope.launch {
                                    mcpConnection.disconnect()
                                    tools.clear()
                                    selectedTool = ""
                                    remoteToolApproved = false
                                    clearAgentProposal()
                                    connectionState = "Отключено"
                                }
                            }) { Text("Отключить") }
                        }
                        Text(connectionState)
                    }

                    item {
                        Text("Инструменты удалённого сервера", style = MaterialTheme.typography.titleMedium)
                        Text("Выбери инструмент из списка. Перед вызовом показываются описание и схема входных данных, полученные от сервера.")
                        Text("Описание и схема не являются гарантией безопасности. Проверяй адрес сервера, содержимое аргументов и последствия вызова.")
                        OutlinedTextField(
                            value = selectedTool,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Выбранный инструмент") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        tools.firstOrNull { it.name == selectedTool }?.let { selected ->
                            Text("Описание: " + selected.description)
                            Text("Схема входных данных: " + selected.inputSchema)
                        }
                        OutlinedTextField(
                            value = arguments,
                            enabled = !busy && !agentBusy,
                            onValueChange = {
                                arguments = it.take(16_000)
                                remoteToolApproved = false
                            },
                            label = { Text("Аргументы JSON (до 16 КБ)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = remoteToolApproved,
                                enabled = !busy && !agentBusy,
                                onCheckedChange = { remoteToolApproved = it }
                            )
                            Text("Я проверил сервер, имя инструмента и аргументы и разрешаю этот вызов.")
                        }
                        Button(
                            enabled = !busy && !agentBusy && remoteToolApproved &&
                                selectedTool.isNotBlank() && tools.any { it.name == selectedTool } &&
                                mcpConnection.isConnected,
                            onClick = {
                                clearAgentProposal()
                                remoteToolApproved = false
                                busy = true
                                scope.launch {
                                    try {
                                        val json = JSONObject(arguments)
                                        val params = jsonObjectToMap(json)
                                        resultText = mcpConnection.callTool(selectedTool, params)
                                    } catch (error: Throwable) {
                                        resultText = "Вызов не выполнен: " + (error.message ?: "ошибка")
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        ) { Text("Вызвать выбранный инструмент") }
                    }
                    items(tools) { tool ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !busy && !agentBusy) {
                                    selectedTool = tool.name
                                    remoteToolApproved = false
                                    clearAgentProposal()
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = if (tool.name == selectedTool) "✓ " + tool.name else tool.name,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(tool.description)
                            Text("Схема: " + tool.inputSchema)
                        }
                    }

                    item {
                        HorizontalDivider()
                        Text("Локальный MCP-сервер — предоставить инструменты ИИ", style = MaterialTheme.typography.titleLarge)
                        Text("Сервер доступен только на этом телефоне, пока приложение открыто.")
                        if (!localMcpActive) {
                            Button(onClick = {
                                val newToken = createToken()
                                runCatching {
                                    localMcpServer.start(newToken)
                                    localMcpToken = newToken
                                    localMcpActive = true
                                }.onFailure {
                                    resultText = "Не удалось запустить локальный MCP: " + (it.message ?: "ошибка")
                                }
                            }) { Text("Включить локальный MCP") }
                        } else {
                            Text("Endpoint: http://127.0.0.1:" + AgentConnectMcpServer.PORT + "/mcp")
                            Text("Bearer token скрыт. Скопируй его кнопкой и вставь в MCP-клиент.")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    clipboardManager.setText(AnnotatedString(localMcpToken))
                                }) { Text("Скопировать токен") }
                                Button(onClick = {
                                    localMcpServer.stop()
                                    localMcpToken = ""
                                    localMcpActive = false
                                }) { Text("Отключить локальный MCP") }
                            }
                        }
                        Text("Доступные инструменты: get_device_diagnostics, get_shizuku_permission_status, propose_open_settings, list_launchable_apps, propose_launch_app.")
                    }

                    item {
                        AgentDeviceSession.pendingSettings?.let { proposal ->
                            HorizontalDivider()
                            Text("Запрос ИИ на открытие настроек", style = MaterialTheme.typography.titleLarge)
                            Text("Предлагается открыть: " + proposal.title)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val intent = when (proposal.target) {
                                        "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
                                        "battery" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                                        "network" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
                                        "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                                        "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                        "storage" -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                                        "app" -> Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:" + packageName)
                                        )
                                        else -> null
                                    }
                                    AgentDeviceSession.pendingSettings = null
                                    runCatching {
                                        if (intent != null) startActivity(intent)
                                    }.onFailure {
                                        resultText = "Экран настроек недоступен на этой версии Android."
                                    }
                                }) { Text("Подтвердить и открыть") }
                                Button(onClick = {
                                    AgentDeviceSession.pendingSettings = null
                                }) { Text("Отклонить") }
                            }
                        }
                    }

                    item {
                        AgentDeviceSession.pendingLaunch?.let { proposal ->
                            HorizontalDivider()
                            Text("Запрос ИИ на запуск приложения", style = MaterialTheme.typography.titleLarge)
                            Text("Приложение: " + proposal.appLabel)
                            Text("Пакет: " + proposal.packageName)
                            Text(
                                if (proposal.openAdjacent) {
                                    "Режим: попытка открыть рядом / в разделённом экране. Android может проигнорировать этот режим на неподдерживаемых устройствах или для приложений, запрещающих multi-window."
                                } else {
                                    "Режим: обычный запуск."
                                }
                            )
                            Text("Ничего не запущено. Проверь приложение и режим перед подтверждением.")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val intent = AppLaunchCatalog.createLaunchIntent(
                                        this@MainActivity,
                                        proposal.packageName,
                                        proposal.openAdjacent
                                    )
                                    AgentDeviceSession.pendingLaunch = null
                                    if (intent == null) {
                                        resultText = "Приложение больше недоступно для запуска."
                                    } else {
                                        runCatching { startActivity(intent) }
                                            .onSuccess {
                                                resultText = "Запрос запуска отправлен Android: " + proposal.appLabel
                                            }
                                            .onFailure {
                                                resultText = "Android не смог открыть приложение: " + (it.message ?: "ошибка запуска")
                                            }
                                    }
                                }) { Text("Подтвердить запуск") }
                                Button(onClick = {
                                    AgentDeviceSession.pendingLaunch = null
                                    resultText = "Предложение запуска отклонено."
                                }) { Text("Отклонить") }
                            }
                        }
                    }

                    item {
                        HorizontalDivider()
                        Text("Shizuku — проверка полномочий", style = MaterialTheme.typography.titleLarge)
                        Text(shizukuState)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { refreshShizuku() }) { Text("Проверить") }
                            Button(onClick = {
                                runCatching {
                                    if (Shizuku.pingBinder()) {
                                        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                                            Shizuku.requestPermission(requestCode)
                                        } else {
                                            refreshShizuku()
                                        }
                                    } else {
                                        shizukuState = "Пользователь должен вручную запустить Shizuku."
                                    }
                                }.onFailure {
                                    shizukuState = "Ошибка: " + (it.message ?: "запрос разрешения")
                                }
                            }) { Text("Запросить разрешение") }
                        }
                        Text(
                            "Эта версия не исполняет shell-команды, не читает приватные данные и не меняет системные параметры. " +
                                "Она только показывает выданные полномочия и UID."
                        )
                    }

                    item {
                        HorizontalDivider()
                        Text("Диагностика устройства", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { report = DeviceDiagnostics.collect(this@MainActivity) }) {
                            Text("Снять диагностику сейчас")
                        }
                        report?.let {
                            Text(it.model + " • " + it.android)
                            Text("Свободная RAM: " + it.availableMemoryMb + " MB; low memory: " + it.lowMemory)
                            Text(
                                "Battery Saver: " + it.batterySaver +
                                    "; заряд: " + (it.batteryPercent?.let { value -> value.toString() + "%" } ?: "—")
                            )
                            Text("Термальное состояние: " + it.thermalStatus)
                            Text("Рекомендации (без автоматических изменений):")
                            it.recommendations.forEach { advice -> Text("• " + advice) }
                        }
                        Text("Съём показателей выполняется один раз по нажатию, без постоянного мониторинга.")
                    }

                    item {
                        HorizontalDivider()
                        Text(resultText)
                        Text(
                            "Энергопрофиль: без polling, фоновых сервисов и постоянных wake lock; " +
                                "локальный и удалённый MCP отключаются при переходе приложения в фон."
                        )
                    }
                }
            }
        }
    }

    private fun jsonObjectToMap(json: JSONObject): Map<String, Any?> = buildMap {
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            put(key, jsonValue(json.get(key)))
        }
    }

    private fun jsonValue(value: Any?): Any? = when (value) {
        JSONObject.NULL -> null
        is JSONObject -> jsonObjectToMap(value)
        is JSONArray -> (0 until value.length()).map { jsonValue(value.get(it)) }
        else -> value
    }

    private fun createToken(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
    }
}

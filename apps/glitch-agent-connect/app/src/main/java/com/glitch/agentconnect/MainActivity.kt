package com.glitch.agentconnect

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private val requestCode = 7462
    private val mcpConnection = McpConnection()
    private lateinit var secrets: SecureSecretStore
    private var shizukuState by mutableStateOf("Проверка не выполнялась")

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
        Shizuku.addRequestPermissionResultListener(permissionListener)
        setContent { AgentConnectScreen() }
    }

    override fun onStop() {
        super.onStop()
        lifecycleScope.launch { mcpConnection.disconnect() }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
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
        var endpoint by remember { mutableStateOf("http://127.0.0.1:8081/mcp") }
        var token by remember { mutableStateOf("") }
        var providerName by remember { mutableStateOf("Custom OpenAI-compatible") }
        var providerUrl by remember { mutableStateOf("http://127.0.0.1:11434/v1") }
        var model by remember { mutableStateOf("local-model") }
        var apiKey by remember { mutableStateOf("") }
        var selectedTool by remember { mutableStateOf("") }
        var arguments by remember { mutableStateOf("{}") }
        var connectionState by remember { mutableStateOf("Не подключено") }
        var resultText by remember { mutableStateOf("") }
        var report by remember { mutableStateOf<DeviceReport?>(null) }
        var busy by remember { mutableStateOf(false) }
        val tools = remember { mutableStateListOf<String>() }

        LaunchedEffect(Unit) {
            providerUrl = secrets.read("provider_url") ?: providerUrl
            model = secrets.read("provider_model") ?: model
            apiKey = secrets.read("provider_key") ?: ""
            providerName = secrets.read("provider_name") ?: providerName
            token = secrets.read("mcp_token") ?: ""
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
                        OutlinedTextField(
                            value = providerName,
                            onValueChange = { providerName = it },
                            label = { Text("Название профиля") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = providerUrl,
                            onValueChange = { providerUrl = it },
                            label = { Text("OpenAI-compatible base URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text("Model ID") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API key (encrypted)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            runCatching {
                                require(
                                    providerUrl.startsWith("https://") ||
                                        providerUrl.startsWith("http://127.0.0.1") ||
                                        providerUrl.startsWith("http://localhost")
                                ) { "Удалённые API должны использовать HTTPS." }
                                secrets.save("provider_name", providerName.take(64))
                                secrets.save("provider_url", providerUrl)
                                secrets.save("provider_model", model)
                                secrets.save("provider_key", apiKey)
                                resultText = "Профиль зашифрован и сохранён в Android Keystore."
                            }.onFailure {
                                resultText = it.message ?: "Ошибка сохранения профиля."
                            }
                        }) { Text("Сохранить профиль") }
                        Text(
                            "Профиль хранит настройки OpenAI Chat Completions-compatible API. " +
                                "Для протоколов Anthropic, Gemini и OAuth нужны отдельные официальные адаптеры."
                        )
                    }

                    item {
                        HorizontalDivider()
                        Text("MCP Connect", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = endpoint,
                            onValueChange = { endpoint = it },
                            label = { Text("MCP endpoint URL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it },
                            label = { Text("Bearer token") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(enabled = !busy, onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        secrets.save("mcp_token", token)
                                        val found = mcpConnection.connect(endpoint, token)
                                        tools.clear()
                                        tools.addAll(found)
                                        selectedTool = found.firstOrNull().orEmpty()
                                        connectionState = "Подключено. Инструментов: " + found.size
                                    } catch (error: Throwable) {
                                        connectionState = "Ошибка: " + (error.message ?: "подключение")
                                    } finally {
                                        busy = false
                                    }
                                }
                            }) { Text(if (busy) "Подключение…" else "Подключить") }
                            Button(enabled = !busy, onClick = {
                                scope.launch {
                                    mcpConnection.disconnect()
                                    tools.clear()
                                    connectionState = "Отключено"
                                }
                            }) { Text("Отключить") }
                        }
                        Text(connectionState)
                    }

                    item {
                        Text("Инструменты сервера", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Инструменты только перечисляются автоматически. Вызов выполняется " +
                                "после ручного выбора, проверки аргументов и отдельного нажатия."
                        )
                        OutlinedTextField(
                            value = selectedTool,
                            onValueChange = { selectedTool = it },
                            label = { Text("Имя инструмента") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = arguments,
                            onValueChange = { arguments = it },
                            label = { Text("Аргументы JSON") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Button(
                            enabled = !busy && selectedTool.isNotBlank() && mcpConnection.isConnected,
                            onClick = {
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
                    items(tools) { toolName ->
                        Text(
                            text = "• " + toolName,
                            modifier = Modifier.fillMaxWidth().clickable { selectedTool = toolName }
                                .padding(vertical = 4.dp)
                        )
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
                            "Эта версия не исполняет shell-команды и не меняет системные параметры. " +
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
                        }
                        Text("Данные снимаются один раз по нажатию, без постоянного мониторинга.")
                    }
                    item {
                        HorizontalDivider()
                        Text(resultText)
                        Text(
                            "Энергопрофиль: без polling, фонового сервиса и постоянного wake lock; " +
                                "MCP-соединение закрывается при переходе приложения в фон."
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
}

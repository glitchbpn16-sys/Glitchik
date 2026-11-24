package com.glitch.agentconnect

import android.net.Uri
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.sse.SSE
import io.ktor.http.HttpHeaders
import io.ktor.http.append
import io.modelcontextprotocol.kotlin.sdk.ExperimentalMcpApi
import io.modelcontextprotocol.kotlin.sdk.client.Client
import io.modelcontextprotocol.kotlin.sdk.client.StreamableHttpClientTransport
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class McpToolInfo(
    val name: String,
    val description: String,
    val inputSchema: String
)

@OptIn(ExperimentalMcpApi::class)
class McpConnection {
    private var httpClient: HttpClient? = null
    private var client: Client? = null
    private var allowedToolNames: Set<String> = emptySet()

    suspend fun connect(endpoint: String, token: String): List<McpToolInfo> = withContext(Dispatchers.IO) {
        disconnectInternal()
        val normalized = endpoint.trim()
        val uri = Uri.parse(normalized)
        val host = uri.host?.lowercase().orEmpty()
        val loopback = host == "localhost" || host == "127.0.0.1" || host == "::1"
        require(uri.scheme == "https" || (uri.scheme == "http" && loopback)) {
            "Для удалённого сервера требуется HTTPS. HTTP разрешён только для localhost."
        }
        require(uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "URL не должен содержать логин, пароль, query или fragment."
        }
        require(token.isNotBlank()) { "Нужен отдельный токен подключения." }

        val http = HttpClient(CIO) {
            // Never forward a bearer token to a redirect target.
            followRedirects = false
            install(SSE)
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }
        }
        val mcp = Client(Implementation(name = "Glitch Agent Connect", version = "0.1.0"))
        try {
            val transport = StreamableHttpClientTransport(
                client = http,
                url = normalized,
                requestBuilder = {
                    headers.append(HttpHeaders.Authorization, "Bearer " + token)
                }
            )
            mcp.connect(transport)
            val tools = mcp.listTools().tools
                .take(50)
                .map { tool ->
                    require(tool.name.isNotBlank() && tool.name.length <= 128) {
                        "MCP-сервер вернул некорректное имя инструмента."
                    }
                    val schema = JSONObject().apply {
                        put("type", "object")
                        put(
                            "properties",
                            JSONObject(tool.inputSchema.properties?.toString() ?: "{}")
                        )
                        tool.inputSchema.required?.let { put("required", JSONArray(it)) }
                        tool.inputSchema.schema?.let { put("$" + "schema", it) }
                        tool.inputSchema.defs?.let { put("$" + "defs", JSONObject(it.toString())) }
                    }.toString()
                    require(schema.length <= 6_000) {
                        "JSON-схема инструмента " + tool.name + " больше 6 КБ. Уменьши схему на MCP-сервере."
                    }
                    McpToolInfo(
                        name = tool.name,
                        description = tool.description?.take(1_000)
                            ?.ifBlank { "Сервер не предоставил описание." }
                            ?: "Сервер не предоставил описание.",
                        inputSchema = schema
                    )
                }
            httpClient = http
            client = mcp
            allowedToolNames = tools.map { it.name }.toSet()
            tools
        } catch (error: Throwable) {
            runCatching { mcp.close() }
            http.close()
            throw error
        }
    }

    suspend fun callTool(name: String, arguments: Map<String, Any?>): String = withContext(Dispatchers.IO) {
        val active = checkNotNull(client) { "Сначала подключись к MCP-серверу." }
        require(name.isNotBlank() && name.length <= 128)
        require(name in allowedToolNames) { "Можно вызывать только инструменты, полученные от подключённого сервера." }
        val result = active.callTool(name, arguments)
        val body = result.content.joinToString("\n") { content ->
            if (content is io.modelcontextprotocol.kotlin.sdk.types.TextContent) content.text
            else content.toString()
        }.take(12_000)
        if (result.isError == true) "Ошибка инструмента: " + body else body
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal()
    }

    private suspend fun disconnectInternal() {
        val oldClient = client
        val oldHttp = httpClient
        client = null
        httpClient = null
        allowedToolNames = emptySet()
        runCatching { oldClient?.close() }
        runCatching { oldHttp?.close() }
    }

    val isConnected: Boolean
        get() = client != null
}

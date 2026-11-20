package com.glitch.agentconnect

import android.content.Context
import android.content.pm.PackageManager
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.intercept
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.header
import io.ktor.server.response.respond
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.mcpStreamableHttp
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import io.modelcontextprotocol.kotlin.sdk.types.ToolAnnotations
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import rikka.shizuku.Shizuku
import java.security.MessageDigest
import kotlin.time.Duration.Companion.minutes

class AgentConnectMcpServer(context: Context) {
    private val appContext = context.applicationContext
    private var running: EmbeddedServer<*, *>? = null
    private var currentToken: String? = null

    fun start(token: String): String {
        require(token.length >= 24) { "MCP token must contain at least 24 characters." }
        if (running != null) return currentToken ?: error("MCP token unavailable")

        val mcpServer = createServer()
        val instance = embeddedServer(CIO, host = "127.0.0.1", port = PORT) {
            intercept(ApplicationCallPipeline.Call) {
                val supplied = call.request.header(HttpHeaders.Authorization).orEmpty()
                val expected = "Bearer " + token
                val valid = MessageDigest.isEqual(
                    expected.toByteArray(Charsets.UTF_8),
                    supplied.toByteArray(Charsets.UTF_8)
                )
                if (!valid) {
                    call.respond(HttpStatusCode.Unauthorized, "Unauthorized")
                    finish()
                }
            }
            mcpStreamableHttp(
                path = "/mcp",
                sessionIdleTimeout = 2.minutes,
                maxSessions = 2
            ) { mcpServer }
        }
        instance.start(wait = false)
        running = instance
        currentToken = token
        return token
    }

    fun stop() {
        val old = running
        running = null
        currentToken = null
        runCatching { old?.stop(gracePeriodMillis = 250, timeoutMillis = 750) }
    }

    private fun createServer(): Server {
        val server = Server(
            Implementation(name = "Glitch Agent Connect", version = "0.1.0"),
            ServerOptions(
                capabilities = ServerCapabilities(
                    tools = ServerCapabilities.Tools(listChanged = false)
                )
            )
        )

        server.addTool(
            name = "get_device_diagnostics",
            description = "Read a one-time snapshot of memory, battery saver and thermal state. Does not change settings.",
            inputSchema = ToolSchema(properties = buildJsonObject {}),
            toolAnnotations = ToolAnnotations(readOnlyHint = true, openWorldHint = false)
        ) {
            val report = DeviceDiagnostics.collect(appContext)
            CallToolResult(
                content = listOf(
                    TextContent(
                        "device=" + report.model +
                            "; android=" + report.android +
                            "; availableMemoryMb=" + report.availableMemoryMb +
                            "; lowMemory=" + report.lowMemory +
                            "; batterySaver=" + report.batterySaver +
                            "; batteryPercent=" + report.batteryPercent +
                            "; thermalStatus=" + report.thermalStatus +
                            "; recommendations=" + report.recommendations.joinToString(" | ")
                    )
                )
            )
        }

        server.addTool(
            name = "get_shizuku_permission_status",
            description = "Read whether Shizuku is running and whether this app has permission. No commands are executed.",
            inputSchema = ToolSchema(properties = buildJsonObject {}),
            toolAnnotations = ToolAnnotations(readOnlyHint = true, openWorldHint = false)
        ) {
            val state = runCatching {
                if (!Shizuku.pingBinder()) {
                    "Shizuku is not running."
                } else {
                    val granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                    "Shizuku is running; permissionGranted=" + granted +
                        "; uid=" + Shizuku.getUid() +
                        ". Available operations depend on Android and ADB/root privilege."
                }
            }.getOrElse { "Shizuku status unavailable: " + (it.message ?: "error") }
            CallToolResult(content = listOf(TextContent(state)))
        }

        server.addTool(
            name = "propose_open_settings",
            description = "Propose opening one Android Settings screen. The user must approve it in the phone app.",
            inputSchema = ToolSchema(
                properties = buildJsonObject {
                    putJsonObject("target") {
                        put("type", "string")
                        put("enum", kotlinx.serialization.json.buildJsonArray {
                            add(kotlinx.serialization.json.JsonPrimitive("display"))
                            add(kotlinx.serialization.json.JsonPrimitive("battery"))
                            add(kotlinx.serialization.json.JsonPrimitive("network"))
                            add(kotlinx.serialization.json.JsonPrimitive("wifi"))
                            add(kotlinx.serialization.json.JsonPrimitive("bluetooth"))
                            add(kotlinx.serialization.json.JsonPrimitive("storage"))
                            add(kotlinx.serialization.json.JsonPrimitive("app"))
                        })
                    }
                },
                required = listOf("target")
            ),
            toolAnnotations = ToolAnnotations(readOnlyHint = false, destructiveHint = false, openWorldHint = false)
        ) { request ->
            val target = request.arguments?.get("target")?.jsonPrimitive?.content.orEmpty()
            val titles = mapOf(
                "display" to "Экран и дисплей",
                "battery" to "Батарея и энергосбережение",
                "network" to "Сеть и подключение",
                "wifi" to "Настройки Wi-Fi",
                "bluetooth" to "Настройки Bluetooth",
                "storage" to "Хранилище",
                "app" to "Настройки Glitch Agent Connect"
            )
            val title = titles[target]
            if (title == null) {
                CallToolResult(
                    content = listOf(TextContent("Unsupported settings screen.")),
                    isError = true
                )
            } else {
                AgentDeviceSession.pendingSettings = SettingsProposal(target, title)
                CallToolResult(
                    content = listOf(
                        TextContent("Предложение сохранено: " + title +
                            ". Пользователь должен подтвердить открытие на устройстве. Никакие настройки не изменены.")
                    )
                )
            }
        }

        server.addTool(
            name = "list_launchable_apps",
            description = "List user-launchable apps by display name and package name. Read-only; does not start any app.",
            inputSchema = ToolSchema(properties = buildJsonObject {}),
            toolAnnotations = ToolAnnotations(readOnlyHint = true, openWorldHint = false)
        ) {
            val apps = AppLaunchCatalog.list(appContext)
            val text = if (apps.isEmpty()) {
                "No launchable apps were found."
            } else {
                apps.joinToString("\\n") { it.label + " | " + it.packageName }
            }
            CallToolResult(content = listOf(TextContent(text)))
        }

        server.addTool(
            name = "propose_launch_app",
            description = "Propose launching a user-launchable app. The phone user must review and approve the exact app and window mode before Android starts it. This tool never launches the app itself.",
            inputSchema = ToolSchema(
                properties = buildJsonObject {
                    putJsonObject("packageName") { put("type", "string") }
                    putJsonObject("openAdjacent") { put("type", "boolean") }
                },
                required = listOf("packageName", "openAdjacent")
            ),
            toolAnnotations = ToolAnnotations(readOnlyHint = false, destructiveHint = false, openWorldHint = false)
        ) { request ->
            val packageName = request.arguments?.get("packageName")?.jsonPrimitive?.content.orEmpty()
            val adjacentText = request.arguments?.get("openAdjacent")?.jsonPrimitive?.content.orEmpty()
            val app = AppLaunchCatalog.find(appContext, packageName)
            if (app == null) {
                CallToolResult(
                    content = listOf(TextContent("App is not in the launchable-app list. Call list_launchable_apps and choose one of its package names.")),
                    isError = true
                )
            } else if (adjacentText != "true" && adjacentText != "false") {
                CallToolResult(
                    content = listOf(TextContent("openAdjacent must be a boolean.")),
                    isError = true
                )
            } else {
                val adjacent = adjacentText == "true"
                AgentDeviceSession.pendingLaunch = AppLaunchProposal(
                    packageName = app.packageName,
                    appLabel = app.label,
                    openAdjacent = adjacent
                )
                CallToolResult(
                    content = listOf(
                        TextContent(
                            "Launch proposal saved for " + app.label + " (" + app.packageName + "). " +
                                (if (adjacent) "Adjacent/split-screen launch was requested." else "Normal launch was requested.") +
                                " Nothing has launched. The user must approve on the phone."
                        )
                    )
                )
            }
        }

        return server
    }

    companion object {
        const val PORT = 8766
    }
}

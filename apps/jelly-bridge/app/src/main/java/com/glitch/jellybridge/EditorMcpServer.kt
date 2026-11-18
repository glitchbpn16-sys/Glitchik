package com.glitch.jellybridge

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
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.security.MessageDigest
import kotlin.time.Duration.Companion.minutes

class EditorMcpServer {
    private var running: EmbeddedServer<*, *>? = null
    private var currentToken: String? = null

    fun start(token: String): String {
        require(token.length >= 24) { "MCP token must contain at least 24 characters." }
        if (running != null) return currentToken ?: error("MCP token unavailable")

        val mcpServer = createMcpServer()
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
                allowedHosts = listOf("127.0.0.1", "localhost"),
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

    private fun createMcpServer(): Server {
        val server = Server(
            Implementation(name = "Jelly Bridge", version = "0.1.0"),
            ServerOptions(
                capabilities = ServerCapabilities(
                    tools = ServerCapabilities.Tools(listChanged = false)
                )
            )
        )

        server.addTool(
            name = "get_editor_status",
            description = "Read the current Jelly Bridge video session. This tool does not change media.",
            inputSchema = ToolSchema(properties = buildJsonObject {}),
            toolAnnotations = ToolAnnotations(readOnlyHint = true, openWorldHint = false)
        ) {
            val text = if (EditorSession.sourceReady) {
                "source=" + EditorSession.sourceName +
                    "; durationMs=" + EditorSession.durationMs +
                    "; proposal=" + EditorSession.proposal
            } else {
                "No video selected in Jelly Bridge."
            }
            CallToolResult(content = listOf(TextContent(text)))
        }

        server.addTool(
            name = "propose_trim",
            description = "Create a trim proposal for the user to review in Jelly Bridge. Does not start export or modify a file.",
            inputSchema = ToolSchema(
                properties = buildJsonObject {
                    putJsonObject("startMs") { put("type", "integer") }
                    putJsonObject("endMs") { put("type", "integer") }
                    putJsonObject("note") { put("type", "string") }
                },
                required = listOf("startMs", "endMs")
            ),
            toolAnnotations = ToolAnnotations(readOnlyHint = false, destructiveHint = false, openWorldHint = false)
        ) { request ->
            val start = request.arguments?.get("startMs")?.jsonPrimitive?.content?.toLongOrNull()
            val end = request.arguments?.get("endMs")?.jsonPrimitive?.content?.toLongOrNull()
            val note = request.arguments?.get("note")?.jsonPrimitive?.content ?: "AI edit proposal"
            val duration = EditorSession.durationMs
            if (!EditorSession.sourceReady || start == null || end == null ||
                start < 0 || end <= start || end > duration
            ) {
                CallToolResult(
                    content = listOf(TextContent("Proposal rejected: choose a video and valid trim range.")),
                    isError = true
                )
            } else {
                EditorSession.proposal = TrimProposal(start, end, note.take(240))
                CallToolResult(
                    content = listOf(
                        TextContent(
                            "Trim proposal saved. User approval in the Jelly Bridge app is required before export. No media has been changed."
                        )
                    )
                )
            }
        }
        return server
    }

    companion object {
        const val PORT = 8765
    }
}

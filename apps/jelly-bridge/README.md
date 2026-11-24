# Jelly Bridge

Standalone Android video workflow app and local MCP server.

## MVP scope

- Pick a video using Android Storage Access Framework and retain the URI read permission where the provider supports it.
- Read display name and duration metadata on demand.
- Validate a trim interval and export the selected clip to a new MP4 file through Media3 Transformer.
- Keep the original source unchanged. The output location is chosen through Android's document picker; Jelly Bridge rejects a destination URI that equals the source URI.
- Show export progress while the editor is visible; allow cancellation.
- Share a completed export through Android Sharesheet with a compatible editor or media app.
- Expose two MCP tools over Streamable HTTP: `get_editor_status` and `propose_trim`.
- The AI tool can propose trim timestamps, but it cannot start an export. The user must review and accept the proposal in the app.
- MCP server listens on loopback only, uses a random Bearer token and is started only by the user. On Android 13+ the app requests notification permission before launching the visible foreground service. The token is hidden in the UI and copied only with a button. An Android special-use foreground service keeps it available with a persistent notification while the user switches to Agent Connect; it performs no periodic work and can be stopped from the notification or app.
- Export start is refused when Android reports severe thermal status or above.

## Connect to Glitch Agent Connect

1. In Jelly Bridge, choose a video and wait until its duration is shown.
2. Press **Enable MCP Connect**. Android displays an ongoing notification while the local server is active.
3. Copy the Bearer token from Jelly Bridge.
4. Open Glitch Agent Connect. Keep the endpoint as `http://127.0.0.1:8765/mcp`, paste the token and press **Connect**.
5. Choose `propose_trim` from the discovered tool list. Enter JSON arguments such as:

       {"startMs": 0, "endMs": 30000, "note": "intro cut proposal"}

   Review the server, tool name and arguments, tick the approval checkbox, then invoke the tool.
6. Return to Jelly Bridge. Review the proposed range and press **Accept range** or **Reject**. Only after acceptance does the proposal clear and the export button become available.
7. Start export manually and choose a new destination file. The original video is not modified.

Glitch Agent Connect can pass Jelly Bridge's MCP tool definitions to OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic and Gemini models when the selected model supports function calling. The app displays one proposed call and requires user approval before execution; the result is returned for one follow-up answer. Multi-step autonomous loops are disabled.

## Build

Toolchain: Android Gradle Plugin 9.3.1, Kotlin/Compose Compiler 2.4.21, Gradle 9.7.0, JDK 17 and Android SDK 37. The project temporarily opts out of AGP built-in Kotlin so the compiler version matches MCP Kotlin SDK 0.16.0.

From repository root:

    gradle --no-daemon -p apps/jelly-bridge :app:testDebugUnitTest
    gradle --no-daemon -p apps/jelly-bridge :app:assembleDebug

APK: `apps/jelly-bridge/app/build/outputs/apk/debug/app-debug.apk`.

## Current limitations

This is an editor core, not a replacement for CapCut or a complete multi-track NLE yet. The first version implements single-clip trimming, export and an agent proposal protocol. Additional transforms (scale, rotate, speed, caption/overlay/audio tracks), preview renderer and editor-specific adapters need separate verified modules. Third-party editors can only be controlled through documented public APIs or intents; this version hands completed media to the Android Sharesheet instead of automating another editor's UI.

## Energy policy

No background media scan, no continuous full-resolution preview decode, no permanent wake lock, and one export at a time. Timeline thumbnails are not generated in the background. Progress is checked once per second only while a user-started export is active. Moving the app to the background cancels an active export. The MCP endpoint can remain alive only when the user explicitly enabled its foreground service; its visible notification provides a Stop action. Severe thermal status blocks a new export; no automatic performance or battery changes are made.

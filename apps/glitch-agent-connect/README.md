# Glitch Agent Connect

Standalone Android app project (Kotlin + Jetpack Compose) for provider connections, MCP tools, Shizuku permission diagnostics and device health snapshots.

## Current scope

- Store provider URL, model and API key with AES-GCM using a key generated in Android Keystore.
- Send a bounded, user-triggered test request using OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic Messages or Gemini generateContent protocol. OpenAI-compatible endpoints include many hosted and local services.
- Connect to remote MCP Streamable HTTP servers with a user-supplied Bearer token; list tools, inspect/edit JSON arguments, and call only after a separate confirmation checkbox. Bearer tokens are not forwarded across redirects.
- Optionally host a local MCP server at `http://127.0.0.1:8766/mcp` with a random Bearer token.
- Local MCP tools expose on-demand device diagnostics and Shizuku permission status.
- A local MCP tool can propose opening a whitelisted Android Settings screen; the user must confirm inside the app before the screen is opened.
- Display Shizuku binder and permission state. This build does not run shell commands or directly change system settings.

The built-in provider client supports four wire protocols: OpenAI Responses API, OpenAI Chat Completions-compatible (including local endpoints, OpenRouter and xAI), Anthropic Messages and Gemini generateContent. Other API formats need a dedicated adapter or gateway. MCP can connect to tools exposed by other applications, but an application must provide an API, MCP server or supported plugin. The app does not scrape keys from repositories or provide third-party tokens. OAuth requires each provider's own official flow.\n\n## OpenCode Cloud\n\n- Connect to an OpenCode Server using its HTTPS URL, username (normally `opencode`) and server password. The server password is encrypted through Android Keystore.\n- Check `/api/info`, create a session, submit a user-approved coding task through the official `/api/session/{id}/prompt` API and request recent assistant messages.\n- This connector does not call OpenCode's shell or command endpoints. The remote OpenCode server and its configured agent still control their own workspace tools and permissions; review those settings and all file changes in the remote workspace.\n- For the Codespaces example in `glitchbpn16-sys/OpenCode-Cloud`, the configured server uses port 4096. The forwarded URL must be supplied by the user and protected by HTTPS/Basic Auth.\n- Coding tasks run on the remote server, not on the Android phone, so the phone does not need to compile large projects locally. Requests are submitted only after the user presses the send button.

## Build

From repository root:

    gradle --no-daemon -p apps/glitch-agent-connect :app:testDebugUnitTest
    gradle --no-daemon -p apps/glitch-agent-connect :app:assembleDebug

APK: `apps/glitch-agent-connect/app/build/outputs/apk/debug/app-debug.apk`.

## Energy policy

No periodic polling, auto-starting agents or permanent wake lock. Remote MCP and the local MCP server are started only by the user and stopped when the Activity leaves the foreground. HTTP requests have bounded timeouts. MCP sessions are limited to two with a short idle timeout. Device diagnostics are on-demand.

## Device-control boundary

Shizuku permissions differ between ADB and root and between Android versions. This version reads permission and UID only. Remote agents can propose opening a small set of Android Settings screens, but cannot apply settings, execute arbitrary shell commands, access private app data or flash firmware. No automated bootloader unlocking or bypassing device protections is included. Any future write operations must be allowlisted, previewed and confirmed individually.

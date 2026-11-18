# Glitch Agent Connect

Standalone Android app project (Kotlin + Jetpack Compose) for provider connections, MCP tools, Shizuku permission diagnostics and device health snapshots.

## Current scope

- Store provider URL, model and API key with AES-GCM using a key generated in Android Keystore.
- Send a bounded test request to an OpenAI Chat Completions-compatible endpoint after the user taps the test button.
- Connect to remote MCP Streamable HTTP servers with a user-supplied Bearer token; list and call tools only after an explicit user action.
- Optionally host a local MCP server at `http://127.0.0.1:8766/mcp` with a random Bearer token.
- Local MCP tools expose on-demand device diagnostics and Shizuku permission status.
- A local MCP tool can propose opening a whitelisted Android Settings screen; the user must confirm inside the app before the screen is opened.
- Display Shizuku binder and permission state. This build does not run shell commands or directly change system settings.

The provider form currently supports the OpenAI Chat Completions wire format. Other APIs need dedicated protocol adapters or a compatible gateway. MCP can connect to tools exposed by other applications, but an application must provide an API, MCP server or supported plugin. The app does not scrape keys from repositories or provide third-party tokens. OAuth requires each provider's own official flow.

## Build

From repository root:

    gradle --no-daemon -p apps/glitch-agent-connect :app:testDebugUnitTest
    gradle --no-daemon -p apps/glitch-agent-connect :app:assembleDebug

APK: `apps/glitch-agent-connect/app/build/outputs/apk/debug/app-debug.apk`.

## Energy policy

No periodic polling, auto-starting agents or permanent wake lock. Remote MCP and the local MCP server are started only by the user and stopped when the Activity leaves the foreground. HTTP requests have bounded timeouts. MCP sessions are limited to two with a short idle timeout. Device diagnostics are on-demand.

## Device-control boundary

Shizuku permissions differ between ADB and root and between Android versions. This version reads permission and UID only. Remote agents can propose opening a small set of Android Settings screens, but cannot apply settings, execute arbitrary shell commands, access private app data or flash firmware. No automated bootloader unlocking or bypassing device protections is included. Any future write operations must be allowlisted, previewed and confirmed individually.

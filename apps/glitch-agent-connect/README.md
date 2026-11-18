# Glitch Agent Connect

Standalone Android app project (Kotlin + Jetpack Compose) for AI provider profiles, MCP connections, Shizuku permission diagnostics and device health snapshots.

## Current scope

- Store a provider URL, model and API key with AES-GCM using a key generated in Android Keystore.
- Connect to MCP Streamable HTTP servers with a user-supplied Bearer token.
- List remote tools and call a selected tool only after the user explicitly presses the call button.
- Require HTTPS for remote MCP servers; plain HTTP is accepted only for loopback addresses.
- Display Shizuku binder and permission state. This build does not run shell commands or change system settings.
- Collect RAM, Battery Saver, battery level and thermal status only when the user taps the diagnostics button.

The provider form stores an OpenAI Chat Completions-compatible profile. Other wire protocols need dedicated adapters. It does not scrape keys from repositories or provide third-party tokens. OAuth requires each provider's own official flow.

## Build

From repository root:

    gradle --no-daemon -p apps/glitch-agent-connect :app:testDebugUnitTest
    gradle --no-daemon -p apps/glitch-agent-connect :app:assembleDebug

APK: apps/glitch-agent-connect/app/build/outputs/apk/debug/app-debug.apk

## Energy policy

No foreground/background service, periodic polling, auto-starting agents or permanent wake lock. MCP is opened only by the user and closed when the Activity leaves the foreground. HTTP calls have bounded timeouts. Device diagnostics are on-demand.

## Device-control boundary

Shizuku permissions differ between ADB and root and between Android versions. This first version checks permission and UID only. Future write operations must be allowlisted, previewed and confirmed individually, with a visible audit record and disconnect control.

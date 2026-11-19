# Glitch Agent Connect

Standalone Android app project (Kotlin + Jetpack Compose) for AI provider connections, MCP tools, Shizuku permission diagnostics, device health snapshots and remote coding-agent handoff.

## Current scope

- Store provider URL, model and API key with AES-GCM using a key generated in Android Keystore.
- Send bounded, user-triggered test requests using OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic Messages or Gemini generateContent protocols. OpenAI-compatible endpoints include many hosted and local services.
- Connect to remote MCP Streamable HTTP servers with a user-supplied Bearer token. The app displays each discovered tool's description and input schema, restricts invocation to tools returned by that connection, and requires a separate confirmation before each call. JSON arguments are capped at 16 KB. Bearer tokens are not forwarded across redirects.
- Manually select a discovered MCP tool, edit its JSON arguments, and invoke it after reviewing and approving that exact call.
- OpenAI Chat Completions-compatible providers can receive the connected MCP tool catalog (up to 50 tools, 64 KB of schema JSON total) and propose one function call per turn. Agent Connect shows the model's exact tool name, description, schema and arguments, then requires a separate approval before calling it. Tool schemas are capped at 6 KB each; arguments at 16 KB. The result is returned to the provider for one follow-up answer. Multiple simultaneous calls and autonomous multi-step loops are deliberately not enabled.
- Changing the endpoint, Bearer token, provider URL, model, API key or prompt clears any pending tool proposal and its approval. Tool descriptions and results are treated as untrusted data in model instructions.
- Any change to the provider settings, prompt or MCP endpoint/token clears a pending approval.
- Anthropic Messages, Gemini generateContent and OpenAI Responses currently support text requests only; their native tool-calling adapters are not yet implemented.
- Optionally host a local MCP server at `http://127.0.0.1:8766/mcp` with a random Bearer token.
- Local MCP tools expose on-demand device diagnostics (including the safe recommendations) and Shizuku permission status.
- A local MCP tool can propose opening a whitelisted Android Settings screen; the user must confirm inside the app before the screen is opened.
- Display Shizuku binder and permission state. This build does not run shell commands or directly change system settings.
- Take a one-time snapshot of available RAM, battery saver, charge and thermal status. Generate conservative recommendations for high temperature, low memory and low charge; these are advice only and never alter device settings.

The built-in provider client supports four wire protocols: OpenAI Responses API, OpenAI Chat Completions-compatible (including gateways such as OpenRouter and xAI where configured), Anthropic Messages and Gemini generateContent. Other API formats need a dedicated adapter or gateway. MCP can connect to tools exposed by other applications when they provide an API, MCP server or supported plugin. The app does not scrape API keys from repositories or provide third-party tokens. OAuth requires each provider's own official flow.

## OpenCode Server

- Connect to an OpenCode Server using its HTTPS URL, username (normally `opencode`) and server password. The server password is encrypted through Android Keystore.
- Check `/api/info`, create a session, submit a user-approved coding task through the session prompt API and request recent assistant messages.
- The connector does not call OpenCode shell or command endpoints directly. The remote OpenCode server and its configured agent still control their own workspace tools and permissions; review those settings and all file changes in the remote workspace.
- For the Codespaces example in `glitchbpn16-sys/OpenCode-Cloud`, the configured server uses port 4096. The forwarded URL must be supplied by the user and protected by HTTPS/Basic Auth.
- Coding tasks run on the remote server, not on the Android phone. Requests are submitted only after the user presses the send button.

## Build

Toolchain: Android Gradle Plugin 9.3.1, Kotlin/Compose Compiler 2.4.21, Gradle 9.7.0, JDK 17 and Android SDK 37. The project temporarily opts out of AGP built-in Kotlin so the compiler version matches MCP Kotlin SDK 0.16.0.

From repository root:

    gradle --no-daemon -p apps/glitch-agent-connect :app:testDebugUnitTest
    gradle --no-daemon -p apps/glitch-agent-connect :app:assembleDebug

APK: `apps/glitch-agent-connect/app/build/outputs/apk/debug/app-debug.apk`.

## Energy policy

No periodic polling, auto-starting agents or permanent wake lock. Remote MCP is connected only on demand and disconnects when the Activity leaves the foreground. The optional loopback MCP server is manually started and stops when the Activity leaves the foreground. HTTP requests have bounded timeouts. MCP sessions are limited to two with a short idle timeout. Device diagnostics are on-demand.

## Device-control boundary

Shizuku permissions differ between ADB and root and between Android versions. This version reads permission and UID only. Remote agents can propose opening a small set of Android Settings screens, but cannot apply settings, execute arbitrary shell commands, access private app data or flash firmware. No automated bootloader unlocking or bypassing device protections is included. Any future write operations must be allowlisted, previewed and confirmed individually.

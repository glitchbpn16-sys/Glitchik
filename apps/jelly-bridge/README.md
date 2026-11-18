# Jelly Bridge

Standalone Android video workflow app and local MCP server.

## MVP scope

- Pick a video using Android Storage Access Framework.
- Read duration metadata on demand.
- Trim a selected interval and export to a new file.
- Keep the original source unchanged.
- Show export progress while the user keeps the editor open; allow cancellation.
- Expose two MCP tools over Streamable HTTP: `get_editor_status` and `propose_trim`.
- The AI tool can propose trim timestamps, but it cannot start an export. The user must review and accept the proposal in the app.
- MCP server listens on loopback only, uses a random Bearer token and runs only while the app is foregrounded.

## Build

From repository root:

    gradle --no-daemon -p apps/jelly-bridge :app:testDebugUnitTest
    gradle --no-daemon -p apps/jelly-bridge :app:assembleDebug

APK: apps/jelly-bridge/app/build/outputs/apk/debug/app-debug.apk

## Current limitations

This is an editor core, not a replacement for CapCut or a complete multi-track NLE yet. The first version implements clip trimming and an agent proposal protocol. Additional transforms (scale, rotate, speed, caption/overlay/audio tracks), preview renderer and editor-specific adapters need separate verified modules. Third-party editors can only be controlled through documented public APIs or intents; no private app data or UI automation is assumed.

## Energy profile

No background media scan, no continuous full-resolution preview decode, no permanent wake lock, and one export at a time. Timeline thumbnails are not generated in the background. The progress loop runs only while a user-started export is active and the screen is foregrounded. Closing the app cancels export. Thermal-aware quality fallback is a planned follow-up; no battery percentage or temperature claim is made without device testing.

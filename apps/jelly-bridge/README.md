# Jelly Bridge

Standalone Android video workflow app and local MCP server.

## MVP scope

- Pick a video using Android Storage Access Framework and retain the URI read permission where the provider supports it.
- Read display name and duration metadata on demand.
- Validate a trim interval and export the selected clip to a new MP4 file through Media3 Transformer.
- Keep the original source unchanged. The output location is chosen through Android's document picker.
- Show export progress while the editor is visible; allow cancellation.
- Share a completed export through Android Sharesheet with a compatible editor or media app.
- Expose two MCP tools over Streamable HTTP: `get_editor_status` and `propose_trim`.
- The AI tool can propose trim timestamps, but it cannot start an export. The user must review and accept the proposal in the app.
- MCP server listens on loopback only, uses a random Bearer token and is started only by the user. An Android special-use foreground service keeps it available with a persistent notification while the user switches to Agent Connect; it performs no periodic work and can be stopped from the notification or app.
- Export start is refused when Android reports severe thermal status or above.

## Build

From repository root:

    gradle --no-daemon -p apps/jelly-bridge :app:testDebugUnitTest
    gradle --no-daemon -p apps/jelly-bridge :app:assembleDebug

APK: `apps/jelly-bridge/app/build/outputs/apk/debug/app-debug.apk`.

## Current limitations

This is an editor core, not a replacement for CapCut or a complete multi-track NLE yet. The first version implements single-clip trimming, export and an agent proposal protocol. Additional transforms (scale, rotate, speed, caption/overlay/audio tracks), preview renderer and editor-specific adapters need separate verified modules. Third-party editors can only be controlled through documented public APIs or intents; this version hands completed media to the Android Sharesheet instead of automating another editor's UI.

## Energy policy

No background media scan, no continuous full-resolution preview decode, no permanent wake lock, and one export at a time. Timeline thumbnails are not generated in the background. Progress is checked once per second only while a user-started export is active. Moving the app to the background stops the local MCP server and cancels the export. Severe thermal status blocks a new export; no automatic performance or battery changes are made.

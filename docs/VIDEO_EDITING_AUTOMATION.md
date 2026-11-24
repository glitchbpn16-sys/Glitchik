# Free and local video-editing automation options

Checked 2026-11-24. These are external projects and integrations, not code copied into Glitchik. Their licenses, versions and platform limits are kept separate.

## Android-first editor

### Concat

- Project: https://github.com/jub0t/Concat
- Releases: https://github.com/jub0t/Concat/releases
- Latest release found: 0.2.10 (2026-11-11); Android ARM64 APK about 80 MB.
- License: AGPL-3.0-or-later with a plugin exception.
- Project scope: local-first editor for Android, Windows, Linux, macOS and iOS. The project describes multi-track editing, captions, speech models, effects and MCP/CLI automation.
- Verification caveat: the 0.2.10 release notes say the Android APK has not passed automated testing on a real ARM device; the Android CI emulator build uses x86_64. Test on the actual Redmi before relying on it. The Android OpenGL fallback has also had limited hardware validation.

Concat is currently the most promising single editor to test first on the phone because it has both a mobile app and agent-facing automation hooks. Do not merge its GPL/AGPL code into Glitchik without a separate licensing review.

## Windows/Linux local AI-assisted editing

### MakeMyClip Editor

- Project: https://github.com/MakeMyClip/editor
- Latest release found: 0.4.1 (2026-11-07).
- License: MIT.
- Platforms: Windows, Linux and macOS; Node.js 24+.
- Requires FFmpeg (the npm package can download a static build) and can use local `whisper.cpp` for transcription workflows.
- Provides CLI, browser timeline on `127.0.0.1:5573`, and a stdio MCP server. The documented MCP server is launched with `npx -y @makemyclip/editor mcp`.
- Tools include trim, split, concat, transitions, captions from supplied transcript, overlays, speed, silence removal, highlight reel, chroma key, stabilization and render.
- It is local/deterministic; it does not generate new B-roll or replace editorial judgement.

The current Agent Connect MCP client speaks Streamable HTTP, while MakeMyClip's documented MCP entry point is stdio. A transport bridge or a desktop agent that natively supports stdio MCP is required before the two can connect. Do not claim it is already integrated.

The user's PC has a low-memory Pentium/4 GB setup. Use one job at a time, proxy or 720p media, short source clips and no parallel transcription/export. Whisper processing may be slow; it has not been benchmarked on that machine.

## Other free Android editor options

### AbsentMotion

- Project and downloads: https://github.com/Comett1225/AbsentMotion and https://absentmotion.com/
- Android FOSS build: Android 13+, ARM64, Vulkan 1.1 or OpenGL ES 3.0.
- Offline-capable, no account, subscription or ads; local models are optional downloads.
- License: GPL-3.0 for version 5.0+.
- It is a young project and its own README notes missing or incomplete Alight Motion effects.

### OpenCut

- Project and releases: https://github.com/zaitxcode/opencut
- Latest release found: 1.0.3.
- License: MIT.
- Describes a free Android multi-track editor with keyframes, effects, captions/text overlays and export, without account, watermark or subscription.
- It does not provide the same agent-driven editing flow as MakeMyClip/Concat; use it as a manual editing fallback.

## Existing Jelly Bridge status

Jelly Bridge currently remains a small local video workflow tool:
- import a user-selected source video with Android's document picker;
- inspect its display name and duration;
- let an AI propose one trim interval through MCP;
- require approval inside Jelly Bridge;
- export a new MP4 through Media3 Transformer to a newly chosen destination;
- keep the original source unchanged.

It is not yet a full multi-track nonlinear editor, does not perform automatic speech transcription, and does not remotely control CapCut or Alight Motion. Closed editors can only be integrated through their documented public APIs, plugins, intents or supported file formats.

## Practical route

1. Test Concat on the actual phone as the primary all-in-one mobile editor. Treat its Android build as unverified until the device opens it and exports a real sample.
2. Test OpenCut as a lightweight manual fallback and AbsentMotion for motion graphics.
3. Use MakeMyClip on the PC only for deterministic batch trimming/captioning/assembly, after checking CPU/RAM behaviour on a short test clip.
4. Keep Jelly Bridge as the safe Media3 trim/export and approval bridge; expand it only after a verified editor/MCP transport is chosen.
5. A person must review the final render for cut words, incorrect captions, timing, soundtrack permissions and accidental personal information before posting.

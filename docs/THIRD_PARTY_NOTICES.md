# Third-party notices and licence review

**Project licence:** GNU GPL v3.0. See the repository-root `LICENSE`.  
**Scope:** direct dependencies declared in the current `app/build.gradle.kts`, the build plugins in root `build.gradle.kts`, and notable optional/research integrations. This is an inventory for review, not a generated SBOM and not a complete transitive-dependency audit.

## Current direct Android dependencies

| Component / coordinates | Purpose | Upstream licence to retain | Status in current app |
|---|---|---|---|
| AndroidX Activity Compose | Activity integration | Apache-2.0 | Direct dependency |
| Jetpack Compose UI, Foundation, Animation, Material 3, Material Icons | UI and rendering | Apache-2.0 | Direct dependencies |
| AndroidX Media3 ExoPlayer, Session, Database | Playback, MediaSession, cache/database | Apache-2.0 | Direct dependencies |
| AndroidX Room Runtime / KTX / compiler | Local database and migration support | Apache-2.0 | Direct dependencies |
| AndroidX DataStore Preferences | Settings persistence | Apache-2.0 | Direct dependency |
| Coil Compose 3.4.0 | Artwork/image loading | Apache-2.0 | Direct dependency |
| Kotlinx Coroutines Android 1.10.2 | Async work and Flow | Apache-2.0 | Direct dependency |
| Google Guava Android 33.4.8-android | Collections/runtime utilities | Apache-2.0 | Direct dependency; review transitive notices |
| Google Play Services Auth 22.0.0 | Google account authorisation flow | Check the exact Maven artifact's published licence and bundled notices before redistribution | Direct dependency |
| JUnit 4.13.2 | Unit tests | EPL-1.0 (see upstream JUnit notices) | Test dependency |
| Android Gradle Plugin / Kotlin Compose plugin / KSP | Build tooling | Verify exact plugin distribution notices; upstream projects use Apache-2.0 | Build-time plugins, not bundled app features |

Android platform APIs such as MediaStore, MediaMetadataRetriever, AudioTrack, DownloadManager and the system Equalizer are supplied by the Android platform and are not copied into this repository as application libraries.

## Current provider/extractor status

| Project / service | Licence / terms | Current status in this branch |
|---|---|---|
| Audius public API | API/service terms apply separately from app source licence | Native Bloobbyfy adapter; public catalogue search and provider-issued stream endpoint |
| Radio Browser API | API/service terms and station-level rights apply | Native Bloobbyfy adapter; station discovery and HTTPS stream resolution |
| NewPipe Extractor | GPL-3.0; check exact upstream tag and its bundled notices | Catalogued as an optional candidate; not declared in this branch's Gradle dependencies |
| yt-dlp | Unlicense for its source; release bundles and dependencies can carry separate licences, including GPL components | Research candidate only; not bundled in the Android app |
| Streamlink | BSD-2-Clause | Research candidate only; Python engine, not bundled |
| YouTube.js / youtubei.js | MIT | Research candidate only; unofficial API surface, not bundled |
| ytmusicapi | MIT | Research candidate only; unofficial API surface, not bundled |
| spotDL | MIT | Research/matching candidate only; does not provide Spotify audio |
| Spotube | AGPL-3.0-or-later | Architecture research only; not copied or bundled |
| FFmpeg | LGPL-2.1-or-later by default; GPL-2.0-or-later when GPL-enabled components/options are enabled | Not bundled in the current Android app |
| Invidious | AGPL-3.0 | Research only; not bundled |
| PeerTube | Server project AGPL-3.0; each instance's files/API terms and media licences apply | Bloobbyfy talks to an instance API; no PeerTube server code is bundled |

The extractor research inventory and proposed adapter slots are documented in [EXTRACTOR_ENGINE_CATALOG.md](EXTRACTOR_ENGINE_CATALOG.md).

## Assets and branding

The current Bloobby renderer is drawn in Kotlin/Compose Canvas code. It does not bundle Kirby artwork, Kirby audio, game screenshots, or third-party mascot art. The sound engine synthesizes short original tones at runtime and does not bundle existing character voice samples.

For any later font, icon, image, sound, animation, or sample-track asset, add its creator, exact source, licence identifier, source URL, required attribution, modification notes, and a copy of the licence/notice before including it in a distributable build. Do not assume that an asset is free to redistribute merely because it can be downloaded or is present in a public repository.

## Release checklist

Before publishing an APK/AAB or source bundle:

1. Resolve the exact version and licence of every direct and transitive dependency using the actual resolved Gradle graph.
2. Generate and publish an SBOM for the release build.
3. Include required Apache, MIT, BSD, EPL, MPL, GPL, and other licence/NOTICE texts for every shipped component.
4. Re-check the exact licence and dependency tree for optional extractors and native binaries; do not ship research candidates implicitly.
5. Verify the origin and licence of all fonts, icons, images, sounds, sample media, and generated assets.
6. Keep the project's GPL-3.0 obligations separate from the service/API terms governing any remote catalogue or media.

An entry in this file is not a warranty of compatibility or a substitute for the complete licence text shipped by the upstream project.

# Bloobbyfy — Extractor Engine Catalog

**Reviewed:** 2026-12-07  
**Repository:** `glitchbpn16-sys/Glitchik`  
**Application identity:** Bloobbyfy  
**Mascot identity:** Bloobby

This is a curated engineering inventory of relevant, publicly discoverable engines. It is not a claim that every extractor ever published is listed or that every website supported by a project may legally be used in Bloobbyfy. Site support is volatile. Re-check the upstream license, release, dependencies and provider rules before every dependency update.

## Current code in the integration branch

| Component | Current state | Source location |
|---|---|---|
| Extractor contract and capability model | Implemented | `app/src/main/java/com/glitchik/app/extractor/ExtractorPlugin.kt` |
| Thread-safe registry, duplicate-ID rejection, bounded timeouts, cancellation propagation, result ownership validation | Implemented | `.../ExtractorPluginRegistry.kt` |
| Audius public catalog and HTTPS stream adapter | Implemented | `.../OpenCatalogExtractorPlugins.kt` |
| Radio Browser station search and resolver | Implemented | `.../OpenCatalogExtractorPlugins.kt` |
| Metadata-only cross-provider match ranking | Implemented; does not authorize audio transfer | `.../TrackMapper.kt` |
| Media3 cache and playback pipeline | Implemented in the branch; 512 MiB configured cache | `app/src/main/java/com/glitchik/app/player/CacheManager.kt` |
| NewPipe Extractor | Present on separate draft integration PR/branch, not this branch's build graph | `integration/newpipe-22-themes`, PR #23 |
| yt-dlp / Streamlink / FFmpeg | Not bundled in the Android app | Candidate engines below |

The plugin interface intentionally exposes catalog search and public direct audio stream resolution. It is not a general arbitrary-URL downloader, credential collector, DRM handler or website-page scraping permission.

## Extractor and engine candidates

| Project | Upstream | License | Status / role | Bloobbyfy integration point |
|---|---|---|---|---|
| NewPipe Extractor | https://github.com/TeamNewPipe/NewPipeExtractor | GPL-3.0 (verify the exact tag and transitive notices) | Active Java extraction library. Public metadata/catalog parsing for supported sites including YouTube, SoundCloud, PeerTube and Bandcamp. Support and returned fields change with site updates. | Best native-Java candidate for an optional metadata/catalog adapter. The separate PR uses v0.27.1. Keep provider-specific capabilities isolated; do not use it to defeat ads, subscriptions, DRM, private access or download controls. |
| Spotube | https://github.com/team-spotube/spotube | AGPL-3.0-or-later | Active cross-platform music client; latest release seen in this review: v5.1.0 (14 Nov 2026). Includes audio-source and metadata plugin architecture; it is an application, not a standalone extractor library. | Architecture research only. Reuse neither source nor plugin runtime without accepting AGPL obligations and auditing the plugin sandbox. The independent Bloobbyfy adapter contract is the integration target. |
| yt-dlp | https://github.com/yt-dlp/yt-dlp | Unlicense for source; release bundles may include other licenses, and PyInstaller bundles may be GPL-3.0-or-later | Active Python command-line media extractor with a large, changing site matrix. Latest release seen in this review: 2026.12.06. Not an Android library; needs a Python/runtime and substantial packaging work. | Optional external/backend adapter for content the user is authorized to retrieve. Do not embed a generic protected-stream downloader in the Android app or route protected streaming pages through it. Audit the exact artifact and THIRD_PARTY_LICENSES before distribution. |
| Streamlink | https://github.com/streamlink/streamlink | BSD-2-Clause | Active Python engine focused on live streams and service plugins; latest release seen: 8.6.3. Not a native Android SDK. | Optional server/desktop live-stream resolver for sources that explicitly permit external playback. Expose only its resolved public live-stream URL through a provider adapter. |
| YouTube.js / youtubei.js | https://github.com/LuanRT/YouTube.js | MIT | Active JavaScript client for YouTube's internal Innertube API; latest release seen: 18.3.0. Unofficial/private API surface; not an official YouTube Data API or Android-native SDK. | Research only. Do not make this an app-critical provider or rely on private endpoints for account/media access. Prefer official YouTube surfaces and APIs. |
| ytmusicapi | https://github.com/sigma67/ytmusicapi | MIT | Active Python library for an unofficial YouTube Music web API; latest release seen: 1.12.3. Uses web-client emulation and cookie-based account authentication in some workflows. | Not for embedding user cookies or reproducing private web-client requests in Android. Keep as research only; use approved account flows and source handoff. |
| spotDL | https://github.com/spotDL/spotify-downloader | MIT | Active Python application; latest release seen: 4.6.0. Uses Spotify metadata/search and matches tracks to other audio sources; it does not provide Spotify audio bytes. | Metadata/matching research only. A match is not proof of same master recording, same rights or download permission. Bloobbyfy's `TrackMapper` is the safer metadata-only implementation. |
| Invidious | https://github.com/iv-org/invidious | AGPL-3.0 | Active alternative YouTube frontend with a server API. Instance availability and API behavior vary. | Do not depend on random public instances or proxy their protected streams. At most, research public metadata; official YouTube handoff remains preferred. AGPL network/service obligations need separate review. |
| FFmpeg | https://github.com/FFmpeg/FFmpeg | LGPL-2.1-or-later by default; GPL-2.0-or-later when GPL components/options are enabled | Active media processing and demux/codec engine; not a website extractor. Exact build flags determine obligations. | Optional native media utility for formats Media3 cannot handle. Prefer AndroidX Media3 first; ship FFmpeg only with a reproducible LGPL/GPL build, notices and corresponding-source compliance. |
| TagLib | https://github.com/taglib/taglib | LGPL-2.1-or-later / MPL-1.1 dual licensing (verify selected distribution path) | Audio metadata/tag reader and writer, not a streaming-site extractor. | Optional local-file tag adapter only if Android platform metadata is insufficient. Keep file access permission-scoped. |
| Android MediaMetadataRetriever | Android platform API | Android SDK/platform terms | Built-in metadata/artwork/duration retrieval for local media. | Current first-choice local metadata extraction. Use bounded background work and handle malformed tags/unsupported containers. |
| AndroidX Media3 ExoPlayer | https://github.com/androidx/media | Apache-2.0 | Playback, caching, metadata, progressive, HLS and DASH media-source handling; not a page-to-stream scraper. | Current player engine and cache pipeline. Resolve only authorized media URLs, keep per-provider source identity and don't convert service permalinks into media URLs. |
| Audius API adapter | https://audius.org/ and https://docs.audius.org/ | Public API terms; not a bundled extractor library | Public catalog search and provider-issued audio stream endpoint. Already implemented in this branch. | Existing `AudiusExtractorPlugin`; preserve API attribution, rate limits and current API rules. |
| Radio Browser API adapter | https://www.radio-browser.info/ | Public service API terms; station stream rights remain station-specific | Internet-radio discovery and HTTPS stream resolution. Already implemented in this branch. | Existing `RadioBrowserExtractorPlugin`; honor station-click reporting, validate URL and codec, handle dead stations and redirects conservatively. |
| PeerTube REST API | https://docs.joinpeertube.org/api-rest-reference.html | API access under the selected instance's terms; server project is AGPL-3.0 | Federated video catalogue and instance-provided file/stream metadata; no single universal extractor SDK. | Separate `PeerTubeProvider` for discovery and provider-returned files only where the instance/license allows playback or saving. Never assume every file is downloadable. |

## Recommended adapter shape

Keep one provider adapter per source family. The app must query declared capabilities instead of guessing from a returned URL.

- `CATALOG_SEARCH`: search/list metadata only.
- `METADATA`: resolve title, artist, album, duration, source permalink and artwork attribution.
- `PUBLIC_AUDIO_STREAM`: return a provider-issued, authorized direct audio URL for Media3.
- `LIVE_AUDIO_STREAM`: return a public live radio stream with format/expiry metadata.
- `LYRICS`: obtain lyrics only from a source that permits the specific use; keep licensing/attribution with the lyric record.
- `OFFLINE_SAVE`: present only when the provider explicitly permits file saving to this app/account.
- `EXTERNAL_HANDOFF`: open an official app/site when in-app playback is unavailable.

Do not infer `OFFLINE_SAVE` from `PUBLIC_AUDIO_STREAM`, a metadata match, an HLS/DASH URL or a service permalink. Do not persist short-lived signed stream URLs in the local library or durable queue.

## Security requirements before enabling any new adapter

1. Validate scheme, hostname, port and URL length. Reject user-info, credentials in URLs, localhost/private/link-local/reserved IP ranges and unexpected host changes.
2. Disable automatic redirects by default. If the provider legitimately redirects, allow only a bounded redirect count and revalidate every hop, DNS result and final URL.
3. Bound connection/read timeouts, response bytes, JSON depth/array counts, artwork dimensions, metadata text lengths and concurrent work.
4. Treat all provider responses, filenames, MIME types and content-length values as untrusted. Verify the downloaded file signature after a user-authorized direct-file download.
5. Enforce per-provider rate limits and cancellation. One provider timeout must not block local playback or other provider results.
6. Use Android Keystore-backed token storage. Never put client secrets, refresh tokens or cookies in source, BuildConfig, URLs, logs, crash reports or backup data.
7. Test expired tokens, malformed JSON, empty search results, huge payloads, redirects, DNS changes, timeouts, 429/5xx, cancellation, unavailable tracks, device rotation/process death, low storage and 10,000+ local items.
8. Pin versions. Generate an SBOM and preserve notices/source-offer obligations for every shipped binary and transitive dependency.

## Explicit exclusions

Bloobbyfy will not remove advertisements, bypass subscription tiers, defeat DRM, replay private endpoints, scrape a service's authenticated pages, copy protected streams, or make offline copies where the provider does not grant that capability. A public GitHub repository, an MIT/Apache/GPL license, or the ability to resolve a stream does not grant rights to a provider's catalogue.

## Why this is a curated catalog, not "every extractor"

Extractor projects add/remove site support frequently, and there is no central complete registry. The stable engineering unit is the adapter contract plus a dated upstream review, not an unbounded list of website-specific plugins. Add a project only after its exact source, license, build artifact, supported runtime, provider permission and regression tests have been reviewed.

# Third-party software notices — preliminary inventory

Glitchik application source is distributed under GNU GPL version 3 (see [LICENSE](../LICENSE)). That licence applies to the Glitchik source code; it does not license users' audio files, third-party service content, or independently licensed assets.

The following is an initial manual inventory based on the declarations in `app/build.gradle.kts` as of 2 November 2026. It is not a complete software bill of materials and does not replace verification of every resolved transitive dependency.

| Component / group | Declared version | Licence family (verify release notices) | Use |
|---|---:|---|---|
| AndroidX Activity Compose | 1.13.0 | Apache-2.0 | Activity integration |
| Jetpack Compose BOM and Compose UI/Foundation/Animation | 2026.09.00 BOM | Apache-2.0 | Native UI |
| Material 3 | 1.5.0-beta02 | Apache-2.0 | Material 3 / Expressive components |
| Material Icons Extended | Compose BOM-managed | Apache-2.0 | UI icons |
| Coil Compose | 3.4.0 | Apache-2.0 | Artwork loading |
| AndroidX Media3 ExoPlayer | 1.11.1 | Apache-2.0 | Local audio and user-authorised direct HTTPS stream playback |
| AndroidX Media3 Session | 1.11.1 | Apache-2.0 | MediaSessionService and system controls |
| Google Guava Android | 33.4.8-android | Apache-2.0 | ListenableFuture support |
| kotlinx-coroutines-android | 1.10.2 | Apache-2.0 | Asynchronous tasks |
| AndroidX Preferences DataStore | 1.3.0 | Apache-2.0 | Local settings |
| AndroidX Room runtime / KTX / compiler | 2.8.5 | Apache-2.0 | Local library database |
| KSP Gradle plugin | 2.3.10 | Apache-2.0 | Room code generation |

## Release requirements

Before distributing an APK:
1. Resolve and archive the complete dependency graph for the exact release build.
2. Generate a machine-readable SBOM and a complete licence report, including transitive dependencies.
3. Retain each component's required copyright, licence and notice files.
4. Verify all app icons, images, fonts, audio, demo tracks, screenshots and other assets separately; dependencies do not cover asset rights.
5. Re-run this inventory whenever dependency versions change.

Do not describe this preliminary list as a complete licence audit. No third-party music catalogue, artwork collection or streaming-service content is bundled with the current source tree.


## 0.9.2 profile and playback additions

The expanded theme catalogue consists of independently authored Glitchik colour tokens, panel treatments, and component geometry. No source code, artwork, fonts, logos, sound effects, or media from named visual references is bundled. These names do not imply partnership or endorsement.

The sleep timer uses the existing Kotlin coroutines dependency. Track sharing uses the Android platform share chooser and passes text metadata only. No new third-party dependency was added for these actions. The complete resolved dependency tree and transitive notices still require a release SBOM review.

## Online catalogue and SponsorBlock data

- Internet Archive: Glitchik uses the public Advanced Search and item metadata endpoints for discovery and file-manifest lookup. Search results are filtered by recognised Creative Commons / Public Domain identifiers. The rights metadata is supplied by the archive item uploader and is not an independent guarantee that a specific file is authorised for copying or redistribution. Users are directed to the item rights page before downloading.
- SponsorBlock API/database: SponsorBlock contributors, CC BY-NC-SA 4.0. Glitchik makes read-only segment lookups, displays contributor attribution and does not automate segment submissions or votes. The non-commercial and share-alike requirements must be respected in distribution and use. API documentation: https://wiki.sponsor.ajay.app/w/API_Docs ; licence: https://github.com/ajayyy/SponsorBlock/blob/master/LICENSE.
- AndroidX Media3 UI: Google/AndroidX, Apache License 2.0; used by the archive video player.

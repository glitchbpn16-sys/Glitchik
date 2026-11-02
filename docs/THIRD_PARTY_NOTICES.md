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

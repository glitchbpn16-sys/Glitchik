# Glitchik — Clean-room integration plan

## Baseline

This integration line builds on Glitchik 0.15.0 and the 0.16.0 provider contracts. The existing Media3
playback service, local library, queue persistence, playlists, listening
history, and device-backed equalizer remain the baseline. Provider work must
not regress local playback or background playback.

## Clean-room procedure

1. Identify each referenced app precisely (official project page, source
   repository, release page, and license).
2. Record observable product requirements and public documentation only.
3. Write an independent feature specification without copying source files,
   private assets, private endpoints, tokens, or proprietary implementation.
4. Audit each source license before considering any code reuse. This project
   uses an independent implementation by default.
5. Implement a provider adapter against documented and authorized APIs.
6. Test capability boundaries, authentication expiry, rate limits, errors,
   offline behavior, and Android lifecycle behavior.
7. Keep provider-specific data and playback controls isolated from the local
   Media3 queue unless the provider explicitly permits the operation.

## Provider boundaries

| Source | Intended Glitchik role | Boundary |
|---|---|---|
| Local files | Full playback through Media3 | Existing local library and queue |
| Spotify | Catalog metadata, user library features, and permitted remote control | Web API playback control targets an active Spotify client; it is not a general right to receive Spotify audio in Glitchik |
| YouTube / YouTube Music | Official catalog/search metadata where authorized; hand off playback to official YouTube surfaces | YouTube Data API is not a YouTube Music audio-streaming API |
| SoundCloud | Search, account/library features, and playback only where the registered app and API access explicitly permit it | OAuth 2.1 PKCE, app registration, rate limits, and endpoint permissions apply |
| Audius | Public catalogue search and track streaming via the documented API | Public read endpoints do not need a private secret; user-write actions require Audius credentials and OAuth scopes |
| Radio Browser | Public radio station discovery and stream playback | Respect the click-counter endpoint; only HTTPS, non-HLS streams are admitted by the current Android adapter |

A source may be searchable without being playable inside Glitchik. A source
may support remote playback control without exposing audio bytes to Glitchik.
The UI must show these differences honestly.

## Unified experience

- One search screen can query multiple enabled providers.
- Results retain their provider identity and canonical source link.
- The player queue stores provider identity and source IDs; it does not merge
  protected provider streams into a cross-service audio stream.
- Local files remain playable when every online provider is disconnected.
- Provider failures are isolated: one provider timing out must not block local
  playback or other provider results.
- OAuth tokens are stored using Android Keystore-backed encryption; client
  secrets must never be embedded in the APK.
- No credentials, API keys, or personal tokens are committed to Git.

## Clean-room and licensing exclusions

Do not copy proprietary code, UI assets, logos, fonts, or exact screen layouts.
Do not reuse code under a license that is incompatible with Glitchik's chosen
distribution model. In particular, inspect the exact license and obligations
before using any third-party implementation. A public repository is not
automatically permissively licensed.

No DRM circumvention, private API scraping, stream extraction from service
pages, ad removal, or provider subscription bypass is part of this project.

## Next implementation stages

1. Provider models and the adapter boundary — completed in 0.16.0.
2. Add independent OAuth flows and token storage per provider.
3. Implement Spotify metadata/search and permitted remote-control features.
4. Implement SoundCloud features available to the registered application.
5. Keep YouTube search/metadata distinct from playback; hand off to official
   playback surfaces.
6. Add unified search, provider-aware queue entries, and integration tests.
7. Migrate persistence to Room/DataStore without breaking existing user data.
8. Refactor the large Compose activity into feature screens and state holders.

## Information needed for exact app research

Some supplied names are ambiguous or have multiple unrelated matches. Use
official store or repository links to identify the exact Mel, My Spoty, Lira,
Spotiwow, Musify, MusicOS 26, Pixel Player, Youma Player, Raze, Blazify,
Oltify, Square, Rustify, SimpMusic, Namida, Spotofy, Convex, and Note projects.

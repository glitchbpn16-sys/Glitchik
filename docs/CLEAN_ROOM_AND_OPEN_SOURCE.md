# Clean-room and third-party component policy

## Purpose

Glitchik may reuse independently developed open-source libraries under compatible licences. It must not copy proprietary application source code, artwork, logos, sound effects, distinctive screen layouts, or undocumented private APIs.

## Clean-room workflow for service-inspired features

1. Write a behavior-only requirements brief using public documentation, user-visible capabilities, and the product's own goals. Do not include source code, decompiled code, proprietary assets, or copied UI measurements.
2. Record the public sources consulted, their terms, and the exact permitted API surface.
3. Implement the feature independently using Glitchik's own architecture, naming, visual language, and tests. For a stricter clean-room exercise, the implementation author should work only from the behavior brief, not from any inspected proprietary code.
4. Compare only functional outcomes and public API behavior. Do not compare source text, private implementation details, or pixel-perfect screens.
5. Keep a provenance record for every reused dependency and retain the required notices and licence texts.
6. If a provider's terms do not permit the intended behavior, do not implement it through workarounds. Keep that service in its official app or use a permitted integration.

A clean-room process is a risk-reduction technique, not a guarantee that an implementation is lawful in every jurisdiction.

## First adopted open-source component

- Project: Coil
- Repository: https://github.com/coil-kt/coil
- Version: 3.4.0
- Licence: Apache License 2.0
- Use in Glitchik: Compose image loading for embedded/local album artwork in the now-playing screen.
- Network image fetching is not enabled by this dependency declaration; the initial integration is intended for local/content URIs exposed by Android media metadata.
- The dependency is used as a library; Coil source code is not copied into Glitchik.

## Original implementation

The player screens, Blobby mascot, theme tokens, navigation, and download authorization checks are Glitchik code. Service-inspired designs are expressed through generic design tokens and original layouts rather than reproductions of proprietary applications.


## Reuse decisions for the first persistence milestone

The code audit considered the public repositories Rhythm, PixelPlayerOSS, InnerTune, and Resonate as possible accelerators. No source files, UI layouts, artwork, or application-specific implementations from those projects were copied into this milestone. Rhythm, PixelPlayerOSS, and InnerTune declare GPL-family licensing; Resonate declares MIT. They remain reference material only. Glitchik's persistence layer is implemented against the public AndroidX APIs instead.

- AndroidX Preferences DataStore 1.3.0: persists the three existing appearance choices and migrates the legacy SharedPreferences keys.
- AndroidX Room 2.8.5: stores local file URI strings and basic metadata for the library.
- KSP 2.3.10: generates Room implementations; it is aligned with the project's Kotlin 2.3.x toolchain.

These dependencies are separate libraries, not copied project source. Their own license notices and transitive dependencies must be retained in the final notices review.


## Additional behavior references requested for future Glitchik work

The following products may be observed only as public, user-visible behavior references when preparing feature briefs. Their source code, decompiled output, private APIs, logos, artwork, sounds, text, and distinctive screen compositions are not implementation material:

- Koda
- Square
- MySpoti
- SoundCloud
- YouTube Music
- Spotify
- Steam
- Discord
- VK
- Telegram
- Pixel Player
- Meld
- Yuma Player
- Kitchen Player
- Convx
- Namida Player
- Simple Music
- Music
- Raazi Music Player
- Note
- ProNote
- Clean ROM (generic AOSP style reference only)
- Blazify
- Stash
- YMA
- SPOTUI
- Musify
- MusicPS 26
- Lyra

The newly added player-inspired profiles are independently authored palettes and layout tokens. No implementation source, screenshots, logos, proprietary assets, fonts, sounds, or copied UI code from these products was imported into Glitchik. The Clean ROM entry is a theme profile only; it is not a firmware image or ROM port. The Kitchen Player label was not treated as a confirmed standalone music-player codebase; its profile is a generic warm home-audio visual mood.

For each requested feature, first write a neutral behavior brief (for example: "a compact now-playing dock can be moved between supported screen edges") without copying labels, exact spacing, iconography, transitions, or proprietary visual details. Then implement it with Glitchik's own Compose components, names, design tokens, and tests. Record the feature's public reference and the independent implementation commit. If the behavior depends on a service, separately verify that service's current official API and developer terms before connecting it. A public app or an account login screen does not grant permission to scrape, extract streams, bypass DRM, reuse credentials, or impersonate the service.

## Source confidentiality and legal-risk boundaries

- Keep the working repository private while development is in progress; review GitHub organization, collaborator, token, Actions artifact, and release permissions. Do not commit passwords, OAuth client secrets, signing keys, personal data, or provider tokens. Use GitHub Actions secrets for build-time credentials when strictly necessary.
- Private visibility reduces casual access to source; it does not make source impossible to disclose (for example, through collaborators, compromised accounts, screenshots, logs, or distributed APKs). A shipped APK can be inspected to some degree.
- Clean-room notes, original code, dependency notices, and a provenance ledger help demonstrate independent development, but cannot prevent a complaint, legal claim, platform takedown, or GitHub action. No process can honestly guarantee that nobody can sue, request removal, or challenge a project.
- Before public release, review every dependency licence and notice, provider API terms, trademarks, app name, icon, screenshots, and store listing. Avoid implying endorsement or affiliation. For legal threats or contracts, get advice from a qualified lawyer with an adult/guardian involved.

## Blobby character direction

Blobby should remain an original character: a soft, round, pink, squishy blob with its own silhouette, face, animation language, catchphrases, and name. The target is a playful, expressive, occasionally cheeky mascot—not a reproduction of Kirby's character design, animations, catchphrases, sound effects, or recognizable voice. Its voice should be a newly designed high-pitched, bright Russian cartoon voice, generated or performed independently rather than copied or voice-cloned from a game recording.

Personality brief:
- Usually curious, cheerful, and helpful.
- Can be mildly capricious: mock-pout, playful "hmph", pretend to be offended when ignored, or make a short cheeky comment.
- Never insults, threatens, shames, manipulates, or blocks core player controls.
- Has a quiet mode and a mute control; voice lines are short and never play over music without user consent.
- Reactions should be contextual and rate-limited so they do not drain battery or become annoying.

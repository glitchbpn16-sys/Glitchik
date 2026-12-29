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



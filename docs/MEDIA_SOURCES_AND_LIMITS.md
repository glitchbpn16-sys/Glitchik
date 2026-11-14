# Media sources, authentication and download boundaries

This document separates the visual design of Glitchik from actual provider integrations.

## Current implementation

| Source | Current status | Supported behavior |
|---|---|---|
| Files selected by the user | Implemented | Local playback through Media3 |
| Android MediaStore | Implemented | Local audio discovery and library |
| Direct HTTPS media-file URLs | Implemented | Android DownloadManager saves the source file as supplied after the user confirms they have the right to save it |
| YouTube | External handoff only | Search URL opens the official YouTube app or browser |
| Spotify | Not connected | No Spotify OAuth, catalogue search, playlist sync or playback integration in this build |
| SoundCloud | Not connected | No SoundCloud API or account integration in this build |
| Other providers | Not connected | No implied access based on a theme name or a link |

## Provider-specific constraints

### YouTube

YouTube Data API can provide permitted discovery and metadata functions after a registered API client is configured. The YouTube Developer Policies prohibit API clients from downloading, importing, backing up, caching or storing copies of YouTube audiovisual content, or making it available for offline playback, without YouTube's prior written approval. They also prohibit extracting audio/video or offering background playback through the API.

Reference: https://developers.google.com/youtube/terms/developer-policies

For this reason, Glitchik keeps YouTube viewing and its offline features in the official YouTube experience. The app must not scrape pages or extract media streams.

### Spotify

Spotify requires use of its Developer Agreement and documented platform. The current Developer Terms distinguish Streaming from non-streaming applications and define limited caching rules. The terms describe conditional, time-limited offline syncing for sound recordings only for Premium subscribers; this is not permission for stream ripping or unrestricted permanent file exports. The platform also requires proper user consent, data minimization, account disconnection and deletion handling.

References:
- https://developer.spotify.com/terms
- https://developer.spotify.com/policy

Potential future work must be based on the approved Spotify API/SDK capabilities and the account/app access Spotify actually grants. No password collection or private endpoint scraping is allowed.

### SoundCloud

SoundCloud requires an app registration and issued client credentials for API access. Its API terms prohibit ripping, capturing or copying User Content and restrict persistent caching/offline access. They also prohibit some alternative on-demand music services that aggregate and stream User Content from multiple uploaders or combine it with other services. An ordinary unified player must not assume that SoundCloud API streams can be mixed into its cross-provider playback queue.

References:
- https://developers.soundcloud.com/docs/api/terms-of-use
- https://developers.soundcloud.com/docs/api/guide

Potential future work must be limited to a specifically approved SoundCloud use case. Otherwise, use an official app handoff or provider-approved embed.

## Authentication and secrets

- Only documented OAuth or provider-approved authorization flows may be used.
- Never ask the user to paste a service password into Glitchik.
- Do not commit client secrets, refresh tokens, API keys or private certificates to Git.
- Store only the minimum tokens needed, using Android Keystore-backed encryption where practical.
- Provide a working disconnect action and remove locally stored provider data when an account is disconnected.
- A source is shown as connected only after a real authorization flow succeeds. No fake connected states.

## Downloads and quality

- Local files are played without Glitchik re-encoding them.
- Direct HTTPS downloads retain the file delivered by the host; the app cannot create higher quality than the source.
- A provider's official offline mode stays inside that provider unless an explicit documented API permission says otherwise.
- Download controls must show source, format, approximate size when available, destination and network setting.
- A universal "download everything" capability is neither technically guaranteed nor a supported product promise. Availability depends on provider rights, source format, region, account access, server limits and device storage.

## Design names

Service names in the Design Studio identify visual inspiration only. They do not claim partnership, endorsement, account linkage, access to the service, or permission to reuse brand assets. Each Glitchik preset must use original layouts, components and artwork.

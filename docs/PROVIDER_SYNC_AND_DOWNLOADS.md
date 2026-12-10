# Provider sync, downloads and advertising policy

## What the app stores

Glitchik can keep provider *metadata* on the device so a synced list is still visible after the app is closed:

- Spotify: the currently implemented account sync is the user's Liked Songs / saved tracks list. Track title, artists, album, provider URL and added timestamp are stored in the app's private files. OAuth tokens remain in the existing Android Keystore-backed store.
- SoundCloud: the currently implemented account sync is the user's liked tracks list. Track title, artist, artwork, duration, permalink and the provider's playback/download flags are stored in the app's private files. OAuth tokens remain in the existing Android Keystore-backed store.
- A successful sync replaces the previous metadata snapshot atomically. A failed sync does not intentionally erase the last good snapshot. Disconnect removes that provider's cached list and local credentials.
- This is device-local metadata sync, not a Glitchik cloud account and not an audio-file mirror.

## Playback and downloads

| Source | Playback in Glitchik | Offline download |
| --- | --- | --- |
| Local files | Media3 / PlaybackService | Already local; user controls the file |
| Spotify | Official Spotify Connect device; Glitchik sends documented control commands | Not exposed by Spotify Web API; use Spotify's own supported offline feature |
| YouTube / YouTube Music | Official visible YouTube IFrame Player embedded inside Glitchik; public search is metadata-only | No audio separation, background playback, offline copy or page downloading |
| SoundCloud | HTTPS gateway resolves a provider-approved stream when available | Only when the official track data says `downloadable=true` and the API supplies a download URL |
| User-provided direct HTTPS file | DownloadManager saves the original file after the user confirms they have rights | Yes, for content the user is authorized to save |

Glitchik does not turn catalog metadata into playable bytes, cache a temporary playback URL as a permanent download, remove DRM, or circumvent a provider's subscription / download controls.

## Account and API prerequisites

- Spotify's Personal developer tier is intended for personal, non-commercial projects. Current official requirements include a Premium account for the app owner and a maximum of five authorized users. Spotify also limits the available endpoint set. A Glitchik APK cannot remove these service-side requirements. See the [Spotify access tiers](https://developer.spotify.com/personal/documentation/web-api/concepts/access-tiers) and [quota modes](https://developer.spotify.com/documentation/web-api/concepts/quota-modes).
- SoundCloud currently requires an Artist Pro subscription to register a new public API application and receive its Client ID / Client Secret. Keep the Client Secret only in the HTTPS gateway's server-side secret store; never put it in the Android APK. See [SoundCloud app registration](https://developers.soundcloud.com/docs/api/register-app.html) and the [API guide](https://developers.soundcloud.com/docs/api/).
- The YouTube Data API uses API keys for public metadata/search and OAuth 2.0 for private user data such as the authenticated user's playlists. Glitchik's current adapter searches public metadata and plays the selected video through YouTube's visible IFrame Player embedded in the app. It does not sync a private YouTube Music library. The documented YouTube Data API is not an audio-download API. See [YouTube authorization](https://developers.google.com/youtube/data/guides/authentication) and [playlist retrieval](https://developers.google.com/youtube/data/guides/implementation/playlists).

Free access to the Glitchik app does not guarantee free access to another provider's developer API or Premium-only functionality. Do not buy a provider plan just for this project; provider integrations should remain disabled until legitimate credentials and access are available.


## Mobile playback behavior

- YouTube Music and ordinary YouTube results open in an embedded, visible YouTube IFrame Player screen inside Glitchik. This is still YouTube's player, not a decoded Media3 audio stream. The YouTube controls, video, ads, account and embedding restrictions remain controlled by YouTube.
- A video may refuse embedding, be unavailable in the user's region, or be age-restricted. Such a result cannot be forced to play inside the app.
- YouTube playback pauses when the embedded screen is paused or leaves the foreground. Glitchik does not extract or isolate the audio track, suppress ads, make offline copies, or keep YouTube playing as a hidden background player.
- Spotify has its own search filter. Selecting a result sends an official Spotify Connect command to the user's active Spotify device; it does not play raw Spotify audio through Media3.

## Spotify Android redirect

The Android OAuth callback URI used by the current client is:

`com.glitchik.app://spotify/callback`

This exact URI must be registered in the Redirect URIs list for the Spotify Developer app whose Client ID is configured in `SpotifyOAuthClient`. Authorization uses PKCE; the APK does not contain a Spotify Client Secret. If the Dashboard still contains only the previous loopback URI, the callback must be updated before the new flow can finish.

## Advertising

Glitchik itself does not include an ad SDK, ad slots, ad mediation, or a paid app gate. No third-party ads are inserted into the local player. Ads and subscription rules inside Spotify, YouTube, SoundCloud, or their official players remain controlled by those providers. Glitchik does not suppress or bypass them.

## Privacy and storage

Provider credentials are not included in the library metadata snapshots. The library snapshots live in app-private storage and are not uploaded to a Glitchik server. Users can disconnect a provider from its connection screen; this clears the provider's local token and cached metadata. Downloaded files are separate and are not deleted by disconnecting a provider.

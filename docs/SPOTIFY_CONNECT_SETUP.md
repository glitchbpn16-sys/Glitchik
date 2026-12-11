# Spotify Connect setup (Glitchik)

## Exact redirect URI

Register this exact value in Spotify Developer Dashboard for the same app whose Client ID is configured in `SpotifyOAuthClient`:

`com.glitchik.app://spotify/callback`

The value is case-sensitive and must not have a trailing slash. The Android app uses Authorization Code with PKCE and contains no Spotify Client Secret.

## OAuth return path

After consent, Android sends the custom-scheme callback directly to `SpotifyConnectActivity`. The Activity uses `singleTask` and processes both the initial deep-link intent and `onNewIntent`. It validates the saved OAuth `state`, exchanges the authorization code with the encrypted PKCE verifier, and stores tokens using Android Keystore AES-GCM.

If the browser remains on the consent page, verify that the exact URI above is registered for the exact Client ID configured in this build. A different callback URI or different Developer app will not match.

## Requested scopes

- `user-read-private`
- `user-read-email`
- `user-library-read`
- `playlist-read-private`
- `playlist-read-collaborative`
- `user-read-playback-state`
- `user-modify-playback-state`
- `user-read-recently-played`

The app does not request `streaming`: it controls the official Spotify Connect player and does not stream Spotify audio inside Media3 or the Web Playback SDK. The connection screen has an explicit reauthorization action for existing sessions that need a newly added permission.

## Find a song by approximate time

In the Spotify-style shell, open **Найти по времени** from the navigation or use the action beside the **Недавно слушали** shelf. Select a time from today (the default is about one hour ago) and tap **Найти трек**.

Glitchik calls `GET /v1/me/player/recently-played?limit=50` for every search. It compares Spotify's UTC `played_at` timestamps against the selected local time, shows up to five closest plays in chronological order, displays them in the device's local time zone, and links each result back to Spotify. Selecting a result uses the existing Spotify Connect command path; its Spotify button opens the original Spotify track.

The search result is held only in the current screen state. It is not written to Room, the local listening-history database, or the provider-library metadata cache. Spotify's recently-played endpoint does not include podcast episodes and only exposes a limited recent window; when the selected time predates the oldest returned play, Glitchik shows that oldest available time instead of an empty result.

## Connect behavior

Glitchik loads the actual Connect devices exposed by Spotify, displays the active target and can transfer playback to a selected device. Track selection and transport commands use documented Spotify Web API calls. The audio remains in Spotify's official player; Spotify Web API does not provide raw audio bytes for Glitchik/Media3 playback or offline downloads.

Playback control depends on Spotify account eligibility and an active device. Start Spotify on a target device before refreshing the list.

## Security

- PKCE S256 and random state protect the authorization exchange.
- Only the registered callback scheme, host and path are accepted.
- OAuth tokens and pending verifier/state data are encrypted with an Android Keystore AES-GCM key.
- The APK contains no Spotify Client Secret.
- Cached Liked Songs include metadata and artwork URLs, not audio files.

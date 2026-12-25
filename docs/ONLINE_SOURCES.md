# Glitchik online sources

Glitchik's Search screen sends one query to the configured provider APIs and renders normalized results in the native Compose UI. Providers do not all grant the same playback rights.

## Spotify

1. Open **Settings → Connect Spotify** and complete Authorization Code + PKCE.
2. Search for tracks from the main **Search** tab.
3. Spotify results contain catalog metadata: title, artists, album, artwork and official track link.
4. Tapping a Spotify result only starts a local file when Glitchik finds a conservative title + artist match in the device library. Otherwise Glitchik explains that the Spotify API did not provide an audio stream.

The Spotify Web API does not provide a third-party app with protected track audio bytes for Media3. The former embedded Web Playback SDK screen has been removed; there is no fake in-app Spotify playback control.

## YouTube music-category videos

1. Create a Google Cloud project and enable **YouTube Data API v3**.
2. Create an API key and restrict it to the YouTube Data API and the Android application signing identity used for the installed build.
3. Enter the key in **Settings → Online sources → YouTube Data API v3 key**.
4. Save, then search in the main **Search** tab.

The adapter uses the official YouTube Data API video search with category ID 10 (Music), returning title, channel and thumbnail metadata. This is not a private YouTube Music catalog API, and it does not return media files or audio streams. Opening a result uses the official YouTube app/site. Glitchik does not extract audio, download videos, or provide YouTube background audio.

The Google API key is a client-side identifier, not a client secret. Restrict it in Google Cloud rather than treating it as a private credential.

## SoundCloud

The SoundCloud client in the APK calls a small HTTPS gateway. This keeps SoundCloud's Client Secret out of the Android package.

### API access prerequisite

SoundCloud currently requires an **Artist Pro** subscription to register a new public API application and obtain a Client ID/Client Secret. Do not purchase a subscription only to enable Glitchik; configure this integration only if legitimate API credentials are already available to you.

### Deploy the gateway

1. Deploy the Cloudflare Worker in \`backend/soundcloud-gateway\`.
2. Store \`SC_CLIENT_ID\` and \`SC_CLIENT_SECRET\` with Wrangler secrets. Never put either value in Android settings, app source, GitHub commits or chat.
3. Configure the deployed Worker to serve:
   - \`GET /api/soundcloud/search?q=...\`
   - \`GET /api/soundcloud/tracks/{track-urn}/stream\`
4. Enter only the Worker's HTTPS base URL in **Settings → Online sources → SoundCloud gateway HTTPS URL** and save.
5. Search from the main **Search** tab.

The gateway uses SoundCloud's Client Credentials flow for public search and stream URL resolution. It filters to tracks the API marks \`access=playable\`, uses canonical SoundCloud track URNs, and resolves an HLS URL only when the user chooses a track. Glitchik hands the HLS URL to Media3's HLS module; it does not download, rehost or save the media. Access can still be denied by the creator, territory, account entitlement or upstream API.

The player shows SoundCloud attribution and a link to the original track. Expiring SoundCloud stream URLs are excluded from the persisted local queue and local listening history.

## Provider behavior summary

| Provider | Native results | Native Media3 audio |
|---|---|---|
| Spotify | Yes, official Web API | No protected audio stream; a matching local file can play |
| YouTube Data API (Music category videos) | Yes, official Data API | No; open the official YouTube player |
| SoundCloud | Yes, through the gateway | Yes, for public tracks the API marks playable, subject to stream resolution |

Search errors are shown per provider so one unavailable source does not hide successful results from the others.

## Audius

Audius is an open, decentralized music catalog with a public discovery API
that needs no account and no API key (only the `app_name=Glitchik`
attribution parameter). The `:extractors` module implements it:

- Home shows the weekly trending chart (`GET /v1/tracks/trending`).
- Search queries Audius together with the other providers
  (`GET /v1/tracks/search`).
- Tapping a playable track resolves the official stream endpoint
  (`GET /v1/tracks/{id}/stream`, signed URL or redirect) and plays it in
  Media3. Artist attribution stays visible (`Audius · artist`).
- Downloads are offered only when the API reports the track as
  downloadable by its creator (`is_downloadable` + `access.download`). The
  file is saved to `Music/Glitchik` as MP3 with ID3 title/artist/album and
  embedded cover art. Non-downloadable tracks cannot be downloaded in the
  app; their stream URLs are also excluded from the persisted queue/history
  because they are signed and short-lived.

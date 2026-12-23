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

The adapter uses the official YouTube Data API video search with category ID 10 (Music), returning title, channel and thumbnail metadata. This is not a private YouTube Music catalog API, and it does not return media files or audio streams. Opening a result uses the official YouTube app/site. Glitchik does not extract audio, download videos, or bypass YouTube's delivery.

The Google API key is a client-side identifier, not a client secret. Restrict it in Google Cloud rather than treating it as a private credential.

## YouTube client (Home, Shorts, subscriptions, music, comments)

The dedicated **YouTube** tab is a standalone client surface with its own independent style setting (Settings → «Стиль YouTube-клиента»):

- **Metadata** comes from public Invidious instances (search, trending, shorts, comments, channel pages) with automatic rotation; when all instances fail and a YouTube Data API key is configured, official Data API search is used as a fallback. Failures are shown with the real reason.
- **Local state** — subscriptions, liked videos, watch history, playlists — stays on the device (SharedPreferences); no Google account is required for these features.
- **Playback** happens only in YouTube's official embedded player (`YouTubePlayerActivity`, iframe API) with Picture-in-Picture and lock-screen/headset controls via a platform MediaSession. There is no stream extraction, no HLS/DASH parsing and no download of YouTube media.
- **SponsorBlock**: community segments (sponsor, intro, outro, selfpromo, interaction, preview and more) are fetched from the public SponsorBlock API and skipped through the official player's public `seekTo()`. SponsorBlock is an independent community database and has nothing to do with YouTube's own advertising; YouTube ads are never touched. 404 (no segments) is treated as an empty result.
- **Honest limits**: quality requests are best-effort (YouTube negotiates quality for embeds), audio-track selection is not provided by the embed API, and comments/channels require a reachable Invidious instance.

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

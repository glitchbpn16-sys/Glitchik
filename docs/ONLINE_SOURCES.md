# Glitchik online sources

Glitchik's Search screen sends one query to the configured provider APIs and renders normalized results in the native Compose UI. Providers do not all grant the same playback rights.

## Spotify

1. Open **Settings → Connect Spotify** and complete Authorization Code + PKCE.
2. Search for tracks from the main **Search** tab.
3. Spotify results contain catalog metadata: title, artists, album, artwork and official track link.
4. Tapping a Spotify result only starts a local file when Glitchik finds a conservative title + artist match in the device library. Otherwise Glitchik explains that the Spotify API did not provide an audio stream.

The Spotify Web API does not provide a third-party app with protected track audio bytes for Media3. The former embedded Web Playback SDK screen has been removed; there is no fake in-app Spotify playback control.

## YouTube

Search and audio playback use NewPipeExtractor. No API key is needed.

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

## TuneIn

Search uses the public RadioTime OPML/JSON API (`opml.radiotime.com/Search.ashx`).
No API key is needed. Tapping a station resolves its stream through `Tune.ashx`;
only HTTPS streams are passed to Media3. TuneIn results never bypass paid or
regional restrictions.

## SomaFM

Glitchik reads the public `somafm.com/channels.json` catalogue and plays the
channel's public 128 kbps MP3 stream over HTTPS (`ice1.somafm.com`). No API key
is needed. Channels are free internet radio.

## Provider behavior summary

| Provider | Native results | Native Media3 audio |
|---|---|---|
| Spotify | Yes, official Web API | No protected audio stream; a matching local file can play |
| YouTube (NewPipeExtractor) | No | Yes, audio stream |
| SoundCloud | Yes, through the gateway | Yes, for public tracks the API marks playable, subject to stream resolution |
| TuneIn | Yes, public RadioTime API | Yes, public HTTPS radio stream |
| SomaFM | Yes, public channel catalogue | Yes, public HTTPS MP3 stream |

Search errors are shown per provider so one unavailable source does not hide successful results from the others.



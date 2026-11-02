# Provider integration status and policy boundaries

This file records real implementation status. A card or visual profile is not an account connection, and Glitchik must never display a false "connected" state.

## Spotify — official app handoff only in this teen build

The in-app Spotify Platform OAuth and Spotify Connect code has been removed from this build. Glitchik only opens the official Spotify app or website. It does not display Spotify catalogue content, mix Spotify tracks into Glitchik's local queue, proxy Spotify audio, or download Spotify streams.

This is a deliberate user-eligibility restriction, not a technical limitation: Spotify's Developer Policy says not to build services targeted to children and requires developers to block Spotify Platform access for specific users known or suspected to be children. This project is being developed and tested by a minor, so this build does not make Spotify Platform calls for that user. Do not ask the user to misstate their age or bypass this condition. See the exact rule in Spotify Developer Policy, section III.8:
https://developer.spotify.com/policy

For general engineering context only, Spotify Development Mode currently requires an active Premium account for the app owner and allows up to five authenticated users per app, with each user on an allowlist. The July 2026 changelog raised the Client ID ceiling to 25 per developer account (the February guide's older one-ID value was superseded). This does not override the age restriction above.
- Development Mode quota: https://developer.spotify.com/documentation/web-api/concepts/quota-modes
- July 2026 quota update: https://developer.spotify.com/documentation/web-api/references/changes/july-2026
- February 2026 migration guide: https://developer.spotify.com/documentation/web-api/tutorials/february-2026-migration-guide

Spotify's policy also prohibits integrating Spotify streams/content with other music services and only permits platform music streaming for Premium subscribers. Spotify theme styling inside Glitchik is merely an independent color/layout profile, not an account integration.
https://developer.spotify.com/policy

## MySpoti / MySpotify — visual reference and official Spotify handoff only

MySpoti/MySpotify is treated as a user-interface behavior reference, not as a supported Spotify API client. Glitchik does not embed a third-party Spotify web client, scrape account pages, copy cookies, proxy Spotify audio, block Spotify ads, extract or download Spotify streams, or bypass Spotify's subscription/DRM restrictions. The independent MySpoti-inspired palette only changes Glitchik's own local-player UI. Spotify access remains the official-app/site handoff described above.

## Spotify Codes and track sharing

Glitchik currently exposes the Android system share sheet for the current track's title and artist metadata. It does not generate, scan, or imitate proprietary Spotify Codes, does not forge Spotify links, and does not upload or send the underlying audio file. An independent QR/share-link feature would require its own source-rights and privacy design review before implementation.

## SoundCloud — not yet connected

SoundCloud's current API guide describes OAuth 2.1 + PKCE, but it currently treats all clients as confidential and requires a client secret at token exchange. Its current app-registration guide also says Artist Pro is required to register an API application and obtain credentials. That secret must not be embedded in an Android APK; a secure server-side token exchange is needed. This is not a free client-only integration. Any future playback adapter must honor track access states such as playable, preview and blocked, and must not bypass paywalls or regional blocks.

Official references: https://developers.soundcloud.com/docs and https://developers.soundcloud.com/docs/api/register-app

Official guide: https://developers.soundcloud.com/docs

## YouTube / YouTube Music — official handoff only

The current app opens YouTube in the official app or browser. There is no supported public YouTube Music playback API integrated in Glitchik. YouTube Data API can support compliant search/metadata features, but it does not grant rights to extract streams.

YouTube's developer policies explicitly prohibit blocking or replacing ads, downloading audiovisual content for offline playback outside YouTube Premium, separating audio tracks, and enabling background playback of YouTube players. Those behaviors will not be implemented. Official app playback and its own subscription/offline controls remain intact.

Official policies:
- https://developers.google.com/youtube/terms/developer-policies-guide
- https://developers.google.com/youtube/terms/developer-policies

## VK — not yet connected

No VK audio adapter is claimed. A future integration requires an app registration and current documented permissions for the exact user-library/audio actions. If a permitted API is unavailable to this app, playback and offline access must remain in VK's official client. No private endpoints or scraping are used.

## Discord — not yet connected

Discord is a social/account integration, not a music catalogue. A future OAuth integration needs a registered Discord application, the correct scopes, and explicit user consent. No bot token or user credential is embedded in the APK.

## Steam — not yet connected

Steam can provide account identity/profile features using its documented sign-in and Web API mechanisms. It is not a music playback source. A future integration needs the developer's Steam API configuration and must keep any privileged API key on a trusted server.

## Telegram — not yet connected

Telegram user-account features require the official Telegram API/TDLib and an app-specific api_id/api_hash obtained through Telegram's API tools; TDLib handles the asynchronous authorization flow. Bot features use the Bot API and a bot token. These are separate connection types and must never be represented as a connected personal account until the real flow completes. Telegram is not a music-stream source. Official references: https://core.telegram.org/api/obtaining_api_id and https://core.telegram.org/tdlib/getting-started.

## Local files and direct streams

Local files are independent of provider accounts and work offline through Media3. The current player also accepts a user-submitted direct HTTPS audio URL for online-only playback, if the source permits a third-party player. This is not a service API adapter or a licence to the music. The URL is not saved to the Room library or playback-resumption snapshot and is not available for offline playback.

The generic direct-URL downloader has been removed. Glitchik must not download from streaming-service pages, remove ads, extract protected streams or bypass DRM. Direct stream playback must not extract or proxy content from a provider page or replace a provider's own client or access controls.

## Clean-room and security

The provider adapters are separate from the local player. Client IDs are public configuration. No Spotify tokens or client secrets are stored in this teen build. Client secrets, signing keys and server tokens must never be committed or packaged in the app. Only provider features explicitly permitted by the provider's current terms may be enabled.


## Internet Archive online catalogue

The Online destination searches Internet Archive Advanced Search and resolves public item metadata. Results are shown only when the item advertises a recognised Creative Commons or Public Domain licence URL. Glitchik then resolves supported direct audio/video file entries. Online audio is streamed into the existing Media3 queue; supported archive videos play in an in-app Media3 video activity. The download feature is restricted to direct `https://archive.org/download/` files and Android DownloadManager. It is not a universal web downloader. A confirmation screen shows the reported licence and sends users to inspect the rights page. Item-level metadata can be incomplete or incorrect, and the actual file's rights must be verified before copying or sharing.

## SponsorBlock — read-only companion

The companion reads timestamps from SponsorBlock's SHA-256 hash-prefix endpoint using the first four hash characters. It shows categories, timestamps, and vote counts, then opens the official YouTube app/site at a chosen timestamp. It does not embed or control YouTube playback, skip segments automatically inside YouTube, remove YouTube ads, submit new segments, or vote. SponsorBlock API/database data is CC BY-NC-SA 4.0; attribution is included in the app and non-commercial/share-alike conditions must be observed.

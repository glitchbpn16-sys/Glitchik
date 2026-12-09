# Glitchik SoundCloud API gateway

This small Cloudflare Worker keeps the SoundCloud Client Secret out of the Android APK.
The Android client only stores this Worker's HTTPS base URL.

## Prerequisite

SoundCloud's current developer documentation states that creating/registering API
applications requires Artist Pro. Do not buy a subscription just for Glitchik.
Use this gateway only if you already have legitimately issued SoundCloud API
credentials or later obtain access through SoundCloud.

## Configure and deploy

1. Install Wrangler and sign in to Cloudflare.
2. From this folder, set the server-side secrets:

   `npx wrangler secret put SC_CLIENT_ID`

   `npx wrangler secret put SC_CLIENT_SECRET`

   Register the redirect URI `com.glitchik.app://soundcloud/callback` in the SoundCloud developer app. If your app uses another URI, set `SC_REDIRECT_URI` in the Worker to the exact registered value.

3. Deploy:

   `npx wrangler deploy`

4. In Glitchik > Settings > Online sources, enter the deployed HTTPS Worker URL
   as the SoundCloud gateway address.

The Client Secret must never be copied into Android preferences, source code,
GitHub, screenshots, or chat messages.

## Endpoints

- `GET /api/soundcloud/oauth/config` — returns the public Client ID and exact redirect URI.
- `POST /api/soundcloud/oauth/token` and `/oauth/refresh` — exchanges PKCE authorization codes and single-use refresh tokens; the Client Secret stays in Worker secrets.
- `GET /api/soundcloud/me` and `/me/likes/tracks` — proxies the signed-in user's profile and paginated liked tracks.
- `GET /api/soundcloud/search?q=...` — searches playable tracks using a public app token or the user's token.
- `GET /api/soundcloud/tracks/{urn}/stream` — resolves an official HLS stream URL for in-app playback.
- `GET /api/soundcloud/tracks/{urn}/related` — returns playable related tracks for the selected item.
- `POST /api/soundcloud/disconnect` — calls SoundCloud's documented `POST /disconnect` endpoint to revoke this app's OAuth token without signing the user out of their browser session.
- `GET /api/soundcloud/tracks/{urn}/download` — checks the official track resource for both `downloadable=true` and a valid SoundCloud `download_url`, then passes through the provider-issued download response.

SoundCloud's current developer documentation says registering a new API application may require Artist Pro. Do not buy a plan just for Glitchik; deploy the account routes only if you already have valid API credentials. Configure `SC_CLIENT_ID`, `SC_CLIENT_SECRET`, and the registered redirect URI. The Android app encrypts user tokens with Android Keystore. Keep this Worker HTTPS.

Glitchik must keep SoundCloud and uploader attribution visible and link to the original track. Only tracks returned by the official API as playable are shown as playable. The download route refuses tracks unless SoundCloud itself reports `downloadable=true` and supplies `download_url`; it never converts a playback URL into a download.

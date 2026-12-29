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

3. Deploy:

   `npx wrangler deploy`

4. In Glitchik > Settings > Online sources, enter the deployed HTTPS Worker URL
   as the SoundCloud gateway address.

The Client Secret must never be copied into Android preferences, source code,
GitHub, screenshots, or chat messages.

## Endpoints

- `GET /api/soundcloud/search?q=...` — returns normalized, playable public tracks.
- `GET /api/soundcloud/tracks/{id}/stream` — resolves the official API's
  authorized HLS stream URL just before playback.

The Worker does not download, save, rehost, or modify audio. Glitchik must keep
SoundCloud and uploader attribution visible and link to the original track.
Only tracks returned by the official API as playable are shown as playable.



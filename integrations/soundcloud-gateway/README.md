# Glitchik SoundCloud gateway

This Worker keeps SoundCloud's confidential OAuth credentials off the Android device. It exposes only public search and provider-approved playback URL resolution.

## Requirements

- A SoundCloud API application and its Client ID / Client Secret.
- A Cloudflare account with Workers enabled.
- SoundCloud's current API access prerequisites may require Artist Pro to create a new application. Do not assume a free key can be created.

## Deploy

From this directory:

```sh
npm install -g wrangler
wrangler login
wrangler secret put SOUNDCLOUD_CLIENT_ID
wrangler secret put SOUNDCLOUD_CLIENT_SECRET
wrangler deploy
```

Paste the resulting HTTPS Worker URL into Glitchik Settings → Online sources → SoundCloud gateway.

Never put the Client Secret into the Android app, Git, screenshots, or chat.

## Routes

- `GET /api/soundcloud/search?q=...` returns public track metadata and whether SoundCloud marks the track playable.
- `GET /api/soundcloud/tracks/{soundcloud:tracks:ID}/stream` resolves a short-lived approved stream URL on demand.

The gateway does not store or proxy audio bytes. The Android app streams only tracks the API marks playable. SoundCloud attribution and a link to the original track must remain visible in Glitchik.

## Operational safeguards

- Add Cloudflare rate limiting / abuse protection before making the Worker public.
- Monitor SoundCloud's API rate limits.
- Do not cache stream URLs or audio.
- Blocked, preview-only, paywalled, and geo-restricted tracks must not be forced through playback.

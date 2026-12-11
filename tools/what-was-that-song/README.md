# What Was That Song?

A small local Node.js + Express companion utility stored in the Glitchik repository. It is a standalone web app, not part of the Android APK, and has its own server-side Spotify Authorization Code session.

## Requirements

- Node.js 20 or newer
- A Spotify Developer app
- A Spotify account eligible to use that app

## Spotify setup

1. Open the [Spotify Developer Dashboard](https://developer.spotify.com/dashboard) and create an app.
2. In the app settings, add this exact Redirect URI:

   `http://127.0.0.1:3000/callback`

   Use the loopback IP `127.0.0.1`, not `localhost`.
3. Copy the Client ID and Client Secret into the local `.env` file. Never put the secret in frontend code, an APK, or a public commit.
4. The app requests only this scope:

   `user-read-recently-played`

5. On a Personal-tier app, check the Dashboard's User Management allowlist and current account requirements. The owner and only the permitted additional users can access the app.

## Install and run

From this directory:

```sh
npm install
cp .env.example .env
```

Edit `.env`:

```dotenv
SPOTIFY_CLIENT_ID=your_spotify_client_id
SPOTIFY_CLIENT_SECRET=your_spotify_client_secret
SESSION_SECRET=put-a-long-random-secret-here-at-least-32-characters
PORT=3000
SPOTIFY_REDIRECT_URI=http://127.0.0.1:3000/callback
```

Start the app:

```sh
npm start
```

Open [http://127.0.0.1:3000](http://127.0.0.1:3000) and select **Log in with Spotify**.

For automatic restarts during development, use `npm run dev`. Run logic tests with `npm test` and syntax checks with `npm run check`.

## Behaviour and privacy

- Uses the server-side Authorization Code flow. The Client Secret and access/refresh tokens never reach browser JavaScript.
- Refreshes access tokens on the server and retries one rejected access token after refresh.
- Fetches `GET /v1/me/player/recently-played?limit=50` for every search.
- Selects the five plays closest to the chosen local time, then displays them chronologically.
- Converts Spotify's UTC timestamps to the browser's local time zone.
- Does not store listening history in a database, file, local storage, or cache. Results remain only in the open page while displayed; every search fetches fresh data.
- Displays Spotify's official logo for attribution and original Spotify artwork without cropping, filtering, overlays, or animation. Every displayed track links back to Spotify.
- Does not include top-track queries, playlist creation, or a static playlist embed; those features are unrelated and would require additional permissions.

## Troubleshooting

**Redirect URI mismatch.** Make sure the URI registered in the Dashboard and the value in `.env` are exactly `http://127.0.0.1:3000/callback`. Do not use `localhost`. If you change the port, update the Dashboard and `.env` together.

**Missing scope.** Log out, log in again, and approve `user-read-recently-played`.

**403 / user not added to a Personal-tier app.** Add the account under the app's User Management page. Also check the app tier, current account eligibility, and that the required scope was granted.

**Time is too far back.** Spotify returns only a limited window of recent history, up to 50 tracks for this request. The app displays the time of the oldest returned play instead of showing an empty result. Podcast episodes are not included by this endpoint.

**401 / sign-in expired.** The refresh token may have expired or been revoked. Log in again.

**429 rate limit.** For ordinary rate limits, the server waits for Spotify's `Retry-After` value and retries a limited number of times. If the wait is too long, the app reports how long to wait. If the response reason is `QUOTA_EXCEEDED`, the app stops and reports temporary unavailability without retrying.

## Local-use security

The server binds to `127.0.0.1` and uses Express's in-memory session store, which is suitable only for local development. Sessions disappear when the server restarts. Do not expose this development server to the public internet. Public hosting requires HTTPS, a production session store, secure cookies, and a separate security review.

This utility is not an official Spotify product and is not affiliated with Spotify. Glitchik's Android client continues to use its own PKCE flow; its token store and configuration must not be copied into this server.

## Official references

- [Spotify Authorization](https://developer.spotify.com/personal/documentation/web-api/concepts/authorization)
- [Get Recently Played Tracks](https://developer.spotify.com/personal/documentation/web-api/reference/get-recently-played)
- [Spotify Design & Branding Guidelines](https://developer.spotify.com/personal/documentation/design)
- [Spotify Access Tiers](https://developer.spotify.com/personal/documentation/web-api/concepts/access-tiers)

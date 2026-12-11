# What Was That Song?

This is a small standalone Node.js + Express companion utility for the Glitchik repository. It is intentionally separate from the Android APK and has its own server-side Spotify Authorization Code session.

The complete runnable source archive is provided separately in this conversation as **What-Was-That-Song.zip**. Extract it into an empty folder to get:

- `package.json`, `server.js`, `.env.example`
- `public/index.html`, `public/styles.css`, `public/app.js`
- `lib/recently-played.js`, `test/recently-played.test.js`
- setup instructions and troubleshooting in `README.md`

Run with Node.js 20+:

```sh
npm install
cp .env.example .env
# Put your Spotify Client ID and Client Secret in .env.
npm start
```

Open `http://127.0.0.1:3000`. Register this exact Spotify redirect URI:

`http://127.0.0.1:3000/callback`

The app requests only `user-read-recently-played`. It does not create playlists or query top tracks because those permissions are unrelated to finding a song by time. It does not save listening history.

Glitchik's Android client continues to use PKCE. Do not copy its token store or client configuration into this local Express server.

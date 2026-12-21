# Glitchik SoundCloud API gateway (Rust)

This Cloudflare Worker is implemented in Rust with the official workers-rs SDK and compiled to WebAssembly. It keeps the SoundCloud Client Secret on the server; the Android app stores only the Worker's HTTPS base URL.

## Prerequisites

- Rust stable
- Node.js and npm
- The Rust wasm32-unknown-unknown target
- Wrangler (invoked through npx below)

Install the WebAssembly target:

    rustup target add wasm32-unknown-unknown

## SoundCloud credentials

SoundCloud developer API access is subject to SoundCloud's current developer eligibility requirements. Use only credentials legitimately issued to you.

Configure secrets in Cloudflare:

    npx wrangler secret put SC_CLIENT_ID
    npx wrangler secret put SC_CLIENT_SECRET

Never put these values in wrangler.toml, Android preferences, the APK, the repository, screenshots, or chat messages.

## Local development and deployment

From this directory:

    npx wrangler dev

Deploy after signing in to the intended Cloudflare account:

    npx wrangler deploy

The Worker uses the existing name and compatibility date. Deploying the Rust replacement is a separate Cloudflare action; changing this source code does not deploy it automatically.

## HTTP endpoints

- GET /api/soundcloud/search?q=... — returns normalized, playable public tracks.
- GET /api/soundcloud/tracks/{id}/stream — resolves the official API's authorized HLS stream URL immediately before playback.
- OPTIONS — handles the existing CORS preflight contract.

The Worker does not download, save, rehost, or modify audio. Glitchik must keep SoundCloud and uploader attribution visible and link to the original track. Only tracks returned by the official API as playable are shown as playable.
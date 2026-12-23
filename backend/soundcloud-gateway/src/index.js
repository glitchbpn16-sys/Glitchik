const SOUNDCloud_API = "https://api.soundcloud.com";
const SOUNDCloud_OAUTH = "https://secure.soundcloud.com/oauth/token";
const UPSTREAM_TIMEOUT_MS = 15_000;
// Best-effort per-IP throttling inside one isolate. This is not a replacement
// for Cloudflare WAF/rate-limiting rules, but it stops a leaked gateway URL
// from burning the owner's SoundCloud quota in a tight loop.
const RATE_LIMIT_PER_MINUTE = 120;
const RATE_WINDOW_MS = 60_000;

let cachedToken = null;
let cachedTokenExpiresAt = 0;
let tokenRequestInFlight = null;
const rateBuckets = new Map();

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff"
    }
  });
}

/** Error body understood by the Android client (it reads `error_description`). */
function errorJson(message, status) {
  return json({ error: message, error_description: message }, status);
}

function isRateLimited(request) {
  const ip =
    request.headers.get("cf-connecting-ip") ||
    request.headers.get("x-forwarded-for") ||
    "unknown";
  const now = Date.now();
  let bucket = rateBuckets.get(ip);
  if (!bucket || now - bucket.startedAt >= RATE_WINDOW_MS) {
    bucket = { startedAt: now, count: 0 };
    rateBuckets.set(ip, bucket);
  }
  bucket.count += 1;
  if (rateBuckets.size > 5000) rateBuckets.clear();
  return bucket.count > RATE_LIMIT_PER_MINUTE;
}

async function getAccessToken(env) {
  if (cachedToken && Date.now() < cachedTokenExpiresAt - 60_000) return cachedToken;
  // Concurrent requests share a single token request instead of stampeding
  // the OAuth endpoint when the cache is cold or expired.
  if (tokenRequestInFlight) return tokenRequestInFlight;
  if (!env.SC_CLIENT_ID || !env.SC_CLIENT_SECRET) {
    throw new Error("SoundCloud server credentials are not configured.");
  }

  tokenRequestInFlight = (async () => {
    const credentials = btoa(env.SC_CLIENT_ID + ":" + env.SC_CLIENT_SECRET);
    const response = await fetch(SOUNDCloud_OAUTH, {
      method: "POST",
      headers: {
        "authorization": "Basic " + credentials,
        "content-type": "application/x-www-form-urlencoded",
        "accept": "application/json"
      },
      body: new URLSearchParams({ grant_type: "client_credentials" }),
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS)
    });
    const body = await response.json().catch(() => ({}));
    if (!response.ok || !body.access_token) {
      throw new Error("SoundCloud token request failed with HTTP " + response.status);
    }

    cachedToken = body.access_token;
    cachedTokenExpiresAt = Date.now() + Math.max(60, Number(body.expires_in || 3600)) * 1000;
    return cachedToken;
  })();

  try {
    return await tokenRequestInFlight;
  } finally {
    tokenRequestInFlight = null;
  }
}

async function soundCloudFetch(path, token) {
  return fetch(SOUNDCloud_API + path, {
    headers: {
      "authorization": "OAuth " + token,
      "accept": "application/json; charset=utf-8"
    },
    signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS)
  });
}

async function soundCloudRequest(path, env) {
  let response = await soundCloudFetch(path, await getAccessToken(env));
  if (response.status === 401) {
    // Cached token was revoked/expired upstream: drop it and retry exactly once.
    cachedToken = null;
    cachedTokenExpiresAt = 0;
    response = await soundCloudFetch(path, await getAccessToken(env));
  }
  const body = await response.text();
  if (!response.ok) {
    throw new Error("SoundCloud API returned HTTP " + response.status);
  }
  return body ? JSON.parse(body) : {};
}

function isValidTrackUrn(value) {
  return /^soundcloud:tracks:[0-9]{1,24}$/.test(value);
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      // The Android client is a native HTTP client and sends no CORS preflight.
      return new Response(null, { status: 204 });
    }

    try {
      if (request.method !== "GET") return errorJson("Method not allowed", 405);
      if (isRateLimited(request)) {
        return errorJson("Too many requests. Try again in a minute.", 429);
      }

      if (url.pathname === "/api/soundcloud/search") {
        const q = (url.searchParams.get("q") || "").trim().slice(0, 120);
        if (!q) return errorJson("A search query is required.", 400);

        const params = new URLSearchParams({
          q,
          access: "playable",
          limit: "20",
          linked_partitioning: "true"
        });
        const result = await soundCloudRequest("/tracks?" + params.toString(), env);
        const collection = Array.isArray(result.collection) ? result.collection : [];
        const items = collection.map(track => ({
          id: String(track.urn || ""),
          title: String(track.title || ""),
          artist: String(track.metadata_artist || track.user?.username || "SoundCloud creator"),
          artwork_url: track.artwork_url || track.user?.avatar_url || null,
          duration_ms: Number(track.duration || 0),
          permalink_url: String(track.permalink_url || ""),
          playable: track.access === "playable"
        })).filter(track => track.id && track.title && track.playable);
        return json({ items });
      }

      const streamMatch = url.pathname.match(/^\/api\/soundcloud\/tracks\/(soundcloud%3Atracks%3A[0-9]{1,24}|soundcloud:tracks:[0-9]{1,24})\/stream$/i);
      if (streamMatch) {
        const trackUrn = decodeURIComponent(streamMatch[1]);
        if (!isValidTrackUrn(trackUrn)) return errorJson("Invalid track URN.", 400);
        const streams = await soundCloudRequest("/tracks/" + encodeURIComponent(trackUrn) + "/streams", env);
        const streamUrl = streams.hls_aac_160_url || streams.hls_mp3_128_url;
        if (!streamUrl || !String(streamUrl).startsWith("https://")) {
          return errorJson("This track has no available off-platform stream.", 404);
        }
        return json({ stream_url: streamUrl, mime_type: "application/x-mpegURL" });
      }

      return errorJson("Not found", 404);
    } catch (error) {
      console.error("SoundCloud gateway error:", error);
      return errorJson("SoundCloud gateway failed to reach the upstream API.", 502);
    }
  }
};

const SOUNDCloud_API = "https://api.soundcloud.com";
const SOUNDCloud_OAUTH = "https://secure.soundcloud.com/oauth/token";
let cachedToken = null;
let cachedTokenExpiresAt = 0;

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

async function getAccessToken(env) {
  if (cachedToken && Date.now() < cachedTokenExpiresAt - 60_000) return cachedToken;
  if (!env.SC_CLIENT_ID || !env.SC_CLIENT_SECRET) {
    throw new Error("SoundCloud server credentials are not configured.");
  }

  const credentials = btoa(env.SC_CLIENT_ID + ":" + env.SC_CLIENT_SECRET);
  const response = await fetch(SOUNDCloud_OAUTH, {
    method: "POST",
    headers: {
      "authorization": "Basic " + credentials,
      "content-type": "application/x-www-form-urlencoded",
      "accept": "application/json"
    },
    body: new URLSearchParams({ grant_type: "client_credentials" })
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok || !body.access_token) {
    throw new Error("SoundCloud token request failed with HTTP " + response.status);
  }

  cachedToken = body.access_token;
  cachedTokenExpiresAt = Date.now() + Math.max(60, Number(body.expires_in || 3600)) * 1000;
  return cachedToken;
}

async function soundCloudRequest(path, token) {
  const response = await fetch(SOUNDCloud_API + path, {
    headers: {
      "authorization": "OAuth " + token,
      "accept": "application/json; charset=utf-8"
    }
  });
  const body = await response.text();
  if (!response.ok) {
    throw new Error("SoundCloud API returned HTTP " + response.status);
  }
  return body ? JSON.parse(body) : {};
}

function isValidTrackUrn(value) {
  return /^soundcloud:tracks:[0-9]{1,24}$/.test(value);
}

// Простая защита квоты: лимит запросов на IP в скользящем окне и опциональный
// общий секрет (GATEWAY_TOKEN). Хранилище живёт в изоляте воркера — этого
// достаточно, чтобы отсечь случайных чужих клиентов и расхитителей квоты.
const rateBuckets = new Map();

function clientKey(request) {
  return (
    request.headers.get("cf-connecting-ip") ||
    request.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ||
    "unknown"
  );
}

function isRateLimited(request, env) {
  const limit = Number(env.GATEWAY_RATE_LIMIT || 60);
  const windowMs = Number(env.GATEWAY_RATE_WINDOW_MS || 60_000);
  const now = Date.now();
  const key = clientKey(request);
  const bucket = rateBuckets.get(key);
  if (!bucket || now >= bucket.resetAt) {
    rateBuckets.set(key, { count: 1, resetAt: now + windowMs });
    if (rateBuckets.size > 10_000) rateBuckets.clear();
    return false;
  }
  bucket.count += 1;
  return bucket.count > limit;
}

function isAuthorized(request, env) {
  const required = env.GATEWAY_TOKEN;
  if (!required) return true; // секрет не задан — шлюз открыт, лимит остаётся
  const url = new URL(request.url);
  return (
    request.headers.get("x-glitchik-token") === required ||
    url.searchParams.get("token") === required
  );
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "GET, OPTIONS",
          "access-control-allow-headers": "content-type",
          "access-control-max-age": "86400"
        }
      });
    }

    try {
      if (request.method !== "GET") return json({ error: "Method not allowed" }, 405);

      if (!isAuthorized(request, env)) {
        return json({ error: "Gateway token required." }, 401);
      }
      if (isRateLimited(request, env)) {
        return json({ error: "Too many requests. Try again in a minute." }, 429);
      }

      if (url.pathname === "/api/soundcloud/search") {
        const q = (url.searchParams.get("q") || "").trim().slice(0, 120);
        if (!q) return json({ error: "A search query is required." }, 400);

        const token = await getAccessToken(env);
        const params = new URLSearchParams({
          q,
          access: "playable",
          limit: "20",
          linked_partitioning: "true"
        });
        const result = await soundCloudRequest("/tracks?" + params.toString(), token);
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
        if (!isValidTrackUrn(trackUrn)) return json({ error: "Invalid track URN." }, 400);
        const token = await getAccessToken(env);
        const streams = await soundCloudRequest("/tracks/" + encodeURIComponent(trackUrn) + "/streams", token);
        const streamUrl = streams.hls_aac_160_url || streams.hls_mp3_128_url;
        if (!streamUrl || !String(streamUrl).startsWith("https://")) {
          return json({ error: "This track has no available off-platform stream." }, 404);
        }
        return json({ stream_url: streamUrl, mime_type: "application/x-mpegURL" });
      }

      return json({ error: "Not found" }, 404);
    } catch (error) {
      return json({ error: error?.message || "Gateway error" }, 502);
    }
  }
};



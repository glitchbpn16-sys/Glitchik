/**
 * Glitchik SoundCloud API gateway (Cloudflare Workers).
 *
 * Secrets are configured with `wrangler secret put`, never committed:
 *   SOUNDCLOUD_CLIENT_ID
 *   SOUNDCLOUD_CLIENT_SECRET
 *
 * Routes consumed by OnlineCatalogApi.kt:
 *   GET /api/soundcloud/search?q=...
 *   GET /api/soundcloud/tracks/{soundcloud:tracks:URN}/stream
 *
 * Public API only. No private tracks, download endpoint, or stream caching.
 */
let tokenCache = { value: "", expiresAt: 0 };

const API = "https://api.soundcloud.com";
const AUTH = "https://secure.soundcloud.com";

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "GET, OPTIONS",
      "access-control-allow-headers": "content-type",
    },
  });
}

async function getToken(env) {
  const now = Date.now();
  if (tokenCache.value && tokenCache.expiresAt > now + 60_000) return tokenCache.value;
  if (!env.SOUNDCLOUD_CLIENT_ID || !env.SOUNDCLOUD_CLIENT_SECRET) {
    throw new Error("SoundCloud gateway is missing server-side credentials.");
  }

  const basic = btoa(env.SOUNDCLOUD_CLIENT_ID + ":" + env.SOUNDCLOUD_CLIENT_SECRET);
  const response = await fetch(AUTH + "/oauth/token", {
    method: "POST",
    headers: {
      "authorization": "Basic " + basic,
      "content-type": "application/x-www-form-urlencoded",
      "accept": "application/json",
    },
    body: "grant_type=client_credentials",
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok || !body.access_token) {
    throw new Error("SoundCloud OAuth failed (HTTP " + response.status + ").");
  }
  tokenCache = {
    value: body.access_token,
    expiresAt: now + Math.max(60, Number(body.expires_in || 3600)) * 1000,
  };
  return tokenCache.value;
}

async function apiGet(path, token) {
  const response = await fetch(API + path, {
    headers: {
      "authorization": "OAuth " + token,
      "accept": "application/json; charset=utf-8",
    },
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error("SoundCloud API returned HTTP " + response.status + ".");
  }
  return body;
}

function toItem(track) {
  const urn = String(track.urn || (track.id ? "soundcloud:tracks:" + track.id : ""));
  const creator = track.publisher_metadata?.artist ||
    track.user?.username || "SoundCloud creator";
  const media = track.media || {};
  const transcodings = Array.isArray(media.transcodings) ? media.transcodings : [];
  const playable = track.access === "playable" &&
    transcodings.some(t => t?.url && t?.format?.protocol);
  return {
    id: urn,
    title: track.title || "Untitled",
    artist: creator,
    duration_ms: Number.isFinite(track.duration) ? track.duration : null,
    artwork_url: track.artwork_url || track.user?.avatar_url || null,
    permalink_url: track.permalink_url || "",
    playable,
  };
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
        },
      });
    }
    if (request.method !== "GET") return json({ error: "Method not allowed." }, 405);

    try {
      const token = await getToken(env);

      if (url.pathname === "/api/soundcloud/search") {
        const query = (url.searchParams.get("q") || "").trim();
        if (!query) return json({ error: "Missing q parameter." }, 400);
        const params = new URLSearchParams({
          q: query,
          access: "playable",
          limit: "25",
          linked_partitioning: "true",
        });
        const data = await apiGet("/tracks?" + params.toString(), token);
        const collection = Array.isArray(data.collection) ? data.collection : [];
        return json({ items: collection.map(toItem) });
      }

      const match = url.pathname.match(/^\/api\/soundcloud\/tracks\/(soundcloud%3Atracks%3A[0-9]{1,24}|soundcloud:tracks:[0-9]{1,24})\/stream$/i);
      if (match) {
        const urn = decodeURIComponent(match[1]);
        const encodedUrn = encodeURIComponent(urn);
        const data = await apiGet("/tracks/" + encodedUrn + "/streams", token);
        const entries = Array.isArray(data) ? data : [];
        const preferred = entries.find(x => x?.url && x?.format?.protocol === "progressive") ||
          entries.find(x => x?.url && x?.format?.protocol === "hls");
        if (!preferred?.url) {
          return json({ error: "This track has no permitted external stream." }, 403);
        }

        // Resolve the short-lived SoundCloud transcoding URL on demand.
        const resolved = await fetch(preferred.url, {
          headers: { "authorization": "OAuth " + token },
          redirect: "follow",
        });
        if (!resolved.ok || !resolved.url.startsWith("https://")) {
          return json({ error: "SoundCloud stream could not be resolved." }, 502);
        }
        const mimeType = preferred.format?.protocol === "hls"
          ? "application/x-mpegURL"
          : "audio/mpeg";
        return json({ stream_url: resolved.url, mime_type: mimeType });
      }

      return json({ error: "Not found." }, 404);
    } catch (error) {
      return json({ error: error?.message || "SoundCloud gateway error." }, 502);
    }
  },
};

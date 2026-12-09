const SOUNDCLOUD_API = "https://api.soundcloud.com";
const SOUNDCLOUD_OAUTH = "https://secure.soundcloud.com/oauth";
let cachedToken = null;
let cachedTokenExpiresAt = 0;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "GET, POST, OPTIONS",
      "access-control-allow-headers": "authorization, content-type"
    }
  });
}

function corsHeaders() {
  return {
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET, POST, OPTIONS",
    "access-control-allow-headers": "authorization, content-type",
    "access-control-max-age": "86400"
  };
}

function configuredRedirectUri(env) {
  return String(env.SC_REDIRECT_URI || "com.glitchik.app://soundcloud/callback").trim();
}

function requireCredentials(env) {
  if (!env.SC_CLIENT_ID || !env.SC_CLIENT_SECRET) {
    throw new Error("SoundCloud developer credentials are not configured on this gateway.");
  }
}

function getUserToken(request) {
  const header = request.headers.get("authorization") || "";
  const match = header.match(/^Bearer\s+(.+)$/i);
  return match?.[1]?.trim() || null;
}

async function parseJsonBody(request) {
  try {
    const body = await request.json();
    return body && typeof body === "object" ? body : {};
  } catch {
    return {};
  }
}

async function oauthRequest(fields, env) {
  requireCredentials(env);
  const body = new URLSearchParams({
    ...fields,
    client_id: env.SC_CLIENT_ID,
    client_secret: env.SC_CLIENT_SECRET
  });
  const response = await fetch(SOUNDCLOUD_OAUTH + "/token", {
    method: "POST",
    headers: {
      "content-type": "application/x-www-form-urlencoded",
      "accept": "application/json; charset=utf-8"
    },
    body
  });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok || !payload.access_token) {
    const reason = payload.error_description || payload.message || ("HTTP " + response.status);
    throw new Error("SoundCloud OAuth token exchange failed: " + reason);
  }
  return payload;
}

async function getClientAccessToken(env) {
  if (cachedToken && Date.now() < cachedTokenExpiresAt - 60_000) return cachedToken;
  requireCredentials(env);
  const credentials = btoa(env.SC_CLIENT_ID + ":" + env.SC_CLIENT_SECRET);
  const response = await fetch(SOUNDCLOUD_OAUTH + "/token", {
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
    throw new Error("SoundCloud public API token request failed with HTTP " + response.status);
  }
  cachedToken = body.access_token;
  cachedTokenExpiresAt = Date.now() + Math.max(60, Number(body.expires_in || 3600)) * 1000;
  return cachedToken;
}

async function soundCloudRequest(path, token, options = {}) {
  const response = await fetch(SOUNDCLOUD_API + path, {
    method: options.method || "GET",
    headers: {
      "authorization": "OAuth " + token,
      "accept": "application/json; charset=utf-8",
      ...(options.body ? { "content-type": "application/json" } : {})
    },
    body: options.body ? JSON.stringify(options.body) : undefined
  });
  if (response.status === 204) return {};
  const body = await response.text();
  if (!response.ok) {
    let detail = "";
    try {
      const error = JSON.parse(body);
      detail = error.message || error.error_description || "";
    } catch {}
    throw new Error(detail || ("SoundCloud API returned HTTP " + response.status));
  }
  return body ? JSON.parse(body) : {};
}

function isValidTrackUrn(value) {
  return /^soundcloud:tracks:[0-9]{1,24}$/.test(value);
}

function parseAllowedPaginationUrl(value, allowedPaths) {
  try {
    const target = new URL(value);
    if (target.origin !== SOUNDCLOUD_API || !allowedPaths.includes(target.pathname)) {
      return null;
    }
    return target;
  } catch {
    return null;
  }
}

function normalizeTrack(track) {
  return {
    id: String(track.urn || ""),
    title: String(track.title || ""),
    artist: String(track.metadata_artist || track.user?.username || "SoundCloud creator"),
    artwork_url: track.artwork_url || track.user?.avatar_url || null,
    duration_ms: Number(track.duration || 0),
    permalink_url: String(track.permalink_url || ""),
    playable: track.access === "playable",
    downloadable: track.downloadable === true
  };
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    try {
      const path = url.pathname;
      if (path === "/api/soundcloud/oauth/config" && request.method === "GET") {
        requireCredentials(env);
        return json({
          client_id: String(env.SC_CLIENT_ID),
          redirect_uri: configuredRedirectUri(env)
        });
      }

      if (path === "/api/soundcloud/oauth/token" && request.method === "POST") {
        const body = await parseJsonBody(request);
        const redirectUri = String(body.redirect_uri || "");
        if (redirectUri !== configuredRedirectUri(env)) {
          return json({ error: "The redirect URI does not match the gateway configuration." }, 400);
        }
        if (!body.code || !body.code_verifier) {
          return json({ error: "Authorization code and PKCE verifier are required." }, 400);
        }
        const token = await oauthRequest({
          grant_type: "authorization_code",
          code: String(body.code),
          code_verifier: String(body.code_verifier),
          redirect_uri: redirectUri
        }, env);
        return json(token);
      }

      if (path === "/api/soundcloud/oauth/refresh" && request.method === "POST") {
        const body = await parseJsonBody(request);
        if (!body.refresh_token) return json({ error: "A refresh token is required." }, 400);
        const token = await oauthRequest({
          grant_type: "refresh_token",
          refresh_token: String(body.refresh_token)
        }, env);
        return json(token);
      }

      if (path === "/api/soundcloud/disconnect" && request.method === "POST") {
        const userToken = getUserToken(request);
        if (!userToken) return json({ error: "A user access token is required." }, 401);
        await soundCloudRequest("/disconnect", userToken, { method: "POST" });
        return json({ disconnected: true });
      }

      if (request.method === "GET" && path === "/api/soundcloud/me") {
        const userToken = getUserToken(request);
        if (!userToken) return json({ error: "Connect SoundCloud first." }, 401);
        return json(await soundCloudRequest("/me", userToken));
      }

      if (request.method === "GET" && path === "/api/soundcloud/me/likes/tracks") {
        const userToken = getUserToken(request);
        if (!userToken) return json({ error: "Connect SoundCloud first." }, 401);
        const nextHref = url.searchParams.get("next_href");
        if (nextHref) {
          const nextUrl = parseAllowedPaginationUrl(nextHref, ["/collection", "/me/likes/tracks"]);
          if (!nextUrl) {
            return json({ error: "Invalid SoundCloud pagination URL." }, 400);
          }
          return json(await soundCloudRequest(nextUrl.pathname + nextUrl.search, userToken));
        }
        const params = new URLSearchParams({
          limit: String(Math.min(200, Math.max(1, Number(url.searchParams.get("limit") || 100)))),
          linked_partitioning: "true"
        });
        return json(await soundCloudRequest("/me/likes/tracks?" + params.toString(), userToken));
      }

      if (request.method === "GET" && path === "/api/soundcloud/me/playlists") {
        const userToken = getUserToken(request);
        if (!userToken) return json({ error: "Connect SoundCloud first." }, 401);
        const nextHref = url.searchParams.get("next_href");
        if (nextHref) {
          const nextUrl = parseAllowedPaginationUrl(nextHref, ["/collection", "/me/playlists"]);
          if (!nextUrl) {
            return json({ error: "Invalid SoundCloud pagination URL." }, 400);
          }
          return json(await soundCloudRequest(nextUrl.pathname + nextUrl.search, userToken));
        }
        const params = new URLSearchParams({
          limit: String(Math.min(200, Math.max(1, Number(url.searchParams.get("limit") || 100)))),
          linked_partitioning: "true",
          show_tracks: "true"
        });
        return json(await soundCloudRequest("/me/playlists?" + params.toString(), userToken));
      }

      if (request.method === "GET" && path === "/api/soundcloud/search") {
        const q = (url.searchParams.get("q") || "").trim().slice(0, 120);
        if (!q) return json({ error: "A search query is required." }, 400);
        const userToken = getUserToken(request);
        const token = userToken || await getClientAccessToken(env);
        const params = new URLSearchParams({
          q,
          access: "playable",
          limit: "20",
          linked_partitioning: "true"
        });
        const result = await soundCloudRequest("/tracks?" + params.toString(), token);
        const collection = Array.isArray(result.collection) ? result.collection : [];
        const items = collection.map(normalizeTrack).filter(track => track.id && track.title && track.playable);
        return json({ items });
      }

      const relatedMatch = path.match(/^\/api\/soundcloud\/tracks\/(soundcloud%3Atracks%3A[0-9]{1,24}|soundcloud:tracks:[0-9]{1,24})\/related$/i);
      if (request.method === "GET" && relatedMatch) {
        const trackUrn = decodeURIComponent(relatedMatch[1]);
        if (!isValidTrackUrn(trackUrn)) return json({ error: "Invalid track URN." }, 400);
        const userToken = getUserToken(request);
        const token = userToken || await getClientAccessToken(env);
        const params = new URLSearchParams({
          limit: String(Math.min(50, Math.max(1, Number(url.searchParams.get("limit") || 20)))),
          access: "playable",
          linked_partitioning: "true"
        });
        const result = await soundCloudRequest(
          "/tracks/" + encodeURIComponent(trackUrn) + "/related?" + params.toString(),
          token
        );
        const collection = Array.isArray(result.collection) ? result.collection : [];
        return json({
          items: collection.map(normalizeTrack)
            .filter(track => track.id && track.title && track.playable)
        });
      }

      const downloadMatch = path.match(/^\/api\/soundcloud\/tracks\/(soundcloud%3Atracks%3A[0-9]{1,24}|soundcloud:tracks:[0-9]{1,24})\/download$/i);
      if (request.method === "GET" && downloadMatch) {
        const userToken = getUserToken(request);
        if (!userToken) return json({ error: "Connect SoundCloud to check the creator's download permission." }, 401);
        const trackUrn = decodeURIComponent(downloadMatch[1]);
        if (!isValidTrackUrn(trackUrn)) return json({ error: "Invalid track URN." }, 400);

        const track = await soundCloudRequest("/tracks/" + encodeURIComponent(trackUrn), userToken);
        if (track.downloadable !== true || !track.download_url) {
          return json({ error: "The creator has not enabled downloads for this track." }, 403);
        }
        const downloadUrl = new URL(track.download_url);
        if (downloadUrl.protocol !== "https:" || downloadUrl.hostname !== "api.soundcloud.com") {
          return json({ error: "SoundCloud returned an invalid download endpoint." }, 502);
        }
        const upstream = await fetch(downloadUrl.toString(), {
          headers: { "authorization": "OAuth " + userToken, "accept": "*/*" },
          redirect: "follow"
        });
        if (!upstream.ok || !upstream.body) {
          return json({ error: "SoundCloud download is unavailable (HTTP " + upstream.status + ")." }, upstream.status || 502);
        }
        const safeTitle = String(track.title || "SoundCloud track")
          .replace(/[\\:*?"<>|\x00-\x1f]/g, "_").replaceAll("/", "_").slice(0, 100);
        const contentType = upstream.headers.get("content-type") || "application/octet-stream";
        const extension = contentType.includes("mpeg") ? ".mp3" :
          contentType.includes("wav") ? ".wav" :
          contentType.includes("flac") ? ".flac" :
          contentType.includes("aac") ? ".aac" :
          contentType.includes("ogg") ? ".ogg" :
          contentType.includes("mp4") ? ".m4a" :
          contentType.includes("webm") ? ".webm" : ".audio";
        const contentDisposition = upstream.headers.get("content-disposition") ||
          'attachment; filename="' + safeTitle + extension + '"';
        const headers = new Headers({
          "cache-control": "no-store",
          "content-type": contentType,
          "content-disposition": contentDisposition,
          "x-content-type-options": "nosniff",
          ...corsHeaders()
        });
        const length = upstream.headers.get("content-length");
        if (length) headers.set("content-length", length);
        return new Response(upstream.body, { status: 200, headers });
      }

      const streamMatch = path.match(/^\/api\/soundcloud\/tracks\/(soundcloud%3Atracks%3A[0-9]{1,24}|soundcloud:tracks:[0-9]{1,24})\/stream$/i);
      if (request.method === "GET" && streamMatch) {
        const trackUrn = decodeURIComponent(streamMatch[1]);
        if (!isValidTrackUrn(trackUrn)) return json({ error: "Invalid track URN." }, 400);
        const userToken = getUserToken(request);
        const token = userToken || await getClientAccessToken(env);
        const streams = await soundCloudRequest("/tracks/" + encodeURIComponent(trackUrn) + "/streams", token);
        const streamUrl = streams.hls_aac_160_url || streams.hls_mp3_128_url;
        if (!streamUrl || !String(streamUrl).startsWith("https://")) {
          return json({ error: "This track has no available authorized stream." }, 404);
        }
        return json({ stream_url: streamUrl, mime_type: "application/x-mpegURL" });
      }

      return json({ error: "Not found" }, 404);
    } catch (error) {
      const message = error?.message || "Gateway error";
      const status = /credentials are not configured/i.test(message) ? 503 :
        /unauthorized|invalid token/i.test(message) ? 401 : 502;
      return json({ error: message }, status);
    }
  }
};

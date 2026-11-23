import assert from "node:assert/strict";
import test from "node:test";
import worker from "../src/index.js";

const env = {
  SC_CLIENT_ID: "glitchik-test-client",
  SC_CLIENT_SECRET: "not-a-real-secret",
  SC_REDIRECT_URI: "com.glitchik.app://soundcloud/callback"
};

async function withFetch(mockFetch, action) {
  const originalFetch = globalThis.fetch;
  globalThis.fetch = mockFetch;
  try {
    return await action();
  } finally {
    globalThis.fetch = originalFetch;
  }
}

function request(path, { method = "GET", token, body } = {}) {
  const headers = new Headers();
  if (token) headers.set("authorization", "Bearer " + token);
  if (body) headers.set("content-type", "application/json");
  return new Request("https://glitchik.test" + path, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined
  });
}

test("OAuth config exposes only the public client id and exact redirect URI", async () => {
  const response = await worker.fetch(request("/api/soundcloud/oauth/config"), env);
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.client_id, env.SC_CLIENT_ID);
  assert.equal(body.redirect_uri, env.SC_REDIRECT_URI);
  assert.equal("client_secret" in body, false);
});

test("OAuth code exchange sends the PKCE verifier and server-side client secret", async () => {
  await withFetch(async (url, options) => {
    assert.equal(String(url), "https://secure.soundcloud.com/oauth/token");
    const fields = new URLSearchParams(options.body);
    assert.equal(fields.get("grant_type"), "authorization_code");
    assert.equal(fields.get("code"), "test-code");
    assert.equal(fields.get("code_verifier"), "test-pkce-verifier");
    assert.equal(fields.get("redirect_uri"), env.SC_REDIRECT_URI);
    assert.equal(fields.get("client_id"), env.SC_CLIENT_ID);
    assert.equal(fields.get("client_secret"), env.SC_CLIENT_SECRET);
    return Response.json({
      access_token: "test-access",
      refresh_token: "test-refresh",
      expires_in: 3600
    });
  }, async () => {
    const response = await worker.fetch(request("/api/soundcloud/oauth/token", {
      method: "POST",
      body: {
        code: "test-code",
        code_verifier: "test-pkce-verifier",
        redirect_uri: env.SC_REDIRECT_URI
      }
    }), env);
    assert.equal(response.status, 200);
    assert.equal((await response.json()).access_token, "test-access");
  });
});

test("personal profile proxy translates app Bearer token to SoundCloud OAuth header", async () => {
  await withFetch(async (url, options) => {
    assert.equal(String(url), "https://api.soundcloud.com/me");
    assert.equal(options.headers.authorization, "OAuth user-token");
    return Response.json({ urn: "soundcloud:users:123", username: "tester" });
  }, async () => {
    const response = await worker.fetch(
      request("/api/soundcloud/me", { token: "user-token" }),
      env
    );
    assert.equal(response.status, 200);
    assert.equal((await response.json()).username, "tester");
  });
});

test("pagination rejects URLs outside the SoundCloud API allowlist", async () => {
  let upstreamCalls = 0;
  await withFetch(async () => {
    upstreamCalls += 1;
    return Response.json({});
  }, async () => {
    const nextHref = encodeURIComponent("https://attacker.invalid/collect?token=steal");
    const response = await worker.fetch(
      request("/api/soundcloud/me/likes/tracks?next_href=" + nextHref, { token: "user-token" }),
      env
    );
    assert.equal(response.status, 400);
    assert.equal(upstreamCalls, 0);
  });
});

test("related-track endpoint returns only playable SoundCloud results", async () => {
  await withFetch(async (url, options) => {
    assert.match(String(url), /^https:\/\/api\.soundcloud\.com\/tracks\/soundcloud%3Atracks%3A123\/related\?/);
    assert.equal(options.headers.authorization, "OAuth user-token");
    return Response.json({
      collection: [
        { urn: "soundcloud:tracks:456", title: "Playable", access: "playable" },
        { urn: "soundcloud:tracks:789", title: "Blocked", access: "blocked" }
      ]
    });
  }, async () => {
    const response = await worker.fetch(
      request("/api/soundcloud/tracks/soundcloud%3Atracks%3A123/related", { token: "user-token" }),
      env
    );
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.items.length, 1);
    assert.equal(body.items[0].id, "soundcloud:tracks:456");
  });
});

test("disconnect revokes the app token without signing out the browser session", async () => {
  await withFetch(async (url, options) => {
    assert.equal(String(url), "https://api.soundcloud.com/disconnect");
    assert.equal(options.method, "POST");
    assert.equal(options.headers.authorization, "OAuth user-token");
    return new Response(null, { status: 204 });
  }, async () => {
    const response = await worker.fetch(
      request("/api/soundcloud/disconnect", { method: "POST", token: "user-token", body: {} }),
      env
    );
    assert.equal(response.status, 200);
    assert.equal((await response.json()).disconnected, true);
  });
});

test("download endpoint refuses tracks unless the provider explicitly enables downloads", async () => {
  let requests = 0;
  await withFetch(async (url, options) => {
    requests += 1;
    assert.match(String(url), /^https:\/\/api\.soundcloud\.com\/tracks\//);
    assert.equal(options.headers.authorization, "OAuth user-token");
    return Response.json({
      urn: "soundcloud:tracks:123",
      title: "No download",
      downloadable: false
    });
  }, async () => {
    const response = await worker.fetch(
      request("/api/soundcloud/tracks/soundcloud%3Atracks%3A123/download", { token: "user-token" }),
      env
    );
    assert.equal(response.status, 403);
    assert.equal(requests, 1);
  });
});

test("download endpoint refuses provider URLs outside the official API host", async () => {
  let requests = 0;
  await withFetch(async () => {
    requests += 1;
    return Response.json({
      urn: "soundcloud:tracks:123",
      title: "Unexpected URL",
      downloadable: true,
      download_url: "https://attacker.invalid/file.mp3"
    });
  }, async () => {
    const response = await worker.fetch(
      request("/api/soundcloud/tracks/soundcloud%3Atracks%3A123/download", { token: "user-token" }),
      env
    );
    assert.equal(response.status, 502);
    assert.equal(requests, 1);
  });
});

test("download endpoint streams a provider-issued downloadable file", async () => {
  let calls = 0;
  await withFetch(async (url, options) => {
    calls += 1;
    if (calls === 1) {
      assert.equal(options.headers.authorization, "OAuth user-token");
      return Response.json({
        urn: "soundcloud:tracks:123",
        title: "Allowed Track",
        downloadable: true,
        download_url: "https://api.soundcloud.com/tracks/123/download"
      });
    }
    assert.equal(String(url), "https://api.soundcloud.com/tracks/123/download");
    assert.equal(options.headers.authorization, "OAuth user-token");
    return new Response("audio-bytes", {
      status: 200,
      headers: {
        "content-type": "audio/mpeg",
        "content-disposition": 'attachment; filename="allowed.mp3"'
      }
    });
  }, async () => {
    const response = await worker.fetch(
      request("/api/soundcloud/tracks/soundcloud%3Atracks%3A123/download", { token: "user-token" }),
      env
    );
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("content-type"), "audio/mpeg");
    assert.match(response.headers.get("content-disposition"), /allowed\.mp3/);
    assert.equal(await response.text(), "audio-bytes");
    assert.equal(calls, 2);
  });
});

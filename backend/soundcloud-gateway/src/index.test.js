import test from "node:test";
import assert from "node:assert/strict";
import handler from "./index.js";

const ENV = { SC_CLIENT_ID: "test-id", SC_CLIENT_SECRET: "test-secret" };

let oauthCalls = 0;
let streamsMode = "ok";

function installFetchStub() {
  globalThis.fetch = async (url, init) => {
    const target = String(url);
    if (target.includes("secure.soundcloud.com/oauth/token")) {
      oauthCalls += 1;
      assert.equal(init.method, "POST");
      return Response.json({ access_token: "token-abc", expires_in: 3600 });
    }
    if (target.includes("api.soundcloud.com/tracks?")) {
      return Response.json({
        collection: [
          {
            urn: "soundcloud:tracks:123",
            title: "Playable Song",
            metadata_artist: "The Artist",
            artwork_url: "https://img.example/1.jpg",
            duration: 61000,
            permalink_url: "https://soundcloud.com/artist/playable-song",
            access: "playable",
            user: { username: "theartist" }
          },
          {
            urn: "soundcloud:tracks:456",
            title: "Private Song",
            permalink_url: "https://soundcloud.com/artist/private",
            access: "private",
            user: { username: "theartist" }
          }
        ]
      });
    }
    if (target.includes("/streams")) {
      if (streamsMode === "none") return Response.json({});
      return Response.json({ hls_aac_160_url: "https://streams.example/playlist.m3u8" });
    }
    throw new Error("Unexpected upstream URL in test stub: " + target);
  };
}

installFetchStub();

function request(path, { ip = "203.0.113.10", method = "GET" } = {}) {
  return handler.fetch(
    new Request("https://gateway.example" + path, {
      method,
      headers: { "cf-connecting-ip": ip }
    }),
    ENV
  );
}

test("search without q returns 400 with error_description", async () => {
  const res = await request("/api/soundcloud/search");
  assert.equal(res.status, 400);
  const body = await res.json();
  assert.equal(body.error_description, "A search query is required.");
});

test("search returns only playable tracks, normalized", async () => {
  const res = await request("/api/soundcloud/search?q=playable", { ip: "203.0.113.11" });
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.equal(body.items.length, 1);
  assert.deepEqual(body.items[0], {
    id: "soundcloud:tracks:123",
    title: "Playable Song",
    artist: "The Artist",
    artwork_url: "https://img.example/1.jpg",
    duration_ms: 61000,
    permalink_url: "https://soundcloud.com/artist/playable-song",
    playable: true
  });
});

test("access token is cached across requests", async () => {
  const before = oauthCalls;
  await request("/api/soundcloud/search?q=a", { ip: "203.0.113.12" });
  await request("/api/soundcloud/search?q=b", { ip: "203.0.113.12" });
  assert.equal(oauthCalls, before);
});

test("stream endpoint resolves an HLS URL for a valid URN", async () => {
  streamsMode = "ok";
  const res = await request(
    "/api/soundcloud/tracks/soundcloud%3Atracks%3A123/stream",
    { ip: "203.0.113.13" }
  );
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.equal(body.stream_url, "https://streams.example/playlist.m3u8");
  assert.equal(body.mime_type, "application/x-mpegURL");
});

test("stream endpoint returns 404 when upstream has no stream", async () => {
  streamsMode = "none";
  const res = await request(
    "/api/soundcloud/tracks/soundcloud:tracks:999/stream",
    { ip: "203.0.113.14" }
  );
  assert.equal(res.status, 404);
  streamsMode = "ok";
});

test("unknown path returns 404, non-GET returns 405", async () => {
  assert.equal((await request("/nope", { ip: "203.0.113.15" })).status, 404);
  assert.equal(
    (await request("/api/soundcloud/search?q=x", { ip: "203.0.113.15", method: "POST" })).status,
    405
  );
});

test("per-IP rate limit returns 429 after the budget is exhausted", async () => {
  const ip = "203.0.113.16";
  let lastStatus = 0;
  for (let i = 0; i < 121; i += 1) {
    const res = await request("/api/soundcloud/search?q=flood", { ip });
    lastStatus = res.status;
    if (i < 120) assert.equal(res.status, 200);
  }
  assert.equal(lastStatus, 429);
});
